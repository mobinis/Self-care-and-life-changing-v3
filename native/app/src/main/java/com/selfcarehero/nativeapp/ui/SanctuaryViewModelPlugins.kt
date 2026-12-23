package com.selfcarehero.nativeapp.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import android.provider.DocumentsContract
import com.selfcarehero.nativeapp.plugins.BuilderDropPlacement
import com.selfcarehero.nativeapp.plugins.BuilderOperationAvailability
import com.selfcarehero.nativeapp.plugins.BuilderOutlineOp
import com.selfcarehero.nativeapp.plugins.BuilderPropertySpec
import com.selfcarehero.nativeapp.plugins.DeleteImpactReport
import com.selfcarehero.nativeapp.plugins.DeterministicRuleDistiller
import com.selfcarehero.nativeapp.plugins.DraftHistoryCheckpoint
import com.selfcarehero.nativeapp.plugins.DraftLoadIntoBuilderResult
import com.selfcarehero.nativeapp.plugins.EditorCanvasMode
import com.selfcarehero.nativeapp.plugins.EditorDraftDocument
import com.selfcarehero.nativeapp.plugins.ExportContextOptions
import com.selfcarehero.nativeapp.plugins.HostAppearanceSelection
import com.selfcarehero.nativeapp.plugins.HostRouteDescriptor
import com.selfcarehero.nativeapp.plugins.OrphanedPluginDataSummary
import com.selfcarehero.nativeapp.plugins.PluginActionExecutionContext
import com.selfcarehero.nativeapp.plugins.PluginActivationOutcome
import com.selfcarehero.nativeapp.plugins.PluginAppearanceAndMediaEngine
import com.selfcarehero.nativeapp.plugins.PluginAppearancePackBundle
import com.selfcarehero.nativeapp.plugins.PluginArchiveValidator
import com.selfcarehero.nativeapp.plugins.PluginCapability
import com.selfcarehero.nativeapp.plugins.PluginCapabilityBroker
import com.selfcarehero.nativeapp.plugins.PluginCryptoAndPath
import com.selfcarehero.nativeapp.plugins.PluginDraftImporter
import com.selfcarehero.nativeapp.plugins.PluginEditorSession
import com.selfcarehero.nativeapp.plugins.PluginExportContextGenerator
import com.selfcarehero.nativeapp.plugins.PluginHostContributionsEngine
import com.selfcarehero.nativeapp.plugins.PluginImporter
import com.selfcarehero.nativeapp.plugins.PluginInterpreter
import com.selfcarehero.nativeapp.plugins.PluginLifecycleManager
import com.selfcarehero.nativeapp.plugins.PluginLifecycleState
import com.selfcarehero.nativeapp.plugins.PluginNodeDef
import com.selfcarehero.nativeapp.plugins.PluginNodeType
import com.selfcarehero.nativeapp.plugins.PluginPaletteItem
import com.selfcarehero.nativeapp.plugins.PluginPlatformJson
import com.selfcarehero.nativeapp.plugins.PluginScreenRouteDef
import com.selfcarehero.nativeapp.plugins.PluginSimulationPreset
import com.selfcarehero.nativeapp.plugins.PluginSlotId
import com.selfcarehero.nativeapp.plugins.PluginSlotRenderer
import com.selfcarehero.nativeapp.plugins.PluginStarterTemplate
import com.selfcarehero.nativeapp.plugins.PluginTextSanitizer
import com.selfcarehero.nativeapp.plugins.PluginValidationIssue
import com.selfcarehero.nativeapp.plugins.PluginValidationReport
import com.selfcarehero.nativeapp.plugins.PluginVariableDef
import com.selfcarehero.nativeapp.plugins.PluginVisualBuilderEngine
import com.selfcarehero.nativeapp.plugins.PluginVisualEditorEngine
import com.selfcarehero.nativeapp.plugins.PluginWikiLinkEngine
import com.selfcarehero.nativeapp.plugins.PreExportGateReport
import com.selfcarehero.nativeapp.plugins.UninstallDataPolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream

// === OFFLINE DECLARATIVE PLUGIN PLATFORM & VISUAL BUILDER ===

internal fun SanctuaryViewModel.refreshPluginsInternal() {
    val records = pluginStore.loadRegistrySafe().plugins
    _pluginRegistry.value = records
    _orphanedPluginData.value = pluginStore.scanOrphanedData()
    _pluginDrafts.value = pluginStore.listEditorDrafts()

    // Phase 6: Build strictly redacted host projections & evaluate opt-in Tier-3 slots
    val currentAppState = appState.value
    val todayIso = DateTimeUtils.todayStr()
    val nowCalendar = java.util.Calendar.getInstance()
    val nowMins = nowCalendar.get(java.util.Calendar.HOUR_OF_DAY) * 60 + nowCalendar.get(java.util.Calendar.MINUTE)
    val todayProj = PluginHostContributionsEngine.buildRedactedTodaySummaryProjection(currentAppState, todayIso, nowMins)
    val timeBlockProj = PluginHostContributionsEngine.buildRedactedTimeBlockSummaryProjection(currentAppState.timeBlocks, todayIso, nowMins)
    _latestTodayProjection.value = todayProj
    _latestTimeBlockProjection.value = timeBlockProj

    val homeContributions = PluginHostContributionsEngine.getSlotContributions(
        store = pluginStore,
        slotId = PluginSlotId.HOME_CARD.id,
        todayProj = todayProj,
        timeBlockProj = timeBlockProj,
        hostProfile = hostCompatibilityProfile
    )
    _todaySlotContributions.value = homeContributions
    _todayPluginSlotItems.value = homeContributions.map { it.record to it.renderResult }
    _quickActionSlotContributions.value = PluginHostContributionsEngine.getSlotContributions(
        store = pluginStore,
        slotId = PluginSlotId.QUICK_ACTION.id,
        todayProj = todayProj,
        timeBlockProj = timeBlockProj,
        hostProfile = hostCompatibilityProfile
    )
    _growthSlotContributions.value = PluginHostContributionsEngine.getSlotContributions(
        store = pluginStore,
        slotId = PluginSlotId.GROWTH_HUB.id,
        todayProj = todayProj,
        timeBlockProj = timeBlockProj,
        hostProfile = hostCompatibilityProfile
    )
    _systemsSlotContributions.value = PluginHostContributionsEngine.getSlotContributions(
        store = pluginStore,
        slotId = PluginSlotId.SYSTEMS_SPECIALIST_HUB.id,
        todayProj = todayProj,
        timeBlockProj = timeBlockProj,
        hostProfile = hostCompatibilityProfile
    )
    _insightsSlotContributions.value = PluginHostContributionsEngine.getSlotContributions(
        store = pluginStore,
        slotId = PluginSlotId.INSIGHTS_TOOL.id,
        todayProj = todayProj,
        timeBlockProj = timeBlockProj,
        hostProfile = hostCompatibilityProfile
    )
    _timeBlockSlotContributions.value = PluginHostContributionsEngine.getSlotContributions(
        store = pluginStore,
        slotId = PluginSlotId.TIME_BLOCK_COMPANION.id,
        todayProj = todayProj,
        timeBlockProj = timeBlockProj,
        hostProfile = hostCompatibilityProfile
    )
    _settingsSlotContributions.value = PluginHostContributionsEngine.getSlotContributions(
        store = pluginStore,
        slotId = PluginSlotId.SETTINGS_SECTION.id,
        todayProj = todayProj,
        timeBlockProj = timeBlockProj,
        hostProfile = hostCompatibilityProfile
    )
    _searchProviderCount.value = PluginHostContributionsEngine.getSlotContributions(
        store = pluginStore,
        slotId = PluginSlotId.SEARCH_PROVIDER.id,
        todayProj = todayProj,
        timeBlockProj = timeBlockProj,
        hostProfile = hostCompatibilityProfile
    ).size

    _pendingHostCommandProposals.value = hostCommandBroker.listPendingProposals()
    val currentQuery = _federatedSearchQuery.value.trim()
    _federatedSearchHits.value = if (currentQuery.isNotBlank()) {
        PluginHostContributionsEngine.queryFederatedPluginSearch(pluginStore, currentQuery)
    } else {
        emptyList()
    }

    // Phase 7: Discover installed Tier-4 packs + restore & audit persisted appearance selection
    _discoveredAppearanceCatalog.value = PluginAppearanceAndMediaEngine.discoverInstalledAppearanceCatalog(
        pluginStore,
        hostCompatibilityProfile
    )
    syncAppearanceStateFromSelection(pluginStore.loadAppearanceSelection(), persistToDisk = false)

    val selId = _selectedPluginId.value
    val selRec = if (!selId.isNullOrBlank()) records.firstOrNull { it.pluginId == selId } else null
    if (!selId.isNullOrBlank() && selRec != null && selRec.lifecycleState in setOf(
            PluginLifecycleState.ENABLED.id,
            PluginLifecycleState.INSTALLED.id
        )
    ) {
        pluginStore.loadActivePackage(selId, hostCompatibilityProfile).onSuccess { bundle ->
            val instState = pluginStore.loadInstanceState(selId, selRec.installationId)
            val render = PluginInterpreter.render(
                manifest = bundle.manifest,
                document = bundle.document,
                instanceState = instState,
                approvedCapabilities = selRec.approvedCapabilities.toSet(),
                hostProfile = hostCompatibilityProfile
            )
            if (!render.ok) {
                PluginLifecycleManager.recordExecutionFailure(
                    store = pluginStore,
                    pluginId = selId,
                    reason = render.errorMessage ?: "Plugin render failure"
                )
                _pluginRegistry.value = pluginStore.loadRegistrySafe().plugins
            }
            _activePluginBundle.value = bundle
            _activePluginState.value = instState
            _activePluginRender.value = render
        }.onFailure { err ->
            _lastPluginRuntimeError.value = err.message
            _activePluginBundle.value = null
            _activePluginRender.value = null
            _pluginRegistry.value = pluginStore.loadRegistrySafe().plugins
        }
    } else {
        _activePluginBundle.value = null
        _activePluginState.value = null
        _activePluginRender.value = null
    }

    val updatedRec = if (!selId.isNullOrBlank()) {
        _pluginRegistry.value.firstOrNull { it.pluginId == selId }
    } else {
        null
    }
    _activePluginSlotUiState.value = PluginSlotRenderer.resolveSlotState(
        selectedPluginId = selId,
        record = updatedRec,
        bundle = _activePluginBundle.value,
        renderResult = _activePluginRender.value,
        instanceState = _activePluginState.value,
        isLoading = false,
        lastRuntimeError = _lastPluginRuntimeError.value,
        hostProfile = hostCompatibilityProfile
    )
}

