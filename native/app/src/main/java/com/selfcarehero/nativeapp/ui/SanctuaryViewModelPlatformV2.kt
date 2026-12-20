package com.selfcarehero.nativeapp.ui

import androidx.lifecycle.viewModelScope
import com.selfcarehero.nativeapp.domain.AlertItem
import com.selfcarehero.nativeapp.domain.ConnectedGoal
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.EventRecord
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.ManualAiConsumerShortcut
import com.selfcarehero.nativeapp.domain.ManualAiContextSelection
import com.selfcarehero.nativeapp.domain.ManualAiHandoffEngine
import com.selfcarehero.nativeapp.domain.ManualAiHandoffSessionState
import com.selfcarehero.nativeapp.domain.ManualAiIntent
import com.selfcarehero.nativeapp.domain.ManualAiThreadEntry
import com.selfcarehero.nativeapp.domain.PreparedAiHandoffBrief
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.plugins.InstalledPluginWorkspaceV2
import com.selfcarehero.nativeapp.plugins.PluginPlacementOption
import com.selfcarehero.nativeapp.plugins.PluginWorkspacePermissionBroker
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceRuntimeState
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Package
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Runtime
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Templates
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Validator
import com.selfcarehero.nativeapp.plugins.ScopedCairnSnapshotForPlugin
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch

// === PLUGIN PLATFORM V2 & ZERO-API MANUAL AI HANDOFF VIEWMODEL CONTROLLER ===

internal fun SanctuaryViewModel.refreshPluginWorkspacesV2Internal() {
    val reg = pluginV2Store.loadRegistrySafe()
    _pluginV2Registry.value = reg.plugins
    _pluginV2OrphanedData.value = pluginV2Store.listOrphanedData()
    val activeId = _activePluginV2Id.value
    if (!activeId.isNullOrBlank()) {
        val installed = reg.plugins.firstOrNull { it.pluginId == activeId }
        val pkg = pluginV2Store.loadInstalledPackage(activeId)
        if (installed != null && pkg != null) {
            _activePluginV2Package.value = pkg
            _activePluginV2State.value = pluginV2Store.loadState(activeId, pkg)
        } else {
            _activePluginV2Package.value = null
            _activePluginV2State.value = null
        }
    }
}

fun SanctuaryViewModel.refreshPluginWorkspacesV2() {
    viewModelScope.launch(pluginIoDispatcher) {
        refreshPluginWorkspacesV2Internal()
    }
}

fun SanctuaryViewModel.openPluginWorkspaceV2(pluginId: String, initialScreenId: String? = null) {
    _activePluginV2Id.value = pluginId
    savedStateHandle["activePluginV2Id"] = pluginId
    viewModelScope.launch(pluginIoDispatcher) {
        val pkg = pluginV2Store.loadInstalledPackage(pluginId)
        val installed = pluginV2Store.loadRegistrySafe().plugins.firstOrNull { it.pluginId == pluginId }
        if (pkg != null && installed != null) {
            var state = pluginV2Store.loadState(pluginId, pkg)
            if (!initialScreenId.isNullOrBlank() && pkg.screens.any { it.id == initialScreenId }) {
                state = state.copy(activeScreenId = initialScreenId)
                pluginV2Store.saveState(state)
            }
            // Run screen_open workflows safely
            val openResult = runMatchingWorkflowsV2(
                pkg = pkg,
                installed = installed,
                currentState = state,
                triggerType = "screen_open",
                triggerSourceId = state.activeScreenId
            )
            _activePluginV2Package.value = pkg
            _activePluginV2State.value = openResult
        }
        refreshPluginWorkspacesV2Internal()
    }
}

fun SanctuaryViewModel.handlePluginV2DeepLink(uri: String): Boolean {
    val parsed = PluginWorkspaceV2Runtime.parseDeepLink(uri) ?: return false
    val installed = _pluginV2Registry.value.firstOrNull { it.pluginId == parsed.first } ?: return false
    if (!installed.enabled || PluginPlacementOption.DEEP_LINK.id !in installed.activePlacements) {
        showToast("Deep link is disabled for ${installed.name}")
        return false
    }
    openPluginWorkspaceV2(parsed.first, parsed.second)
    return true
}

