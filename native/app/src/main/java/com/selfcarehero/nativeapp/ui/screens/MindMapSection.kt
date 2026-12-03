package com.selfcarehero.nativeapp.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.MindMapEngine
import com.selfcarehero.nativeapp.domain.MindMapLayoutPoint
import com.selfcarehero.nativeapp.domain.MindMapTreeBranch
import com.selfcarehero.nativeapp.domain.MindMapViewMode
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.theme.CairnFocusOrange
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
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MindMapOrbitalCanvasSection(
    appState: AppState,
    viewModel: SanctuaryViewModel,
    onAddSkillForPillar: (String) -> Unit,
    isStateLoading: Boolean = false,
    stateLoadError: String? = null,
    onOpenBackups: () -> Unit = { viewModel.setBackupHubOpen(true) }
) {
    val today = remember { DateTimeUtils.todayStr() }
    val undoStack by viewModel.mindMapUndoStack.collectAsState()
    val isDarkSurface = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val statusPassColor = if (isDarkSurface) InkEmberDarkOk else CairnStatusPass
    val statusWarnColor = if (isDarkSurface) InkEmberDarkWarn else CairnStatusWarn
    val relationshipAccent = if (isDarkSurface) InkEmberDarkEmber else CairnFocusOrange

    var viewModeId by rememberSaveable { mutableStateOf(MindMapViewMode.CANVAS.id) }
    val viewMode = MindMapViewMode.fromId(viewModeId)
    var pillarFilter by rememberSaveable { mutableStateOf("all") }
    var focusedBranchId by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var includeArchived by rememberSaveable { mutableStateOf(false) }

    var zoom by rememberSaveable { mutableFloatStateOf(1f) }
    var panX by rememberSaveable { mutableFloatStateOf(0f) }
    var panY by rememberSaveable { mutableFloatStateOf(0f) }
    var selectedNodeId by rememberSaveable { mutableStateOf<String?>(null) }
    var collapsedBranchIds by rememberSaveable { mutableStateOf(listOf<String>()) }
    var recoveryEpoch by rememberSaveable { mutableIntStateOf(0) }
    var canvasSizePx by remember { mutableStateOf(IntSize(960, 620)) }

    // Modal state stored as saveable IDs/flags so rotation preserves dialogs cleanly
    var showCreateRootDialog by rememberSaveable { mutableStateOf(false) }
    var addChildParentId by rememberSaveable { mutableStateOf<String?>(null) }
    var editDetailsNodeId by rememberSaveable { mutableStateOf<String?>(null) }
    var moveNodeId by rememberSaveable { mutableStateOf<String?>(null) }
    var linkSourceNodeId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmDeleteNodeId by rememberSaveable { mutableStateOf<String?>(null) }
    var showNodePickerDialog by rememberSaveable { mutableStateOf(false) }

    // 1. Loading state
    if (isStateLoading && stateLoadError == null) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(30.dp))
                Text(
                    text = "Loading Mind Map...",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Organizing pillars, skill branches, and node connections.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    // 2. Vault Error state
    if (stateLoadError != null) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Could not restore Mind Map",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = stateLoadError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { viewModel.retryLoadState() },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Retry")
                    }
                    OutlinedButton(
                        onClick = onOpenBackups,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Open Backups")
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

    val layoutBundleResult = remember(
        appState.nodes,
        appState.habitStacks,
        viewMode,
        pillarFilter,
        focusedBranchId,
        searchQuery,
        includeArchived,
        recoveryEpoch
    ) {
        runCatching {
            val layout = MindMapEngine.computeOrbitalLayout(
                nodes = appState.nodes,
                habitStacks = appState.habitStacks,
                viewMode = viewMode,
                rootPillarId = pillarFilter,
                focusedBranchId = focusedBranchId,
                searchQuery = searchQuery,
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
        val err = layoutBundleResult.exceptionOrNull()?.message ?: "Unable to render Mind Map graph cleanly."
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Mind Map Recovery",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            pillarFilter = "all"
                            focusedBranchId = null
                            searchQuery = ""
                            zoom = 1f
                            panX = 0f
                            panY = 0f
                            recoveryEpoch++
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Reset Map View")
                    }
                    if (undoStack.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { viewModel.undoLastMindMapChange() },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Undo Last Edit")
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

    // Auto-reset focus if focused node was deleted/archived away
    LaunchedEffect(focusedBranchId, appState.nodes, includeArchived) {
        val fid = focusedBranchId
        if (fid != null && appState.nodes.none { it.id == fid && (includeArchived || it.isArchived != true) }) {
            focusedBranchId = null
        }
    }

    fun resolveNodeColor(point: MindMapLayoutPoint): Color {
        return resolveMindMapPillarColor(point.pillarId, point.hexColor, isDarkSurface)
    }

    SanctuarySectionCard(
        title = "MIND MAP & SKILL CONSTELLATION",
        actionLabel = if (viewMode != MindMapViewMode.OUTLINE) "Fit View" else "+ Pillar",
        onAction = {
            if (viewMode != MindMapViewMode.OUTLINE) {
                val fit = MindMapEngine.computeFitToView(
                    points = layoutResult.nodes,
                    viewportWidthPx = canvasSizePx.width.toFloat().coerceAtLeast(360f),
                    viewportHeightPx = canvasSizePx.height.toFloat().coerceAtLeast(320f)
                )
                zoom = fit.zoom
                panX = fit.panX
                panY = fit.panY
            } else {
                showCreateRootDialog = true
            }
        }
    ) {
        // Summary strip
        Text(
            text = "${stats.rootCount} pillars • ${stats.activeNodeCount} nodes • ${stats.relationshipCount} links • ${stats.doneTodayCount} done today",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Top action row (>= 48.dp touch targets)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = { showCreateRootDialog = true },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("New Pillar", fontSize = 12.sp)
            }
            OutlinedButton(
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
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Child", fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = { showNodePickerDialog = true },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Find / Select", fontSize = 12.sp)
            }
            if (undoStack.isNotEmpty()) {
                OutlinedButton(
                    onClick = { viewModel.undoLastMindMapChange() },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Undo (${undoStack.size})", fontSize = 12.sp)
                }
            }
        }

        // View mode switcher (>= 48.dp targets + tab semantics)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MindMapViewMode.entries.forEach { mode ->
                val isSelected = viewMode == mode
                FilterChip(
                    selected = isSelected,
                    onClick = { viewModeId = mode.id },
                    label = { Text(mode.label, fontSize = 12.sp) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .semantics {
                            role = Role.Tab
                            selected = isSelected
                        }
                )
            }
            if (stats.archivedCount > 0) {
                FilterChip(
                    selected = includeArchived,
                    onClick = { includeArchived = !includeArchived },
                    label = {
                        Text(
                            if (includeArchived) "Showing Archived (${stats.archivedCount})" else "Archived (${stats.archivedCount})",
                            fontSize = 12.sp
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        // Search input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Search nodes, notes, anchors...") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { searchQuery = "" },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear search")
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {}),
            modifier = Modifier.fillMaxWidth()
        )

        // Focus branch banner
        if (focusedBranchNode != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, statusPassColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Focused branch: ${focusedBranchNode.e} ${focusedBranchNode.n}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            focusedBranchId = null
                            zoom = 1f
                            panX = 0f
                            panY = 0f
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Exit Focus", fontSize = 11.sp)
                    }
                }
            }
        }

        // Root Pillar filter strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = pillarFilter == "all" && focusedBranchId == null,
                onClick = {
                    pillarFilter = "all"
                    focusedBranchId = null
                    zoom = 1f
                    panX = 0f
                    panY = 0f
                },
                label = { Text("All Pillars", fontSize = 12.sp) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
            rootPillars.forEach { pillar ->
                val active = pillarFilter == pillar.id && focusedBranchId == null
                FilterChip(
                    selected = active,
                    onClick = {
                        pillarFilter = pillar.id
                        focusedBranchId = null
                        zoom = 1f
                        panX = 0f
                        panY = 0f
                    },
                    label = { Text("${pillar.e} ${pillar.n}", fontSize = 12.sp, maxLines = 1) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        // First-use Empty or Filtered-Empty States
        if (stats.activeNodeCount == 0 && !includeArchived) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Your Mind Map is empty",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Create your first Root Pillar (such as Focus, Health, or Craft), then branch out skills, habits, and cross-node links.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { showCreateRootDialog = true },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("+ Create First Pillar")
                    }
                }
            }
        } else if (outlineBranches.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "No matching Mind Map nodes",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = if (searchQuery.isNotBlank()) "No nodes match \"$searchQuery\"." else "No active nodes in the selected pillar filter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            searchQuery = ""
                            pillarFilter = "all"
                            focusedBranchId = null
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Clear Filters")
                    }
                }
            }
        } else if (viewMode == MindMapViewMode.OUTLINE) {
            val doneIds = remember(appState.ev, today) {
                appState.ev.filter { it.d == today && it.c > 0 }.map { it.n }.toSet()
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                outlineBranches.forEachIndexed { idx, branch ->
                    OutlineMindMapBranchRow(
                        branch = branch,
                        siblingIndex = idx,
                        siblingTotal = outlineBranches.size,
                        selectedNodeId = selectedNodeId,
                        collapsedIds = collapsedBranchIds.toSet(),
                        doneTodayIds = doneIds,
                        statusPassColor = statusPassColor,
                        onToggleCollapse = { nodeId ->
                            collapsedBranchIds = if (nodeId in collapsedBranchIds) {
                                collapsedBranchIds - nodeId
                            } else {
                                collapsedBranchIds + nodeId
                            }
                        },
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
            // 2D Orbital Canvas & Radial Orbit with accessible non-gesture fallbacks & zero per-frame Paint allocation
            if (layoutResult.isClippedForSafety) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, statusWarnColor)
                ) {
                    Text(
                        text = "Canvas safely shows ${layoutResult.nodes.size} of ${layoutResult.totalVisibleNodes} nodes. Filter by pillar, focus a branch, or use Outline Tree to see every branch.",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusWarnColor,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            val bgColor = MaterialTheme.colorScheme.surfaceVariant
            val ringColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            val selectionRingColor = MaterialTheme.colorScheme.onSurface
            val textColorInt = MaterialTheme.colorScheme.onSurface.toArgb()

            val emojiPaint = remember {
                Paint().apply {
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                }
            }
            val labelPaint = remember {
                Paint().apply {
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
            }
            val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 10f)) }
            val relDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(14f, 8f)) }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(bgColor)
                    .onSizeChanged { canvasSizePx = it }
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(layoutResult.nodes) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                zoom = (zoom * gestureZoom).coerceIn(0.42f, 2.5f)
                                panX += pan.x
                                panY += pan.y
                            }
                        }
                        .pointerInput(layoutResult.nodes, zoom, panX, panY) {
                            detectTapGestures { tapOffset ->
                                val cx = size.width / 2f + panX
                                val cy = size.height / 2f + panY
                                val hit = layoutResult.nodes.lastOrNull { pt ->
                                    val sx = cx + pt.x * zoom
                                    val sy = cy + pt.y * zoom
                                    hypot(tapOffset.x - sx, tapOffset.y - sy) <= (pt.radius * zoom + 20f)
                                }
                                if (hit?.nodeItem != null) {
                                    selectedNodeId = hit.nodeItem.id
                                }
                            }
                        }
                ) {
                    val cx = size.width / 2f + panX
                    val cy = size.height / 2f + panY

                    listOf(95f, 175f, 265f).forEach { r ->
                        drawCircle(
                            color = ringColor,
                            radius = r * zoom,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.5f, pathEffect = dashEffect)
                        )
                    }

                    // Hierarchy edges
                    layoutResult.edges.forEach { edge ->
                        val edgeColor = if (edge.kind == "relationship") {
                            relationshipAccent.copy(alpha = 0.85f)
                        } else {
                            resolveMindMapPillarColor(edge.colorKey, null, isDarkSurface).copy(alpha = 0.55f)
                        }
                        drawLine(
                            color = edgeColor,
                            start = Offset(cx + edge.fromX * zoom, cy + edge.fromY * zoom),
                            end = Offset(cx + edge.toX * zoom, cy + edge.toY * zoom),
                            strokeWidth = if (edge.kind == "relationship") max(2f, 2.8f * zoom) else max(1.5f, 2.2f * zoom),
                            pathEffect = if (edge.kind == "relationship") relDashEffect else null
                        )
                    }

                    labelPaint.color = textColorInt

                    layoutResult.nodes.forEach { pt ->
                        val sx = cx + pt.x * zoom
                        val sy = cy + pt.y * zoom
                        val r = pt.radius * zoom
                        val isSelected = selectedNodeId == pt.id
                        val nodeColor = resolveNodeColor(pt)
                        val isArchivedNode = pt.nodeItem?.isArchived == true

                        drawCircle(
                            color = when {
                                isSelected -> nodeColor.copy(alpha = 0.88f)
                                isArchivedNode -> nodeColor.copy(alpha = 0.12f)
                                else -> nodeColor.copy(alpha = 0.25f)
                            },
                            radius = r,
                            center = Offset(sx, sy)
                        )
                        drawCircle(
                            color = if (isSelected) selectionRingColor else nodeColor,
                            radius = r,
                            center = Offset(sx, sy),
                            style = Stroke(width = if (isSelected) 4.5f else 2f)
                        )

                        emojiPaint.textSize = (r * 0.85f).coerceIn(14f, 42f)
                        drawContext.canvas.nativeCanvas.drawText(
                            pt.emoji,
                            sx,
                            sy + emojiPaint.textSize * 0.34f,
                            emojiPaint
                        )

                        // Declutter dense outer labels cleanly unless zoomed in or selected
                        val shouldDrawLabel = pt.depth <= 1 || isSelected || zoom >= 0.78f || layoutResult.nodes.size <= 24
                        if (shouldDrawLabel) {
                            labelPaint.textSize = (16f * zoom).coerceIn(12f, 24f)
                            drawContext.canvas.nativeCanvas.drawText(
                                pt.label.take(16),
                                sx,
                                sy + r + labelPaint.textSize + 4f,
                                labelPaint
                            )
                        }
                    }
                }
            }

            // Accessible Non-Gesture Pan, Zoom & Fit Controls (>= 48.dp touch targets)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { zoom = (zoom - 0.18f).coerceAtLeast(0.42f) },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out", modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = "${(zoom * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        IconButton(
                            onClick = { zoom = (zoom + 0.18f).coerceAtMost(2.5f) },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in", modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                val fit = MindMapEngine.computeFitToView(
                                    points = layoutResult.nodes,
                                    viewportWidthPx = canvasSizePx.width.toFloat().coerceAtLeast(360f),
                                    viewportHeightPx = canvasSizePx.height.toFloat().coerceAtLeast(320f)
                                )
                                zoom = fit.zoom
                                panX = fit.panX
                                panY = fit.panY
                            },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.FitScreen, contentDescription = "Fit map to screen", modifier = Modifier.size(18.dp))
                        }
                        if (selectedNodeId != null) {
                            IconButton(
                                onClick = {
                                    val centered = MindMapEngine.computeCenterOnNode(layoutResult.nodes, selectedNodeId!!, zoom)
                                    if (centered != null) {
                                        zoom = centered.zoom
                                        panX = centered.panX
                                        panY = centered.panY
                                    }
                                },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(Icons.Default.CenterFocusStrong, contentDescription = "Center on selected node", modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(
                            onClick = { zoom = 1f; panX = 0f; panY = 0f },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset zoom and pan", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Non-gesture directional pan controls
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { panX += 56f },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Pan left", modifier = Modifier.size(20.dp))
                        }
                        IconButton(
                            onClick = { panY += 56f },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Pan up", modifier = Modifier.size(20.dp))
                        }
                        IconButton(
                            onClick = { panY -= 56f },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Pan down", modifier = Modifier.size(20.dp))
                        }
                        IconButton(
                            onClick = { panX -= 56f },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Pan right", modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        // Selected Node Inspector Card
        if (selectedNode != null) {
            val isArchivedNode = selectedNode.isArchived == true
            val parentBreadcrumb = remember(selectedNode.id, appState.nodes) {
                MindMapEngine.buildParentBreadcrumb(appState.nodes, selectedNode.id)
            }
            val directDescendants = remember(selectedNode.id, appState.nodes) {
                MindMapEngine.collectDescendantIds(appState.nodes, selectedNode.id, includeArchived = false).size
            }
            val relationships = remember(selectedNode.id, appState.nodes, appState.habitStacks, includeArchived) {
                MindMapEngine.getRelationshipsForNode(selectedNode.id, appState.nodes, appState.habitStacks, includeArchived)
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${selectedNode.e} ${selectedNode.n}",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                text = "$parentBreadcrumb • ${selectedNode.nature} • ${selectedNode.importance} • $directDescendants nested" +
                                    if (isArchivedNode) " • Archived" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isArchivedNode) {
                            OutlinedButton(
                                onClick = { viewModel.archiveMindMapSubtree(selectedNode.id, archived = false) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Unarchive, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Restore", fontSize = 11.sp)
                            }
                        }
                    }

                    if (!selectedNode.whyLearn.isNullOrBlank()) {
                        Text("Why: ${selectedNode.whyLearn}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (!selectedNode.note.isNullOrBlank()) {
                        Text("Note: ${selectedNode.note}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!selectedNode.ifThenAnchor.isNullOrBlank()) {
                        Text("Anchor: ${selectedNode.ifThenAnchor}", style = MaterialTheme.typography.labelSmall, color = statusPassColor)
                    }
                    if (!selectedNode.targetDeadline.isNullOrBlank()) {
                        Text("Deadline: ${selectedNode.targetDeadline}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }

                    // Action buttons (>= 48.dp)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { editDetailsNodeId = selectedNode.id },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit", fontSize = 11.sp)
                        }
                        if (!isArchivedNode) {
                            OutlinedButton(
                                onClick = { addChildParentId = selectedNode.id },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Child", fontSize = 11.sp)
                            }
                            OutlinedButton(
                                onClick = { moveNodeId = selectedNode.id },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.DriveFileMove, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Move", fontSize = 11.sp)
                            }
                            OutlinedButton(
                                onClick = { linkSourceNodeId = selectedNode.id },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Link", fontSize = 11.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    focusedBranchId = if (focusedBranchId == selectedNode.id) null else selectedNode.id
                                    zoom = 1f
                                    panX = 0f
                                    panY = 0f
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(if (focusedBranchId == selectedNode.id) "Unfocus" else "Focus Branch", fontSize = 11.sp)
                            }
                        }
                        OutlinedButton(
                            onClick = { confirmDeleteNodeId = selectedNode.id },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Remove", fontSize = 11.sp)
                        }
                    }

                    // Mastery slider for non-root skills
                    if (selectedNode.p != "0" && !isArchivedNode) {
                        var masteryDraft by remember(selectedNode.id, selectedNode.masteryLevel) {
                            mutableFloatStateOf((selectedNode.masteryLevel ?: 5).toFloat())
                        }
                        Text(
                            text = "Mastery Level: ${masteryDraft.roundToInt()} / 10",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Slider(
                            value = masteryDraft,
                            onValueChange = { masteryDraft = it },
                            onValueChangeFinished = {
                                viewModel.updateNodeMasteryAndMeta(selectedNode.id, masteryDraft.roundToInt())
                            },
                            valueRange = 0f..10f,
                            steps = 9
                        )
                    }

                    // Relationships section
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "NODE RELATIONSHIPS (${relationships.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() }
                        )
                        if (!isArchivedNode) {
                            OutlinedButton(
                                onClick = { linkSourceNodeId = selectedNode.id },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("+ Connect Node", fontSize = 11.sp)
                            }
                        }
                    }
                    if (relationships.isEmpty()) {
                        Text(
                            text = "No cross-node connections yet. Connect this node to a supporting habit or prerequisite.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        relationships.forEach { rel ->
                            val other = if (rel.direction == "outgoing") rel.targetNode else rel.sourceNode
                            val arrow = if (rel.direction == "outgoing") "→" else "←"
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface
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
                                            text = "$arrow ${other?.e ?: "🔗"} ${other?.n ?: "Unknown"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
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
                                            Icons.Default.Delete,
                                            contentDescription = "Remove relationship with ${other?.n ?: "node"}",
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.error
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

    // Dialog 4: Move / Re-parent Node (with cycle guard)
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

    // Dialog 5: Create Relationship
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

    // Dialog 6: Confirm Archive or Permanent Delete Subtree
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

    // Dialog 7: Accessible Node Picker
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
}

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
    val node = branch.node
    val isSelected = selectedNodeId == node.id
    val isCollapsed = node.id in collapsedIds
    val isRoot = node.p == "0"
    val isArchived = node.isArchived == true
    val isDoneToday = node.id in doneTodayIds
    val indentDp = (branch.depth.coerceAtMost(4) * 10).dp

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        ),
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
                            imageVector = if (isCollapsed) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                            contentDescription = if (isCollapsed) "Expand ${node.n}" else "Collapse ${node.n}"
                        )
                    }
                }
                if (!isRoot && !isArchived) {
                    OutlinedButton(
                        onClick = { onToggleDone(node.id) },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = if (isDoneToday) "Unmark ${node.n} today" else "Mark ${node.n} done today",
                            tint = if (isDoneToday) statusPassColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${node.e} ${node.n}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isRoot) FontWeight.Bold else FontWeight.SemiBold,
                        textDecoration = if (isDoneToday) TextDecoration.LineThrough else null,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${node.nature} • Lv ${node.masteryLevel ?: 5}/10" +
                            (if (branch.descendantCount > 0) " • ${branch.descendantCount} nested" else "") +
                            (if (isArchived) " • Archived" else ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (siblingIndex > 0 && !isArchived) {
                    IconButton(
                        onClick = { onReorder(node.id, "up") },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move ${node.n} up", modifier = Modifier.size(18.dp))
                    }
                }
                if (siblingIndex < siblingTotal - 1 && !isArchived) {
                    IconButton(
                        onClick = { onReorder(node.id, "down") },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move ${node.n} down", modifier = Modifier.size(18.dp))
                    }
                }
                if (!isArchived) {
                    IconButton(
                        onClick = { onAddChild(node.id) },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add child under ${node.n}", modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = { onMove(node.id) },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.DriveFileMove, contentDescription = "Move ${node.n}", modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = { onLink(node.id) },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Link, contentDescription = "Link ${node.n}", modifier = Modifier.size(18.dp))
                    }
                } else {
                    OutlinedButton(
                        onClick = { onRestore(node.id) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Restore", fontSize = 11.sp)
                    }
                }
                IconButton(
                    onClick = { onEdit(node.id) },
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit ${node.n}", modifier = Modifier.size(18.dp))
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
private fun CreateRootPillarDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, emoji: String, colorHex: String, description: String) -> Unit
) {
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
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "New Mind Map Root Pillar",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = emoji,
                        onValueChange = { emoji = it.take(4) },
                        label = { Text("Icon") },
                        singleLine = true,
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
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        modifier = Modifier.weight(0.72f)
                    )
                }
                if (validationError != null) {
                    Text(validationError!!, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Purpose (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Pillar Accent", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    paletteColors.forEachIndexed { idx, col ->
                        val active = idx == selectedColorIdx
                        Surface(
                            shape = CircleShape,
                            color = col,
                            border = BorderStroke(if (active) 3.dp else 1.dp, MaterialTheme.colorScheme.onSurface),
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
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val check = MindMapEngine.validateNodeTitle(title)
                            if (!check.valid) {
                                validationError = check.error
                            } else {
                                onSave(title, emoji, MindMapEngine.DEFAULT_ROOT_COLORS[selectedColorIdx], description)
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("Create")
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
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Add Child Under ${parentNode.e} ${parentNode.n}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = emoji,
                        onValueChange = { emoji = it.take(4) },
                        label = { Text("Icon") },
                        singleLine = true,
                        modifier = Modifier.weight(0.28f)
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            errorMsg = null
                        },
                        label = { Text("Node Title") },
                        isError = errorMsg != null,
                        singleLine = true,
                        modifier = Modifier.weight(0.72f)
                    )
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MindMapEngine.SUPPORTED_NATURES.forEach { nt ->
                        FilterChip(
                            selected = nature == nt,
                            onClick = { nature = nt },
                            label = { Text(nt, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MindMapEngine.SUPPORTED_IMPORTANCES.forEach { imp ->
                        FilterChip(
                            selected = importance == imp,
                            onClick = { importance = imp },
                            label = { Text(imp, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Text("Starting Mastery: ${mastery.roundToInt()} / 10", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Slider(value = mastery, onValueChange = { mastery = it }, valueRange = 0f..10f, steps = 9)
                OutlinedTextField(value = whyLearn, onValueChange = { whyLearn = it }, label = { Text("Why this matters (optional)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note (optional)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = anchor, onValueChange = { anchor = it }, label = { Text("If-Then Anchor (optional)") }, modifier = Modifier.fillMaxWidth())

                if (parentNode.p == "0") {
                    OutlinedButton(
                        onClick = onOpenFullSkillEditor,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("Open Full Skill & Habit Editor")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val check = MindMapEngine.validateNodeTitle(title)
                            if (!check.valid) {
                                errorMsg = check.error
                            } else {
                                onSave(title, emoji, nature, importance, routineTime, whyLearn, note, anchor, mastery.roundToInt())
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("Add Node")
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
    val validTargets = remember(node.id, allNodes) { MindMapEngine.listValidMoveTargets(allNodes, node.id) }
    var filterQuery by rememberSaveable(node.id) { mutableStateOf("") }
    val filteredTargets = remember(validTargets, filterQuery) {
        val q = filterQuery.trim().lowercase()
        if (q.isEmpty()) validTargets else validTargets.filter { it.n.lowercase().contains(q) }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Move ${node.e} ${node.n}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Choose a new parent branch. Circular parent loops are automatically prevented, and your XP history stays intact.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    label = { Text("Filter destination...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (node.p != "0") {
                    OutlinedButton(
                        onClick = { onMove("0") },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("Promote to Top-Level Pillar")
                    }
                }
                if (filteredTargets.isEmpty()) {
                    Text("No other valid parent nodes match.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    filteredTargets.forEach { target ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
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
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (target.p == "0") "Pillar" else target.nature,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Cancel")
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
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Connect From ${sourceNode.e} ${sourceNode.n}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MindMapEngine.DEFAULT_RELATION_LABELS.forEach { preset ->
                        FilterChip(
                            selected = relationLabel == preset,
                            onClick = { relationLabel = preset },
                            label = { Text(preset, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = relationLabel,
                    onValueChange = { relationLabel = it.take(40) },
                    label = { Text("Relationship Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetSearch,
                    onValueChange = { targetSearch = it },
                    label = { Text("Search target node...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                candidateTargets.take(25).forEach { target ->
                    val picked = selectedTargetId == target.id
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (picked) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (picked) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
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
                            Text("${target.e} ${target.n}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            if (picked) Icon(Icons.Default.Check, contentDescription = "Selected")
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("Cancel")
                    }
                    Button(
                        enabled = selectedTargetId != null,
                        onClick = { selectedTargetId?.let { onCreate(it, relationLabel) } },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("Connect")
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
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Remove ${node.e} ${node.n}?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = if (descendantCount > 0) {
                        "This branch has $descendantCount nested child node(s). Archive keeps all XP history intact and can be restored anytime; Delete removes the nodes and links (with Undo)."
                    } else {
                        "Archive hides this node safely while keeping XP logs; Delete removes it from your Mind Map (with Undo)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onArchive,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Archive Safely")
                }
                OutlinedButton(
                    onClick = onDeletePermanent,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete Subtree")
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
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
    var query by rememberSaveable { mutableStateOf("") }
    val matching = remember(nodes, query, includeArchived) {
        val q = query.trim().lowercase()
        nodes
            .filter { includeArchived || it.isArchived != true }
            .filter { q.isEmpty() || it.n.lowercase().contains(q) || it.whyLearn?.lowercase()?.contains(q) == true }
            .sortedWith(compareBy<NodeItem> { if (it.p == "0") 0 else 1 }.thenBy { it.n.lowercase() })
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Select Mind Map Node",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Filter by name...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (matching.isEmpty()) {
                    Text("No nodes match \"$query\".", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    matching.take(50).forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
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
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (item.p == "0") "Pillar" else "Lv ${item.masteryLevel ?: 5}/10",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Close")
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
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${node.e} ${node.n} — Edit Node",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = emoji,
                        onValueChange = { emoji = it.take(4) },
                        label = { Text("Icon") },
                        singleLine = true,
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
                        modifier = Modifier.weight(0.72f)
                    )
                }
                if (titleError != null) {
                    Text(titleError!!, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
                if (onSaveFull != null) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MindMapEngine.SUPPORTED_NATURES.forEach { nt ->
                            FilterChip(
                                selected = nature == nt,
                                onClick = { nature = nt },
                                label = { Text(nt, fontSize = 11.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MindMapEngine.SUPPORTED_IMPORTANCES.forEach { imp ->
                            FilterChip(
                                selected = importance == imp,
                                onClick = { importance = imp },
                                label = { Text(imp, fontSize = 11.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Notes & cues") }, modifier = Modifier.fillMaxWidth())
                }
                Text("Mastery Level: ${mastery.roundToInt()} / 10", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Slider(value = mastery, onValueChange = { mastery = it }, valueRange = 0f..10f, steps = 9)
                OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("Target Deadline YYYY-MM-DD") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = whyLearn, onValueChange = { whyLearn = it }, label = { Text("Why Learn") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = lifeBenefits, onValueChange = { lifeBenefits = it }, label = { Text("Life Benefits") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = anchor, onValueChange = { anchor = it }, label = { Text("If-Then Anchor Cue") }, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (onSaveFull != null) {
                                val check = MindMapEngine.validateNodeTitle(title)
                                if (!check.valid) {
                                    titleError = check.error
                                    return@Button
                                }
                                onSaveFull(title, emoji, nature, importance, routineTime, note, whyLearn, lifeBenefits, deadline, anchor, mastery.roundToInt())
                            } else {
                                onSave(mastery.roundToInt(), whyLearn, lifeBenefits, deadline, anchor, emoji)
                            }
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Save") }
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
