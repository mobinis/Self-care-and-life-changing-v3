package com.selfcarehero.nativeapp.plugins

import kotlinx.serialization.Serializable

@Serializable
data class BuilderRouteDef(
    val routeId: String = "main",
    val path: String = "plugin://local/main",
    val screenId: String = "main_screen",
    val slotId: String = PluginSlotId.APPROVED_PLUGIN_DETAIL.id
)

@Serializable
data class BuilderScreenDef(
    val screenId: String = "main_screen",
    val title: String = "Main Screen",
    val rootNodeIds: List<String> = emptyList()
)

@Serializable
data class BuilderComponentDef(
    val componentId: String,
    val name: String,
    val sourceNodeType: String,
    val properties: Map<String, String> = emptyMap(),
    val createdAtEpochMs: Long = 0L
)

@Serializable
data class BuilderWorkflowDef(
    val workflowId: String,
    val name: String,
    val triggerNodeId: String = "",
    val edgeIds: List<String> = emptyList()
)

@Serializable
data class BuilderCollectionDef(
    val collectionId: String,
    val namespace: String,
    val schemaVersion: Int = 1,
    val fieldKeys: List<String> = emptyList()
)

@Serializable
data class BuilderQueryDef(
    val queryId: String,
    val collectionId: String,
    val limit: Int = 50
)

@Serializable
data class BuilderHostContributionDecl(
    val slotId: String,
    val label: String,
    val requestedProjection: String = "",
    val requestedCommand: String = ""
)

@Serializable
data class BuilderAssetRef(
    val path: String,
    val mimeType: String = "image/svg+xml",
    val byteSize: Int = 0
)

@Serializable
data class BuilderTestCaseDecl(
    val testId: String,
    val title: String,
    val preset: String = PluginSimulationPreset.EMPTY_OFFLINE.name
)

@Serializable
data class BuilderEditorMetadata(
    val selectedNodeId: String? = null,
    val canvasZoom: Float = 1.0f,
    val activeWorkspace: String = "canvas",
    val collapsedContainerIds: List<String> = emptyList()
)

@Serializable
data class EditorRecoverySnapshot(
    val draft: EditorDraftDocument,
    val selectedNodeId: String? = null,
    val mode: String = EditorCanvasMode.VISUAL_DRAG_DROP.name,
    val savedAtEpochMs: Long = 0L
)

@Serializable
data class DraftHistoryCheckpoint(
    val checkpointId: String,
    val draftId: String,
    val pluginId: String,
    val reason: String,
    val summary: String,
    val savedAtEpochMs: Long = 0L,
    val draft: EditorDraftDocument
)

enum class BuilderDropPlacement(val label: String) {
    BEFORE("Insert Before"),
    AFTER("Insert After"),
    INSIDE("Place Inside Container")
}

enum class BuilderOutlineOp(val label: String) {
    SELECT("Select"),
    ADD_CHILD("Add Child"),
    MOVE_UP("Move Up"),
    MOVE_DOWN("Move Down"),
    INDENT("Nest Inside Container"),
    OUTDENT("Move Out to Parent Level"),
    DUPLICATE("Duplicate"),
    DELETE("Delete"),
    WRAP_IN_CONTAINER("Wrap in Container"),
    EXTRACT_COMPONENT("Extract Reusable Block")
}

data class BuilderOperationAvailability(
    val op: BuilderOutlineOp,
    val enabled: Boolean,
    val disabledReason: String? = null
)

data class DeleteImpactReport(
    val nodeId: String,
    val nodeTitle: String,
    val childIds: List<String>,
    val edgeIds: List<String>,
    val referencingComponents: List<String>,
    val warnings: List<String>
) {
    val hasWarnings: Boolean get() = warnings.isNotEmpty()
}

data class EditorMutationResult(
    val accepted: Boolean,
    val session: PluginEditorSession,
    val rejectionReason: String? = null,
    val noticeMessage: String? = null
)

enum class BuilderPropertyFieldKind {
    TEXT,
    MULTILINE,
    ENUM_CHIPS,
    BOOLEAN,
    INT_STEPPER,
    VARIABLE_PICKER
}

data class BuilderPropertySpec(
    val key: String,
    val label: String,
    val currentValue: String,
    val defaultValue: String,
    val kind: BuilderPropertyFieldKind,
    val allowedValuesOrRange: String,
    val allowedValues: List<String> = emptyList(),
    val intRange: IntRange? = null,
    val required: Boolean = false,
    val accessibilityMeaning: String,
    val capabilityImpact: String,
    val validationError: String? = null
)

data class BuilderCompatibilityReport(
    val valid: Boolean,
    val warnings: List<PluginValidationIssue>,
    val blockingErrors: List<PluginValidationIssue>,
    val requiredCapabilities: List<PluginCapability>,
    val undeclaredCapabilities: List<String>,
    val deniedCapabilities: List<String>,
    val hostProjectionsRequested: List<String>,
    val hostCommandsRequested: List<String>,
    val estimatedStorageBytes: Int,
    val storageQuotaBytes: Int,
    val estimatedPackageBytes: Int,
    val packageQuotaBytes: Int,
    val assetBytes: Int,
    val maxAssetBytes: Int,
    val nodeCount: Int,
    val maxNodeCount: Int,
    val graphDepth: Int,
    val maxGraphDepth: Int,
    val accessibilityPassed: Boolean,
    val accessibilitySummary: String,
    val previewSupport: String,
    val nativeSupport: String
)

data class PreExportGateItem(
    val gateNumber: Int,
    val name: String,
    val passed: Boolean,
    val detail: String,
    val blockingIssues: List<PluginValidationIssue> = emptyList()
)

data class PreExportGateReport(
    val allPassed: Boolean,
    val gates: List<PreExportGateItem>,
    val compatibility: BuilderCompatibilityReport,
    val finalizedEntries: Map<String, ByteArray> = emptyMap(),
    val manifestSha256: String = ""
)

data class DraftLoadIntoBuilderResult(
    val accepted: Boolean,
    val session: PluginEditorSession? = null,
    val contextVersionWarning: String? = null,
    val rejectionReason: String? = null,
    val issues: List<PluginValidationIssue> = emptyList()
)

data class BuilderIssueExplanation(
    val headline: String,
    val fixHint: String,
    val technicalDetail: String
)

/**
 * Pure Kotlin Visual Builder v1 engine extensions for Cairn Phase 3c:
 * - Live Compatibility Checker
 * - Pre-commit Canvas & Outline structural/type/capability/accessibility guardrails
 * - Parent-child container nesting, subtree duplication, safe delete impact analysis
 * - Catalog/schema-driven Property Form specs
 * - .bloomdraft.json bidirectional load & export
 * - 10-Gate Pre-Export validation & checksum pipeline
 * - Beginner-friendly plain-English descriptions & issue explanations
 */
object PluginVisualBuilderEngine {

    const val LOCAL_DRAFT_TRUST_BANNER = "LOCAL DRAFT / UNSIGNED / NOT YET VERIFIED"

    fun syncAuthoritativeDraftModel(draft: EditorDraftDocument): EditorDraftDocument {
        val nodes = draft.document.nodes.sortedBy { it.orderIndex }
        val nodeIds = nodes.map { it.nodeId }.toSet()
        val roots = nodes.filter { it.parentId == null || it.parentId !in nodeIds }.map { it.nodeId }
        val collectionNames = nodes.mapNotNull { it.recordCollection?.takeIf { c -> c.isNotBlank() } }.distinct()
        val cleanId = draft.pluginId.trim()
        val derivedRoutes = when {
            draft.document.routes.isNotEmpty() -> draft.document.routes.map { r ->
                BuilderRouteDef(
                    routeId = r.routeId,
                    path = if (cleanId.isNotBlank()) "plugin://$cleanId/${r.routeId}" else "plugin://local/${r.routeId}",
                    screenId = "${r.routeId}_screen",
                    slotId = draft.targetSlots.firstOrNull() ?: PluginSlotId.APPROVED_PLUGIN_DETAIL.id
                )
            }
            draft.routes.isEmpty() -> listOf(
                BuilderRouteDef(
                    routeId = "main",
                    path = if (cleanId.isNotBlank()) "plugin://$cleanId/main" else "plugin://local/main",
                    screenId = "main_screen",
                    slotId = draft.targetSlots.firstOrNull() ?: PluginSlotId.APPROVED_PLUGIN_DETAIL.id
                )
            )
            else -> draft.routes
        }
        val derivedScreens = if (draft.document.routes.isNotEmpty()) {
            draft.document.routes.map { r ->
                val routeRoots = nodes
                    .filter { it.routeId == r.routeId && (it.parentId == null || it.parentId !in nodeIds) }
                    .map { it.nodeId }
                BuilderScreenDef(
                    screenId = "${r.routeId}_screen",
                    title = r.title,
                    rootNodeIds = routeRoots
                )
            }
        } else {
            listOf(
                BuilderScreenDef(
                    screenId = "main_screen",
                    title = draft.displayName.ifBlank { "Main Screen" },
                    rootNodeIds = roots
                )
            )
        }
        val derivedCollections = collectionNames.map { col ->
            val keysForCol = nodes
                .filter { it.recordCollection == col }
                .flatMap { it.fields.map { f -> f.targetVariable } }
                .distinct()
            BuilderCollectionDef(
                collectionId = col,
                namespace = cleanId,
                schemaVersion = 1,
                fieldKeys = keysForCol
            )
        }
        val derivedQueries = collectionNames.map { col ->
            BuilderQueryDef(
                queryId = "query_recent_$col",
                collectionId = col,
                limit = 25
            )
        }
        val derivedWorkflows = if (draft.document.connections.isNotEmpty()) {
            listOf(
                BuilderWorkflowDef(
                    workflowId = "wf_main",
                    name = "Primary Block Flow",
                    triggerNodeId = draft.document.connections.first().fromNodeId,
                    edgeIds = draft.document.connections.map { it.edgeId }
                )
            )
        } else {
            emptyList()
        }
        val derivedTests = if (draft.tests.isEmpty()) {
            listOf(
                BuilderTestCaseDecl("valid-submit", "Valid Offline Submit", PluginSimulationPreset.SAVED_RECORD.name),
                BuilderTestCaseDecl("missing-permissions", "Denied Capability Fail-Closed", PluginSimulationPreset.MISSING_PERMISSIONS.name),
                BuilderTestCaseDecl("boundary-quota", "Payload & Quota Boundary", PluginSimulationPreset.BOUNDARY_QUOTA.name)
            )
        } else {
            draft.tests
        }

        return draft.copy(
            originType = draft.originType.ifBlank { "local_draft_unsigned" },
            trustLabel = LOCAL_DRAFT_TRUST_BANNER,
            contextVersion = draft.contextVersion.ifBlank { PluginDraftImporter.currentContextVersion() },
            routes = derivedRoutes,
            screens = derivedScreens,
            collections = derivedCollections,
            queries = derivedQueries,
            workflows = derivedWorkflows,
            tests = derivedTests
        )
    }

