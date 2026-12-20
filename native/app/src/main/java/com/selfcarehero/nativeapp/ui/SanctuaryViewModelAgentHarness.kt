package com.selfcarehero.nativeapp.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.selfcarehero.nativeapp.domain.AgentExecutedActionRecord
import com.selfcarehero.nativeapp.domain.AgentFlightMode
import com.selfcarehero.nativeapp.domain.AgentTurnMessage
import com.selfcarehero.nativeapp.domain.AiAgentVaultStore
import com.selfcarehero.nativeapp.domain.AiContextGraphBuilder
import com.selfcarehero.nativeapp.domain.AiContextScope
import com.selfcarehero.nativeapp.domain.CairnAgentHarnessEngine
import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.DirectAiProviderKind
import com.selfcarehero.nativeapp.domain.ParsedToolInvocation
import com.selfcarehero.nativeapp.domain.WholeAppControlRegistry
import com.selfcarehero.nativeapp.domain.harness.AgentHarnessOrchestrator
import com.selfcarehero.nativeapp.domain.harness.AgentRolePreset
import com.selfcarehero.nativeapp.domain.harness.AgentSquadPreset
import com.selfcarehero.nativeapp.domain.harness.HarnessServerHealth
import com.selfcarehero.nativeapp.domain.harness.McpProtocolKernel
import com.selfcarehero.nativeapp.domain.harness.McpToolDescriptor
import com.selfcarehero.nativeapp.domain.harness.MultiAgentSwarmEngine
import com.selfcarehero.nativeapp.domain.harness.OpenRouterOAuthHelper
import com.selfcarehero.nativeapp.domain.harness.OpenSourceHarnessClient
import com.selfcarehero.nativeapp.domain.harness.ProviderModelCatalog
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceCapability
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Runtime
import com.selfcarehero.nativeapp.plugins.studio.StudioBlueprintEngine
import com.selfcarehero.nativeapp.plugins.studio.StudioEditorState
import com.selfcarehero.nativeapp.plugins.studio.StudioProject
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull

internal fun SanctuaryViewModel.updateAgentVault(transform: (AiAgentVaultStore) -> AiAgentVaultStore) {
    val seq: Long
    val serialized: String?
    synchronized(agentVaultUpdateLock) {
        val updated = transform(_agentVault.value)
        _agentVault.value = updated
        if ("cairn_ai_agent_vault_json" in companionStoreDecryptBlockedKeys) {
            _agentErrorBanner.value = "Encrypted AI agent vault is unreadable and protected — change not persisted."
            showToast("AI agent vault is protected from overwrite")
            return
        }
        seq = agentVaultWriteSeq.incrementAndGet()
        serialized = runCatching {
            CloudAiHubEngine.hubJson.encodeToString(AiAgentVaultStore.serializer(), updated)
        }.getOrNull()
    }
    if (serialized == null) {
        _agentErrorBanner.value = "Could not serialize AI agent vault settings."
        return
    }

    viewModelScope.launch(pluginIoDispatcher) {
        companionStoreMutex.withLock {
            if ("cairn_ai_agent_vault_json" in companionStoreDecryptBlockedKeys) return@withLock
            if (agentVaultWriteSeq.get() != seq) return@withLock
            runCatching {
                repository.saveEncryptedCompanionStore("cairn_ai_agent_vault_json", serialized)
            }.onFailure {
                _agentErrorBanner.value = "Failed to save encrypted AI agent vault."
                showToast("Failed to save AI agent vault")
            }
        }
    }
}

fun SanctuaryViewModel.setAgentFlightMode(mode: AgentFlightMode) {
    updateAgentVault { it.copy(flightMode = mode) }
    showToast("Agent mode: ${mode.label}")
}

fun SanctuaryViewModel.selectDirectAiProvider(
    kind: DirectAiProviderKind,
    modelId: String? = null,
    baseUrl: String? = null
) {
    val cleanBase = baseUrl?.trim()
    if (kind != DirectAiProviderKind.OFFLINE_PLANNER && !cleanBase.isNullOrBlank() &&
        !CloudAiHubEngine.isSafeServerBaseUrl(cleanBase)
    ) {
        _agentErrorBanner.value = "Endpoint URL must be https:// (public host) or localhost / 10.0.2.2."
        showToast("Rejected unsafe provider endpoint URL")
        return
    }
    updateAgentVault { current ->
        val nextBase = cleanBase ?: if (current.activeProviderKind == kind) current.customBaseUrl else kind.defaultBaseUrl
        val nextModel = ProviderModelCatalog.sanitizeModelForProvider(
            modelId = modelId ?: if (current.activeProviderKind == kind && current.customBaseUrl == nextBase) current.selectedModelId else null,
            kind = kind,
            baseUrl = nextBase
        )
        current.copy(
            activeProviderKind = kind,
            selectedModelId = nextModel,
            customBaseUrl = nextBase
        )
    }
    _agentErrorBanner.value = null
}

