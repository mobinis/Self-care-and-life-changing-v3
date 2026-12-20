package com.selfcarehero.nativeapp.ui

import androidx.lifecycle.viewModelScope
import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.CloudAiHubSessionState
import com.selfcarehero.nativeapp.domain.CloudChatError
import com.selfcarehero.nativeapp.domain.CloudChatMessage
import com.selfcarehero.nativeapp.domain.CloudContextSharePolicy
import com.selfcarehero.nativeapp.domain.CustomCloudModelEntry
import com.selfcarehero.nativeapp.domain.CustomCloudPlatformSpec
import com.selfcarehero.nativeapp.domain.JournalHubMetadata
import com.selfcarehero.nativeapp.domain.JournalRewritePreview
import com.selfcarehero.nativeapp.plugins.PluginActivationOutcome
import com.selfcarehero.nativeapp.plugins.PluginDraftImporter
import com.selfcarehero.nativeapp.plugins.PluginLifecycleManager
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import kotlinx.coroutines.flow.updateAndGet
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.launch

// === SECTION 14: CLOUD AI HUB & CAIRN AGENT GATEWAY ===

internal fun SanctuaryViewModel.updateCloudSession(transform: (CloudAiHubSessionState) -> CloudAiHubSessionState) {
    val next = _cloudAiSession.updateAndGet(transform)
    applyRestoredCloudSession(next)
}

fun SanctuaryViewModel.setCloudGatewayUrl(url: String) {
    val clean = url.trim().trimEnd('/')
    if (clean.isNotBlank() && !CloudAiHubEngine.isSafeServerBaseUrl(clean)) {
        showToast("Gateway URL must be https:// or localhost/10.0.2.2")
        return
    }
    updateCloudSession { it.copy(gatewayBaseUrl = clean) }
    if (clean.isNotBlank()) refreshCloudProviders()
}

fun SanctuaryViewModel.refreshCloudProviders() {
    val baseUrl = _cloudAiSession.value.gatewayBaseUrl.trim()
    if (baseUrl.isBlank()) {
        _cloudCatalog.value = CloudAiHubEngine.defaultCatalog()
        return
    }
    _cloudCatalogLoading.value = true
    viewModelScope.launch(pluginIoDispatcher) {
        val res = CloudAiHubEngine.fetchRemoteProvidersCatalog(baseUrl)
        res.onSuccess { cat ->
            _cloudCatalog.value = cat
        }.onFailure { err ->
            _cloudCatalog.value = CloudAiHubEngine.defaultCatalog(
                statusDetail = "Server AI gateway unreachable (${err.message ?: "offline"}). Local Command Helper remains available."
            )
        }
        _cloudCatalogLoading.value = false
    }
}

fun SanctuaryViewModel.updateCloudContextPolicy(policy: CloudContextSharePolicy) {
    updateCloudSession { it.copy(contextPolicy = policy) }
}

fun SanctuaryViewModel.toggleCloudSectionExclusion(sectionId: String) {
    updateCloudSession { prev ->
        val current = prev.contextPolicy.excludedItemIds.toMutableSet()
        if (!current.add(sectionId)) current.remove(sectionId)
        prev.copy(contextPolicy = prev.contextPolicy.copy(excludedItemIds = current.toList()))
    }
}

fun SanctuaryViewModel.addCloudCustomRedaction(term: String) {
    val clean = term.trim()
    if (clean.length < 2) return
    updateCloudSession { prev ->
        val next = (prev.contextPolicy.customRedactions + clean).distinct().take(20)
        prev.copy(contextPolicy = prev.contextPolicy.copy(customRedactions = next))
    }
}

fun SanctuaryViewModel.removeCloudCustomRedaction(term: String) {
    updateCloudSession { prev ->
        val next = prev.contextPolicy.customRedactions.filterNot { it == term }
        prev.copy(contextPolicy = prev.contextPolicy.copy(customRedactions = next))
    }
}