fun SanctuaryViewModel.refreshPlugins() {
    viewModelScope.launch(pluginIoDispatcher) {
        refreshPluginsInternal()
    }
}

fun SanctuaryViewModel.openPluginRunner(pluginId: String) {
    if (_pluginV2Registry.value.any { it.pluginId == pluginId }) {
        openPluginWorkspaceV2(pluginId)
        return
    }
    _activePluginV2Id.value = null
    _activePluginV2Package.value = null
    _activePluginV2State.value = null
    _selectedPluginId.value = pluginId
    savedStateHandle["selectedPluginId"] = pluginId
    viewModelScope.launch(pluginIoDispatcher) {
        refreshPluginsInternal()
    }
}

fun SanctuaryViewModel.loadBundledSamplePlugin(assetFileName: String = "daily-calm-checkin.bloomplugin") {
    val safeName = assetFileName.substringAfterLast('/').substringAfterLast('\\')
        .takeIf { it.endsWith(".bloomplugin") } ?: "daily-calm-checkin.bloomplugin"
    val app = getApplication<Application>()
    viewModelScope.launch(pluginIoDispatcher) {
        runCatching {
            val maxSampleBytes = hostCompatibilityProfile.quotasForTier(2).maxPackageBytes.toLong() * 2L
            app.assets.open("sample_plugins/$safeName").use { input ->
                val bytes = PluginArchiveValidator.readStreamBounded(input, maxSampleBytes, limitLabel = safeName)
                stageImportedZipBytes(bytes)
            }
        }.onFailure { err ->
            showToast("Could not load bundled plugin: ${err.message ?: "missing asset"}")
        }
    }
}

fun SanctuaryViewModel.importPluginZipFromUri(uri: Uri) {
    val app = getApplication<Application>()
    viewModelScope.launch(pluginIoDispatcher) {
        runCatching {
            val maxRead = hostCompatibilityProfile.quotasForTier(2).maxPackageBytes.toLong() * 2L
            app.contentResolver.openInputStream(uri)?.use { stream ->
                val bytes = PluginArchiveValidator.readStreamBounded(stream, maxRead, limitLabel = "package")
                stageImportedZipBytes(bytes)
            } ?: showToast("Unable to open selected .bloomplugin file")
        }.onFailure { err ->
            showToast("Import rejected: ${err.message ?: "malformed package"}")
        }
    }
}

fun SanctuaryViewModel.importPluginFolderFromTreeUri(treeUri: Uri) {
    val app = getApplication<Application>()
    viewModelScope.launch(pluginIoDispatcher) {
        runCatching {
            val resolver = app.contentResolver
            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val entries = linkedMapOf<String, ByteArray>()
            var totalBytes = 0L
            val transportQuotas = hostCompatibilityProfile.quotasForTier(2)
            val maxBytes = transportQuotas.maxPackageBytes.toLong()
            val maxFiles = transportQuotas.maxFileCount

            fun walkTree(parentDocId: String, prefix: String) {
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
                resolver.query(
                    childrenUri,
                    arrayOf(
                        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                        DocumentsContract.Document.COLUMN_MIME_TYPE
                    ),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    while (cursor.moveToNext()) {
                        val childId = cursor.getString(0)
                        val name = cursor.getString(1) ?: continue
                        val mime = cursor.getString(2) ?: ""
                        if (name.startsWith(".") || name == ".." || name.contains('/') || name.contains('\\')) {
                            throw SecurityException("Unsafe or hidden folder entry rejected: $name")
                        }
                        val relPath = if (prefix.isEmpty()) name else "$prefix/$name"
                        val norm = PluginCryptoAndPath.normalizeRelativePath(relPath)
                            ?: throw SecurityException("Unsafe folder relative path rejected: $relPath")
                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            walkTree(childId, norm)
                        } else {
                            if (entries.size >= maxFiles) {
                                throw IllegalArgumentException("Folder exceeds file count limit ($maxFiles)")
                            }
                            if (PluginCryptoAndPath.isForbiddenArtifactPath(norm)) {
                                throw SecurityException("Forbidden executable/binary artifact rejected: $norm")
                            }
                            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                            val remaining = maxBytes - totalBytes
                            val bytes = resolver.openInputStream(docUri)?.use { stream ->
                                PluginArchiveValidator.readStreamBounded(stream, remaining, limitLabel = norm)
                            } ?: ByteArray(0)
                            totalBytes += bytes.size
                            entries[norm] = bytes
                        }
                    }
                }
            }

            walkTree(rootDocId, "")
            val (record, report) = pluginStore.stageAndValidatePackage(entries)
            _pendingStagedPluginRecord.value = record
            _pendingStagedPluginReport.value = report
            refreshPluginsInternal()
            if (!report.valid) {
                showToast("Folder blocked: ${report.issues.firstOrNull { it.severity == "error" }?.message ?: "validation failed"}")
            } else {
                showToast("Folder staged — review permissions before activating")
            }
        }.onFailure { err ->
            showToast("Folder import failed: ${err.message ?: "invalid folder"}")
        }
    }
}

private fun SanctuaryViewModel.evaluatePendingRelink(report: PluginValidationReport) {
    val manifest = report.manifest
    if (!report.valid || manifest == null) {
        _pendingRelinkPreview.value = null
        return
    }
    val matchingOrphan = _orphanedPluginData.value.firstOrNull { it.pluginId == manifest.pluginId }
    if (matchingOrphan != null) {
        pluginStore.previewRelinkOrphanedData(
            pluginId = manifest.pluginId,
            oldInstallationId = matchingOrphan.installationId,
            candidateManifest = manifest,
            candidateSha256 = report.manifestSha256
        ).onSuccess { relink ->
            _pendingRelinkPreview.value = matchingOrphan to relink
        }
    } else {
        _pendingRelinkPreview.value = null
    }
}

private fun SanctuaryViewModel.stageImportedZipBytes(bytes: ByteArray) {
    val (record, report) = PluginImporter.importZipIntoStore(
        store = pluginStore,
        zipBytes = bytes,
        hostProfile = hostCompatibilityProfile
    )
    _pendingStagedPluginRecord.value = record
    _pendingStagedPluginReport.value = report
    refreshPluginsInternal()
    evaluatePendingRelink(report)
    if (!report.valid) {
        showToast("Package blocked: ${report.issues.firstOrNull { it.severity == "error" }?.message ?: "validation error"}")
    } else {
        showToast("Validated ${report.manifest?.displayName ?: "package"} — confirm permissions")
    }
}

fun SanctuaryViewModel.approveAndActivateStagedPlugin(approvedCapabilities: List<String>, enableImmediately: Boolean = true) {
    val report = _pendingStagedPluginReport.value ?: return
    val manifest = report.manifest ?: return
    viewModelScope.launch(pluginIoDispatcher) {
        val res = PluginLifecycleManager.activateTransactionally(
            store = pluginStore,
            pluginId = manifest.pluginId,
            stagedVersion = manifest.version,
            stagedVersionCode = manifest.versionCode,
            approvedCapabilities = approvedCapabilities,
            enableImmediately = enableImmediately,
            hostProfile = hostCompatibilityProfile
        )
        val activated = if (res.outcome == PluginActivationOutcome.ENABLED || res.outcome == PluginActivationOutcome.DISABLED) res.record else null
        if (activated != null) {
            _pendingStagedPluginReport.value = null
            _pendingStagedPluginRecord.value = null
            _selectedPluginId.value = activated.pluginId
            savedStateHandle["selectedPluginId"] = activated.pluginId
            _lastPluginRuntimeError.value = null
            refreshPluginsInternal()
            showToast(res.message)
        } else {
            refreshPluginsInternal()
            showToast(res.message)
        }
    }
}

fun SanctuaryViewModel.confirmAndExecuteRelink(
    orphan: OrphanedPluginDataSummary,
    approvedCapabilities: List<String>,
    enableImmediately: Boolean = true
) {
    val report = _pendingStagedPluginReport.value ?: return
    val manifest = report.manifest ?: return
    viewModelScope.launch(pluginIoDispatcher) {
        val res = PluginLifecycleManager.activateTransactionally(
            store = pluginStore,
            pluginId = manifest.pluginId,
            stagedVersion = manifest.version,
            stagedVersionCode = manifest.versionCode,
            approvedCapabilities = approvedCapabilities,
            enableImmediately = enableImmediately,
            hostProfile = hostCompatibilityProfile
        )
        val activated = res.record
        if (activated == null || (res.outcome != PluginActivationOutcome.ENABLED && res.outcome != PluginActivationOutcome.DISABLED)) {
            showToast(res.message)
            return@launch
        }
        pluginStore.confirmAndRelinkOrphanedData(
            pluginId = manifest.pluginId,
            oldInstallationId = orphan.installationId,
            targetInstallationId = activated.installationId,
            candidateManifest = manifest,
            candidateSha256 = report.manifestSha256,
            userConfirmed = true
        ).onSuccess {
            _pendingStagedPluginReport.value = null
            _pendingStagedPluginRecord.value = null
            _pendingRelinkPreview.value = null
            _selectedPluginId.value = activated.pluginId
            savedStateHandle["selectedPluginId"] = activated.pluginId
            refreshPluginsInternal()
            showToast("Validated & re-linked ${orphan.recordCount} preserved record(s)")
        }.onFailure { err ->
            refreshPluginsInternal()
            showToast("Re-link blocked: ${err.message ?: "validation failed"}")
        }
    }
}

fun SanctuaryViewModel.dismissStagedPlugin() {
    _pendingStagedPluginReport.value = null
    _pendingStagedPluginRecord.value = null
    _pendingRelinkPreview.value = null
}

fun SanctuaryViewModel.togglePluginEnabled(pluginId: String, enabled: Boolean) {
    viewModelScope.launch(pluginIoDispatcher) {
        pluginStore.setPluginEnabled(pluginId, enabled).onSuccess {
            _lastPluginRuntimeError.value = null
            refreshPluginsInternal()
            showToast(if (enabled) "${it.displayName} enabled" else "${it.displayName} disabled")
        }.onFailure { err ->
            showToast(err.message ?: "Unable to change plugin state")
        }
    }
}

fun SanctuaryViewModel.recoverQuarantinedPlugin(pluginId: String) {
    viewModelScope.launch(pluginIoDispatcher) {
        PluginLifecycleManager.recoverQuarantinedToDisabled(
            store = pluginStore,
            pluginId = pluginId,
            hostProfile = hostCompatibilityProfile
        ).onSuccess {
            _lastPluginRuntimeError.value = null
            refreshPluginsInternal()
            showToast("${it.displayName} passed re-validation (currently disabled pending your enable)")
        }.onFailure { err ->
            refreshPluginsInternal()
            showToast("Quarantine recovery blocked: ${err.message ?: "failed validation"}")
        }
    }
}