    fun evaluateCompatibility(
        draft: EditorDraftDocument,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): BuilderCompatibilityReport {
        val (manifest, document) = PluginVisualEditorEngine.compileDraftToManifestAndDoc(draft)
        val tierQuotas = hostProfile.quotasForTier(manifest.tier)
        val entries = PluginVisualEditorEngine.compileDraftToEntries(draft)
        val pkgReport = PluginPackageValidator.validateEntries(entries, hostProfile)
        val extraIssues = mutableListOf<PluginValidationIssue>()

        // Validate routes, host contributions, assets, and strict declared capabilities vs node requirements
        draft.routes.forEach { route ->
            if (route.slotId !in hostProfile.availableSlots) {
                extraIssues += PluginValidationIssue(
                    "error",
                    "UNSUPPORTED_SLOT",
                    "Route '${route.routeId}' targets unsupported slot '${route.slotId}'."
                )
            }
            if (manifest.pluginId.isNotBlank() &&
                route.path.isNotBlank() &&
                !route.path.startsWith("plugin://${manifest.pluginId}/") &&
                !route.path.startsWith("plugin://local/")
            ) {
                extraIssues += PluginValidationIssue(
                    "error",
                    "INVALID_ROUTE",
                    "Route '${route.routeId}' path '${route.path}' escapes plugin://${manifest.pluginId}/ namespace."
                )
            }
        }

        val hostProj = mutableListOf<String>()
        val hostCmds = mutableListOf<String>()
        draft.hostContributions.forEach { contrib ->
            if (contrib.slotId !in hostProfile.availableSlots) {
                extraIssues += PluginValidationIssue(
                    "error",
                    "UNSUPPORTED_HOST_CONTRIBUTION",
                    "Host contribution '${contrib.slotId}' is outside host slots ${hostProfile.availableSlots}."
                )
            }
            if (contrib.requestedProjection.isNotBlank()) {
                hostProj += contrib.requestedProjection
                val projOk = when (contrib.requestedProjection) {
                    "TodaySummaryProjection" -> PluginCapability.PLUGIN_PROJECTION_TODAY_SUMMARY.id in manifest.requestedCapabilities
                    "TimeBlockSummaryProjection" -> PluginCapability.PLUGIN_PROJECTION_TIME_BLOCK_SUMMARY.id in manifest.requestedCapabilities
                    else -> false
                }
                if (!projOk) {
                    extraIssues += PluginValidationIssue(
                        "error",
                        "HOST_DATA_ACCESS_DENIED",
                        "Host projection '${contrib.requestedProjection}' is denied or lacks matching Tier-3 projection capability."
                    )
                }
            }
            if (contrib.requestedCommand.isNotBlank()) {
                hostCmds += contrib.requestedCommand
                val cmdOk = when (contrib.requestedCommand) {
                    "queue_suggestion" -> PluginCapability.PLUGIN_COMMAND_QUEUE_SUGGESTION.id in manifest.requestedCapabilities
                    "open_host_route" -> PluginCapability.PLUGIN_COMMAND_OPEN_HOST_ROUTE.id in manifest.requestedCapabilities
                    else -> false
                }
                if (!cmdOk) {
                    extraIssues += PluginValidationIssue(
                        "error",
                        "HOST_COMMAND_DENIED",
                        "Host command '${contrib.requestedCommand}' is denied or lacks matching Tier-3 broker capability."
                    )
                }
            }
        }

        var totalAssetBytes = 0
        draft.assets.forEach { asset ->
            totalAssetBytes += asset.byteSize
            if (!asset.path.endsWith(".svg", ignoreCase = true)) {
                extraIssues += PluginValidationIssue(
                    "error",
                    "UNSUPPORTED_ASSET_TYPE",
                    "Asset '${asset.path}' is unsupported in Tier ${manifest.tier} builder (static SVG only)."
                )
            }
            if (asset.byteSize > tierQuotas.maxAssetBytes) {
                extraIssues += PluginValidationIssue(
                    "error",
                    "ASSET_TOO_LARGE",
                    "Asset '${asset.path}' (${asset.byteSize} B) exceeds maxAssetBytes=${tierQuotas.maxAssetBytes}."
                )
            }
        }

        val combinedIssues = (pkgReport.issues + extraIssues).distinctBy { "${it.severity}:${it.code}:${it.message}" }
        val errors = combinedIssues.filter { it.severity == "error" }
        val warnings = combinedIssues.filter { it.severity == "warning" }

        val nodeRequiredCaps = document.nodes.mapNotNull { n ->
            val nt = PluginNodeType.fromId(n.type)
            n.capabilityRequired ?: nt?.requiredCapabilityDefault
        }.toMutableSet()
        if (document.nodes.any { it.themeToken != "surface" }) {
            nodeRequiredCaps += PluginCapability.PLUGIN_THEME_TOKENS.id
        }
        val undeclared = nodeRequiredCaps.filter { it !in draft.requestedCapabilities }
        val denied = draft.requestedCapabilities.filter {
            CapabilityRegistry.isExplicitlyDenied(it) || it !in hostProfile.availableCapabilities
        }
        val resolvedCaps = draft.requestedCapabilities.mapNotNull { PluginCapability.fromId(it) }

        val maxDepth = computeMaxHierarchyAndDagDepth(document)
        val pkgBytes = entries.values.sumOf { it.size }
        val estStorageBytes = estimateRuntimeStateBytes(document)
        val a11yErrors = errors.filter { it.code.contains("ACCESSIBILITY") }
        val a11yWarnings = warnings.filter { it.code.contains("ACCESSIBILITY") }
        val a11yPassed = a11yErrors.isEmpty()
        val a11ySummary = when {
            !a11yPassed -> "Blocked (${a11yErrors.size} error): ${a11yErrors.first().message}"
            a11yWarnings.isNotEmpty() -> "Pass with ${a11yWarnings.size} notice(s) (>=48dp targets verified)"
            else -> "Verified: >=48dp interactive targets, outline parity & semantic labels"
        }

        return BuilderCompatibilityReport(
            valid = errors.isEmpty(),
            warnings = warnings,
            blockingErrors = errors,
            requiredCapabilities = resolvedCaps,
            undeclaredCapabilities = undeclared,
            deniedCapabilities = denied,
            hostProjectionsRequested = hostProj.distinct(),
            hostCommandsRequested = hostCmds.distinct(),
            estimatedStorageBytes = estStorageBytes,
            storageQuotaBytes = manifest.storage.quotaBytes,
            estimatedPackageBytes = pkgBytes,
            packageQuotaBytes = tierQuotas.maxPackageBytes,
            assetBytes = totalAssetBytes,
            maxAssetBytes = tierQuotas.maxAssetBytes,
            nodeCount = document.nodes.size,
            maxNodeCount = tierQuotas.maxNodeCount,
            graphDepth = maxDepth,
            maxGraphDepth = tierQuotas.maxGraphDepth,
            accessibilityPassed = a11yPassed,
            accessibilitySummary = a11ySummary,
            previewSupport = "Tier ${manifest.tier} Offline Studio Preview (API v${hostProfile.pluginApiVersion})",
            nativeSupport = "Tier ${manifest.tier} Offline Native (API v${hostProfile.pluginApiVersion} • Slots: ${manifest.targetSlots.joinToString()})"
        )
    }

    fun validateDropPlacement(
        draft: EditorDraftDocument,
        movingNodeId: String?,
        targetNodeId: String?,
        placement: BuilderDropPlacement,
        candidateNode: PluginNodeDef? = null,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): String? {
        val nodes = draft.document.nodes
        val nodeMap = nodes.associateBy { it.nodeId }

        val quotas = hostProfile.quotasForTier(draft.tier)
        if (candidateNode != null) {
            if (nodes.size + 1 > quotas.maxNodeCount) {
                return "Node limit reached (${nodes.size}/${quotas.maxNodeCount} max)."
            }
            val nt = PluginNodeType.fromId(candidateNode.type)
                ?: return "Unknown node type '${candidateNode.type}' rejected."
            val cap = candidateNode.capabilityRequired ?: nt.requiredCapabilityDefault
            if (cap != null && (CapabilityRegistry.isExplicitlyDenied(cap) || cap !in hostProfile.availableCapabilities)) {
                return "Denied or unsupported capability '$cap'."
            }
            if (candidateNode.minTouchTargetDp < 48 && isInteractiveNode(candidateNode)) {
                return "Inaccessible target size (${candidateNode.minTouchTargetDp}dp < 48dp minimum)."
            }
            if (candidateNode.title.isBlank()) {
                return "Missing required block title."
            }
        }

        if (targetNodeId == null) {
            return if (placement == BuilderDropPlacement.INSIDE) {
                "Select a Section Container before placing a block inside."
            } else {
                null
            }
        }

        val target = nodeMap[targetNodeId]
            ?: return "Drop target '$targetNodeId' does not exist (orphaned target rejected)."

        if (movingNodeId != null) {
            if (movingNodeId == targetNodeId) {
                return "Cannot drop block onto itself."
            }
            if (movingNodeId !in nodeMap) {
                return "Moving block '$movingNodeId' not found."
            }
            if (isAncestorOf(nodeMap, movingNodeId, targetNodeId)) {
                return "Cycle blocked: cannot move container inside or relative to its own descendant."
            }
        }

        val proposedParentId = when (placement) {
            BuilderDropPlacement.INSIDE -> {
                if (target.type != PluginNodeType.CONTAINER.id) {
                    return "Invalid parent-child drop: '${target.title}' (${target.type}) is not a Section Container."
                }
                target.nodeId
            }
            BuilderDropPlacement.BEFORE, BuilderDropPlacement.AFTER -> target.parentId
        }

        if (proposedParentId != null) {
            val parentDepth = computeHierarchyDepthOfNode(nodeMap, proposedParentId)
            val subtreeHeight = if (movingNodeId != null) computeSubtreeHeight(nodes, movingNodeId) else 1
            if (parentDepth + subtreeHeight > quotas.maxGraphDepth) {
                return "Graph nesting depth (${parentDepth + subtreeHeight}) exceeds maxGraphDepth=${quotas.maxGraphDepth}."
            }
        }

        return null
    }

    fun insertNodeFromPaletteRelative(
        session: PluginEditorSession,
        item: PluginPaletteItem,
        targetNodeId: String? = null,
        placement: BuilderDropPlacement = BuilderDropPlacement.AFTER,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile(),
        activeRouteId: String? = null
    ): EditorMutationResult {
        val curDraft = syncAuthoritativeDraftModel(session.draft)
        val ordered = curDraft.document.nodes.sortedBy { it.orderIndex }.toMutableList()
        val newId = generateUniqueNodeId("node_${item.nodeType.id}", ordered)
        val needsStarterField = item.nodeType == PluginNodeType.FORM || item.nodeType == PluginNodeType.STATE_WRITE
        val existingTextVar = curDraft.document.variables.firstOrNull { it.type == PluginValueType.TEXT.id }
        val formVarKey = existingTextVar?.key ?: "note"
        val nextVars = if (needsStarterField && curDraft.document.variables.none { it.key == formVarKey }) {
            curDraft.document.variables + PluginVariableDef(
                key = formVarKey,
                label = "Note",
                type = PluginValueType.TEXT.id,
                maxLength = 280
            )
        } else {
            curDraft.document.variables
        }
        val starterFields = if (needsStarterField) {
            listOf(
                PluginFieldDef(
                    fieldId = "field_$newId",
                    label = existingTextVar?.label ?: "Note",
                    targetVariable = formVarKey,
                    valueType = PluginValueType.TEXT.id,
                    required = false,
                    maxLength = existingTextVar?.maxLength ?: 280,
                    placeholder = "Write an offline note (up to 280 chars)",
                    accessibilityHint = "Optional short note up to 280 Unicode characters"
                )
            )
        } else {
            emptyList()
        }
        val rawTargetNodeObj = targetNodeId?.let { tid -> ordered.firstOrNull { it.nodeId == tid } }
        val defaultRouteId = curDraft.document.routes.firstOrNull()?.routeId ?: "main"
        val targetNodeObj = if (
            !activeRouteId.isNullOrBlank() &&
            rawTargetNodeObj != null &&
            rawTargetNodeObj.routeId.ifBlank { defaultRouteId } != activeRouteId
        ) {
            null
        } else {
            rawTargetNodeObj
        }
        val effectiveTargetId = targetNodeObj?.nodeId
        val resolvedRouteId = activeRouteId?.takeIf { it.isNotBlank() }
            ?: targetNodeObj?.routeId?.takeIf { it.isNotBlank() }
            ?: defaultRouteId
        val defaultVar = when (item.nodeType) {
            PluginNodeType.VARIABLE_SET, PluginNodeType.CONFIRMATION -> nextVars.firstOrNull()?.key
            PluginNodeType.SEARCH_BAR -> "search_query"
            else -> null
        }
        val defaultTargetRouteId = if (item.nodeType == PluginNodeType.NAVIGATE_ROUTE) {
            curDraft.document.routes.firstOrNull { it.routeId != resolvedRouteId }?.routeId ?: resolvedRouteId
        } else {
            null
        }
        val newNode = PluginNodeDef(
            nodeId = newId,
            type = item.nodeType.id,
            title = item.defaultTitle,
            body = item.defaultBody,
            orderIndex = ordered.size,
            actionLabel = item.defaultActionLabel,
            capabilityRequired = item.capabilityRequired,
            recordCollection = item.defaultCollection,
            targetVariable = defaultVar,
            fields = starterFields,
            requiresConfirmation = item.nodeType in setOf(PluginNodeType.DELETE_RECORD, PluginNodeType.CONFIRMATION),
            confirmationPrompt = if (item.nodeType == PluginNodeType.DELETE_RECORD) {
                "Delete this item from plugin storage? This cannot be undone."
            } else if (item.nodeType == PluginNodeType.CONFIRMATION) {
                "Proceed with this step?"
            } else {
                ""
            },
            accessibilityLabel = item.defaultTitle,
            minTouchTargetDp = 48,
            routeId = resolvedRouteId,
            targetRouteId = defaultTargetRouteId,
            timerMinutes = 5,
            debounceMs = 300,
            autoPause = true,
            includeBacklinks = true,
            excludeArchived = true,
            allowDanglingCreation = true
        )

        val rejection = validateDropPlacement(
            draft = curDraft,
            movingNodeId = null,
            targetNodeId = effectiveTargetId,
            placement = placement,
            candidateNode = newNode,
            hostProfile = hostProfile
        )
        if (rejection != null) {
            return EditorMutationResult(accepted = false, session = session, rejectionReason = rejection)
        }

        val targetIdx = effectiveTargetId?.let { tid -> ordered.indexOfFirst { it.nodeId == tid } } ?: -1
        val assignedParent = when {
            effectiveTargetId == null -> null
            placement == BuilderDropPlacement.INSIDE -> effectiveTargetId
            else -> ordered.getOrNull(targetIdx)?.parentId
        }
        val placedNode = newNode.copy(parentId = assignedParent)

        when {
            targetIdx < 0 -> ordered.add(placedNode)
            placement == BuilderDropPlacement.BEFORE -> ordered.add(targetIdx, placedNode)
            placement == BuilderDropPlacement.AFTER -> ordered.add(targetIdx + 1, placedNode)
            placement == BuilderDropPlacement.INSIDE -> {
                val afterSubtree = findEndIndexOfSubtree(ordered, targetIdx)
                ordered.add(afterSubtree, placedNode)
            }
        }

        val nextDraft = syncAuthoritativeDraftModel(
            curDraft.copy(
                document = curDraft.document.copy(
                    variables = nextVars,
                    nodes = reindexNodes(ordered)
                )
            )
        )
        val nextSession = PluginVisualEditorEngine.applyDraftChange(
            session.copy(selectedNodeId = placedNode.nodeId),
            nextDraft
        )
        return EditorMutationResult(
            accepted = true,
            session = nextSession,
            noticeMessage = "Added ${placedNode.title}"
        )
    }

