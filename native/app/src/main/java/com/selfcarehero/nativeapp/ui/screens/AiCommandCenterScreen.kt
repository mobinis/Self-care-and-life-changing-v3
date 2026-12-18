package com.selfcarehero.nativeapp.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AgentExecutedActionRecord
import com.selfcarehero.nativeapp.domain.AgentFlightMode
import com.selfcarehero.nativeapp.domain.AgentPendingActionProposal
import com.selfcarehero.nativeapp.domain.AgentStepTrace
import com.selfcarehero.nativeapp.domain.AgentTurnMessage
import com.selfcarehero.nativeapp.domain.AiContextGraphBuilder
import com.selfcarehero.nativeapp.domain.DirectAiProviderKind
import com.selfcarehero.nativeapp.domain.ManualAiHandoffEngine
import com.selfcarehero.nativeapp.domain.ManualAiIntent
import com.selfcarehero.nativeapp.domain.ToolRiskTier
import com.selfcarehero.nativeapp.domain.WholeAppControlRegistry
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.addAgentRedactionTerm
import com.selfcarehero.nativeapp.ui.addManualAiRedactionTerm
import com.selfcarehero.nativeapp.ui.addManualAiShortcut
import com.selfcarehero.nativeapp.ui.approveAgentProposal
import com.selfcarehero.nativeapp.ui.approveManualAiProposal
import com.selfcarehero.nativeapp.ui.buildCurrentManualAiBrief
import com.selfcarehero.nativeapp.ui.cancelActiveAgentRun
import com.selfcarehero.nativeapp.ui.clearAgentThread
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.components.ManualAiHandoffContent
import com.selfcarehero.nativeapp.ui.components.ScreenSecurityEffect
import com.selfcarehero.nativeapp.ui.recordManualAiBriefHandoff
import com.selfcarehero.nativeapp.ui.rejectAgentProposal
import com.selfcarehero.nativeapp.ui.rejectManualAiProposal
import com.selfcarehero.nativeapp.ui.removeAgentRedactionTerm
import com.selfcarehero.nativeapp.ui.removeManualAiRedactionTerm
import com.selfcarehero.nativeapp.ui.selectDirectAiProvider
import com.selfcarehero.nativeapp.ui.sendAgentPrompt
import com.selfcarehero.nativeapp.ui.setAgentFlightMode
import com.selfcarehero.nativeapp.ui.setDirectAiApiKey
import com.selfcarehero.nativeapp.ui.setManualAiIntent
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.CairnSectionKicker
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.toggleAgentJournalEntry
import com.selfcarehero.nativeapp.ui.toggleManualAiJournalEntrySelection
import com.selfcarehero.nativeapp.ui.toggleManualAiLowRiskPreApproval
import com.selfcarehero.nativeapp.ui.undoExecutedAgentAction
import com.selfcarehero.nativeapp.ui.undoManualAiHistoryEntry
import com.selfcarehero.nativeapp.ui.updateAgentContextScope
import com.selfcarehero.nativeapp.ui.updateManualAiContextSelection
import com.selfcarehero.nativeapp.ui.updateManualAiGoalDraft
import com.selfcarehero.nativeapp.ui.updateManualAiRawReply
import com.selfcarehero.nativeapp.ui.validateAndStageManualAiReply

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiCommandCenterScreen(
    viewModel: SanctuaryViewModel,
    originRouteId: String,
    originGrowthHubId: String?,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    val vault by viewModel.agentVault.collectAsState()
    val busy by viewModel.agentBusy.collectAsState()
    val errorBanner by viewModel.agentErrorBanner.collectAsState()
    val journalRecords by viewModel.journalRecords.collectAsState()

    var composerText by rememberSaveable { mutableStateOf("") }
    var lastSentPrompt by rememberSaveable { mutableStateOf("") }
    var showProviderVault by remember { mutableStateOf(false) }
    var showContextInspector by remember { mutableStateOf(false) }
    var showToolsAndHandoff by remember { mutableStateOf(false) }
    val expandedTraces = remember { mutableStateOf(setOf<String>()) }
    val listState = rememberLazyListState()

    ScreenSecurityEffect(secure = showProviderVault || showContextInspector)

    val contextBundle = remember(appState, originRouteId, originGrowthHubId, vault.contextScope) {
        AiContextGraphBuilder.buildContextBundle(
            state = appState,
            routeId = originRouteId,
            growthHubId = originGrowthHubId,
            scope = vault.contextScope
        )
    }
    val suggestedPrompts = remember(originRouteId, originGrowthHubId) {
        AiContextGraphBuilder.suggestContextualPrompts(originRouteId, originGrowthHubId)
    }

    val activeProvider = vault.activeProviderKind
    val hasKeyForProvider = !activeProvider.requiresApiKey ||
        !vault.apiKeysByProvider[activeProvider.id].isNullOrBlank()
    val effectiveProviderTag = if (hasKeyForProvider) {
        "${activeProvider.label} · ${vault.selectedModelId.ifBlank { activeProvider.defaultModelId }}"
    } else {
        "On-Device Planner (${activeProvider.label} key missing)"
    }

    val pendingProposals = remember(vault.pendingProposals) {
        vault.pendingProposals.filter { it.status == "pending" || it.status == "failed" }
    }
    val recentActions = remember(vault.executedActions) {
        vault.executedActions.takeLast(6).reversed()
    }

    LaunchedEffect(vault.messages.size, pendingProposals.size) {
        if (vault.messages.isNotEmpty()) {
            listState.animateScrollToItem(0)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg)
    ) {
        // Top Flight Deck: Context Awareness + Skydive Mode Switcher + Vault/Scope controls
        Surface(
            color = style.surface,
            border = BorderStroke(1.dp, style.line),
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            shape = RoundedCornerShape(style.cardCorner)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "CONTEXT: ${contextBundle.routeFocusSummary}",
                            style = CairnSectionKicker,
                            color = style.emberText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = effectiveProviderTag,
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = CairnMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    CairnSecondaryButton(
                        onClick = { showProviderVault = true },
                        isActive = !hasKeyForProvider,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(CairnIcons.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (hasKeyForProvider) "Vault" else "Add Key",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                // 3-Segment Skydive Mode Bar: Freefall | OpenSky | Spacedive
                CairnSunkenBox(contentPadding = PaddingValues(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AgentFlightMode.entries.forEach { mode ->
                            val isSelected = vault.flightMode == mode
                            Surface(
                                shape = RoundedCornerShape(style.smallCorner),
                                color = if (isSelected) style.primary else Color.Transparent,
                                tonalElevation = 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(style.smallCorner))
                                    .clickable { viewModel.setAgentFlightMode(mode) }
                                    .semantics {
                                        role = Role.Tab
                                        selected = isSelected
                                        contentDescription = "${mode.label} mode: ${mode.shortSummary}"
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSelected) style.onPrimary else style.text2,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = when (mode) {
                                            AgentFlightMode.FREEFALL -> "Auto Safe"
                                            AgentFlightMode.OPENSKY -> "Approve"
                                            AgentFlightMode.SPACEDIVE -> "Deep 6-Hop"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) style.onPrimary.copy(alpha = 0.85f) else style.text3,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Compact utility bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnSecondaryButton(
                        onClick = { showContextInspector = true },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(CairnIcons.SlidersHorizontal, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Context (${contextBundle.byteSize / 1000}.${(contextBundle.byteSize % 1000) / 100}KB)",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    CairnSecondaryButton(
                        onClick = { showToolsAndHandoff = true },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(CairnIcons.Wrench, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "29 Tools & Handoff",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (vault.messages.isNotEmpty() || pendingProposals.isNotEmpty()) {
                        CairnSecondaryButton(
                            onClick = { viewModel.clearAgentThread() },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(CairnIcons.Trash2, contentDescription = "Clear thread", tint = style.danger, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }

        // Conversation, Staged Approvals, and Undo Ledger in one flat LazyColumn
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!errorBanner.isNullOrBlank()) {
                item(key = "agent_error_banner") {
                    Surface(
                        shape = RoundedCornerShape(style.controlCorner),
                        color = style.dangerSoft,
                        border = BorderStroke(1.dp, style.danger),
                        tonalElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = errorBanner.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = style.danger,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            if (lastSentPrompt.isNotBlank()) {
                                CairnSecondaryButton(
                                    onClick = { viewModel.sendAgentPrompt(lastSentPrompt, originRouteId, originGrowthHubId) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text("Retry", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            if (pendingProposals.isNotEmpty()) {
                item(key = "pending_proposals_kicker") {
                    Text(
                        text = "STAGED PROPOSALS (${pendingProposals.size})",
                        style = CairnSectionKicker,
                        color = style.emberText
                    )
                }
                items(pendingProposals, key = { "prop_${it.id}" }) { proposal ->
                    ProposalDiffCard(
                        proposal = proposal,
                        onApprove = { viewModel.approveAgentProposal(proposal.id) },
                        onReject = { viewModel.rejectAgentProposal(proposal.id) }
                    )
                }
            }

            if (recentActions.isNotEmpty()) {
                item(key = "executed_actions_kicker") {
                    Text(
                        text = "RECENT APPLIED ACTIONS (REVERSIBLE)",
                        style = CairnSectionKicker,
                        color = style.text2
                    )
                }
                items(recentActions, key = { "exec_${it.id}" }) { record ->
                    ExecutedActionLedgerCard(
                        record = record,
                        onUndo = { viewModel.undoExecutedAgentAction(record.id) }
                    )
                }
            }

            if (vault.messages.isEmpty()) {
                item(key = "agent_empty_welcome") {
                    CairnCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(CairnIcons.Bot, contentDescription = null, tint = style.emberText, modifier = Modifier.size(22.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Cairn In-App AI Command Center",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text,
                                    modifier = Modifier.semantics { heading() }
                                )
                                Text(
                                    text = "Context-aware Gemini bot & offline agent harness with 29 whole-app control tools and hard-alarm protection.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                            }
                        }

                        HorizontalDivider(color = style.line)

                        Text(
                            text = "ACTIVE FLIGHT MODE: ${vault.flightMode.label.uppercase()}",
                            style = CairnSectionKicker,
                            color = style.emberText
                        )
                        Text(
                            text = when (vault.flightMode) {
                                AgentFlightMode.FREEFALL -> "Freefall reads any hub and auto-applies safe edits (habits, time blocks, goals, recall notes, journal) with 1-tap Undo, while holding consequential changes for approval."
                                AgentFlightMode.OPENSKY -> "OpenSky reads freely to build context, then stages every app change as a diff card for your 1-tap Approve or Reject."
                                AgentFlightMode.SPACEDIVE -> "Spacedive runs up to 6 deep cross-hub inspection hops across Today, Time Blocking, Goals, Life Systems, Recall, Life Atlas, and Insights before proposing your coordinated plan."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )

                        HorizontalDivider(color = style.line)

                        Text(
                            text = "QUICK CONTEXTUAL PROMPTS",
                            style = CairnSectionKicker,
                            color = style.text2
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            suggestedPrompts.forEach { suggestion ->
                                CairnSelectChip(
                                    label = suggestion,
                                    selected = false,
                                    isEmberHighlight = true,
                                    onClick = {
                                        lastSentPrompt = suggestion
                                        viewModel.sendAgentPrompt(suggestion, originRouteId, originGrowthHubId)
                                    }
                                )
                            }
                        }
                    }
                }
            } else {
                items(vault.messages.reversed(), key = { "msg_${it.id}" }) { msg ->
                    val isTraceOpen = msg.id in expandedTraces.value
                    AgentConversationMessageCard(
                        msg = msg,
                        traceExpanded = isTraceOpen,
                        onToggleTrace = {
                            expandedTraces.value = if (isTraceOpen) {
                                expandedTraces.value - msg.id
                            } else {
                                expandedTraces.value + msg.id
                            }
                        }
                    )
                }
            }
        }

        // Bottom Thumb-Zone Docked Composer
        Surface(
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = composerText,
                    onValueChange = { composerText = it },
                    placeholder = {
                        Text(
                            text = if (busy) "Running ${vault.flightMode.label}..." else "Ask Gemini or run ${vault.flightMode.label}...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    enabled = !busy,
                    maxLines = 3,
                    modifier = Modifier.weight(1f)
                )
                if (busy) {
                    CairnSecondaryButton(
                        onClick = { viewModel.cancelActiveAgentRun() },
                        isActive = true
                    ) {
                        Icon(CairnIcons.Square, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Stop")
                    }
                } else {
                    CairnPrimaryButton(
                        onClick = {
                            val clean = composerText.trim()
                            if (clean.isNotBlank()) {
                                lastSentPrompt = clean
                                composerText = ""
                                viewModel.sendAgentPrompt(clean, originRouteId, originGrowthHubId)
                            }
                        },
                        enabled = composerText.isNotBlank()
                    ) {
                        Text("Run")
                    }
                }
            }
        }
    }

    // 1. Provider & Keystore Vault Dialog
    if (showProviderVault) {
        ProviderVaultDialog(
            vaultProvider = vault.activeProviderKind,
            selectedModelId = vault.selectedModelId,
            customBaseUrl = vault.customBaseUrl,
            savedKeysMap = vault.apiKeysByProvider,
            onDismiss = { showProviderVault = false },
            onSelectProvider = { kind, model, url -> viewModel.selectDirectAiProvider(kind, model, url) },
            onSaveApiKey = { kind, key -> viewModel.setDirectAiApiKey(kind, key) }
        )
    }

    // 2. Context Graph & Privacy Inspector Dialog
    if (showContextInspector) {
        ContextScopeInspectorDialog(
            vaultScope = vault.contextScope,
            bundle = contextBundle,
            journalRecords = journalRecords.take(8),
            onDismiss = { showContextInspector = false },
            onUpdateScope = { viewModel.updateAgentContextScope(it) },
            onToggleJournal = { viewModel.toggleAgentJournalEntry(it) },
            onAddRedaction = { viewModel.addAgentRedactionTerm(it) },
            onRemoveRedaction = { viewModel.removeAgentRedactionTerm(it) }
        )
    }

    // 3. Whole-App Tools Directory & No-Key Browser Handoff Dialog
    if (showToolsAndHandoff) {
        val manualSession by viewModel.manualAiSession.collectAsState()
        val parseErrors by viewModel.manualAiLastParseErrors.collectAsState()
        val repairPrompt by viewModel.manualAiRepairPrompt.collectAsState()
        val preparedBrief = viewModel.buildCurrentManualAiBrief()
        ToolsAndManualHandoffDialog(
            viewModel = viewModel,
            manualSession = manualSession,
            parseErrors = parseErrors,
            repairPrompt = repairPrompt,
            preparedBrief = preparedBrief,
            onDismiss = { showToolsAndHandoff = false }
        )
    }
}

@Composable
private fun AgentConversationMessageCard(
    msg: AgentTurnMessage,
    traceExpanded: Boolean,
    onToggleTrace: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val isUser = msg.role == "user"
    CairnCard(
        color = if (isUser) style.emberSoft else style.surface,
        borderColor = if (isUser) style.ember.copy(alpha = 0.4f) else style.line
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isUser) "YOU" else msg.providerLabel.ifBlank { "CAIRN CO-PILOT" }.uppercase(),
                style = CairnSectionKicker,
                color = if (isUser) style.emberText else style.text2
            )
            CairnTagBadge(
                text = "${msg.flightMode.label}${msg.modelId.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""}",
                isEmber = !isUser
            )
        }
        Text(
            text = msg.text,
            style = MaterialTheme.typography.bodyMedium,
            color = style.text
        )
        if (msg.traceSteps.isNotEmpty()) {
            CairnSecondaryButton(
                onClick = onToggleTrace,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (traceExpanded) "Hide Trace (${msg.traceSteps.size} steps)" else "Inspect Harness Trace (${msg.traceSteps.size} steps)",
                    style = MaterialTheme.typography.labelSmall
                )
            }
            if (traceExpanded) {
                CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                    msg.traceSteps.forEach { step: AgentStepTrace ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CairnTagBadge(
                                text = step.phase.uppercase(),
                                isEmber = step.phase == "execute" || step.phase == "propose",
                                tint = if (!step.ok) style.danger else null
                            )
                            Text(
                                text = "${step.toolName}: ${step.summary}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (step.ok) style.text2 else style.danger,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProposalDiffCard(
    proposal: AgentPendingActionProposal,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    CairnCard(
        color = style.surfaceRaised,
        borderColor = if (proposal.status == "failed") style.danger else style.ember
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CairnTagBadge(
                text = "${proposal.category.uppercase()} · ${proposal.riskTier.name}",
                isEmber = proposal.riskTier != ToolRiskTier.CONSEQUENTIAL
            )
            Text(
                text = proposal.toolName,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = CairnMonoFamily,
                color = style.text3
            )
        }
        Text(
            text = proposal.summary,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = style.text
        )
        if (proposal.rationale.isNotBlank()) {
            Text(
                text = proposal.rationale,
                style = MaterialTheme.typography.bodySmall,
                color = style.text2
            )
        }
        if (!proposal.validationError.isNullOrBlank()) {
            Text(
                text = proposal.validationError,
                style = MaterialTheme.typography.labelSmall,
                color = style.danger
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnSecondaryButton(
                onClick = onReject,
                modifier = Modifier.weight(1f)
            ) {
                Text("Dismiss")
            }
            CairnPrimaryButton(
                onClick = onApprove,
                modifier = Modifier.weight(1f)
            ) {
                Icon(CairnIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Approve")
            }
        }
    }
}

@Composable
private fun ExecutedActionLedgerCard(
    record: AgentExecutedActionRecord,
    onUndo: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    CairnSunkenBox(
        borderColor = if (record.undone) style.line else style.ok.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = record.summary,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = if (record.undone) style.text3 else style.text
                )
                Text(
                    text = "${record.toolName} · ${if (record.undone) "Reverted" else "Applied"}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = CairnMonoFamily,
                    color = if (record.undone) style.text3 else style.ok
                )
            }
            if (!record.undone && !record.beforeStateJson.isNullOrBlank()) {
                CairnSecondaryButton(
                    onClick = onUndo,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(CairnIcons.Undo2, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Undo", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProviderVaultDialog(
    vaultProvider: DirectAiProviderKind,
    selectedModelId: String,
    customBaseUrl: String,
    savedKeysMap: Map<String, String>,
    onDismiss: () -> Unit,
    onSelectProvider: (DirectAiProviderKind, String?, String?) -> Unit,
    onSaveApiKey: (DirectAiProviderKind, String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var draftKind by remember { mutableStateOf(vaultProvider) }
    var draftModel by remember(draftKind) {
        mutableStateOf(if (draftKind == vaultProvider) selectedModelId.ifBlank { draftKind.defaultModelId } else draftKind.defaultModelId)
    }
    var draftUrl by remember(draftKind) {
        mutableStateOf(if (draftKind == vaultProvider) customBaseUrl.ifBlank { draftKind.defaultBaseUrl } else draftKind.defaultBaseUrl)
    }
    var draftKey by remember(draftKind) { mutableStateOf("") }
    var urlError by remember { mutableStateOf<String?>(null) }

    val existingKey = savedKeysMap[draftKind.id].orEmpty()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surfaceRaised,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Direct AI Provider & Key Vault",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "API keys stay on-device inside Android Keystore AES-GCM Room storage and are sent strictly in request headers directly to your chosen endpoint.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DirectAiProviderKind.entries.forEach { kind ->
                        CairnSelectChip(
                            label = kind.label,
                            selected = draftKind == kind,
                            isEmberHighlight = true,
                            onClick = {
                                draftKind = kind
                                draftModel = kind.defaultModelId
                                draftUrl = kind.defaultBaseUrl
                                urlError = null
                            }
                        )
                    }
                }

                if (draftKind == DirectAiProviderKind.GOOGLE_GEMINI) {
                    Text("RECOMMENDED GEMINI MODELS", style = CairnSectionKicker, color = style.text2)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AiContextGraphBuilder.GEMINI_RECOMMENDED_MODELS.forEach { (id, label) ->
                            CairnSelectChip(
                                label = label,
                                selected = draftModel == id,
                                isEmberHighlight = true,
                                onClick = { draftModel = id }
                            )
                        }
                    }
                }

                if (draftKind != DirectAiProviderKind.OFFLINE_PLANNER) {
                    OutlinedTextField(
                        value = draftModel,
                        onValueChange = { draftModel = it },
                        label = { Text("Model ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draftUrl,
                        onValueChange = { draftUrl = it; urlError = null },
                        label = { Text("Base URL (https:// or http://localhost / 10.0.2.2)") },
                        isError = urlError != null,
                        supportingText = urlError?.let { err -> { Text(err, color = style.danger) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (draftKind.requiresApiKey) {
                    CairnSunkenBox {
                        Text(
                            text = if (existingKey.isNotBlank()) {
                                "Key stored (${existingKey.take(4)}...${existingKey.takeLast(3)})"
                            } else {
                                "No key saved yet for ${draftKind.label}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = CairnMonoFamily,
                            color = if (existingKey.isNotBlank()) style.ok else style.warn
                        )
                        OutlinedTextField(
                            value = draftKey,
                            onValueChange = { draftKey = it },
                            label = { Text("Paste ${draftKind.label} API Key") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            CairnPrimaryButton(
                                onClick = {
                                    if (draftKey.isNotBlank()) {
                                        onSaveApiKey(draftKind, draftKey)
                                        draftKey = ""
                                    }
                                },
                                enabled = draftKey.isNotBlank(),
                                modifier = Modifier.weight(1f)
                            ) { Text("Save Key") }
                            if (existingKey.isNotBlank()) {
                                CairnSecondaryButton(
                                    onClick = { onSaveApiKey(draftKind, "") },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Remove Key", color = style.danger) }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = {
                            val cleanUrl = draftUrl.trim()
                            if (draftKind != DirectAiProviderKind.OFFLINE_PLANNER &&
                                cleanUrl.isNotBlank() &&
                                !cleanUrl.startsWith("https://") &&
                                !cleanUrl.startsWith("http://localhost") &&
                                !cleanUrl.startsWith("http://127.0.0.1") &&
                                !cleanUrl.startsWith("http://10.0.2.2")
                            ) {
                                urlError = "Use https:// or local development address."
                                return@CairnPrimaryButton
                            }
                            onSelectProvider(draftKind, draftModel, cleanUrl)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Use Provider") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContextScopeInspectorDialog(
    vaultScope: com.selfcarehero.nativeapp.domain.AiContextScope,
    bundle: com.selfcarehero.nativeapp.domain.AiContextGraphBundle,
    journalRecords: List<com.selfcarehero.nativeapp.domain.JournalHubRecord>,
    onDismiss: () -> Unit,
    onUpdateScope: (com.selfcarehero.nativeapp.domain.AiContextScope) -> Unit,
    onToggleJournal: (String) -> Unit,
    onAddRedaction: (String) -> Unit,
    onRemoveRedaction: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var redactionInput by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surfaceRaised,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Context Graph & Privacy Scope",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = bundle.secretExcludedNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CairnSelectChip(
                        label = "Today & Blocks",
                        selected = vaultScope.includeTodayTimeline,
                        onClick = { onUpdateScope(vaultScope.copy(includeTodayTimeline = !vaultScope.includeTodayTimeline)) }
                    )
                    CairnSelectChip(
                        label = "Goals & Roadmap",
                        selected = vaultScope.includeGoalsAndRoadmap,
                        onClick = { onUpdateScope(vaultScope.copy(includeGoalsAndRoadmap = !vaultScope.includeGoalsAndRoadmap)) }
                    )
                    CairnSelectChip(
                        label = "Life Systems",
                        selected = vaultScope.includeLifeSystems,
                        onClick = { onUpdateScope(vaultScope.copy(includeLifeSystems = !vaultScope.includeLifeSystems)) }
                    )
                    CairnSelectChip(
                        label = "Habits & Skills",
                        selected = vaultScope.includeHabitsAndSkills,
                        onClick = { onUpdateScope(vaultScope.copy(includeHabitsAndSkills = !vaultScope.includeHabitsAndSkills)) }
                    )
                    CairnSelectChip(
                        label = "Recall & Learning",
                        selected = vaultScope.includeRecallAndLearning,
                        onClick = { onUpdateScope(vaultScope.copy(includeRecallAndLearning = !vaultScope.includeRecallAndLearning)) }
                    )
                    CairnSelectChip(
                        label = "Life Atlas",
                        selected = vaultScope.includeLifeAtlasAndBody,
                        onClick = { onUpdateScope(vaultScope.copy(includeLifeAtlasAndBody = !vaultScope.includeLifeAtlasAndBody)) }
                    )
                    CairnSelectChip(
                        label = "Mood & Urges",
                        selected = vaultScope.includeUrgesAndMood,
                        onClick = { onUpdateScope(vaultScope.copy(includeUrgesAndMood = !vaultScope.includeUrgesAndMood)) }
                    )
                    CairnSelectChip(
                        label = "Becoming (Opt-In)",
                        selected = vaultScope.includeBecoming,
                        onClick = { onUpdateScope(vaultScope.copy(includeBecoming = !vaultScope.includeBecoming)) }
                    )
                }

                if (journalRecords.isNotEmpty()) {
                    Text("OPT-IN JOURNAL ENTRIES (MAX 3)", style = CairnSectionKicker, color = style.text2)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        journalRecords.forEach { rec ->
                            CairnSelectChip(
                                label = rec.metadata.title.ifBlank { rec.entry.d }.take(28),
                                selected = rec.entry.id in vaultScope.selectedJournalEntryIds,
                                isEmberHighlight = true,
                                onClick = { onToggleJournal(rec.entry.id) }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = redactionInput,
                        onValueChange = { redactionInput = it },
                        label = { Text("Redact term (e.g. phone/name)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    CairnSecondaryButton(
                        onClick = {
                            if (redactionInput.trim().length >= 2) {
                                onAddRedaction(redactionInput)
                                redactionInput = ""
                            }
                        }
                    ) { Text("Hide") }
                }
                if (vaultScope.customRedactions.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        vaultScope.customRedactions.forEach { term ->
                            CairnSelectChip(
                                label = "✕ $term",
                                selected = true,
                                onClick = { onRemoveRedaction(term) }
                            )
                        }
                    }
                }

                Text(
                    text = "OUTGOING PAYLOAD INSPECTOR (${bundle.byteSize} bytes · ${bundle.totalRedactedMatches} redacted)",
                    style = CairnSectionKicker,
                    color = style.emberText,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
                CairnSunkenBox {
                    Text(
                        text = bundle.promptPrefix.take(1400),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = CairnMonoFamily,
                        color = style.text2
                    )
                }

                CairnPrimaryButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Done") }
            }
        }
    }
}

@Composable
private fun ToolsAndManualHandoffDialog(
    viewModel: SanctuaryViewModel,
    manualSession: com.selfcarehero.nativeapp.domain.ManualAiHandoffSessionState,
    parseErrors: List<String>,
    repairPrompt: String?,
    preparedBrief: com.selfcarehero.nativeapp.domain.PreparedAiHandoffBrief,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    var activeTab by rememberSaveable { mutableStateOf("tools") } // tools | handoff

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surfaceRaised,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Whole-App Controls & Handoff",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CairnSelectChip(
                        label = "29 App Tools",
                        selected = activeTab == "tools",
                        isEmberHighlight = true,
                        onClick = { activeTab = "tools" },
                        modifier = Modifier.weight(1f)
                    )
                    CairnSelectChip(
                        label = "No-Key Brief Handoff",
                        selected = activeTab == "handoff",
                        isEmberHighlight = true,
                        onClick = { activeTab = "handoff" },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (activeTab == "tools") {
                    CairnSunkenBox {
                        Text(
                            text = "HARD ALARM SAFETY BOUNDARY",
                            style = CairnSectionKicker,
                            color = style.danger
                        )
                        Text(
                            text = "Phone wake-up and medicine alarms are locked on-device. AI tools can inspect gentle reminders or create new normal reminders only.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                    WholeAppControlRegistry.TOOLS.forEach { tool ->
                        CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tool.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
                                CairnTagBadge(
                                    text = tool.riskTier.name,
                                    isEmber = tool.riskTier != ToolRiskTier.READ_ONLY
                                )
                            }
                            Text(
                                text = "${tool.name} — ${tool.description}",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        }
                    }
                } else {
                    ManualAiHandoffContent(
                        appState = appState,
                        session = manualSession,
                        preparedBrief = preparedBrief,
                        parseErrors = parseErrors,
                        repairPrompt = repairPrompt,
                        onSelectIntent = viewModel::setManualAiIntent,
                        onUpdateGoalDraft = viewModel::updateManualAiGoalDraft,
                        onUpdateContextSelection = viewModel::updateManualAiContextSelection,
                        onToggleJournalEntry = viewModel::toggleManualAiJournalEntrySelection,
                        onAddRedactionTerm = viewModel::addManualAiRedactionTerm,
                        onRemoveRedactionTerm = viewModel::removeManualAiRedactionTerm,
                        onAddShortcut = viewModel::addManualAiShortcut,
                        onRecordHandoff = viewModel::recordManualAiBriefHandoff,
                        onUpdateRawReply = viewModel::updateManualAiRawReply,
                        onValidateRawReply = viewModel::validateAndStageManualAiReply,
                        onApproveProposal = viewModel::approveManualAiProposal,
                        onRejectProposal = viewModel::rejectManualAiProposal,
                        onToggleLowRiskPreApproval = viewModel::toggleManualAiLowRiskPreApproval,
                        onUndoHistoryEntry = viewModel::undoManualAiHistoryEntry,
                        onShowToast = viewModel::showToast
                    )
                }

                CairnPrimaryButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Close") }
            }
        }
    }
}