fun SanctuaryViewModel.rollbackPluginVersion(pluginId: String) {
    viewModelScope.launch(pluginIoDispatcher) {
        pluginStore.rollbackPlugin(pluginId).onSuccess {
            _lastPluginRuntimeError.value = null
            refreshPluginsInternal()
            showToast("Rolled back ${it.displayName} to v${it.activeVersion} (disabled pending review)")
        }.onFailure { err ->
            showToast(err.message ?: "Rollback unavailable")
        }
    }
}

fun SanctuaryViewModel.uninstallPluginPackage(pluginId: String, wipeData: Boolean) {
    viewModelScope.launch(pluginIoDispatcher) {
        val ok = pluginStore.uninstallPlugin(
            pluginId = pluginId,
            policy = if (wipeData) UninstallDataPolicy.DELETE_DATA else UninstallDataPolicy.PRESERVE_DATA
        )
        if (_selectedPluginId.value == pluginId) {
            _selectedPluginId.value = null
            savedStateHandle["selectedPluginId"] = null
            _activePluginBundle.value = null
            _activePluginState.value = null
            _activePluginRender.value = null
        }
        refreshPluginsInternal()
        if (ok) {
            showToast(if (wipeData) "Plugin uninstalled & plugin data wiped" else "Plugin uninstalled (plugin data preserved in orphan alert)")
        }
    }
}

fun SanctuaryViewModel.exportOrphanedPluginDataToPreview(pluginId: String, installationId: String) {
    viewModelScope.launch(pluginIoDispatcher) {
        pluginStore.exportPluginDataOnly(pluginId, installationIdOverride = installationId).onSuccess { json ->
            _pluginDataExportPreview.value = json
            showToast("Orphaned plugin-only JSON exported")
        }.onFailure { err ->
            showToast(err.message ?: "Export failed")
        }
    }
}

fun SanctuaryViewModel.deleteOrphanedPluginDataConfirmed(pluginId: String, installationId: String) {
    viewModelScope.launch(pluginIoDispatcher) {
        pluginStore.deleteOrphanedData(pluginId, installationId, confirmed = true).onSuccess {
            refreshPluginsInternal()
            showToast("Confirmed delete: orphaned data removed")
        }.onFailure { err ->
            showToast(err.message ?: "Delete rejected")
        }
    }
}

@Suppress("UNUSED_PARAMETER")
fun SanctuaryViewModel.executePluginNodeAction(
    pluginId: String,
    nodeId: String,
    formInputs: Map<String, String>,
    targetRecordId: String? = null,
    confirmed: Boolean = true,
    cancelled: Boolean = false,
    onNavigateRoute: (SanctuaryRoute) -> Unit = {}
) {
    viewModelScope.launch(pluginIoDispatcher) {
        _lastPluginRuntimeError.value = null
        val rec = pluginStore.loadRegistrySafe().plugins.firstOrNull { it.pluginId == pluginId }
        if (rec == null || rec.lifecycleState != PluginLifecycleState.ENABLED.id) {
            showToast("Plugin is not enabled")
            return@launch
        }
        val bundle = pluginStore.loadActivePackage(pluginId, hostCompatibilityProfile).getOrElse { err ->
            _lastPluginRuntimeError.value = err.message
            refreshPluginsInternal()
            showToast(err.message ?: "Package quarantined")
            return@launch
        }
        val currentState = pluginStore.loadInstanceState(pluginId, rec.installationId)
        val node = bundle.document.nodes.firstOrNull { it.nodeId == nodeId }
        val capName = node?.capabilityRequired
            ?: PluginNodeType.fromId(node?.type.orEmpty())?.requiredCapabilityDefault
            ?: PluginCapability.PLUGIN_STORAGE.id
        val correlationId = "act_${pluginId}_${nodeId}_${java.util.UUID.randomUUID()}"
        val result = PluginInterpreter.executeAction(
            manifest = bundle.manifest,
            document = bundle.document,
            currentState = currentState,
            approvedCapabilities = rec.approvedCapabilities.toSet(),
            nodeId = nodeId,
            formInputs = formInputs,
            context = PluginActionExecutionContext(
                pluginId = pluginId,
                installationId = rec.installationId,
                schemaVersion = bundle.manifest.dataSchemaVersion,
                capabilityName = capName,
                correlationId = correlationId,
                nowEpochMs = System.currentTimeMillis(),
                targetRecordId = targetRecordId,
                confirmed = confirmed,
                cancelled = cancelled
            ),
            hostProfile = hostCompatibilityProfile
        )
        if (result.status == "rejected" || result.status == "cancelled") {
            _lastPluginRuntimeError.value = result.reason
            if (result.reason.contains("Unknown node type", ignoreCase = true) ||
                result.reason.contains("namespace", ignoreCase = true)
            ) {
                PluginLifecycleManager.recordExecutionFailure(pluginStore, pluginId, result.reason)
            }
            refreshPluginsInternal()
            showToast(result.reason)
            return@launch
        }
        pluginStore.saveInstanceState(result.nextState, hostCompatibilityProfile, tierOverride = rec.tier).onFailure { quotaErr ->
            _lastPluginRuntimeError.value = quotaErr.message ?: "Plugin storage quota reached"
            refreshPluginsInternal()
            showToast(_lastPluginRuntimeError.value.orEmpty())
            return@launch
        }
        refreshPluginsInternal()
        if (node?.type == PluginNodeType.TIMER_COUNTDOWN.id) {
            val toneId = when (formInputs["soundHook"]) {
                "calm_bell" -> "tone_tibetan_bowl"
                "soft_chime" -> "tone_ember_chime"
                "gentle_gong" -> "tone_breath_bell"
                else -> null
            }
            if (toneId != null) {
                val tone = PluginAppearanceAndMediaEngine.BUILTIN_AUDIO_PACK.tones
                    .firstOrNull { it.toneId == toneId }
                if (tone != null) {
                    PluginAppearanceAndMediaEngine.previewAudioToneSafe(tone)
                }
            }
        }
        val msg = when {
            result.status == "duplicate" -> "Already saved"
            node?.type == PluginNodeType.DELETE_RECORD.id -> "Deleted from plugin storage"
            node?.type == PluginNodeType.NAVIGATE_ROUTE.id -> "Opened ${result.nextState.activeRouteId}"
            node?.type == PluginNodeType.TIMER_COUNTDOWN.id -> "In-memory timer recorded (${result.nextState.values["last_timer_minutes"] ?: "5"}m)"
            node?.type == PluginNodeType.DISTILL_NOTE.id -> DeterministicRuleDistiller.NON_AI_NOTICE
            node?.type == PluginNodeType.WIKILINK_INDEX.id -> "Created linked note in plugin storage"
            node?.type == PluginNodeType.SEARCH_BAR.id -> "Updated local filter"
            else -> "Saved in plugin storage"
        }
        showToast(msg)
    }
}