    fun moveNodeRelative(
        session: PluginEditorSession,
        nodeId: String,
        targetNodeId: String,
        placement: BuilderDropPlacement,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): EditorMutationResult {
        val curDraft = syncAuthoritativeDraftModel(session.draft)
        val rejection = validateDropPlacement(
            draft = curDraft,
            movingNodeId = nodeId,
            targetNodeId = targetNodeId,
            placement = placement,
            candidateNode = null,
            hostProfile = hostProfile
        )
        if (rejection != null) {
            return EditorMutationResult(accepted = false, session = session, rejectionReason = rejection)
        }

        val ordered = curDraft.document.nodes.sortedBy { it.orderIndex }.toMutableList()
        val movingIdx = ordered.indexOfFirst { it.nodeId == nodeId }
        if (movingIdx < 0) {
            return EditorMutationResult(accepted = false, session = session, rejectionReason = "Block '$nodeId' not found.")
        }

        val descendantSet = collectDescendantIds(ordered, nodeId) + nodeId
        val subtree = ordered.filter { it.nodeId in descendantSet }
        val remaining = ordered.filterNot { it.nodeId in descendantSet }.toMutableList()

        val targetInRemaining = remaining.indexOfFirst { it.nodeId == targetNodeId }
        if (targetInRemaining < 0) {
            return EditorMutationResult(
                accepted = false,
                session = session,
                rejectionReason = "Cycle blocked: cannot move container onto its own child."
            )
        }

        val newParent = when (placement) {
            BuilderDropPlacement.INSIDE -> targetNodeId
            BuilderDropPlacement.BEFORE, BuilderDropPlacement.AFTER -> remaining[targetInRemaining].parentId
        }
        val updatedSubtree = subtree.map { n ->
            if (n.nodeId == nodeId) n.copy(parentId = newParent) else n
        }

        val insertIdx = when (placement) {
            BuilderDropPlacement.BEFORE -> targetInRemaining
            BuilderDropPlacement.AFTER -> findEndIndexOfSubtree(remaining, targetInRemaining)
            BuilderDropPlacement.INSIDE -> findEndIndexOfSubtree(remaining, targetInRemaining)
        }
        remaining.addAll(insertIdx.coerceIn(0, remaining.size), updatedSubtree)

        val nextDraft = syncAuthoritativeDraftModel(
            curDraft.copy(document = curDraft.document.copy(nodes = reindexNodes(remaining)))
        )
        val nextSession = PluginVisualEditorEngine.applyDraftChange(session, nextDraft)
        return EditorMutationResult(
            accepted = true,
            session = nextSession,
            noticeMessage = "Moved '${subtree.first().title}'"
        )
    }

    fun canPerformOutlineOp(
        draft: EditorDraftDocument,
        nodeId: String?,
        op: BuilderOutlineOp,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): BuilderOperationAvailability {
        val nodes = draft.document.nodes.sortedBy { it.orderIndex }
        val node = nodeId?.let { id -> nodes.firstOrNull { it.nodeId == id } }
        if (node == null) {
            return BuilderOperationAvailability(op, false, "Select a block first.")
        }
        val quotas = hostProfile.quotasForTier(draft.tier)
        val siblings = nodes.filter { it.parentId == node.parentId }
        val sibIdx = siblings.indexOfFirst { it.nodeId == node.nodeId }
        val nodeMap = nodes.associateBy { it.nodeId }

        return when (op) {
            BuilderOutlineOp.SELECT -> BuilderOperationAvailability(op, true)
            BuilderOutlineOp.MOVE_UP -> {
                if (sibIdx > 0) BuilderOperationAvailability(op, true)
                else BuilderOperationAvailability(op, false, "Already first block in this level.")
            }
            BuilderOutlineOp.MOVE_DOWN -> {
                if (sibIdx in 0 until siblings.lastIndex) BuilderOperationAvailability(op, true)
                else BuilderOperationAvailability(op, false, "Already last block in this level.")
            }
            BuilderOutlineOp.ADD_CHILD -> {
                if (node.type != PluginNodeType.CONTAINER.id) {
                    BuilderOperationAvailability(op, false, "Only Section Containers can host child blocks.")
                } else if (nodes.size + 1 > quotas.maxNodeCount) {
                    BuilderOperationAvailability(op, false, "Max node quota (${quotas.maxNodeCount}) reached.")
                } else {
                    val d = computeHierarchyDepthOfNode(nodeMap, node.nodeId) + 1
                    if (d > quotas.maxGraphDepth) {
                        BuilderOperationAvailability(op, false, "Max hierarchy depth (${quotas.maxGraphDepth}) reached.")
                    } else {
                        BuilderOperationAvailability(op, true)
                    }
                }
            }
            BuilderOutlineOp.INDENT -> {
                val prevContainer = siblings.take(sibIdx.coerceAtLeast(0))
                    .lastOrNull { it.type == PluginNodeType.CONTAINER.id }
                if (prevContainer == null) {
                    BuilderOperationAvailability(op, false, "No preceding Section Container at this level.")
                } else {
                    val d = computeHierarchyDepthOfNode(nodeMap, prevContainer.nodeId) + computeSubtreeHeight(nodes, node.nodeId)
                    if (d > quotas.maxGraphDepth) {
                        BuilderOperationAvailability(op, false, "Exceeds maxGraphDepth=${quotas.maxGraphDepth}.")
                    } else {
                        BuilderOperationAvailability(op, true)
                    }
                }
            }
            BuilderOutlineOp.OUTDENT -> {
                if (node.parentId.isNullOrBlank()) {
                    BuilderOperationAvailability(op, false, "Already at root outline level.")
                } else {
                    BuilderOperationAvailability(op, true)
                }
            }
            BuilderOutlineOp.DUPLICATE -> {
                val subtreeSize = collectDescendantIds(nodes, node.nodeId).size + 1
                if (nodes.size + subtreeSize > quotas.maxNodeCount) {
                    BuilderOperationAvailability(op, false, "Duplicating exceeds maxNodeCount (${quotas.maxNodeCount}).")
                } else {
                    BuilderOperationAvailability(op, true)
                }
            }
            BuilderOutlineOp.WRAP_IN_CONTAINER -> {
                if (nodes.size + 1 > quotas.maxNodeCount) {
                    BuilderOperationAvailability(op, false, "Wrapping exceeds maxNodeCount (${quotas.maxNodeCount}).")
                } else {
                    val curDepth = computeHierarchyDepthOfNode(nodeMap, node.nodeId) + computeSubtreeHeight(nodes, node.nodeId)
                    if (curDepth > quotas.maxGraphDepth) {
                        BuilderOperationAvailability(op, false, "Wrapping exceeds maxGraphDepth=${quotas.maxGraphDepth}.")
                    } else {
                        BuilderOperationAvailability(op, true)
                    }
                }
            }
            BuilderOutlineOp.EXTRACT_COMPONENT, BuilderOutlineOp.DELETE -> BuilderOperationAvailability(op, true)
        }
    }

    fun moveSiblingByStep(
        session: PluginEditorSession,
        nodeId: String,
        delta: Int
    ): EditorMutationResult {
        val nodes = session.draft.document.nodes.sortedBy { it.orderIndex }
        val node = nodes.firstOrNull { it.nodeId == nodeId }
            ?: return EditorMutationResult(false, session, "Block '$nodeId' not found.")
        val siblings = nodes.filter { it.parentId == node.parentId }
        val sibIdx = siblings.indexOfFirst { it.nodeId == nodeId }
        val targetSibIdx = sibIdx + delta
        if (targetSibIdx !in siblings.indices) {
            return EditorMutationResult(false, session, if (delta < 0) "Already first block in this level." else "Already last block in this level.")
        }
        val targetSib = siblings[targetSibIdx]
        val placement = if (delta < 0) BuilderDropPlacement.BEFORE else BuilderDropPlacement.AFTER
        return moveNodeRelative(session, nodeId, targetSib.nodeId, placement)
    }

    fun indentNode(
        session: PluginEditorSession,
        nodeId: String,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): EditorMutationResult {
        val avail = canPerformOutlineOp(session.draft, nodeId, BuilderOutlineOp.INDENT, hostProfile)
        if (!avail.enabled) {
            return EditorMutationResult(false, session, avail.disabledReason)
        }
        val nodes = session.draft.document.nodes.sortedBy { it.orderIndex }
        val node = nodes.firstOrNull { it.nodeId == nodeId }
            ?: return EditorMutationResult(false, session, "Block '$nodeId' not found.")
        val siblings = nodes.filter { it.parentId == node.parentId }
        val sibIdx = siblings.indexOfFirst { it.nodeId == nodeId }
        if (sibIdx <= 0) {
            return EditorMutationResult(false, session, "No preceding container block found to indent into.")
        }
        val targetContainer = siblings.take(sibIdx).lastOrNull { it.type == PluginNodeType.CONTAINER.id }
            ?: return EditorMutationResult(false, session, "No preceding container block found to indent into.")
        return moveNodeRelative(session, nodeId, targetContainer.nodeId, BuilderDropPlacement.INSIDE, hostProfile)
    }

    fun outdentNode(
        session: PluginEditorSession,
        nodeId: String,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): EditorMutationResult {
        val avail = canPerformOutlineOp(session.draft, nodeId, BuilderOutlineOp.OUTDENT, hostProfile)
        if (!avail.enabled) {
            return EditorMutationResult(false, session, avail.disabledReason)
        }
        val nodes = session.draft.document.nodes.sortedBy { it.orderIndex }
        val node = nodes.firstOrNull { it.nodeId == nodeId }
            ?: return EditorMutationResult(false, session, "Block '$nodeId' not found.")
        val parentId = node.parentId ?: return EditorMutationResult(false, session, "Already at root level.")
        return moveNodeRelative(session, nodeId, parentId, BuilderDropPlacement.AFTER, hostProfile)
    }

