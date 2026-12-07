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
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.selfcarehero.nativeapp.plugins.EditorCanvasMode
import com.selfcarehero.nativeapp.plugins.ExportContextPreview
import com.selfcarehero.nativeapp.plugins.InstalledPluginRecord
import com.selfcarehero.nativeapp.plugins.OrphanedPluginDataSummary
import com.selfcarehero.nativeapp.plugins.PluginCapability
import com.selfcarehero.nativeapp.plugins.PluginLifecycleState
import com.selfcarehero.nativeapp.plugins.PluginNodeType
import com.selfcarehero.nativeapp.plugins.PluginRenderResult
import com.selfcarehero.nativeapp.plugins.PluginScreenPhase
import com.selfcarehero.nativeapp.plugins.PluginSimulationPreset
import com.selfcarehero.nativeapp.plugins.PluginValueType
import com.selfcarehero.nativeapp.plugins.PluginVariableDef
import com.selfcarehero.nativeapp.plugins.PluginVisualEditorEngine
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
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
                                            text = "${rec.pluginId} • State: ${rec.lifecycleState} • ${rec.provenance}",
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
                        text = "Slot: ${slotUiState.slotId} • ${if (slotUiState.isOffline) "Offline" else "Local"} • Phase: ${slotUiState.phase.id} • Quota: ${slotUiState.quotaUsedBytes}/${slotUiState.quotaLimitBytes} B",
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

        if (renderResult.visibleNodes.isEmpty()) {
            Text(
                text = "No visible plugin blocks for current conditions.",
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

        renderResult.visibleNodes.forEach { rendered ->
            val node = rendered.node
            if (node.type == PluginNodeType.DELETE_RECORD.id) {
                // Handled per-row inside RECORD_LIST with explicit confirmation
                return@forEach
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

                    if (node.type == PluginNodeType.RECORD_LIST.id) {
                        val records = renderResult.recordCollections[node.recordCollection.orEmpty()].orEmpty()
                        if (records.isEmpty()) {
                            Text(
                                text = node.emptyStateMessage.ifBlank { "No saved entries yet." },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            records.take(12).forEach { entry ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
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
                                        if (deleteNode != null) {
                                            IconButton(
                                                onClick = {
                                                    pendingDeleteRecord = Triple(deleteNode.nodeId, entry.id, entry.summary)
                                                },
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
                                }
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
    val simReport by viewModel.pluginSimulationReport.collectAsState()
    val drafts by viewModel.pluginDrafts.collectAsState()
    val registry by viewModel.pluginRegistry.collectAsState()
    val exportContextPreview by viewModel.exportContextPreview.collectAsState()

    val exportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) viewModel.exportEditorDraftZipToUri(uri)
    }

    val draft = session.draft
    val orderedNodes = remember(draft.document.nodes) {
        draft.document.nodes.sortedBy { it.orderIndex }
    }
    val selectedNode = orderedNodes.firstOrNull { it.nodeId == session.selectedNodeId }

    var nameError by remember(draft.displayName) {
        mutableStateOf(if (draft.displayName.isBlank()) "Plugin name is required" else null)
    }
    var titleError by remember(selectedNode?.title) {
        mutableStateOf(if (selectedNode != null && selectedNode.title.isBlank()) "Block title is required" else null)
    }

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
                            text = "${orderedNodes.size} blocks • ${session.issues.count { it.severity == "error" }} errors",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (session.issues.any { it.severity == "error" }) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                        )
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
                            onClick = { exportZipLauncher.launch("${draft.pluginId.ifBlank { "custom-addon" }}.bloomplugin") },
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
                                viewModel.stageCompiledEditorDraftForInstall()
                                onOpenManager()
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
            SanctuarySectionCard(title = "PACKAGE IDENTITY & TEMPLATES") {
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
                    Text("Saved Drafts: ${drafts.joinToString { it.displayName }}", style = MaterialTheme.typography.labelSmall)
                }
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
            SanctuarySectionCard(title = "BLOCK PALETTE (TAP TO ADD)") {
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
                val filteredPalette = PluginVisualEditorEngine.paletteItems.filter { item ->
                    (session.paletteCategory == "All" || item.category == session.paletteCategory) &&
                        (session.paletteQuery.isBlank() ||
                            item.title.contains(session.paletteQuery, ignoreCase = true) ||
                            item.description.contains(session.paletteQuery, ignoreCase = true))
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filteredPalette.forEach { item ->
                        OutlinedButton(
                            onClick = { viewModel.addEditorPaletteItem(item) },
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
                    "DRAG-AND-DROP CANVAS (LONG-PRESS DRAG OR USE ARROWS)"
                } else {
                    "ACCESSIBLE OUTLINE / LINEAR TREE"
                }
            ) {
                if (orderedNodes.isEmpty()) {
                    Text(
                        text = "Canvas is empty — tap any block above to begin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    orderedNodes.forEachIndexed { idx, node ->
                        val isSelected = node.nodeId == session.selectedNodeId
                        var dragOffsetY by remember(node.nodeId, orderedNodes.size) { mutableFloatStateOf(0f) }
                        val spokenSummary = remember(node, idx, orderedNodes.size) {
                            PluginVisualEditorEngine.describeNodeForAccessibility(node, idx, orderedNodes.size)
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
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
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                if (isSelected) 2.dp else 1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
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
                                            Icons.Default.DragHandle,
                                            contentDescription = "Drag handle for ${node.title}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        Text("${idx + 1}.", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(node.title.ifBlank { "(Untitled block)" }, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            text = "${PluginNodeType.fromId(node.type)?.label ?: node.type} • ${node.capabilityRequired ?: "Display only"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { viewModel.moveEditorNodeByStep(node.nodeId, -1) },
                                        enabled = idx > 0,
                                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    ) { Icon(Icons.Default.ArrowUpward, contentDescription = "Move ${node.title} up") }
                                    IconButton(
                                        onClick = { viewModel.moveEditorNodeByStep(node.nodeId, 1) },
                                        enabled = idx < orderedNodes.lastIndex,
                                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    ) { Icon(Icons.Default.ArrowDownward, contentDescription = "Move ${node.title} down") }
                                    IconButton(
                                        onClick = { viewModel.duplicateEditorNode(node.nodeId) },
                                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    ) { Icon(Icons.Default.ContentCopy, contentDescription = "Copy ${node.title}") }
                                    IconButton(
                                        onClick = { viewModel.deleteEditorNode(node.nodeId) },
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
                SanctuarySectionCard(title = "INSPECTOR: ${sel.nodeId}") {
                    OutlinedTextField(
                        value = sel.title,
                        onValueChange = { viewModel.updateEditorNode(sel.copy(title = it)) },
                        isError = titleError != null,
                        supportingText = titleError?.let { err -> { Text(err) } },
                        label = { Text("Block Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = sel.body,
                        onValueChange = { viewModel.updateEditorNode(sel.copy(body = it)) },
                        label = { Text("Body / Guidance Text") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = sel.actionLabel,
                        onValueChange = { viewModel.updateEditorNode(sel.copy(actionLabel = it)) },
                        label = { Text("Action Button Label (if applicable)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (draft.document.variables.isNotEmpty()) {
                        Text("Target Variable:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            draft.document.variables.forEach { v ->
                                FilterChip(
                                    selected = sel.targetVariable == v.key,
                                    onClick = { viewModel.updateEditorNode(sel.copy(targetVariable = v.key)) },
                                    label = { Text("${v.key} (${v.type})", fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            SanctuarySectionCard(title = "TYPED VARIABLES & GRAPH CONNECTIONS") {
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
                        orderedNodes.take(4).forEach { n ->
                            FilterChip(
                                selected = connectFromId == n.nodeId,
                                onClick = { connectFromId = n.nodeId },
                                label = { Text("From: ${n.title.take(12)}", fontSize = 10.sp) }
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        orderedNodes.take(4).forEach { n ->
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

                if (session.issues.isNotEmpty()) {
                    HorizontalDivider()
                    session.issues.forEach { issue ->
                        Text(
                            text = "[${issue.severity.uppercase()} ${issue.code}] ${issue.message}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (issue.severity == "error") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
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
                                Button(
                                    onClick = onStageDraft,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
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