fun SanctuaryViewModel.startPluginV2TemplateInBuilder(templateId: String) {
    val template = when (templateId) {
        "study" -> PluginWorkspaceV2Templates.connectedStudyWorkspace()
        "life_system" -> PluginWorkspaceV2Templates.personalLifeSystemWorkspace()
        "recovery" -> PluginWorkspaceV2Templates.recoveryRoutineCompanion()
        else -> PluginWorkspaceV2Templates.blankWorkspace()
    }
    _pluginV2BuilderDraft.value = template
    showToast("Loaded '${template.name}' in Visual Plugin Studio")
}

fun SanctuaryViewModel.loadInstalledPluginV2IntoBuilder(pluginId: String) {
    viewModelScope.launch(pluginIoDispatcher) {
        val pkg = pluginV2Store.loadInstalledPackage(pluginId)
        if (pkg != null) {
            _pluginV2BuilderDraft.value = pkg
            _studioEditorState.value = com.selfcarehero.nativeapp.plugins.studio.StudioBlueprintEngine.createInitialState(
                com.selfcarehero.nativeapp.plugins.studio.StudioBlueprintEngine.fromPluginWorkspaceV2Package(pkg)
            )
            showToast("Editing '${pkg.name}' in Studio V3")
        } else {
            showToast("Could not load plugin '$pluginId'")
        }
    }
}

fun SanctuaryViewModel.updatePluginV2BuilderDraft(transform: (PluginWorkspaceV2Package) -> PluginWorkspaceV2Package) {
    _pluginV2BuilderDraft.value = transform(_pluginV2BuilderDraft.value)
}

fun SanctuaryViewModel.stagePluginV2DraftForReview(pkg: PluginWorkspaceV2Package = _pluginV2BuilderDraft.value) {
    val report = PluginWorkspaceV2Validator.validate(pkg)
    val existing = _pluginV2Registry.value.firstOrNull { it.pluginId == pkg.pluginId }
    val diff = PluginWorkspacePermissionBroker.computePermissionDiff(existing, pkg)
    _pendingPluginV2Import.value = Triple(pkg.copy(packageSha256 = report.packageSha256), report, diff)
    if (!report.valid) {
        val firstErr = report.issues.firstOrNull { it.severity == "error" }
        showToast(firstErr?.headline ?: "Fix validation errors before installing")
    }
}

fun SanctuaryViewModel.stagePluginV2ImportJson(rawJson: String) {
    val parsed = pluginV2Store.parseAndValidateImportJson(rawJson)
    parsed.onSuccess { (pkg, report) ->
        val existing = _pluginV2Registry.value.firstOrNull { it.pluginId == pkg.pluginId }
        val diff = PluginWorkspacePermissionBroker.computePermissionDiff(existing, pkg)
        _pendingPluginV2Import.value = Triple(pkg, report, diff)
        showToast("Reviewed '${pkg.name}' — confirm permissions to install")
    }.onFailure { err ->
        showToast(err.message ?: "Plugin import rejected")
    }
}

fun SanctuaryViewModel.dismissPendingPluginV2Import() {
    _pendingPluginV2Import.value = null
}

fun SanctuaryViewModel.confirmInstallPluginV2(
    approvedCapabilities: List<String>,
    selectedPlacements: List<String>
) {
    val staged = _pendingPluginV2Import.value ?: return
    val (pkg, report, _) = staged
    if (!report.valid) {
        showToast("Fix validation errors before installing")
        return
    }
    viewModelScope.launch(pluginIoDispatcher) {
        pluginV2Store.installOrUpdate(
            pkg = pkg,
            approvedCapabilities = approvedCapabilities,
            selectedPlacements = selectedPlacements
        ).onSuccess { installed ->
            _pendingPluginV2Import.value = null
            _activePluginV2Id.value = installed.pluginId
            savedStateHandle["activePluginV2Id"] = installed.pluginId
            refreshPluginWorkspacesV2Internal()
            showToast("Installed '${installed.name}' v${installed.version}")
        }.onFailure { err ->
            showToast(err.message ?: "Install failed")
        }
    }
}