fun SanctuaryViewModel.updateCloudDraftPrompt(text: String) {
    updateCloudSession { it.copy(draftPrompt = text) }
}

fun SanctuaryViewModel.switchCloudTarget(
    nextProviderId: String,
    nextModelId: String,
    nextModelLabel: String,
    cancelIfBusy: Boolean = false
): Boolean {
    val current = _cloudAiSession.value
    if (cancelIfBusy && !current.inFlightRequestId.isNullOrBlank()) {
        activeCloudCancelFlag.set(true)
    }
    val outcome = CloudAiHubEngine.switchCloudChatTarget(
        session = current,
        nextProviderId = nextProviderId,
        nextModelId = nextModelId,
        nextModelLabel = nextModelLabel,
        finishFirstIfBusy = !cancelIfBusy
    )
    if (!outcome.switched && outcome.blockedReason != null) {
        return false
    }
    updateCloudSession { outcome.session }
    return true
}

fun SanctuaryViewModel.cancelInFlightCloudRequest() {
    activeCloudCancelFlag.set(true)
    updateCloudSession { it.copy(inFlightRequestId = null) }
}

fun SanctuaryViewModel.addCustomCloudPlatform(platform: CustomCloudPlatformSpec) {
    updateCloudSession { prev ->
        val nextPlatforms = (prev.customPlatforms.filterNot { it.id == platform.id } + platform).takeLast(16)
        prev.copy(
            customPlatforms = nextPlatforms,
            selectedProviderId = platform.id,
            selectedModelId = platform.defaultModelId
        )
    }
    showToast("Added AI platform ${platform.label}")
}

fun SanctuaryViewModel.removeCustomCloudPlatform(providerId: String) {
    updateCloudSession { prev ->
        val nextPlatforms = prev.customPlatforms.filterNot { it.id == providerId }
        val fallbackSelected = prev.selectedProviderId == providerId
        prev.copy(
            customPlatforms = nextPlatforms,
            selectedProviderId = if (fallbackSelected) "google_gemini" else prev.selectedProviderId,
            selectedModelId = if (fallbackSelected) "gemini-4-hydrogen" else prev.selectedModelId
        )
    }
}

fun SanctuaryViewModel.addCustomCloudModel(entry: CustomCloudModelEntry) {
    val cleanId = entry.id.trim()
    if (cleanId.isBlank()) return
    val normalized = entry.copy(id = cleanId, label = entry.label.trim().ifBlank { cleanId })
    updateCloudSession { prev ->
        val nextModels = (prev.customModels.filterNot { it.providerId == normalized.providerId && it.id == normalized.id } + normalized).takeLast(48)
        prev.copy(
            customModels = nextModels,
            selectedProviderId = normalized.providerId,
            selectedModelId = normalized.id
        )
    }
    showToast("Added model $cleanId")
}

fun SanctuaryViewModel.removeCustomCloudModel(providerId: String, modelId: String) {
    updateCloudSession { prev ->
        val nextModels = prev.customModels.filterNot { it.providerId == providerId && it.id == modelId }
        prev.copy(customModels = nextModels)
    }
}

fun SanctuaryViewModel.resetCloudChatThread() {
    val prev = _cloudAiSession.value
    activeCloudCancelFlag.set(true)
    updateCloudSession {
        CloudAiHubSessionState(
            gatewayBaseUrl = prev.gatewayBaseUrl,
            selectedProviderId = prev.selectedProviderId,
            selectedModelId = prev.selectedModelId,
            customPlatforms = prev.customPlatforms,
            customModels = prev.customModels
        )
    }
    showToast("Cloud AI thread cleared")
}