    fun wrapInContainer(
        session: PluginEditorSession,
        nodeId: String,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): EditorMutationResult {
        val avail = canPerformOutlineOp(session.draft, nodeId, BuilderOutlineOp.WRAP_IN_CONTAINER, hostProfile)
        if (!avail.enabled) {
            return EditorMutationResult(false, session, avail.disabledReason)
        }
        val ordered = session.draft.document.nodes.sortedBy { it.orderIndex }.toMutableList()
        val idx = ordered.indexOfFirst { it.nodeId == nodeId }
        if (idx < 0) return EditorMutationResult(false, session, "Block '$nodeId' not found.")

        val target = ordered[idx]
        val containerId = generateUniqueNodeId("container", ordered)
        val container = PluginNodeDef(
            nodeId = containerId,
            type = PluginNodeType.CONTAINER.id,
            title = "${target.title.take(24)} Section",
            body = "Grouped offline section",
            orderIndex = target.orderIndex,
            themeToken = "surfaceVariant",
            accessibilityLabel = "${target.title} container",
            parentId = target.parentId
        )
        ordered[idx] = target.copy(parentId = containerId)
        ordered.add(idx, container)

        val nextDraft = syncAuthoritativeDraftModel(
            session.draft.copy(document = session.draft.document.copy(nodes = reindexNodes(ordered)))
        )
        return EditorMutationResult(
            accepted = true,
            session = PluginVisualEditorEngine.applyDraftChange(session.copy(selectedNodeId = containerId), nextDraft),
            noticeMessage = "Wrapped inside $containerId"
        )
    }

    fun extractComponent(session: PluginEditorSession, nodeId: String): EditorMutationResult {
        val node = session.draft.document.nodes.firstOrNull { it.nodeId == nodeId }
            ?: return EditorMutationResult(false, session, "Select a valid block first.")
        val compId = "cmp_${node.nodeId}_${session.draft.components.size + 1}"
        val props = linkedMapOf(
            "title" to node.title,
            "body" to node.body,
            "themeToken" to node.themeToken,
            "actionLabel" to node.actionLabel
        )
        node.recordCollection?.let { props["recordCollection"] = it }
        node.targetVariable?.let { props["targetVariable"] = it }

        val comp = BuilderComponentDef(
            componentId = compId,
            name = "${node.title.ifBlank { node.nodeId }} Preset",
            sourceNodeType = node.type,
            properties = props,
            createdAtEpochMs = session.draft.updatedAtEpochMs
        )
        val nextDraft = syncAuthoritativeDraftModel(
            session.draft.copy(components = session.draft.components + comp)
        )
        return EditorMutationResult(
            accepted = true,
            session = PluginVisualEditorEngine.applyDraftChange(session, nextDraft),
            noticeMessage = "Extracted reusable component '${comp.name}'"
        )
    }

    fun duplicateNodeWithUniqueIds(
        session: PluginEditorSession,
        nodeId: String,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): EditorMutationResult {
        val avail = canPerformOutlineOp(session.draft, nodeId, BuilderOutlineOp.DUPLICATE, hostProfile)
        if (!avail.enabled) {
            return EditorMutationResult(false, session, avail.disabledReason)
        }
        val ordered = session.draft.document.nodes.sortedBy { it.orderIndex }.toMutableList()
        val idx = ordered.indexOfFirst { it.nodeId == nodeId }
        if (idx < 0) return EditorMutationResult(false, session, "Block '$nodeId' not found.")

        val subtreeIds = (listOf(nodeId) + collectDescendantIds(ordered, nodeId)).toSet()
        val subtreeNodes = ordered.filter { it.nodeId in subtreeIds }

        val idRemap = linkedMapOf<String, String>()
        val existingIdsSoFar = ordered.toMutableList()
        subtreeNodes.forEach { n ->
            val freshId = generateUniqueNodeId("${n.nodeId}_copy", existingIdsSoFar)
            idRemap[n.nodeId] = freshId
            existingIdsSoFar += n.copy(nodeId = freshId)
        }

        val clonedNodes = subtreeNodes.map { src ->
            val clonedId = idRemap[src.nodeId] ?: generateUniqueNodeId("${src.nodeId}_copy", existingIdsSoFar)
            val clonedParent = if (src.nodeId == nodeId) {
                src.parentId
            } else {
                src.parentId?.let { idRemap[it] ?: it }
            }
            val clonedTitle = if (src.nodeId == nodeId && !src.title.endsWith(" (Copy)")) {
                "${src.title} (Copy)"
            } else {
                src.title
            }
            val remappedFields = src.fields.mapIndexed { fIdx, f ->
                f.copy(fieldId = "${f.fieldId}_c${idRemap.size}_$fIdx")
            }
            src.copy(
                nodeId = clonedId,
                title = clonedTitle,
                parentId = clonedParent,
                fields = remappedFields
            )
        }

        val clonedEdges = session.draft.document.connections.mapNotNull { edge ->
            val newFrom = idRemap[edge.fromNodeId]
            val newTo = idRemap[edge.toNodeId]
            if (newFrom != null && newTo != null) {
                edge.copy(
                    edgeId = "${edge.edgeId}_copy_${session.draft.document.connections.size + 1}",
                    fromNodeId = newFrom,
                    toNodeId = newTo
                )
            } else {
                null
            }
        }

        val insertAfterIdx = findEndIndexOfSubtree(ordered, idx)
        ordered.addAll(insertAfterIdx, clonedNodes)

        val nextDraft = syncAuthoritativeDraftModel(
            session.draft.copy(
                document = session.draft.document.copy(
                    nodes = reindexNodes(ordered),
                    connections = session.draft.document.connections + clonedEdges
                )
            )
        )
        val rootCopyId = idRemap[nodeId] ?: nodeId
        return EditorMutationResult(
            accepted = true,
            session = PluginVisualEditorEngine.applyDraftChange(session.copy(selectedNodeId = rootCopyId), nextDraft),
            noticeMessage = "Duplicated '${subtreeNodes.first().title}' with ${clonedNodes.size} block(s)"
        )
    }

    fun analyzeDeleteImpact(draft: EditorDraftDocument, nodeId: String): DeleteImpactReport {
        val nodes = draft.document.nodes
        val target = nodes.firstOrNull { it.nodeId == nodeId }
        val children = nodes.filter { it.parentId == nodeId }.map { it.nodeId }
        val edges = draft.document.connections.filter { it.fromNodeId == nodeId || it.toNodeId == nodeId }.map { it.edgeId }
        val comps = draft.components.filter { it.sourceNodeType == target?.type && it.properties["title"] == target.title }.map { it.name }

        val warnings = mutableListOf<String>()
        if (children.isNotEmpty()) {
            warnings += "${children.size} nested child block(s) will be lifted to parent level."
        }
        if (edges.isNotEmpty()) {
            warnings += "${edges.size} workflow connection(s) referencing '${target?.title ?: nodeId}' will be removed."
        }
        if (comps.isNotEmpty()) {
            warnings += "Extracted preset reference(s): ${comps.joinToString()}."
        }
        return DeleteImpactReport(
            nodeId = nodeId,
            nodeTitle = target?.title ?: nodeId,
            childIds = children,
            edgeIds = edges,
            referencingComponents = comps,
            warnings = warnings
        )
    }

    fun deleteNodeSafely(session: PluginEditorSession, nodeId: String): EditorMutationResult {
        val ordered = session.draft.document.nodes.sortedBy { it.orderIndex }
        val target = ordered.firstOrNull { it.nodeId == nodeId }
            ?: return EditorMutationResult(false, session, "Block '$nodeId' not found.")
        val promotedParent = target.parentId
        val remainingNodes = ordered
            .filterNot { it.nodeId == nodeId }
            .map { n -> if (n.parentId == nodeId) n.copy(parentId = promotedParent) else n }
        val remainingEdges = session.draft.document.connections
            .filterNot { it.fromNodeId == nodeId || it.toNodeId == nodeId }
        val nextSelected = if (session.selectedNodeId == nodeId) remainingNodes.firstOrNull()?.nodeId else session.selectedNodeId

        val nextDraft = syncAuthoritativeDraftModel(
            session.draft.copy(
                document = session.draft.document.copy(
                    nodes = reindexNodes(remainingNodes),
                    connections = remainingEdges
                )
            )
        )
        return EditorMutationResult(
            accepted = true,
            session = PluginVisualEditorEngine.applyDraftChange(session.copy(selectedNodeId = nextSelected), nextDraft),
            noticeMessage = "Deleted '${target.title}'"
        )
    }

    fun connectNodesValidated(
        session: PluginEditorSession,
        fromNodeId: String,
        toNodeId: String,
        dataType: String,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): EditorMutationResult {
        val doc = session.draft.document
        if (fromNodeId == toNodeId) {
            return EditorMutationResult(false, session, "Self-loop rejected: source and destination cannot be identical.")
        }
        val fromNode = doc.nodes.firstOrNull { it.nodeId == fromNodeId }
            ?: return EditorMutationResult(false, session, "Source block '$fromNodeId' missing.")
        val toNode = doc.nodes.firstOrNull { it.nodeId == toNodeId }
            ?: return EditorMutationResult(false, session, "Destination block '$toNodeId' missing.")
        val quotas = hostProfile.quotasForTier(session.draft.tier)
        if (doc.connections.size + 1 > quotas.maxEdgeCount) {
            return EditorMutationResult(false, session, "Max edge quota (${quotas.maxEdgeCount}) exceeded.")
        }
        val dstVar = toNode.targetVariable?.let { key -> doc.variables.firstOrNull { it.key == key } }
        if (dstVar != null && dstVar.type != dataType) {
            return EditorMutationResult(
                false,
                session,
                "Port type mismatch: '${toNode.title}' expects '${dstVar.type}', not '$dataType'."
            )
        }
        val edgeId = "edge_${fromNode.nodeId}_to_${toNode.nodeId}_${doc.connections.size + 1}"
        val nextEdge = PluginConnectionDef(
            edgeId = edgeId,
            fromNodeId = fromNodeId,
            toNodeId = toNodeId,
            dataType = dataType
        )
        val candidateDoc = doc.copy(connections = doc.connections + nextEdge)
        val issues = mutableListOf<PluginValidationIssue>()
        PluginPackageValidator.validateDocumentGraph(
            manifest = PluginVisualEditorEngine.compileDraftToManifestAndDoc(session.draft).first,
            document = candidateDoc,
            hostProfile = hostProfile,
            issues = issues
        )
        val cycleOrDepth = issues.firstOrNull {
            it.severity == "error" && it.code in setOf("GRAPH_CYCLE_PROHIBITED", "GRAPH_DEPTH_EXCEEDED", "SELF_LOOP", "PORT_TYPE_MISMATCH")
        }
        if (cycleOrDepth != null) {
            return EditorMutationResult(false, session, cycleOrDepth.message)
        }
        val nextDraft = syncAuthoritativeDraftModel(session.draft.copy(document = candidateDoc))
        return EditorMutationResult(
            accepted = true,
            session = PluginVisualEditorEngine.applyDraftChange(session, nextDraft),
            noticeMessage = "Connected '${fromNode.title}' -> '${toNode.title}'"
        )
    }