fun SanctuaryViewModel.updatePluginV2Capabilities(pluginId: String, grantedCapabilities: List<String>) {
    viewModelScope.launch(pluginIoDispatcher) {
        pluginV2Store.updateGrantedCapabilities(pluginId, grantedCapabilities).onSuccess {
            refreshPluginWorkspacesV2Internal()
            showToast("Updated permissions for ${it.name}")
        }.onFailure { err ->
            showToast(err.message ?: "Unable to update permissions")
        }
    }
}

fun SanctuaryViewModel.updatePluginV2Placements(pluginId: String, placements: List<String>) {
    viewModelScope.launch(pluginIoDispatcher) {
        pluginV2Store.updatePlacements(pluginId, placements).onSuccess {
            refreshPluginWorkspacesV2Internal()
            showToast("Updated placements for ${it.name}")
        }.onFailure { err ->
            showToast(err.message ?: "Unable to update placements")
        }
    }
}

fun SanctuaryViewModel.togglePluginV2Enabled(pluginId: String, enabled: Boolean) {
    viewModelScope.launch(pluginIoDispatcher) {
        pluginV2Store.setEnabled(pluginId, enabled).onSuccess {
            refreshPluginWorkspacesV2Internal()
            showToast(if (enabled) "${it.name} enabled" else "${it.name} disabled")
        }.onFailure { err ->
            showToast(err.message ?: "Unable to update plugin status")
        }
    }
}

fun SanctuaryViewModel.rollbackPluginV2(pluginId: String) {
    viewModelScope.launch(pluginIoDispatcher) {
        pluginV2Store.rollbackToPrevious(pluginId).onSuccess {
            refreshPluginWorkspacesV2Internal()
            showToast("Rolled back ${it.name} to v${it.version}")
        }.onFailure { err ->
            showToast(err.message ?: "No rollback version available")
        }
    }
}

fun SanctuaryViewModel.uninstallPluginV2(pluginId: String, keepData: Boolean) {
    viewModelScope.launch(pluginIoDispatcher) {
        val ok = pluginV2Store.uninstall(pluginId, keepData = keepData)
        if (_activePluginV2Id.value == pluginId) {
            _activePluginV2Id.value = null
            savedStateHandle["activePluginV2Id"] = null
            _activePluginV2Package.value = null
            _activePluginV2State.value = null
        }
        refreshPluginWorkspacesV2Internal()
        if (ok) {
            showToast(if (keepData) "Plugin uninstalled (your saved plugin records were kept)" else "Plugin and its records deleted")
        }
    }
}

fun SanctuaryViewModel.deletePluginV2OrphanedData(pluginId: String) {
    viewModelScope.launch(pluginIoDispatcher) {
        if (pluginV2Store.deleteOrphanedData(pluginId)) {
            refreshPluginWorkspacesV2Internal()
            showToast("Deleted preserved plugin data")
        }
    }
}

fun SanctuaryViewModel.exportPluginV2Json(pluginId: String) {
    viewModelScope.launch(pluginIoDispatcher) {
        pluginV2Store.exportPackageJson(pluginId).onSuccess { json ->
            _pluginV2ExportJsonPreview.value = json
            showToast("Exported declarative plugin JSON")
        }.onFailure { err ->
            showToast(err.message ?: "Export failed")
        }
    }
}

fun SanctuaryViewModel.clearPluginV2ExportPreview() {
    _pluginV2ExportJsonPreview.value = null
}

fun SanctuaryViewModel.scopedCairnSnapshotForPluginV2(pluginId: String): ScopedCairnSnapshotForPlugin {
    val installed = _pluginV2Registry.value.firstOrNull { it.pluginId == pluginId } ?: return ScopedCairnSnapshotForPlugin()
    return PluginWorkspacePermissionBroker.buildScopedCairnSnapshot(
        appState = appState.value,
        grantedCapabilities = installed.grantedCapabilities.toSet()
    )
}