fun SanctuaryViewModel.setDirectAiApiKey(providerKind: DirectAiProviderKind, apiKey: String) {
    val clean = apiKey.trim()
    if (clean.isNotEmpty() && (clean.length > 512 || clean.any { it.isWhitespace() || it.code < 0x20 || it.code == 0x7F })) {
        _agentErrorBanner.value = "API key contains invalid characters or exceeds maximum length."
        showToast("Invalid API key format")
        return
    }
    updateAgentVault { current ->
        val nextMap = if (clean.isBlank()) {
            current.apiKeysByProvider - providerKind.id
        } else {
            current.apiKeysByProvider + (providerKind.id to clean)
        }
        current.copy(apiKeysByProvider = nextMap)
    }
    _agentErrorBanner.value = null
    if (clean.isBlank()) {
        showToast("Removed ${providerKind.label} key from encrypted vault")
    } else {
        showToast("Saved ${providerKind.label} key securely in encrypted vault")
    }
}

fun SanctuaryViewModel.updateAgentContextScope(scope: AiContextScope) {
    updateAgentVault { it.copy(contextScope = scope) }
}

fun SanctuaryViewModel.toggleAgentJournalEntry(entryId: String) {
    updateAgentVault { current ->
        val existing = current.contextScope.selectedJournalEntryIds
        val next = if (entryId in existing) existing - entryId else (existing + entryId).takeLast(3)
        current.copy(contextScope = current.contextScope.copy(selectedJournalEntryIds = next))
    }
}

fun SanctuaryViewModel.addAgentRedactionTerm(term: String) {
    val clean = term.trim()
    if (clean.length < 2) return
    updateAgentVault { current ->
        val list = (current.contextScope.customRedactions + clean).distinct().take(24)
        current.copy(contextScope = current.contextScope.copy(customRedactions = list))
    }
}

fun SanctuaryViewModel.removeAgentRedactionTerm(term: String) {
    updateAgentVault { current ->
        current.copy(
            contextScope = current.contextScope.copy(
                customRedactions = current.contextScope.customRedactions.filterNot { it == term }
            )
        )
    }
}

fun SanctuaryViewModel.cancelActiveAgentRun() {
    activeAgentRunId.incrementAndGet()
    activeAgentCancelFlag.set(true)
    activeAgentJob?.cancel()
    activeAgentJob = null
    _agentBusy.value = false
    showToast("Stopping active agent turn...")
}

fun SanctuaryViewModel.clearAgentThread() {
    activeAgentRunId.incrementAndGet()
    activeAgentCancelFlag.set(true)
    activeAgentJob?.cancel()
    activeAgentJob = null
    _agentBusy.value = false
    _agentErrorBanner.value = null
    updateAgentVault {
        it.copy(
            messages = emptyList(),
            pendingProposals = emptyList(),
            executedActions = emptyList(),
            deniedFeedback = emptyList()
        )
    }
    showToast("Cleared AI conversation & staged actions")
}

fun SanctuaryViewModel.setPendingAgentPromptDraft(prompt: String?) {
    _pendingAgentPromptDraft.value = prompt?.trim()?.takeIf { it.isNotBlank() }?.take(2000)
}

fun SanctuaryViewModel.consumePendingAgentPromptDraft(): String? {
    val current = _pendingAgentPromptDraft.value
    _pendingAgentPromptDraft.value = null
    return current
}

fun SanctuaryViewModel.updateStudioEditorState(next: StudioEditorState) {
    _studioEditorState.value = next
}

fun SanctuaryViewModel.openProjectInStudio(project: StudioProject) {
    _studioEditorState.value = StudioBlueprintEngine.createInitialState(project)
}