    fun buildPropertySpecsForNode(
        draft: EditorDraftDocument,
        node: PluginNodeDef,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): List<BuilderPropertySpec> {
        val vars = draft.document.variables.map { it.key }
        val interactive = isInteractiveNode(node)
        val specs = mutableListOf<BuilderPropertySpec>()

        specs += BuilderPropertySpec(
            key = "title",
            label = "Block Title",
            currentValue = node.title,
            defaultValue = PluginNodeType.fromId(node.type)?.label ?: "Block",
            kind = BuilderPropertyFieldKind.TEXT,
            allowedValuesOrRange = "1..120 chars (required)",
            required = true,
            accessibilityMeaning = "Primary heading read aloud first by TalkBack.",
            capabilityImpact = "None (display label)",
            validationError = if (node.title.isBlank()) "Title is required." else null
        )

        specs += BuilderPropertySpec(
            key = "body",
            label = "Body / Guidance Copy",
            currentValue = node.body,
            defaultValue = "",
            kind = BuilderPropertyFieldKind.MULTILINE,
            allowedValuesOrRange = "0..${hostProfile.quotas.maxPayloadStringChars} chars (no URLs or clinical claims)",
            required = false,
            accessibilityMeaning = "Supporting explanation read below heading.",
            capabilityImpact = "None (local copy only)",
            validationError = PluginCryptoAndPath.hasForbiddenScriptOrNetworkContent(node.body)?.let {
                "Contains forbidden content pattern ($it)."
            }
        )

        specs += BuilderPropertySpec(
            key = "themeToken",
            label = "Theme Surface Token",
            currentValue = node.themeToken,
            defaultValue = "surface",
            kind = BuilderPropertyFieldKind.ENUM_CHIPS,
            allowedValuesOrRange = PluginThemeTokenRegistry.allowedTokens.joinToString(", "),
            allowedValues = PluginThemeTokenRegistry.allowedTokens,
            required = true,
            accessibilityMeaning = "Uses Material 3 semantic color pairs preserving dark/light contrast.",
            capabilityImpact = if (node.themeToken == "surface") "None" else "Adds plugin.themeTokens capability",
            validationError = if (node.themeToken !in hostProfile.allowedThemeTokens) "Unsupported theme token '${node.themeToken}'." else null
        )

        specs += BuilderPropertySpec(
            key = "accessibilityLabel",
            label = "Accessibility Description",
            currentValue = node.accessibilityLabel,
            defaultValue = node.title,
            kind = BuilderPropertyFieldKind.TEXT,
            allowedValuesOrRange = "Concise TalkBack summary (recommended >= 3 chars)",
            required = false,
            accessibilityMeaning = "Overrides default spoken container label for screen readers.",
            capabilityImpact = "None",
            validationError = null
        )

        if (interactive) {
            specs += BuilderPropertySpec(
                key = "minTouchTargetDp",
                label = "Interactive Touch Target (dp)",
                currentValue = node.minTouchTargetDp.toString(),
                defaultValue = "48",
                kind = BuilderPropertyFieldKind.INT_STEPPER,
                allowedValuesOrRange = "48..96 dp (WCAG/Android >= 48dp minimum)",
                intRange = 32..96,
                required = true,
                accessibilityMeaning = "Minimum interactive tap hitbox size on phone screens.",
                capabilityImpact = "None",
                validationError = if (node.minTouchTargetDp < 48) "Must be >= 48dp (${node.minTouchTargetDp}dp fails accessibility check)." else null
            )

            if (node.type in setOf(
                    PluginNodeType.FORM.id,
                    PluginNodeType.STATE_WRITE.id,
                    PluginNodeType.DELETE_RECORD.id,
                    PluginNodeType.CONFIRMATION.id,
                    PluginNodeType.VARIABLE_SET.id,
                    PluginNodeType.NAVIGATE_ROUTE.id,
                    PluginNodeType.SEARCH_BAR.id,
                    PluginNodeType.TIMER_COUNTDOWN.id,
                    PluginNodeType.DISTILL_NOTE.id,
                    PluginNodeType.WIKILINK_INDEX.id
                )
            ) {
                specs += BuilderPropertySpec(
                    key = "actionLabel",
                    label = "Action Button Label",
                    currentValue = node.actionLabel,
                    defaultValue = when (node.type) {
                        PluginNodeType.FORM.id -> "Save Entry"
                        PluginNodeType.DELETE_RECORD.id -> "Delete Record"
                        PluginNodeType.CONFIRMATION.id -> "Confirm"
                        PluginNodeType.NAVIGATE_ROUTE.id -> "Open Screen"
                        PluginNodeType.TIMER_COUNTDOWN.id -> "Start Timer"
                        PluginNodeType.DISTILL_NOTE.id -> "Distill Note"
                        else -> "Apply"
                    },
                    kind = BuilderPropertyFieldKind.TEXT,
                    allowedValuesOrRange = "1..48 chars (required for action buttons)",
                    required = node.type in setOf(PluginNodeType.FORM.id, PluginNodeType.DELETE_RECORD.id, PluginNodeType.CONFIRMATION.id),
                    accessibilityMeaning = "Button label announced as clickable action.",
                    capabilityImpact = "Uses node's required capability (${node.capabilityRequired ?: "default"}).",
                    validationError = if (node.type in setOf(PluginNodeType.FORM.id, PluginNodeType.DELETE_RECORD.id, PluginNodeType.CONFIRMATION.id) && node.actionLabel.isBlank()) {
                        "Action label is required."
                    } else null
                )
            }
        }

        if (draft.tier >= 2 || draft.document.routes.size > 1) {
            val routeOptions = draft.document.routes.map { it.routeId }.ifEmpty { listOf("main") }
            specs += BuilderPropertySpec(
                key = "routeId",
                label = "Host Screen Route",
                currentValue = node.routeId,
                defaultValue = routeOptions.first(),
                kind = BuilderPropertyFieldKind.ENUM_CHIPS,
                allowedValuesOrRange = routeOptions.joinToString(", "),
                allowedValues = routeOptions,
                required = true,
                accessibilityMeaning = "Assigns which Tier-2 sub-screen renders this block inside approved.plugin.detail.",
                capabilityImpact = "Tier-2 multi-screen local router",
                validationError = if (draft.document.routes.isNotEmpty() && node.routeId !in routeOptions) "Unknown route '${node.routeId}'." else null
            )
        }

        if (node.type == PluginNodeType.NAVIGATE_ROUTE.id) {
            val routeOptions = draft.document.routes.map { it.routeId }
            specs += BuilderPropertySpec(
                key = "targetRouteId",
                label = "Target Route ID",
                currentValue = node.targetRouteId.orEmpty(),
                defaultValue = routeOptions.firstOrNull().orEmpty(),
                kind = if (routeOptions.isNotEmpty()) BuilderPropertyFieldKind.ENUM_CHIPS else BuilderPropertyFieldKind.TEXT,
                allowedValuesOrRange = if (routeOptions.isNotEmpty()) routeOptions.joinToString(", ") else "Route slug inside document.routes",
                allowedValues = routeOptions,
                required = true,
                accessibilityMeaning = "Opens the destination sub-screen inside the plugin backstack.",
                capabilityImpact = "Requires plugin.localComputation",
                validationError = if (node.targetRouteId.isNullOrBlank()) "targetRouteId is required." else null
            )
            specs += BuilderPropertySpec(
                key = "targetRouteArgs",
                label = "Route Parameters (key=value, ...)",
                currentValue = node.targetRouteArgs.entries.joinToString(", ") { "${it.key}=${it.value}" },
                defaultValue = "",
                kind = BuilderPropertyFieldKind.TEXT,
                allowedValuesOrRange = "Optional comma-separated key=value pairs",
                required = false,
                accessibilityMeaning = "Passes typed route arguments into destination sub-screen.",
                capabilityImpact = "None",
                validationError = null
            )
        }

        if (node.type == PluginNodeType.TIMER_COUNTDOWN.id) {
            specs += BuilderPropertySpec(
                key = "timerMinutes",
                label = "Bounded UI Countdown (Minutes)",
                currentValue = node.timerMinutes.toString(),
                defaultValue = "5",
                kind = BuilderPropertyFieldKind.INT_STEPPER,
                allowedValuesOrRange = "1..30 min (in-memory UI countdown only — zero alarms/notifications)",
                intRange = 1..30,
                required = true,
                accessibilityMeaning = "Runs a calm in-memory countdown with zero background alarms.",
                capabilityImpact = "Requires plugin.localComputation",
                validationError = if (node.timerMinutes !in 1..30) "Timer must be within 1..30 minutes." else null
            )
            specs += BuilderPropertySpec(
                key = "autoPause",
                label = "Auto-Pause on Screen Switch",
                currentValue = node.autoPause.toString(),
                defaultValue = "true",
                kind = BuilderPropertyFieldKind.BOOLEAN,
                allowedValuesOrRange = "true / false",
                required = false,
                accessibilityMeaning = "Pauses timer when navigating away from sub-screen.",
                capabilityImpact = "None",
                validationError = null
            )
            specs += BuilderPropertySpec(
                key = "soundHook",
                label = "Completion Sound Hook",
                currentValue = node.soundHook ?: "calm_bell",
                defaultValue = "calm_bell",
                kind = BuilderPropertyFieldKind.ENUM_CHIPS,
                allowedValuesOrRange = "none, calm_bell, soft_chime, gentle_gong",
                allowedValues = listOf("none", "calm_bell", "soft_chime", "gentle_gong"),
                required = false,
                accessibilityMeaning = "Plays host-mediated non-alarm audio on completion.",
                capabilityImpact = "Host audio feedback",
                validationError = null
            )
        }

        if (node.type == PluginNodeType.SEARCH_BAR.id) {
            specs += BuilderPropertySpec(
                key = "targetVariable",
                label = "Search Query Variable",
                currentValue = node.targetVariable ?: "search_query",
                defaultValue = "search_query",
                kind = BuilderPropertyFieldKind.VARIABLE_PICKER,
                allowedValuesOrRange = if (vars.isEmpty()) "Declare variable or use search_query" else vars.joinToString(", "),
                allowedValues = if ("search_query" in vars) vars else (listOf("search_query") + vars),
                required = false,
                accessibilityMeaning = "Stores the active query text locally.",
                capabilityImpact = "Requires plugin.localComputation",
                validationError = null
            )
            specs += BuilderPropertySpec(
                key = "debounceMs",
                label = "Search Debounce (ms)",
                currentValue = node.debounceMs.toString(),
                defaultValue = "300",
                kind = BuilderPropertyFieldKind.INT_STEPPER,
                allowedValuesOrRange = "100..1000 ms debounce window",
                intRange = 100..1000,
                required = false,
                accessibilityMeaning = "Delays search execution until typing pauses.",
                capabilityImpact = "None",
                validationError = if (node.debounceMs !in 50..2000) "Debounce should be 100..1000ms." else null
            )
        }

        if (node.type == PluginNodeType.DISTILL_NOTE.id) {
            specs += BuilderPropertySpec(
                key = "sourceNodeId",
                label = "Source Input Block ID",
                currentValue = node.sourceNodeId.orEmpty(),
                defaultValue = "",
                kind = BuilderPropertyFieldKind.TEXT,
                allowedValuesOrRange = "Block ID of text source (e.g. form body)",
                required = false,
                accessibilityMeaning = "Source text extracted via 9 deterministic non-AI steps.",
                capabilityImpact = "Requires plugin.localComputation",
                validationError = null
            )
        }

        if (node.type == PluginNodeType.WIKILINK_INDEX.id) {
            specs += BuilderPropertySpec(
                key = "includeBacklinks",
                label = "Include Reverse Backlinks",
                currentValue = node.includeBacklinks.toString(),
                defaultValue = "true",
                kind = BuilderPropertyFieldKind.BOOLEAN,
                allowedValuesOrRange = "true / false",
                required = false,
                accessibilityMeaning = "Displays incoming links referencing each note.",
                capabilityImpact = "None",
                validationError = null
            )
            specs += BuilderPropertySpec(
                key = "excludeArchived",
                label = "Exclude Archived Notes",
                currentValue = node.excludeArchived.toString(),
                defaultValue = "true",
                kind = BuilderPropertyFieldKind.BOOLEAN,
                allowedValuesOrRange = "true / false",
                required = false,
                accessibilityMeaning = "Filters out archived notes from backlink index.",
                capabilityImpact = "None",
                validationError = null
            )
            specs += BuilderPropertySpec(
                key = "allowDanglingCreation",
                label = "Allow Creating Stub Notes",
                currentValue = node.allowDanglingCreation.toString(),
                defaultValue = "true",
                kind = BuilderPropertyFieldKind.BOOLEAN,
                allowedValuesOrRange = "true / false",
                required = false,
                accessibilityMeaning = "Tapping unresolved [[Links]] creates placeholder note.",
                capabilityImpact = "Requires capability: plugin.storage",
                validationError = null
            )
        }

        if (node.type in setOf(PluginNodeType.FORM.id, PluginNodeType.RECORD_LIST.id, PluginNodeType.STATE_WRITE.id, PluginNodeType.DELETE_RECORD.id, PluginNodeType.SEARCH_BAR.id, PluginNodeType.WIKILINK_INDEX.id, PluginNodeType.DISTILL_NOTE.id)) {
            specs += BuilderPropertySpec(
                key = "recordCollection",
                label = "Isolated Collection Name",
                currentValue = node.recordCollection.orEmpty(),
                defaultValue = if (node.type == PluginNodeType.DISTILL_NOTE.id) "notes" else "checkins",
                kind = BuilderPropertyFieldKind.TEXT,
                allowedValuesOrRange = "Non-empty slug inside plugin storage (plugin.storage)",
                required = true,
                accessibilityMeaning = "Groups saved records strictly inside this plugin's private namespace.",
                capabilityImpact = "Requires capability: plugin.storage",
                validationError = if (node.recordCollection.isNullOrBlank()) "Collection name is required." else null
            )
        }

        if (node.type == PluginNodeType.RECORD_LIST.id || node.type == PluginNodeType.FORM.id) {
            specs += BuilderPropertySpec(
                key = "emptyStateMessage",
                label = "Empty State Message",
                currentValue = node.emptyStateMessage,
                defaultValue = "No saved entries yet.",
                kind = BuilderPropertyFieldKind.TEXT,
                allowedValuesOrRange = "1..200 chars shown when collection has 0 items",
                required = node.type == PluginNodeType.RECORD_LIST.id,
                accessibilityMeaning = "Clearly informs screen-reader users when no entries exist yet.",
                capabilityImpact = "None",
                validationError = if (node.type == PluginNodeType.RECORD_LIST.id && node.emptyStateMessage.isBlank()) {
                    "Empty state message helps offline clarity."
                } else null
            )
        }

        if (node.type in setOf(PluginNodeType.VARIABLE_SET.id, PluginNodeType.CONFIRMATION.id, PluginNodeType.STATE_WRITE.id)) {
            specs += BuilderPropertySpec(
                key = "targetVariable",
                label = "Target Variable",
                currentValue = node.targetVariable.orEmpty(),
                defaultValue = vars.firstOrNull().orEmpty(),
                kind = BuilderPropertyFieldKind.VARIABLE_PICKER,
                allowedValuesOrRange = if (vars.isEmpty()) "Declare a variable below first" else "Declared: ${vars.joinToString(", ")}",
                allowedValues = vars,
                required = node.type == PluginNodeType.VARIABLE_SET.id,
                accessibilityMeaning = "Updates declared local variable on tap.",
                capabilityImpact = "Requires capability: plugin.localComputation",
                validationError = if (node.type == PluginNodeType.VARIABLE_SET.id && node.targetVariable.isNullOrBlank()) {
                    "Variable Set block must select a targetVariable."
                } else null
            )
            specs += BuilderPropertySpec(
                key = "targetValue",
                label = "Assigned Value / Template",
                currentValue = node.targetValue.orEmpty(),
                defaultValue = "confirmed",
                kind = BuilderPropertyFieldKind.TEXT,
                allowedValuesOrRange = "Plain text or {{var}} template",
                required = false,
                accessibilityMeaning = "Stored offline in variable state.",
                capabilityImpact = "Requires capability: plugin.localComputation",
                validationError = null
            )
        }

        if (node.type in setOf(PluginNodeType.DELETE_RECORD.id, PluginNodeType.CONFIRMATION.id)) {
            specs += BuilderPropertySpec(
                key = "requiresConfirmation",
                label = "Require Explicit Confirmation",
                currentValue = node.requiresConfirmation.toString(),
                defaultValue = "true",
                kind = BuilderPropertyFieldKind.BOOLEAN,
                allowedValuesOrRange = "true / false (mandatory true for deletes)",
                required = node.type == PluginNodeType.DELETE_RECORD.id,
                accessibilityMeaning = "Presents explicit Confirm / Cancel step before committing destructive action.",
                capabilityImpact = "Enforces safety confirmation guard.",
                validationError = if (node.type == PluginNodeType.DELETE_RECORD.id && !node.requiresConfirmation) {
                    "Delete blocks must keep requiresConfirmation = true."
                } else null
            )
            specs += BuilderPropertySpec(
                key = "confirmationPrompt",
                label = "Confirmation Prompt",
                currentValue = node.confirmationPrompt,
                defaultValue = "Confirm this action? This stays inside plugin storage.",
                kind = BuilderPropertyFieldKind.TEXT,
                allowedValuesOrRange = "Shown cleanly before delete or confirm execution",
                required = node.requiresConfirmation,
                accessibilityMeaning = "Read aloud in the confirmation modal.",
                capabilityImpact = "None",
                validationError = null
            )
        }

        return specs
    }