fun SanctuaryViewModel.navigatePluginV2Screen(pluginId: String, targetScreenId: String) {
    viewModelScope.launch(pluginIoDispatcher) {
        val pkg = pluginV2Store.loadInstalledPackage(pluginId) ?: return@launch
        val installed = pluginV2Store.loadRegistrySafe().plugins.firstOrNull { it.pluginId == pluginId } ?: return@launch
        if (pkg.screens.none { it.id == targetScreenId }) return@launch
        val cur = pluginV2Store.loadState(pluginId, pkg)
        val next = cur.copy(activeScreenId = targetScreenId, updatedAtEpochMs = System.currentTimeMillis())
        pluginV2Store.saveState(next)
        val afterOpen = runMatchingWorkflowsV2(pkg, installed, next, "screen_open", targetScreenId)
        _activePluginV2State.value = afterOpen
    }
}

fun SanctuaryViewModel.updatePluginV2SearchAndFilter(pluginId: String, query: String, filterField: String? = null, filterValue: String? = null) {
    viewModelScope.launch(pluginIoDispatcher) {
        val pkg = pluginV2Store.loadInstalledPackage(pluginId) ?: return@launch
        val cur = pluginV2Store.loadState(pluginId, pkg)
        val nextFilters = cur.activeFilters.toMutableMap()
        if (!filterField.isNullOrBlank()) {
            if (filterValue.isNullOrBlank() || filterValue == "All") nextFilters.remove(filterField)
            else nextFilters[filterField] = filterValue
        }
        val next = cur.copy(activeSearchQuery = query, activeFilters = nextFilters, updatedAtEpochMs = System.currentTimeMillis())
        pluginV2Store.saveState(next)
        _activePluginV2State.value = next
    }
}

fun SanctuaryViewModel.setPluginV2Variable(pluginId: String, key: String, value: String) {
    viewModelScope.launch(pluginIoDispatcher) {
        val pkg = pluginV2Store.loadInstalledPackage(pluginId) ?: return@launch
        val cur = pluginV2Store.loadState(pluginId, pkg)
        val next = cur.copy(
            variables = cur.variables + (key to value),
            updatedAtEpochMs = System.currentTimeMillis()
        )
        pluginV2Store.saveState(next)
        _activePluginV2State.value = next
    }
}

fun SanctuaryViewModel.submitPluginV2FormOrWorkflow(
    pluginId: String,
    workflowId: String,
    collectionId: String = "",
    formInputs: Map<String, String> = emptyMap()
) {
    viewModelScope.launch(pluginIoDispatcher) {
        val pkg = pluginV2Store.loadInstalledPackage(pluginId) ?: return@launch
        val installed = pluginV2Store.loadRegistrySafe().plugins.firstOrNull { it.pluginId == pluginId } ?: return@launch
        if (!installed.enabled) {
            showToast("${installed.name} is currently disabled")
            return@launch
        }
        if (collectionId.isNotBlank()) {
            val schema = pkg.collections.firstOrNull { it.id == collectionId }
            if (schema != null) {
                val formErrs = PluginWorkspaceV2Runtime.validateRecordInputs(schema, formInputs)
                if (formErrs.isNotEmpty()) {
                    showToast(formErrs.first())
                    return@launch
                }
            }
        }
        val workflow = pkg.workflows.firstOrNull { it.id == workflowId }
        val curState = pluginV2Store.loadState(pluginId, pkg)
        if (workflow == null) {
            showToast("Workflow not found")
            return@launch
        }
        val res = PluginWorkspaceV2Runtime.executeWorkflow(
            pkg = pkg,
            workflow = workflow,
            state = curState,
            grantedCapabilities = installed.grantedCapabilities.toSet(),
            inputs = formInputs
        )
        if (!res.ok) {
            showToast(res.errorMessage ?: "Workflow could not complete")
            return@launch
        }
        pluginV2Store.saveState(res.nextState)
        _activePluginV2State.value = res.nextState

        if (res.pendingHostActions.isNotEmpty()) {
            _pendingPluginV2CairnActions.value = (_pendingPluginV2CairnActions.value + res.pendingHostActions).takeLast(12)
        }
        val notice = res.messages.firstOrNull()
            ?: res.blockedPermissionNotices.firstOrNull()
            ?: if (res.pendingHostActions.isNotEmpty()) "Workflow proposed ${res.pendingHostActions.size} Cairn action(s) for review" else "Saved"
        showToast(notice)
    }
}