fun SanctuaryViewModel.sendAgentPrompt(
    prompt: String,
    routeId: String,
    growthHubId: String?,
    preset: AgentRolePreset = AgentRolePreset.PLANNER
) {
    val clean = prompt.trim()
    if (clean.isBlank() || _agentBusy.value) return

    val runId = activeAgentRunId.incrementAndGet()
    val runCancelFlag = AtomicBoolean(false)
    activeAgentCancelFlag = runCancelFlag
    val now = System.currentTimeMillis()
    val vaultSnapshot = _agentVault.value
    val bundle = AiContextGraphBuilder.buildContextBundle(
        state = appState.value,
        routeId = routeId,
        growthHubId = growthHubId,
        scope = vaultSnapshot.contextScope,
        journalMetadataById = _journalCompanionStore.value.metadataById
    )
    val userMessage = AgentTurnMessage(
        id = DateTimeUtils.nextUniqueId("umsg", now),
        role = "user",
        text = clean,
        flightMode = vaultSnapshot.flightMode,
        routeContext = bundle.routeFocusSummary,
        timestampMs = now
    )

    _agentBusy.value = true
    _agentErrorBanner.value = null
    updateAgentVault { current ->
        current.copy(messages = (current.messages + userMessage).takeLast(40))
    }

    activeAgentJob = viewModelScope.launch(pluginIoDispatcher) {
        try {
            val baseState = repository.getCurrentAppStateSync()
            if (runCancelFlag.get() || activeAgentRunId.get() != runId) return@launch
            val refreshedBundle = AiContextGraphBuilder.buildContextBundle(
                state = baseState,
                routeId = routeId,
                growthHubId = growthHubId,
                scope = _agentVault.value.contextScope,
                journalMetadataById = _journalCompanionStore.value.metadataById
            )
            val currentVault = _agentVault.value
            val effectiveBaseUrl = if (currentVault.activeProviderKind == DirectAiProviderKind.CAIRN_GATEWAY) {
                currentVault.customBaseUrl.ifBlank { _cloudAiSession.value.gatewayBaseUrl }
            } else {
                currentVault.customBaseUrl.ifBlank { currentVault.activeProviderKind.defaultBaseUrl }
            }
            val apiKey = currentVault.apiKeysByProvider[currentVault.activeProviderKind.id].orEmpty()

            val outcome = CairnAgentHarnessEngine.runAgentLoop(
                initialState = baseState,
                userPrompt = clean,
                flightMode = currentVault.flightMode,
                providerKind = currentVault.activeProviderKind,
                baseUrl = effectiveBaseUrl,
                modelId = ProviderModelCatalog.sanitizeModelForProvider(
                    modelId = currentVault.selectedModelId,
                    kind = currentVault.activeProviderKind,
                    baseUrl = effectiveBaseUrl
                ),
                apiKey = apiKey,
                contextBundle = refreshedBundle,
                priorConversation = currentVault.messages.dropLast(1),
                cancelFlag = runCancelFlag,
                deniedFeedback = currentVault.deniedFeedback,
                preset = preset,
                openCodeUsername = currentVault.openCodeUsername,
                openCodePassword = currentVault.openCodePassword
            )

            if (runCancelFlag.get() || activeAgentRunId.get() != runId) return@launch

            val updated = outcome.updatedState
            if (updated != null) {
                val remindersChanged = updated.rm != baseState.rm ||
                    updated.advancedReminders != baseState.advancedReminders ||
                    updated.multiDayAlarms != baseState.multiDayAlarms
                updateStateLocked(rescheduleAlarms = remindersChanged) { updated }
            }

            updateAgentVault { latest ->
                latest.copy(
                    messages = (latest.messages + outcome.assistantMessage).takeLast(40),
                    pendingProposals = (latest.pendingProposals + outcome.newProposals).takeLast(30),
                    executedActions = (latest.executedActions + outcome.executedActions).takeLast(30)
                )
            }
            _agentErrorBanner.value = outcome.errorBanner
            outcome.hostEffects.forEach { effect ->
                _agentHostEffects.tryEmit(effect)
            }
        } catch (ce: CancellationException) {
            throw ce
        } finally {
            if (activeAgentRunId.get() == runId) {
                _agentBusy.value = false
                activeAgentJob = null
            }
        }
    }
}