fun SanctuaryViewModel.sendCloudPrompt(promptOverride: String? = null) {
    val current = _cloudAiSession.value
    val text = (promptOverride ?: current.draftPrompt).trim()
    if (text.isBlank() || !current.inFlightRequestId.isNullOrBlank()) return

    val reqId = DateTimeUtils.nextUniqueId("req")
    val now = System.currentTimeMillis()
    val userMsg = CloudChatMessage(
        id = DateTimeUtils.nextUniqueId("msg_u", now),
        role = "user",
        text = text,
        timestamp = now,
        providerId = current.selectedProviderId,
        modelId = current.selectedModelId
    )
    val nextMsgs = current.messages + userMsg
    updateCloudSession {
        it.copy(
            messages = nextMsgs,
            draftPrompt = if (promptOverride == null) "" else it.draftPrompt,
            inFlightRequestId = reqId,
            lastError = null
        )
    }

    val cancelFlag = AtomicBoolean(false)
    activeCloudCancelFlag = cancelFlag
    val snapshotState = appState.value
    val bundle = CloudAiHubEngine.buildPreflightContextDiff(snapshotState, current.contextPolicy)
    val mergedCatalog = CloudAiHubEngine.mergeCatalogWithCustomRegistry(
        _cloudCatalog.value,
        current.customPlatforms,
        current.customModels
    )
    val activeProv = mergedCatalog.providers.firstOrNull { it.id == current.selectedProviderId }
    val activeModel = activeProv?.models?.firstOrNull { it.id == current.selectedModelId }
    val customConfig = current.customPlatforms.firstOrNull { it.id == current.selectedProviderId }

    viewModelScope.launch(pluginIoDispatcher) {
        val res = CloudAiHubEngine.dispatchRemoteChatCompletion(
            baseUrl = current.gatewayBaseUrl,
            providerId = current.selectedProviderId,
            modelId = current.selectedModelId,
            mode = "chat",
            approvedContextText = bundle.outgoingText,
            messages = nextMsgs,
            state = snapshotState,
            supportsToolCalls = activeModel?.supportsToolCalls ?: true,
            customProviderConfig = customConfig,
            cancelled = cancelFlag
        )
        if (cancelFlag.get()) {
            updateCloudSession { s ->
                if (s.inFlightRequestId == reqId) s.copy(inFlightRequestId = null) else s
            }
            return@launch
        }
        if (!res.ok) {
            updateCloudSession { s ->
                s.copy(
                    inFlightRequestId = null,
                    lastError = CloudChatError(
                        code = res.errorCode ?: "ERROR",
                        message = res.errorMessage ?: "Provider request failed.",
                        retryable = res.retryable,
                        failedPrompt = text
                    )
                )
            }
            return@launch
        }

        val replyNow = System.currentTimeMillis()
        val replyMsg = CloudChatMessage(
            id = DateTimeUtils.nextUniqueId("msg_a", replyNow),
            role = "assistant",
            text = res.replyText,
            timestamp = replyNow,
            providerId = current.selectedProviderId,
            modelId = current.selectedModelId,
            proposalIds = res.proposals.map { it.id },
            harnessTrace = res.harnessTrace
        )
        updateCloudSession { s ->
            s.copy(
                inFlightRequestId = null,
                messages = s.messages + replyMsg,
                proposals = res.proposals + s.proposals,
                lastError = null
            )
        }
    }
}