private fun SanctuaryViewModel.runMatchingWorkflowsV2(
    pkg: PluginWorkspaceV2Package,
    installed: InstalledPluginWorkspaceV2,
    currentState: PluginWorkspaceRuntimeState,
    triggerType: String,
    triggerSourceId: String
): PluginWorkspaceRuntimeState {
    if (!installed.enabled) return currentState
    var state = currentState
    pkg.workflows
        .filter { it.triggerType == triggerType && (it.triggerSourceId.isBlank() || it.triggerSourceId == triggerSourceId) }
        .forEach { wf ->
            val res = PluginWorkspaceV2Runtime.executeWorkflow(
                pkg = pkg,
                workflow = wf,
                state = state,
                grantedCapabilities = installed.grantedCapabilities.toSet()
            )
            if (res.ok) {
                state = res.nextState
                if (res.pendingHostActions.isNotEmpty()) {
                    _pendingPluginV2CairnActions.value = (_pendingPluginV2CairnActions.value + res.pendingHostActions).takeLast(12)
                }
            }
        }
    if (state != currentState) {
        pluginV2Store.saveState(state)
    }
    return state
}

fun SanctuaryViewModel.approvePluginV2CairnAction(actionId: String) {
    val action = _pendingPluginV2CairnActions.value.firstOrNull { it.actionId == actionId } ?: return
    val installed = _pluginV2Registry.value.firstOrNull { it.pluginId == action.pluginId }
    if (installed == null || !installed.enabled) {
        _pendingPluginV2CairnActions.value = _pendingPluginV2CairnActions.value.filterNot { it.actionId == actionId }
        showToast("Action cancelled: plugin is disabled or removed")
        return
    }
    val (allowed, reason) = PluginWorkspacePermissionBroker.isAuthorized(
        grantedCapabilities = installed.grantedCapabilities.toSet(),
        requiredCapability = action.capabilityId
    )
    if (!allowed) {
        _pendingPluginV2CairnActions.value = _pendingPluginV2CairnActions.value.filterNot { it.actionId == actionId }
        showToast(reason)
        return
    }
    val now = System.currentTimeMillis()
    val today = DateTimeUtils.todayStr()
    val p = action.params
    viewModelScope.launch(pluginIoDispatcher) {
        val committed = when (action.actionType) {
            "create_timeblock" -> {
                val dur = (p["durationMinutes"]?.toIntOrNull() ?: 30).coerceIn(5, 480)
                val block = TimeBlockTask(
                    id = DateTimeUtils.nextUniqueId("tb_plug", now),
                    title = p["title"].orEmpty().ifBlank { "${action.pluginName} Session" },
                    category = p["category"] ?: "deep-work",
                    estimatedDurationMinutes = dur,
                    actualDurationMinutes = dur,
                    scheduledTime = p["startTime"]?.takeIf { it.matches(Regex("^\\d{2}:\\d{2}$")) } ?: "09:00",
                    date = today,
                    completed = false,
                    inTimeline = true,
                    status = "scheduled"
                )
                updateStateLocked(toast = "Added time block '${block.title}' from ${action.pluginName}") { s ->
                    s.copy(timeBlocks = s.timeBlocks.orEmpty() + block)
                } != null
            }
            "create_goal" -> {
                val goal = ConnectedGoal(
                    id = DateTimeUtils.nextUniqueId("goal_plug", now),
                    title = p["title"].orEmpty().ifBlank { "${action.pluginName} Goal" },
                    description = p["description"].orEmpty(),
                    priority = p["priority"] ?: "medium",
                    status = "active",
                    createdAt = now,
                    updatedAt = now
                )
                updateStateLocked(toast = "Added goal '${goal.title}' from ${action.pluginName}") { s ->
                    s.copy(connectedGoals = s.connectedGoals.orEmpty() + goal)
                } != null
            }
            "add_learning" -> {
                val item = LearnedItem(
                    id = DateTimeUtils.nextUniqueId("lrn_plug", now),
                    title = p["title"].orEmpty().ifBlank { "Study Note" },
                    takeaway = p["takeaway"].orEmpty().ifBlank { p["notes"].orEmpty() },
                    nextReviewDate = today,
                    createdAt = now,
                    updatedAt = now
                )
                updateStateLocked(toast = "Saved learning record '${item.title}'") { s ->
                    s.copy(learnedItems = s.learnedItems.orEmpty() + item)
                } != null
            }
            "log_habit" -> {
                val habitId = p["habitId"].orEmpty().ifBlank { appState.value.nodes.firstOrNull()?.id.orEmpty() }
                if (habitId.isNotBlank()) {
                    val ev = EventRecord(t = now, d = today, n = habitId, c = 1, x = 15)
                    updateStateLocked(toast = "Logged habit check-in from ${action.pluginName}") { s ->
                        s.copy(ev = s.ev + ev)
                    } != null
                } else {
                    showToast("No active habit found for plugin check-in")
                    true
                }
            }
            "create_reminder" -> {
                val rem = AlertItem(
                    id = DateTimeUtils.nextUniqueId("rem_plug", now),
                    n = p["title"].orEmpty().ifBlank { "${action.pluginName} Reminder" },
                    icon = "🔔",
                    type = "custom",
                    active = true,
                    tm = p["timeHm"]?.takeIf { it.matches(Regex("^\\d{2}:\\d{2}$")) } ?: "10:00",
                    deliveryMode = "normal"
                )
                updateStateLocked(toast = "Added gentle reminder '${rem.n}'") { s ->
                    s.copy(rm = s.rm + rem)
                } != null
            }
            else -> {
                showToast("Unsupported plugin action '${action.actionType}'")
                true
            }
        }
        if (committed) {
            _pendingPluginV2CairnActions.value = _pendingPluginV2CairnActions.value.filterNot { it.actionId == actionId }
        }
    }
}