fun SanctuaryViewModel.navigatePluginRoute(pluginId: String, targetRouteId: String, args: Map<String, String> = emptyMap()) {
    viewModelScope.launch(pluginIoDispatcher) {
        val rec = pluginStore.loadRegistrySafe().plugins.firstOrNull { it.pluginId == pluginId } ?: return@launch
        val bundle = pluginStore.loadActivePackage(pluginId, hostCompatibilityProfile).getOrNull() ?: return@launch
        val declaredIds = bundle.document.routes.map { it.routeId }.toSet()
        if (declaredIds.isNotEmpty() && targetRouteId !in declaredIds) {
            showToast("Unknown plugin route '$targetRouteId'")
            return@launch
        }
        val currentState = pluginStore.loadInstanceState(pluginId, rec.installationId)
        if (currentState.activeRouteId == targetRouteId) return@launch
        val nextStack = (currentState.routeStack + currentState.activeRouteId).takeLast(16)
        val nextState = currentState.copy(
            activeRouteId = targetRouteId,
            routeStack = nextStack,
            routeArgs = args,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        pluginStore.saveInstanceState(nextState, hostCompatibilityProfile, tierOverride = rec.tier)
        refreshPluginsInternal()
    }
}

fun SanctuaryViewModel.navigatePluginBack(pluginId: String) {
    viewModelScope.launch(pluginIoDispatcher) {
        val rec = pluginStore.loadRegistrySafe().plugins.firstOrNull { it.pluginId == pluginId } ?: return@launch
        val bundle = pluginStore.loadActivePackage(pluginId, hostCompatibilityProfile).getOrNull() ?: return@launch
        val currentState = pluginStore.loadInstanceState(pluginId, rec.installationId)
        val res = PluginInterpreter.navigateBack(currentState, bundle.document, System.currentTimeMillis())
        pluginStore.saveInstanceState(res.nextState, hostCompatibilityProfile, tierOverride = rec.tier)
        refreshPluginsInternal()
    }
}

fun SanctuaryViewModel.createNoteFromDanglingWikiLink(
    pluginId: String,
    targetTitle: String,
    paraCategory: String = "Resource",
    collection: String = "notes"
) {
    val cleanTitle = PluginTextSanitizer.sanitizeUserText(targetTitle, 120, preserveNewlines = false)
    if (cleanTitle.isBlank()) return
    viewModelScope.launch(pluginIoDispatcher) {
        val rec = pluginStore.loadRegistrySafe().plugins.firstOrNull { it.pluginId == pluginId }
            ?: return@launch
        if (rec.lifecycleState != PluginLifecycleState.ENABLED.id) {
            showToast("Plugin is not enabled")
            return@launch
        }
        val bundle = pluginStore.loadActivePackage(pluginId, hostCompatibilityProfile).getOrElse { err ->
            showToast(err.message ?: "Plugin package unavailable")
            return@launch
        }
        val auth = PluginCapabilityBroker.authorize(
            manifest = bundle.manifest,
            approvedCapabilities = rec.approvedCapabilities.toSet(),
            requiredCapability = PluginCapability.PLUGIN_STORAGE.id
        )
        if (!auth.allowed) {
            showToast(auth.reason)
            return@launch
        }
        val state = pluginStore.loadInstanceState(pluginId, rec.installationId)
        val nextRecords = state.records.mapValues { it.value.toMutableList() }.toMutableMap()
        val list = nextRecords.getOrPut(collection) { mutableListOf() }
        val normalizedKey = PluginWikiLinkEngine.normalizeTargetKey(cleanTitle)
        if (list.any { !it.isArchived && PluginWikiLinkEngine.normalizeTargetKey(PluginWikiLinkEngine.resolveNoteTitle(it)) == normalizedKey }) {
            showToast("Note '$cleanTitle' already exists")
            return@launch
        }
        val nowMs = System.currentTimeMillis()
        val noteRecord = PluginWikiLinkEngine.createNoteRecordForDanglingTarget(
            pluginId = pluginId,
            schemaVersion = bundle.manifest.dataSchemaVersion,
            targetTitle = cleanTitle,
            paraCategory = paraCategory,
            nowEpochMs = nowMs,
            correlationId = "dangling_${pluginId}_${normalizedKey}_$nowMs"
        )
        list.add(0, noteRecord)
        val nextState = state.copy(records = nextRecords, updatedAtEpochMs = nowMs)
        pluginStore.saveInstanceState(nextState, hostCompatibilityProfile, tierOverride = rec.tier)
            .onSuccess {
                refreshPluginsInternal()
                showToast("Created note '[[$cleanTitle]]'")
            }
            .onFailure { err ->
                showToast(err.message ?: "Unable to create linked note")
            }
    }
}

fun SanctuaryViewModel.togglePluginRecordFlag(
    pluginId: String,
    collection: String,
    recordId: String,
    favorite: Boolean? = null,
    archived: Boolean? = null,
    draft: Boolean? = null
) {
    viewModelScope.launch(pluginIoDispatcher) {
        val rec = pluginStore.loadRegistrySafe().plugins.firstOrNull { it.pluginId == pluginId } ?: return@launch
        val bundle = pluginStore.loadActivePackage(pluginId, hostCompatibilityProfile).getOrNull() ?: return@launch
        val auth = PluginCapabilityBroker.authorize(
            manifest = bundle.manifest,
            approvedCapabilities = rec.approvedCapabilities.toSet(),
            requiredCapability = PluginCapability.PLUGIN_STORAGE.id
        )
        if (!auth.allowed) {
            showToast(auth.reason)
            return@launch
        }
        val state = pluginStore.loadInstanceState(pluginId, rec.installationId)
        val nowMs = System.currentTimeMillis()
        val nowIso = java.time.Instant.ofEpochMilli(nowMs).toString()
        var updatedAny = false
        val nextRecords = state.records.mapValues { (col, items) ->
            if (col != collection) items
            else items.map { item ->
                if (item.id == recordId && item.pluginId == pluginId) {
                    updatedAny = true
                    item.copy(
                        isFavorite = favorite ?: item.isFavorite,
                        isArchived = archived ?: item.isArchived,
                        isDraft = draft ?: item.isDraft,
                        updatedAt = nowIso,
                        editHistoryCount = item.editHistoryCount + 1
                    )
                } else {
                    item
                }
            }
        }
        if (!updatedAny) return@launch
        val nextState = state.copy(records = nextRecords, updatedAtEpochMs = nowMs)
        pluginStore.saveInstanceState(nextState, hostCompatibilityProfile, tierOverride = rec.tier)
            .onSuccess {
                refreshPluginsInternal()
            }
            .onFailure { err ->
                showToast(err.message ?: "Unable to update entry")
            }
    }
}

fun SanctuaryViewModel.runRuleBasedDistillation(
    pluginId: String,
    nodeId: String,
    sourceText: String,
    title: String = "Distilled Note"
) {
    executePluginNodeAction(
        pluginId = pluginId,
        nodeId = nodeId,
        formInputs = mapOf("source_text" to sourceText, "title" to title)
    )
}

fun SanctuaryViewModel.exportPluginDataOnlyToPreview(pluginId: String) {
    viewModelScope.launch(pluginIoDispatcher) {
        pluginStore.exportPluginDataOnly(pluginId).onSuccess { json ->
            _pluginDataExportPreview.value = json
            showToast("Plugin-only backup generated")
        }.onFailure { err ->
            showToast(err.message ?: "Export failed")
        }
    }
}

fun SanctuaryViewModel.clearPluginDataExportPreview() {
    _pluginDataExportPreview.value = null
}

fun SanctuaryViewModel.stagePluginDataImportForPreview(rawJson: String, targetPluginId: String? = null) {
    val staged = pluginStore.stageDataImportPreview(rawJson, targetPluginId, hostCompatibilityProfile)
    _pendingDataImportPreview.value = staged
    if (!staged.valid) {
        showToast("Backup validation error: ${staged.issues.firstOrNull { it.severity == "error" }?.code ?: "invalid"}")
    } else {
        showToast("Staged ${staged.incomingRecordCount} record(s) — confirm below to restore")
    }
}

fun SanctuaryViewModel.confirmStagedDataImport() {
    val staged = _pendingDataImportPreview.value ?: return
    viewModelScope.launch(pluginIoDispatcher) {
        pluginStore.commitStagedDataImport(staged, userConfirmed = true, hostProfile = hostCompatibilityProfile)
            .onSuccess {
                _pendingDataImportPreview.value = null
                refreshPluginsInternal()
                showToast("Plugin-only backup restored safely")
            }
            .onFailure { err ->
                showToast("Restore rejected: ${err.message ?: "invalid"}")
            }
    }
}

fun SanctuaryViewModel.dismissStagedDataImport() {
    _pendingDataImportPreview.value = null
}

// Visual Drag-and-Drop & Accessible Outline Builder Controller (Phase 3c)

internal fun SanctuaryViewModel.restoreEditorSessionFromDiskIfNeeded() {
    if (editorDiskRecoveryChecked) return
    editorDiskRecoveryChecked = true
    if (!savedStateHandle.get<String>("editorDraftJson").isNullOrBlank()) return
    val snap = pluginStore.loadRecoveryEditorSession() ?: return
    val mode = EditorCanvasMode.entries.firstOrNull { it.name == snap.mode } ?: EditorCanvasMode.VISUAL_DRAG_DROP
    val started = PluginVisualEditorEngine.startSession(snap.draft)
    val recovered = started.copy(
        selectedNodeId = snap.selectedNodeId?.takeIf { sid -> started.draft.document.nodes.any { it.nodeId == sid } } ?: started.selectedNodeId,
        mode = mode
    )
    _pluginEditorSession.value = recovered
    _editorCompatibilityReport.value = PluginVisualBuilderEngine.evaluateCompatibility(recovered.draft, hostCompatibilityProfile)
    _draftHistory.value = pluginStore.listDraftCheckpoints(recovered.draft.draftId)
    _lastAutosaveEpochMs.value = snap.savedAtEpochMs.takeIf { it > 0L }
    val matchingSaved = pluginStore.listEditorDrafts().firstOrNull { it.draftId == recovered.draft.draftId }
    val hasDiffFromSaved = matchingSaved != null &&
        snap.savedAtEpochMs > matchingSaved.updatedAtEpochMs &&
        (matchingSaved.displayName != recovered.draft.displayName ||
            matchingSaved.description != recovered.draft.description ||
            matchingSaved.document != recovered.draft.document)
    if (hasDiffFromSaved) {
        _pendingRecoveryPrompt.value = snap
    }
    savedStateHandle["editorDraftJson"] = PluginPlatformJson.json.encodeToString(EditorDraftDocument.serializer(), recovered.draft)
    savedStateHandle["editorSelectedNodeId"] = recovered.selectedNodeId
    savedStateHandle["editorMode"] = recovered.mode.name
}

private fun SanctuaryViewModel.commitEditorSession(
    nextSession: PluginEditorSession,
    clearGateReport: Boolean = true
) {
    val syncedDraft = PluginVisualBuilderEngine.syncAuthoritativeDraftModel(
        nextSession.draft.copy(
            editorMetadata = nextSession.draft.editorMetadata.copy(
                selectedNodeId = nextSession.selectedNodeId,
                activeWorkspace = nextSession.mode.name
            )
        )
    )
    val finalizedSession = nextSession.copy(draft = syncedDraft)
    _pluginEditorSession.value = finalizedSession
    _editorCompatibilityReport.value = PluginVisualBuilderEngine.evaluateCompatibility(syncedDraft, hostCompatibilityProfile)
    if (clearGateReport) {
        _editorGateReport.value = null
    }
    savedStateHandle["editorDraftJson"] = PluginPlatformJson.json.encodeToString(EditorDraftDocument.serializer(), syncedDraft)
    savedStateHandle["editorSelectedNodeId"] = finalizedSession.selectedNodeId
    savedStateHandle["editorMode"] = finalizedSession.mode.name
    autosaveRecoveryJob?.cancel()
    autosaveRecoveryJob = viewModelScope.launch(pluginIoDispatcher) {
        delay(800L)
        val now = System.currentTimeMillis()
        pluginStore.saveRecoveryEditorSession(finalizedSession, nowEpochMs = now)
        _lastAutosaveEpochMs.value = now
        _draftHistory.value = pluginStore.listDraftCheckpoints(syncedDraft.draftId)
    }
}

fun SanctuaryViewModel.startNewEditorDraft() {
    val started = PluginVisualEditorEngine.startSession(
        PluginVisualEditorEngine.createDefaultDraft(
            pluginId = "org.cairn.custom.addon.${System.currentTimeMillis() % 10000L}",
            displayName = "New Custom Add-On"
        )
    )
    _pluginSimulationReport.value = null
    commitEditorSession(started.copy(lastActionNotice = "Started fresh local unsigned draft", lastContextVersionWarning = null))
}

fun SanctuaryViewModel.loadEditorTemplate(template: PluginStarterTemplate) {
    val started = PluginVisualEditorEngine.startSession(template.draft.copy(updatedAtEpochMs = System.currentTimeMillis()))
    _pluginSimulationReport.value = null
    commitEditorSession(started.copy(lastActionNotice = "Loaded template: ${template.title}", lastContextVersionWarning = null))
    showToast("Loaded template: ${template.title}")
}

fun SanctuaryViewModel.openSavedEditorDraft(draft: EditorDraftDocument) {
    val started = PluginVisualEditorEngine.startSession(draft)
    _pluginSimulationReport.value = null
    commitEditorSession(started.copy(lastActionNotice = "Reopened saved draft '${draft.displayName.ifBlank { draft.pluginId }}'"))
}

fun SanctuaryViewModel.updateEditorDraftMetadata(
    pluginId: String? = null,
    displayName: String? = null,
    description: String? = null,
    version: String? = null,
    requestedCapabilities: List<String>? = null,
    tier: Int? = null
) {
    val sess = _pluginEditorSession.value
    val cur = sess.draft
    val nextTier = tier?.coerceIn(1, 4) ?: cur.tier
    val nextDoc = if (nextTier >= 2 && cur.document.routes.isEmpty()) {
        val defaultRouteId = cur.document.nodes.firstOrNull()?.routeId?.ifBlank { "overview" } ?: "overview"
        cur.document.copy(
            routes = listOf(PluginScreenRouteDef(routeId = defaultRouteId, title = "Overview", description = "Primary plugin screen"))
        )
    } else if (nextTier == 1 && tier == 1 && cur.document.routes.size > 1) {
        cur.document.copy(
            routes = emptyList(),
            nodes = cur.document.nodes.map { it.copy(routeId = "main", targetRouteId = null) }
        )
    } else {
        cur.document
    }
    val next = PluginVisualEditorEngine.applyDraftChange(
        session = sess,
        nextDraft = cur.copy(
            pluginId = pluginId ?: cur.pluginId,
            displayName = displayName ?: cur.displayName,
            description = description ?: cur.description,
            version = version ?: cur.version,
            tier = nextTier,
            document = nextDoc,
            requestedCapabilities = requestedCapabilities ?: cur.requestedCapabilities
        )
    )
    commitEditorSession(next)
}

fun SanctuaryViewModel.setEditorDraftTier(tier: Int) {
    updateEditorDraftMetadata(tier = tier)
}

fun SanctuaryViewModel.updateEditorDraftAppearancePack(appearancePack: PluginAppearancePackBundle?) {
    val sess = _pluginEditorSession.value
    val cur = sess.draft
    val next = PluginVisualEditorEngine.applyDraftChange(
        session = sess,
        nextDraft = cur.copy(
            tier = if (appearancePack != null && cur.tier < 4) 4 else cur.tier,
            document = cur.document.copy(appearancePack = appearancePack)
        )
    )
    commitEditorSession(next)
}

fun SanctuaryViewModel.toggleEditorTargetSlot(slotId: String) {
    val next = PluginVisualEditorEngine.toggleDraftTargetSlot(_pluginEditorSession.value, slotId)
    commitEditorSession(next)
}

fun SanctuaryViewModel.setEditorCanvasMode(mode: EditorCanvasMode) {
    commitEditorSession(_pluginEditorSession.value.copy(mode = mode), clearGateReport = false)
}

fun SanctuaryViewModel.setEditorPaletteFilter(query: String, category: String) {
    _pluginEditorSession.value = _pluginEditorSession.value.copy(
        paletteQuery = query,
        paletteCategory = category
    )
}

fun SanctuaryViewModel.selectEditorNode(nodeId: String?) {
    commitEditorSession(_pluginEditorSession.value.copy(selectedNodeId = nodeId), clearGateReport = false)
}

fun SanctuaryViewModel.dismissEditorNotice() {
    _pluginEditorSession.value = _pluginEditorSession.value.copy(lastActionNotice = null)
}

fun SanctuaryViewModel.openValidationError(issue: PluginValidationIssue) {
    val targetId = issue.nodeId ?: _pluginEditorSession.value.selectedNodeId
    commitEditorSession(
        _pluginEditorSession.value.copy(
            selectedNodeId = targetId,
            lastActionNotice = "[${issue.code}] ${issue.message}"
        ),
        clearGateReport = false
    )
}

fun SanctuaryViewModel.addEditorPaletteItem(item: PluginPaletteItem, activeRouteId: String? = null) {
    insertEditorPaletteItemRelative(item, null, BuilderDropPlacement.AFTER, activeRouteId)
}

fun SanctuaryViewModel.insertEditorPaletteItemRelative(
    item: PluginPaletteItem,
    targetNodeId: String?,
    placement: BuilderDropPlacement,
    activeRouteId: String? = null
) {
    val res = PluginVisualBuilderEngine.insertNodeFromPaletteRelative(
        session = _pluginEditorSession.value,
        item = item,
        targetNodeId = targetNodeId,
        placement = placement,
        hostProfile = hostCompatibilityProfile,
        activeRouteId = activeRouteId
    )
    if (!res.accepted) {
        val msg = res.rejectionReason ?: "Drop rejected"
        _pluginEditorSession.value = _pluginEditorSession.value.copy(lastActionNotice = msg)
        showToast(msg)
    } else {
        commitEditorSession(res.session.copy(lastActionNotice = res.noticeMessage))
    }
}

fun SanctuaryViewModel.addEditorChildNode(containerId: String, item: PluginPaletteItem, activeRouteId: String? = null) {
    insertEditorPaletteItemRelative(item, containerId, BuilderDropPlacement.INSIDE, activeRouteId)
}

fun SanctuaryViewModel.moveEditorNodeRelative(
    nodeId: String,
    targetNodeId: String,
    placement: BuilderDropPlacement
) {
    val res = PluginVisualBuilderEngine.moveNodeRelative(
        session = _pluginEditorSession.value,
        nodeId = nodeId,
        targetNodeId = targetNodeId,
        placement = placement,
        hostProfile = hostCompatibilityProfile
    )
    if (!res.accepted) {
        val msg = res.rejectionReason ?: "Reorder rejected"
        _pluginEditorSession.value = _pluginEditorSession.value.copy(lastActionNotice = msg)
        showToast(msg)
    } else {
        commitEditorSession(res.session.copy(lastActionNotice = res.noticeMessage))
    }
}

fun SanctuaryViewModel.moveEditorNodeByStep(nodeId: String, delta: Int) {
    val res = PluginVisualBuilderEngine.moveSiblingByStep(_pluginEditorSession.value, nodeId, delta)
    if (!res.accepted) {
        val msg = res.rejectionReason ?: "Cannot move block"
        _pluginEditorSession.value = _pluginEditorSession.value.copy(lastActionNotice = msg)
    } else {
        commitEditorSession(res.session.copy(lastActionNotice = res.noticeMessage))
    }
}

fun SanctuaryViewModel.indentEditorNode(nodeId: String) {
    val res = PluginVisualBuilderEngine.indentNode(_pluginEditorSession.value, nodeId, hostCompatibilityProfile)
    if (!res.accepted) {
        val msg = res.rejectionReason ?: "Cannot indent"
        _pluginEditorSession.value = _pluginEditorSession.value.copy(lastActionNotice = msg)
        showToast(msg)
    } else {
        commitEditorSession(res.session.copy(lastActionNotice = res.noticeMessage))
    }
}

fun SanctuaryViewModel.outdentEditorNode(nodeId: String) {
    val res = PluginVisualBuilderEngine.outdentNode(_pluginEditorSession.value, nodeId, hostCompatibilityProfile)
    if (!res.accepted) {
        val msg = res.rejectionReason ?: "Cannot outdent"
        _pluginEditorSession.value = _pluginEditorSession.value.copy(lastActionNotice = msg)
        showToast(msg)
    } else {
        commitEditorSession(res.session.copy(lastActionNotice = res.noticeMessage))
    }
}

fun SanctuaryViewModel.wrapEditorNodeInContainer(nodeId: String) {
    val res = PluginVisualBuilderEngine.wrapInContainer(_pluginEditorSession.value, nodeId, hostCompatibilityProfile)
    if (!res.accepted) {
        val msg = res.rejectionReason ?: "Cannot wrap"
        _pluginEditorSession.value = _pluginEditorSession.value.copy(lastActionNotice = msg)
        showToast(msg)
    } else {
        commitEditorSession(res.session.copy(lastActionNotice = res.noticeMessage))
    }
}

fun SanctuaryViewModel.extractEditorComponent(nodeId: String) {
    val res = PluginVisualBuilderEngine.extractComponent(_pluginEditorSession.value, nodeId)
    if (!res.accepted) {
        showToast(res.rejectionReason ?: "Cannot extract component")
    } else {
        commitEditorSession(res.session.copy(lastActionNotice = res.noticeMessage))
        showToast(res.noticeMessage ?: "Extracted component")
    }
}

fun SanctuaryViewModel.getEditorOutlineOpAvailability(nodeId: String?, op: BuilderOutlineOp): BuilderOperationAvailability =
    PluginVisualBuilderEngine.canPerformOutlineOp(_pluginEditorSession.value.draft, nodeId, op, hostCompatibilityProfile)

fun SanctuaryViewModel.getEditorDeleteImpact(nodeId: String): DeleteImpactReport =
    PluginVisualBuilderEngine.analyzeDeleteImpact(_pluginEditorSession.value.draft, nodeId)

fun SanctuaryViewModel.getPropertySpecsForSelectedNode(node: PluginNodeDef): List<BuilderPropertySpec> =
    PluginVisualBuilderEngine.buildPropertySpecsForNode(_pluginEditorSession.value.draft, node, hostCompatibilityProfile)

fun SanctuaryViewModel.applyEditorPropertyValues(nodeId: String, values: Map<String, String>) {
    val sess = _pluginEditorSession.value
    val cur = sess.draft.document.nodes.firstOrNull { it.nodeId == nodeId } ?: return
    val updated = PluginVisualBuilderEngine.applyPropertyValues(cur, values)
    commitEditorSession(PluginVisualEditorEngine.updateNode(sess, updated).copy(lastActionNotice = "Updated '${updated.title.ifBlank { updated.nodeId }}'"))
}

fun SanctuaryViewModel.duplicateEditorNode(nodeId: String) {
    val res = PluginVisualBuilderEngine.duplicateNodeWithUniqueIds(_pluginEditorSession.value, nodeId, hostCompatibilityProfile)
    if (!res.accepted) {
        val msg = res.rejectionReason ?: "Duplicate blocked"
        _pluginEditorSession.value = _pluginEditorSession.value.copy(lastActionNotice = msg)
        showToast(msg)
    } else {
        commitEditorSession(res.session.copy(lastActionNotice = res.noticeMessage))
    }
}

fun SanctuaryViewModel.deleteEditorNode(nodeId: String) {
    val res = PluginVisualBuilderEngine.deleteNodeSafely(_pluginEditorSession.value, nodeId)
    if (!res.accepted) {
        showToast(res.rejectionReason ?: "Delete failed")
    } else {
        commitEditorSession(res.session.copy(lastActionNotice = res.noticeMessage))
    }
}

fun SanctuaryViewModel.updateEditorNode(updated: PluginNodeDef) {
    commitEditorSession(PluginVisualEditorEngine.updateNode(_pluginEditorSession.value, updated))
}

fun SanctuaryViewModel.addEditorVariable(variable: PluginVariableDef) {
    commitEditorSession(PluginVisualEditorEngine.addVariable(_pluginEditorSession.value, variable))
}

fun SanctuaryViewModel.connectEditorNodes(fromNodeId: String, toNodeId: String, dataType: String) {
    val res = PluginVisualBuilderEngine.connectNodesValidated(_pluginEditorSession.value, fromNodeId, toNodeId, dataType, hostCompatibilityProfile)
    if (!res.accepted) {
        val msg = res.rejectionReason ?: "Connection rejected"
        _pluginEditorSession.value = _pluginEditorSession.value.copy(lastActionNotice = msg)
        showToast(msg)
    } else {
        commitEditorSession(res.session.copy(lastActionNotice = res.noticeMessage))
    }
}

fun SanctuaryViewModel.addEditorRoute(routeId: String, title: String, description: String = "") {
    val (nextDraft, err) = PluginVisualBuilderEngine.addRouteToDraft(_pluginEditorSession.value.draft, routeId, title, description)
    if (err != null) {
        _pluginEditorSession.value = _pluginEditorSession.value.copy(lastActionNotice = err)
        showToast(err)
    } else {
        val nextSess = PluginVisualEditorEngine.applyDraftChange(_pluginEditorSession.value, nextDraft)
        commitEditorSession(nextSess.copy(lastActionNotice = "Added sub-screen '$title' ($routeId)"))
        showToast("Added screen '$title'")
    }
}

fun SanctuaryViewModel.updateEditorRoute(routeId: String, title: String, description: String = "") {
    val nextDraft = PluginVisualBuilderEngine.updateRouteInDraft(_pluginEditorSession.value.draft, routeId, title, description)
    val nextSess = PluginVisualEditorEngine.applyDraftChange(_pluginEditorSession.value, nextDraft)
    commitEditorSession(nextSess.copy(lastActionNotice = "Updated screen '$title'"))
}

fun SanctuaryViewModel.deleteEditorRoute(routeId: String, fallbackRouteId: String = "main") {
    val nextDraft = PluginVisualBuilderEngine.deleteRouteFromDraft(_pluginEditorSession.value.draft, routeId, fallbackRouteId)
    val nextSess = PluginVisualEditorEngine.applyDraftChange(_pluginEditorSession.value, nextDraft)
    commitEditorSession(nextSess.copy(lastActionNotice = "Deleted screen '$routeId'"))
    showToast("Deleted screen '$routeId'")
}

fun SanctuaryViewModel.setEditorNodeRoute(nodeId: String, routeId: String) {
    val nextDraft = PluginVisualBuilderEngine.setNodeRoute(_pluginEditorSession.value.draft, nodeId, routeId)
    val nextSess = PluginVisualEditorEngine.applyDraftChange(_pluginEditorSession.value, nextDraft)
    commitEditorSession(nextSess.copy(lastActionNotice = "Moved block to screen '$routeId'"))
}

fun SanctuaryViewModel.undoEditor() {
    val next = PluginVisualEditorEngine.undo(_pluginEditorSession.value)
    commitEditorSession(next.copy(lastActionNotice = "Undid change"))
}

fun SanctuaryViewModel.redoEditor() {
    val next = PluginVisualEditorEngine.redo(_pluginEditorSession.value)
    commitEditorSession(next.copy(lastActionNotice = "Redid change"))
}

fun SanctuaryViewModel.saveEditorDraft() {
    val sess = _pluginEditorSession.value
    val now = System.currentTimeMillis()
    viewModelScope.launch(pluginIoDispatcher) {
        pluginStore.saveEditorDraft(sess.draft, nowEpochMs = now)
        pluginStore.saveRecoveryEditorSession(sess, nowEpochMs = now)
        _draftHistory.value = pluginStore.saveDraftCheckpoint(sess.draft, reason = "Saved Draft", nowEpochMs = now)
        _lastAutosaveEpochMs.value = now
        _pendingRecoveryPrompt.value = null
        _pluginDrafts.value = pluginStore.listEditorDrafts()
        val hasErrors = _editorCompatibilityReport.value.blockingErrors.isNotEmpty()
        showToast(
            if (hasErrors) "Saved incomplete local draft (recoverable; export stays blocked until valid)"
            else "Local draft saved offline"
        )
    }
}

fun SanctuaryViewModel.refreshDraftHistoryForCurrentDraft() {
    val draftId = _pluginEditorSession.value.draft.draftId
    viewModelScope.launch(pluginIoDispatcher) {
        _draftHistory.value = pluginStore.listDraftCheckpoints(draftId)
    }
}

fun SanctuaryViewModel.saveManualDraftCheckpoint(reason: String = "Manual Snapshot") {
    val draft = _pluginEditorSession.value.draft
    val cleanReason = reason.trim().ifBlank { "Manual Snapshot" }
    val now = System.currentTimeMillis()
    viewModelScope.launch(pluginIoDispatcher) {
        _draftHistory.value = pluginStore.saveDraftCheckpoint(draft, reason = cleanReason, nowEpochMs = now)
        showToast("Saved snapshot '$cleanReason' in Version History")
    }
}

fun SanctuaryViewModel.restoreDraftCheckpoint(checkpoint: DraftHistoryCheckpoint) {
    val restored = PluginVisualEditorEngine.applyDraftChange(_pluginEditorSession.value, checkpoint.draft)
    commitEditorSession(
        restored.copy(lastActionNotice = "Restored snapshot '${checkpoint.reason}' (Undo available)")
    )
    showToast("Restored snapshot '${checkpoint.reason}' (Undo available)")
}

fun SanctuaryViewModel.dismissRecoveryPrompt() {
    _pendingRecoveryPrompt.value = null
}

fun SanctuaryViewModel.revertToLastSavedDraft() {
    val currentDraftId = _pluginEditorSession.value.draft.draftId
    viewModelScope.launch(pluginIoDispatcher) {
        val saved = pluginStore.listEditorDrafts().firstOrNull { it.draftId == currentDraftId }
        pluginStore.clearRecoveryEditorSession()
        _pendingRecoveryPrompt.value = null
        if (saved != null) {
            val restored = PluginVisualEditorEngine.applyDraftChange(_pluginEditorSession.value, saved)
            commitEditorSession(restored.copy(lastActionNotice = "Reverted to last saved draft"))
            showToast("Reverted to last saved draft")
        } else {
            startNewEditorDraft()
            showToast("Discarded uncommitted autosave")
        }
    }
}

fun SanctuaryViewModel.runEditorSimulation(preset: PluginSimulationPreset) {
    val draft = _pluginEditorSession.value.draft
    val report = PluginVisualEditorEngine.simulate(
        draft = draft,
        preset = preset,
        hostProfile = hostCompatibilityProfile
    )
    _pluginSimulationReport.value = report
}

fun SanctuaryViewModel.evaluateEditorPreExportGates(): PreExportGateReport {
    val report = PluginVisualBuilderEngine.evaluatePreExportGates(
        draft = _pluginEditorSession.value.draft,
        hostProfile = hostCompatibilityProfile
    )
    _editorGateReport.value = report
    return report
}

fun SanctuaryViewModel.dismissEditorGateReport() {
    _editorGateReport.value = null
}

fun SanctuaryViewModel.prepareExportBloomDraftJson() {
    _editorExportedBloomDraftJson.value = PluginVisualBuilderEngine.exportDraftAsBloomDraftJson(
        draft = _pluginEditorSession.value.draft,
        hostProfile = hostCompatibilityProfile
    )
}

fun SanctuaryViewModel.dismissExportBloomDraftJson() {
    _editorExportedBloomDraftJson.value = null
}

fun SanctuaryViewModel.saveBloomDraftJsonToUri(uri: Uri) {
    val app = getApplication<Application>()
    val content = _editorExportedBloomDraftJson.value ?: PluginVisualBuilderEngine.exportDraftAsBloomDraftJson(
        draft = _pluginEditorSession.value.draft,
        hostProfile = hostCompatibilityProfile
    )
    viewModelScope.launch(pluginIoDispatcher) {
        runCatching {
            val bytes = content.toByteArray(Charsets.UTF_8)
            app.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: throw IllegalStateException("Unable to open chosen document")
            showToast("Exported ${_pluginEditorSession.value.draft.pluginId}.bloomdraft.json (${bytes.size} bytes)")
        }.onFailure { err ->
            showToast("Draft save failed (nothing exported): ${err.message ?: "error"}")
        }
    }
}

fun SanctuaryViewModel.loadBloomDraftJsonIntoEditor(rawDraftJson: String): DraftLoadIntoBuilderResult {
    val result = PluginVisualBuilderEngine.loadBloomDraftJsonIntoEditor(rawDraftJson, hostCompatibilityProfile)
    if (result.accepted && result.session != null) {
        val loadedSession = result.session.copy(
            lastActionNotice = "Loaded AI draft (${result.session.draft.displayName}) as LOCAL DRAFT / UNSIGNED",
            lastContextVersionWarning = result.contextVersionWarning
        )
        _pluginSimulationReport.value = null
        commitEditorSession(loadedSession)
        showToast(
            result.contextVersionWarning?.let { "Draft loaded with stale context warning" }
                ?: "AI draft loaded into Visual Builder (local & unsigned)"
        )
    } else {
        val msg = result.rejectionReason ?: "Draft rejected"
        _pluginEditorSession.value = _pluginEditorSession.value.copy(lastActionNotice = msg)
        showToast("Draft rejected (active studio draft unchanged)")
    }
    return result
}

fun SanctuaryViewModel.loadBloomDraftIntoEditorFromUri(uri: Uri, onResult: (DraftLoadIntoBuilderResult) -> Unit = {}) {
    val app = getApplication<Application>()
    viewModelScope.launch(pluginIoDispatcher) {
        val maxRead = hostCompatibilityProfile.quotasForTier(2).maxPackageBytes * 2
        val res = runCatching {
            val rawBytes = app.contentResolver.openInputStream(uri)?.use { stream ->
                val baos = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                var read = stream.read(buf)
                while (read > 0) {
                    total += read
                    if (total > maxRead) throw SecurityException("QUOTA_EXCEEDED: Draft exceeds ${maxRead}B.")
                    baos.write(buf, 0, read)
                    read = stream.read(buf)
                }
                baos.toByteArray()
            } ?: throw IllegalStateException("Unable to read selected .bloomdraft.json")
            val text = PluginCryptoAndPath.decodeUtf8Strict(rawBytes)
                ?: throw IllegalArgumentException("INVALID_UTF8: Draft file is not UTF-8 text.")
            loadBloomDraftJsonIntoEditor(text)
        }.getOrElse { err ->
            val failed = DraftLoadIntoBuilderResult(
                accepted = false,
                rejectionReason = err.message ?: "Unable to load .bloomdraft.json",
                issues = listOf(PluginValidationIssue("error", "MALFORMED_DRAFT", err.message ?: "Draft read error"))
            )
            showToast("Draft load failed (existing draft kept)")
            failed
        }
        onResult(res)
    }
}

fun SanctuaryViewModel.loadValidatedAiDraftPreviewIntoEditor(onLoaded: () -> Unit = {}) {
    val preview = _pendingAiDraftPreview.value ?: return
    if (!preview.valid) {
        showToast("Fix draft errors before opening in Visual Builder")
        return
    }
    val res = loadBloomDraftJsonIntoEditor(preview.rawDraftJson)
    if (res.accepted) {
        _pendingAiDraftPreview.value = null
        onLoaded()
    }
}

fun SanctuaryViewModel.stageCompiledEditorDraftForInstall() {
    val draft = _pluginEditorSession.value.draft
    viewModelScope.launch(pluginIoDispatcher) {
        val gateReport = PluginVisualBuilderEngine.evaluatePreExportGates(draft, hostCompatibilityProfile)
        _editorGateReport.value = gateReport
        if (!gateReport.allPassed) {
            val firstFail = gateReport.gates.firstOrNull { !it.passed }
            showToast("Staging blocked at Gate ${firstFail?.gateNumber ?: ""}: ${firstFail?.detail ?: "Fix validation errors"}")
            return@launch
        }
        val (record, report) = pluginStore.stageAndValidatePackage(gateReport.finalizedEntries, hostCompatibilityProfile)
        _pendingStagedPluginRecord.value = record
        _pendingStagedPluginReport.value = report
        refreshPluginsInternal()
        if (!report.valid) {
            showToast("Fix validation errors before installing: ${report.issues.firstOrNull { it.severity == "error" }?.message.orEmpty()}")
        } else {
            showToast("All 10 gates passed — staged for permission confirmation")
        }
    }
}

fun SanctuaryViewModel.exportEditorDraftZipToUri(uri: Uri) {
    val app = getApplication<Application>()
    val draft = _pluginEditorSession.value.draft
    viewModelScope.launch(pluginIoDispatcher) {
        runCatching {
            val gateReport = PluginVisualBuilderEngine.evaluatePreExportGates(draft, hostCompatibilityProfile)
            _editorGateReport.value = gateReport
            if (!gateReport.allPassed || gateReport.finalizedEntries.isEmpty()) {
                val failGate = gateReport.gates.firstOrNull { !it.passed }
                throw IllegalStateException("Gate ${failGate?.gateNumber ?: "?"} blocked export: ${failGate?.detail ?: "validation errors"}")
            }
            val zipBytes = PluginImporter.writeDeterministicZip(gateReport.finalizedEntries)
            app.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(zipBytes)
                out.flush()
            } ?: throw IllegalStateException("Unable to open output stream")
            showToast("Exported ${draft.pluginId}.bloomplugin (${zipBytes.size} bytes, SHA-256 verified)")
        }.onFailure { err ->
            showToast("ZIP export blocked (nothing written): ${err.message ?: "error"}")
        }
    }
}