    fun applyPropertyValues(
        node: PluginNodeDef,
        values: Map<String, String>
    ): PluginNodeDef {
        val nextTouch = values["minTouchTargetDp"]?.toIntOrNull() ?: node.minTouchTargetDp
        val nextReqConfirm = values["requiresConfirmation"]?.toBooleanStrictOrNull() ?: node.requiresConfirmation
        val nextTimerMinutes = values["timerMinutes"]?.toIntOrNull() ?: node.timerMinutes
        val nextDebounce = values["debounceMs"]?.toIntOrNull() ?: node.debounceMs
        val nextAutoPause = values["autoPause"]?.toBooleanStrictOrNull() ?: node.autoPause
        val nextSoundHook = values.get("soundHook")?.takeIf { it.isNotBlank() && it != "none" } ?: if (values["soundHook"] == "none") null else node.soundHook
        val nextIncludeBacklinks = values["includeBacklinks"]?.toBooleanStrictOrNull() ?: node.includeBacklinks
        val nextExcludeArchived = values["excludeArchived"]?.toBooleanStrictOrNull() ?: node.excludeArchived
        val nextAllowDangling = values["allowDanglingCreation"]?.toBooleanStrictOrNull() ?: node.allowDanglingCreation
        val parsedArgs = values["targetRouteArgs"]?.split(",")
            ?.mapNotNull { pair ->
                val parts = pair.split("=", limit = 2)
                if (parts.size == 2 && parts[0].trim().isNotBlank()) parts[0].trim() to parts[1].trim() else null
            }?.toMap() ?: node.targetRouteArgs

        return node.copy(
            title = values["title"] ?: node.title,
            body = values["body"] ?: node.body,
            themeToken = values["themeToken"] ?: node.themeToken,
            accessibilityLabel = values["accessibilityLabel"] ?: node.accessibilityLabel,
            minTouchTargetDp = nextTouch,
            actionLabel = values["actionLabel"] ?: node.actionLabel,
            routeId = values["routeId"]?.takeIf { it.isNotBlank() } ?: node.routeId,
            targetRouteId = values.get("targetRouteId")?.takeIf { it.isNotBlank() } ?: if (values.containsKey("targetRouteId")) null else node.targetRouteId,
            targetRouteArgs = parsedArgs,
            timerMinutes = nextTimerMinutes,
            debounceMs = nextDebounce,
            autoPause = nextAutoPause,
            soundHook = nextSoundHook,
            includeBacklinks = nextIncludeBacklinks,
            excludeArchived = nextExcludeArchived,
            allowDanglingCreation = nextAllowDangling,
            sourceNodeId = values.get("sourceNodeId")?.takeIf { it.isNotBlank() } ?: if (values.containsKey("sourceNodeId")) null else node.sourceNodeId,
            recordCollection = values.get("recordCollection")?.takeIf { it.isNotBlank() } ?: if (values.containsKey("recordCollection")) null else node.recordCollection,
            emptyStateMessage = values["emptyStateMessage"] ?: node.emptyStateMessage,
            targetVariable = values.get("targetVariable")?.takeIf { it.isNotBlank() } ?: if (values.containsKey("targetVariable")) null else node.targetVariable,
            targetValue = values.get("targetValue") ?: node.targetValue,
            requiresConfirmation = nextReqConfirm,
            confirmationPrompt = values["confirmationPrompt"] ?: node.confirmationPrompt
        )
    }

    fun addRouteToDraft(
        draft: EditorDraftDocument,
        routeId: String,
        title: String,
        description: String = ""
    ): Pair<EditorDraftDocument, String?> {
        val cleanId = routeId.trim().lowercase()
        val cleanTitle = title.trim()
        if (cleanId.isBlank() || !cleanId.matches(Regex("^[a-z0-9_-]{1,32}$"))) {
            return draft to "Route ID must be 1–32 lowercase alphanumeric characters, hyphens, or underscores."
        }
        if (cleanTitle.isBlank()) {
            return draft to "Screen title is required."
        }
        val currentRoutes = draft.document.routes.ifEmpty {
            listOf(PluginScreenRouteDef("main", "Main Screen", "Primary landing screen"))
        }
        if (currentRoutes.any { it.routeId == cleanId }) {
            return draft to "Route ID '$cleanId' already exists."
        }
        if (currentRoutes.size >= 16) {
            return draft to "Cannot exceed 16 screen routes per add-on."
        }
        val nextRoutes = currentRoutes + PluginScreenRouteDef(cleanId, cleanTitle, description.trim())
        val nextDraft = draft.copy(
            tier = 2,
            document = draft.document.copy(routes = nextRoutes)
        )
        return syncAuthoritativeDraftModel(nextDraft) to null
    }

    fun updateRouteInDraft(
        draft: EditorDraftDocument,
        routeId: String,
        title: String,
        description: String = ""
    ): EditorDraftDocument {
        val currentRoutes = draft.document.routes.ifEmpty {
            listOf(PluginScreenRouteDef("main", "Main Screen", "Primary landing screen"))
        }
        val cleanTitle = title.trim().ifBlank { return draft }
        val nextRoutes = currentRoutes.map { r ->
            if (r.routeId == routeId) r.copy(title = cleanTitle, description = description.trim()) else r
        }
        return syncAuthoritativeDraftModel(draft.copy(document = draft.document.copy(routes = nextRoutes)))
    }

    fun deleteRouteFromDraft(
        draft: EditorDraftDocument,
        routeId: String,
        fallbackRouteId: String = "main"
    ): EditorDraftDocument {
        val currentRoutes = draft.document.routes.ifEmpty {
            listOf(PluginScreenRouteDef("main", "Main Screen", "Primary landing screen"))
        }
        if (currentRoutes.size <= 1 || currentRoutes.none { it.routeId == routeId }) {
            return draft
        }
        val remaining = currentRoutes.filter { it.routeId != routeId }
        val targetFallback = if (remaining.any { it.routeId == fallbackRouteId }) fallbackRouteId else remaining.first().routeId
        val nextNodes = draft.document.nodes.map { n ->
            var node = n
            if (node.routeId == routeId) {
                node = node.copy(routeId = targetFallback)
            }
            if (node.type == PluginNodeType.NAVIGATE_ROUTE.id && node.targetRouteId == routeId) {
                node = node.copy(targetRouteId = targetFallback)
            }
            node
        }
        return syncAuthoritativeDraftModel(
            draft.copy(
                tier = if (remaining.size > 1) 2 else (draft.tier.coerceAtLeast(1)),
                document = draft.document.copy(routes = remaining, nodes = nextNodes)
            )
        )
    }

    fun setNodeRoute(
        draft: EditorDraftDocument,
        nodeId: String,
        routeId: String
    ): EditorDraftDocument {
        val currentRoutes = draft.document.routes.ifEmpty {
            listOf(PluginScreenRouteDef("main", "Main Screen", "Primary landing screen"))
        }
        if (currentRoutes.none { it.routeId == routeId }) return draft
        val nextNodes = draft.document.nodes.map {
            if (it.nodeId == nodeId) it.copy(routeId = routeId) else it
        }
        return syncAuthoritativeDraftModel(draft.copy(document = draft.document.copy(nodes = nextNodes)))
    }

    fun exportDraftAsBloomDraftJson(
        draft: EditorDraftDocument,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): String {
        val (manifest, doc) = PluginVisualEditorEngine.compileDraftToManifestAndDoc(draft)
        val manifestJson = PluginPlatformJson.json.encodeToString(PluginManifest.serializer(), manifest)
        val docJson = PluginPlatformJson.json.encodeToString(PluginDocument.serializer(), doc)
        val env = AiDraftEnvelope(
            draftFormat = 1,
            contextVersion = PluginDraftImporter.currentContextVersion(hostProfile),
            files = listOf(
                AiDraftFileEntry("manifest.json", manifestJson),
                AiDraftFileEntry("document.json", docJson)
            )
        )
        return PluginPlatformJson.json.encodeToString(AiDraftEnvelope.serializer(), env)
    }