fun SanctuaryViewModel.approveCloudToolProposal(proposalId: String) {
    val proposal = _cloudAiSession.value.proposals.firstOrNull { it.id == proposalId } ?: return
    if (proposal.status != "pending_approval") return

    when (proposal.toolName) {
        "propose_goal_or_roadmap_adjustment" -> {
            val preview = proposal.goalPreview ?: return
            viewModelScope.launch(pluginIoDispatcher) {
                var applyOutcome: CloudAiHubEngine.GoalApplyResult? = null
                val committed = updateStateLocked(toast = "Goal adjustment applied (Undo available)") { current ->
                    val res = CloudAiHubEngine.applyGoalAdjustmentProposal(preview, current)
                    applyOutcome = res
                    if (res.ok && res.nextState != null) res.nextState else null
                }
                val res = applyOutcome
                if (res == null || !res.ok || res.undoSnapshot == null) {
                    showToast(res?.error ?: "Could not apply goal adjustment")
                    return@launch
                }
                if (committed == null) return@launch
                val snap = res.undoSnapshot
                updateCloudSession { s ->
                    s.copy(
                        undoStack = s.undoStack + snap,
                        proposals = s.proposals.map { p ->
                            if (p.id == proposalId) {
                                p.copy(
                                    status = "approved_applied",
                                    undoSnapshotId = snap.id,
                                    resultMessage = "Applied: ${snap.label}"
                                )
                            } else p
                        }
                    )
                }
            }
        }
        "propose_reminder_schedule" -> {
            val preview = proposal.reminderPreview ?: return
            val alarm = CloudAiHubEngine.buildMultiDayAlarmFromProposal(preview)
            viewModelScope.launch(pluginIoDispatcher) {
                val committed = updateStateLocked(
                    rescheduleAlarms = true,
                    toast = "Saved & scheduled recurring alarm '${alarm.label}'"
                ) { s ->
                    val existing = s.multiDayAlarms.orEmpty()
                    val filtered = existing.filterNot { it.id == alarm.id }
                    s.copy(multiDayAlarms = filtered + alarm)
                }
                if (committed == null) return@launch
                updateCloudSession { s ->
                    s.copy(
                        proposals = s.proposals.map { p ->
                            if (p.id == proposalId) {
                                p.copy(
                                    status = "approved_applied",
                                    resultMessage = "Scheduled ${preview.dateYmd} ${preview.timeHm} (${preview.timezone})"
                                )
                            } else p
                        }
                    )
                }
            }
        }
        "propose_declarative_plugin_draft" -> {
            val draftPreview = proposal.pluginPreview ?: return
            val validated = PluginDraftImporter.validateDraftJson(draftPreview.draftJson, hostCompatibilityProfile)
            if (!validated.valid || validated.generatedPackageEntries.isEmpty()) {
                val err = validated.issues.firstOrNull { it.severity == "error" }?.message ?: "Draft blocked by validator"
                updateCloudSession { s ->
                    s.copy(proposals = s.proposals.map { p -> if (p.id == proposalId) p.copy(status = "failed", resultMessage = err) else p })
                }
                showToast(err)
                return
            }
            updateCloudSession { s ->
                s.copy(proposals = s.proposals.map { p -> if (p.id == proposalId) p.copy(status = "applying") else p })
            }
            viewModelScope.launch(pluginIoDispatcher) {
                val (record, report) = pluginStore.stageAndValidatePackage(
                    entries = validated.generatedPackageEntries,
                    hostProfile = hostCompatibilityProfile
                )
                if (!report.valid || record == null) {
                    val err = report.issues.firstOrNull { it.severity == "error" }?.message ?: "Staging blocked"
                    updateCloudSession { s ->
                        s.copy(proposals = s.proposals.map { p -> if (p.id == proposalId) p.copy(status = "failed", resultMessage = err) else p })
                    }
                    showToast(err)
                    return@launch
                }
                val act = PluginLifecycleManager.activateTransactionally(
                    store = pluginStore,
                    pluginId = record.pluginId,
                    stagedVersion = record.activeVersion,
                    stagedVersionCode = record.activeVersionCode,
                    approvedCapabilities = validated.requestedCapabilities,
                    enableImmediately = true,
                    hostProfile = hostCompatibilityProfile
                )
                refreshPluginsInternal()
                val ok = act.outcome == PluginActivationOutcome.ENABLED || act.outcome == PluginActivationOutcome.DISABLED
                updateCloudSession { s ->
                    s.copy(
                        proposals = s.proposals.map { p ->
                            if (p.id == proposalId) {
                                p.copy(
                                    status = if (ok) "approved_applied" else "failed",
                                    resultMessage = if (ok) "Validated & installed plugin ${record.pluginId}" else act.message
                                )
                            } else p
                        }
                    )
                }
                showToast(act.message)
            }
        }
        "propose_journal_selection_rewrite" -> {
            val rw = proposal.journalRewritePreview ?: return
            val id = rw.entryId ?: return
            viewModelScope.launch(pluginIoDispatcher) {
                val applied = applyJournalSelectionRewriteInternal(rw, id)
                if (!applied) return@launch
                updateCloudSession { s ->
                    s.copy(
                        proposals = s.proposals.map { p ->
                            if (p.id == proposalId) {
                                p.copy(status = "approved_applied", resultMessage = "Updated journal selection (original preserved)")
                            } else p
                        }
                    )
                }
            }
        }
    }
}

