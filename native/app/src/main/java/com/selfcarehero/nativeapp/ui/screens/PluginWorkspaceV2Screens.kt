package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import com.selfcarehero.nativeapp.ui.components.CairnProgressTrack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.plugins.InstalledPluginWorkspaceV2
import com.selfcarehero.nativeapp.plugins.PluginPlacementOption
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceCapability
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceRuntimeState
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Json
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Package
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Runtime
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Templates
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Validator
import com.selfcarehero.nativeapp.plugins.ScopedCairnSnapshotForPlugin
import com.selfcarehero.nativeapp.plugins.WorkspaceBlockDef
import com.selfcarehero.nativeapp.plugins.WorkspaceBlockType
import com.selfcarehero.nativeapp.plugins.WorkspaceCollectionSchema
import com.selfcarehero.nativeapp.plugins.WorkspaceFieldSchema
import com.selfcarehero.nativeapp.plugins.WorkspaceFieldType
import com.selfcarehero.nativeapp.plugins.WorkspaceScreenDef
import com.selfcarehero.nativeapp.plugins.WorkspaceWorkflowDef
import com.selfcarehero.nativeapp.plugins.WorkspaceWorkflowStep
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.approvePluginV2CairnAction
import com.selfcarehero.nativeapp.ui.clearPluginV2ExportPreview
import com.selfcarehero.nativeapp.ui.confirmInstallPluginV2
import com.selfcarehero.nativeapp.ui.deletePluginV2OrphanedData
import com.selfcarehero.nativeapp.ui.dismissPendingPluginV2Import
import com.selfcarehero.nativeapp.ui.exportPluginV2Json
import com.selfcarehero.nativeapp.ui.loadInstalledPluginV2IntoBuilder
import com.selfcarehero.nativeapp.ui.navigatePluginV2Screen
import com.selfcarehero.nativeapp.ui.openPluginWorkspaceV2
import com.selfcarehero.nativeapp.ui.rejectPluginV2CairnAction
import com.selfcarehero.nativeapp.ui.rollbackPluginV2
import com.selfcarehero.nativeapp.ui.scopedCairnSnapshotForPluginV2
import com.selfcarehero.nativeapp.ui.setPluginV2Variable
import com.selfcarehero.nativeapp.ui.stagePluginV2DraftForReview
import com.selfcarehero.nativeapp.ui.stagePluginV2ImportJson
import com.selfcarehero.nativeapp.ui.startPluginV2TemplateInBuilder
import com.selfcarehero.nativeapp.ui.submitPluginV2FormOrWorkflow
import com.selfcarehero.nativeapp.ui.togglePluginV2Enabled
import com.selfcarehero.nativeapp.ui.uninstallPluginV2
import com.selfcarehero.nativeapp.ui.updatePluginV2BuilderDraft
import com.selfcarehero.nativeapp.ui.updatePluginV2Capabilities
import com.selfcarehero.nativeapp.ui.updatePluginV2Placements
import com.selfcarehero.nativeapp.ui.updatePluginV2SearchAndFilter
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlinx.coroutines.delay
import com.selfcarehero.nativeapp.domain.DateTimeUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PluginWorkspaceV2HubContent(
    viewModel: SanctuaryViewModel,
    onOpenWorkspaceRunner: (String) -> Unit,
    onOpenVisualStudio: () -> Unit,
    onSwitchToLegacyV1: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val clipboard = LocalClipboardManager.current
    val installed by viewModel.pluginV2Registry.collectAsState()
    val orphaned by viewModel.pluginV2OrphanedData.collectAsState()
    val pendingImport by viewModel.pendingPluginV2Import.collectAsState()
    val exportPreview by viewModel.pluginV2ExportJsonPreview.collectAsState()

    var showImportDialog by remember { mutableStateOf(false) }
    var importJsonInput by remember { mutableStateOf("") }
    var uninstallTarget by remember { mutableStateOf<InstalledPluginWorkspaceV2?>(null) }
    var manageAccessTarget by remember { mutableStateOf<InstalledPluginWorkspaceV2?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CairnCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Plugin workspaces & visual studio",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.emberText
                    )
                    Text(
                        text = "Build & Run Full Mini-Apps Inside Cairn",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Create multi-screen workspaces with validated collections, conditional workflows, and granular Cairn permissions — completely offline and strictly declarative (zero scripts or arbitrary code).",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CairnPrimaryButton(
                            onClick = {
                                viewModel.startPluginV2TemplateInBuilder("blank")
                                onOpenVisualStudio()
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Visual Studio")
                        }
                        CairnSecondaryButton(
                            onClick = { showImportDialog = true },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(CairnIcons.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import JSON")
                        }
                    }
                }
            }
        }

        // Installed Workspaces
        item {
            Text(
                text = "INSTALLED WORKSPACES (${installed.size})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = style.text2,
                modifier = Modifier.semantics { heading() }
            )
        }

        if (installed.isEmpty()) {
            item {
                CairnSunkenBox(contentPadding = PaddingValues(14.dp)) {
                    Text(
                        text = "No Plugin Workspaces installed yet. Pick a rich template below or build one visually from scratch.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
            }
        } else {
            items(installed, key = { it.pluginId }) { item ->
                CairnCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
                                Text(
                                    text = "v${item.version} · ${item.grantedCapabilities.size} permission(s) · ${item.activePlacements.size} placement(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.text2
                                )
                            }
                            Text(
                                text = if (item.enabled) "ENABLED" else "DISABLED",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                color = if (item.enabled) style.ok else style.warn
                            )
                        }
                        if (item.description.isNotBlank()) {
                            Text(item.description, style = MaterialTheme.typography.bodySmall, color = style.text2)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CairnPrimaryButton(
                                onClick = {
                                    viewModel.openPluginWorkspaceV2(item.pluginId)
                                    onOpenWorkspaceRunner(item.pluginId)
                                },
                                enabled = item.enabled,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Open Workspace") }
                            CairnSecondaryButton(
                                onClick = {
                                    viewModel.loadInstalledPluginV2IntoBuilder(item.pluginId)
                                    onOpenVisualStudio()
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Edit Visually") }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CairnSelectChip(
                                label = "Permissions & Placement",
                                selected = false,
                                onClick = { manageAccessTarget = item }
                            )
                            CairnSelectChip(
                                label = if (item.enabled) "Disable" else "Enable",
                                selected = !item.enabled,
                                onClick = { viewModel.togglePluginV2Enabled(item.pluginId, !item.enabled) }
                            )
                            CairnSelectChip(
                                label = "Export JSON",
                                selected = false,
                                onClick = { viewModel.exportPluginV2Json(item.pluginId) }
                            )
                            if (item.hasRollbackSnapshot) {
                                CairnSelectChip(
                                    label = "Rollback to v${item.previousVersion ?: "prev"}",
                                    selected = false,
                                    isEmberHighlight = true,
                                    onClick = { viewModel.rollbackPluginV2(item.pluginId) }
                                )
                            }
                            CairnSelectChip(
                                label = "Uninstall",
                                selected = false,
                                onClick = { uninstallTarget = item }
                            )
                        }
                    }
                }
            }
        }

        // Rich Multi-Screen Templates
        item {
            Text(
                text = "Starter workspace templates",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = style.text2,
                modifier = Modifier.semantics { heading() }
            )
        }
        items(
            listOf(
                Triple("study", "Connected Study Workspace", PluginWorkspaceV2Templates.connectedStudyWorkspace()),
                Triple("life_system", "Personal Life System", PluginWorkspaceV2Templates.personalLifeSystemWorkspace()),
                Triple("recovery", "Recovery & Routine Companion", PluginWorkspaceV2Templates.recoveryRoutineCompanion())
            ),
            key = { it.first }
        ) { (templateKey, title, templatePkg) ->
            CairnCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                    Text(templatePkg.description, style = MaterialTheme.typography.bodySmall, color = style.text2)
                    Text(
                        text = "${templatePkg.screens.size} screens · ${templatePkg.collections.size} collections · ${templatePkg.workflows.size} workflows",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = CairnMonoFamily,
                        color = style.emberText
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CairnPrimaryButton(
                            onClick = { viewModel.stagePluginV2DraftForReview(templatePkg) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Review & Install") }
                        CairnSecondaryButton(
                            onClick = {
                                viewModel.startPluginV2TemplateInBuilder(templateKey)
                                onOpenVisualStudio()
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Customize Visually") }
                    }
                }
            }
        }

        if (orphaned.isNotEmpty()) {
            item {
                Text(
                    text = "Preserved data from uninstalled plugins",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.warn
                )
            }
            items(orphaned, key = { it.pluginId }) { orp ->
                CairnSunkenBox(contentPadding = PaddingValues(12.dp)) {
                    Text(
                        text = "${orp.pluginName} (${orp.recordCount} preserved record(s))",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = "Reinstalling ${orp.pluginId} can reuse these records, or you can permanently delete them.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    CairnSecondaryButton(
                        onClick = { viewModel.deletePluginV2OrphanedData(orp.pluginId) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Permanently Delete Preserved Data", color = style.danger) }
                }
            }
        }

        item {
            CairnSecondaryButton(
                onClick = onSwitchToLegacyV1,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text("Manage Legacy v1 Packages & Appearance Packs") }
        }
    }

    // Reviewed JSON Import Dialog
    if (showImportDialog) {
        Dialog(onDismissRequest = { showImportDialog = false }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surfaceRaised,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().imePadding().padding(16.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Import Declarative Plugin JSON", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                    Text(
                        "Paste an exported Plugin Workspace v2 JSON package. Cairn validates every screen, workflow, and permission difference before anything is installed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    OutlinedTextField(
                        value = importJsonInput,
                        onValueChange = { importJsonInput = it },
                        label = { Text("Plugin Workspace v2 JSON") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(
                            onClick = { importJsonInput = clipboard.getText()?.text.orEmpty() },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Paste") }
                        CairnPrimaryButton(
                            onClick = {
                                viewModel.stagePluginV2ImportJson(importJsonInput)
                                showImportDialog = false
                                importJsonInput = ""
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Review & Validate") }
                    }
                }
            }
        }
    }

    // Permission Diff & Placement Install Review Dialog
    val staged = pendingImport
    if (staged != null) {
        val (pkg, report, diff) = staged
        var chosenCaps by remember(pkg.pluginId, pkg.versionCode) {
            mutableStateOf(
                (pkg.requestedCapabilities.filter { PluginWorkspaceCapability.fromId(it) != null } + PluginWorkspaceCapability.PLUGIN_STORAGE.id).toSet()
            )
        }
        var chosenPlacements by remember(pkg.pluginId, pkg.versionCode) {
            mutableStateOf(pkg.placements.toSet().ifEmpty { setOf(PluginPlacementOption.DEDICATED_SCREEN.id) })
        }
        Dialog(onDismissRequest = { viewModel.dismissPendingPluginV2Import() }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surfaceRaised,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (diff.isUpdate) "Review Update: ${pkg.name}" else "Review Install: ${pkg.name}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = if (diff.isUpdate) {
                            "Updating v${diff.previousVersion} -> v${diff.incomingVersion}. A rollback snapshot will be saved automatically."
                        } else {
                            "Version ${pkg.version} · ${pkg.screens.size} screen(s) · ${pkg.collections.size} collection(s)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    if (!report.valid) {
                        report.issues.filter { it.severity == "error" }.forEach { issue ->
                            Text("• ${issue.headline}: ${issue.fixHint}", style = MaterialTheme.typography.bodySmall, color = style.danger)
                        }
                    }
                    if (diff.addedCapabilities.isNotEmpty()) {
                        Text("New permissions requested", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.warn)
                        diff.addedCapabilities.forEach { capId ->
                            val cap = PluginWorkspaceCapability.fromId(capId)
                            Text("• + ${cap?.label ?: capId}: ${cap?.description ?: ""}", style = MaterialTheme.typography.bodySmall, color = style.text)
                        }
                    }
                    if (diff.hardDeniedCapabilities.isNotEmpty()) {
                        Text(
                            text = "Permanently blocked capabilities stripped: ${diff.hardDeniedCapabilities.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.danger
                        )
                    }
                    Text("Granted capabilities (toggle to allow/deny)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        pkg.requestedCapabilities.distinct().mapNotNull { PluginWorkspaceCapability.fromId(it) }.forEach { cap ->
                            val granted = cap.id in chosenCaps
                            CairnSelectChip(
                                label = cap.label,
                                selected = granted,
                                isEmberHighlight = cap.isWrite,
                                onClick = {
                                    if (cap == PluginWorkspaceCapability.PLUGIN_STORAGE) return@CairnSelectChip
                                    chosenCaps = if (granted) chosenCaps - cap.id else chosenCaps + cap.id
                                }
                            )
                        }
                    }
                    Text("Where should this plugin appear?", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PluginPlacementOption.entries.forEach { pl ->
                            val active = pl.id in chosenPlacements
                            CairnSelectChip(
                                label = pl.label,
                                selected = active,
                                onClick = {
                                    chosenPlacements = if (active) chosenPlacements - pl.id else chosenPlacements + pl.id
                                }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(
                            onClick = { viewModel.dismissPendingPluginV2Import() },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                viewModel.confirmInstallPluginV2(
                                    approvedCapabilities = chosenCaps.toList(),
                                    selectedPlacements = chosenPlacements.toList().ifEmpty { listOf(PluginPlacementOption.DEDICATED_SCREEN.id) }
                                )
                            },
                            enabled = report.valid,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text(if (diff.isUpdate) "Approve Update" else "Install Plugin") }
                    }
                }
            }
        }
    }

    // Live Permissions & Placement Manager Dialog
    val accessTarget = manageAccessTarget
    if (accessTarget != null) {
        var liveCaps by remember(accessTarget.pluginId) { mutableStateOf(accessTarget.grantedCapabilities.toSet()) }
        var livePlacements by remember(accessTarget.pluginId) { mutableStateOf(accessTarget.activePlacements.toSet()) }
        Dialog(onDismissRequest = { manageAccessTarget = null }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surfaceRaised,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Permissions & Placement · ${accessTarget.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                    Text("Revoke any Cairn access at any time. Private journals, PIN, credentials, and phone alarms are always inaccessible.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PluginWorkspaceCapability.entries.forEach { cap ->
                            val on = cap.id in liveCaps
                            CairnSelectChip(
                                label = cap.label,
                                selected = on,
                                isEmberHighlight = cap.isWrite,
                                onClick = {
                                    if (cap == PluginWorkspaceCapability.PLUGIN_STORAGE) return@CairnSelectChip
                                    liveCaps = if (on) liveCaps - cap.id else liveCaps + cap.id
                                }
                            )
                        }
                    }
                    HorizontalDivider(color = style.line)
                    Text("Placements", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PluginPlacementOption.entries.forEach { pl ->
                            val on = pl.id in livePlacements
                            CairnSelectChip(
                                label = pl.label,
                                selected = on,
                                onClick = { livePlacements = if (on) livePlacements - pl.id else livePlacements + pl.id }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(
                            onClick = { manageAccessTarget = null },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Close") }
                        CairnPrimaryButton(
                            onClick = {
                                viewModel.updatePluginV2Capabilities(accessTarget.pluginId, liveCaps.toList())
                                viewModel.updatePluginV2Placements(accessTarget.pluginId, livePlacements.toList())
                                manageAccessTarget = null
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Save Access") }
                    }
                }
            }
        }
    }

    // Explicit Uninstall Data Retention Choice Dialog
    val uTarget = uninstallTarget
    if (uTarget != null) {
        Dialog(onDismissRequest = { uninstallTarget = null }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surfaceRaised,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Uninstall ${uTarget.name}?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                    Text("Choose what should happen to the records saved inside this plugin. Cairn never deletes plugin data without asking.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                    CairnPrimaryButton(
                        onClick = {
                            viewModel.uninstallPluginV2(uTarget.pluginId, keepData = true)
                            uninstallTarget = null
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Uninstall & Keep My Data") }
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.uninstallPluginV2(uTarget.pluginId, keepData = false)
                            uninstallTarget = null
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Uninstall & Delete Plugin Data", color = style.danger) }
                    CairnSecondaryButton(
                        onClick = { uninstallTarget = null },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Cancel") }
                }
            }
        }
    }

    // Exported JSON Preview Dialog
    if (!exportPreview.isNullOrBlank()) {
        Dialog(onDismissRequest = { viewModel.clearPluginV2ExportPreview() }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surfaceRaised,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Exported Plugin Package", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                    Text(exportPreview.orEmpty().take(2400), style = MaterialTheme.typography.bodySmall, fontFamily = CairnMonoFamily, color = style.text2)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnPrimaryButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(exportPreview.orEmpty()))
                                viewModel.showToast("Copied plugin JSON")
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Copy JSON") }
                        CairnSecondaryButton(
                            onClick = { viewModel.clearPluginV2ExportPreview() },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Close") }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PluginWorkspaceV2StudioScreen(
    viewModel: SanctuaryViewModel,
    onOpenHub: () -> Unit,
    onSwitchToLegacyEditor: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val draft by viewModel.pluginV2BuilderDraft.collectAsState()
    val validation = remember(draft) { PluginWorkspaceV2Validator.validate(draft) }
    val errorIssues = remember(validation) { validation.issues.filter { it.severity == "error" } }

    var activeTab by rememberSaveable { mutableStateOf("screens") } // screens | data | workflows | access | preview
    var selectedScreenId by remember(draft.pluginId) {
        mutableStateOf(draft.screens.firstOrNull()?.id ?: "dashboard")
    }
    var previewPreset by remember { mutableStateOf("populated") }
    var previewState by remember(draft.pluginId, previewPreset, draft.screens.size, draft.collections.size) {
        mutableStateOf(PluginWorkspaceV2Runtime.buildSamplePreviewState(draft, previewPreset))
    }
    var showAdvancedEditor by remember { mutableStateOf(false) }
    var advancedJsonText by remember(draft) {
        mutableStateOf(PluginWorkspaceV2Json.json.encodeToString(PluginWorkspaceV2Package.serializer(), draft))
    }
    var newScreenTitle by remember { mutableStateOf("") }
    var newCollectionName by remember { mutableStateOf("") }
    var newFieldLabel by remember { mutableStateOf("") }
    var newFieldType by remember { mutableStateOf(WorkspaceFieldType.TEXT.id) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Studio header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Visual plugin studio", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.emberText)
                Text(
                    text = draft.name.ifBlank { "Untitled Workspace" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CairnSecondaryButton(
                    onClick = onOpenHub,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Hub") }
                CairnPrimaryButton(
                    onClick = {
                        viewModel.stagePluginV2DraftForReview(draft)
                        onOpenHub()
                    },
                    enabled = validation.valid,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Install") }
            }
        }

        // Plain-language error coach
        if (errorIssues.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(style.controlCorner),
                color = style.dangerSoft,
                border = BorderStroke(1.dp, style.danger),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${errorIssues.size} issue(s) to fix before installing",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = style.danger
                    )
                    errorIssues.take(3).forEach { issue ->
                        Text("• ${issue.headline} — ${issue.fixHint}", style = MaterialTheme.typography.bodySmall, color = style.text)
                    }
                }
            }
        }

        // 5 Visual Builder Tabs
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "screens" to "Screens",
                "data" to "Data & Links",
                "workflows" to "Workflows",
                "access" to "Placement & Access",
                "preview" to "Live Preview"
            ).forEach { (id, label) ->
                val isSelected = activeTab == id
                CairnSelectChip(
                    label = label,
                    selected = isSelected,
                    isEmberHighlight = true,
                    onClick = { activeTab = id },
                    modifier = Modifier.semantics {
                        role = Role.Tab
                        selected = isSelected
                    }
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (activeTab) {
                "screens" -> {
                    CairnCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = draft.name,
                                onValueChange = { v -> viewModel.updatePluginV2BuilderDraft { it.copy(name = v) } },
                                label = { Text("Plugin Workspace Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = draft.description,
                                onValueChange = { v -> viewModel.updatePluginV2BuilderDraft { it.copy(description = v) } },
                                label = { Text("What does this workspace help you do?") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Text("SCREENS (${draft.screens.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        draft.screens.forEach { scr ->
                            CairnSelectChip(
                                label = scr.title,
                                selected = scr.id == selectedScreenId,
                                isEmberHighlight = true,
                                onClick = { selectedScreenId = scr.id }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newScreenTitle,
                            onValueChange = { newScreenTitle = it },
                            label = { Text("Add screen (e.g. Library, Settings)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        CairnPrimaryButton(
                            onClick = {
                                val title = newScreenTitle.trim()
                                if (title.isNotBlank()) {
                                    val newId = title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "screen_${draft.screens.size + 1}" }
                                    viewModel.updatePluginV2BuilderDraft {
                                        it.copy(screens = it.screens + WorkspaceScreenDef(id = newId, title = title))
                                    }
                                    selectedScreenId = newId
                                    newScreenTitle = ""
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Add") }
                    }

                    val activeScreen = draft.screens.firstOrNull { it.id == selectedScreenId } ?: draft.screens.firstOrNull()
                    if (activeScreen != null) {
                        Text("ADD VISUAL BLOCK TO '${activeScreen.title.uppercase()}'", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            WorkspaceBlockType.entries.forEach { bt ->
                                CairnSelectChip(
                                    label = "+ ${bt.label}",
                                    selected = false,
                                    onClick = {
                                        val firstCol = draft.collections.firstOrNull()?.id.orEmpty()
                                        val firstWf = draft.workflows.firstOrNull()?.id.orEmpty()
                                        val firstVar = draft.variables.firstOrNull()?.key.orEmpty()
                                        val newBlock = WorkspaceBlockDef(
                                            id = DateTimeUtils.nextUniqueId("blk"),
                                            type = bt.id,
                                            title = bt.label,
                                            collectionId = if (bt in setOf(WorkspaceBlockType.FORM, WorkspaceBlockType.RECORD_LIST, WorkspaceBlockType.SEARCH_FILTER_BAR)) firstCol else "",
                                            workflowId = if (bt in setOf(WorkspaceBlockType.FORM, WorkspaceBlockType.ACTION_BUTTON)) firstWf else "",
                                            variableKey = if (bt in setOf(WorkspaceBlockType.METRIC_SUMMARY, WorkspaceBlockType.PROGRESS_BAR)) firstVar else "",
                                            targetScreenId = if (bt == WorkspaceBlockType.NAV_LINK) draft.screens.firstOrNull()?.id.orEmpty() else "",
                                            actionLabel = if (bt == WorkspaceBlockType.FORM) "Save" else if (bt == WorkspaceBlockType.ACTION_BUTTON) "Run" else ""
                                        )
                                        viewModel.updatePluginV2BuilderDraft { pkg ->
                                            pkg.copy(
                                                screens = pkg.screens.map { s ->
                                                    if (s.id == activeScreen.id) s.copy(blocks = s.blocks + newBlock) else s
                                                }
                                            )
                                        }
                                    }
                                )
                            }
                        }

                        activeScreen.blocks.forEachIndexed { idx, blk ->
                            CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${idx + 1}. ${blk.title} (${WorkspaceBlockType.fromId(blk.type)?.label ?: blk.type})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (idx > 0) {
                                            CairnSelectChip(label = "Up", selected = false, onClick = {
                                                viewModel.updatePluginV2BuilderDraft { pkg ->
                                                    pkg.copy(screens = pkg.screens.map { s ->
                                                        if (s.id != activeScreen.id) s
                                                        else {
                                                            val list = s.blocks.toMutableList()
                                                            if (idx in 1 until list.size) {
                                                                val moved = list.removeAt(idx)
                                                                list.add(idx - 1, moved)
                                                            }
                                                            s.copy(blocks = list)
                                                        }
                                                    })
                                                }
                                            })
                                        }
                                        CairnSelectChip(label = "Remove", selected = false, onClick = {
                                            viewModel.updatePluginV2BuilderDraft { pkg ->
                                                pkg.copy(screens = pkg.screens.map { s ->
                                                    if (s.id == activeScreen.id) s.copy(blocks = s.blocks.filterNot { it.id == blk.id }) else s
                                                })
                                            }
                                        })
                                    }
                                }
                                OutlinedTextField(
                                    value = blk.title,
                                    onValueChange = { nextTitle ->
                                        viewModel.updatePluginV2BuilderDraft { pkg ->
                                            pkg.copy(screens = pkg.screens.map { s ->
                                                if (s.id != activeScreen.id) s
                                                else s.copy(blocks = s.blocks.map { b -> if (b.id == blk.id) b.copy(title = nextTitle) else b })
                                            })
                                        }
                                    },
                                    label = { Text("Block title") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                "data" -> {
                    Text("PLUGIN-OWNED COLLECTIONS (${draft.collections.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newCollectionName,
                            onValueChange = { newCollectionName = it },
                            label = { Text("New collection (e.g. Study Notes)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        CairnPrimaryButton(
                            onClick = {
                                val name = newCollectionName.trim()
                                if (name.isNotBlank()) {
                                    val cid = name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "col_${draft.collections.size + 1}" }
                                    val col = WorkspaceCollectionSchema(
                                        id = cid,
                                        name = name,
                                        primaryDisplayField = "title",
                                        searchableFields = listOf("title"),
                                        fields = listOf(WorkspaceFieldSchema(key = "title", label = "Title", type = WorkspaceFieldType.TEXT.id, required = true))
                                    )
                                    viewModel.updatePluginV2BuilderDraft { it.copy(collections = it.collections + col) }
                                    newCollectionName = ""
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Add") }
                    }
                    draft.collections.forEach { col ->
                        CairnCard {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${col.name} (${col.fields.size} fields)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                                col.fields.forEach { f ->
                                    val linkNote = when (f.type) {
                                        WorkspaceFieldType.RELATION_CAIRN.id -> " -> Cairn: ${f.targetCairnArea ?: "goals"}"
                                        WorkspaceFieldType.RELATION_COLLECTION.id -> " -> Collection: ${f.targetCollectionId ?: ""}"
                                        else -> ""
                                    }
                                    Text(
                                        text = "• ${f.label} (${WorkspaceFieldType.fromId(f.type)?.label ?: f.type}${if (f.required) ", required" else ""}$linkNote)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = style.text2
                                    )
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        WorkspaceFieldType.TEXT,
                                        WorkspaceFieldType.NUMBER,
                                        WorkspaceFieldType.CHOICE,
                                        WorkspaceFieldType.DURATION_MINUTES,
                                        WorkspaceFieldType.RELATION_CAIRN
                                    ).forEach { ft ->
                                        CairnSelectChip(
                                            label = ft.label,
                                            selected = newFieldType == ft.id,
                                            onClick = { newFieldType = ft.id }
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = newFieldLabel,
                                        onValueChange = { newFieldLabel = it },
                                        label = { Text("Add field label") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    CairnSecondaryButton(
                                        onClick = {
                                            val lbl = newFieldLabel.trim()
                                            if (lbl.isNotBlank()) {
                                                val fKey = lbl.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "field_${col.fields.size + 1}" }
                                                val newField = WorkspaceFieldSchema(
                                                    key = fKey,
                                                    label = lbl,
                                                    type = newFieldType,
                                                    targetCairnArea = if (newFieldType == WorkspaceFieldType.RELATION_CAIRN.id) "goals" else null,
                                                    options = if (newFieldType == WorkspaceFieldType.CHOICE.id) listOf("Option A", "Option B") else emptyList()
                                                )
                                                viewModel.updatePluginV2BuilderDraft { pkg ->
                                                    pkg.copy(collections = pkg.collections.map { c ->
                                                        if (c.id == col.id) c.copy(fields = c.fields + newField) else c
                                                    })
                                                }
                                                newFieldLabel = ""
                                            }
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("+ Field") }
                                }
                            }
                        }
                    }
                }

                "workflows" -> {
                    Text("DECLARATIVE WORKFLOWS (${draft.workflows.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    Text(
                        text = "Connect forms, buttons, conditions, calculations, aggregations, screen navigation, and approved Cairn actions — without writing scripts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    draft.workflows.forEach { wf ->
                        CairnCard {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(wf.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                                Text(
                                    text = "Trigger: ${wf.triggerType.replace('_', ' ')} · ${wf.steps.size} step(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.emberText
                                )
                                wf.steps.forEachIndexed { idx, step ->
                                    Text(
                                        text = "${idx + 1}. [${step.type}] ${step.label.ifBlank { step.stepId }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = style.text2
                                    )
                                }
                            }
                        }
                    }
                    CairnSecondaryButton(
                        onClick = {
                            val colId = draft.collections.firstOrNull()?.id ?: "items"
                            val wfId = "wf_${draft.workflows.size + 1}"
                            val newWf = WorkspaceWorkflowDef(
                                id = wfId,
                                name = "Save & Count (${draft.workflows.size + 1})",
                                triggerType = "form_submit",
                                steps = listOf(
                                    WorkspaceWorkflowStep(stepId = "${wfId}_save", type = "save_record", label = "Save form entry", collectionId = colId),
                                    WorkspaceWorkflowStep(stepId = "${wfId}_msg", type = "show_message", label = "Confirm saved", valueTemplate = "Saved successfully")
                                )
                            )
                            viewModel.updatePluginV2BuilderDraft { it.copy(workflows = it.workflows + newWf) }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("+ Add Save & Notify Workflow") }
                }

                "access" -> {
                    Text("Where this plugin can appear", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PluginPlacementOption.entries.forEach { pl ->
                            val selected = pl.id in draft.placements
                            CairnSelectChip(
                                label = pl.label,
                                selected = selected,
                                isEmberHighlight = true,
                                onClick = {
                                    viewModel.updatePluginV2BuilderDraft { pkg ->
                                        val next = if (selected) pkg.placements - pl.id else pkg.placements + pl.id
                                        pkg.copy(placements = next.ifEmpty { listOf(PluginPlacementOption.DEDICATED_SCREEN.id) })
                                    }
                                }
                            )
                        }
                    }
                    HorizontalDivider(color = style.line)
                    Text("Requested Cairn capabilities (user must grant at install)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PluginWorkspaceCapability.entries.forEach { cap ->
                            val requested = cap.id in draft.requestedCapabilities
                            CairnSelectChip(
                                label = cap.label,
                                selected = requested,
                                isEmberHighlight = cap.isWrite,
                                onClick = {
                                    if (cap == PluginWorkspaceCapability.PLUGIN_STORAGE) return@CairnSelectChip
                                    viewModel.updatePluginV2BuilderDraft { pkg ->
                                        val next = if (requested) pkg.requestedCapabilities - cap.id else pkg.requestedCapabilities + cap.id
                                        pkg.copy(requestedCapabilities = (next + PluginWorkspaceCapability.PLUGIN_STORAGE.id).distinct())
                                    }
                                }
                            )
                        }
                    }
                    CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                        Text(
                            text = "Permanently blocked for all plugins: private journal entries, PIN/security data, passwords/API keys, phone alarm internals, network access, and executable code.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                    HorizontalDivider(color = style.line)
                    CairnSecondaryButton(
                        onClick = { showAdvancedEditor = !showAdvancedEditor },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text(if (showAdvancedEditor) "Hide Advanced Structured Editor" else "Open Advanced Structured Editor (Optional)") }
                    if (showAdvancedEditor) {
                        OutlinedTextField(
                            value = advancedJsonText,
                            onValueChange = { advancedJsonText = it },
                            label = { Text("Declarative Plugin JSON (Advanced)") },
                            minLines = 6,
                            maxLines = 14,
                            modifier = Modifier.fillMaxWidth()
                        )
                        CairnPrimaryButton(
                            onClick = {
                                runCatching {
                                    PluginWorkspaceV2Json.json.decodeFromString(PluginWorkspaceV2Package.serializer(), advancedJsonText)
                                }.onSuccess { decoded ->
                                    viewModel.updatePluginV2BuilderDraft { decoded }
                                    viewModel.showToast("Applied structured JSON changes")
                                }.onFailure { err ->
                                    viewModel.showToast("Invalid JSON: ${err.message?.take(80)}")
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Apply Structured Changes") }
                    }
                    CairnSecondaryButton(
                        onClick = onSwitchToLegacyEditor,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Switch to Legacy v1 Builder") }
                }

                "preview" -> {
                    Surface(
                        shape = RoundedCornerShape(style.controlCorner),
                        color = style.warnSoft,
                        border = BorderStroke(1.dp, style.warn),
                        tonalElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Live runtime preview · sample data only (real data untouched)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.warn
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("populated" to "Sample Data", "empty" to "Empty State", "denied" to "Denied Permissions").forEach { (id, lbl) ->
                                    CairnSelectChip(
                                        label = lbl,
                                        selected = previewPreset == id,
                                        isEmberHighlight = true,
                                        onClick = { previewPreset = id }
                                    )
                                }
                            }
                        }
                    }

                    val grantedInPreview = if (previewPreset == "denied") {
                        setOf(PluginWorkspaceCapability.PLUGIN_STORAGE.id)
                    } else {
                        draft.requestedCapabilities.toSet()
                    }
                    PluginWorkspaceV2RuntimeView(
                        pkg = draft,
                        runtimeState = previewState,
                        grantedCapabilities = grantedInPreview,
                        scopedCairn = ScopedCairnSnapshotForPlugin(
                            goals = listOf(com.selfcarehero.nativeapp.plugins.ScopedCairnEntityOption("goals", "sample_goal_1", "Sample Goal: Master Systems Design")),
                            habitsAndRoutines = listOf(com.selfcarehero.nativeapp.plugins.ScopedCairnEntityOption("habits_routines", "sample_hab_1", "Sample Habit: Deep Reading"))
                        ),
                        onNavigateScreen = { scrId -> previewState = previewState.copy(activeScreenId = scrId) },
                        onSearchFilterChange = { q, fField, fVal ->
                            val nextF = previewState.activeFilters.toMutableMap()
                            if (!fField.isNullOrBlank()) {
                                if (fVal.isNullOrBlank() || fVal == "All") nextF.remove(fField) else nextF[fField] = fVal
                            }
                            previewState = previewState.copy(activeSearchQuery = q, activeFilters = nextF)
                        },
                        onVariableChange = { k, v -> previewState = previewState.copy(variables = previewState.variables + (k to v)) },
                        onTriggerWorkflow = { wfId, colId, inputs ->
                            val wf = draft.workflows.firstOrNull { it.id == wfId }
                            if (wf != null) {
                                val res = PluginWorkspaceV2Runtime.executeWorkflow(
                                    pkg = draft,
                                    workflow = wf,
                                    state = previewState,
                                    grantedCapabilities = grantedInPreview,
                                    inputs = inputs
                                )
                                previewState = res.nextState
                                val msg = res.messages.firstOrNull() ?: res.blockedPermissionNotices.firstOrNull() ?: "Preview workflow ran"
                                viewModel.showToast("[Sample Preview] $msg")
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PluginWorkspaceV2RunnerScreen(
    viewModel: SanctuaryViewModel,
    onOpenHub: () -> Unit,
    onOpenVisualStudio: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val activePkg by viewModel.activePluginV2Package.collectAsState()
    val activeState by viewModel.activePluginV2State.collectAsState()
    val registry by viewModel.pluginV2Registry.collectAsState()
    val pendingActions by viewModel.pendingPluginV2CairnActions.collectAsState()

    val pkg = activePkg
    val state = activeState
    val installed = pkg?.let { p -> registry.firstOrNull { it.pluginId == p.pluginId } }

    if (pkg == null || state == null || installed == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("No active Plugin Workspace selected.", style = MaterialTheme.typography.titleMedium, color = style.text)
            CairnPrimaryButton(onClick = onOpenHub, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Open Plugin Hub")
            }
        }
        return
    }

    val scopedCairn = remember(installed.grantedCapabilities, viewModel.appState.collectAsState().value) {
        viewModel.scopedCairnSnapshotForPluginV2(pkg.pluginId)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("PLUGIN WORKSPACE · v${pkg.version}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.emberText)
                Text(pkg.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = style.text, modifier = Modifier.semantics { heading() })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CairnSecondaryButton(
                    onClick = {
                        viewModel.loadInstalledPluginV2IntoBuilder(pkg.pluginId)
                        onOpenVisualStudio()
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Edit") }
                CairnSecondaryButton(
                    onClick = onOpenHub,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Hub") }
            }
        }

        // Pending Cairn Write Confirmations from Plugin Workflows
        val pluginPending = pendingActions.filter { it.pluginId == pkg.pluginId }
        if (pluginPending.isNotEmpty()) {
            pluginPending.forEach { act ->
                Surface(
                    shape = RoundedCornerShape(style.controlCorner),
                    color = style.warnSoft,
                    border = BorderStroke(1.dp, style.warn),
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Confirm Cairn action", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.warn)
                        Text(act.summary, style = MaterialTheme.typography.bodySmall, color = style.text)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            CairnPrimaryButton(
                                onClick = { viewModel.approvePluginV2CairnAction(act.actionId) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Approve") }
                            CairnSecondaryButton(
                                onClick = { viewModel.rejectPluginV2CairnAction(act.actionId) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Decline") }
                        }
                    }
                }
            }
        }

        PluginWorkspaceV2RuntimeView(
            pkg = pkg,
            runtimeState = state,
            grantedCapabilities = installed.grantedCapabilities.toSet(),
            scopedCairn = scopedCairn,
            onNavigateScreen = { targetId -> viewModel.navigatePluginV2Screen(pkg.pluginId, targetId) },
            onSearchFilterChange = { q, fField, fVal -> viewModel.updatePluginV2SearchAndFilter(pkg.pluginId, q, fField, fVal) },
            onVariableChange = { k, v -> viewModel.setPluginV2Variable(pkg.pluginId, k, v) },
            onTriggerWorkflow = { wfId, colId, inputs ->
                viewModel.submitPluginV2FormOrWorkflow(pkg.pluginId, wfId, colId, inputs)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PluginWorkspaceV2RuntimeView(
    pkg: PluginWorkspaceV2Package,
    runtimeState: PluginWorkspaceRuntimeState,
    grantedCapabilities: Set<String>,
    scopedCairn: ScopedCairnSnapshotForPlugin,
    onNavigateScreen: (String) -> Unit,
    onSearchFilterChange: (String, String?, String?) -> Unit,
    onVariableChange: (String, String) -> Unit,
    onTriggerWorkflow: (workflowId: String, collectionId: String, inputs: Map<String, String>) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val activeScreen = pkg.screens.firstOrNull { it.id == runtimeState.activeScreenId } ?: pkg.screens.firstOrNull()

    // Multi-screen navigation bar
    if (pkg.screens.size > 1) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            pkg.screens.forEach { scr ->
                val isSelected = scr.id == activeScreen?.id
                CairnSelectChip(
                    label = scr.title,
                    selected = isSelected,
                    isEmberHighlight = true,
                    onClick = { onNavigateScreen(scr.id) },
                    modifier = Modifier.semantics {
                        role = Role.Tab
                        selected = isSelected
                    }
                )
            }
        }
    }

    if (activeScreen == null) {
        Text("This workspace has no screens yet.", style = MaterialTheme.typography.bodySmall, color = style.text2)
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        activeScreen.blocks.forEach { block ->
            if (block.visibleWhen != null && !PluginWorkspaceV2Runtime.evaluateCondition(block.visibleWhen, runtimeState.variables, emptyMap())) {
                return@forEach
            }
            when (block.type) {
                WorkspaceBlockType.METRIC_SUMMARY.id -> {
                    val value = runtimeState.variables[block.variableKey] ?: "0"
                    CairnCard {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(block.title, style = MaterialTheme.typography.labelLarge, color = style.text2)
                            Text(
                                text = "$value ${block.unitLabel}".trim(),
                                style = MaterialTheme.typography.headlineMedium,
                                fontFamily = CairnMonoFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = style.emberText
                            )
                            if (block.subtitle.isNotBlank()) {
                                Text(block.subtitle, style = MaterialTheme.typography.bodySmall, color = style.text2)
                            }
                        }
                    }
                }
                WorkspaceBlockType.PROGRESS_BAR.id -> {
                    val current = runtimeState.variables[block.variableKey]?.toFloatOrNull() ?: 0f
                    val maxVal = (runtimeState.variables[block.targetMaxVariable]?.toFloatOrNull() ?: 100f).coerceAtLeast(1f)
                    val ratio = (current / maxVal).coerceIn(0f, 1f)
                    CairnCard {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(block.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                                Text("${(ratio * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, fontFamily = CairnMonoFamily, color = style.emberText)
                            }
                            CairnProgressTrack(
                                progress = ratio,
                                modifier = Modifier.fillMaxWidth(),
                                indicatorColor = style.ember,
                                trackColor = style.surfaceSunken
                            )
                        }
                    }
                }
                WorkspaceBlockType.CARD.id -> {
                    CairnSunkenBox(contentPadding = PaddingValues(12.dp)) {
                        Text(block.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                        val body = PluginWorkspaceV2Runtime.interpolateTemplate(block.body, runtimeState.variables, emptyMap())
                        if (body.isNotBlank()) {
                            Text(body, style = MaterialTheme.typography.bodySmall, color = style.text2)
                        }
                    }
                }
                WorkspaceBlockType.FORM.id -> {
                    val schema = pkg.collections.firstOrNull { it.id == block.collectionId }
                    if (schema != null) {
                        val fieldValues = remember(block.id, schema.id) {
                            mutableStateMapOf<String, String>().apply {
                                schema.fields.forEach { f -> put(f.key, f.defaultValue) }
                            }
                        }
                        CairnCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(block.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                                schema.fields.forEach { field ->
                                    when (field.type) {
                                        WorkspaceFieldType.CHOICE.id -> {
                                            Text(field.label, style = MaterialTheme.typography.labelMedium, color = style.text2)
                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                field.options.forEach { opt ->
                                                    CairnSelectChip(
                                                        label = opt,
                                                        selected = fieldValues[field.key] == opt,
                                                        isEmberHighlight = true,
                                                        onClick = { fieldValues[field.key] = opt }
                                                    )
                                                }
                                            }
                                        }
                                        WorkspaceFieldType.RELATION_CAIRN.id -> {
                                            val options = when (field.targetCairnArea) {
                                                "goals" -> scopedCairn.goals
                                                "tasks_timeblocks" -> scopedCairn.tasksAndTimeBlocks
                                                "habits_routines" -> scopedCairn.habitsAndRoutines
                                                "learning" -> scopedCairn.learningRecords
                                                "reminders" -> scopedCairn.remindersSummary
                                                else -> emptyList()
                                            }
                                            Text(field.label, style = MaterialTheme.typography.labelMedium, color = style.text2)
                                            if (options.isEmpty()) {
                                                Text(
                                                    text = "Permission not granted or no Cairn ${field.targetCairnArea ?: "items"} found yet.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = style.text2
                                                )
                                            } else {
                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    options.take(6).forEach { opt ->
                                                        CairnSelectChip(
                                                            label = opt.title.take(28),
                                                            selected = fieldValues[field.key] == opt.entityId,
                                                            onClick = { fieldValues[field.key] = opt.entityId }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        else -> {
                                            OutlinedTextField(
                                                value = fieldValues[field.key].orEmpty(),
                                                onValueChange = { fieldValues[field.key] = it },
                                                label = { Text(if (field.required) "${field.label} *" else field.label) },
                                                singleLine = field.type != WorkspaceFieldType.MULTILINE.id,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                                CairnPrimaryButton(
                                    onClick = {
                                        onTriggerWorkflow(block.workflowId, schema.id, fieldValues.toMap())
                                        schema.fields.forEach { f -> fieldValues[f.key] = f.defaultValue }
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) { Text(block.actionLabel.ifBlank { "Save Entry" }) }
                            }
                        }
                    }
                }
                WorkspaceBlockType.SEARCH_FILTER_BAR.id -> {
                    CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                        OutlinedTextField(
                            value = runtimeState.activeSearchQuery,
                            onValueChange = { onSearchFilterChange(it, null, null) },
                            label = { Text(block.title.ifBlank { "Search records..." }) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (block.filterField.isNotBlank() && block.filterOptions.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                (listOf("All") + block.filterOptions).forEach { opt ->
                                    val cur = runtimeState.activeFilters[block.filterField] ?: "All"
                                    CairnSelectChip(
                                        label = opt,
                                        selected = cur == opt,
                                        onClick = { onSearchFilterChange(runtimeState.activeSearchQuery, block.filterField, opt) }
                                    )
                                }
                            }
                        }
                    }
                }
                WorkspaceBlockType.RECORD_LIST.id -> {
                    val schema = pkg.collections.firstOrNull { it.id == block.collectionId }
                    val records = if (schema != null) {
                        PluginWorkspaceV2Runtime.queryRecords(
                            state = runtimeState,
                            schema = schema,
                            searchQuery = runtimeState.activeSearchQuery,
                            filters = runtimeState.activeFilters
                        )
                    } else {
                        runtimeState.recordsByCollection[block.collectionId].orEmpty()
                    }
                    CairnCard {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${block.title} (${records.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                            if (records.isEmpty()) {
                                Text("No matching records yet.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                            } else {
                                records.take(20).forEach { rec ->
                                    val primary = rec.fields[schema?.primaryDisplayField ?: "title"]
                                        ?: rec.fields.values.firstOrNull().orEmpty()
                                    val secondary = schema?.secondaryDisplayField?.takeIf { it.isNotBlank() }?.let { rec.fields[it] }.orEmpty()
                                    CairnSunkenBox(contentPadding = PaddingValues(8.dp)) {
                                        Text(primary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium, color = style.text)
                                        if (secondary.isNotBlank()) {
                                            Text(secondary, style = MaterialTheme.typography.labelSmall, color = style.text2)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                WorkspaceBlockType.TIMER.id -> {
                    var remainingSec by remember(block.id) { mutableIntStateOf(block.timerMinutes.coerceIn(1, 180) * 60) }
                    var running by remember(block.id) { mutableStateOf(false) }
                    LaunchedEffect(running) {
                        while (running && remainingSec > 0) {
                            delay(1000L)
                            remainingSec -= 1
                        }
                        if (running && remainingSec == 0) running = false
                    }
                    CairnCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(block.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                            Text(
                                text = "%02d:%02d".format(java.util.Locale.US, remainingSec / 60, remainingSec % 60),
                                style = MaterialTheme.typography.headlineLarge,
                                fontFamily = CairnMonoFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = style.emberText
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                CairnPrimaryButton(
                                    onClick = { running = !running },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text(if (running) "Pause" else "Start") }
                                CairnSecondaryButton(
                                    onClick = {
                                        running = false
                                        remainingSec = block.timerMinutes.coerceIn(1, 180) * 60
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("Reset") }
                            }
                        }
                    }
                }
                WorkspaceBlockType.ACTION_BUTTON.id -> {
                    CairnPrimaryButton(
                        onClick = { onTriggerWorkflow(block.workflowId, block.collectionId, emptyMap()) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text(block.actionLabel.ifBlank { block.title }) }
                }
                WorkspaceBlockType.NAV_LINK.id -> {
                    CairnSecondaryButton(
                        onClick = { if (block.targetScreenId.isNotBlank()) onNavigateScreen(block.targetScreenId) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text(block.actionLabel.ifBlank { block.title }) }
                }
                WorkspaceBlockType.SETTINGS_GROUP.id -> {
                    CairnCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(block.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                            block.settingKeys.forEach { key ->
                                val vDef = pkg.variables.firstOrNull { it.key == key }
                                OutlinedTextField(
                                    value = runtimeState.variables[key] ?: vDef?.defaultValue.orEmpty(),
                                    onValueChange = { onVariableChange(key, it) },
                                    label = { Text(vDef?.label ?: key) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
