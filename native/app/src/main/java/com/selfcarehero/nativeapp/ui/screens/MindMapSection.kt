package com.selfcarehero.nativeapp.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.MindMapEngine
import com.selfcarehero.nativeapp.domain.MindMapLayoutPoint
import com.selfcarehero.nativeapp.domain.MindMapTreeBranch
import com.selfcarehero.nativeapp.domain.MindMapViewMode
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.RecallCaptureCategoryId
import com.selfcarehero.nativeapp.domain.SkillMasteryLedgerEngine
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.addCompoundingMetric
import com.selfcarehero.nativeapp.ui.linkSkillToRoadmapGoal
import com.selfcarehero.nativeapp.ui.logSkillPracticeSession
import com.selfcarehero.nativeapp.ui.quickAddSkillOrSubSkill
import com.selfcarehero.nativeapp.ui.saveTimeBlock
import com.selfcarehero.nativeapp.ui.startSkillFocusPractice
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSegmentBar
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSlider
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.theme.CairnFocusOrange
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.CairnPillarBody
import com.selfcarehero.nativeapp.ui.theme.CairnPillarBuild
import com.selfcarehero.nativeapp.ui.theme.CairnPillarCare
import com.selfcarehero.nativeapp.ui.theme.CairnPillarFaith
import com.selfcarehero.nativeapp.ui.theme.CairnPillarLearn
import com.selfcarehero.nativeapp.ui.theme.CairnPillarMind
import com.selfcarehero.nativeapp.ui.theme.CairnStatusPass
import com.selfcarehero.nativeapp.ui.theme.CairnStatusWarn
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkEmber
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkOk
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkWarn
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Brand-new Concept Architecture Studio rebuilt from scratch on Ink & Ember geometry.
 * Collision-free split-spine Constellation, Top-Down Hierarchy Tree, and Structured Outline
 * with branch collapse, search path illumination, integrative cross-links, and 1-tap promotion
 * into Today's schedule, Recall deck, Compounding tracker, or Daily Habits.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MindMapStudioSection(
    appState: AppState,
    viewModel: SanctuaryViewModel,
    onAddSkillForPillar: (String) -> Unit,
    isStateLoading: Boolean = false,
    stateLoadError: String? = null,
    onOpenBackups: () -> Unit = { viewModel.setBackupHubOpen(true) },
    onNavigate: (SanctuaryRoute) -> Unit = {}
) {
    val style = LocalSanctuaryStyle.current
    val today = remember { DateTimeUtils.todayStr() }
    val undoStack by viewModel.mindMapUndoStack.collectAsState()
    val isDarkSurface = style.isDark
    val statusPassColor = if (isDarkSurface) InkEmberDarkOk else CairnStatusPass
    val statusWarnColor = if (isDarkSurface) InkEmberDarkWarn else CairnStatusWarn
    val relationshipAccent = if (isDarkSurface) InkEmberDarkEmber else CairnFocusOrange

    var viewModeId by rememberSaveable { mutableStateOf(MindMapViewMode.CANVAS.id) }
    val viewMode = MindMapViewMode.fromId(viewModeId)
    var pillarFilter by rememberSaveable { mutableStateOf("all") }
    var focusedBranchId by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var includeArchived by rememberSaveable { mutableStateOf(false) }

    var zoom by rememberSaveable { mutableFloatStateOf(0.9f) }
    var panX by rememberSaveable { mutableFloatStateOf(0f) }
    var panY by rememberSaveable { mutableFloatStateOf(0f) }
    var selectedNodeId by rememberSaveable { mutableStateOf<String?>(null) }
    var collapsedBranchIds by rememberSaveable { mutableStateOf(listOf<String>()) }
    var recoveryEpoch by rememberSaveable { mutableIntStateOf(0) }
    var canvasSizePx by remember { mutableStateOf(IntSize(960, 720)) }

    var studioSurfaceMode by rememberSaveable { mutableStateOf("ledger") } // "ledger" (Tree) | "map" (Canvas)
    var workspaceSkillId by rememberSaveable { mutableStateOf<String?>(null) }
    var quickLogNodeId by rememberSaveable { mutableStateOf<String?>(null) }
    var quickAddParentId by rememberSaveable { mutableStateOf<String?>(null) }
    var showQuickAddDialog by rememberSaveable { mutableStateOf(false) }
    var linkGoalSkillId by rememberSaveable { mutableStateOf<String?>(null) }

    var showCreateRootDialog by rememberSaveable { mutableStateOf(false) }
    var addChildParentId by rememberSaveable { mutableStateOf<String?>(null) }
    var editDetailsNodeId by rememberSaveable { mutableStateOf<String?>(null) }
    var moveNodeId by rememberSaveable { mutableStateOf<String?>(null) }
    var linkSourceNodeId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmDeleteNodeId by rememberSaveable { mutableStateOf<String?>(null) }
    var showNodePickerDialog by rememberSaveable { mutableStateOf(false) }
    var scheduleConceptNodeId by rememberSaveable { mutableStateOf<String?>(null) }

    fun toggleCollapseBranch(nodeId: String) {
        collapsedBranchIds = if (nodeId in collapsedBranchIds) {
            collapsedBranchIds - nodeId
        } else {
            collapsedBranchIds + nodeId
        }
    }

    // 1. Loading state
    if (isStateLoading && stateLoadError == null) {
        CairnCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), color = style.ember, strokeWidth = 2.5.dp)
                Text(
                    text = "Loading Concept Architecture...",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                Text(
                    text = "Arranging pillars, branches, and concept links.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }
        }
        return
    }

    // 2. Vault Error state
    if (stateLoadError != null) {
        CairnCard(color = style.dangerSoft, borderColor = style.danger) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Could not restore Mind Map",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.danger,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = stateLoadError,
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnPrimaryButton(
                        onClick = { viewModel.retryLoadState() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(CairnIcons.RefreshCw, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Retry", style = MaterialTheme.typography.labelLarge)
                    }
                    CairnSecondaryButton(
                        onClick = onOpenBackups,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Open Backups", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        return
    }

    val stats = remember(appState.nodes, appState.habitStacks, appState.ev, today) {
        MindMapEngine.computeStats(appState.nodes, appState.habitStacks, appState.ev, today)
    }
    val rootPillars = remember(appState.nodes, includeArchived) {
        appState.nodes
            .filter { it.p == "0" && (includeArchived || it.isArchived != true) }
            .sortedWith(compareBy<NodeItem> { it.order ?: Int.MAX_VALUE }.thenBy { it.n.lowercase() })
    }
    val collapsedSet = remember(collapsedBranchIds) { collapsedBranchIds.toSet() }
    val doneTodayIds = remember(appState.ev, today) {
        appState.ev.filter { it.d == today && it.c > 0 }.map { it.n }.toSet()
    }

    val layoutBundleResult = remember(
        appState.nodes,
        appState.habitStacks,
        viewMode,
        pillarFilter,
        focusedBranchId,
        searchQuery,
        selectedNodeId,
        collapsedSet,
        includeArchived,
        recoveryEpoch
    ) {
        runCatching {
            val layout = MindMapEngine.computeConstellationLayout(
                nodes = appState.nodes,
                habitStacks = appState.habitStacks,
                viewMode = viewMode,
                rootPillarId = pillarFilter,
                focusedBranchId = focusedBranchId,
                searchQuery = searchQuery,
                selectedNodeId = selectedNodeId,
                collapsedBranchIds = collapsedSet,
                includeArchived = includeArchived
            )
            val outline = MindMapEngine.buildOutlineTree(
                nodes = appState.nodes,
                searchQuery = searchQuery,
                rootPillarId = pillarFilter,
                focusedBranchId = focusedBranchId,
                includeArchived = includeArchived
            )
            layout to outline
        }
    }

    if (layoutBundleResult.isFailure) {
        val err = layoutBundleResult.exceptionOrNull()?.message ?: "Unable to arrange Mind Map layout cleanly."
        CairnCard(borderColor = style.danger) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Mind Map Recovery",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text(err, style = MaterialTheme.typography.bodySmall, color = style.text2)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CairnPrimaryButton(
                        onClick = {
                            pillarFilter = "all"
                            focusedBranchId = null
                            searchQuery = ""
                            collapsedBranchIds = emptyList()
                            zoom = 0.9f
                            panX = 0f
                            panY = 0f
                            recoveryEpoch++
                        }
                    ) {
                        Text("Reset View", style = MaterialTheme.typography.labelLarge)
                    }
                    if (undoStack.isNotEmpty()) {
                        CairnSecondaryButton(onClick = { viewModel.undoLastMindMapChange() }) {
                            Text("Undo Last Edit", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
        return
    }

    val (layoutResult, outlineBranches) = layoutBundleResult.getOrThrow()

    val selectedNode = remember(selectedNodeId, appState.nodes) {
        selectedNodeId?.let { sid -> appState.nodes.firstOrNull { it.id == sid } }
    }
    val focusedBranchNode = remember(focusedBranchId, appState.nodes) {
        focusedBranchId?.let { fid -> appState.nodes.firstOrNull { it.id == fid } }
    }

    // Auto-reset focus if focused branch disappears
    LaunchedEffect(focusedBranchId, appState.nodes, includeArchived) {
        val fid = focusedBranchId
        if (fid != null && appState.nodes.none { it.id == fid && (includeArchived || it.isArchived != true) }) {
            focusedBranchId = null
        }
    }

    fun fitMapToViewport() {
        val fit = MindMapEngine.computeFitToView(
            points = layoutResult.nodes,
            viewportWidthPx = canvasSizePx.width.toFloat().coerceAtLeast(360f),
            viewportHeightPx = canvasSizePx.height.toFloat().coerceAtLeast(360f),
            paddingPx = 56f
        )
        zoom = fit.zoom
        panX = fit.panX
        panY = fit.panY
    }

    val ledgerNowMs = remember(appState.ev.size, appState.nodes.size, today) { System.currentTimeMillis() }
    val ledgerState = remember(
        appState,
        today,
        ledgerNowMs,
        pillarFilter,
        searchQuery,
        includeArchived
    ) {
        SkillMasteryLedgerEngine.buildLedgerState(
            appState = appState,
            todayStr = today,
            nowEpochMs = ledgerNowMs,
            pillarFilter = pillarFilter,
            searchQuery = searchQuery,
            includeArchived = includeArchived
        )
    }
    val allLedgerSkills = remember(appState, today, ledgerNowMs, includeArchived) {
        SkillMasteryLedgerEngine.buildLedgerState(
            appState = appState,
            todayStr = today,
            nowEpochMs = ledgerNowMs,
            pillarFilter = "all",
            searchQuery = "",
            includeArchived = includeArchived
        ).pillars.flatMap { it.skills }
    }
    val activeWorkspaceSkill = remember(workspaceSkillId, allLedgerSkills) {
        workspaceSkillId?.let { wid ->
            allLedgerSkills.firstOrNull { it.node.id == wid }
                ?: allLedgerSkills.firstOrNull { sk -> sk.subSkills.any { it.node.id == wid } }
        }
    }

    if (activeWorkspaceSkill != null) {
        SkillWorkspaceView(
            skill = activeWorkspaceSkill,
            onBack = { workspaceSkillId = null },
            onOpenEditSkill = { editDetailsNodeId = activeWorkspaceSkill.node.id },
            onOpenInMap = {
                selectedNodeId = activeWorkspaceSkill.node.id
                workspaceSkillId = null
                studioSurfaceMode = "map"
            },
            onStartFocus = { nodeId, title, mins ->
                viewModel.startSkillFocusPractice(nodeId, title, mins)
            },
            onOpenLogPractice = { nodeId -> quickLogNodeId = nodeId },
            onOpenFeynmanRecall = {
                viewModel.selectGrowthHub(GrowthHub.RECALL)
            },
            onAddSubSkill = {
                quickAddParentId = activeWorkspaceSkill.node.id
                showQuickAddDialog = true
            },
            onEditSubSkill = { subId -> editDetailsNodeId = subId },
            onScheduleTimeBlock = { scheduleConceptNodeId = activeWorkspaceSkill.node.id },
            onOpenTimeBlocking = { onNavigate(SanctuaryRoute.TIME_BLOCK) },
            onLogOrCreateHabit = {
                val primaryHabit = activeWorkspaceSkill.sync.linkedHabits.firstOrNull()
                if (primaryHabit != null) {
                    viewModel.logSkillPracticeSession(primaryHabit.id, 10, "Daily habit practice")
                } else {
                    quickAddParentId = activeWorkspaceSkill.node.id
                    showQuickAddDialog = true
                }
            },
            onOpenLinkGoalDialog = { linkGoalSkillId = activeWorkspaceSkill.node.id },
            onOpenRoadmap = { viewModel.selectGrowthHub(GrowthHub.ROADMAP) },
            onOpenLibrary = { viewModel.selectGrowthHub(GrowthHub.LIBRARY) },
            onOpenJournal = { onNavigate(SanctuaryRoute.REFLECT) },
            onOpenLinkPrerequisite = { linkSourceNodeId = activeWorkspaceSkill.node.id },
            onNavigateToRelatedSkill = { relatedId ->
                val found = allLedgerSkills.firstOrNull { it.node.id == relatedId }
                    ?: allLedgerSkills.firstOrNull { sk -> sk.subSkills.any { it.node.id == relatedId } }
                if (found != null) {
                    workspaceSkillId = found.node.id
                } else {
                    selectedNodeId = relatedId
                    workspaceSkillId = null
                    studioSurfaceMode = "map"
                }
            }
        )
    } else if (studioSurfaceMode == "ledger") {
        SkillMasteryLedgerView(
            ledger = ledgerState,
            rootPillars = rootPillars,
            pillarFilter = pillarFilter,
            searchQuery = searchQuery,
            undoCount = undoStack.size,
            onSelectSurfaceMode = { studioSurfaceMode = it },
            onPillarFilterChange = { pillarFilter = it },
            onSearchQueryChange = { searchQuery = it },
            onUndo = { viewModel.undoLastMindMapChange() },
            onOpenWorkspace = { sid -> workspaceSkillId = sid },
            onPracticeNow = { nodeId, title, mins ->
                viewModel.startSkillFocusPractice(nodeId, title, mins)
            },
            onScheduleSkill = { nodeId -> scheduleConceptNodeId = nodeId },
            onOpenQuickLog = { nodeId -> quickLogNodeId = nodeId },
            onOpenQuickAdd = { parentId ->
                quickAddParentId = parentId
                showQuickAddDialog = true
            },
            onCreateRootPillar = { showCreateRootDialog = true }
        )
    } else {
    CairnCard {
        // Architectural Studio Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Skills & Mind Map",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "${stats.rootCount} pillars · ${stats.activeNodeCount} concepts · ${stats.relationshipCount} links · ${stats.doneTodayCount} practiced today",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                    color = style.text2
                )
            }
            Spacer(Modifier.width(8.dp))
            SkillSurfaceModeToggle(
                activeMode = "map",
                onSelectMode = { studioSurfaceMode = it }
            )
        }
        if (undoStack.isNotEmpty() || (selectedNode != null && selectedNode.p != "0")) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selectedNode != null && selectedNode.p != "0") {
                    CairnSecondaryButton(
                        onClick = { workspaceSkillId = selectedNode.id },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Open Workspace", style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (undoStack.isNotEmpty()) {
                    CairnSecondaryButton(
                        onClick = { viewModel.undoLastMindMapChange() },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(CairnIcons.Undo2, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Undo (${undoStack.size})", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Primary Action Row
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            CairnPrimaryButton(
                onClick = { showCreateRootDialog = true },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("New Pillar", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
            CairnSecondaryButton(
                onClick = {
                    val defaultParent = selectedNode?.takeIf { it.isArchived != true }?.id
                        ?: focusedBranchNode?.id
                        ?: pillarFilter.takeIf { it != "all" }
                        ?: rootPillars.firstOrNull()?.id
                        ?: "0"
                    if (defaultParent == "0") {
                        showCreateRootDialog = true
                    } else {
                        addChildParentId = defaultParent
                    }
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Add Child", style = MaterialTheme.typography.labelMedium)
            }
            CairnSecondaryButton(
                onClick = { showNodePickerDialog = true },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(CairnIcons.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Find Node", style = MaterialTheme.typography.labelMedium)
            }
            if (stats.archivedCount > 0) {
                CairnSelectChip(
                    label = if (includeArchived) "Hiding Archived (${stats.archivedCount})" else "Show Archived (${stats.archivedCount})",
                    selected = includeArchived,
                    onClick = { includeArchived = !includeArchived },
                    isEmberHighlight = true
                )
            }
        }

        // Segmented 3-Mode Tab Bar (exposes Role.Tab + 48.dp touch height)
        CairnSegmentBar(
            items = listOf(
                MindMapViewMode.CANVAS to "Constellation",
                MindMapViewMode.RADIAL to "Hierarchy",
                MindMapViewMode.OUTLINE to "Outline"
            ),
            selectedValue = viewMode,
            onSelect = { nextMode ->
                viewModeId = nextMode.id
                zoom = 0.9f
                panX = 0f
                panY = 0f
            }
        )

        // Search input (illuminates matching path & dims non-matching branches)
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Search concepts, reasons, cues...") },
            singleLine = true,
            leadingIcon = { Icon(CairnIcons.Search, contentDescription = null, modifier = Modifier.size(18.dp), tint = style.text2) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { searchQuery = "" },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(CairnIcons.X, contentDescription = "Clear search", modifier = Modifier.size(18.dp), tint = style.text2)
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {}),
            shape = RoundedCornerShape(style.controlCorner),
            modifier = Modifier.fillMaxWidth()
        )

        // Subtree Focus Breadcrumb Banner
        if (focusedBranchNode != null) {
            val trail = remember(focusedBranchNode.id, appState.nodes) {
                MindMapEngine.buildParentBreadcrumb(appState.nodes, focusedBranchNode.id)
            }
            CairnSunkenBox(
                borderColor = statusPassColor.copy(alpha = 0.45f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Branch Focus · $trail",
                            style = MaterialTheme.typography.labelSmall,
                            color = statusPassColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${focusedBranchNode.e} ${focusedBranchNode.n}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    CairnSecondaryButton(
                        onClick = {
                            focusedBranchId = null
                            zoom = 0.9f
                            panX = 0f
                            panY = 0f
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Exit Focus", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Pillar Filter Strip
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CairnSelectChip(
                label = "All Pillars",
                selected = pillarFilter == "all" && focusedBranchId == null,
                onClick = {
                    pillarFilter = "all"
                    focusedBranchId = null
                    zoom = 0.9f
                    panX = 0f
                    panY = 0f
                },
                isEmberHighlight = true
            )
            rootPillars.forEach { pillar ->
                val active = pillarFilter == pillar.id && focusedBranchId == null
                CairnSelectChip(
                    label = "${pillar.e} ${pillar.n}",
                    selected = active,
                    onClick = {
                        pillarFilter = pillar.id
                        focusedBranchId = null
                        zoom = 0.9f
                        panX = 0f
                        panY = 0f
                    },
                    isEmberHighlight = true
                )
            }
        }

        // Empty States vs Visual Canvas vs Structured Outline
        if (stats.activeNodeCount == 0 && !includeArchived) {
            CairnSunkenBox(contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "Your Concept Architecture is empty",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Create your first Root Pillar (such as Focus, Health, or Craft), then grow skills, habits, and cross-branch links.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                Spacer(Modifier.height(4.dp))
                CairnPrimaryButton(onClick = { showCreateRootDialog = true }) {
                    Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Create First Pillar", style = MaterialTheme.typography.labelLarge)
                }
            }
        } else if (outlineBranches.isEmpty()) {
            CairnSunkenBox(contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "No matching concepts",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = if (searchQuery.isNotBlank()) "No nodes match \"$searchQuery\"." else "No active nodes match this pillar filter.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                CairnSecondaryButton(
                    onClick = {
                        searchQuery = ""
                        pillarFilter = "all"
                        focusedBranchId = null
                    }
                ) {
                    Text("Clear Filters", style = MaterialTheme.typography.labelLarge)
                }
            }
        } else if (viewMode == MindMapViewMode.OUTLINE) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                outlineBranches.forEachIndexed { idx, branch ->
                    OutlineMindMapBranchRow(
                        branch = branch,
                        siblingIndex = idx,
                        siblingTotal = outlineBranches.size,
                        selectedNodeId = selectedNodeId,
                        collapsedIds = collapsedSet,
                        doneTodayIds = doneTodayIds,
                        statusPassColor = statusPassColor,
                        onToggleCollapse = ::toggleCollapseBranch,
                        onSelect = { selectedNodeId = it },
                        onToggleDone = { viewModel.toggleHabit(it) },
                        onAddChild = { addChildParentId = it },
                        onEdit = { editDetailsNodeId = it },
                        onMove = { moveNodeId = it },
                        onLink = { linkSourceNodeId = it },
                        onReorder = { id, dir -> viewModel.reorderMindMapSibling(id, dir) },
                        onRestore = { viewModel.archiveMindMapSubtree(it, archived = false) }
                    )
                }
            }
        } else {
            // Concept Architecture 2D Spatial Canvas (Zero Polar Bubbles, Zero Per-Frame Allocations)
            if (layoutResult.isClippedForSafety) {
                CairnSunkenBox(
                    borderColor = statusWarnColor.copy(alpha = 0.45f),
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Text(
                        text = "Showing ${layoutResult.nodes.size} of ${layoutResult.totalVisibleNodes} concepts cleanly. Filter by pillar, collapse branches, or use Outline to browse every node.",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusWarnColor
                    )
                }
            }

            val canvasBg = style.surfaceSunken
            val cardBg = style.surface
            val cardRaisedBg = style.surfaceRaised
            val borderDefault = style.lineStrong
            val borderSelected = style.ember
            val gridColor = style.line.copy(alpha = 0.55f)
            val textPrimaryInt = style.text.toArgb()
            val textSecondaryInt = style.text2.toArgb()
            val onEmberInt = style.onEmber.toArgb()
            val emberColor = style.ember

            // Reusable Paint and Path objects allocated ONCE via remember {}
            val curvePath = remember { Path() }
            val titlePaint = remember {
                Paint().apply {
                    textAlign = Paint.Align.LEFT
                    isAntiAlias = true
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
            }
            val metaPaint = remember {
                Paint().apply {
                    textAlign = Paint.Align.LEFT
                    isAntiAlias = true
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                }
            }
            val badgePaint = remember {
                Paint().apply {
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
            }
            val relDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(12f, 8f)) }
            val canvasDesc = remember(layoutResult.nodes.size, layoutResult.edges.size, viewMode) {
                "Interactive concept architecture canvas in ${viewMode.label} mode with ${layoutResult.nodes.size} concepts and ${layoutResult.edges.size} connections. Tap a card to inspect, double-tap to collapse or expand its branch, or drag to pan."
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(440.dp)
                    .onSizeChanged { canvasSizePx = it },
                shape = RoundedCornerShape(style.cardCorner),
                color = canvasBg,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Box(modifier = Modifier.fillMaxSize().background(canvasBg)) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .semantics { contentDescription = canvasDesc }
                            .pointerInput(layoutResult.nodes) {
                                detectTransformGestures { _, pan, gestureZoom, _ ->
                                    zoom = (zoom * gestureZoom).coerceIn(0.42f, 2.2f)
                                    panX += pan.x
                                    panY += pan.y
                                }
                            }
                            .pointerInput(layoutResult.nodes, zoom, panX, panY) {
                                detectTapGestures(
                                    onTap = { tapOffset ->
                                        val cx = size.width / 2f + panX
                                        val cy = size.height / 2f + panY
                                        val hit = layoutResult.nodes.lastOrNull { pt ->
                                            val sx = cx + pt.x * zoom
                                            val sy = cy + pt.y * zoom
                                            val halfW = (pt.width * zoom) / 2f + 10f
                                            val halfH = (pt.height * zoom) / 2f + 10f
                                            abs(tapOffset.x - sx) <= halfW && abs(tapOffset.y - sy) <= halfH
                                        }
                                        if (hit?.nodeItem != null) {
                                            selectedNodeId = hit.nodeItem.id
                                        }
                                    },
                                    onDoubleTap = { tapOffset ->
                                        val cx = size.width / 2f + panX
                                        val cy = size.height / 2f + panY
                                        val hit = layoutResult.nodes.lastOrNull { pt ->
                                            val sx = cx + pt.x * zoom
                                            val sy = cy + pt.y * zoom
                                            val halfW = (pt.width * zoom) / 2f + 10f
                                            val halfH = (pt.height * zoom) / 2f + 10f
                                            abs(tapOffset.x - sx) <= halfW && abs(tapOffset.y - sy) <= halfH
                                        }
                                        if (hit?.nodeItem != null && hit.childCount > 0) {
                                            toggleCollapseBranch(hit.nodeItem.id)
                                        }
                                    }
                                )
                            }
                    ) {
                        val cx = size.width / 2f + panX
                        val cy = size.height / 2f + panY

                        // Subtle architectural drafting dot/line grid
                        val gridStep = (48f * zoom).coerceAtLeast(24f)
                        val startGx = ((cx % gridStep) + gridStep) % gridStep
                        val startGy = ((cy % gridStep) + gridStep) % gridStep
                        var gx = startGx
                        while (gx < size.width) {
                            drawLine(
                                color = gridColor,
                                start = Offset(gx, 0f),
                                end = Offset(gx, size.height),
                                strokeWidth = 0.75f
                            )
                            gx += gridStep
                        }
                        var gy = startGy
                        while (gy < size.height) {
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, gy),
                                end = Offset(size.width, gy),
                                strokeWidth = 0.75f
                            )
                            gy += gridStep
                        }

                        // 1. Structural Hierarchy Cubic Bézier Splines
                        layoutResult.edges.filter { it.kind == "hierarchy" }.forEach { edge ->
                            val sx1 = cx + edge.fromX * zoom
                            val sy1 = cy + edge.fromY * zoom
                            val sx2 = cx + edge.toX * zoom
                            val sy2 = cy + edge.toY * zoom
                            val baseColor = resolveMindMapPillarColor(edge.colorKey, null, isDarkSurface)
                            val edgeAlpha = when {
                                edge.isDimmed -> 0.16f
                                edge.isHighlighted -> 0.95f
                                else -> 0.58f
                            }
                            curvePath.reset()
                            curvePath.moveTo(sx1, sy1)
                            if (viewMode == MindMapViewMode.RADIAL) {
                                val midY = (sy1 + sy2) / 2f
                                curvePath.cubicTo(sx1, midY, sx2, midY, sx2, sy2)
                            } else {
                                val midX = (sx1 + sx2) / 2f
                                curvePath.cubicTo(midX, sy1, midX, sy2, sx2, sy2)
                            }
                            drawPath(
                                path = curvePath,
                                color = baseColor.copy(alpha = edgeAlpha),
                                style = Stroke(
                                    width = if (edge.isHighlighted) max(2.4f, 3.2f * zoom) else max(1.4f, 2f * zoom),
                                    cap = StrokeCap.Round
                                )
                            )
                        }

                        // 2. Integrative Cross-Links (Novak 1990) arched smoothly above cards
                        layoutResult.edges.filter { it.kind == "relationship" }.forEach { edge ->
                            val sx1 = cx + edge.fromX * zoom
                            val sy1 = cy + edge.fromY * zoom
                            val sx2 = cx + edge.toX * zoom
                            val sy2 = cy + edge.toY * zoom
                            val archLift = max(44f * zoom, abs(sx2 - sx1) * 0.24f)
                            val ctrlY = minOf(sy1, sy2) - archLift
                            val midX = (sx1 + sx2) / 2f
                            val linkAlpha = when {
                                edge.isDimmed -> 0.18f
                                edge.isHighlighted -> 0.98f
                                else -> 0.72f
                            }
                            curvePath.reset()
                            curvePath.moveTo(sx1, sy1)
                            curvePath.cubicTo(sx1, ctrlY, sx2, ctrlY, sx2, sy2)
                            drawPath(
                                path = curvePath,
                                color = relationshipAccent.copy(alpha = linkAlpha),
                                style = Stroke(
                                    width = if (edge.isHighlighted) max(2.2f, 2.8f * zoom) else max(1.5f, 2f * zoom),
                                    pathEffect = relDashEffect,
                                    cap = StrokeCap.Round
                                )
                            )
                            // Endpoint dot & concise proposition tag
                            drawCircle(
                                color = relationshipAccent.copy(alpha = linkAlpha),
                                radius = max(3f, 4f * zoom),
                                center = Offset(sx2, sy2)
                            )
                            if (edge.isHighlighted || zoom >= 0.78f) {
                                val approxMidY = 0.25f * sy1 + 0.5f * ctrlY + 0.25f * sy2
                                val pillLabel = edge.label.take(18)
                                badgePaint.textSize = (11f * zoom).coerceIn(9f, 15f)
                                badgePaint.color = if (edge.isHighlighted) onEmberInt else textPrimaryInt
                                val pillW = badgePaint.measureText(pillLabel) + 18f * zoom
                                val pillH = 20f * zoom
                                drawRoundRect(
                                    color = if (edge.isHighlighted) emberColor else cardBg,
                                    topLeft = Offset(midX - pillW / 2f, approxMidY - pillH / 2f),
                                    size = Size(pillW, pillH),
                                    cornerRadius = CornerRadius(6f * zoom, 6f * zoom)
                                )
                                drawRoundRect(
                                    color = relationshipAccent.copy(alpha = linkAlpha),
                                    topLeft = Offset(midX - pillW / 2f, approxMidY - pillH / 2f),
                                    size = Size(pillW, pillH),
                                    cornerRadius = CornerRadius(6f * zoom, 6f * zoom),
                                    style = Stroke(width = 1.2f)
                                )
                                drawContext.canvas.nativeCanvas.drawText(
                                    pillLabel,
                                    midX,
                                    approxMidY + badgePaint.textSize * 0.35f,
                                    badgePaint
                                )
                            }
                        }

                        // 3. Crisp Concept Architecture Cards
                        layoutResult.nodes.forEach { pt ->
                            val sx = cx + pt.x * zoom
                            val sy = cy + pt.y * zoom
                            val cardW = pt.width * zoom
                            val cardH = pt.height * zoom
                            val left = sx - cardW / 2f
                            val top = sy - cardH / 2f
                            val corner = (if (pt.kind == "center") 14f else 10f) * zoom

                            val isSelected = selectedNodeId == pt.id
                            val isArchivedNode = pt.nodeItem?.isArchived == true
                            val isDoneToday = pt.id in doneTodayIds
                            val accent = resolveMindMapPillarColor(pt.pillarId, pt.hexColor, isDarkSurface)
                            val nodeAlpha = when {
                                pt.isDimmed -> 0.28f
                                isArchivedNode -> 0.55f
                                else -> 1f
                            }

                            // Card surface
                            val surfaceColor = when {
                                isSelected -> cardRaisedBg
                                pt.kind == "center" -> emberColor.copy(alpha = 0.14f)
                                else -> cardBg
                            }.copy(alpha = nodeAlpha)
                            val strokeColor = when {
                                isSelected -> borderSelected
                                pt.isMatched -> accent
                                pt.isOnSelectedPath -> accent.copy(alpha = 0.78f)
                                else -> borderDefault.copy(alpha = nodeAlpha)
                            }
                            drawRoundRect(
                                color = surfaceColor,
                                topLeft = Offset(left, top),
                                size = Size(cardW, cardH),
                                cornerRadius = CornerRadius(corner, corner)
                            )
                            drawRoundRect(
                                color = strokeColor,
                                topLeft = Offset(left, top),
                                size = Size(cardW, cardH),
                                cornerRadius = CornerRadius(corner, corner),
                                style = Stroke(width = if (isSelected || pt.isMatched) 2.4f else 1.1f)
                            )

                            // Left Pillar Color Spine Indicator inside card
                            val spineW = (4.5f * zoom).coerceAtLeast(3f)
                            drawRoundRect(
                                color = accent.copy(alpha = nodeAlpha),
                                topLeft = Offset(left + 4f * zoom, top + 6f * zoom),
                                size = Size(spineW, cardH - 12f * zoom),
                                cornerRadius = CornerRadius(spineW / 2f, spineW / 2f)
                            )

                            // Bottom hairline Mastery progress bar (for concept cards)
                            if (pt.nodeItem != null && pt.kind != "center") {
                                val mastery = (pt.nodeItem.masteryLevel ?: 3).coerceIn(0, 10) / 10f
                                val barY = top + cardH - (4.5f * zoom)
                                val barLeft = left + 12f * zoom
                                val barMaxW = cardW - 24f * zoom
                                drawRoundRect(
                                    color = gridColor,
                                    topLeft = Offset(barLeft, barY),
                                    size = Size(barMaxW, max(2f, 2.5f * zoom)),
                                    cornerRadius = CornerRadius(2f, 2f)
                                )
                                if (mastery > 0f) {
                                    drawRoundRect(
                                        color = if (isDoneToday) statusPassColor else accent.copy(alpha = nodeAlpha),
                                        topLeft = Offset(barLeft, barY),
                                        size = Size(barMaxW * mastery, max(2f, 2.5f * zoom)),
                                        cornerRadius = CornerRadius(2f, 2f)
                                    )
                                }
                            }

                            // Card Typography (always legible via zoom scaling)
                            val textStartX = left + 14f * zoom
                            val titleSize = (if (pt.kind == "pillar" || pt.kind == "center") 14f else 12.8f) * zoom
                            titlePaint.textSize = titleSize.coerceIn(9.5f, 22f)
                            titlePaint.color = style.text.copy(alpha = nodeAlpha).toArgb()

                            val maxChars = when {
                                zoom < 0.65f -> 15
                                pt.kind == "center" -> 12
                                else -> 20
                            }
                            val titleText = "${pt.emoji} ${pt.label}".let {
                                if (it.length > maxChars) it.take(maxChars - 1) + "…" else it
                            }
                            drawContext.canvas.nativeCanvas.drawText(
                                titleText,
                                textStartX,
                                sy - (3f * zoom),
                                titlePaint
                            )

                            val metaSize = (10.5f * zoom).coerceIn(8f, 16f)
                            metaPaint.textSize = metaSize
                            metaPaint.color = if (isDoneToday) {
                                statusPassColor.copy(alpha = nodeAlpha).toArgb()
                            } else {
                                textSecondaryInt
                            }
                            val subText = when {
                                pt.kind == "center" -> "${rootPillars.size} pillars"
                                pt.nodeItem == null -> ""
                                pt.isCollapsed -> "+${pt.hiddenDescendantCount} hidden"
                                isDoneToday -> "Done · Lv ${pt.nodeItem.masteryLevel ?: 3}"
                                else -> "${pt.nodeItem.nature} · Lv ${pt.nodeItem.masteryLevel ?: 3}/10"
                            }
                            if (subText.isNotEmpty()) {
                                drawContext.canvas.nativeCanvas.drawText(
                                    subText,
                                    textStartX,
                                    sy + (15f * zoom),
                                    metaPaint
                                )
                            }

                            // Collapse / Hidden-descendant indicator badge on right edge
                            if (pt.childCount > 0 && pt.kind != "center") {
                                val indicator = if (pt.isCollapsed) "+${pt.hiddenDescendantCount}" else "${pt.childCount}"
                                badgePaint.textSize = (10f * zoom).coerceIn(8f, 14f)
                                badgePaint.color = if (pt.isCollapsed) onEmberInt else textPrimaryInt
                                val bW = max(20f * zoom, badgePaint.measureText(indicator) + 8f * zoom)
                                val bH = 16f * zoom
                                val bX = left + cardW - bW - 6f * zoom
                                val bY = top + 6f * zoom
                                drawRoundRect(
                                    color = if (pt.isCollapsed) emberColor else canvasBg,
                                    topLeft = Offset(bX, bY),
                                    size = Size(bW, bH),
                                    cornerRadius = CornerRadius(4f * zoom, 4f * zoom)
                                )
                                drawContext.canvas.nativeCanvas.drawText(
                                    indicator,
                                    bX + bW / 2f,
                                    bY + bH / 2f + badgePaint.textSize * 0.34f,
                                    badgePaint
                                )
                            }
                        }
                    }

                    // Minimal Corner Viewport HUD (48.dp targets, no legacy D-pad)
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp),
                        shape = RoundedCornerShape(style.controlCorner),
                        color = style.surface.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, style.lineStrong),
                        tonalElevation = 0.dp
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { zoom = (zoom - 0.16f).coerceAtLeast(0.42f) },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(CairnIcons.ZoomOut, contentDescription = "Zoom out", modifier = Modifier.size(18.dp), tint = style.text)
                            }
                            Text(
                                text = "${(zoom * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            IconButton(
                                onClick = { zoom = (zoom + 0.16f).coerceAtMost(2.2f) },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(CairnIcons.ZoomIn, contentDescription = "Zoom in", modifier = Modifier.size(18.dp), tint = style.text)
                            }
                            IconButton(
                                onClick = { fitMapToViewport() },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(CairnIcons.Maximize2, contentDescription = "Fit concept map", modifier = Modifier.size(18.dp), tint = style.text)
                            }
                            IconButton(
                                onClick = {
                                    zoom = 0.9f
                                    panX = 0f
                                    panY = 0f
                                    collapsedBranchIds = emptyList()
                                },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(CairnIcons.RefreshCw, contentDescription = "Reset viewport", modifier = Modifier.size(18.dp), tint = style.text2)
                            }
                        }
                    }
                }
            }
        }

        // Docked Concept Inspector & 1-Tap Life Ecosystem Promoter
        if (selectedNode != null) {
            val isArchivedNode = selectedNode.isArchived == true
            val isCollapsedNode = selectedNode.id in collapsedSet
            val isDoneToday = selectedNode.id in doneTodayIds
            val parentBreadcrumb = remember(selectedNode.id, appState.nodes) {
                MindMapEngine.buildParentBreadcrumb(appState.nodes, selectedNode.id)
            }
            val directDescendants = remember(selectedNode.id, appState.nodes) {
                MindMapEngine.collectDescendantIds(appState.nodes, selectedNode.id, includeArchived = false).size
            }
            val relationships = remember(selectedNode.id, appState.nodes, appState.habitStacks, includeArchived) {
                MindMapEngine.getRelationshipsForNode(selectedNode.id, appState.nodes, appState.habitStacks, includeArchived)
            }

            CairnSunkenBox(
                borderColor = style.ember.copy(alpha = 0.55f),
                contentPadding = PaddingValues(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${selectedNode.e} ${selectedNode.n}",
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleSmall,
                            color = style.text,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = "$parentBreadcrumb · ${selectedNode.nature} · ${selectedNode.importance} · $directDescendants nested" +
                                if (isArchivedNode) " · Archived" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (directDescendants > 0) {
                            CairnSecondaryButton(
                                onClick = { toggleCollapseBranch(selectedNode.id) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(if (isCollapsedNode) "Expand ($directDescendants)" else "Collapse", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        if (isArchivedNode) {
                            CairnSecondaryButton(
                                onClick = { viewModel.archiveMindMapSubtree(selectedNode.id, archived = false) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("Restore", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                // Mastery Stepper + Quick Practice Log
                if (selectedNode.p != "0" && !isArchivedNode) {
                    val currentMastery = (selectedNode.masteryLevel ?: 3).coerceIn(0, 10)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Mastery",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                            IconButton(
                                onClick = {
                                    if (currentMastery > 0) {
                                        viewModel.updateNodeMasteryAndMeta(selectedNode.id, currentMastery - 1)
                                    }
                                },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(CairnIcons.Minus, contentDescription = "Decrease mastery", modifier = Modifier.size(16.dp), tint = style.text)
                            }
                            Text(
                                text = "$currentMastery / 10",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            IconButton(
                                onClick = {
                                    if (currentMastery < 10) {
                                        viewModel.updateNodeMasteryAndMeta(selectedNode.id, currentMastery + 1)
                                    }
                                },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(CairnIcons.Plus, contentDescription = "Increase mastery", modifier = Modifier.size(16.dp), tint = style.text)
                            }
                        }
                        CairnSecondaryButton(
                            onClick = { viewModel.toggleHabit(selectedNode.id) },
                            isActive = isDoneToday,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(CairnIcons.Check, contentDescription = null, modifier = Modifier.size(15.dp), tint = if (isDoneToday) statusPassColor else style.text)
                            Spacer(Modifier.width(4.dp))
                            Text(if (isDoneToday) "Practiced" else "Log Today", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                // Concept Context
                if (!selectedNode.whyLearn.isNullOrBlank()) {
                    Text("Why it matters: ${selectedNode.whyLearn}", style = MaterialTheme.typography.bodySmall, color = style.text)
                }
                if (!selectedNode.ifThenAnchor.isNullOrBlank()) {
                    Text("Cue trigger: ${selectedNode.ifThenAnchor}", style = MaterialTheme.typography.labelSmall, color = statusPassColor)
                }
                if (!selectedNode.note.isNullOrBlank()) {
                    Text("Note: ${selectedNode.note}", style = MaterialTheme.typography.bodySmall, color = style.text2)
                }
                if (!selectedNode.targetDeadline.isNullOrBlank()) {
                    Text("Target date: ${selectedNode.targetDeadline}", style = MaterialTheme.typography.labelSmall, color = style.danger)
                }

                // 1-Tap Life Ecosystem Promoter
                if (!isArchivedNode) {
                    Text(
                        text = "PROMOTE TO LIFE ECOSYSTEM",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text2
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CairnSecondaryButton(
                            onClick = { scheduleConceptNodeId = selectedNode.id },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(CairnIcons.Calendar, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Schedule Block", style = MaterialTheme.typography.labelSmall)
                        }
                        CairnSecondaryButton(
                            onClick = {
                                val createdId = viewModel.quickCaptureFeynmanTopic(
                                    title = selectedNode.n,
                                    categoryId = RecallCaptureCategoryId.CONCEPT,
                                    referenceAnswer = listOfNotNull(selectedNode.whyLearn, selectedNode.note).joinToString(" — "),
                                    promptQuestion = selectedNode.ifThenAnchor ?: "Explain ${selectedNode.n} clearly from memory."
                                )
                                if (createdId != null) {
                                    viewModel.showToast("Sent '${selectedNode.n}' to Feynman Recall")
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(CairnIcons.Lightbulb, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Send to Recall", style = MaterialTheme.typography.labelSmall)
                        }
                        CairnSecondaryButton(
                            onClick = {
                                viewModel.addCompoundingMetric(
                                    goalTitle = selectedNode.n,
                                    unit = "sessions",
                                    targetValue = 30.0
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(CairnIcons.TrendingUp, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Track Compounding", style = MaterialTheme.typography.labelSmall)
                        }
                        if (selectedNode.p != "0" && selectedNode.nature != "habit") {
                            CairnSecondaryButton(
                                onClick = {
                                    viewModel.upsertNodeItem(selectedNode.copy(nature = "habit"))
                                    viewModel.showToast("Promoted '${selectedNode.n}' to Daily Practice")
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("Make Habit", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                // Branch Architecture Controls
                HorizontalDivider(color = style.line)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CairnSecondaryButton(
                        onClick = { editDetailsNodeId = selectedNode.id },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(CairnIcons.Edit3, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Edit", style = MaterialTheme.typography.labelSmall)
                    }
                    if (!isArchivedNode) {
                        CairnSecondaryButton(
                            onClick = { addChildParentId = selectedNode.id },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Child", style = MaterialTheme.typography.labelSmall)
                        }
                        CairnSecondaryButton(
                            onClick = { linkSourceNodeId = selectedNode.id },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(CairnIcons.Link2, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Cross-Link", style = MaterialTheme.typography.labelSmall)
                        }
                        CairnSecondaryButton(
                            onClick = { moveNodeId = selectedNode.id },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(CairnIcons.FolderInput, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Move", style = MaterialTheme.typography.labelSmall)
                        }
                        CairnSecondaryButton(
                            onClick = {
                                focusedBranchId = if (focusedBranchId == selectedNode.id) null else selectedNode.id
                                zoom = 0.9f
                                panX = 0f
                                panY = 0f
                            },
                            isActive = focusedBranchId == selectedNode.id,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(if (focusedBranchId == selectedNode.id) "Unfocus" else "Focus Branch", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    CairnSecondaryButton(
                        onClick = { confirmDeleteNodeId = selectedNode.id },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(CairnIcons.Trash2, contentDescription = null, modifier = Modifier.size(15.dp), tint = style.danger)
                        Spacer(Modifier.width(4.dp))
                        Text("Remove", style = MaterialTheme.typography.labelSmall, color = style.danger)
                    }
                }

                // Concept Cross-Links
                HorizontalDivider(color = style.line)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CROSS-LINKS (${relationships.size})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text2,
                        modifier = Modifier.semantics { heading() }
                    )
                    if (!isArchivedNode) {
                        CairnSecondaryButton(
                            onClick = { linkSourceNodeId = selectedNode.id },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("+ Connect Node", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                if (relationships.isEmpty()) {
                    Text(
                        text = "Connect this concept across pillars to map prerequisites and reinforce transfer.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                } else {
                    relationships.forEach { rel ->
                        val other = if (rel.direction == "outgoing") rel.targetNode else rel.sourceNode
                        val arrow = if (rel.direction == "outgoing") "→" else "←"
                        Surface(
                            shape = RoundedCornerShape(style.smallCorner),
                            color = style.surface,
                            border = BorderStroke(1.dp, style.line),
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable(enabled = other != null) {
                                        if (other != null) selectedNodeId = other.id
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "$arrow ${other?.e.orEmpty()} ${other?.n ?: "Unknown"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = rel.relationLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = relationshipAccent
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        viewModel.removeMindMapRelationship(
                                            sourceId = rel.link.triggerHabitId,
                                            targetId = rel.link.followUpHabitId
                                        )
                                    },
                                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                ) {
                                    Icon(
                                        CairnIcons.Trash2,
                                        contentDescription = "Remove link with ${other?.n ?: "concept"}",
                                        modifier = Modifier.size(16.dp),
                                        tint = style.danger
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

    // Dialog 1: Create Root Pillar
    if (showCreateRootDialog) {
        CreateRootPillarDialog(
            onDismiss = { showCreateRootDialog = false },
            onSave = { title, emoji, colorHex, desc ->
                val createdId = viewModel.createMindMapRootPillar(
                    title = title,
                    emoji = emoji,
                    colorHex = colorHex,
                    description = desc
                )
                if (createdId != null) {
                    selectedNodeId = createdId
                    pillarFilter = "all"
                    focusedBranchId = null
                    showCreateRootDialog = false
                }
            }
        )
    }

    // Dialog 2: Add Child Node
    val resolvedChildParent = addChildParentId?.let { pid -> appState.nodes.firstOrNull { it.id == pid } }
    if (resolvedChildParent != null) {
        AddMindMapChildDialog(
            parentNode = resolvedChildParent,
            onDismiss = { addChildParentId = null },
            onOpenFullSkillEditor = {
                val pid = resolvedChildParent.id
                addChildParentId = null
                onAddSkillForPillar(pid)
            },
            onSave = { title, emoji, nature, importance, routineTime, whyLearn, note, anchor, mastery ->
                val createdId = viewModel.addMindMapChildNode(
                    parentId = resolvedChildParent.id,
                    title = title,
                    emoji = emoji,
                    nature = nature,
                    importance = importance,
                    routineTime = routineTime,
                    whyLearn = whyLearn,
                    note = note,
                    ifThenAnchor = anchor,
                    masteryLevel = mastery
                )
                if (createdId != null) {
                    selectedNodeId = createdId
                    addChildParentId = null
                }
            }
        )
    }

    // Dialog 3: Edit Node Details
    val resolvedEditNode = editDetailsNodeId?.let { eid -> appState.nodes.firstOrNull { it.id == eid } }
    if (resolvedEditNode != null) {
        SkillMetadataDialog(
            node = resolvedEditNode,
            onDismiss = { editDetailsNodeId = null },
            onSave = { lvl, why, benefits, deadline, anchor, emoji ->
                viewModel.updateNodeMasteryAndMeta(
                    nodeId = resolvedEditNode.id,
                    masteryLevel = lvl,
                    whyLearn = why,
                    lifeBenefits = benefits,
                    targetDeadline = deadline,
                    ifThenAnchor = anchor,
                    emoji = emoji,
                    updateMetaFields = true
                )
            },
            onSaveFull = { title, emoji, nature, importance, routineTime, note, why, benefits, deadline, anchor, mastery ->
                viewModel.updateMindMapNodeDetails(
                    nodeId = resolvedEditNode.id,
                    title = title,
                    emoji = emoji,
                    nature = nature,
                    importance = importance,
                    routineTime = routineTime,
                    note = note,
                    whyLearn = why,
                    lifeBenefits = benefits,
                    targetDeadline = deadline,
                    ifThenAnchor = anchor,
                    masteryLevel = mastery
                )
            }
        )
    }

    // Dialog 4: Move / Reparent
    val resolvedMoveNode = moveNodeId?.let { mid -> appState.nodes.firstOrNull { it.id == mid } }
    if (resolvedMoveNode != null) {
        MoveMindMapNodeDialog(
            node = resolvedMoveNode,
            allNodes = appState.nodes,
            onDismiss = { moveNodeId = null },
            onMove = { newParentId ->
                if (viewModel.moveMindMapNode(resolvedMoveNode.id, newParentId)) {
                    moveNodeId = null
                }
            }
        )
    }

    // Dialog 5: Cross-Link Relationship
    val resolvedLinkSource = linkSourceNodeId?.let { sid -> appState.nodes.firstOrNull { it.id == sid } }
    if (resolvedLinkSource != null) {
        CreateNodeRelationshipDialog(
            sourceNode = resolvedLinkSource,
            allNodes = appState.nodes,
            onDismiss = { linkSourceNodeId = null },
            onCreate = { targetId, label ->
                if (viewModel.createMindMapRelationship(resolvedLinkSource.id, targetId, label)) {
                    linkSourceNodeId = null
                }
            }
        )
    }

    // Dialog 6: Confirm Archive or Delete Subtree
    val resolvedDeleteNode = confirmDeleteNodeId?.let { did -> appState.nodes.firstOrNull { it.id == did } }
    if (resolvedDeleteNode != null) {
        val descCount = remember(resolvedDeleteNode.id, appState.nodes) {
            MindMapEngine.collectDescendantIds(appState.nodes, resolvedDeleteNode.id, includeArchived = true).size
        }
        ConfirmDeleteMindMapNodeDialog(
            node = resolvedDeleteNode,
            descendantCount = descCount,
            onDismiss = { confirmDeleteNodeId = null },
            onArchive = {
                viewModel.archiveMindMapSubtree(resolvedDeleteNode.id, archived = true)
                if (!includeArchived && selectedNodeId == resolvedDeleteNode.id) {
                    selectedNodeId = null
                }
                confirmDeleteNodeId = null
            },
            onDeletePermanent = {
                viewModel.deleteMindMapSubtree(resolvedDeleteNode.id)
                if (selectedNodeId == resolvedDeleteNode.id) selectedNodeId = null
                if (focusedBranchId == resolvedDeleteNode.id) focusedBranchId = null
                confirmDeleteNodeId = null
            }
        )
    }

    // Dialog 7: Accessible Node Finder
    if (showNodePickerDialog) {
        AccessibleMindMapNodePickerDialog(
            nodes = appState.nodes,
            includeArchived = includeArchived,
            onDismiss = { showNodePickerDialog = false },
            onSelectNode = { picked ->
                selectedNodeId = picked.id
                val centered = MindMapEngine.computeCenterOnNode(layoutResult.nodes, picked.id, zoom)
                if (centered != null) {
                    zoom = centered.zoom
                    panX = centered.panX
                    panY = centered.panY
                }
                showNodePickerDialog = false
            }
        )
    }

    // Dialog 8: Schedule Concept Time Block
    val resolvedScheduleNode = scheduleConceptNodeId?.let { sid -> appState.nodes.firstOrNull { it.id == sid } }
    if (resolvedScheduleNode != null) {
        ScheduleConceptBlockDialog(
            node = resolvedScheduleNode,
            todayStr = today,
            existingTasks = appState.timeBlocks.orEmpty(),
            onDismiss = { scheduleConceptNodeId = null },
            onSchedule = { startTime, durationMin, category ->
                val endTime = DateTimeUtils.calculateEndTime(startTime, durationMin)
                viewModel.saveTimeBlock(
                    TimeBlockTask(
                        id = "mm_${resolvedScheduleNode.id}_${System.currentTimeMillis()}",
                        title = "Practice: ${resolvedScheduleNode.n}",
                        category = category,
                        estimatedDurationMinutes = durationMin,
                        actualDurationMinutes = durationMin,
                        scheduledTime = startTime,
                        plannedEndTime = endTime,
                        date = today,
                        inTimeline = true,
                        linkedEntityType = "node",
                        linkedEntityId = resolvedScheduleNode.id
                    )
                )
                viewModel.showToast("Scheduled '${resolvedScheduleNode.n}' at $startTime")
                scheduleConceptNodeId = null
                onNavigate(SanctuaryRoute.TIME_BLOCK)
            }
        )
    }

    // Dialog 9: Quick Log Skill / Sub-Skill Practice
    val resolvedQuickLogNode = quickLogNodeId?.let { qid -> appState.nodes.firstOrNull { it.id == qid } }
    if (resolvedQuickLogNode != null) {
        QuickLogSkillPracticeDialog(
            node = resolvedQuickLogNode,
            onDismiss = { quickLogNodeId = null },
            onLog = { mins, note ->
                viewModel.logSkillPracticeSession(resolvedQuickLogNode.id, mins, note)
            }
        )
    }

    // Dialog 10: Quick Add Skill or Sub-Skill
    if (showQuickAddDialog) {
        QuickAddSkillOrSubSkillDialog(
            allNodes = appState.nodes,
            initialParentId = quickAddParentId,
            onDismiss = { showQuickAddDialog = false },
            onCreate = { parentId, title, nature, importance, prompt, drillMins ->
                if (parentId == "0") {
                    viewModel.createMindMapRootPillar(title = title)
                } else {
                    viewModel.quickAddSkillOrSubSkill(
                        parentId = parentId,
                        title = title,
                        nature = nature,
                        importance = importance,
                        microDrillPrompt = prompt,
                        microDrillMinutes = drillMins
                    )
                }
            }
        )
    }

    // Dialog 11: Link Skill to Roadmap Goal
    val resolvedLinkGoalNode = linkGoalSkillId?.let { lid -> appState.nodes.firstOrNull { it.id == lid } }
    if (resolvedLinkGoalNode != null) {
        LinkSkillRoadmapGoalDialog(
            skillTitle = resolvedLinkGoalNode.n,
            currentGoalId = resolvedLinkGoalNode.linkedGoalId,
            goals = appState.roadmapGoals,
            onDismiss = { linkGoalSkillId = null },
            onSelectGoal = { goalId ->
                viewModel.linkSkillToRoadmapGoal(resolvedLinkGoalNode.id, goalId)
            },
            onOpenRoadmap = { viewModel.selectGrowthHub(GrowthHub.ROADMAP) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OutlineMindMapBranchRow(
    branch: MindMapTreeBranch,
    siblingIndex: Int,
    siblingTotal: Int,
    selectedNodeId: String?,
    collapsedIds: Set<String>,
    doneTodayIds: Set<String>,
    statusPassColor: Color,
    onToggleCollapse: (String) -> Unit,
    onSelect: (String) -> Unit,
    onToggleDone: (String) -> Unit,
    onAddChild: (String) -> Unit,
    onEdit: (String) -> Unit,
    onMove: (String) -> Unit,
    onLink: (String) -> Unit,
    onReorder: (String, String) -> Unit,
    onRestore: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val node = branch.node
    val isSelected = selectedNodeId == node.id
    val isCollapsed = node.id in collapsedIds
    val isRoot = node.p == "0"
    val isArchived = node.isArchived == true
    val isDoneToday = node.id in doneTodayIds
    val indentDp = (branch.depth.coerceAtMost(4) * 12).dp

    Surface(
        shape = RoundedCornerShape(style.controlCorner),
        color = if (isSelected) style.emberSoft else style.surfaceSunken,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) style.ember.copy(alpha = 0.65f) else style.line
        ),
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = indentDp)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button) { onSelect(node.id) }
                    .semantics {
                        contentDescription = "${node.n}, ${node.nature}, mastery ${node.masteryLevel ?: 5} out of 10" +
                            if (branch.directChildCount > 0) ", ${branch.directChildCount} child nodes" else ""
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (branch.children.isNotEmpty()) {
                    IconButton(
                        onClick = { onToggleCollapse(node.id) },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = if (isCollapsed) CairnIcons.ChevronDown else CairnIcons.ChevronUp,
                            contentDescription = if (isCollapsed) "Expand ${node.n}" else "Collapse ${node.n}",
                            tint = style.text2,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (!isRoot && !isArchived) {
                    CairnSecondaryButton(
                        onClick = { onToggleDone(node.id) },
                        isActive = isDoneToday,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = CairnIcons.Check,
                            contentDescription = if (isDoneToday) "Unmark ${node.n} today" else "Mark ${node.n} done today",
                            tint = if (isDoneToday) statusPassColor else style.text2,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${node.e} ${node.n}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        textDecoration = if (isDoneToday) TextDecoration.LineThrough else null,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${node.nature} · Lv ${node.masteryLevel ?: 5}/10" +
                            (if (branch.descendantCount > 0) " · ${branch.descendantCount} nested" else "") +
                            (if (isArchived) " · Archived" else ""),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                        color = style.text2
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (siblingIndex > 0 && !isArchived) {
                    IconButton(
                        onClick = { onReorder(node.id, "up") },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(CairnIcons.ChevronUp, contentDescription = "Move ${node.n} up", modifier = Modifier.size(18.dp), tint = style.text2)
                    }
                }
                if (siblingIndex < siblingTotal - 1 && !isArchived) {
                    IconButton(
                        onClick = { onReorder(node.id, "down") },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(CairnIcons.ChevronDown, contentDescription = "Move ${node.n} down", modifier = Modifier.size(18.dp), tint = style.text2)
                    }
                }
                if (!isArchived) {
                    IconButton(
                        onClick = { onAddChild(node.id) },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(CairnIcons.Plus, contentDescription = "Add child under ${node.n}", modifier = Modifier.size(18.dp), tint = style.text2)
                    }
                    IconButton(
                        onClick = { onMove(node.id) },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(CairnIcons.FolderInput, contentDescription = "Move ${node.n}", modifier = Modifier.size(18.dp), tint = style.text2)
                    }
                    IconButton(
                        onClick = { onLink(node.id) },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(CairnIcons.Link2, contentDescription = "Link ${node.n}", modifier = Modifier.size(18.dp), tint = style.text2)
                    }
                } else {
                    CairnSecondaryButton(
                        onClick = { onRestore(node.id) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Restore", style = MaterialTheme.typography.labelSmall)
                    }
                }
                IconButton(
                    onClick = { onEdit(node.id) },
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(CairnIcons.Edit3, contentDescription = "Edit ${node.n}", modifier = Modifier.size(18.dp), tint = style.text2)
                }
            }

            if (!isCollapsed && branch.children.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    branch.children.forEachIndexed { childIdx, childBranch ->
                        OutlineMindMapBranchRow(
                            branch = childBranch,
                            siblingIndex = childIdx,
                            siblingTotal = branch.children.size,
                            selectedNodeId = selectedNodeId,
                            collapsedIds = collapsedIds,
                            doneTodayIds = doneTodayIds,
                            statusPassColor = statusPassColor,
                            onToggleCollapse = onToggleCollapse,
                            onSelect = onSelect,
                            onToggleDone = onToggleDone,
                            onAddChild = onAddChild,
                            onEdit = onEdit,
                            onMove = onMove,
                            onLink = onLink,
                            onReorder = onReorder,
                            onRestore = onRestore
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleConceptBlockDialog(
    node: NodeItem,
    todayStr: String,
    existingTasks: List<TimeBlockTask>,
    onDismiss: () -> Unit,
    onSchedule: (startTime: String, durationMinutes: Int, category: String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val suggestedSlot = remember(todayStr, existingTasks) {
        TimeBlockLifecycleEngine.findNextFreeTimeSlot(
            tasks = existingTasks,
            selectedDate = todayStr,
            durationMinutes = 30,
            todayStr = todayStr,
            nowMinutes = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr())
        )?.startTime ?: "09:00"
    }
    var startTime by rememberSaveable(node.id) { mutableStateOf(suggestedSlot) }
    var duration by rememberSaveable(node.id) { mutableIntStateOf(30) }
    var category by rememberSaveable(node.id) { mutableStateOf("learning") }
    var timeError by rememberSaveable(node.id) { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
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
                    text = "Schedule ${node.e} ${node.n}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                OutlinedTextField(
                    value = startTime,
                    onValueChange = {
                        startTime = it
                        timeError = null
                    },
                    label = { Text("Start time (HH:MM)") },
                    isError = timeError != null,
                    singleLine = true,
                    shape = RoundedCornerShape(style.controlCorner),
                    modifier = Modifier.fillMaxWidth()
                )
                if (timeError != null) {
                    Text(timeError!!, style = MaterialTheme.typography.labelSmall, color = style.danger)
                }
                Text("Duration", style = MaterialTheme.typography.labelSmall, color = style.text2)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(15, 30, 45, 60).forEach { mins ->
                        CairnSelectChip(
                            label = "${mins}m",
                            selected = duration == mins,
                            onClick = { duration = mins },
                            isEmberHighlight = true
                        )
                    }
                }
                Text("Focus Category", style = MaterialTheme.typography.labelSmall, color = style.text2)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("learning" to "Study", "deep_work" to "Deep Work", "health" to "Practice").forEach { (id, label) ->
                        CairnSelectChip(
                            label = label,
                            selected = category == id,
                            onClick = { category = id },
                            isEmberHighlight = true
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel", style = MaterialTheme.typography.labelLarge)
                    }
                    CairnPrimaryButton(
                        onClick = {
                            val clean = startTime.trim()
                            if (!Regex("""^\d{2}:\d{2}$""").matches(clean)) {
                                timeError = "Enter time as HH:MM (e.g. 09:30)"
                            } else {
                                onSchedule(clean, duration, category)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Schedule", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateRootPillarDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, emoji: String, colorHex: String, description: String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var title by rememberSaveable { mutableStateOf("") }
    var emoji by rememberSaveable { mutableStateOf("🌿") }
    var description by rememberSaveable { mutableStateOf("") }
    var selectedColorIdx by rememberSaveable { mutableIntStateOf(0) }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }
    val paletteColors = listOf(
        CairnPillarBody,
        CairnPillarMind,
        CairnPillarBuild,
        CairnPillarLearn,
        CairnPillarCare,
        CairnPillarFaith
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "New Root Pillar",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = emoji,
                        onValueChange = { emoji = it.take(4) },
                        label = { Text("Icon") },
                        singleLine = true,
                        shape = RoundedCornerShape(style.controlCorner),
                        modifier = Modifier.weight(0.28f)
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            validationError = null
                        },
                        label = { Text("Pillar Name") },
                        isError = validationError != null,
                        singleLine = true,
                        shape = RoundedCornerShape(style.controlCorner),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        modifier = Modifier.weight(0.72f)
                    )
                }
                if (validationError != null) {
                    Text(validationError!!, style = MaterialTheme.typography.labelSmall, color = style.danger)
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Purpose (optional)") },
                    shape = RoundedCornerShape(style.controlCorner),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Pillar Color", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = style.text2)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    paletteColors.forEachIndexed { idx, col ->
                        val active = idx == selectedColorIdx
                        Surface(
                            shape = CircleShape,
                            color = col,
                            border = BorderStroke(if (active) 3.dp else 1.dp, if (active) style.text else style.lineStrong),
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .size(48.dp)
                                .clickable(role = Role.RadioButton) { selectedColorIdx = idx }
                                .semantics {
                                    selected = active
                                    contentDescription = "Select pillar color ${idx + 1}"
                                }
                        ) {}
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel", style = MaterialTheme.typography.labelLarge)
                    }
                    CairnPrimaryButton(
                        onClick = {
                            val check = MindMapEngine.validateNodeTitle(title)
                            if (!check.valid) {
                                validationError = check.error
                            } else {
                                onSave(title, emoji, MindMapEngine.DEFAULT_ROOT_COLORS[selectedColorIdx], description)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Create", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddMindMapChildDialog(
    parentNode: NodeItem,
    onDismiss: () -> Unit,
    onOpenFullSkillEditor: () -> Unit,
    onSave: (
        title: String,
        emoji: String,
        nature: String,
        importance: String,
        routineTime: String,
        whyLearn: String,
        note: String,
        anchor: String,
        mastery: Int
    ) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var title by rememberSaveable(parentNode.id) { mutableStateOf("") }
    var emoji by rememberSaveable(parentNode.id) { mutableStateOf("🌱") }
    var nature by rememberSaveable(parentNode.id) { mutableStateOf("skill") }
    var importance by rememberSaveable(parentNode.id) { mutableStateOf("medium") }
    var routineTime by rememberSaveable(parentNode.id) { mutableStateOf("anytime") }
    var whyLearn by rememberSaveable(parentNode.id) { mutableStateOf("") }
    var note by rememberSaveable(parentNode.id) { mutableStateOf("") }
    var anchor by rememberSaveable(parentNode.id) { mutableStateOf("") }
    var mastery by rememberSaveable(parentNode.id) { mutableFloatStateOf(3f) }
    var errorMsg by rememberSaveable(parentNode.id) { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Add Child Under ${parentNode.e} ${parentNode.n}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = emoji,
                        onValueChange = { emoji = it.take(4) },
                        label = { Text("Icon") },
                        singleLine = true,
                        shape = RoundedCornerShape(style.controlCorner),
                        modifier = Modifier.weight(0.28f)
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            errorMsg = null
                        },
                        label = { Text("Concept Title") },
                        isError = errorMsg != null,
                        singleLine = true,
                        shape = RoundedCornerShape(style.controlCorner),
                        modifier = Modifier.weight(0.72f)
                    )
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.labelSmall, color = style.danger)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MindMapEngine.SUPPORTED_NATURES.forEach { nt ->
                        CairnSelectChip(
                            label = nt,
                            selected = nature == nt,
                            onClick = { nature = nt },
                            isEmberHighlight = true
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MindMapEngine.SUPPORTED_IMPORTANCES.forEach { imp ->
                        CairnSelectChip(
                            label = imp,
                            selected = importance == imp,
                            onClick = { importance = imp },
                            isEmberHighlight = true
                        )
                    }
                }
                Text(
                    "Starting Mastery: ${mastery.roundToInt()} / 10",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                CairnSlider(value = mastery, onValueChange = { mastery = it }, valueRange = 0f..10f, steps = 9)
                OutlinedTextField(value = whyLearn, onValueChange = { whyLearn = it }, label = { Text("Why this matters (optional)") }, shape = RoundedCornerShape(style.controlCorner), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note (optional)") }, shape = RoundedCornerShape(style.controlCorner), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = anchor, onValueChange = { anchor = it }, label = { Text("If-Then Cue (optional)") }, shape = RoundedCornerShape(style.controlCorner), modifier = Modifier.fillMaxWidth())

                if (parentNode.p == "0") {
                    CairnSecondaryButton(
                        onClick = onOpenFullSkillEditor,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open Full Skill & Habit Editor", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel", style = MaterialTheme.typography.labelLarge)
                    }
                    CairnPrimaryButton(
                        onClick = {
                            val check = MindMapEngine.validateNodeTitle(title)
                            if (!check.valid) {
                                errorMsg = check.error
                            } else {
                                onSave(title, emoji, nature, importance, routineTime, whyLearn, note, anchor, mastery.roundToInt())
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Add Node", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun MoveMindMapNodeDialog(
    node: NodeItem,
    allNodes: List<NodeItem>,
    onDismiss: () -> Unit,
    onMove: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val validTargets = remember(node.id, allNodes) { MindMapEngine.listValidMoveTargets(allNodes, node.id) }
    var filterQuery by rememberSaveable(node.id) { mutableStateOf("") }
    val filteredTargets = remember(validTargets, filterQuery) {
        val q = filterQuery.trim().lowercase()
        if (q.isEmpty()) validTargets else validTargets.filter { it.n.lowercase().contains(q) }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Move ${node.e} ${node.n}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Choose a new parent branch. Your XP history stays intact and circular moves are blocked.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    label = { Text("Filter destination...") },
                    singleLine = true,
                    shape = RoundedCornerShape(style.controlCorner),
                    modifier = Modifier.fillMaxWidth()
                )
                if (node.p != "0") {
                    CairnSecondaryButton(
                        onClick = { onMove("0") },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Promote to Root Pillar", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (filteredTargets.isEmpty()) {
                    Text("No other valid parent nodes match.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                } else {
                    filteredTargets.forEach { target ->
                        Surface(
                            shape = RoundedCornerShape(style.controlCorner),
                            color = style.surfaceSunken,
                            border = BorderStroke(1.dp, style.line),
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(role = Role.Button) { onMove(target.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${target.e} ${target.n}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text,
                                    modifier = Modifier.weight(1f)
                                )
                                CairnTagBadge(text = if (target.p == "0") "Pillar" else target.nature)
                            }
                        }
                    }
                }
                CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Cancel", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateNodeRelationshipDialog(
    sourceNode: NodeItem,
    allNodes: List<NodeItem>,
    onDismiss: () -> Unit,
    onCreate: (targetId: String, relationLabel: String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var relationLabel by rememberSaveable(sourceNode.id) { mutableStateOf(MindMapEngine.DEFAULT_RELATION_LABELS.first()) }
    var targetSearch by rememberSaveable(sourceNode.id) { mutableStateOf("") }
    var selectedTargetId by rememberSaveable(sourceNode.id) { mutableStateOf<String?>(null) }

    val candidateTargets = remember(sourceNode.id, allNodes, targetSearch) {
        val q = targetSearch.trim().lowercase()
        allNodes
            .filter { it.id != sourceNode.id && it.isArchived != true }
            .filter { q.isEmpty() || it.n.lowercase().contains(q) }
            .sortedBy { it.n.lowercase() }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Cross-Link From ${sourceNode.e} ${sourceNode.n}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MindMapEngine.DEFAULT_RELATION_LABELS.forEach { preset ->
                        CairnSelectChip(
                            label = preset,
                            selected = relationLabel == preset,
                            onClick = { relationLabel = preset },
                            isEmberHighlight = true
                        )
                    }
                }
                OutlinedTextField(
                    value = relationLabel,
                    onValueChange = { relationLabel = it.take(40) },
                    label = { Text("Relationship Label") },
                    singleLine = true,
                    shape = RoundedCornerShape(style.controlCorner),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetSearch,
                    onValueChange = { targetSearch = it },
                    label = { Text("Search target concept...") },
                    singleLine = true,
                    shape = RoundedCornerShape(style.controlCorner),
                    modifier = Modifier.fillMaxWidth()
                )
                candidateTargets.take(25).forEach { target ->
                    val picked = selectedTargetId == target.id
                    Surface(
                        shape = RoundedCornerShape(style.controlCorner),
                        color = if (picked) style.emberSoft else style.surfaceSunken,
                        border = BorderStroke(if (picked) 1.5.dp else 1.dp, if (picked) style.ember else style.line),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.RadioButton) { selectedTargetId = target.id }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${target.e} ${target.n}", style = MaterialTheme.typography.bodyMedium, color = style.text, modifier = Modifier.weight(1f))
                            if (picked) Icon(CairnIcons.Check, contentDescription = "Selected", tint = style.emberText, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel", style = MaterialTheme.typography.labelLarge)
                    }
                    CairnPrimaryButton(
                        enabled = selectedTargetId != null,
                        onClick = { selectedTargetId?.let { onCreate(it, relationLabel) } },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Connect", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfirmDeleteMindMapNodeDialog(
    node: NodeItem,
    descendantCount: Int,
    onDismiss: () -> Unit,
    onArchive: () -> Unit,
    onDeletePermanent: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Remove ${node.e} ${node.n}?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = if (descendantCount > 0) {
                        "This branch contains $descendantCount nested node(s). Archive preserves XP history cleanly; Delete removes the branch (with Undo)."
                    } else {
                        "Archive preserves XP logs; Delete removes the node and its cross-links (with Undo)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                CairnPrimaryButton(
                    onClick = onArchive,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(CairnIcons.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Archive Safely", style = MaterialTheme.typography.labelLarge)
                }
                CairnSecondaryButton(
                    onClick = onDeletePermanent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(CairnIcons.Trash2, contentDescription = null, modifier = Modifier.size(16.dp), tint = style.danger)
                    Spacer(Modifier.width(6.dp))
                    Text("Delete Subtree", style = MaterialTheme.typography.labelLarge, color = style.danger)
                }
                CairnSecondaryButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancel", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun AccessibleMindMapNodePickerDialog(
    nodes: List<NodeItem>,
    includeArchived: Boolean,
    onDismiss: () -> Unit,
    onSelectNode: (NodeItem) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var query by rememberSaveable { mutableStateOf("") }
    val matching = remember(nodes, query, includeArchived) {
        val q = query.trim().lowercase()
        nodes
            .filter { includeArchived || it.isArchived != true }
            .filter { q.isEmpty() || it.n.lowercase().contains(q) || it.whyLearn?.lowercase()?.contains(q) == true }
            .sortedWith(compareBy<NodeItem> { if (it.p == "0") 0 else 1 }.thenBy { it.n.lowercase() })
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Find Concept Node",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Filter by name...") },
                    singleLine = true,
                    shape = RoundedCornerShape(style.controlCorner),
                    modifier = Modifier.fillMaxWidth()
                )
                if (matching.isEmpty()) {
                    Text("No concepts match \"$query\".", style = MaterialTheme.typography.bodySmall, color = style.text2)
                } else {
                    matching.take(50).forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(style.controlCorner),
                            color = style.surfaceSunken,
                            border = BorderStroke(1.dp, style.line),
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(role = Role.Button) { onSelectNode(item) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${item.e} ${item.n}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text,
                                    modifier = Modifier.weight(1f)
                                )
                                CairnTagBadge(text = if (item.p == "0") "Pillar" else "Lv ${item.masteryLevel ?: 5}/10")
                            }
                        }
                    }
                }
                CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Close", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SkillMetadataDialog(
    node: NodeItem,
    onDismiss: () -> Unit,
    onSave: (mastery: Int, why: String, benefits: String, deadline: String, anchor: String, emoji: String) -> Unit,
    onSaveFull: ((
        title: String,
        emoji: String,
        nature: String,
        importance: String,
        routineTime: String,
        note: String,
        why: String,
        benefits: String,
        deadline: String,
        anchor: String,
        mastery: Int
    ) -> Unit)? = null
) {
    val style = LocalSanctuaryStyle.current
    var title by rememberSaveable(node.id) { mutableStateOf(node.n) }
    var mastery by rememberSaveable(node.id) { mutableFloatStateOf((node.masteryLevel ?: 5).toFloat()) }
    var emoji by rememberSaveable(node.id) { mutableStateOf(node.e) }
    var nature by rememberSaveable(node.id) { mutableStateOf(node.nature) }
    var importance by rememberSaveable(node.id) { mutableStateOf(node.importance) }
    var routineTime by rememberSaveable(node.id) { mutableStateOf(node.routineTime ?: "anytime") }
    var note by rememberSaveable(node.id) { mutableStateOf(node.note ?: "") }
    var whyLearn by rememberSaveable(node.id) { mutableStateOf(node.whyLearn ?: "") }
    var lifeBenefits by rememberSaveable(node.id) { mutableStateOf(node.lifeBenefits ?: "") }
    var deadline by rememberSaveable(node.id) { mutableStateOf(node.targetDeadline ?: "") }
    var anchor by rememberSaveable(node.id) { mutableStateOf(node.ifThenAnchor ?: "") }
    var titleError by rememberSaveable(node.id) { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${node.e} ${node.n} — Edit Concept",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = emoji,
                        onValueChange = { emoji = it.take(4) },
                        label = { Text("Icon") },
                        singleLine = true,
                        shape = RoundedCornerShape(style.controlCorner),
                        modifier = Modifier.weight(0.28f)
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            titleError = null
                        },
                        label = { Text("Title") },
                        isError = titleError != null,
                        singleLine = true,
                        shape = RoundedCornerShape(style.controlCorner),
                        modifier = Modifier.weight(0.72f)
                    )
                }
                if (titleError != null) {
                    Text(titleError!!, style = MaterialTheme.typography.labelSmall, color = style.danger)
                }
                if (onSaveFull != null) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MindMapEngine.SUPPORTED_NATURES.forEach { nt ->
                            CairnSelectChip(
                                label = nt,
                                selected = nature == nt,
                                onClick = { nature = nt },
                                isEmberHighlight = true
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MindMapEngine.SUPPORTED_IMPORTANCES.forEach { imp ->
                            CairnSelectChip(
                                label = imp,
                                selected = importance == imp,
                                onClick = { importance = imp },
                                isEmberHighlight = true
                            )
                        }
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Notes & cues") }, shape = RoundedCornerShape(style.controlCorner), modifier = Modifier.fillMaxWidth())
                }
                Text(
                    "Mastery Level: ${mastery.roundToInt()} / 10",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily),
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                CairnSlider(value = mastery, onValueChange = { mastery = it }, valueRange = 0f..10f, steps = 9)
                OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("Target Date YYYY-MM-DD") }, singleLine = true, shape = RoundedCornerShape(style.controlCorner), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = whyLearn, onValueChange = { whyLearn = it }, label = { Text("Why It Matters") }, shape = RoundedCornerShape(style.controlCorner), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = lifeBenefits, onValueChange = { lifeBenefits = it }, label = { Text("Life Benefits") }, shape = RoundedCornerShape(style.controlCorner), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = anchor, onValueChange = { anchor = it }, label = { Text("If-Then Cue") }, shape = RoundedCornerShape(style.controlCorner), modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel", style = MaterialTheme.typography.labelLarge) }
                    CairnPrimaryButton(
                        onClick = {
                            if (onSaveFull != null) {
                                val check = MindMapEngine.validateNodeTitle(title)
                                if (!check.valid) {
                                    titleError = check.error
                                    return@CairnPrimaryButton
                                }
                                onSaveFull(title, emoji, nature, importance, routineTime, note, whyLearn, lifeBenefits, deadline, anchor, mastery.roundToInt())
                            } else {
                                onSave(mastery.roundToInt(), whyLearn, lifeBenefits, deadline, anchor, emoji)
                            }
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save", style = MaterialTheme.typography.labelLarge) }
                }
            }
        }
    }
}

private fun resolveMindMapPillarColor(
    pillarId: String,
    customHex: String?,
    isDarkSurface: Boolean
): Color {
    return when (customHex?.trim()?.uppercase()) {
        "#3D7A5A" -> CairnPillarBody
        "#4E6E8E" -> CairnPillarMind
        "#B86A36" -> CairnPillarBuild
        "#6E5A8A" -> CairnPillarLearn
        "#A65252" -> CairnPillarCare
        "#7B7870" -> CairnPillarFaith
        else -> when (pillarId) {
            "learn" -> CairnPillarLearn
            "build" -> CairnPillarBuild
            "body" -> CairnPillarBody
            "mind" -> CairnPillarMind
            "care" -> CairnPillarCare
            "faith" -> CairnPillarFaith
            else -> if (isDarkSurface) InkEmberDarkOk else CairnPillarBody
        }
    }
}