fun SanctuaryViewModel.rejectCloudToolProposal(proposalId: String) {
    updateCloudSession { s ->
        s.copy(
            proposals = s.proposals.map { p ->
                if (p.id == proposalId) p.copy(status = "rejected", resultMessage = "Rejected before execution.")
                else p
            }
        )
    }
}

fun SanctuaryViewModel.undoLastCloudGoalChange() {
    viewModelScope.launch(pluginIoDispatcher) {
        var nextSess: CloudAiHubSessionState? = null
        var didRestore = false
        val committed = updateStateLocked(toast = "Reverted last AI goal/roadmap change") { current ->
            val (restored, s, nextState) = CloudAiHubEngine.undoLastGoalRoadmapChange(_cloudAiSession.value, current)
            didRestore = restored
            if (restored) {
                nextSess = s
                nextState
            } else {
                null
            }
        }
        val restoredSess = nextSess
        if (committed != null && didRestore && restoredSess != null) {
            updateCloudSession { restoredSess }
        }
    }
}

private suspend fun SanctuaryViewModel.applyJournalSelectionRewriteInternal(
    preview: JournalRewritePreview,
    entryId: String
): Boolean {
    var pendingMeta: JournalHubMetadata? = null
    val committed = updateStateLocked(toast = "Applied journal selection rewrite (original preserved)") { s ->
        val existingEntry = s.jr.firstOrNull { it.id == entryId } ?: return@updateStateLocked null
        val now = System.currentTimeMillis()
        val currentStore = _journalCompanionStore.value
        val prevMeta = currentStore.metadataById[entryId] ?: JournalHubMetadata(entryId = entryId, createdAtMs = now)
        val preservedOriginal = prevMeta.rewriteOriginalBody ?: existingEntry.t
        pendingMeta = prevMeta.copy(
            rewriteOriginalBody = preservedOriginal,
            rewriteProviderLabel = preview.providerLabel,
            updatedAtMs = now
        )
        s.copy(
            jr = s.jr.map { j ->
                if (j.id == entryId) j.copy(t = preview.mergedFullBody) else j
            }
        )
    }
    val nextMeta = pendingMeta
    if (committed != null && nextMeta != null) {
        val currentStore = _journalCompanionStore.value
        persistJournalStore(currentStore.copy(metadataById = currentStore.metadataById + (entryId to nextMeta)))
        return true
    }
    return false
}

fun SanctuaryViewModel.applyApprovedJournalSelectionRewrite(preview: JournalRewritePreview) {
    val id = preview.entryId ?: return
    viewModelScope.launch(pluginIoDispatcher) {
        applyJournalSelectionRewriteInternal(preview, id)
    }
}

fun SanctuaryViewModel.restoreJournalPreRewriteOriginal(entryId: String): String? {
    val currentStore = _journalCompanionStore.value
    val meta = currentStore.metadataById[entryId] ?: return null
    val orig = meta.rewriteOriginalBody ?: return null
    val now = System.currentTimeMillis()
    updateState(
        toast = "Restored original text before AI rewrite",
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
