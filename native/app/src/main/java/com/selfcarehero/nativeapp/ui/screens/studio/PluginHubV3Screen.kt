package com.selfcarehero.nativeapp.ui.screens.studio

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.ToolRiskTier
import com.selfcarehero.nativeapp.domain.harness.McpProtocolKernel
import com.selfcarehero.nativeapp.plugins.InstalledPluginWorkspaceV2
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceCapability
import com.selfcarehero.nativeapp.plugins.studio.StudioBlueprintEngine
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.clearPluginV2ExportPreview
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabItem
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabStrip
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnSwitch
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.confirmInstallPluginV2
import com.selfcarehero.nativeapp.ui.deletePluginV2OrphanedData
import com.selfcarehero.nativeapp.ui.dismissPendingPluginV2Import
import com.selfcarehero.nativeapp.ui.exportPluginV2Json
import com.selfcarehero.nativeapp.ui.loadInstalledPluginV2IntoBuilder
import com.selfcarehero.nativeapp.ui.openPluginWorkspaceV2
import com.selfcarehero.nativeapp.ui.openProjectInStudio
import com.selfcarehero.nativeapp.ui.rollbackPluginV2
import com.selfcarehero.nativeapp.ui.stagePluginV2DraftForReview
import com.selfcarehero.nativeapp.ui.stagePluginV2ImportJson
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.togglePluginV2Enabled
import com.selfcarehero.nativeapp.ui.uninstallPluginV2
import com.selfcarehero.nativeapp.ui.updatePluginV2BuilderDraft
import com.selfcarehero.nativeapp.ui.updatePluginV2Capabilities
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private enum class PluginHubTab(val id: String, val label: String) {
    INSTALLED("installed", "Installed"),
    DISCOVER("discover", "Discover"),
    PERMISSIONS("permissions", "Permissions"),
    BRIDGES("bridges", "MCP Bridges"),
    CXEXT("cxext", ".cxext Studio")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PluginHubV3Screen(
    viewModel: SanctuaryViewModel,
    onOpenRunner: (String) -> Unit,
    onOpenStudio: () -> Unit,
    onSwitchToLegacyV1: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val registry by viewModel.pluginV2Registry.collectAsState()
    val pendingImport by viewModel.pendingPluginV2Import.collectAsState()
    val exportJsonPreview by viewModel.pluginV2ExportJsonPreview.collectAsState()
    val orphanedData by viewModel.pluginV2OrphanedData.collectAsState()
    val appState by viewModel.appState.collectAsState()
    val clipboard = LocalClipboardManager.current

    var activeTab by rememberSaveable { mutableStateOf(PluginHubTab.INSTALLED.id) }
    var importJsonInput by rememberSaveable { mutableStateOf("") }
    var uninstallTarget by remember { mutableStateOf<InstalledPluginWorkspaceV2?>(null) }
    var bridgeDryRunResult by rememberSaveable { mutableStateOf<String?>(null) }

    val pluginSpecs = remember(registry) { McpProtocolKernel.extractPluginToolSpecs(registry) }
    val allMcpTools = remember(pluginSpecs, registry) {
        val capMap = registry.associate { it.pluginId to it.grantedCapabilities.toSet() }
        McpProtocolKernel.listAllTools(pluginSpecs = pluginSpecs, grantedCapsByPlugin = capMap)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg)
            .imePadding()
    ) {
        // Header Bar
        val sysPal = style.categoryPalette("systems")
        Surface(
            color = style.surface,
            border = BorderStroke(1.dp, sysPal.border),
            shape = RoundedCornerShape(style.cardCorner),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CairnSectionTitle(
                        title = "Plugins & Extensions",
                        subtitle = "${registry.count { it.enabled }} active · ${pluginSpecs.size} plugin MCP tool(s)",
                        categoryKey = "systems",
                        icon = CairnIcons.Wrench,
                        badgeText = "V3",
                        modifier = Modifier.weight(1f)
                    )
                    CairnPrimaryButton(
                        onClick = onOpenStudio,
                        containerColor = sysPal.main,
                        contentColor = style.onEmber,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Open Studio")
                    }
                }
                val pluginTabs = remember(registry.size, allMcpTools.size) {
                    listOf(
                        CairnDomainTabItem(PluginHubTab.INSTALLED.id, "Installed", "systems", CairnIcons.Layers, registry.size),
                        CairnDomainTabItem(PluginHubTab.DISCOVER.id, "Discover", "joy", CairnIcons.Sparkles),
                        CairnDomainTabItem(PluginHubTab.PERMISSIONS.id, "Permissions", "rest", CairnIcons.ShieldCheck),
                        CairnDomainTabItem(PluginHubTab.BRIDGES.id, "MCP Bridges", "deep-work", CairnIcons.Zap, allMcpTools.size),
                        CairnDomainTabItem(PluginHubTab.CXEXT.id, ".cxext Studio", "learning", CairnIcons.Layers)
                    )
                }
                CairnDomainTabStrip(
                    items = pluginTabs,
                    selectedValue = activeTab,
                    onSelect = { activeTab = it }
                )
            }
        }

        // Pending permission review banner (from Studio V3 or JSON import)
        pendingImport?.let { (pkg, report, diff) ->
            Surface(
                color = style.surfaceRaised,
                border = BorderStroke(1.5.dp, style.ember),
                shape = RoundedCornerShape(style.cardCorner),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Review '${pkg.name}'", style = MaterialTheme.typography.titleSmall, color = style.text)
                        CairnTagBadge(if (report.valid) "Valid" else "Fix Errors", isEmber = !report.valid)
                    }
                    Text(
                        "Requests ${pkg.requestedCapabilities.size} capability(ies) across ${pkg.screens.size} screen(s).",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    if (diff.addedCapabilities.isNotEmpty()) {
                        Text("New permissions: ${diff.addedCapabilities.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = style.warn)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CairnPrimaryButton(
                            onClick = {
                                viewModel.confirmInstallPluginV2(pkg.requestedCapabilities, pkg.placements)
                            },
                            enabled = report.valid,
                            modifier = Modifier.weight(1f)
                        ) { Text("Approve & Install") }
                        CairnSecondaryButton(
                            onClick = { viewModel.dismissPendingPluginV2Import() },
                            modifier = Modifier.weight(1f)
                        ) { Text("Cancel") }
                    }
                }
            }
        }

        when (PluginHubTab.entries.firstOrNull { it.id == activeTab } ?: PluginHubTab.INSTALLED) {
            PluginHubTab.INSTALLED -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (registry.isEmpty()) {
                        item {
                            CairnCard {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("No plugins installed yet", style = MaterialTheme.typography.titleSmall, color = style.text)
                                    Text(
                                        "Pick a ready-made template from Discover or build your own visually inside Studio V3.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = style.text2
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CairnPrimaryButton(onClick = { activeTab = PluginHubTab.DISCOVER.id }) {
                                            Text("Browse Templates")
                                        }
                                        CairnSecondaryButton(onClick = onOpenStudio) {
                                            Text("Build Visually")
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(registry, key = { it.pluginId }) { plugin ->
                            val toolCount = pluginSpecs.count { it.pluginId == plugin.pluginId }
                            CairnCard {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(plugin.name, style = MaterialTheme.typography.titleSmall, color = style.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                "v${plugin.version} · ${plugin.grantedCapabilities.size} perm · $toolCount MCP tool(s)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = style.text3
                                            )
                                        }
                                        CairnSwitch(
                                            checked = plugin.enabled,
                                            onCheckedChange = { enabled ->
                                                viewModel.togglePluginV2Enabled(plugin.pluginId, enabled)
                                            }
                                        )
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CairnPrimaryButton(onClick = {
                                            viewModel.openPluginWorkspaceV2(plugin.pluginId)
                                            onOpenRunner(plugin.pluginId)
                                        }) { Text("Run") }
                                        CairnSecondaryButton(onClick = {
                                            viewModel.loadInstalledPluginV2IntoBuilder(plugin.pluginId)
                                            onOpenStudio()
                                        }) { Text("Edit") }
                                        CairnSecondaryButton(onClick = {
                                            viewModel.exportPluginV2Json(plugin.pluginId)
                                        }) { Text("Export") }
                                        if (plugin.hasRollbackSnapshot) {
                                            CairnSecondaryButton(onClick = {
                                                viewModel.rollbackPluginV2(plugin.pluginId)
                                            }) { Text("Rollback") }
                                        }
                                        CairnSecondaryButton(onClick = {
                                            uninstallTarget = plugin
                                        }) { Text("Remove") }
                                    }
                                }
                            }
                        }
                    }
                    if (orphanedData.isNotEmpty()) {
                        item {
                            Text("Saved Data From Removed Plugins", style = MaterialTheme.typography.titleSmall, color = style.text)
                        }
                        items(orphanedData, key = { "orphan_${it.pluginId}" }) { orphan ->
                            CairnCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(orphan.pluginName, style = MaterialTheme.typography.titleSmall, color = style.text)
                                        Text("${orphan.recordCount} saved record(s)", style = MaterialTheme.typography.labelSmall, color = style.text3)
                                    }
                                    CairnSecondaryButton(onClick = {
                                        viewModel.deletePluginV2OrphanedData(orphan.pluginId)
                                    }) { Text("Delete Data") }
                                }
                            }
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CairnSecondaryButton(onClick = onSwitchToLegacyV1) {
                                Text("Legacy V1 Plugin View")
                            }
                        }
                    }
                }
            }

            PluginHubTab.DISCOVER -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text("Starter Workspaces", style = MaterialTheme.typography.titleSmall, color = style.text)
                    }
                    items(StudioBlueprintEngine.templates(), key = { it.id }) { tpl ->
                        CairnCard {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(tpl.name, style = MaterialTheme.typography.titleSmall, color = style.text)
                                    CairnTagBadge(tpl.badge, isEmber = tpl.badge == "AI & MCP")
                                }
                                Text(tpl.tagline, style = MaterialTheme.typography.bodySmall, color = style.text2)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CairnPrimaryButton(
                                        onClick = {
                                            val pkg = StudioBlueprintEngine.toPluginWorkspaceV2Package(tpl.project)
                                            viewModel.updatePluginV2BuilderDraft { pkg }
                                            viewModel.stagePluginV2DraftForReview(pkg)
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Install") }
                                    CairnSecondaryButton(
                                        onClick = {
                                            val pkg = StudioBlueprintEngine.toPluginWorkspaceV2Package(tpl.project)
                                            viewModel.openProjectInStudio(tpl.project)
                                            viewModel.updatePluginV2BuilderDraft { pkg }
                                            onOpenStudio()
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Customize") }
                                }
                            }
                        }
                    }
                    item {
                        CairnCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Import Plugin JSON", style = MaterialTheme.typography.titleSmall, color = style.text)
                                OutlinedTextField(
                                    value = importJsonInput,
                                    onValueChange = { importJsonInput = it },
                                    placeholder = { Text("Paste Plugin Platform V2 JSON...") },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp)
                                )
                                CairnSecondaryButton(onClick = {
                                    viewModel.stagePluginV2ImportJson(importJsonInput)
                                }) { Text("Validate & Review") }
                            }
                        }
                    }
                }
            }

            PluginHubTab.PERMISSIONS -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        CairnSunkenBox(borderColor = style.ok) {
                            Text(
                                "Private journal text, PIN/security keys, and wake-up/medicine alarms are permanently inaccessible to all plugins.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text
                            )
                        }
                    }
                    items(registry, key = { "perm_${it.pluginId}" }) { plugin ->
                        CairnCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(plugin.name, style = MaterialTheme.typography.titleSmall, color = style.text)
                                PluginWorkspaceCapability.entries.forEach { cap ->
                                    val isGranted = cap.id in plugin.grantedCapabilities
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                            Text(cap.label, style = MaterialTheme.typography.bodySmall, color = style.text)
                                            Text(cap.id, style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), color = style.text3)
                                        }
                                        CairnSwitch(
                                            checked = isGranted,
                                            contentDescriptionLabel = cap.label,
                                            onCheckedChange = { checked ->
                                                val next = if (checked) {
                                                    (plugin.grantedCapabilities + cap.id).distinct()
                                                } else {
                                                    plugin.grantedCapabilities - cap.id
                                                }
                                                viewModel.updatePluginV2Capabilities(plugin.pluginId, next)
                                            }
                                        )
                                    }
                                    HorizontalDivider(color = style.line)
                                }
                            }
                        }
                    }
                }
            }

            PluginHubTab.BRIDGES -> {
                val mcpJson = remember(pluginSpecs.size) {
                    McpProtocolKernel.exportMcpJsonConfig(includePluginCount = pluginSpecs.size)
                }
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        CairnCard {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Plugin ↔ AI Harness MCP Bus", style = MaterialTheme.typography.titleSmall, color = style.text)
                                Text(
                                    "${allMcpTools.size} total tools registered (${pluginSpecs.size} from enabled plugins). Mutating tools require explicit permission + approval.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                                CairnPrimaryButton(onClick = {
                                    clipboard.setText(AnnotatedString(mcpJson))
                                    viewModel.showToast("Copied .mcp.json configuration")
                                }) { Text("Copy .mcp.json for External Tools") }
                            }
                        }
                    }
                    bridgeDryRunResult?.let { preview ->
                        item {
                            CairnSunkenBox(borderColor = style.ok) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("MCP Bridge Dry Run", style = MaterialTheme.typography.labelSmall, color = style.ok, fontWeight = FontWeight.SemiBold)
                                        Box(
                                            modifier = Modifier
                                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                                .clip(RoundedCornerShape(style.smallCorner))
                                                .clickable(role = Role.Button) { bridgeDryRunResult = null }
                                                .padding(horizontal = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("Clear", style = MaterialTheme.typography.labelSmall, color = style.text2)
                                        }
                                    }
                                    Text(preview, style = MaterialTheme.typography.bodySmall.copy(fontFamily = CairnMonoFamily), color = style.text)
                                }
                            }
                        }
                    }
                    items(pluginSpecs, key = { "${it.pluginId}_${it.workflowId}" }) { spec ->
                        CairnCard {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(spec.workflowTitle, style = MaterialTheme.typography.titleSmall, color = style.text)
                                    CairnTagBadge(spec.riskTier.name, isEmber = spec.riskTier != ToolRiskTier.READ_ONLY)
                                }
                                Text(spec.description, style = MaterialTheme.typography.bodySmall, color = style.text2)
                                Text(
                                    "Plugin: ${spec.pluginName} · Needs: ${spec.requiredCapability}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                    color = style.text3
                                )
                                CairnSecondaryButton(onClick = {
                                    val toolName = McpProtocolKernel.buildPluginToolName(spec.pluginId, spec.workflowId)
                                    val capMap = registry.associate { it.pluginId to it.grantedCapabilities.toSet() }
                                    val rpc = CloudAiHubEngine.hubJson.encodeToString(
                                        JsonObject.serializer(),
                                        buildJsonObject {
                                            put("jsonrpc", "2.0")
                                            put("id", 1)
                                            put("method", "tools/call")
                                            put("params", buildJsonObject {
                                                put("name", toolName)
                                                put("arguments", buildJsonObject {})
                                            })
                                        }
                                    )
                                    val out = McpProtocolKernel.dispatchJsonRpc(
                                        rawJson = rpc,
                                        state = appState,
                                        pluginSpecs = pluginSpecs,
                                        grantedCapsByPlugin = capMap,
                                        allowWrite = false
                                    )
                                    bridgeDryRunResult = CloudAiHubEngine.hubJson.encodeToString(JsonObject.serializer(), out).take(600)
                                }) { Text("Test Tool (Safe Check)") }
                            }
                        }
                    }
                    if (pluginSpecs.isEmpty()) {
                        item {
                            CairnSunkenBox {
                                Text(
                                    "Enable a plugin with workflows to publish its actions as MCP tools inside the AI Hub.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                            }
                        }
                    }
                }
            }
            PluginHubTab.CXEXT -> {
                CxextStudioSection(appState = appState, viewModel = viewModel)
            }
        }
    }

    // Export JSON Preview Dialog
    exportJsonPreview?.let { jsonText ->
        Dialog(onDismissRequest = { viewModel.clearPluginV2ExportPreview() }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.line)
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .imePadding()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Exported Plugin JSON", style = MaterialTheme.typography.titleMedium, color = style.text)
                    CairnSunkenBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = jsonText.take(2400),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = CairnMonoFamily),
                            color = style.text2
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CairnPrimaryButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(jsonText))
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

    // Uninstall Confirmation Dialog
    uninstallTarget?.let { target ->
        Dialog(onDismissRequest = { uninstallTarget = null }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.line)
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .heightIn(max = 460.dp)
                        .imePadding()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Remove '${target.name}'?", style = MaterialTheme.typography.titleMedium, color = style.text)
                    Text(
                        "You can keep its saved workspace records in case you reinstall later, or erase them completely.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    CairnPrimaryButton(
                        onClick = {
                            viewModel.uninstallPluginV2(target.pluginId, keepData = true)
                            uninstallTarget = null
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Remove & Keep Data") }
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.uninstallPluginV2(target.pluginId, keepData = false)
                            uninstallTarget = null
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Remove & Delete Data") }
                    CairnSecondaryButton(
                        onClick = { uninstallTarget = null },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Cancel") }
                }
            }
        }
    }
}