    fun loadBloomDraftJsonIntoEditor(
        rawDraftJson: String,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile(),
        nowEpochMs: Long = System.currentTimeMillis()
    ): DraftLoadIntoBuilderResult {
        val preview = PluginDraftImporter.validateDraftJson(rawDraftJson, hostProfile)
        val valReport = preview.validationReport
        val manifest = valReport?.manifest
        val document = valReport?.document
        if (!preview.valid || manifest == null || document == null) {
            return DraftLoadIntoBuilderResult(
                accepted = false,
                session = null,
                contextVersionWarning = preview.contextVersionWarning,
                rejectionReason = preview.issues.firstOrNull { it.severity == "error" }?.message
                    ?: "Draft validation failed; existing studio draft was preserved unchanged.",
                issues = preview.issues
            )
        }

        val loadedDraft = syncAuthoritativeDraftModel(
            EditorDraftDocument(
                draftId = "draft_${manifest.pluginId.replace('.', '_')}",
                pluginId = manifest.pluginId,
                displayName = manifest.displayName,
                description = manifest.description,
                version = manifest.version,
                tier = manifest.tier,
                targetSlots = manifest.targetSlots,
                requestedCapabilities = manifest.requestedCapabilities,
                document = document,
                updatedAtEpochMs = nowEpochMs,
                contextVersion = preview.contextVersion.ifBlank { PluginDraftImporter.currentContextVersion(hostProfile) },
                originType = "imported_ai_draft_unsigned",
                trustLabel = LOCAL_DRAFT_TRUST_BANNER,
                assets = manifest.assets.map { p ->
                    BuilderAssetRef(
                        path = p,
                        byteSize = preview.generatedPackageEntries[p]?.size ?: 0
                    )
                }
            )
        )
        val session = PluginVisualEditorEngine.startSession(loadedDraft)
        return DraftLoadIntoBuilderResult(
            accepted = true,
            session = session,
            contextVersionWarning = preview.contextVersionWarning,
            issues = preview.issues
        )
    }

    fun evaluatePreExportGates(
        draft: EditorDraftDocument,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile(),
        fixedEpochMs: Long = 1_765_000_000_000L
    ): PreExportGateReport {
        val synced = syncAuthoritativeDraftModel(draft)
        val compat = evaluateCompatibility(synced, hostProfile)
        val (manifest, document) = PluginVisualEditorEngine.compileDraftToManifestAndDoc(synced)
        val entries = PluginVisualEditorEngine.compileDraftToEntries(synced)
        val pkgReport = PluginPackageValidator.validateEntries(entries, hostProfile, skipIntegrityCheck = false)
        val allIssues = compat.blockingErrors

        // 1. Structural
        val structuralCodes = setOf(
            "EMPTY_PACKAGE", "MISSING_MANIFEST", "MALFORMED_MANIFEST", "MISSING_DOCUMENT",
            "MALFORMED_DOCUMENT", "EMPTY_NODE_ID", "DUPLICATE_NODE_ID", "EMPTY_NODE_TITLE",
            "ORPHANED_NODE", "INVALID_PARENT_CHILD", "BROKEN_CONNECTION", "INVALID_PLUGIN_ID",
            "INVALID_VERSION", "INVALID_DISPLAY_NAME"
        )
        val structuralErrs = allIssues.filter { it.code in structuralCodes }

        // 2. Type
        val typeCodes = setOf(
            "UNKNOWN_VAR_TYPE", "EMPTY_ENUM_OPTIONS", "UNKNOWN_FIELD_VAR",
            "FIELD_TYPE_MISMATCH", "UNKNOWN_EDGE_TYPE", "PORT_TYPE_MISMATCH",
            "UNKNOWN_NODE_TYPE", "UNKNOWN_CONDITION_VAR", "UNKNOWN_CONDITION_OPERATOR",
            "MISSING_TARGET_VARIABLE", "INVALID_VAR_KEY", "DUPLICATE_VAR", "UNKNOWN_THEME_TOKEN"
        )
        val typeErrs = allIssues.filter { it.code in typeCodes }

        // 3. Capability
        val capCodes = setOf(
            "CAPABILITY_DENIED", "UNKNOWN_CAPABILITY", "CAPABILITY_MISMATCH",
            "DENIED_SUBSYSTEM_REQUEST", "NETWORK_PROHIBITED"
        )
        val capErrs = allIssues.filter { it.code in capCodes }

        // 4. Slot & Route
        val slotCodes = setOf("MISSING_SLOTS", "UNKNOWN_SLOT", "INVALID_ROUTE", "UNSUPPORTED_HOST_CONTRIBUTION")
        val slotErrs = allIssues.filter { it.code in slotCodes }

        // 5. Storage & Schema
        val storageCodes = setOf(
            "STORAGE_NAMESPACE_MISMATCH", "INVALID_STORAGE_QUOTA", "MISSING_RECORD_COLLECTION",
            "UNSUPPORTED_SCHEMA", "UNSUPPORTED_DOC_SCHEMA", "UNSUPPORTED_API_VERSION", "HOST_INCOMPATIBLE"
        )
        val storageErrs = allIssues.filter { it.code in storageCodes }

        // 6. Accessibility
        val a11yCodes = setOf("ACCESSIBILITY_VIOLATION", "ACCESSIBILITY_DECLARATION_INVALID", "DELETE_REQUIRES_CONFIRMATION", "APPEARANCE_PACK_INVALID")
        val a11yErrs = allIssues.filter { it.code in a11yCodes }

        // 7. Resource / Performance
        val perfCodes = setOf(
            "QUOTA_EXCEEDED", "TOO_MANY_FILES", "PACKAGE_TOO_LARGE", "TOO_MANY_VARIABLES",
            "TOO_MANY_NODES", "TOO_MANY_EDGES", "NODE_TEXT_TOO_LARGE", "GRAPH_CYCLE_PROHIBITED",
            "SELF_LOOP", "GRAPH_DEPTH_EXCEEDED", "ASSET_TOO_LARGE", "UNSUPPORTED_ASSET_TYPE"
        )
        val perfErrs = allIssues.filter { it.code in perfCodes }

        // 8. Deterministic fixture execution across all 4 simulation presets
        val simReports = PluginSimulationPreset.entries.map { preset ->
            PluginVisualEditorEngine.simulate(synced, preset, hostProfile, fixedEpochMs)
        }
        val simFailed = simReports.filter { !it.renderResult.ok }
        val gate8Passed = compat.valid && simFailed.isEmpty()

        // 9. Capability & Data-Effect Review
        val deniedHostReq = allIssues.any { it.code == "HOST_DATA_ACCESS_DENIED" || it.code == "HOST_COMMAND_DENIED" }
        val gate9Passed = capErrs.isEmpty() &&
            !deniedHostReq &&
            !manifest.networkAllowed && !manifest.alarmsAllowed &&
            !manifest.notificationsAllowed && !manifest.backgroundWorkAllowed

        // 10. Final Checksum & ZIP round-trip validation
        val zipBytes = PluginImporter.writeDeterministicZip(entries)
        val roundTrip = PluginImporter.readZipEntriesSafe(zipBytes, hostProfile)
        val roundTripReport = roundTrip.getOrNull()?.let { unzipped ->
            PluginPackageValidator.validateEntries(unzipped, hostProfile, skipIntegrityCheck = false)
        }
        val gate10Passed = pkgReport.valid &&
            roundTrip.isSuccess &&
            roundTripReport?.valid == true &&
            roundTripReport.manifestSha256 == pkgReport.manifestSha256

        val gates = listOf(
            PreExportGateItem(1, "Structural Validation", structuralErrs.isEmpty(), if (structuralErrs.isEmpty()) "Manifest, schema & hierarchy valid" else structuralErrs.first().message, structuralErrs),
            PreExportGateItem(2, "Type & Binding Validation", typeErrs.isEmpty(), if (typeErrs.isEmpty()) "Variables, fields & ports match" else typeErrs.first().message, typeErrs),
            PreExportGateItem(3, "Capability Allowlist", capErrs.isEmpty(), "Declared: ${manifest.requestedCapabilities.joinToString().ifBlank { "none" }}", capErrs),
            PreExportGateItem(4, "Slot & Route Scope", slotErrs.isEmpty(), "Slot: ${manifest.targetSlots.joinToString()} • ${synced.routes.size} route(s)", slotErrs),
            PreExportGateItem(5, "Storage & Schema", storageErrs.isEmpty(), "Namespace: ${manifest.storage.namespace} (${manifest.storage.quotaBytes} B)", storageErrs),
            PreExportGateItem(6, "Accessibility Compliance", a11yErrs.isEmpty(), compat.accessibilitySummary, a11yErrs),
            PreExportGateItem(7, "Resource & DAG Budgets", perfErrs.isEmpty(), "Pkg ${compat.estimatedPackageBytes}/${compat.packageQuotaBytes} B • Nodes ${compat.nodeCount}/${compat.maxNodeCount} • Depth ${compat.graphDepth}/${compat.maxGraphDepth}", perfErrs),
            PreExportGateItem(8, "Deterministic Fixture Run", gate8Passed, if (gate8Passed) "All ${simReports.size} presets passed offline" else simFailed.firstOrNull()?.renderResult?.errorMessage ?: "Fix validation errors first"),
            PreExportGateItem(9, "Capability & Data-Effect Review", gate9Passed, pkgReport.dataEffectSummary.ifBlank { "Isolated plugin storage only; 0 host reads/writes" }),
            PreExportGateItem(10, "Final Checksums & ZIP Verify", gate10Passed, if (gate10Passed) "SHA-256 verified (${pkgReport.manifestSha256.take(16)}...) • ${zipBytes.size} B" else "Checksum or ZIP verification failed")
        )

        return PreExportGateReport(
            allPassed = gates.all { it.passed } && allIssues.isEmpty(),
            gates = gates,
            compatibility = compat,
            finalizedEntries = if (gates.all { it.passed } && allIssues.isEmpty()) entries else emptyMap(),
            manifestSha256 = pkgReport.manifestSha256
        )
    }

    internal fun isInteractiveNode(node: PluginNodeDef): Boolean =
        node.type in setOf(
            PluginNodeType.FORM.id,
            PluginNodeType.RECORD_LIST.id,
            PluginNodeType.STATE_WRITE.id,
            PluginNodeType.DELETE_RECORD.id,
            PluginNodeType.VARIABLE_SET.id,
            PluginNodeType.CONFIRMATION.id,
            PluginNodeType.NAVIGATE_ROUTE.id,
            PluginNodeType.SEARCH_BAR.id,
            PluginNodeType.TIMER_COUNTDOWN.id,
            PluginNodeType.DISTILL_NOTE.id,
            PluginNodeType.WIKILINK_INDEX.id
        ) || node.actionLabel.isNotBlank()

    fun computeHierarchyDepthOfNode(nodeMap: Map<String, PluginNodeDef>, nodeId: String): Int {
        var depth = 0
        var cur: String? = nodeId
        val visited = hashSetOf<String>()
        while (cur != null && visited.add(cur)) {
            depth++
            cur = nodeMap[cur]?.parentId
        }
        return depth
    }

    private fun computeSubtreeHeight(nodes: List<PluginNodeDef>, rootId: String, visited: MutableSet<String> = hashSetOf()): Int {
        if (!visited.add(rootId)) return 1
        val children = nodes.filter { it.parentId == rootId }
        return if (children.isEmpty()) 1 else 1 + children.maxOf { computeSubtreeHeight(nodes, it.nodeId, visited) }
    }