fun SanctuaryViewModel.approveAgentProposal(proposalId: String) {
    val proposal = _agentVault.value.pendingProposals.firstOrNull { it.id == proposalId } ?: return
    if (proposal.status != "pending") return

    viewModelScope.launch(pluginIoDispatcher) {
        val argsObj: JsonObject = runCatching {
            CloudAiHubEngine.hubJson.parseToJsonElement(proposal.argsJson) as? JsonObject
        }.getOrNull() ?: buildJsonObject {}

        // Route plugin-contributed MCP tools (`plugin_*`) through the sandboxed Plugin V2 runtime
        if (proposal.toolName.startsWith("plugin_")) {
            val registrySnapshot = pluginV2Store.loadRegistrySafe().plugins
            val packagesById = registrySnapshot.filter { it.enabled }.mapNotNull { rec ->
                pluginV2Store.loadInstalledPackage(rec.pluginId)?.let { rec.pluginId to it }
            }.toMap()
            val specs = McpProtocolKernel.extractPluginToolSpecs(registrySnapshot, packagesById)
            val matched = specs.firstOrNull { spec ->
                proposal.toolName == McpProtocolKernel.buildPluginToolName(spec.pluginId, spec.workflowId)
            }
            if (matched == null) {
                val errMsg = "Plugin tool '${proposal.toolName}' is disabled or removed."
                updateAgentVault { current ->
                    current.copy(
                        pendingProposals = current.pendingProposals.map {
                            if (it.id == proposalId) it.copy(status = "failed", validationError = errMsg) else it
                        }
                    )
                }
                showToast(errMsg)
                return@launch
            }
            val installed = registrySnapshot.firstOrNull { it.pluginId == matched.pluginId }
            val permitted = installed != null && installed.enabled && (
                matched.requiredCapability == PluginWorkspaceCapability.PLUGIN_STORAGE.id ||
                    matched.requiredCapability in installed.grantedCapabilities
                )
            if (!permitted || installed == null) {
                val errMsg = "Grant capability '${matched.requiredCapability}' to '${matched.pluginName}' first."
                updateAgentVault { current ->
                    current.copy(
                        pendingProposals = current.pendingProposals.map {
                            if (it.id == proposalId) it.copy(status = "failed", validationError = errMsg) else it
                        }
                    )
                }
                showToast(errMsg)
                return@launch
            }
            val pkg = packagesById[matched.pluginId]
            val workflow = pkg?.workflows?.firstOrNull { it.id == matched.workflowId }
            val summaryText = if (pkg != null && workflow != null) {
                val curState = pluginV2Store.loadState(matched.pluginId, pkg)
                val inputs = buildMap {
                    argsObj.forEach { (k, v) ->
                        (v as? JsonPrimitive)?.contentOrNull?.let { put(k, it) }
                    }
                }
                val wfRes = PluginWorkspaceV2Runtime.executeWorkflow(
                    pkg = pkg,
                    workflow = workflow,
                    state = curState,
                    grantedCapabilities = installed.grantedCapabilities.toSet(),
                    inputs = inputs
                )
                if (!wfRes.ok) {
                    val errMsg = wfRes.errorMessage ?: "Plugin workflow failed."
                    updateAgentVault { current ->
                        current.copy(
                            pendingProposals = current.pendingProposals.map {
                                if (it.id == proposalId) it.copy(status = "failed", validationError = errMsg) else it
                            }
                        )
                    }
                    showToast(errMsg)
                    return@launch
                }
                pluginV2Store.saveState(wfRes.nextState)
                if (_activePluginV2Id.value == matched.pluginId) {
                    _activePluginV2State.value = wfRes.nextState
                }
                if (wfRes.pendingHostActions.isNotEmpty()) {
                    _pendingPluginV2CairnActions.value = (_pendingPluginV2CairnActions.value + wfRes.pendingHostActions).takeLast(12)
                }
                wfRes.messages.firstOrNull()
                    ?: if (wfRes.pendingHostActions.isNotEmpty()) {
                        "Ran '${matched.workflowTitle}' — review ${wfRes.pendingHostActions.size} proposed Cairn action(s)."
                    } else {
                        "Ran plugin workflow '${matched.workflowTitle}'"
                    }
            } else {
                openPluginWorkspaceV2(matched.pluginId)
                "Opened plugin workspace '${matched.pluginName}'"
            }
            val rec = AgentExecutedActionRecord(
                id = DateTimeUtils.nextUniqueId("act_plug", System.currentTimeMillis()),
                toolName = proposal.toolName,
                category = proposal.category,
                riskTier = proposal.riskTier,
                summary = summaryText,
                beforeStateJson = null,
                afterSummary = summaryText,
                timestampMs = System.currentTimeMillis()
            )
            updateAgentVault { current ->
                current.copy(
                    pendingProposals = current.pendingProposals.map {
                        if (it.id == proposalId) it.copy(status = "approved", validationError = null) else it
                    },
                    executedActions = (current.executedActions + rec).takeLast(30)
                )
            }
            showToast(summaryText)
            return@launch
        }

        var execResult = WholeAppControlRegistry.executeTool(
            state = repository.getCurrentAppStateSync(),
            toolName = proposal.toolName,
            args = argsObj,
            allowWrite = true
        )

        if (!execResult.ok) {
            updateAgentVault { current ->
                current.copy(
                    pendingProposals = current.pendingProposals.map {
                        if (it.id == proposalId) it.copy(status = "failed", validationError = execResult.rejectedReason ?: execResult.summary) else it
                    }
                )
            }
            showToast(execResult.rejectedReason ?: execResult.summary)
            return@launch
        }

        val needsAlarmResched = proposal.toolName == "create_gentle_reminder" || proposal.toolName == "reschedule_time_block"
        if (execResult.nextState != null) {
            val committed = updateStateLocked(rescheduleAlarms = needsAlarmResched, toast = execResult.summary) { currentState ->
                execResult = WholeAppControlRegistry.executeTool(
                    state = currentState,
                    toolName = proposal.toolName,
                    args = argsObj,
                    allowWrite = true
                )
                if (execResult.ok) execResult.nextState else null
            }
            if (committed == null && !execResult.ok) {
                updateAgentVault { current ->
                    current.copy(
                        pendingProposals = current.pendingProposals.map {
                            if (it.id == proposalId) it.copy(status = "failed", validationError = execResult.rejectedReason ?: execResult.summary) else it
                        }
                    )
                }
                return@launch
            }
        } else {
            showToast(execResult.summary)
        }

        val actionRecord = AgentExecutedActionRecord(
            id = DateTimeUtils.nextUniqueId("act_ok", System.currentTimeMillis()),
            toolName = proposal.toolName,
            category = proposal.category,
            riskTier = proposal.riskTier,
            summary = execResult.summary,
            beforeStateJson = execResult.beforeStateJson,
            afterSummary = execResult.summary,
            timestampMs = System.currentTimeMillis()
        )
        updateAgentVault { current ->
            current.copy(
                pendingProposals = current.pendingProposals.map {
                    if (it.id == proposalId) it.copy(status = "approved", validationError = null) else it
                },
                executedActions = (current.executedActions + actionRecord).takeLast(30)
            )
        }
        execResult.hostEffect?.let { _agentHostEffects.tryEmit(it) }
    }
}

