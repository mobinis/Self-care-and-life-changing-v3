package com.selfcarehero.nativeapp.ui

import androidx.lifecycle.viewModelScope
import com.selfcarehero.nativeapp.domain.AiGatewayEngine
import com.selfcarehero.nativeapp.domain.AiGatewayOutcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean

fun SanctuaryViewModel.requestAiGatewayAssistance(
    taskId: String,
    prompt: String,
    targetRecordId: String? = null,
    selectedContextIds: Set<String> = emptySet()
) {
    cancelAiGatewayRequest()
    val flag = AtomicBoolean(false)
    activeAiGatewayCancelFlag = flag
    _aiGatewayBusy.value = true
    _aiGatewayError.value = null
    _aiGatewayProposal.value = null
    _aiGatewayOfflinePrompt.value = null
    val configSnapshot = _aiGatewayConfig.value
    val stateSnapshot = appState.value
    activeAiGatewayJob = viewModelScope.launch(Dispatchers.IO) {
        try {
            val result = withContext(Dispatchers.Default) {
                withTimeoutOrNull(configSnapshot.timeoutSeconds.coerceIn(5, 120) * 1_000L + 1_000L) {
                    AiGatewayEngine.requestAssistance(
                        state = stateSnapshot,
                        config = configSnapshot,
                        taskId = taskId,
                        userPrompt = prompt,
                        targetRecordId = targetRecordId,
                        selectedContextIds = selectedContextIds,
                        cancelFlag = flag
                    )
                }
            }
            if (flag.get()) return@launch
            if (result == null) {
                _aiGatewayError.value = "AI request timed out. Your prompt package remains available offline."
                _aiGatewayOfflinePrompt.value = AiGatewayEngine.offlinePrompt(stateSnapshot, configSnapshot, taskId, prompt)
                return@launch
            }
            when (result) {
                is AiGatewayOutcome.Failure -> {
                    _aiGatewayError.value = result.message
                    _aiGatewayOfflinePrompt.value = result.offlinePrompt.takeIf { it.isNotBlank() }
                }
                is AiGatewayOutcome.ProposalReady -> {
                    // Revalidate the latest task/scope/record grants immediately before exposing the draft.
                    val latest = _aiGatewayConfig.value
                    val latestPayload = AiGatewayEngine.buildScopedPayload(stateSnapshot, latest, taskId, prompt, selectedContextIds)
                    val permission = AiGatewayEngine.canSendPayload(latest, latestPayload)
                    if (!permission.allowed) {
                        _aiGatewayError.value = permission.reason ?: "Permission was revoked while the request was running."
                        return@launch
                    }
                    if (latestPayload.includedIds != result.payload.includedIds) {
                        _aiGatewayError.value = "Permissions changed while the request was running. Review the current preview and try again."
                        return@launch
                    }
                    _aiGatewayProposal.value = result.proposal
                    showToast("AI draft ready — review it before any action")
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (err: Exception) {
            _aiGatewayError.value = "AI request failed (${err::class.java.simpleName})."
            logSanitizedWarning("requestAiGatewayAssistance", err)
        } finally {
            if (activeAiGatewayCancelFlag === flag) {
                _aiGatewayBusy.value = false
                activeAiGatewayJob = null
            }
        }
    }
}

fun SanctuaryViewModel.approveAiGatewayProposal(proposalId: String) {
    val proposal = _aiGatewayProposal.value?.takeIf { it.id == proposalId } ?: return
    val latestConfig = _aiGatewayConfig.value
    val permission = AiGatewayEngine.canApplyProposal(latestConfig, proposal)
    if (!permission.allowed) {
        _aiGatewayError.value = permission.reason ?: "Proposal is no longer permitted."
        return
    }
    when (proposal.actionKind) {
        AiGatewayEngine.ACTION_CREATE_RECALL_CARD -> {
            if (proposal.recallPrompt.isNullOrBlank() || proposal.recallAnswer.isNullOrBlank()) {
                _aiGatewayError.value = "This draft lacks a complete recall prompt and answer. Nothing was added."
                return
            }
            addLearnedItem(
                title = proposal.title,
                takeaway = proposal.summary,
                pillarId = "learn",
                category = "ai-draft",
                prompt = proposal.recallPrompt,
                answer = proposal.recallAnswer
            )
            showToast("Approved AI draft added to Learning")
        }
        AiGatewayEngine.ACTION_CLASSIFY_CAPTURE -> {
            val captureId = proposal.targetRecordId.orEmpty()
            val suggestedKind = proposal.suggestedCaptureKind
            if (captureId.isBlank() || suggestedKind.isNullOrBlank()) {
                _aiGatewayError.value = "Classification draft is missing its capture ID or suggestion. Nothing changed."
                return
            }
            reclassifyCapture(captureId, suggestedKind)
            showToast("Approved capture classification suggestion")
        }
        else -> {
            _aiGatewayError.value = "This task is note-only; no app data was changed."
            _aiGatewayProposal.value = null
            return
        }
    }
    _aiGatewayProposal.value = null
}

fun SanctuaryViewModel.rejectAiGatewayProposal(proposalId: String) {
    if (_aiGatewayProposal.value?.id == proposalId) {
        _aiGatewayProposal.value = null
        showToast("AI draft dismissed — no app data changed")
    }
}

// Undo a journal AI rewrite when a pre-rewrite original body is still stored.
// Preserves the ability to revert legacy rewrite data created before the
// bounded AI Gateway replaced the old rewrite flow; a no-op (returns null)
// when no original body is stored for the entry.
fun SanctuaryViewModel.restoreJournalPreRewriteOriginal(entryId: String): String? {
    val currentStore = _journalCompanionStore.value
    val meta = currentStore.metadataById[entryId] ?: return null
    val orig = meta.rewriteOriginalBody ?: return null
    val now = System.currentTimeMillis()
    updateState(
        toast = "Original journal text restored",
        onCommitted = { _, _ ->
            val latestStore = _journalCompanionStore.value
            val latestMeta = latestStore.metadataById[entryId] ?: meta
            persistJournalStore(
                latestStore.copy(
                    metadataById = latestStore.metadataById + (entryId to latestMeta.copy(
                        rewriteOriginalBody = null,
                        rewriteProviderLabel = null,
                        updatedAtMs = now
                    ))
                )
            )
        }
    ) { s ->
        s.copy(jr = s.jr.map { j -> if (j.id == entryId) j.copy(t = orig) else j })
    }
    return orig
}

fun SanctuaryViewModel.setAiGatewayEnabled(enabled: Boolean) {
    val next = AiGatewayEngine.withEnabled(_aiGatewayConfig.value, enabled)
    persistAiGatewayConfig(next)
    if (!enabled) cancelAiGatewayRequest()
}

fun SanctuaryViewModel.setAiGatewayProvider(providerId: String, modelId: String, baseUrl: String) {
    persistAiGatewayConfig(AiGatewayEngine.withProvider(_aiGatewayConfig.value, providerId, modelId, baseUrl))
}

fun SanctuaryViewModel.setAiGatewayCredential(value: String) {
    val err = AiGatewayEngine.validateCredential(value)
    if (err != null) {
        _aiGatewayError.value = err
        return
    }
    persistAiGatewayConfig(AiGatewayEngine.withCredential(_aiGatewayConfig.value, value))
    _aiGatewayError.value = null
}

fun SanctuaryViewModel.setAiGatewayTaskPermission(taskId: String, allowed: Boolean) {
    persistAiGatewayConfig(AiGatewayEngine.withTaskPermission(_aiGatewayConfig.value, taskId, allowed))
}

fun SanctuaryViewModel.setAiGatewayScopePermission(scopeId: String, allowed: Boolean) {
    persistAiGatewayConfig(AiGatewayEngine.withScopePermission(_aiGatewayConfig.value, scopeId, allowed))
}

fun SanctuaryViewModel.setAiGatewayRecordConsent(recordId: String, allowed: Boolean) {
    persistAiGatewayConfig(AiGatewayEngine.withRecordConsent(_aiGatewayConfig.value, recordId, allowed))
}

fun SanctuaryViewModel.setAiGatewayOfflineFallback(enabled: Boolean) {
    updateAiGatewayConfig { it.copy(offlineFallbackEnabled = enabled) }
}

fun SanctuaryViewModel.previewAiGatewayPayload(taskId: String, prompt: String): String =
    AiGatewayEngine.buildScopedPayload(appState.value, _aiGatewayConfig.value, taskId, prompt).dataToBeSentPreview