// S9 Export Context (Offline AI Authoring Package Spec Generator)

fun SanctuaryViewModel.prepareExportContextPreview(
    userPromptRequest: String = "",
    includeInstalledMetadata: Boolean = false,
    attachedPluginId: String? = null
) {
    viewModelScope.launch(pluginIoDispatcher) {
        runCatching {
            val installed = pluginStore.loadRegistrySafe().plugins
            val attachedFiles: Map<String, ByteArray> = if (!attachedPluginId.isNullOrBlank()) {
                val target = installed.firstOrNull { it.pluginId == attachedPluginId }
                if (target != null) {
                    val pkgDir = pluginStore.getPackageSlotDirForLifecycle(
                        target.pluginId,
                        target.activeVersion,
                        target.activeVersionCode
                    )
                    if (pkgDir.exists()) {
                        PluginImporter.readFolderEntriesSafe(pkgDir, hostCompatibilityProfile).getOrDefault(emptyMap())
                    } else emptyMap()
                } else emptyMap()
            } else emptyMap()

            val routes = SanctuaryRoute.entries.map { r ->
                HostRouteDescriptor(
                    route = r.route,
                    label = r.label,
                    purpose = when (r) {
                        SanctuaryRoute.TODAY -> "Daily Focus Stone, immediate context, recall due & next cue, quick-add links."
                        SanctuaryRoute.PLAN -> "Plan: Overview priorities, goals & projects/roadmaps, tasks & routines, calendar snapshot, and reviews."
                        SanctuaryRoute.TIME_BLOCK -> "Time Blocking: Now / Plan / Review modes, timeline scheduling, duration presets, focus timer."
                        SanctuaryRoute.LEARN -> "Learn: Personal development (6 domains), English Studio, financial literacy, library/.clx packs, recall."
                        SanctuaryRoute.VAULT -> "Vault: Journal & reflections (privacy-aware), Things I Learned/Fieldbook, Mind Map, Life Atlas records."
                        SanctuaryRoute.YOU -> "You: Profile & evidence breakdown, Money & Venture Pillar, 16 Whole-Life Domains, Insights, Settings & optional templates."
                        SanctuaryRoute.GROWTH -> "${GrowthHub.entries.size} native Growth Hubs (${GrowthHub.entries.joinToString { it.label }})."
                        SanctuaryRoute.INSIGHTS -> "Daily/weekly review scores, analytics charts, adherence metrics, Radar Balance."
                        SanctuaryRoute.REFLECT -> "End-of-day structured reflection, gratitude, and private encrypted journal entries."
                        SanctuaryRoute.URGE -> "90-second breathing & urge-interruption timer with reflection save."
                        SanctuaryRoute.SETTINGS -> "PIN security lock, theme preferences, encrypted JSON vault backup/import, offline APK export."
                        SanctuaryRoute.REMINDERS -> "Protected exact AlarmManager + Direct Boot alarm scheduler and diagnostics self-test."
                        SanctuaryRoute.PLUGINS -> "Offline plugin studio hub: Import ZIP/folder, sample installer, orphaned data recovery, permissions, enable/disable, rollback, uninstall, Export Context."
                        SanctuaryRoute.PLUGIN_EDITOR -> "Interactive drag-and-drop & accessible outline builder, deterministic simulator, .bloomplugin exporter, Export Context."
                        SanctuaryRoute.PLUGIN_DETAIL -> "Host-owned UI container hosting slot approved.plugin.detail."
                        SanctuaryRoute.AI_HUB -> "AI Co-Pilot with offline harness & cloud model gateway."
                    },
                    backBehavior = if (r in setOf(SanctuaryRoute.TODAY, SanctuaryRoute.PLAN, SanctuaryRoute.LEARN, SanctuaryRoute.VAULT, SanctuaryRoute.YOU)) {
                        "Root bottom-tab destination."
                    } else {
                        "Pops back to owning hub or Today."
                    }
                )
            }

            // Collect private markers purely for internal redaction self-check (never serialized into export)
            val sensitiveMarkers = buildList {
                prefs.value.pinHash.takeIf { it.isNotBlank() }?.let { add(it) }
                val curState = _activePluginState.value
                curState?.records?.values?.flatten()?.forEach { rec ->
                    rec.summary.takeIf { it.length >= 4 }?.let { add(it) }
                }
            }

            val preview = PluginExportContextGenerator.generate(
                profile = hostCompatibilityProfile,
                options = ExportContextOptions(
                    userPromptRequest = userPromptRequest,
                    includeInstalledMetadata = includeInstalledMetadata,
                    attachedPluginId = attachedPluginId
                ),
                installedPlugins = installed,
                attachedPackageFiles = attachedFiles,
                hostRoutes = routes,
                knownSensitiveMarkers = sensitiveMarkers
            )
            if (!preview.redactionPassed) {
                throw SecurityException("Export Context aborted by privacy redaction guard.")
            }
            _exportContextPreview.value = preview
        }.onFailure { err ->
            showToast("Export Context failed: ${err.message ?: "error"}")
        }
    }
}

