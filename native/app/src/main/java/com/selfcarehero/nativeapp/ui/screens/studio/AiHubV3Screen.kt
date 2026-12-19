package com.selfcarehero.nativeapp.ui.screens.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.AgentFlightMode
import com.selfcarehero.nativeapp.domain.AiContextGraphBuilder
import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.DirectAiProviderKind
import com.selfcarehero.nativeapp.domain.ToolRiskTier
import com.selfcarehero.nativeapp.domain.WholeAppControlRegistry
import com.selfcarehero.nativeapp.domain.harness.AgentHarnessOrchestrator
import com.selfcarehero.nativeapp.domain.harness.AgentRolePreset
import com.selfcarehero.nativeapp.domain.harness.DeniedActionFeedback
import com.selfcarehero.nativeapp.domain.harness.KeylessExternalBridge
import com.selfcarehero.nativeapp.domain.harness.KeylessToolRoundTripResult
import com.selfcarehero.nativeapp.domain.harness.McpProtocolKernel
import com.selfcarehero.nativeapp.domain.harness.UniversalToolCallParser
import com.selfcarehero.nativeapp.plugins.studio.StudioBlueprintEngine
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.approveAgentProposal
import com.selfcarehero.nativeapp.ui.cancelActiveAgentRun
import com.selfcarehero.nativeapp.ui.clearAgentThread
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.components.ScreenSecurityEffect
import com.selfcarehero.nativeapp.ui.consumePendingAgentPromptDraft
import com.selfcarehero.nativeapp.ui.denyAgentProposalWithFeedback
import com.selfcarehero.nativeapp.ui.openProjectInStudio
import com.selfcarehero.nativeapp.ui.selectDirectAiProvider
import com.selfcarehero.nativeapp.ui.sendAgentPrompt
import com.selfcarehero.nativeapp.ui.setAgentFlightMode
import com.selfcarehero.nativeapp.ui.setDirectAiApiKey
import com.selfcarehero.nativeapp.ui.stageExternalToolProposals
import com.selfcarehero.nativeapp.ui.stagePluginV2DraftForReview
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.undoExecutedAgentAction
import com.selfcarehero.nativeapp.ui.updateAgentContextScope
import com.selfcarehero.nativeapp.ui.updatePluginV2BuilderDraft
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

private enum class AiHubTab(val id: String, val label: String) {
    AGENT("agent", "Agent"),
    BRIDGES("bridges", "No-API Bridges"),
    TOOLS("tools", "MCP Tools"),
    QUEUE("queue", "Queue")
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
    var pasteReplyText by rememberSaveable { mutableStateOf("") }
    var parsedProtocolLabel by rememberSaveable { mutableStateOf<String?>(null) }
    var roundTripFollowUp by rememberSaveable { mutableStateOf<String?>(null) }
    var toolSearch by rememberSaveable { mutableStateOf("") }
    var dryRunOutput by rememberSaveable { mutableStateOf<String?>(null) }
    var customServerUrl by rememberSaveable { mutableStateOf(vault.customBaseUrl.ifBlank { "http://127.0.0.1:11434" }) }
    var customServerModel by rememberSaveable { mutableStateOf(vault.selectedModelId.ifBlank { "llama3.2" }) }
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

    ScreenSecurityEffect(secure = showApiVault)

