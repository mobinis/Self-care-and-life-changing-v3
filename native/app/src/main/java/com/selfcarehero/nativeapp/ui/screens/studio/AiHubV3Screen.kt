package com.selfcarehero.nativeapp.ui.screens.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.AgentFlightMode
import com.selfcarehero.nativeapp.domain.AiContextGraphBuilder
import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.DirectAiProviderKind
import com.selfcarehero.nativeapp.domain.ToolRiskTier
import com.selfcarehero.nativeapp.domain.WholeAppControlRegistry
import com.selfcarehero.nativeapp.domain.harness.AgentHarnessOrchestrator
import com.selfcarehero.nativeapp.domain.harness.AgentRolePreset
import com.selfcarehero.nativeapp.domain.harness.AgentSquadPreset
import com.selfcarehero.nativeapp.domain.harness.HarnessCliAction
import com.selfcarehero.nativeapp.domain.harness.HarnessCliCommandParser
import com.selfcarehero.nativeapp.domain.harness.HarnessServerHealth
import com.selfcarehero.nativeapp.domain.harness.KeylessExternalBridge
import com.selfcarehero.nativeapp.domain.harness.KeylessToolRoundTripResult
import com.selfcarehero.nativeapp.domain.harness.McpProtocolKernel
import com.selfcarehero.nativeapp.domain.harness.OAuthSupportStatus
import com.selfcarehero.nativeapp.domain.harness.OpenRouterOAuthHelper
import com.selfcarehero.nativeapp.domain.harness.OpenSourceHarnessClient
import com.selfcarehero.nativeapp.domain.harness.ProviderModelCatalog
import com.selfcarehero.nativeapp.domain.harness.UniversalToolCallParser
import com.selfcarehero.nativeapp.plugins.studio.StudioBlueprintEngine
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.appendLocalAgentNote
import com.selfcarehero.nativeapp.ui.approveAgentProposal
import com.selfcarehero.nativeapp.ui.cancelActiveAgentRun
import com.selfcarehero.nativeapp.ui.clearAgentThread
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabItem
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabStrip
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.components.CategoryIconTile
import com.selfcarehero.nativeapp.ui.components.CategoryTileSize
import com.selfcarehero.nativeapp.ui.components.ScreenSecurityEffect
import com.selfcarehero.nativeapp.ui.configureOpenCodeBridge
import com.selfcarehero.nativeapp.ui.consumePendingAgentPromptDraft
import com.selfcarehero.nativeapp.ui.denyAgentProposalWithFeedback
import com.selfcarehero.nativeapp.ui.disconnectOpenRouterOAuth
import com.selfcarehero.nativeapp.ui.openProjectInStudio
import com.selfcarehero.nativeapp.ui.probeHarnessServer
import com.selfcarehero.nativeapp.ui.runAgentSquad
import com.selfcarehero.nativeapp.ui.selectDirectAiProvider
import com.selfcarehero.nativeapp.ui.sendAgentPrompt
import com.selfcarehero.nativeapp.ui.setActiveSquadId
import com.selfcarehero.nativeapp.ui.setAgentFlightMode
import com.selfcarehero.nativeapp.ui.setDirectAiApiKey
import com.selfcarehero.nativeapp.ui.stageExternalToolProposals
import com.selfcarehero.nativeapp.ui.stagePluginV2DraftForReview
import com.selfcarehero.nativeapp.ui.startOpenRouterOAuth
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.undoExecutedAgentAction
import com.selfcarehero.nativeapp.ui.updateAgentContextScope
import com.selfcarehero.nativeapp.ui.updatePluginV2BuilderDraft
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private enum class AiHubTab(val id: String, val label: String) {
    AGENT("agent", "Agent"),
    SQUADS("squads", "Squads"),
    BRIDGES("bridges", "Connect"),
    TOOLS("tools", "MCP Tools"),
    QUEUE("queue", "Queue"),
    GATEWAY("gateway", "Gateway")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiHubV3Screen(
    viewModel: SanctuaryViewModel,
    originRouteId: String,
    originGrowthHubId: String?,
    onOpenStudio: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    val vault by viewModel.agentVault.collectAsState()
    val busy by viewModel.agentBusy.collectAsState()
    val errorBanner by viewModel.agentErrorBanner.collectAsState()
    val pluginV2Registry by viewModel.pluginV2Registry.collectAsState()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var activeTab by rememberSaveable { mutableStateOf(AiHubTab.AGENT.id) }
    var selectedPresetId by rememberSaveable { mutableStateOf(AgentRolePreset.PLANNER.id) }
    var composerText by rememberSaveable { mutableStateOf("") }
    var squadGoalText by rememberSaveable { mutableStateOf("") }
    var pasteReplyText by rememberSaveable { mutableStateOf("") }
    var parsedProtocolLabel by rememberSaveable { mutableStateOf<String?>(null) }
    var roundTripFollowUp by rememberSaveable { mutableStateOf<String?>(null) }
    var toolSearch by rememberSaveable { mutableStateOf("") }
    var dryRunOutput by rememberSaveable { mutableStateOf<String?>(null) }
    var customServerUrl by rememberSaveable { mutableStateOf(vault.customBaseUrl.ifBlank { "http://127.0.0.1:4096" }) }
    var customServerModel by rememberSaveable { mutableStateOf(vault.selectedModelId.ifBlank { "opencode-default" }) }
    var openCodeUserDraft by rememberSaveable { mutableStateOf(vault.openCodeUsername) }
    var openCodePassDraft by rememberSaveable { mutableStateOf(vault.openCodePassword) }
    var showOpenCodeAuth by rememberSaveable { mutableStateOf(false) }
    var serverHealth by remember { mutableStateOf<HarnessServerHealth?>(null) }
    var probingServer by remember { mutableStateOf(false) }
    var lastOAuthUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var apiKeyDraft by rememberSaveable { mutableStateOf("") }
    var showApiVault by rememberSaveable { mutableStateOf(false) }
    val denyReasonsById = remember { mutableStateMapOf<String, String>() }
    var detectedBlueprintName by rememberSaveable { mutableStateOf<String?>(null) }
    var expandedTraceIds by remember { mutableStateOf(setOf<String>()) }
    val pendingPromptDraft by viewModel.pendingAgentPromptDraft.collectAsState()

    LaunchedEffect(pendingPromptDraft) {
        val incoming = viewModel.consumePendingAgentPromptDraft()
        if (!incoming.isNullOrBlank()) {
            composerText = incoming
            activeTab = AiHubTab.AGENT.id
        }
    }

    LaunchedEffect(vault.activeProviderKind, vault.customBaseUrl, vault.selectedModelId) {
        customServerModel = when (vault.activeProviderKind) {
            DirectAiProviderKind.OPENCODE_SERVER,
            DirectAiProviderKind.LOCAL_OLLAMA -> ProviderModelCatalog.sanitizeModelForProvider(
                modelId = vault.selectedModelId,
                kind = vault.activeProviderKind,
                baseUrl = vault.customBaseUrl
            )
            else -> ProviderModelCatalog.defaultModelFor(DirectAiProviderKind.OPENCODE_SERVER)
        }
    }

    ScreenSecurityEffect(secure = showApiVault || showOpenCodeAuth)

    val activePreset = remember(selectedPresetId) {
        AgentRolePreset.fromId(selectedPresetId) ?: AgentRolePreset.PLANNER
    }
    val activeSquad = remember(vault.activeSquadId) {
        AgentSquadPreset.fromId(vault.activeSquadId) ?: AgentSquadPreset.PLAN_AND_AUDIT
    }
    val openRouterConnected = remember(vault.apiKeysByProvider) {
        vault.apiKeysByProvider[DirectAiProviderKind.OPENROUTER.id].orEmpty().isNotBlank()
    }
    val contextBundle = remember(appState, originRouteId, originGrowthHubId, vault.contextScope) {
        AiContextGraphBuilder.buildContextBundle(
            state = appState,
            routeId = originRouteId,
            growthHubId = originGrowthHubId,
            scope = vault.contextScope
        )
    }
    val pluginSpecs = remember(pluginV2Registry) {
        McpProtocolKernel.extractPluginToolSpecs(pluginV2Registry)
    }
    val grantedCaps = remember(pluginV2Registry) {
        pluginV2Registry.associate { it.pluginId to it.grantedCapabilities.toSet() }
    }
    val allMcpTools = remember(pluginSpecs, grantedCaps) {
        McpProtocolKernel.listAllTools(pluginSpecs = pluginSpecs, grantedCapsByPlugin = grantedCaps)
    }
    val pendingProposals = remember(vault.pendingProposals) {
        vault.pendingProposals.filter { it.status == "pending" || it.status == "failed" }
    }
    val recentActions = remember(vault.executedActions) {
        vault.executedActions.takeLast(8).reversed()
    }

    fun dispatchCliOrPrompt(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return
        when (val action = HarnessCliCommandParser.parse(trimmed)) {
            is HarnessCliAction.ForwardToAgent -> {
                viewModel.sendAgentPrompt(action.prompt, originRouteId, originGrowthHubId, preset = activePreset)
            }
            is HarnessCliAction.ShowMessage -> {
                when (action.title) {
                    "STATUS_REQUEST" -> {
                        val statusBody = buildString {
                            appendLine("Provider: ${vault.activeProviderKind.label} (${vault.selectedModelId.ifBlank { vault.activeProviderKind.defaultModelId }})")
                            appendLine("Mode: ${vault.flightMode.label} · Squad: ${activeSquad.label}")
                            appendLine("OpenRouter OAuth: ${if (openRouterConnected) "Connected" else "Not connected"}")
                            appendLine("Server URL: ${vault.customBaseUrl.ifBlank { vault.activeProviderKind.defaultBaseUrl.ifBlank { "On-device" } }}")
                            appendLine("MCP Tools: ${allMcpTools.size} (${pluginSpecs.size} plugin) · Pending queue: ${pendingProposals.size}")
                        }.trim()
                        viewModel.appendLocalAgentNote("Harness Status", statusBody)
                    }
                    "TOOLS_QUERY" -> {
                        val q = action.body.lowercase()
                        val matches = allMcpTools.filter {
                            q.isBlank() || it.name.lowercase().contains(q) || it.description.lowercase().contains(q)
                        }.take(16)
                        val body = if (matches.isEmpty()) "No MCP tools matched '$q'."
                        else matches.joinToString("\n") { "- ${it.name} [${it.riskTier.name}]: ${it.title}" }
                        viewModel.appendLocalAgentNote("MCP Tools (${matches.size})", body)
                    }
                    else -> viewModel.appendLocalAgentNote(action.title, action.body)
                }
            }
            is HarnessCliAction.RunSquad -> {
                val squad = AgentSquadPreset.fromId(action.squadId) ?: activeSquad
                viewModel.runAgentSquad(squad, action.prompt, originRouteId, originGrowthHubId)
            }
            HarnessCliAction.TriggerOpenRouterOAuth -> {
                val url = viewModel.startOpenRouterOAuth(context)
                lastOAuthUrl = url
                clipboard.setText(AnnotatedString(url))
            }
            is HarnessCliAction.ConfigureServer -> {
                customServerUrl = action.url
                viewModel.configureOpenCodeBridge(action.url, customServerModel, openCodeUserDraft, openCodePassDraft)
                viewModel.appendLocalAgentNote("Server Updated", "Configured endpoint: ${action.url}\nRun /connect to verify reachability.")
            }
            HarnessCliAction.ProbeServer -> {
                probingServer = true
                viewModel.probeHarnessServer(customServerUrl, openCodeUserDraft, openCodePassDraft) { health ->
                    serverHealth = health
                    probingServer = false
                    viewModel.appendLocalAgentNote("Server Probe · ${health.label}", health.detail)
                }
            }
            is HarnessCliAction.DryRunMcpTool -> {
                val rpc = CloudAiHubEngine.hubJson.encodeToString(
                    JsonObject.serializer(),
                    buildJsonObject {
                        put("jsonrpc", "2.0")
                        put("id", 1)
                        put("method", "tools/call")
                        put("params", buildJsonObject {
                            put("name", action.toolName)
                            put("arguments", action.argsJson)
                        })
                    }
                )
                val out = McpProtocolKernel.dispatchJsonRpc(
                    rawJson = rpc,
                    state = appState,
                    pluginSpecs = pluginSpecs,
                    grantedCapsByPlugin = grantedCaps,
                    allowWrite = false
                )
                viewModel.appendLocalAgentNote(
                    "MCP Dry Run · ${action.toolName}",
                    CloudAiHubEngine.hubJson.encodeToString(JsonObject.serializer(), out).take(900)
                )
            }
            is HarnessCliAction.ExportConfig -> {
                val exported = when (action.kind) {
                    "opencode" -> OpenSourceHarnessClient.exportOpenCodeConfigJson(includePluginCount = pluginSpecs.size)
                    "mcp" -> McpProtocolKernel.exportMcpJsonConfig(includePluginCount = pluginSpecs.size)
                    else -> McpProtocolKernel.exportA2aAgentCard(pluginSpecs)
                }
                clipboard.setText(AnnotatedString(exported))
                viewModel.showToast("Copied ${action.kind} config JSON")
                viewModel.appendLocalAgentNote("Exported ${action.kind}", "Copied to clipboard (${exported.length} bytes).")
            }
            HarnessCliAction.ClearThread -> viewModel.clearAgentThread()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg)
            .imePadding()
    ) {
        // === TOP COMMAND BAR ===
        val learnPal = style.categoryPalette("learning")
        Surface(
            color = style.surface,
            border = BorderStroke(1.dp, learnPal.border),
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryIconTile(category = "learning", size = CategoryTileSize.MD) { tint ->
                        Icon(CairnIcons.Bot, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "AI Hub & Harness",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = style.displayFontFamily),
                                color = style.text,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.semantics { heading() }
                            )
                            CairnTagBadge(
                                text = if (openRouterConnected) "OAuth Live" else "MCP V3",
                                tint = learnPal.ink,
                                background = learnPal.soft,
                                border = learnPal.border
                            )
                        }
                        val activeProviderLabel = ProviderModelCatalog.providerDisplayLabel(
                            vault.activeProviderKind,
                            vault.customBaseUrl
                        )
                        Text(
                            "$activeProviderLabel · ${vault.selectedModelId.ifBlank { ProviderModelCatalog.defaultModelFor(vault.activeProviderKind, vault.customBaseUrl) }} · ${vault.flightMode.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text3,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (pendingProposals.isNotEmpty()) {
                        CairnTagBadge("${pendingProposals.size} pending", isEmber = true)
                    }
                }
                val aiTabs = remember(allMcpTools.size, pendingProposals.size) {
                    listOf(
                        CairnDomainTabItem(AiHubTab.AGENT.id, "Agent", "learning", CairnIcons.Bot),
                        CairnDomainTabItem(AiHubTab.SQUADS.id, "Squads", "deep-work", CairnIcons.Sparkles),
                        CairnDomainTabItem(AiHubTab.BRIDGES.id, "Connect", "health", CairnIcons.Link2),
                        CairnDomainTabItem(AiHubTab.TOOLS.id, "MCP Tools", "systems", CairnIcons.Wrench, allMcpTools.size),
                        CairnDomainTabItem(AiHubTab.QUEUE.id, "Queue", "joy", CairnIcons.CheckCircle2, pendingProposals.size),
                        CairnDomainTabItem(AiHubTab.GATEWAY.id, "Gateway", "health", CairnIcons.ShieldCheck)
                    )
                }
                CairnDomainTabStrip(
                    items = aiTabs,
                    selectedValue = activeTab,
                    onSelect = { activeTab = it }
                )
            }
        }

        errorBanner?.let { banner ->
            CairnSunkenBox(
                borderColor = style.danger,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(banner, style = MaterialTheme.typography.bodySmall, color = style.danger)
            }
        }

        when (AiHubTab.entries.firstOrNull { it.id == activeTab } ?: AiHubTab.AGENT) {
            AiHubTab.AGENT -> {
                Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    // Compact Role Dropdown + Color-Coded Flight Mode Strip (replaces double chip stacks)
                    var roleMenuOpen by remember { mutableStateOf(false) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            val rolePal = style.categoryPalette(
                                if (activePreset == AgentRolePreset.PLUGIN_ARCHITECT) "deep-work" else "learning"
                            )
                            Surface(
                                shape = RoundedCornerShape(style.smallCorner),
                                color = rolePal.soft,
                                border = BorderStroke(1.dp, rolePal.border),
                                tonalElevation = 0.dp,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(style.smallCorner))
                                    .clickable(role = Role.Button) { roleMenuOpen = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = activePreset.shortLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = rolePal.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(CairnIcons.ChevronDown, contentDescription = "Select agent role", tint = rolePal.main, modifier = Modifier.size(14.dp))
                                }
                            }
                            DropdownMenu(
                                expanded = roleMenuOpen,
                                onDismissRequest = { roleMenuOpen = false }
                            ) {
                                AgentRolePreset.entries.forEach { preset ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(preset.label, fontWeight = FontWeight.SemiBold, color = style.text)
                                                Text("${preset.recommendedFlightMode.label} default", style = MaterialTheme.typography.labelSmall, color = style.text2)
                                            }
                                        },
                                        onClick = {
                                            selectedPresetId = preset.id
                                            viewModel.setAgentFlightMode(preset.recommendedFlightMode)
                                            roleMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AgentFlightMode.entries.forEach { mode ->
                                val modeCat = when (mode) {
                                    AgentFlightMode.FREEFALL -> "joy"
                                    AgentFlightMode.OPENSKY -> "deep-work"
                                    AgentFlightMode.SPACEDIVE -> "health"
                                }
                                CairnSelectChip(
                                    label = mode.label,
                                    selected = vault.flightMode == mode,
                                    onClick = { viewModel.setAgentFlightMode(mode) },
                                    categoryKey = modeCat
                                )
                            }
                        }

                        if (vault.messages.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(style.smallCorner),
                                color = style.surfaceSunken,
                                border = BorderStroke(1.dp, style.line),
                                tonalElevation = 0.dp
                            ) {
                                IconButton(
                                    onClick = { viewModel.clearAgentThread() },
                                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                ) {
                                    Icon(CairnIcons.Trash2, contentDescription = "Clear agent thread", tint = style.text2, modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                    }

                    // Messages Thread
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (vault.messages.isEmpty()) {
                            item {
                                CairnCard {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(activePreset.label, style = MaterialTheme.typography.titleSmall, color = style.text)
                                        Text(activePreset.description, style = MaterialTheme.typography.bodySmall, color = style.text2)
                                        Text(
                                            "Works offline, with 1-tap OpenRouter OAuth (:free models), OpenCode/Goose CLI bridges, BYOK keys, or Zero-API Share Round-Trip. Type /help for CLI commands.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = style.text3
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            AiContextGraphBuilder.suggestContextualPrompts(originRouteId, originGrowthHubId).take(4).forEachIndexed { idx, prompt ->
                                                val pCat = when (idx % 4) {
                                                    0 -> "learning"
                                                    1 -> "deep-work"
                                                    2 -> "health"
                                                    else -> "joy"
                                                }
                                                CairnSelectChip(
                                                    label = prompt.take(36),
                                                    selected = false,
                                                    onClick = { composerText = prompt },
                                                    categoryKey = pCat
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            items(vault.messages, key = { it.id }) { msg ->
                                val isUser = msg.role == "user"
                                CairnCard(
                                    borderColor = if (isUser) style.ember else style.line
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                if (isUser) "You" else "Co-Pilot (${msg.providerLabel.ifBlank { "Local" }})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isUser) style.emberText else style.text3,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            if (msg.traceSteps.isNotEmpty()) {
                                                val expanded = msg.id in expandedTraceIds
                                                Text(
                                                    if (expanded) "Hide trace" else "${msg.traceSteps.size} steps",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = style.emberText,
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .clickable {
                                                            expandedTraceIds = if (expanded) expandedTraceIds - msg.id else expandedTraceIds + msg.id
                                                        }
                                                        .padding(horizontal = 4.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        Text(msg.text, style = MaterialTheme.typography.bodySmall, color = style.text)
                                        if (msg.id in expandedTraceIds) {
                                            CairnSunkenBox {
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    msg.traceSteps.forEach { st ->
                                                        Text(
                                                            "${st.stepIndex}. [${st.phase}] ${st.toolName}: ${st.summary}",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                                            color = if (st.ok) style.text2 else style.danger
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Composer + Quick CLI Command Strip
                    Surface(
                        color = style.surface,
                        border = BorderStroke(1.dp, style.line),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("/help", "/status", "/oauth", "/connect", "/tools", "/squad plan_audit ").forEach { cmd ->
                                    CairnSelectChip(
                                        label = cmd.trim(),
                                        selected = false,
                                        onClick = {
                                            if (cmd.endsWith(" ")) {
                                                composerText = cmd
                                            } else {
                                                dispatchCliOrPrompt(cmd)
                                            }
                                        }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = composerText,
                                onValueChange = { composerText = it },
                                placeholder = { Text("Ask ${activePreset.shortLabel}, or type /help, /squad, /mcp...") },
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CairnSecondaryButton(onClick = {
                                    val brief = KeylessExternalBridge.buildRoundTripPrompt(
                                        userGoal = composerText.ifBlank { "Help me plan my day." },
                                        preset = activePreset,
                                        flightMode = vault.flightMode,
                                        contextBundle = contextBundle,
                                        tools = allMcpTools,
                                        deniedFeedback = vault.deniedFeedback
                                    )
                                    val ok = KeylessExternalBridge.shareTextViaAndroidSheet(context, "Cairn Agent Brief", brief)
                                    if (!ok) clipboard.setText(AnnotatedString(brief))
                                    activeTab = AiHubTab.BRIDGES.id
                                    viewModel.showToast("Shared zero-API brief — paste reply in Connect")
                                }) { Text("Share") }
                                if (busy) {
                                    CairnSecondaryButton(
                                        onClick = { viewModel.cancelActiveAgentRun() },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Stop") }
                                } else {
                                    CairnPrimaryButton(
                                        onClick = {
                                            val toSend = composerText.trim()
                                            if (toSend.isNotBlank()) {
                                                composerText = ""
                                                dispatchCliOrPrompt(toSend)
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text(if (composerText.trim().startsWith("/")) "Run CLI" else "Run Harness") }
                                }
                            }
                        }
                    }
                }
            }

            AiHubTab.SQUADS -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        CairnCard(borderColor = style.ember) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Multi-Agent Tool Squads", style = MaterialTheme.typography.titleSmall, color = style.text)
                                    CairnTagBadge("Blackboard", isEmber = true)
                                }
                                Text(
                                    "Chains Cairn specialists over a shared blackboard. Proposals are deduplicated and Safe Auditor closes every squad read-only.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                                OutlinedTextField(
                                    value = squadGoalText,
                                    onValueChange = { squadGoalText = it },
                                    label = { Text("Squad Goal") },
                                    placeholder = { Text("e.g. Plan a realistic focus sprint around my energy & due recall") },
                                    minLines = 2,
                                    maxLines = 4,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (busy) {
                                    CairnSecondaryButton(
                                        onClick = { viewModel.cancelActiveAgentRun() },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Stop Active Squad") }
                                } else {
                                    CairnPrimaryButton(
                                        onClick = {
                                            viewModel.runAgentSquad(
                                                squad = activeSquad,
                                                prompt = squadGoalText.ifBlank { "Analyze my current day and build a calm, high-leverage plan." },
                                                routeId = originRouteId,
                                                growthHubId = originGrowthHubId
                                            )
                                            activeTab = AiHubTab.AGENT.id
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Run ${activeSquad.label}") }
                                }
                            }
                        }
                    }

                    items(AgentSquadPreset.entries, key = { it.id }) { squad ->
                        val selected = activeSquad.id == squad.id
                        CairnCard(borderColor = if (selected) style.ember else style.line) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(squad.label, style = MaterialTheme.typography.titleSmall, color = style.text, modifier = Modifier.weight(1f))
                                    CairnTagBadge("${squad.roles.size} agents", isEmber = selected)
                                }
                                Text(squad.description, style = MaterialTheme.typography.bodySmall, color = style.text2)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    squad.roles.forEachIndexed { idx, role ->
                                        CairnTagBadge("${idx + 1}. ${role.shortLabel}", isEmber = role == AgentRolePreset.SAFE_AUDITOR)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CairnSecondaryButton(
                                        onClick = { viewModel.setActiveSquadId(squad.id) },
                                        modifier = Modifier.weight(1f)
                                    ) { Text(if (selected) "Selected" else "Select Squad") }
                                    CairnPrimaryButton(
                                        onClick = {
                                            viewModel.setActiveSquadId(squad.id)
                                            viewModel.runAgentSquad(
                                                squad = squad,
                                                prompt = squadGoalText.ifBlank { "Analyze my current day and propose a calm plan." },
                                                routeId = originRouteId,
                                                growthHubId = originGrowthHubId
                                            )
                                            activeTab = AiHubTab.AGENT.id
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Run Now") }
                                }
                            }
                        }
                    }
                }
            }

            AiHubTab.BRIDGES -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Compliant 1-Tap OpenRouter OAuth 2.0 PKCE Card
                    item {
                        CairnCard(borderColor = if (openRouterConnected) style.ok else style.ember) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("OpenRouter OAuth (PKCE)", style = MaterialTheme.typography.titleSmall, color = style.text)
                                    CairnTagBadge(
                                        text = if (openRouterConnected) "Connected" else "1-Tap Free",
                                        isEmber = !openRouterConnected
                                    )
                                }
                                Text(
                                    "Official public-client OAuth 2.0 PKCE (S256). Issues a scoped key stored in Cairn's Keystore-encrypted vault and unlocks free (:free) & paid models with zero manual key copying.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                                if (openRouterConnected) {
                                    val uid = vault.openRouterUserId?.take(24)
                                    if (!uid.isNullOrBlank()) {
                                        Text("Account: $uid", style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), color = style.ok)
                                    }
                                    Text("Pick a model:", style = MaterialTheme.typography.labelSmall, color = style.text3)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OpenRouterOAuthHelper.OPENROUTER_RECOMMENDED_MODELS.forEach { (modelId, label) ->
                                            CairnSelectChip(
                                                label = label.substringBefore(" ("),
                                                selected = vault.activeProviderKind == DirectAiProviderKind.OPENROUTER && vault.selectedModelId == modelId,
                                                isEmberHighlight = modelId.endsWith(":free"),
                                                onClick = {
                                                    viewModel.selectDirectAiProvider(
                                                        kind = DirectAiProviderKind.OPENROUTER,
                                                        modelId = modelId,
                                                        baseUrl = DirectAiProviderKind.OPENROUTER.defaultBaseUrl
                                                    )
                                                    viewModel.showToast("Active OpenRouter model: $modelId")
                                                }
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CairnPrimaryButton(
                                            onClick = {
                                                viewModel.selectDirectAiProvider(DirectAiProviderKind.OPENROUTER, vault.selectedModelId.ifBlank { DirectAiProviderKind.OPENROUTER.defaultModelId })
                                                activeTab = AiHubTab.AGENT.id
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Use in Agent") }
                                        CairnSecondaryButton(
                                            onClick = { viewModel.disconnectOpenRouterOAuth() },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Disconnect") }
                                    }
                                } else {
                                    CairnPrimaryButton(
                                        onClick = {
                                            val url = viewModel.startOpenRouterOAuth(context)
                                            lastOAuthUrl = url
                                            clipboard.setText(AnnotatedString(url))
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Sign in with OpenRouter (Browser)") }
                                    lastOAuthUrl?.let { url ->
                                        CairnSecondaryButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(url))
                                                viewModel.showToast("Copied OpenRouter OAuth link")
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) { Text("Copy OAuth Link Fallback") }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Open-Source CLI Harness Bridge (OpenCode / Goose / Ollama)
                    item {
                        CairnCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Open-Source Harness Bridge", style = MaterialTheme.typography.titleSmall, color = style.text)
                                    CairnTagBadge("CLI / REST")
                                }
                                Text(
                                    "Connect Cairn directly to headless OpenCode (`opencode serve`), Goose/ACP gateways, or Ollama. Plain HTTP is restricted to localhost / 127.0.0.1 / 10.0.2.2; use HTTPS (e.g. Tailscale Serve) remotely.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                                OpenSourceHarnessClient.CLI_LAUNCH_RECIPES.forEach { recipe ->
                                    CairnSunkenBox {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(recipe.title, style = MaterialTheme.typography.labelMedium, color = style.text, fontWeight = FontWeight.SemiBold)
                                            Text(recipe.subtitle, style = MaterialTheme.typography.labelSmall, color = style.text3)
                                            Text(recipe.command, style = MaterialTheme.typography.bodySmall.copy(fontFamily = CairnMonoFamily), color = style.text2)
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                CairnSecondaryButton(
                                                    onClick = {
                                                        clipboard.setText(AnnotatedString(recipe.command))
                                                        viewModel.showToast("Copied launch command")
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                ) { Text("Copy Cmd") }
                                                CairnSecondaryButton(
                                                    onClick = {
                                                        customServerUrl = recipe.defaultUrl
                                                        if (recipe.id == "ollama_usb") {
                                                            customServerModel = "llama3.2"
                                                        } else {
                                                            customServerModel = "opencode-default"
                                                        }
                                                        viewModel.showToast("Loaded ${recipe.title} URL")
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                ) { Text("Use URL") }
                                            }
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = customServerUrl,
                                    onValueChange = { customServerUrl = it },
                                    label = { Text("Harness Base URL") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = customServerModel,
                                    onValueChange = { customServerModel = it },
                                    label = { Text("Model ID (or opencode-default)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable { showOpenCodeAuth = !showOpenCodeAuth },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Optional HTTP Basic Auth", style = MaterialTheme.typography.labelMedium, color = style.text2)
                                    Text(if (showOpenCodeAuth) "Hide" else "Configure", style = MaterialTheme.typography.labelSmall, color = style.emberText)
                                }
                                if (showOpenCodeAuth) {
                                    OutlinedTextField(
                                        value = openCodeUserDraft,
                                        onValueChange = { openCodeUserDraft = it },
                                        label = { Text("Username") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = openCodePassDraft,
                                        onValueChange = { openCodePassDraft = it },
                                        label = { Text("Password (encrypted in vault)") },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                serverHealth?.let { health ->
                                    CairnSunkenBox(borderColor = if (health.reachable) style.ok else style.danger) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(health.label, style = MaterialTheme.typography.labelSmall, color = if (health.reachable) style.ok else style.danger, fontWeight = FontWeight.SemiBold)
                                            Text(health.detail, style = MaterialTheme.typography.bodySmall, color = style.text2)
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CairnSecondaryButton(
                                        onClick = {
                                            probingServer = true
                                            viewModel.probeHarnessServer(customServerUrl, openCodeUserDraft, openCodePassDraft) { res ->
                                                serverHealth = res
                                                probingServer = false
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text(if (probingServer) "Testing..." else "Test Connection") }
                                    CairnPrimaryButton(
                                        onClick = {
                                            if (customServerUrl.contains("11434")) {
                                                val err = KeylessExternalBridge.validateKeylessEndpointUrl(customServerUrl)
                                                if (err != null) viewModel.showToast(err)
                                                else {
                                                    viewModel.selectDirectAiProvider(
                                                        kind = DirectAiProviderKind.LOCAL_OLLAMA,
                                                        modelId = customServerModel,
                                                        baseUrl = customServerUrl
                                                    )
                                                    viewModel.showToast("Activated Ollama endpoint")
                                                }
                                            } else {
                                                viewModel.configureOpenCodeBridge(
                                                    baseUrl = customServerUrl,
                                                    modelId = customServerModel,
                                                    username = openCodeUserDraft,
                                                    password = openCodePassDraft
                                                )
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Activate Bridge") }
                                }
                            }
                        }
                    }

                    // 3. Zero-API Share-Sheet Round-Trip
                    item {
                        CairnCard(borderColor = style.line) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Zero-API Chat Round-Trip", style = MaterialTheme.typography.titleSmall, color = style.text)
                                    CairnTagBadge("No API Key", isEmber = true)
                                }
                                Text(
                                    "Use your existing ChatGPT, Claude, Gemini, Perplexity, DeepSeek, or Qwen app/web chat. Cairn attaches your filtered context + MCP tools.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                                Text("Privacy Scope Included in Brief", style = MaterialTheme.typography.labelSmall, color = style.text3)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val sc = vault.contextScope
                                    CairnSelectChip("Today", sc.includeTodayTimeline, { viewModel.updateAgentContextScope(sc.copy(includeTodayTimeline = !sc.includeTodayTimeline)) })
                                    CairnSelectChip("Goals", sc.includeGoalsAndRoadmap, { viewModel.updateAgentContextScope(sc.copy(includeGoalsAndRoadmap = !sc.includeGoalsAndRoadmap)) })
                                    CairnSelectChip("Systems", sc.includeLifeSystems, { viewModel.updateAgentContextScope(sc.copy(includeLifeSystems = !sc.includeLifeSystems)) })
                                    CairnSelectChip("Habits", sc.includeHabitsAndSkills, { viewModel.updateAgentContextScope(sc.copy(includeHabitsAndSkills = !sc.includeHabitsAndSkills)) })
                                    CairnSelectChip("Recall", sc.includeRecallAndLearning, { viewModel.updateAgentContextScope(sc.copy(includeRecallAndLearning = !sc.includeRecallAndLearning)) })
                                    CairnSelectChip("Atlas", sc.includeLifeAtlasAndBody, { viewModel.updateAgentContextScope(sc.copy(includeLifeAtlasAndBody = !sc.includeLifeAtlasAndBody)) })
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CairnPrimaryButton(
                                        onClick = {
                                            val prompt = KeylessExternalBridge.buildRoundTripPrompt(
                                                userGoal = composerText.ifBlank { "Plan my highest-leverage next step today." },
                                                preset = activePreset,
                                                flightMode = vault.flightMode,
                                                contextBundle = contextBundle,
                                                tools = allMcpTools,
                                                deniedFeedback = vault.deniedFeedback
                                            )
                                            val sent = KeylessExternalBridge.shareTextViaAndroidSheet(context, "Cairn Agent Brief", prompt)
                                            if (!sent) clipboard.setText(AnnotatedString(prompt))
                                            viewModel.showToast("Brief ready for external AI chat")
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("1. Share Brief") }
                                    CairnSecondaryButton(
                                        onClick = {
                                            val prompt = KeylessExternalBridge.buildRoundTripPrompt(
                                                userGoal = composerText.ifBlank { "Plan my highest-leverage next step today." },
                                                preset = activePreset,
                                                flightMode = vault.flightMode,
                                                contextBundle = contextBundle,
                                                tools = allMcpTools,
                                                deniedFeedback = vault.deniedFeedback
                                            )
                                            clipboard.setText(AnnotatedString(prompt))
                                            viewModel.showToast("Copied compact MCP brief")
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Copy Brief") }
                                }
                                OutlinedTextField(
                                    value = pasteReplyText,
                                    onValueChange = {
                                        pasteReplyText = it
                                        parsedProtocolLabel = null
                                        roundTripFollowUp = null
                                        detectedBlueprintName = null
                                    },
                                    label = { Text("2. Paste AI reply (any format)") },
                                    placeholder = { Text("MCP JSON-RPC, Hermes <tool_call>, ReAct, OpenAI, Anthropic, Gemini, or Studio Blueprint...") },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp)
                                )
                                parsedProtocolLabel?.let {
                                    CairnTagBadge("Detected: $it", isEmber = true)
                                }
                                detectedBlueprintName?.let { bpName ->
                                    CairnSunkenBox(borderColor = style.ember) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Blueprint '$bpName' staged!", style = MaterialTheme.typography.bodySmall, color = style.text)
                                            CairnPrimaryButton(onClick = onOpenStudio) {
                                                Text("Open Studio")
                                            }
                                        }
                                    }
                                }
                                CairnPrimaryButton(
                                    onClick = {
                                        val parsed = UniversalToolCallParser.parse(pasteReplyText)
                                        parsedProtocolLabel = parsed.protocol.label
                                        if (parsed.rejectedReason != null) {
                                            viewModel.showToast(parsed.rejectedReason)
                                            return@CairnPrimaryButton
                                        }
                                        parsed.detectedStudioBlueprintJson?.let { bpJson ->
                                            StudioBlueprintEngine.parseBlueprintJson(bpJson).onSuccess { proj ->
                                                val pkg = StudioBlueprintEngine.toPluginWorkspaceV2Package(proj)
                                                viewModel.openProjectInStudio(proj)
                                                viewModel.updatePluginV2BuilderDraft { pkg }
                                                viewModel.stagePluginV2DraftForReview(pkg)
                                                detectedBlueprintName = proj.name
                                                viewModel.showToast("Staged Studio V3 plugin '${proj.name}'")
                                            }.onFailure { err ->
                                                viewModel.showToast(err.message ?: "Invalid Studio blueprint JSON")
                                            }
                                        }
                                        val results = mutableListOf<KeylessToolRoundTripResult>()
                                        val toStage = mutableListOf<Pair<com.selfcarehero.nativeapp.domain.ParsedToolInvocation, com.selfcarehero.nativeapp.domain.harness.McpToolDescriptor>>()
                                        parsed.toolCalls.forEach { call ->
                                            val tool = allMcpTools.firstOrNull { it.name == call.name }
                                            if (tool == null) {
                                                results += KeylessToolRoundTripResult(call.name, false, "Unknown tool", buildJsonObject { put("error", "Unknown tool") })
                                            } else {
                                                val decision = AgentHarnessOrchestrator.evaluateHitlGate(tool, call.args, vault.flightMode, activePreset, grantedCaps)
                                                when (decision.kind) {
                                                    com.selfcarehero.nativeapp.domain.harness.HitlDecisionKind.ALLOW_READ -> {
                                                        if (tool.source == "builtin") {
                                                            val res = WholeAppControlRegistry.executeTool(appState, call.name, call.args, allowWrite = false)
                                                            results += KeylessToolRoundTripResult(call.name, res.ok, res.summary, res.outputJson)
                                                        } else {
                                                            results += KeylessToolRoundTripResult(call.name, true, "Ready to run plugin tool '${tool.title}'", buildJsonObject { put("pluginId", tool.pluginId ?: "") })
                                                        }
                                                    }
                                                    com.selfcarehero.nativeapp.domain.harness.HitlDecisionKind.STAGE_FOR_APPROVAL,
                                                    com.selfcarehero.nativeapp.domain.harness.HitlDecisionKind.AUTO_EXECUTE -> {
                                                        toStage += call to tool
                                                        results += KeylessToolRoundTripResult(call.name, true, "Staged in Queue for 1-tap approval", buildJsonObject { put("status", "staged_in_queue") })
                                                    }
                                                    else -> {
                                                        results += KeylessToolRoundTripResult(call.name, false, decision.reason, buildJsonObject { put("status", decision.kind.name) })
                                                    }
                                                }
                                            }
                                        }
                                        if (toStage.isNotEmpty()) {
                                            viewModel.stageExternalToolProposals(toStage)
                                        }
                                        roundTripFollowUp = if (results.isNotEmpty()) {
                                            KeylessExternalBridge.buildToolResultFollowUpEnvelope(results)
                                        } else null
                                        viewModel.showToast("Parsed ${parsed.toolCalls.size} tool call(s) · ${toStage.size} queued")
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("3. Parse & Verify Reply") }

                                roundTripFollowUp?.let { env ->
                                    CairnSunkenBox(borderColor = style.ok) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("Step 4: Paste Tool Results Back", style = MaterialTheme.typography.labelSmall, color = style.ok, fontWeight = FontWeight.SemiBold)
                                            Text(env.take(420), style = MaterialTheme.typography.bodySmall.copy(fontFamily = CairnMonoFamily), color = style.text2)
                                            CairnSecondaryButton(onClick = {
                                                clipboard.setText(AnnotatedString(env))
                                                viewModel.showToast("Copied follow-up tool results")
                                            }) { Text("Copy Follow-Up") }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. BYOK Provider Vault (OpenRouter, Groq, DeepSeek, Mistral, Together, Fireworks, xAI, Gemini, Anthropic)
                    item {
                        CairnCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable { showApiVault = !showApiVault },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("BYOK Provider Vault (Encrypted)", style = MaterialTheme.typography.titleSmall, color = style.text)
                                    Text(if (showApiVault) "Hide" else "Expand", style = MaterialTheme.typography.labelSmall, color = style.emberText)
                                }
                                if (showApiVault) {
                                    Text("1-Tap OpenAI-Compatible Presets", style = MaterialTheme.typography.labelSmall, color = style.text3)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OpenRouterOAuthHelper.BYOK_PRESETS.forEach { preset ->
                                            CairnSelectChip(
                                                label = preset.label,
                                                selected = vault.customBaseUrl == preset.baseUrl,
                                                onClick = {
                                                    val kind = if (preset.id == "openrouter") DirectAiProviderKind.OPENROUTER
                                                    else DirectAiProviderKind.OPENAI_COMPATIBLE
                                                    viewModel.selectDirectAiProvider(
                                                        kind = kind,
                                                        modelId = preset.defaultModel,
                                                        baseUrl = preset.baseUrl
                                                    )
                                                    viewModel.showToast(preset.freeModelHint)
                                                }
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = style.line)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        DirectAiProviderKind.entries.forEach { kind ->
                                            CairnSelectChip(
                                                label = kind.label,
                                                selected = vault.activeProviderKind == kind,
                                                onClick = { viewModel.selectDirectAiProvider(kind) }
                                            )
                                        }
                                    }
                                    val scopedModels = remember(vault.activeProviderKind, vault.customBaseUrl) {
                                        ProviderModelCatalog.modelsFor(vault.activeProviderKind, vault.customBaseUrl)
                                    }
                                    val scopedProviderName = remember(vault.activeProviderKind, vault.customBaseUrl) {
                                        ProviderModelCatalog.providerDisplayLabel(vault.activeProviderKind, vault.customBaseUrl)
                                    }
                                    if (scopedModels.isNotEmpty()) {
                                        HorizontalDivider(color = style.line)
                                        Text(
                                            "$scopedProviderName models",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = style.text3
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            scopedModels.forEach { model ->
                                                CairnSelectChip(
                                                    label = model.label.substringBefore(" ("),
                                                    selected = vault.selectedModelId == model.id,
                                                    isEmberHighlight = model.isFreeTier,
                                                    onClick = {
                                                        viewModel.selectDirectAiProvider(
                                                            kind = vault.activeProviderKind,
                                                            modelId = model.id,
                                                            baseUrl = vault.customBaseUrl.ifBlank { vault.activeProviderKind.defaultBaseUrl }
                                                        )
                                                        viewModel.showToast("Active $scopedProviderName model: ${model.id}")
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    if (vault.activeProviderKind.requiresApiKey) {
                                        val hasKey = vault.apiKeysByProvider[vault.activeProviderKind.id].orEmpty().isNotBlank()
                                        OutlinedTextField(
                                            value = apiKeyDraft,
                                            onValueChange = { apiKeyDraft = it },
                                            label = { Text("${vault.activeProviderKind.label} Key (${if (hasKey) "Saved" else "Encrypted"})") },
                                            visualTransformation = PasswordVisualTransformation(),
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            CairnPrimaryButton(
                                                onClick = {
                                                    viewModel.setDirectAiApiKey(vault.activeProviderKind, apiKeyDraft)
                                                    apiKeyDraft = ""
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Save Key") }
                                            if (hasKey) {
                                                CairnSecondaryButton(
                                                    onClick = { viewModel.setDirectAiApiKey(vault.activeProviderKind, "") }
                                                ) { Text("Clear") }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 5. Honest Provider OAuth Policy Matrix
                    item {
                        CairnCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Provider OAuth Compatibility Matrix", style = MaterialTheme.typography.titleSmall, color = style.text)
                                Text(
                                    "Cairn only implements ToS-compliant auth. Scraping consumer CLI/web OAuth tokens risks account bans.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                                OpenRouterOAuthHelper.PROVIDER_OAUTH_POLICY_MATRIX.forEach { policy ->
                                    val restricted = policy.status == OAuthSupportStatus.TOS_RESTRICTED.name
                                    CairnSunkenBox(borderColor = if (restricted) style.danger else style.line) {
                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(policy.providerName, style = MaterialTheme.typography.labelMedium, color = style.text, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                                CairnTagBadge(policy.badge, isEmber = !restricted)
                                            }
                                            Text(policy.summary, style = MaterialTheme.typography.bodySmall, color = style.text2)
                                            Text(policy.recommendedWorkaround, style = MaterialTheme.typography.labelSmall, color = if (restricted) style.danger else style.ok)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 6. Exportable opencode.json, .mcp.json & A2A Agent Card
                    item {
                        CairnCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Open-Source Config Exports", style = MaterialTheme.typography.titleSmall, color = style.text)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CairnSecondaryButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(OpenSourceHarnessClient.exportOpenCodeConfigJson(includePluginCount = pluginSpecs.size)))
                                            viewModel.showToast("Copied opencode.json")
                                        }
                                    ) { Text("Copy opencode.json") }
                                    CairnSecondaryButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(McpProtocolKernel.exportMcpJsonConfig(includePluginCount = pluginSpecs.size)))
                                            viewModel.showToast("Copied .mcp.json")
                                        }
                                    ) { Text("Copy .mcp.json") }
                                    CairnSecondaryButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(McpProtocolKernel.exportA2aAgentCard(pluginSpecs)))
                                            viewModel.showToast("Copied A2A Agent Card")
                                        }
                                    ) { Text("Copy A2A Card") }
                                }
                            }
                        }
                    }
                }
            }

            AiHubTab.TOOLS -> {
                val filtered = remember(allMcpTools, toolSearch) {
                    val q = toolSearch.trim().lowercase()
                    allMcpTools.filter {
                        q.isBlank() || it.name.lowercase().contains(q) || it.description.lowercase().contains(q) || it.source.lowercase().contains(q)
                    }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = toolSearch,
                            onValueChange = { toolSearch = it },
                            placeholder = { Text("Search ${allMcpTools.size} MCP tools...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    dryRunOutput?.let { output ->
                        item {
                            CairnSunkenBox(borderColor = style.ok) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("MCP JSON-RPC Result", style = MaterialTheme.typography.labelSmall, color = style.ok, fontWeight = FontWeight.SemiBold)
                                        Box(
                                            modifier = Modifier
                                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                                .clip(RoundedCornerShape(style.smallCorner))
                                                .clickable(role = Role.Button) { dryRunOutput = null }
                                                .padding(horizontal = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("Clear", style = MaterialTheme.typography.labelSmall, color = style.text2)
                                        }
                                    }
                                    Text(output, style = MaterialTheme.typography.bodySmall.copy(fontFamily = CairnMonoFamily), color = style.text)
                                }
                            }
                        }
                    }
                    items(filtered, key = { it.name }) { tool ->
                        CairnCard {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(tool.title, style = MaterialTheme.typography.titleSmall, color = style.text, modifier = Modifier.weight(1f))
                                    CairnTagBadge(
                                        text = if (tool.source == "plugin") "PLUGIN" else tool.riskTier.name,
                                        isEmber = tool.source == "plugin" || tool.riskTier != ToolRiskTier.READ_ONLY
                                    )
                                }
                                Text(tool.name, style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), color = style.text3)
                                Text(tool.description, style = MaterialTheme.typography.bodySmall, color = style.text2)
                                if (tool.riskTier == ToolRiskTier.READ_ONLY) {
                                    CairnSecondaryButton(onClick = {
                                        val rpc = CloudAiHubEngine.hubJson.encodeToString(
                                            JsonObject.serializer(),
                                            buildJsonObject {
                                                put("jsonrpc", "2.0")
                                                put("id", 1)
                                                put("method", "tools/call")
                                                put("params", buildJsonObject {
                                                    put("name", tool.name)
                                                    put("arguments", buildJsonObject {})
                                                })
                                            }
                                        )
                                        val out = McpProtocolKernel.dispatchJsonRpc(
                                            rawJson = rpc,
                                            state = appState,
                                            pluginSpecs = pluginSpecs,
                                            grantedCapsByPlugin = grantedCaps,
                                            allowWrite = false
                                        )
                                        dryRunOutput = CloudAiHubEngine.hubJson.encodeToString(JsonObject.serializer(), out).take(700)
                                    }) { Text("Dry Run (Read-Only)") }
                                }
                            }
                        }
                    }
                }
            }

            AiHubTab.QUEUE -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (pendingProposals.isEmpty()) {
                        item {
                            CairnCard {
                                Text("Approval queue is clear. Consequential actions appear here for 1-tap review.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                            }
                        }
                    } else {
                        items(pendingProposals, key = { it.id }) { prop ->
                            CairnCard(borderColor = style.ember) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(prop.toolName, style = MaterialTheme.typography.titleSmall, color = style.text)
                                        CairnTagBadge(prop.riskTier.name, isEmber = true)
                                    }
                                    Text(prop.summary, style = MaterialTheme.typography.bodySmall, color = style.text)
                                    if (prop.rationale.isNotBlank()) {
                                        Text(prop.rationale, style = MaterialTheme.typography.labelSmall, color = style.text3)
                                    }
                                    val propDenyReason = denyReasonsById[prop.id].orEmpty()
                                    OutlinedTextField(
                                        value = propDenyReason,
                                        onValueChange = { denyReasonsById[prop.id] = it },
                                        placeholder = { Text("Optional feedback if denying...") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CairnPrimaryButton(
                                            onClick = { viewModel.approveAgentProposal(prop.id) },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Approve Once") }
                                        CairnSecondaryButton(
                                            onClick = {
                                                viewModel.denyAgentProposalWithFeedback(prop.id, propDenyReason)
                                                denyReasonsById.remove(prop.id)
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Deny + Teach") }
                                    }
                                }
                            }
                        }
                    }

                    if (recentActions.isNotEmpty()) {
                        item {
                            HorizontalDivider(color = style.line)
                            Text("Recent Actions (Undoable)", style = MaterialTheme.typography.titleSmall, color = style.text, modifier = Modifier.padding(top = 6.dp))
                        }
                        items(recentActions, key = { it.id }) { rec ->
                            CairnCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(rec.summary, style = MaterialTheme.typography.bodySmall, color = style.text)
                                        Text(rec.toolName, style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), color = style.text3)
                                    }
                                    if (!rec.undone && !rec.beforeStateJson.isNullOrBlank()) {
                                        CairnSecondaryButton(onClick = { viewModel.undoExecutedAgentAction(rec.id) }) {
                                            Text("Undo")
                                        }
                                    } else if (rec.undone) {
                                        CairnTagBadge("Undone")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            AiHubTab.GATEWAY -> {
                AiGatewaySection(appState = appState, viewModel = viewModel)
            }
        }
    }
}