fun SanctuaryViewModel.dismissExportContextPreview() {
    _exportContextPreview.value = null
}

fun SanctuaryViewModel.saveExportContextToUri(uri: Uri) {
    val preview = _exportContextPreview.value ?: run {
        showToast("Export Context failed: no prepared preview")
        return
    }
    val app = getApplication<Application>()
    viewModelScope.launch(pluginIoDispatcher) {
        runCatching {
            val bytes = preview.markdownContent.toByteArray(Charsets.UTF_8)
            if (bytes.isEmpty()) throw IllegalStateException("Generated context file is empty")
            app.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: throw IllegalStateException("Unable to open chosen document")
            showToast("Saved ${preview.fileName} (${bytes.size} bytes)")
        }.onFailure { err ->
            showToast("Save failed (nothing exported): ${err.message ?: "error"}")
        }
    }
}

// S9.6 Import AI Draft (.bloomdraft.json / pasted text)

fun SanctuaryViewModel.importAiDraftFromUri(uri: Uri, onLoadedRawText: (String) -> Unit = {}) {
    val app = getApplication<Application>()
    viewModelScope.launch(pluginIoDispatcher) {
        runCatching {
            val maxRead = hostCompatibilityProfile.quotasForTier(2).maxPackageBytes * 2
            val rawBytes = app.contentResolver.openInputStream(uri)?.use { stream ->
                val baos = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                var read = stream.read(buf)
                while (read > 0) {
                    total += read
                    if (total > maxRead) {
                        throw SecurityException("QUOTA_EXCEEDED: Draft file exceeds ${maxRead} byte ceiling.")
                    }
                    baos.write(buf, 0, read)
                    read = stream.read(buf)
                }
                baos.toByteArray()
            } ?: throw IllegalStateException("Unable to open selected .bloomdraft.json file")

            val rawText = PluginCryptoAndPath.decodeUtf8Strict(rawBytes)
                ?: throw IllegalArgumentException("INVALID_UTF8: Draft file is not valid UTF-8 text.")
            onLoadedRawText(rawText)
            val preview = PluginDraftImporter.validateDraftJson(rawText, hostCompatibilityProfile)
            _pendingAiDraftPreview.value = preview
            if (preview.valid) {
                showToast("AI draft validated (${preview.displayName}) — review summary to stage")
            } else {
                val code = preview.issues.firstOrNull { it.severity == "error" }?.code ?: "INVALID"
                showToast("AI draft rejected ($code)")
            }
        }.onFailure { err ->
            showToast("Draft import failed: ${err.message ?: "error"}")
        }
    }
}