fun SanctuaryViewModel.rejectPluginV2CairnAction(actionId: String) {
    _pendingPluginV2CairnActions.value = _pendingPluginV2CairnActions.value.filterNot { it.actionId == actionId }
    showToast("Declined plugin action")
}

// === ZERO-API MANUAL AI HANDOFF & LOCAL ACTION HARNESS ===

private fun SanctuaryViewModel.updateManualAiSession(
    transform: (ManualAiHandoffSessionState) -> ManualAiHandoffSessionState
) {
    val next = _manualAiSession.updateAndGet(transform)
    persistManualAiSession(next)
}

fun SanctuaryViewModel.setManualAiIntent(intent: ManualAiIntent) {
    updateManualAiSession { it.copy(selectedIntentId = intent.id) }
}

fun SanctuaryViewModel.updateManualAiGoalDraft(text: String) {
    updateManualAiSession { it.copy(draftGoal = text) }
}

fun SanctuaryViewModel.updateManualAiContextSelection(selection: ManualAiContextSelection) {
    updateManualAiSession { it.copy(contextSelection = selection) }
}

fun SanctuaryViewModel.toggleManualAiJournalEntrySelection(entryId: String) {
    updateManualAiSession { prev ->
        val cur = prev.contextSelection.selectedJournalEntryIds.toMutableSet()
        if (!cur.add(entryId)) cur.remove(entryId)
        prev.copy(contextSelection = prev.contextSelection.copy(selectedJournalEntryIds = cur.toList().take(3)))
    }
}

fun SanctuaryViewModel.addManualAiRedactionTerm(term: String) {
    val clean = term.trim()
    if (clean.length < 2) return
    updateManualAiSession { prev ->
        val next = (prev.contextSelection.customRedactions + clean).distinct().take(25)
        prev.copy(contextSelection = prev.contextSelection.copy(customRedactions = next))
    }
}