    val activePreset = remember(selectedPresetId) {
        AgentRolePreset.fromId(selectedPresetId) ?: AgentRolePreset.PLANNER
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg)
            .imePadding()
    ) {
        // === TOP COMMAND BAR ===
        Surface(
            color = style.surface,
            border = BorderStroke(1.dp, style.line),
            shape = RoundedCornerShape(style.cardCorner),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("AI Hub & Harness", style = MaterialTheme.typography.titleMedium, color = style.text, fontWeight = FontWeight.SemiBold)
                            CairnTagBadge("MCP V3", isEmber = true)
                        }
                        Text(
                            "${allMcpTools.size} tools (${pluginSpecs.size} plugin) · ${activePreset.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text3
                        )
                    }
                    if (pendingProposals.isNotEmpty()) {
                        CairnTagBadge("${pendingProposals.size} pending", isEmber = true)
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AiHubTab.entries.forEach { tab ->
                        val label = if (tab == AiHubTab.QUEUE && pendingProposals.isNotEmpty()) {
                            "Queue (${pendingProposals.size})"
                        } else tab.label
                        CairnSelectChip(
                            label = label,
                            selected = activeTab == tab.id,
                            isEmberHighlight = tab == AiHubTab.BRIDGES || (tab == AiHubTab.QUEUE && pendingProposals.isNotEmpty()),
                            onClick = { activeTab = tab.id }
                        )
                    }
                }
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
                    // Presets & Flight Mode Strip
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AgentRolePreset.entries.forEach { preset ->
                                CairnSelectChip(
                                    label = preset.shortLabel,
                                    selected = selectedPresetId == preset.id,
                                    isEmberHighlight = preset == AgentRolePreset.PLUGIN_ARCHITECT,
                                    onClick = {
                                        selectedPresetId = preset.id
                                        viewModel.setAgentFlightMode(preset.recommendedFlightMode)
                                    }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AgentFlightMode.entries.forEach { mode ->
                                CairnSelectChip(
                                    label = mode.label,
                                    selected = vault.flightMode == mode,
                                    onClick = { viewModel.setAgentFlightMode(mode) }
                                )
                            }
                            CairnSelectChip(
                                label = "Clear",
                                selected = false,
                                onClick = { viewModel.clearAgentThread() }
                            )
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
                                            "Works offline, with local Ollama/LM Studio, or via No-API Share Round-Trip with ChatGPT, Claude, Gemini, and DeepSeek.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = style.text3
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            AiContextGraphBuilder.suggestContextualPrompts(originRouteId, originGrowthHubId).take(4).forEach { prompt ->
                                                CairnSelectChip(
                                                    label = prompt.take(36),
                                                    selected = false,
                                                    onClick = { composerText = prompt }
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
                                            horizontalArrangement = Arrangement.SpaceBetween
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
                                                    modifier = Modifier.clickable {
                                                        expandedTraceIds = if (expanded) expandedTraceIds - msg.id else expandedTraceIds + msg.id
                                                    }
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

                    // Composer
                    Surface(
                        color = style.surface,
                        border = BorderStroke(1.dp, style.line),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = composerText,
                                onValueChange = { composerText = it },
                                placeholder = { Text("Ask ${activePreset.shortLabel} or describe a plugin...") },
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
                                    viewModel.showToast("Shared zero-API brief — paste reply in Bridges")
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
                                                viewModel.sendAgentPrompt(toSend, originRouteId, originGrowthHubId, preset = activePreset)
                                                composerText = ""
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Run Harness") }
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
                    // 1. Zero-API Share-Sheet Round-Trip
                    item {
                        CairnCard(borderColor = style.ember) {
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

                    // 2. Keyless Local Servers (Ollama / LM Studio / llama.cpp / Jan / Tailscale HTTPS)
                    item {
                        CairnCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Keyless Local & LAN Servers", style = MaterialTheme.typography.titleSmall, color = style.text)
                                Text(
                                    "Connect straight to local open-source models with zero API keys. Android allows plain HTTP strictly on localhost, 127.0.0.1, or 10.0.2.2; use HTTPS (e.g. Tailscale Serve) over Wi-Fi.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    KeylessExternalBridge.LOCAL_PRESETS.forEach { preset ->
                                        CairnSelectChip(
                                            label = preset.label,
                                            selected = customServerUrl == preset.baseUrl,
                                            onClick = {
                                                customServerUrl = preset.baseUrl
                                                customServerModel = preset.defaultModel
                                                viewModel.showToast(preset.setupHint)
                                            }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = customServerUrl,
                                    onValueChange = { customServerUrl = it },
                                    label = { Text("Server Base URL") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = customServerModel,
                                    onValueChange = { customServerModel = it },
                                    label = { Text("Model ID") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                CairnPrimaryButton(
                                    onClick = {
                                        val err = KeylessExternalBridge.validateKeylessEndpointUrl(customServerUrl)
                                        if (err != null) {
                                            viewModel.showToast(err)
                                        } else {
                                            viewModel.selectDirectAiProvider(
                                                kind = DirectAiProviderKind.LOCAL_OLLAMA,
                                                modelId = customServerModel,
                                                baseUrl = customServerUrl
                                            )
                                            viewModel.showToast("Connected preset: $customServerModel")
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Activate Local Endpoint") }
                            }
                        }
                    }

                    // 3. Exportable .mcp.json & A2A Agent Card
                    item {
                        CairnCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Open-Source Config Exports", style = MaterialTheme.typography.titleSmall, color = style.text)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CairnSecondaryButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(McpProtocolKernel.exportMcpJsonConfig(includePluginCount = pluginSpecs.size)))
                                            viewModel.showToast("Copied .mcp.json")
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Copy .mcp.json") }
                                    CairnSecondaryButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(McpProtocolKernel.exportA2aAgentCard(pluginSpecs)))
                                            viewModel.showToast("Copied A2A Agent Card")
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Copy A2A Card") }
                                }
                            }
                        }
                    }

                    // 4. Optional API Key Vault (never required)
                    item {
                        CairnCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showApiVault = !showApiVault },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Optional Direct API Keys", style = MaterialTheme.typography.titleSmall, color = style.text)
                                    Text(if (showApiVault) "Hide" else "Expand", style = MaterialTheme.typography.labelSmall, color = style.emberText)
                                }
                                if (showApiVault) {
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
                                    if (vault.activeProviderKind.requiresApiKey) {
                                        OutlinedTextField(
                                            value = apiKeyDraft,
                                            onValueChange = { apiKeyDraft = it },
                                            label = { Text("${vault.activeProviderKind.label} Key (encrypted)") },
                                            visualTransformation = PasswordVisualTransformation(),
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        CairnPrimaryButton(onClick = {
                                            viewModel.setDirectAiApiKey(vault.activeProviderKind, apiKeyDraft)
                                            apiKeyDraft = ""
                                        }) { Text("Save to Encrypted Vault") }
                                    }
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
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("MCP JSON-RPC Result", style = MaterialTheme.typography.labelSmall, color = style.ok, fontWeight = FontWeight.SemiBold)
                                        Text("Clear", style = MaterialTheme.typography.labelSmall, color = style.text3, modifier = Modifier.clickable { dryRunOutput = null })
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
        }
    }
}