fun SanctuaryViewModel.rejectAgentProposal(proposalId: String) {
    updateAgentVault { current ->
        current.copy(
            pendingProposals = current.pendingProposals.map {
                if (it.id == proposalId) it.copy(status = "rejected") else it
            }
        )
    }
    showToast("Dismissed staged action")
}

fun SanctuaryViewModel.denyAgentProposalWithFeedback(proposalId: String, reason: String) {
    val cleanReason = reason.trim().take(240)
    updateAgentVault { current ->
        val prop = current.pendingProposals.firstOrNull { it.id == proposalId } ?: return@updateAgentVault current
        val nextFeedback = (current.deniedFeedback + AgentHarnessOrchestrator.buildDenyFeedbackEntry(prop, cleanReason)).takeLast(12)
        current.copy(
            pendingProposals = current.pendingProposals.map {
                if (it.id == proposalId) it.copy(status = "rejected") else it
            },
            deniedFeedback = nextFeedback
        )
    }
    showToast("Denied & saved feedback for next turn")
}

fun SanctuaryViewModel.stageExternalToolProposals(
    proposals: List<Pair<ParsedToolInvocation, McpToolDescriptor>>
): Int {
    if (proposals.isEmpty()) return 0
    val now = System.currentTimeMillis()
    val staged = proposals.mapIndexed { idx, (call, tool) ->
        AgentHarnessOrchestrator.stageProposalFromCall(call, tool, nowMs = now, index = idx)
    }
    updateAgentVault { current ->
        current.copy(pendingProposals = (current.pendingProposals + staged).takeLast(30))
    }
    showToast("Staged ${staged.size} action(s) in Queue for approval")
    return staged.size
}