fun SanctuaryViewModel.validateAiDraftText(rawDraftJson: String) {
    viewModelScope.launch(pluginIoDispatcher) {
        val preview = PluginDraftImporter.validateDraftJson(rawDraftJson, hostCompatibilityProfile)
        _pendingAiDraftPreview.value = preview
        if (preview.valid) {
            showToast("AI draft validated (${preview.displayName}) — review summary to stage")
        } else {
            val code = preview.issues.firstOrNull { it.severity == "error" }?.code ?: "INVALID"
            showToast("AI draft rejected ($code)")
        }
    }
}

fun SanctuaryViewModel.stageValidatedAiDraft() {
    val preview = _pendingAiDraftPreview.value ?: return
    if (!preview.valid || preview.generatedPackageEntries.isEmpty()) {
        showToast("Fix draft errors before staging")
        return
    }
    viewModelScope.launch(pluginIoDispatcher) {
        val (record, report) = pluginStore.stageAndValidatePackage(
            entries = preview.generatedPackageEntries,
            hostProfile = hostCompatibilityProfile
        )
        _pendingStagedPluginRecord.value = record
        _pendingStagedPluginReport.value = report
        _pendingAiDraftPreview.value = null
        refreshPluginsInternal()
        evaluatePendingRelink(report)
        if (!report.valid) {
            showToast("Draft staging blocked: ${report.issues.firstOrNull { it.severity == "error" }?.code ?: "error"}")
        } else {
            showToast("Draft staged (local & unsigned) — review permissions below")
        }
    }
}