fun SanctuaryViewModel.removeManualAiRedactionTerm(term: String) {
    updateManualAiSession { prev ->
        val next = prev.contextSelection.customRedactions.filterNot { it == term }
        prev.copy(contextSelection = prev.contextSelection.copy(customRedactions = next))
    }
}

fun SanctuaryViewModel.addManualAiShortcut(name: String, url: String) {
    val cleanName = name.trim().take(32)
    val cleanUrl = url.trim()
    if (cleanName.isBlank() || !ManualAiHandoffEngine.isSafeExternalWebUrl(cleanUrl)) {
        showToast("Enter a name and valid https:// URL for your AI service")
        return
    }
    val shortcut = ManualAiConsumerShortcut(
        id = DateTimeUtils.nextUniqueId("custom"),
        name = cleanName,
        url = cleanUrl
    )
    updateManualAiSession { prev ->
        prev.copy(shortcuts = (prev.shortcuts + shortcut).take(10))
    }
    showToast("Added AI shortcut '$cleanName'")
}

fun SanctuaryViewModel.buildCurrentManualAiBrief(): PreparedAiHandoffBrief {
    val session = _manualAiSession.value
    val pluginSummaries = _pluginV2Registry.value.map { p ->
        "- ${p.name} (${p.pluginId}, v${p.version}, caps=${p.grantedCapabilities.joinToString(",")})"
    }
    return ManualAiHandoffEngine.buildPrivacyFilteredBrief(
        state = appState.value,
        intent = ManualAiIntent.fromId(session.selectedIntentId),
        userGoal = session.draftGoal,
        selection = session.contextSelection,
        installedPluginsSummary = pluginSummaries
    )
}

fun SanctuaryViewModel.recordManualAiBriefHandoff(brief: PreparedAiHandoffBrief, channelLabel: String) {
    val now = System.currentTimeMillis()
    updateManualAiSession { prev ->
        val entry = ManualAiThreadEntry(
            id = DateTimeUtils.nextUniqueId("brief", now),
            role = "user_brief",
            text = brief.userGoal.ifBlank { brief.intent.label },
            timestampMs = now,
            sourceLabel = channelLabel
        )
        prev.copy(
            lastPreparedBrief = brief.fullBriefText,
            threadEntries = (prev.threadEntries + entry).takeLast(80)
        )
    }
}

fun SanctuaryViewModel.updateManualAiRawReply(raw: String) {
    updateManualAiSession { it.copy(pendingRawReply = raw) }
}

fun SanctuaryViewModel.toggleManualAiLowRiskPreApproval(actionType: String) {
    val (nextPolicy, err) = ManualAiHandoffEngine.toggleLowRiskPreApproval(
        _manualAiSession.value.preApprovalPolicy,
        actionType
    )
    if (err != null) {
        showToast(err)
        return
    }
    updateManualAiSession { it.copy(preApprovalPolicy = nextPolicy) }
}

