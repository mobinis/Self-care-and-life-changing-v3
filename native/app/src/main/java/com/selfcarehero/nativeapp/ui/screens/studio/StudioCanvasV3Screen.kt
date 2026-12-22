package com.selfcarehero.nativeapp.ui.screens.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.selfcarehero.nativeapp.ui.components.CairnProgressTrack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.WholeAppControlRegistry
import com.selfcarehero.nativeapp.domain.harness.AgentRolePreset
import com.selfcarehero.nativeapp.domain.harness.KeylessExternalBridge
import com.selfcarehero.nativeapp.domain.harness.McpProtocolKernel
import com.selfcarehero.nativeapp.domain.harness.UniversalToolCallParser
import com.selfcarehero.nativeapp.plugins.studio.StudioActionBinding
import com.selfcarehero.nativeapp.plugins.studio.StudioActionKind
import com.selfcarehero.nativeapp.plugins.studio.StudioBlueprintEngine
import com.selfcarehero.nativeapp.plugins.studio.StudioNode
import com.selfcarehero.nativeapp.plugins.studio.StudioNodeCategory
import com.selfcarehero.nativeapp.plugins.studio.StudioNodeKind
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabItem
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabStrip
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnSwitch
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.setPendingAgentPromptDraft
import com.selfcarehero.nativeapp.ui.stagePluginV2DraftForReview
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.updatePluginV2BuilderDraft
import com.selfcarehero.nativeapp.ui.updateStudioEditorState
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private enum class StudioPane(val id: String, val label: String) {
    CANVAS("canvas", "Canvas"),
    PALETTE("palette", "Palette"),
    INSPECT("inspect", "Inspect"),
    PREVIEW("preview", "Preview"),
    CODE("code", "Code")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioCanvasV3Screen(
    viewModel: SanctuaryViewModel,
    onOpenManager: () -> Unit,
    onOpenAiHub: () -> Unit = {},
    onSwitchToLegacy: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    val pluginV2Registry by viewModel.pluginV2Registry.collectAsState()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    val editorState by viewModel.studioEditorState.collectAsState()
    var activePane by rememberSaveable { mutableStateOf(StudioPane.CANVAS.id) }
    var showTemplatesDialog by remember { mutableStateOf(false) }
    var showAddScreenDialog by remember { mutableStateOf(false) }
    var newScreenName by rememberSaveable { mutableStateOf("") }
    var paletteQuery by rememberSaveable { mutableStateOf("") }
    var paletteCategory by rememberSaveable { mutableStateOf("all") }
    var pasteBlueprintText by rememberSaveable { mutableStateOf("") }
    var blueprintError by rememberSaveable { mutableStateOf<String?>(null) }
    var lastToolOutput by rememberSaveable { mutableStateOf<String?>(null) }
    val density = LocalDensity.current
    val dragSlotHeightPx = with(density) { 96.dp.toPx() }.coerceAtLeast(1f)

    // Interactive preview runtime values
    val previewStateValues = remember { mutableStateMapOf<String, String>() }

    // Drag-to-reorder state for top-level canvas items
    var draggingNodeId by remember { mutableStateOf<String?>(null) }
    var dragAccumulatedY by remember { mutableFloatStateOf(0f) }

    val pluginSpecs = remember(pluginV2Registry) {
        McpProtocolKernel.extractPluginToolSpecs(pluginV2Registry)
    }
    val grantedCaps = remember(pluginV2Registry) {
        pluginV2Registry.associate { it.pluginId to it.grantedCapabilities.toSet() }
    }
    val allMcpTools = remember(pluginSpecs, grantedCaps) {
        McpProtocolKernel.listAllTools(pluginSpecs = pluginSpecs, grantedCapsByPlugin = grantedCaps, includeDisabledPlugins = false)
    }

    val screen = editorState.activeScreen
    val selectedNode = remember(editorState.project, editorState.activeScreenId, editorState.selectedNodeId) {
        screen?.let { StudioBlueprintEngine.findNode(it.nodes, editorState.selectedNodeId) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg)
            .imePadding()
    ) {
        // === TOP WORKBENCH BAR ===
        val deepPal = style.categoryPalette("deep-work")
        Surface(
            color = style.surface,
            border = BorderStroke(1.dp, deepPal.border),
            shape = RoundedCornerShape(style.cardCorner),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CairnSectionTitle(
                        title = editorState.project.name,
                        subtitle = "${editorState.project.screens.size} screen(s) · ${StudioBlueprintEngine.countNodes(screen?.nodes.orEmpty())} blocks",
                        categoryKey = "deep-work",
                        icon = CairnIcons.LayoutGrid,
                        badgeText = "Studio V3",
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { viewModel.updateStudioEditorState(StudioBlueprintEngine.undo(editorState)) },
                            enabled = editorState.undoStack.isNotEmpty(),
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                CairnIcons.ChevronLeft,
                                contentDescription = "Undo",
                                tint = if (editorState.undoStack.isNotEmpty()) style.text else style.text3,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { viewModel.updateStudioEditorState(StudioBlueprintEngine.redo(editorState)) },
                            enabled = editorState.redoStack.isNotEmpty(),
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                CairnIcons.ChevronRight,
                                contentDescription = "Redo",
                                tint = if (editorState.redoStack.isNotEmpty()) style.text else style.text3,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Multi-screen tabs + Templates + Hub actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    editorState.project.screens.forEach { scr ->
                        CairnSelectChip(
                            label = scr.title,
                            selected = scr.id == editorState.activeScreenId,
                            categoryKey = "systems",
                            onClick = {
                                viewModel.updateStudioEditorState(StudioBlueprintEngine.selectScreen(editorState, scr.id))
                                lastToolOutput = null
                            }
                        )
                    }
                    CairnSelectChip(
                        label = "+ Screen",
                        selected = false,
                        categoryKey = "health",
                        onClick = { showAddScreenDialog = true }
                    )
                    CairnSelectChip(
                        label = "Templates",
                        selected = false,
                        categoryKey = "joy",
                        onClick = { showTemplatesDialog = true }
                    )
                    CairnSelectChip(
                        label = "Plugins Hub",
                        selected = false,
                        categoryKey = "learning",
                        onClick = onOpenManager
                    )
                }

                // Primary 5-pane workbench switcher
                val studioTabs = remember {
                    listOf(
                        CairnDomainTabItem(StudioPane.CANVAS.id, "Canvas", "systems", CairnIcons.LayoutGrid),
                        CairnDomainTabItem(StudioPane.PALETTE.id, "Palette", "joy", CairnIcons.Palette),
                        CairnDomainTabItem(StudioPane.INSPECT.id, "Inspect", "learning", CairnIcons.SlidersHorizontal),
                        CairnDomainTabItem(StudioPane.PREVIEW.id, "Preview", "deep-work", CairnIcons.Play),
                        CairnDomainTabItem(StudioPane.CODE.id, "Code", "rest", CairnIcons.Code2)
                    )
                }
                CairnDomainTabStrip(
                    items = studioTabs,
                    selectedValue = activePane,
                    onSelect = { activePane = it }
                )
            }
        }

        // === ACTIVE WORKBENCH BODY ===
        when (StudioPane.entries.firstOrNull { it.id == activePane } ?: StudioPane.CANVAS) {
            StudioPane.CANVAS -> {
                val rootNodes = screen?.nodes.orEmpty()
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (rootNodes.isEmpty()) {
                        item {
                            CairnCard {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Empty screen", style = MaterialTheme.typography.titleSmall, color = style.text)
                                    Text(
                                        "Add cards, KPI metrics, forms, timers, or direct AI & MCP tool buttons.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = style.text2
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CairnPrimaryButton(onClick = { activePane = StudioPane.PALETTE.id }) {
                                            Text("Open Palette")
                                        }
                                        CairnSecondaryButton(onClick = { showTemplatesDialog = true }) {
                                            Text("Pick Template")
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        item {
                            Text(
                                "Long-press & drag any block to reorder, or use quick buttons.",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text3,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                        itemsIndexed(rootNodes, key = { _, n -> n.id }) { idx, node ->
                            val isDragging = draggingNodeId == node.id
                            StudioCanvasNodeCard(
                                node = node,
                                depth = 0,
                                selectedId = editorState.selectedNodeId,
                                indexLabel = "${idx + 1}",
                                modifier = Modifier
                                    .zIndex(if (isDragging) 10f else 0f)
                                    .graphicsLayer {
                                        if (isDragging) {
                                            translationY = dragAccumulatedY
                                            scaleX = 1.02f
                                            scaleY = 1.02f
                                            alpha = 0.94f
                                        }
                                    }
                                    .pointerInput(node.id, rootNodes.size) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                draggingNodeId = node.id
                                                dragAccumulatedY = 0f
                                            },
                                            onDragEnd = {
                                                val shiftSlots = (dragAccumulatedY / dragSlotHeightPx).toInt()
                                                if (shiftSlots != 0) {
                                                    val latest = viewModel.studioEditorState.value
                                                    val curIdx = latest.activeScreen?.nodes?.indexOfFirst { it.id == node.id } ?: idx
                                                    viewModel.updateStudioEditorState(
                                                        StudioBlueprintEngine.moveRootNodeToIndex(
                                                            latest,
                                                            node.id,
                                                            curIdx + shiftSlots
                                                        )
                                                    )
                                                }
                                                draggingNodeId = null
                                                dragAccumulatedY = 0f
                                            },
                                            onDragCancel = {
                                                draggingNodeId = null
                                                dragAccumulatedY = 0f
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragAccumulatedY += dragAmount.y
                                            }
                                        )
                                    },
                                onSelect = { id ->
                                    viewModel.updateStudioEditorState(editorState.copy(selectedNodeId = id))
                                    activePane = StudioPane.INSPECT.id
                                },
                                onMoveUp = { id -> viewModel.updateStudioEditorState(StudioBlueprintEngine.moveNodeDelta(editorState, id, -1)) },
                                onMoveDown = { id -> viewModel.updateStudioEditorState(StudioBlueprintEngine.moveNodeDelta(editorState, id, 1)) },
                                onDuplicate = { id -> viewModel.updateStudioEditorState(StudioBlueprintEngine.duplicateNode(editorState, id)) },
                                onDelete = { id -> viewModel.updateStudioEditorState(StudioBlueprintEngine.deleteNode(editorState, id)) },
                                onAddChild = { containerId ->
                                    viewModel.updateStudioEditorState(editorState.copy(selectedNodeId = containerId))
                                    activePane = StudioPane.PALETTE.id
                                }
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CairnPrimaryButton(
                                onClick = { activePane = StudioPane.PALETTE.id },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("+ Add Block")
                            }
                            CairnSecondaryButton(
                                onClick = {
                                    val compiled = StudioBlueprintEngine.toPluginWorkspaceV2Package(editorState.project)
                                    viewModel.updatePluginV2BuilderDraft { compiled }
                                    viewModel.stagePluginV2DraftForReview(compiled)
                                    viewModel.showToast("Staged '${compiled.name}' for permission review")
                                    onOpenManager()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Install Plugin")
                            }
                        }
                    }
                }
            }

            StudioPane.PALETTE -> {
                val targetContainer = selectedNode?.takeIf { it.kind.isContainer }
                val filteredKinds = remember(paletteQuery, paletteCategory) {
                    StudioNodeKind.entries.filter { kind ->
                        val catOk = paletteCategory == "all" || kind.category.id == paletteCategory
                        val q = paletteQuery.trim().lowercase()
                        val qOk = q.isBlank() || kind.label.lowercase().contains(q) || kind.id.lowercase().contains(q)
                        catOk && qOk
                    }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = paletteQuery,
                            onValueChange = { paletteQuery = it },
                            placeholder = { Text("Search blocks (Metric, Grid, MCP Tool...)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CairnSelectChip("All", paletteCategory == "all", { paletteCategory = "all" })
                            StudioNodeCategory.entries.forEach { cat ->
                                CairnSelectChip(
                                    label = cat.label,
                                    selected = paletteCategory == cat.id,
                                    isEmberHighlight = cat == StudioNodeCategory.AGENT,
                                    onClick = { paletteCategory = cat.id }
                                )
                            }
                        }
                    }
                    if (targetContainer != null) {
                        item {
                            CairnSunkenBox(borderColor = style.ember) {
                                Text(
                                    "New blocks will insert inside '${targetContainer.label}'. Tap Canvas to change parent.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.emberText
                                )
                            }
                        }
                    }
                    itemsIndexed(filteredKinds, key = { _, k -> k.id }) { _, kind ->
                        CairnCard(
                            modifier = Modifier.clickable {
                                viewModel.updateStudioEditorState(
                                    StudioBlueprintEngine.insertNode(
                                        editorState,
                                        kind,
                                        parentContainerId = targetContainer?.id
                                    )
                                )
                                viewModel.showToast("Added ${kind.label}")
                                activePane = StudioPane.CANVAS.id
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(kind.label, style = MaterialTheme.typography.titleSmall, color = style.text)
                                    Text(
                                        when {
                                            kind.isContainer -> "Container — holds nested blocks"
                                            kind.category == StudioNodeCategory.AGENT -> "Connects directly to Cairn AI Harness & MCP"
                                            else -> kind.category.label
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = style.text3
                                    )
                                }
                                CairnTagBadge(
                                    text = if (kind.isContainer) "Nest" else kind.category.label,
                                    isEmber = kind.category == StudioNodeCategory.AGENT
                                )
                            }
                        }
                    }
                }
            }

            StudioPane.INSPECT -> {
                val node = selectedNode
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (node == null) {
                        item {
                            CairnCard {
                                Text("Select a block on the Canvas to edit its label, properties, container, or MCP action.", color = style.text2)
                            }
                        }
                    } else {
                        item {
                            CairnCard {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(node.kind.label, style = MaterialTheme.typography.titleSmall, color = style.text)
                                        CairnTagBadge(node.kind.category.label, isEmber = node.kind.category == StudioNodeCategory.AGENT)
                                    }
                                    OutlinedTextField(
                                        value = node.label,
                                        onValueChange = { next ->
                                            viewModel.updateStudioEditorState(
                                                StudioBlueprintEngine.updateNode(editorState, node.id) {
                                                    it.copy(label = next.take(48))
                                                }
                                            )
                                        },
                                        label = { Text("Block Label") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    // Dynamic property editors
                                    node.props.forEach { (k, v) ->
                                        OutlinedTextField(
                                            value = v,
                                            onValueChange = { nextVal ->
                                                viewModel.updateStudioEditorState(
                                                    StudioBlueprintEngine.updateNode(editorState, node.id) {
                                                        it.copy(props = it.props + (k to nextVal))
                                                    }
                                                )
                                            },
                                            label = { Text(k.replaceFirstChar { it.uppercase() }) },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }

                        // Action & AI Harness / MCP Tool Binder
                        item {
                            CairnCard {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Action & AI Harness Binding", style = MaterialTheme.typography.titleSmall, color = style.text)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        StudioActionKind.entries.forEach { ak ->
                                            CairnSelectChip(
                                                label = ak.label,
                                                selected = node.action.kind == ak,
                                                isEmberHighlight = ak == StudioActionKind.RUN_MCP_TOOL || ak == StudioActionKind.OPEN_AGENT_WITH_PROMPT,
                                                onClick = {
                                                    viewModel.updateStudioEditorState(
                                                        StudioBlueprintEngine.updateNode(editorState, node.id) {
                                                            it.copy(action = it.action.copy(kind = ak))
                                                        }
                                                    )
                                                }
                                            )
                                        }
                                    }
                                    if (node.action.kind == StudioActionKind.RUN_MCP_TOOL) {
                                        Text("Pick MCP Tool (built-in + enabled plugins):", style = MaterialTheme.typography.labelSmall, color = style.text3)
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            allMcpTools.take(16).forEach { tool ->
                                                CairnSelectChip(
                                                    label = tool.name,
                                                    selected = node.action.target == tool.name,
                                                    onClick = {
                                                        viewModel.updateStudioEditorState(
                                                            StudioBlueprintEngine.updateNode(editorState, node.id) {
                                                                it.copy(
                                                                    props = it.props + ("toolName" to tool.name),
                                                                    action = it.action.copy(target = tool.name)
                                                                )
                                                            }
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                        OutlinedTextField(
                                            value = node.action.argsJson,
                                            onValueChange = { next ->
                                                viewModel.updateStudioEditorState(
                                                    StudioBlueprintEngine.updateNode(editorState, node.id) {
                                                        it.copy(
                                                            props = if ("argsJson" in it.props) it.props + ("argsJson" to next) else it.props,
                                                            action = it.action.copy(argsJson = next)
                                                        )
                                                    }
                                                )
                                            },
                                            label = { Text("Arguments JSON") },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    } else if (node.action.kind != StudioActionKind.NONE) {
                                        OutlinedTextField(
                                            value = node.action.target,
                                            onValueChange = { next ->
                                                viewModel.updateStudioEditorState(
                                                    StudioBlueprintEngine.updateNode(editorState, node.id) {
                                                        it.copy(action = it.action.copy(target = next))
                                                    }
                                                )
                                            },
                                            label = { Text("Target / Prompt / Message") },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }

                        // Container Reparenting (with cycle guard)
                        val containers = StudioBlueprintEngine.listContainers(screen?.nodes.orEmpty(), excludeId = node.id)
                        item {
                            CairnCard {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Placement & Nesting", style = MaterialTheme.typography.titleSmall, color = style.text)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CairnSelectChip(
                                            label = "Root Screen",
                                            selected = screen?.nodes?.any { it.id == node.id } == true,
                                            onClick = { viewModel.updateStudioEditorState(StudioBlueprintEngine.liftNodeToRoot(editorState, node.id)) }
                                        )
                                        containers.forEach { c ->
                                            CairnSelectChip(
                                                label = "Inside: ${c.label}",
                                                selected = c.children.any { it.id == node.id },
                                                onClick = { viewModel.updateStudioEditorState(StudioBlueprintEngine.reparentNodeIntoContainer(editorState, node.id, c.id)) }
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CairnSecondaryButton(
                                            onClick = { viewModel.updateStudioEditorState(StudioBlueprintEngine.duplicateNode(editorState, node.id)) },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Duplicate") }
                                        CairnSecondaryButton(
                                            onClick = {
                                                viewModel.updateStudioEditorState(StudioBlueprintEngine.deleteNode(editorState, node.id))
                                                activePane = StudioPane.CANVAS.id
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Delete") }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            StudioPane.PREVIEW -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!lastToolOutput.isNullOrBlank()) {
                        item {
                            CairnSunkenBox(borderColor = style.ok) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Live MCP Result", style = MaterialTheme.typography.labelSmall, color = style.ok, fontWeight = FontWeight.SemiBold)
                                        Box(
                                            modifier = Modifier
                                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                                .clip(RoundedCornerShape(style.smallCorner))
                                                .clickable(role = Role.Button) { lastToolOutput = null }
                                                .padding(horizontal = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("Dismiss", style = MaterialTheme.typography.labelSmall, color = style.text2)
                                        }
                                    }
                                    Text(
                                        text = lastToolOutput.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = CairnMonoFamily),
                                        color = style.text
                                    )
                                }
                            }
                        }
                    }
                    itemsIndexed(screen?.nodes.orEmpty(), key = { _, n -> "prev_${n.id}" }) { _, node ->
                        StudioPreviewNode(
                            node = node,
                            stateValues = previewStateValues,
                            onInvokeTool = { toolName, argsJson ->
                                val argsObj: JsonObject = runCatching {
                                    CloudAiHubEngine.hubJson.parseToJsonElement(argsJson) as? JsonObject
                                }.getOrNull() ?: buildJsonObject {}
                                val rpcReq = CloudAiHubEngine.hubJson.encodeToString(
                                    JsonObject.serializer(),
                                    buildJsonObject {
                                        put("jsonrpc", "2.0")
                                        put("id", 1)
                                        put("method", "tools/call")
                                        put("params", buildJsonObject {
                                            put("name", toolName)
                                            put("arguments", argsObj)
                                        })
                                    }
                                )
                                val res = McpProtocolKernel.dispatchJsonRpc(
                                    rawJson = rpcReq,
                                    state = appState,
                                    pluginSpecs = pluginSpecs,
                                    grantedCapsByPlugin = grantedCaps,
                                    allowWrite = false
                                )
                                lastToolOutput = CloudAiHubEngine.hubJson.encodeToString(JsonObject.serializer(), res).take(600)
                                viewModel.showToast("Ran MCP tool '$toolName' (safe mode)")
                            },
                            onSharePrompt = { prompt ->
                                val shared = KeylessExternalBridge.shareTextViaAndroidSheet(context, editorState.project.name, prompt)
                                if (!shared) {
                                    clipboard.setText(AnnotatedString(prompt))
                                    viewModel.showToast("Copied prompt for external AI")
                                }
                            },
                            onAction = { binding ->
                                when (binding.kind) {
                                    StudioActionKind.NAVIGATE_SCREEN -> {
                                        viewModel.updateStudioEditorState(StudioBlueprintEngine.selectScreen(editorState, binding.target))
                                    }
                                    StudioActionKind.SHOW_MESSAGE -> {
                                        viewModel.showToast(binding.target.ifBlank { "Done" })
                                    }
                                    StudioActionKind.OPEN_AGENT_WITH_PROMPT -> {
                                        viewModel.setPendingAgentPromptDraft(binding.target)
                                        clipboard.setText(AnnotatedString(binding.target))
                                        viewModel.showToast("Loaded prompt into AI Hub")
                                        onOpenAiHub()
                                    }
                                    StudioActionKind.RUN_MCP_TOOL -> {
                                        val toolName = binding.target.ifBlank { "inspect_today_overview" }
                                        val argsObj: JsonObject = runCatching {
                                            CloudAiHubEngine.hubJson.parseToJsonElement(binding.argsJson) as? JsonObject
                                        }.getOrNull() ?: buildJsonObject {}
                                        val exec = WholeAppControlRegistry.executeTool(appState, toolName, argsObj, allowWrite = false)
                                        lastToolOutput = "${exec.summary}\n${exec.outputJson}".take(500)
                                    }
                                    else -> viewModel.showToast("Action ready after plugin install")
                                }
                            }
                        )
                    }
                }
            }

            StudioPane.CODE -> {
                val exportedJson = remember(editorState.project) {
                    StudioBlueprintEngine.exportProjectJson(editorState.project)
                }
                val mcpConfig = remember(pluginSpecs.size) {
                    McpProtocolKernel.exportMcpJsonConfig(includePluginCount = pluginSpecs.size)
                }
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        CairnCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Generate with Any AI (No API Key)", style = MaterialTheme.typography.titleSmall, color = style.text)
                                Text(
                                    "Share the Plugin Architect prompt to ChatGPT, Claude, Gemini, or local Ollama, then paste the returned blueprint JSON below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CairnPrimaryButton(
                                        onClick = {
                                            val prompt = AgentRolePreset.PLUGIN_ARCHITECT.systemInstruction +
                                                "\n\nDesign a custom workspace for: ${editorState.project.name}"
                                            val ok = KeylessExternalBridge.shareTextViaAndroidSheet(context, "Cairn Plugin Architect", prompt)
                                            if (!ok) clipboard.setText(AnnotatedString(prompt))
                                            viewModel.showToast("Shared Plugin Architect prompt")
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Share Prompt") }
                                    CairnSecondaryButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(mcpConfig))
                                            viewModel.showToast("Copied .mcp.json config")
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Copy .mcp.json") }
                                }
                            }
                        }
                    }
                    item {
                        CairnCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Import Blueprint JSON", style = MaterialTheme.typography.titleSmall, color = style.text)
                                OutlinedTextField(
                                    value = pasteBlueprintText,
                                    onValueChange = {
                                        pasteBlueprintText = it
                                        blueprintError = null
                                    },
                                    placeholder = { Text("Paste ```cairn_studio_blueprint JSON...") },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp)
                                )
                                blueprintError?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = style.danger)
                                }
                                CairnPrimaryButton(
                                    onClick = {
                                        val clean = UniversalToolCallParser.parse(pasteBlueprintText)
                                            .detectedStudioBlueprintJson
                                            ?: pasteBlueprintText
                                                .replace(Regex("```[a-zA-Z0-9_]*"), "")
                                                .replace("```", "")
                                                .trim()
                                        StudioBlueprintEngine.parseBlueprintJson(clean)
                                            .onSuccess { proj ->
                                                viewModel.updateStudioEditorState(StudioBlueprintEngine.createInitialState(proj))
                                                pasteBlueprintText = ""
                                                activePane = StudioPane.CANVAS.id
                                                viewModel.showToast("Loaded '${proj.name}'!")
                                            }
                                            .onFailure { err ->
                                                blueprintError = err.message ?: "Invalid blueprint JSON"
                                            }
                                    }
                                ) { Text("Load Into Studio") }
                            }
                        }
                    }
                    item {
                        CairnCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Live Blueprint JSON", style = MaterialTheme.typography.titleSmall, color = style.text)
                                    CairnSecondaryButton(onClick = {
                                        clipboard.setText(AnnotatedString(exportedJson))
                                        viewModel.showToast("Copied blueprint JSON")
                                    }) { Text("Copy") }
                                }
                                CairnSunkenBox {
                                    Text(
                                        text = exportedJson.take(2600),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = CairnMonoFamily),
                                        color = style.text2
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CairnSecondaryButton(onClick = onSwitchToLegacy) {
                                Text("Open Classic V1 Editor")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTemplatesDialog) {
        Dialog(onDismissRequest = { showTemplatesDialog = false }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.line)
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .heightIn(max = 520.dp)
                        .imePadding()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Studio V3 Templates", style = MaterialTheme.typography.titleMedium, color = style.text)
                    StudioBlueprintEngine.templates().forEach { tpl ->
                        CairnSunkenBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.updateStudioEditorState(StudioBlueprintEngine.createInitialState(tpl.project))
                                    showTemplatesDialog = false
                                    activePane = StudioPane.CANVAS.id
                                    viewModel.showToast("Loaded '${tpl.name}'")
                                }
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(tpl.name, style = MaterialTheme.typography.titleSmall, color = style.text)
                                    CairnTagBadge(tpl.badge, isEmber = tpl.badge == "AI & MCP")
                                }
                                Text(tpl.tagline, style = MaterialTheme.typography.bodySmall, color = style.text2)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddScreenDialog) {
        Dialog(onDismissRequest = { showAddScreenDialog = false }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.line)
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .imePadding()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("New Screen", style = MaterialTheme.typography.titleMedium, color = style.text)
                    OutlinedTextField(
                        value = newScreenName,
                        onValueChange = { newScreenName = it },
                        label = { Text("Screen Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CairnSecondaryButton(
                            onClick = { showAddScreenDialog = false },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                viewModel.updateStudioEditorState(StudioBlueprintEngine.addScreen(editorState, newScreenName))
                                newScreenName = ""
                                showAddScreenDialog = false
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Add") }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioCanvasNodeCard(
    node: StudioNode,
    depth: Int,
    selectedId: String?,
    indexLabel: String,
    modifier: Modifier = Modifier,
    onSelect: (String) -> Unit,
    onMoveUp: (String) -> Unit,
    onMoveDown: (String) -> Unit,
    onDuplicate: (String) -> Unit,
    onDelete: (String) -> Unit,
    onAddChild: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val isSelected = node.id == selectedId
    Surface(
        color = if (node.kind.isContainer) style.surfaceSunken else style.surface,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) style.ember else style.line),
        shape = RoundedCornerShape(style.cardCorner),
        modifier = modifier
            .fillMaxWidth()
            .padding(start = (depth * 14).dp)
            .clickable { onSelect(node.id) }
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "#$indexLabel",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                        color = style.text3
                    )
                    Column {
                        Text(node.label, style = MaterialTheme.typography.titleSmall, color = style.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            buildString {
                                append(node.kind.label)
                                if (node.action.kind != StudioActionKind.NONE) append(" · ${node.action.kind.label}")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text3,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                CairnTagBadge(
                    text = if (node.kind.isContainer) "Group" else node.kind.category.label,
                    isEmber = node.kind.category == StudioNodeCategory.AGENT
                )
            }

            // Inline quick actions (48dp minimum touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onMoveUp(node.id) }, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                    Icon(CairnIcons.ChevronUp, contentDescription = "Move up", tint = style.text2, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { onMoveDown(node.id) }, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                    Icon(CairnIcons.ChevronDown, contentDescription = "Move down", tint = style.text2, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { onDuplicate(node.id) }, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                    Icon(CairnIcons.Copy, contentDescription = "Duplicate", tint = style.text2, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { onDelete(node.id) }, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                    Icon(CairnIcons.Trash2, contentDescription = "Delete", tint = style.danger, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.weight(1f))
                if (node.kind.isContainer) {
                    Box(
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable { onAddChild(node.id) }
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+ Child",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.emberText,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (node.children.isNotEmpty()) {
                HorizontalDivider(color = style.line)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    node.children.forEachIndexed { cIdx, child ->
                        StudioCanvasNodeCard(
                            node = child,
                            depth = depth + 1,
                            selectedId = selectedId,
                            indexLabel = "$indexLabel.${cIdx + 1}",
                            onSelect = onSelect,
                            onMoveUp = onMoveUp,
                            onMoveDown = onMoveDown,
                            onDuplicate = onDuplicate,
                            onDelete = onDelete,
                            onAddChild = onAddChild
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioPreviewNode(
    node: StudioNode,
    stateValues: MutableMap<String, String>,
    onInvokeTool: (String, String) -> Unit,
    onSharePrompt: (String) -> Unit,
    onAction: (StudioActionBinding) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    when (node.kind) {
        StudioNodeKind.CARD, StudioNodeKind.ROW, StudioNodeKind.GRID, StudioNodeKind.SECTION -> {
            CairnCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(node.label, style = MaterialTheme.typography.titleSmall, color = style.text)
                    node.children.forEach { child ->
                        StudioPreviewNode(child, stateValues, onInvokeTool, onSharePrompt, onAction)
                    }
                }
            }
        }
        StudioNodeKind.METRIC, StudioNodeKind.LIVE_MCP_METRIC -> {
            CairnCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(node.label, style = MaterialTheme.typography.labelSmall, color = style.text3)
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = node.props["value"] ?: "Live",
                            style = MaterialTheme.typography.headlineSmall,
                            color = style.text
                        )
                        Text(node.props["unit"].orEmpty(), style = MaterialTheme.typography.bodySmall, color = style.text2)
                    }
                    if (node.kind == StudioNodeKind.LIVE_MCP_METRIC) {
                        val t = node.props["toolName"] ?: "inspect_today_overview"
                        CairnSecondaryButton(onClick = { onInvokeTool(t, "{}") }) {
                            Text("Refresh via $t")
                        }
                    }
                }
            }
        }
        StudioNodeKind.STREAK_BADGE -> {
            CairnCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(node.label, style = MaterialTheme.typography.labelSmall, color = style.text3)
                        Text("${node.props["days"] ?: "0"} day streak", style = MaterialTheme.typography.titleSmall, color = style.emberText)
                    }
                    CairnTagBadge("Best ${node.props["best"] ?: "0"}", isEmber = true)
                }
            }
        }
        StudioNodeKind.PROGRESS -> {
            val cur = node.props["current"]?.toFloatOrNull() ?: 0f
            val tgt = (node.props["target"]?.toFloatOrNull() ?: 1f).coerceAtLeast(1f)
            CairnCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(node.label, style = MaterialTheme.typography.titleSmall, color = style.text)
                        Text("${cur.toInt()} / ${tgt.toInt()} ${node.props["unit"].orEmpty()}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    }
                    CairnProgressTrack(
                        progress = (cur / tgt).coerceIn(0f, 1f),
                        height = 8.dp,
                        modifier = Modifier.fillMaxWidth(),
                        indicatorColor = style.ember,
                        trackColor = style.surfaceSunken
                    )
                }
            }
        }
        StudioNodeKind.TEXT_BLOCK -> {
            CairnCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(node.label, style = MaterialTheme.typography.titleSmall, color = style.text)
                    Text(node.props["body"].orEmpty(), style = MaterialTheme.typography.bodySmall, color = style.text2)
                }
            }
        }
        StudioNodeKind.CHECKLIST -> {
            val items = node.props["items"].orEmpty().split("|").filter { it.isNotBlank() }
            CairnCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(node.label, style = MaterialTheme.typography.titleSmall, color = style.text)
                    items.forEachIndexed { idx, label ->
                        val key = "${node.id}_chk_$idx"
                        val done = stateValues[key] == "true"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { stateValues[key] = (!done).toString() },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                if (done) CairnIcons.CheckCircle2 else CairnIcons.Square,
                                contentDescription = null,
                                tint = if (done) style.ok else style.text3,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(label, style = MaterialTheme.typography.bodySmall, color = if (done) style.text3 else style.text)
                        }
                    }
                }
            }
        }
        StudioNodeKind.TIMER_CARD -> {
            CairnCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(node.label, style = MaterialTheme.typography.titleSmall, color = style.text)
                        Text("${node.props["minutes"] ?: "25"} min · ${node.props["mode"] ?: "Focus"}", style = MaterialTheme.typography.bodySmall, color = style.text2)
                    }
                    CairnPrimaryButton(onClick = { onAction(StudioActionBinding(StudioActionKind.SHOW_MESSAGE, "Started ${node.props["minutes"] ?: "25"}m timer")) }) {
                        Text("Start")
                    }
                }
            }
        }
        StudioNodeKind.TEXT_INPUT -> {
            val key = node.props["stateKey"] ?: node.id
            OutlinedTextField(
                value = stateValues[key].orEmpty(),
                onValueChange = { stateValues[key] = it },
                label = { Text(node.label) },
                placeholder = { Text(node.props["placeholder"].orEmpty()) },
                modifier = Modifier.fillMaxWidth()
            )
        }
        StudioNodeKind.TOGGLE -> {
            val key = node.props["stateKey"] ?: node.id
            val checked = (stateValues[key] ?: node.props["checked"]) == "true"
            CairnCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(node.label, style = MaterialTheme.typography.titleSmall, color = style.text)
                    CairnSwitch(checked = checked, onCheckedChange = { stateValues[key] = it.toString() })
                }
            }
        }
        StudioNodeKind.SLIDER -> {
            val key = node.props["stateKey"] ?: node.id
            val min = node.props["min"]?.toFloatOrNull() ?: 1f
            val max = (node.props["max"]?.toFloatOrNull() ?: 10f).coerceAtLeast(min + 1f)
            val current = (stateValues[key] ?: node.props["value"])?.toFloatOrNull() ?: min
            CairnCard {
                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(node.label, style = MaterialTheme.typography.titleSmall, color = style.text)
                        Text("${current.toInt()}", style = MaterialTheme.typography.labelSmall, color = style.emberText)
                    }
                    Slider(
                        value = current.coerceIn(min, max),
                        onValueChange = { stateValues[key] = it.toInt().toString() },
                        valueRange = min..max
                    )
                }
            }
        }
        StudioNodeKind.ACTION_BUTTON -> {
            CairnPrimaryButton(
                onClick = { onAction(node.action) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(node.props["cta"] ?: node.label)
            }
        }
        StudioNodeKind.AGENT_TRIGGER -> {
            CairnCard(borderColor = style.ember) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(node.label, style = MaterialTheme.typography.titleSmall, color = style.text)
                    Text(node.props["prompt"].orEmpty(), style = MaterialTheme.typography.bodySmall, color = style.text2)
                    CairnPrimaryButton(onClick = {
                        onAction(
                            StudioActionBinding(
                                kind = StudioActionKind.OPEN_AGENT_WITH_PROMPT,
                                target = node.props["prompt"].orEmpty()
                            )
                        )
                    }) {
                        Text(node.props["cta"] ?: "Ask Co-Pilot")
                    }
                }
            }
        }
        StudioNodeKind.TOOL_RUNNER -> {
            val toolName = node.action.target.ifBlank { node.props["toolName"].orEmpty() }.ifBlank { "inspect_today_overview" }
            val argsJson = node.action.argsJson.ifBlank { node.props["argsJson"].orEmpty() }.ifBlank { "{}" }
            CairnCard(borderColor = style.lineStrong) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(node.label, style = MaterialTheme.typography.titleSmall, color = style.text)
                        CairnTagBadge("MCP", isEmber = true)
                    }
                    Text(toolName, style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), color = style.text3)
                    CairnSecondaryButton(onClick = { onInvokeTool(toolName, argsJson) }) {
                        Text(node.props["cta"] ?: "Run Tool")
                    }
                }
            }
        }
        StudioNodeKind.PROMPT_SHORTCUT -> {
            CairnCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(node.label, style = MaterialTheme.typography.titleSmall, color = style.text)
                    Text("Zero-API share card — sends straight to your external chat app.", style = MaterialTheme.typography.bodySmall, color = style.text3)
                    CairnSecondaryButton(onClick = { onSharePrompt(node.props["prompt"].orEmpty()) }) {
                        Text(node.props["cta"] ?: "Share Prompt")
                    }
                }
            }
        }
    }
}