fun SanctuaryViewModel.undoExecutedAgentAction(actionId: String) {
    val record = _agentVault.value.executedActions.firstOrNull { it.id == actionId } ?: return
    if (record.undone || record.beforeStateJson.isNullOrBlank()) {
        showToast("Undo snapshot unavailable for this action")
        return
    }
    val snapshot = WholeAppControlRegistry.decodeSnapshot(record.beforeStateJson)
    if (snapshot == null) {
        showToast("Could not decode undo snapshot")
        return
    }
    viewModelScope.launch(pluginIoDispatcher) {
        val committed = updateStateLocked(rescheduleAlarms = true, toast = "Undid: ${record.summary}") { snapshot }
        if (committed != null) {
            updateAgentVault { current ->
                current.copy(
                    executedActions = current.executedActions.map {
                        if (it.id == actionId) it.copy(undone = true) else it
                    }
                )
            }
        }
    }
}

fun SanctuaryViewModel.setActiveSquadId(squadId: String) {
    val squad = AgentSquadPreset.fromId(squadId) ?: return
    updateAgentVault { it.copy(activeSquadId = squad.id) }
}

/**
 * Starts compliant OpenRouter OAuth 2.0 PKCE (S256) flow in the user's system browser.
 * Returns the authorization URL so callers can offer clipboard fallback if no browser resolves.
 */