    private fun computeMaxHierarchyAndDagDepth(doc: PluginDocument): Int {
        val nodeMap = doc.nodes.associateBy { it.nodeId }
        val parentDepth = if (doc.nodes.isEmpty()) 0 else doc.nodes.maxOf { computeHierarchyDepthOfNode(nodeMap, it.nodeId) }
        val adj = linkedMapOf<String, MutableList<String>>()
        doc.connections.forEach { e ->
            if (e.fromNodeId in nodeMap && e.toNodeId in nodeMap && e.fromNodeId != e.toNodeId) {
                adj.getOrPut(e.fromNodeId) { mutableListOf() }.add(e.toNodeId)
            }
        }
        val state = hashMapOf<String, Int>()
        val memo = hashMapOf<String, Int>()
        fun dagDepth(u: String): Int {
            memo[u]?.let { return it }
            if (state[u] == 1) return 1
            state[u] = 1
            val next = adj[u].orEmpty()
            val d = if (next.isEmpty()) 1 else 1 + next.maxOf { dagDepth(it) }
            state[u] = 2
            memo[u] = d
            return d
        }
        val edgeDepth = if (doc.nodes.isEmpty()) 0 else doc.nodes.maxOf { dagDepth(it.nodeId) }
        return maxOf(parentDepth, edgeDepth)
    }

    private fun estimateRuntimeStateBytes(doc: PluginDocument): Int {
        val varOverhead = doc.variables.sumOf { it.key.length + it.defaultValue.length + 32 }
        val colOverhead = doc.nodes.sumOf { n ->
            if (n.recordCollection != null) 256 + n.fields.size * 96 else 0
        }
        return 128 + varOverhead + colOverhead
    }

    private fun isAncestorOf(nodeMap: Map<String, PluginNodeDef>, ancestorId: String, candidateChildId: String): Boolean {
        var cur: String? = candidateChildId
        val visited = hashSetOf<String>()
        while (cur != null && visited.add(cur)) {
            if (cur == ancestorId) return true
            cur = nodeMap[cur]?.parentId
        }
        return false
    }

    private fun collectDescendantIds(nodes: List<PluginNodeDef>, parentId: String, visited: MutableSet<String> = hashSetOf()): List<String> {
        if (!visited.add(parentId)) return emptyList()
        val out = mutableListOf<String>()
        nodes.filter { it.parentId == parentId }.forEach { child ->
            out += child.nodeId
            out += collectDescendantIds(nodes, child.nodeId, visited)
        }
        return out
    }

    private fun findEndIndexOfSubtree(ordered: List<PluginNodeDef>, rootIndex: Int): Int {
        if (rootIndex !in ordered.indices) return ordered.size
        val rootId = ordered[rootIndex].nodeId
        val descIds = collectDescendantIds(ordered, rootId).toSet() + rootId
        var lastIdx = rootIndex
        for (i in (rootIndex + 1) until ordered.size) {
            if (ordered[i].nodeId in descIds) {
                lastIdx = i
            }
        }
        return lastIdx + 1
    }

    private fun generateUniqueNodeId(prefix: String, existing: List<PluginNodeDef>): String {
        val used = existing.map { it.nodeId }.toSet()
        var seq = existing.size + 1
        var candidate = "${prefix}_$seq"
        while (candidate in used) {
            seq++
            candidate = "${prefix}_$seq"
        }
        return candidate
    }

    private fun reindexNodes(nodes: List<PluginNodeDef>): List<PluginNodeDef> =
        nodes.mapIndexed { idx, n -> n.copy(orderIndex = idx) }

    fun describeTemplateGoal(templateId: String): String = when (templateId) {
        "tpl_daily_calm_checkin" ->
            "Pick how your day feels (calm, mixed, or strained) and save an optional short reflection locally."
        "tpl_quiet_notes" ->
            "A simple offline scratchpad to capture quick private thoughts and view them in a clean list."
        "tpl_psycho_cybernetics" ->
            "A structured multi-page workspace for belief notes, a distraction-free 5–15 minute focus timer, and a daily wins log."
        "tpl_second_brain" ->
            "Keep connected offline notes with [[WikiLink]] cross-links, clean search, and a rule-based key-point distiller."
        "tpl_journal_hub" ->
            "A calm private multi-screen journal with prompt templates, personal tags, favorites, and offline search."
        else ->
            "Start from a safe offline layout and tailor the blocks to fit your daily routine."
    }

    fun describeBlockInPlainEnglish(nodeTypeOrId: String): String = when (nodeTypeOrId) {
        "card" -> "Shows a helpful title and short message or reminder."
        "container" -> "Groups related blocks together neatly inside one card section."
        "form" -> "Lets you type or choose an answer and save it privately on this device."
        "state_write" -> "Saves a quick choice or value locally inside this add-on."
        "record_list" -> "Displays entries you previously saved inside this add-on."
        "delete_record" -> "Adds a safe button to remove a saved entry after asking you to confirm."
        "variable_set" -> "Updates an on-screen setting or toggle with a single tap."
        "confirmation" -> "Asks you to confirm or cancel before continuing a step."
        "navigate_route" -> "Opens another screen inside this multi-screen add-on."
        "search_bar" -> "Lets you search and filter your saved notes offline."
        "timer_countdown" -> "Starts a quiet, screen-only countdown timer (between 1 and 30 minutes)."
        "distill_note" -> "Pulls out key highlights from your note using fixed offline rules (no AI)."
        "wikilink_index" -> "Connects notes using [[Topic]] links and finds related notes offline."
        else -> "Interactive offline building block for your add-on."
    }

    fun describePermissionInPlainEnglish(capabilityId: String): String = when (capabilityId) {
        PluginCapability.PLUGIN_METADATA.id ->
            "Reads the add-on title and description you write here (stays on this device)."
        PluginCapability.PLUGIN_STORAGE.id ->
            "Saves entries only inside this add-on's private folder — never touches your alarms or main Cairn database."
        PluginCapability.PLUGIN_THEME_TOKENS.id ->
            "Matches Cairn's active calm theme colors and readable contrast automatically."
        PluginCapability.PLUGIN_LOCAL_COMPUTATION.id ->
            "Runs buttons, forms, timers, and rule checks offline right inside this screen."
        else ->
            "Permission $capabilityId runs strictly offline inside the add-on sandbox."
    }

    fun explainIssueInPlainEnglish(issue: PluginValidationIssue): BuilderIssueExplanation {
        val technicalDetail = "[${issue.code}] ${issue.message}"
        return when (issue.code) {
            "MISSING_DISPLAY_NAME", "MISSING_NAME" -> BuilderIssueExplanation(
                headline = "Give your add-on a name.",
                fixHint = "Go to Step 1 and type a friendly name such as \"Evening Check-in\".",
                technicalDetail = technicalDetail
            )
            "INVALID_PLUGIN_ID" -> BuilderIssueExplanation(
                headline = "Add-on ID needs lowercase words separated by dots.",
                fixHint = "Open Advanced Controls and use a format like org.cairn.evening-checkin.",
                technicalDetail = technicalDetail
            )
            "INVALID_VERSION" -> BuilderIssueExplanation(
                headline = "Version number should look like 1.0.0.",
                fixHint = "Open Advanced Controls and enter three numbers separated by dots (e.g. 1.0.0).",
                technicalDetail = technicalDetail
            )
            "EMPTY_GRAPH" -> BuilderIssueExplanation(
                headline = "Your add-on needs at least one block.",
                fixHint = "Go to Step 2 and add a Summary Card or Check-In Form.",
                technicalDetail = technicalDetail
            )
            "MISSING_NODE_TITLE" -> BuilderIssueExplanation(
                headline = "One of your blocks has an empty title.",
                fixHint = "Select that block in Step 2 and type a clear short title.",
                technicalDetail = technicalDetail
            )
            "UNKNOWN_FIELD_VAR", "FIELD_TYPE_MISMATCH", "UNKNOWN_CONDITION_VAR" -> BuilderIssueExplanation(
                headline = "A form or rule points to a missing saved value.",
                fixHint = "Check the block in Step 2 or open Advanced Controls to add or match its variable.",
                technicalDetail = technicalDetail
            )
            "EMPTY_ENUM_OPTIONS" -> BuilderIssueExplanation(
                headline = "A multiple-choice field needs at least one option.",
                fixHint = "Add two or more choices (for example: calm, steady) or remove the empty choice field.",
                technicalDetail = technicalDetail
            )
            "CAPABILITY_DENIED", "UNKNOWN_CAPABILITY", "UNDECLARED_CAPABILITY" -> BuilderIssueExplanation(
                headline = "This add-on requests an unsafe or disallowed permission.",
                fixHint = "Only offline display, theme, local calculation, and private storage permissions are allowed.",
                technicalDetail = technicalDetail
            )
            "MIN_TOUCH_TARGET_TOO_SMALL", "ACCESSIBILITY_MISSING_LABEL", "MISSING_EMPTY_STATE" -> BuilderIssueExplanation(
                headline = "Make sure every button and list is easy to tap and read.",
                fixHint = "Add a short block title and helpful empty-list message in Step 2.",
                technicalDetail = technicalDetail
            )
            "QUOTA_EXCEEDED", "PACKAGE_TOO_LARGE", "TOO_MANY_FILES", "TOO_MANY_NODES", "TOO_MANY_EDGES", "INVALID_STORAGE_QUOTA" -> BuilderIssueExplanation(
                headline = "This add-on exceeds the safe size or timer limit.",
                fixHint = "Keep countdown timers between 1 and 30 minutes, or remove unused blocks.",
                technicalDetail = technicalDetail
            )
            "GRAPH_CYCLE_PROHIBITED", "GRAPH_DEPTH_EXCEEDED", "SELF_LOOP", "BROKEN_CONNECTION",
            "PORT_TYPE_MISMATCH", "ORPHANED_NODE", "INVALID_PARENT_CHILD" -> BuilderIssueExplanation(
                headline = "Two blocks are nested or linked in an invalid loop.",
                fixHint = "Keep blocks in a simple top-to-bottom list or clear broken links in Advanced Controls.",
                technicalDetail = technicalDetail
            )
            "NETWORK_FORBIDDEN", "ALARMS_FORBIDDEN", "NOTIFICATIONS_FORBIDDEN",
            "BACKGROUND_FORBIDDEN", "FORBIDDEN_CONTENT", "HOST_BOUNDARY_VIOLATION" -> BuilderIssueExplanation(
                headline = "Blocked for privacy: add-ons must stay 100% offline.",
                fixHint = "Remove any web links, scripts, or host alarm/notification requests.",
                technicalDetail = technicalDetail
            )
            "MISSING_CONFIRMATION_PROMPT" -> BuilderIssueExplanation(
                headline = "Delete actions must ask before removing an entry.",
                fixHint = "Select your Delete block in Step 2 and enter a confirmation message.",
                technicalDetail = technicalDetail
            )
            else -> BuilderIssueExplanation(
                headline = if (issue.severity == "error") "Something in this design needs a quick fix." else "Helpful tip before you install.",
                fixHint = issue.message,
                technicalDetail = technicalDetail
            )
        }
    }

    fun summarizeDraftDiff(previous: EditorDraftDocument, next: EditorDraftDocument): String {
        val prevIds = previous.document.nodes.map { it.nodeId }.toSet()
        val nextIds = next.document.nodes.map { it.nodeId }.toSet()
        val added = nextIds.count { it !in prevIds }
        val removed = prevIds.count { it !in nextIds }

        val prevOrder = previous.document.nodes.sortedBy { it.orderIndex }.map { it.nodeId }
        val nextOrder = next.document.nodes.sortedBy { it.orderIndex }.map { it.nodeId }
        val commonReordered = prevOrder.filter { it in nextIds } != nextOrder.filter { it in prevIds }

        val prevById = previous.document.nodes.associateBy { it.nodeId }
        var editedCount = 0
        next.document.nodes.forEach { n ->
            val old = prevById[n.nodeId]
            if (old != null && (old.title != n.title || old.body != n.body || old.parentId != n.parentId)) {
                editedCount++
            }
        }

        val parts = mutableListOf<String>()
        if (added > 0) parts += "+$added block${if (added == 1) "" else "s"}"
        if (removed > 0) parts += "-$removed block${if (removed == 1) "" else "s"}"
        if (commonReordered) parts += "reordered"
        if (editedCount > 0) parts += "$editedCount edited"
        if (previous.displayName != next.displayName || previous.description != next.description) {
            parts += "details updated"
        }
        return if (parts.isEmpty()) "No structural changes" else parts.joinToString(", ")
    }
}
