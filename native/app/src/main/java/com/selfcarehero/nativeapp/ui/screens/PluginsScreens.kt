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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.selfcarehero.nativeapp.plugins.EditorCanvasMode
import com.selfcarehero.nativeapp.plugins.InstalledPluginRecord
import com.selfcarehero.nativeapp.plugins.PluginCapability
import com.selfcarehero.nativeapp.plugins.PluginLifecycleState
import com.selfcarehero.nativeapp.plugins.PluginNodeType
import com.selfcarehero.nativeapp.plugins.PluginRenderResult
import com.selfcarehero.nativeapp.plugins.PluginSimulationPreset
import com.selfcarehero.nativeapp.plugins.PluginValueType
import com.selfcarehero.nativeapp.plugins.PluginVariableDef
import com.selfcarehero.nativeapp.plugins.PluginVisualEditorEngine
import com.selfcarehero.nativeapp.plugins.ProtectedBoundaryRegistry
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
    val pendingReport by viewModel.pendingStagedPluginReport.collectAsState()
    val exportPreview by viewModel.pluginDataExportPreview.collectAsState()
    val hostProfile = viewModel.hostCompatibilityProfile
    val clipboard = LocalClipboardManager.current

    var backupImportText by rememberSaveable { mutableStateOf("") }
    var backupImportError by rememberSaveable { mutableStateOf<String?>(null) }
    var uninstallConfirmTarget by remember { mutableStateOf<InstalledPluginRecord?>(null) }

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
                            viewModel.importPluginDataOnlyJson(backupImportText)
                            backupImportText = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Restore Plugin Data") }
            }
        }
    }
}

@Composable
fun PluginDetailScreen(
    viewModel: SanctuaryViewModel,
    onOpenManager: () -> Unit,
    onNavigateRoute: (SanctuaryRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedId by viewModel.selectedPluginId.collectAsState()
    val bundle by viewModel.activePluginBundle.collectAsState()
    val renderResult by viewModel.activePluginRender.collectAsState()
    val instanceState by viewModel.activePluginState.collectAsState()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (selectedId == null || bundle == null || renderResult == null) {
            item {
                SanctuarySectionCard(
                    title = "NO ACTIVE PLUGIN SELECTED",
                    actionLabel = "Open Manager",
                    onAction = onOpenManager
                ) {
                    Text(
                        text = "Select an enabled plugin from the Plugins Manager to run it offline.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        } else {
            val activeBundle = bundle!!
            val activeRender = renderResult!!
            item {
                SanctuarySectionCard(
                    title = "${activeBundle.manifest.displayName} (v${activeBundle.manifest.version})",
                    actionLabel = "All Plugins",
                    onAction = onOpenManager
                ) {
                    Text(
                        text = activeBundle.manifest.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    PluginDeclarativeRenderer(
                        pluginId = activeBundle.manifest.pluginId,
                        renderResult = activeRender,
                        initialValues = instanceState?.values.orEmpty(),
                        onExecuteAction = { nodeId, inputs, cancelled ->
                            viewModel.executePluginNodeAction(
                                pluginId = activeBundle.manifest.pluginId,
                                nodeId = nodeId,
                                formInputs = inputs,
                                cancelled = cancelled,
                                onNavigateRoute = onNavigateRoute
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun PluginDeclarativeRenderer(
    pluginId: String,
    renderResult: PluginRenderResult,
    initialValues: Map<String, String>,
    onExecuteAction: (nodeId: String, inputs: Map<String, String>, cancelled: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val formDraft = remember(pluginId, initialValues) {
        mutableStateMapOf<String, String>().apply {
            putAll(renderResult.resolvedVariables)
            putAll(initialValues)
        }
    }
    var fieldError by rememberSaveable { mutableStateOf<String?>(null) }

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

        renderResult.visibleNodes.forEach { rendered ->
            val node = rendered.node
            val cardColor = when (node.themeToken) {
                "primary" -> MaterialTheme.colorScheme.primaryContainer
                "secondary" -> MaterialTheme.colorScheme.secondaryContainer
                "error" -> MaterialTheme.colorScheme.errorContainer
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
                        fontWeight = FontWeight.SemiBold
                    )
                    if (rendered.resolvedBody.isNotBlank()) {
                        Text(
                            text = rendered.resolvedBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Form fields
                    node.fields.forEach { field ->
                        val currentVal = formDraft[field.targetVariable].orEmpty()
                        if (field.valueType == PluginValueType.BOOLEAN.id) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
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
                        } else {
                            OutlinedTextField(
                                value = currentVal,
                                onValueChange = {
                                    formDraft[field.targetVariable] = it
                                    fieldError = null
                                },
                                label = { Text(field.label) },
                                placeholder = { if (field.placeholder.isNotBlank()) Text(field.placeholder) },
                                isError = fieldError != null && field.required && currentVal.isBlank(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (node.type == PluginNodeType.LIST.id) {
                        val items = renderResult.listItems[node.listVariable.orEmpty()].orEmpty()
                        if (items.isEmpty()) {
                            Text(
                                text = "No saved entries yet.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            items.take(6).forEach { entry ->
                                Text("• $entry", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    val hasAction = node.type in setOf(
                        PluginNodeType.FORM.id,
                        PluginNodeType.STATE_WRITE.id,
                        PluginNodeType.VARIABLE_SET.id,
                        PluginNodeType.HOST_ACTION.id,
                        PluginNodeType.NAVIGATE.id,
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
                                    if (missing != null) {
                                        fieldError = "${missing.label} is required"
                                    } else {
                                        onExecuteAction(node.nodeId, formDraft.toMap(), false)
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
                            color = MaterialTheme.colorScheme.error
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
        // Header + Undo/Redo/Save/Export/Install toolbar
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

                    // Mode toggle (Visual Drag & Drop vs Accessible Outline/List)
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

        // Starter Templates & Metadata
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
                    label = { Text("Plugin ID (lowercase letters, digits, dots)") },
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

        // Block Palette (Searchable + Category Filters)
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

        // Visual Drag-and-Drop Canvas OR Accessible Outline/List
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

        // Selected Block Inspector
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
                        label = { Text("Body / Template Text") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = sel.actionLabel,
                        onValueChange = { viewModel.updateEditorNode(sel.copy(actionLabel = it)) },
                        label = { Text("Action Button Label (if applicable)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (sel.type == PluginNodeType.NAVIGATE.id) {
                        Text("Approved Host Route:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ProtectedBoundaryRegistry.approvedHostNavigationRoutes.forEach { r ->
                                FilterChip(
                                    selected = sel.targetRoute == r,
                                    onClick = { viewModel.updateEditorNode(sel.copy(targetRoute = r)) },
                                    label = { Text(r, fontSize = 11.sp) }
                                )
                            }
                        }
                    }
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

        // Variables & Port Connections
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
                        PluginValueType.NUMBER.id,
                        PluginValueType.BOOLEAN.id,
                        PluginValueType.DURATION_MINUTES.id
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
                                    type = newVarType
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
                    Text("Connect Nodes (checked for cycles & port type compatibility):", style = MaterialTheme.typography.labelSmall)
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
                            onClick = { connectType = if (connectType == PluginValueType.TEXT.id) PluginValueType.NUMBER.id else PluginValueType.TEXT.id },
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

        // Deterministic Simulator Preview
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
}