fun SanctuaryViewModel.startOpenRouterOAuth(context: Context): String {
    val session = OpenRouterOAuthHelper.createPkceSession()
    updateAgentVault { it.copy(pendingOAuthVerifier = session.codeVerifier) }
    _agentErrorBanner.value = null
    val launched = runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(session.authorizationUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.isSuccess
    if (launched) {
        showToast("Finish sign-in in browser — returns to Cairn automatically")
    } else {
        showToast("No browser found — copied OpenRouter sign-in link")
    }
    return session.authorizationUrl
}

fun SanctuaryViewModel.handleOpenRouterOAuthCallback(code: String) {
    val cleanCode = code.trim()
    if (cleanCode.isBlank()) return
    val runId = activeAgentRunId.incrementAndGet()
    val runCancelFlag = AtomicBoolean(false)
    activeAgentCancelFlag = runCancelFlag
    _agentBusy.value = true
    _agentErrorBanner.value = null
    activeAgentJob = viewModelScope.launch(pluginIoDispatcher) {
        try {
            // On cold start from a browser OAuth redirect, hydrate the encrypted agent vault before checking PKCE verifier.
            var verifier = _agentVault.value.pendingOAuthVerifier.orEmpty().trim()
            if (verifier.length < 16) {
                companionStoreMutex.withLock {
                    verifier = _agentVault.value.pendingOAuthVerifier.orEmpty().trim()
                    if (verifier.length < 16) {
                        val agentLoad = runCatching {
                            repository.loadEncryptedCompanionStoreChecked("cairn_ai_agent_vault_json")
                        }.getOrElse { com.selfcarehero.nativeapp.data.CompanionStoreLoadResult.DecryptFailed(it) }
                        if (agentLoad is com.selfcarehero.nativeapp.data.CompanionStoreLoadResult.DecryptFailed) {
                            companionStoreDecryptBlockedKeys.add("cairn_ai_agent_vault_json")
                            _agentErrorBanner.value = "Encrypted AI agent vault could not be decrypted and is protected from overwrite."
                            showToast("AI agent vault could not be decrypted")
                            return@launch
                        }
                        val encAgentVault = (agentLoad as? com.selfcarehero.nativeapp.data.CompanionStoreLoadResult.Loaded)?.json
                        if (!encAgentVault.isNullOrBlank()) {
                            runCatching {
                                CloudAiHubEngine.hubJson.decodeFromString(AiAgentVaultStore.serializer(), encAgentVault)
                            }.onSuccess { loadedVault ->
                                if (agentVaultWriteSeq.get() == 0L) {
                                    _agentVault.value = loadedVault
                                }
                                verifier = loadedVault.pendingOAuthVerifier.orEmpty().trim()
                            }
                        }
                    }
                }
            }
            if (verifier.length < 16) {
                _agentErrorBanner.value = "OAuth session expired or missing verifier — tap Sign in with OpenRouter again."
                showToast("Restart OpenRouter sign-in")
                return@launch
            }
            val res = OpenRouterOAuthHelper.exchangeCodeForApiKey(
                authCode = cleanCode,
                codeVerifier = verifier,
                cancelFlag = runCancelFlag
            )
            if (runCancelFlag.get() || activeAgentRunId.get() != runId) return@launch
            res.onSuccess { exchanged ->
                updateAgentVault { current ->
                    val nextModel = if (current.activeProviderKind == DirectAiProviderKind.OPENROUTER &&
                        current.selectedModelId.isNotBlank()
                    ) {
                        current.selectedModelId
                    } else {
                        DirectAiProviderKind.OPENROUTER.defaultModelId
                    }
                    current.copy(
                        activeProviderKind = DirectAiProviderKind.OPENROUTER,
                        selectedModelId = nextModel,
                        customBaseUrl = DirectAiProviderKind.OPENROUTER.defaultBaseUrl,
                        apiKeysByProvider = current.apiKeysByProvider + (DirectAiProviderKind.OPENROUTER.id to exchanged.apiKey),
                        pendingOAuthVerifier = null,
                        openRouterUserId = exchanged.userId
                    )
                }
                showToast("OpenRouter connected! Free & paid models ready.")
            }.onFailure { err ->
                updateAgentVault { it.copy(pendingOAuthVerifier = null) }
                val safeMsg = CloudAiHubEngine.redactSensitiveText(err.message ?: "OAuth token exchange failed.")
                _agentErrorBanner.value = safeMsg
                showToast(safeMsg)
            }
        } catch (ce: CancellationException) {
            throw ce
        } finally {
            if (activeAgentRunId.get() == runId) {
                _agentBusy.value = false
                activeAgentJob = null
            }
        }
    }
}

fun SanctuaryViewModel.disconnectOpenRouterOAuth() {
    updateAgentVault { current ->
        val nextKeys = current.apiKeysByProvider - DirectAiProviderKind.OPENROUTER.id
        val nextProvider = if (current.activeProviderKind == DirectAiProviderKind.OPENROUTER) {
            DirectAiProviderKind.OFFLINE_PLANNER
        } else current.activeProviderKind
        current.copy(
            apiKeysByProvider = nextKeys,
            activeProviderKind = nextProvider,
            openRouterUserId = null,
            pendingOAuthVerifier = null
        )
    }
    showToast("Disconnected OpenRouter & cleared key from vault")
}

fun SanctuaryViewModel.configureOpenCodeBridge(
    baseUrl: String,
    modelId: String,
    username: String = "",
    password: String = ""
) {
    val cleanBase = baseUrl.trim().trimEnd('/')
    if (!CloudAiHubEngine.isSafeServerBaseUrl(cleanBase)) {
        _agentErrorBanner.value = "Endpoint URL must be HTTPS (public host) or localhost / 127.0.0.1 / 10.0.2.2."
        showToast("Rejected unsafe server URL")
        return
    }
    val cleanUser = username.trim().take(128)
    val cleanPass = password.take(256)
    val nextModel = modelId.trim().ifBlank { DirectAiProviderKind.OPENCODE_SERVER.defaultModelId }
    updateAgentVault { current ->
        current.copy(
            activeProviderKind = DirectAiProviderKind.OPENCODE_SERVER,
            customBaseUrl = cleanBase,
            selectedModelId = nextModel,
            openCodeUsername = cleanUser,
            openCodePassword = cleanPass
        )
    }
    _agentErrorBanner.value = null
    showToast("Activated OpenCode bridge: $cleanBase")
}

fun SanctuaryViewModel.probeHarnessServer(
    baseUrl: String? = null,
    username: String? = null,
    password: String? = null,
    onResult: (HarnessServerHealth) -> Unit
) {
    val current = _agentVault.value
    val targetUrl = (baseUrl ?: current.customBaseUrl.ifBlank { current.activeProviderKind.defaultBaseUrl }).trim()
    val targetUser = username ?: current.openCodeUsername
    val targetPass = password ?: current.openCodePassword
    viewModelScope.launch(pluginIoDispatcher) {
        val health = OpenSourceHarnessClient.probeServerHealth(
            baseUrl = targetUrl,
            username = targetUser,
            password = targetPass
        )
        withContext(Dispatchers.Main) {
            onResult(health)
        }
    }
}

fun SanctuaryViewModel.appendLocalAgentNote(title: String, body: String) {
    val now = System.currentTimeMillis()
    val msg = AgentTurnMessage(
        id = DateTimeUtils.nextUniqueId("cli_msg", now),
        role = "assistant",
        text = if (title.isBlank()) body else "**$title**\n$body",
        flightMode = _agentVault.value.flightMode,
        providerLabel = "Harness CLI",
        modelId = "local",
        timestampMs = now
    )
    updateAgentVault { current ->
        current.copy(messages = (current.messages + msg).takeLast(40))
    }
}

fun SanctuaryViewModel.runAgentSquad(
    squad: AgentSquadPreset,
    prompt: String,
    routeId: String,
    growthHubId: String?
) {
    val clean = prompt.trim().ifBlank { "Build a realistic, low-friction plan for today." }
    if (_agentBusy.value) return

    val runId = activeAgentRunId.incrementAndGet()
    val runCancelFlag = AtomicBoolean(false)
    activeAgentCancelFlag = runCancelFlag
    val now = System.currentTimeMillis()
    val vaultSnapshot = _agentVault.value
    val bundle = AiContextGraphBuilder.buildContextBundle(
        state = appState.value,
        routeId = routeId,
        growthHubId = growthHubId,
        scope = vaultSnapshot.contextScope,
        journalMetadataById = _journalCompanionStore.value.metadataById
    )
    val userMessage = AgentTurnMessage(
        id = DateTimeUtils.nextUniqueId("sq_user", now),
        role = "user",
        text = "[Squad: ${squad.shortLabel}] $clean",
        flightMode = vaultSnapshot.flightMode,
        routeContext = bundle.routeFocusSummary,
        timestampMs = now
    )

    _agentBusy.value = true
    _agentErrorBanner.value = null
    updateAgentVault { current ->
        current.copy(
            activeSquadId = squad.id,
            messages = (current.messages + userMessage).takeLast(40)
        )
    }

    activeAgentJob = viewModelScope.launch(pluginIoDispatcher) {
        try {
            val baseState = repository.getCurrentAppStateSync()
            if (runCancelFlag.get() || activeAgentRunId.get() != runId) return@launch
            val refreshedBundle = AiContextGraphBuilder.buildContextBundle(
                state = baseState,
                routeId = routeId,
                growthHubId = growthHubId,
                scope = _agentVault.value.contextScope,
                journalMetadataById = _journalCompanionStore.value.metadataById
            )
            val currentVault = _agentVault.value
            val effectiveBaseUrl = if (currentVault.activeProviderKind == DirectAiProviderKind.CAIRN_GATEWAY) {
                currentVault.customBaseUrl.ifBlank { _cloudAiSession.value.gatewayBaseUrl }
            } else {
                currentVault.customBaseUrl.ifBlank { currentVault.activeProviderKind.defaultBaseUrl }
            }
            val apiKey = currentVault.apiKeysByProvider[currentVault.activeProviderKind.id].orEmpty()

            val outcome = MultiAgentSwarmEngine.runSquad(
                squad = squad,
                initialState = baseState,
                userPrompt = clean,
                flightMode = currentVault.flightMode,
                providerKind = currentVault.activeProviderKind,
                baseUrl = effectiveBaseUrl,
                modelId = currentVault.selectedModelId.ifBlank { currentVault.activeProviderKind.defaultModelId },
                apiKey = apiKey,
                contextBundle = refreshedBundle,
                cancelFlag = runCancelFlag,
                deniedFeedback = currentVault.deniedFeedback,
                openCodeUsername = currentVault.openCodeUsername,
                openCodePassword = currentVault.openCodePassword
            )

            if (runCancelFlag.get() || activeAgentRunId.get() != runId) return@launch

            val updated = outcome.updatedState
            if (updated != null) {
                val remindersChanged = updated.rm != baseState.rm ||
                    updated.advancedReminders != baseState.advancedReminders ||
                    updated.multiDayAlarms != baseState.multiDayAlarms
                updateStateLocked(rescheduleAlarms = remindersChanged) { updated }
            }

            updateAgentVault { latest ->
                latest.copy(
                    messages = (latest.messages + outcome.assistantMessage).takeLast(40),
                    pendingProposals = (latest.pendingProposals + outcome.newProposals).takeLast(30),
                    executedActions = (latest.executedActions + outcome.executedActions).takeLast(30)
                )
            }
            _agentErrorBanner.value = outcome.errorBanner
            outcome.hostEffects.forEach { effect ->
                _agentHostEffects.tryEmit(effect)
            }
            showToast("${squad.shortLabel} squad finished · ${outcome.newProposals.size} staged")
        } catch (ce: CancellationException) {
            throw ce
        } finally {
            if (activeAgentRunId.get() == runId) {
                _agentBusy.value = false
                activeAgentJob = null
            }
        }
    }
}