fun SanctuaryViewModel.dismissAiDraftPreview() {
    _pendingAiDraftPreview.value = null
}

// === PHASE 6: HOST CONTRIBUTIONS, FEDERATED SEARCH & CONFIRMED COMMAND BROKER ===

fun SanctuaryViewModel.stageHostCommandProposal(
    pluginId: String,
    approvedCapabilities: List<String>,
    commandType: String,
    title: String,
    summary: String,
    targetRoute: String? = null,
    suggestionKind: String? = null,
    suggestionDurationMin: Int? = null
) {
    val outcome = hostCommandBroker.stageCommandProposal(
        pluginId = pluginId,
        approvedCapabilities = approvedCapabilities,
        commandType = commandType,
        title = title,
        summary = summary,
        targetRoute = targetRoute,
        suggestionKind = suggestionKind,
        suggestionDurationMin = suggestionDurationMin
    )
    _pendingHostCommandProposals.value = hostCommandBroker.listPendingProposals()
    showToast(outcome.message)
}

fun SanctuaryViewModel.confirmHostCommandProposal(
    proposalId: String,
    confirmed: Boolean,
    onNavigateRoute: (SanctuaryRoute) -> Unit = {}
) {
    val outcome = hostCommandBroker.confirmProposal(proposalId, confirmed)
    _pendingHostCommandProposals.value = hostCommandBroker.listPendingProposals()
    if (outcome.ok && outcome.proposal != null) {
        val prop = outcome.proposal
        if (prop.commandType == "open_host_route" && !prop.targetRoute.isNullOrBlank()) {
            val target = SanctuaryRoute.entries.firstOrNull { it.route == prop.targetRoute }
            if (target != null) {
                onNavigateRoute(target)
            }
        } else if (prop.commandType == "queue_suggestion") {
            setQuickAddOpen(true)
        }
    }
    showToast(outcome.message)
}

fun SanctuaryViewModel.runFederatedPluginSearch(query: String) {
    _federatedSearchQuery.value = query
    viewModelScope.launch(pluginIoDispatcher) {
        _federatedSearchHits.value = if (query.isBlank()) {
            emptyList()
        } else {
            PluginHostContributionsEngine.queryFederatedPluginSearch(pluginStore, query)
        }
    }
}

// === PHASE 7: APPEARANCE & MEDIA EXTENSIONS ===

fun SanctuaryViewModel.setPluginsStudioTab(tab: String) {
    _pluginsStudioTab.value = if (tab == "appearance") "appearance" else "library"
}

fun SanctuaryViewModel.openAppearanceStudio() {
    _pluginsStudioTab.value = "appearance"
}

private fun SanctuaryViewModel.syncAppearanceStateFromSelection(
    selection: HostAppearanceSelection,
    persistToDisk: Boolean
) {
    val catalog = _discoveredAppearanceCatalog.value
    val themePack = catalog.themePacks
        .firstOrNull { it.pack.packId == selection.themePackId }?.pack
        ?: PluginAppearanceAndMediaEngine.BUILTIN_THEME_PACKS.first()
    val audit = PluginAppearanceAndMediaEngine.auditAndApplyThemePack(themePack)
    val fontPack = catalog.fontPacks
        .firstOrNull { it.pack.packId == selection.fontPackId }?.pack
        ?: PluginAppearanceAndMediaEngine.BUILTIN_FONT_PACKS.first()
    val fontCheck = PluginAppearanceAndMediaEngine.validateFontPack(
        fontPack.copy(scaleFactor = selection.fontScaleOverride)
    )
    val motionPack = catalog.motionPacks
        .firstOrNull { it.pack.packId == selection.motionPackId }?.pack
        ?: PluginAppearanceAndMediaEngine.BUILTIN_MOTION_PACKS[1]
    val motionRuntime = PluginAppearanceAndMediaEngine.resolveEffectiveMotion(
        pack = motionPack,
        hostReducedMotion = selection.reducedMotionEnabled
    )

    val resolvedSelection = selection.copy(
        themePackId = audit.effectivePack.packId,
        fontPackId = fontCheck.normalizedPack.packId,
        fontScaleOverride = fontCheck.normalizedPack.scaleFactor
    )
    _activeAppearanceSelection.value = resolvedSelection
    _lastThemeAuditReport.value = audit
    _activeThemePack.value = audit.effectivePack
    _activeFontPack.value = fontCheck.normalizedPack
    _resolvedFontScale.value = fontCheck.normalizedPack.scaleFactor
    _resolvedMotionRuntime.value = motionRuntime
    if (persistToDisk) {
        viewModelScope.launch(pluginIoDispatcher) {
            pluginStore.saveAppearanceSelection(resolvedSelection)
        }
    }
}

fun SanctuaryViewModel.selectThemePack(packId: String) {
    val next = _activeAppearanceSelection.value.copy(themePackId = packId)
    syncAppearanceStateFromSelection(next, persistToDisk = true)
    showToast("Applied theme pack: ${_activeThemePack.value.name}")
}

fun SanctuaryViewModel.runContrastRollbackSelfTest(testLowContrast: Boolean = true) {
    val base = _activeThemePack.value
    val candidate = if (testLowContrast) {
        base.copy(
            light = base.light.copy(
                surface = "#D9D7D0",
                text = "#B8B5AD"
            )
        )
    } else {
        base
    }
    val audit = PluginAppearanceAndMediaEngine.auditAndApplyThemePack(candidate)
    _lastThemeAuditReport.value = audit
    _activeThemePack.value = audit.effectivePack
    if (audit.rolledBackToDefault) {
        val next = _activeAppearanceSelection.value.copy(themePackId = audit.effectivePack.packId)
        _activeAppearanceSelection.value = next
        viewModelScope.launch(pluginIoDispatcher) { pluginStore.saveAppearanceSelection(next) }
        showToast("Unreadable contrast rejected — auto-rolled back to Ink & Ember safe default")
    } else {
        showToast("Contrast verified WCAG AA (>= 4.5:1)")
    }
}

fun SanctuaryViewModel.selectFontPack(packId: String) {
    val fp = _discoveredAppearanceCatalog.value.fontPacks
        .firstOrNull { it.pack.packId == packId }?.pack
        ?: PluginAppearanceAndMediaEngine.BUILTIN_FONT_PACKS.firstOrNull { it.packId == packId }
        ?: return
    val next = _activeAppearanceSelection.value.copy(
        fontPackId = fp.packId,
        fontScaleOverride = fp.scaleFactor
    )
    syncAppearanceStateFromSelection(next, persistToDisk = true)
    showToast("Applied font pack: ${fp.name}")
}

fun SanctuaryViewModel.updateFontScale(scale: Double) {
    val clamped = scale.coerceIn(0.9, 2.0)
    val next = _activeAppearanceSelection.value.copy(fontScaleOverride = clamped)
    syncAppearanceStateFromSelection(next, persistToDisk = true)
}

fun SanctuaryViewModel.selectMotionPack(packId: String) {
    val next = _activeAppearanceSelection.value.copy(motionPackId = packId)
    syncAppearanceStateFromSelection(next, persistToDisk = true)
}

fun SanctuaryViewModel.toggleReducedMotion(enabled: Boolean) {
    val next = _activeAppearanceSelection.value.copy(reducedMotionEnabled = enabled)
    syncAppearanceStateFromSelection(next, persistToDisk = true)
}

fun SanctuaryViewModel.previewMindfulnessTone(toneId: String) {
    val tone = _discoveredAppearanceCatalog.value.audioPacks
        .flatMap { it.pack.tones }
        .firstOrNull { it.toneId == toneId }
        ?: PluginAppearanceAndMediaEngine.BUILTIN_AUDIO_PACK.tones.firstOrNull { it.toneId == toneId }
        ?: return
    viewModelScope.launch(Dispatchers.Default) {
        val played = PluginAppearanceAndMediaEngine.previewAudioToneSafe(tone)
        _lastRingtoneStatusMessage.value = if (played) {
            "Previewed '${tone.label}' safely via USAGE_MEDIA (alarm channels untouched)."
        } else {
            "Verified '${tone.label}' spec offline (${tone.frequenciesHz.joinToString("/")} Hz · ${tone.channelIsolation})."
        }
        showToast(_lastRingtoneStatusMessage.value)
    }
}

fun SanctuaryViewModel.assignMindfulnessCue(toneId: String, isAlarmChannelTarget: Boolean = false) {
    val tone = _discoveredAppearanceCatalog.value.audioPacks
        .flatMap { it.pack.tones }
        .firstOrNull { it.toneId == toneId }
        ?: PluginAppearanceAndMediaEngine.BUILTIN_AUDIO_PACK.tones.firstOrNull { it.toneId == toneId }
        ?: return
    val outcome = PluginAppearanceAndMediaEngine.requestGuardedRingtoneAssignment(
        tone = tone,
        userConfirmed = true,
        isAlarmChannelTarget = isAlarmChannelTarget
    )
    _lastRingtoneStatusMessage.value = outcome.message
    if (outcome.ok && !outcome.assignedToneId.isNullOrBlank()) {
        val next = _activeAppearanceSelection.value.copy(mindfulnessCueToneId = outcome.assignedToneId)
        syncAppearanceStateFromSelection(next, persistToDisk = true)
    }
    showToast(outcome.message)
}

fun SanctuaryViewModel.selectWatchDialPreview(dialId: String) {
    val next = _activeAppearanceSelection.value.copy(selectedWatchDialId = dialId)
    syncAppearanceStateFromSelection(next, persistToDisk = true)
    val dial = _discoveredAppearanceCatalog.value.watchDials
        .firstOrNull { it.dial.dialId == dialId }?.dial
        ?: PluginAppearanceAndMediaEngine.BUILTIN_WATCH_DIAL_CATALOG.firstOrNull { it.dialId == dialId }
    if (dial != null) {
        showToast("Selected preview dial: ${dial.name}")
    }
}

fun SanctuaryViewModel.resetAppearanceDefaults() {
    val defaults = HostAppearanceSelection()
    syncAppearanceStateFromSelection(defaults, persistToDisk = true)
    _lastRingtoneStatusMessage.value = "Reset to verified Ink & Ember Classic defaults."
    showToast("Appearance & media packs reset to defaults")
}

