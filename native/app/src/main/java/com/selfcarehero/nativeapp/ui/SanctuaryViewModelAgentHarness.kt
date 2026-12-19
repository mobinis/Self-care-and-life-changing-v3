package com.selfcarehero.nativeapp.ui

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
import com.selfcarehero.nativeapp.domain.WholeAppControlRegistry
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import java.util.concurrent.atomic.AtomicBoolean

internal fun SanctuaryViewModel.updateAgentVault(transform: (AiAgentVaultStore) -> AiAgentVaultStore) {
    val updated = transform(_agentVault.value)
    _agentVault.value = updated
    val seq = agentVaultWriteSeq.incrementAndGet()
    val serialized = runCatching {
        CloudAiHubEngine.hubJson.encodeToString(AiAgentVaultStore.serializer(), updated)
    }.getOrNull() ?: return

    viewModelScope.launch(pluginIoDispatcher) {
        companionStoreMutex.withLock {
            if (agentVaultWriteSeq.get() != seq) return@withLock
            runCatching {
                repository.saveEncryptedCompanionStore("cairn_ai_agent_vault_json", serialized)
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
        val nextModel = modelId?.trim()?.takeIf { it.isNotBlank() } ?: kind.defaultModelId
        val nextBase = cleanBase ?: if (current.activeProviderKind == kind) current.customBaseUrl else kind.defaultBaseUrl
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
    activeAgentCancelFlag.set(true)
    _agentBusy.value = false
    showToast("Stopping active agent turn...")
}

fun SanctuaryViewModel.clearAgentThread() {
    activeAgentCancelFlag.set(true)
    _agentBusy.value = false
    _agentErrorBanner.value = null
    updateAgentVault {
        it.copy(
            messages = emptyList(),
            pendingProposals = emptyList(),
            executedActions = emptyList()
        )
    }
    showToast("Cleared AI conversation & staged actions")
}

fun SanctuaryViewModel.sendAgentPrompt(
    prompt: String,
    routeId: String,
    growthHubId: String?
) {
    val clean = prompt.trim()
    if (clean.isBlank() || _agentBusy.value) return

    activeAgentCancelFlag.set(false)
    val runCancelFlag = activeAgentCancelFlag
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

    viewModelScope.launch(pluginIoDispatcher) {
        try {
            val baseState = repository.getCurrentAppStateSync()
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
                modelId = currentVault.selectedModelId.ifBlank { currentVault.activeProviderKind.defaultModelId },
                apiKey = apiKey,
                contextBundle = refreshedBundle,
                priorConversation = currentVault.messages.dropLast(1),
                cancelFlag = runCancelFlag
            )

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
        } finally {
            _agentBusy.value = false
        }
    }
}

fun SanctuaryViewModel.approveAgentProposal(proposalId: String) {
    val proposal = _agentVault.value.pendingProposals.firstOrNull { it.id == proposalId } ?: return
    if (proposal.status != "pending") return

    viewModelScope.launch(pluginIoDispatcher) {
        val argsObj: JsonObject = runCatching {
            CloudAiHubEngine.hubJson.parseToJsonElement(proposal.argsJson).jsonObject
        }.getOrDefault(buildJsonObject {})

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