fun SanctuaryViewModel.validateAndStageManualAiReply(rawOverride: String? = null) {
    val raw = (rawOverride ?: _manualAiSession.value.pendingRawReply).trim()
    viewModelScope.launch(pluginIoDispatcher) {
        var toastText: String? = null
        var nextSessToSave: ManualAiHandoffSessionState? = null
        var validationError: String? = null
        val committed = updateStateLocked { currentAppState ->
            val session = _manualAiSession.value
            val parsed = ManualAiHandoffEngine.parseAndValidateAiReply(raw, currentAppState)
            if (!parsed.ok) {
                _manualAiLastParseErrors.value = parsed.errors
                _manualAiRepairPrompt.value = parsed.repairPrompt
                validationError = parsed.errors.firstOrNull() ?: "Could not validate AI response"
                return@updateStateLocked null
            }
            val now = System.currentTimeMillis()
            val replyEntry = ManualAiThreadEntry(
                id = DateTimeUtils.nextUniqueId("reply", now),
                role = "ai_reply",
                text = parsed.assistantSummary,
                timestampMs = now,
                sourceLabel = "Imported AI Plan"
            )
            var workingSession = session.copy(
                pendingRawReply = "",
                threadEntries = (session.threadEntries + replyEntry).takeLast(80),
                proposals = (parsed.proposals + session.proposals).take(40)
            )
            var workingState = currentAppState
            var autoAppliedCount = 0

            // Auto-apply ONLY user pre-approved LOW_RISK actions
            parsed.proposals.forEach { prop ->
                if (ManualAiHandoffEngine.canAutoApply(prop, workingSession.preApprovalPolicy)) {
                    val outcome = ManualAiHandoffEngine.executeApprovedAction(
                        proposalId = prop.id,
                        appState = workingState,
                        session = workingSession,
                        autoApplied = true
                    )
                    if (outcome.ok) {
                        workingState = outcome.nextAppState
                        workingSession = outcome.nextSession
                        autoAppliedCount++
                    }
                }
            }
            nextSessToSave = workingSession
            val pendingCount = parsed.proposals.size - autoAppliedCount
            toastText = when {
                autoAppliedCount > 0 && pendingCount > 0 -> "Auto-applied $autoAppliedCount low-risk action(s); $pendingCount waiting for your approval"
                autoAppliedCount > 0 -> "Auto-applied $autoAppliedCount pre-approved low-risk action(s) (Undo available)"
                pendingCount > 0 -> "Validated $pendingCount proposed action(s) — review & approve below"
                else -> parsed.assistantSummary
            }
            workingState
        }
        val err = validationError
        if (err != null) {
            showToast(err)
            return@launch
        }
        if (committed != null) {
            _manualAiLastParseErrors.value = emptyList()
            _manualAiRepairPrompt.value = null
            nextSessToSave?.let { persistManualAiSession(it) }
            toastText?.let { showToast(it) }
        }
    }
}

fun SanctuaryViewModel.approveManualAiProposal(proposalId: String) {
    viewModelScope.launch(pluginIoDispatcher) {
        var finalOutcome: com.selfcarehero.nativeapp.domain.ActionExecutionOutcome? = null
        val committed = updateStateLocked { currentAppState ->
            val outcome = ManualAiHandoffEngine.executeApprovedAction(
                proposalId = proposalId,
                appState = currentAppState,
                session = _manualAiSession.value,
                autoApplied = false
            )
            finalOutcome = outcome
            if (outcome.ok) outcome.nextAppState else null
        }
        val outcome = finalOutcome ?: return@launch
        if (!outcome.ok) {
            showToast(outcome.message)
            return@launch
        }
        if (committed == null) return@launch
        persistManualAiSession(outcome.nextSession)
        showToast(outcome.message)
        outcome.handoffPluginDraft?.let { draft ->
            _pluginV2BuilderDraft.value = draft
            _manualAiPendingPluginHandoff.value = draft
        }
    }
}

fun SanctuaryViewModel.consumeManualAiPluginHandoff() {
    _manualAiPendingPluginHandoff.value = null
}

fun SanctuaryViewModel.rejectManualAiProposal(proposalId: String) {
    val next = ManualAiHandoffEngine.rejectProposal(proposalId, _manualAiSession.value)
    persistManualAiSession(next)
    showToast("Declined proposed action")
}

fun SanctuaryViewModel.undoManualAiHistoryEntry(historyEntryId: String) {
    viewModelScope.launch(pluginIoDispatcher) {
        var finalOutcome: com.selfcarehero.nativeapp.domain.ActionUndoOutcome? = null
        val committed = updateStateLocked { currentAppState ->
            val outcome = ManualAiHandoffEngine.undoActionEntry(
                historyEntryId = historyEntryId,
                appState = currentAppState,
                session = _manualAiSession.value
            )
            finalOutcome = outcome
            if (outcome.ok) outcome.nextAppState else null
        }
        val outcome = finalOutcome ?: return@launch
        if (!outcome.ok) {
            showToast(outcome.message)
            return@launch
        }
        if (committed == null) return@launch
        persistManualAiSession(outcome.nextSession)
        showToast(outcome.message)
    }
}
