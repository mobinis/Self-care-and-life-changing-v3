package com.selfcarehero.nativeapp.plugins.studio

import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.harness.McpProtocolKernel
import com.selfcarehero.nativeapp.plugins.PluginPlacementOption
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceCapability
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Package
import com.selfcarehero.nativeapp.plugins.WorkspaceBlockDef
import com.selfcarehero.nativeapp.plugins.WorkspaceBlockType
import com.selfcarehero.nativeapp.plugins.WorkspaceScreenDef
import com.selfcarehero.nativeapp.plugins.WorkspaceWorkflowDef
import com.selfcarehero.nativeapp.plugins.WorkspaceWorkflowStep
import kotlinx.serialization.encodeToString
import java.util.Locale

/**
 * Pure immutable state machine for Cairn Studio V3:
 * - Bounded 50-step Undo/Redo stack
 * - Insert, reorder (up/down/index), duplicate, delete, reparent with cycle guard
 * - Multi-screen management
 * - 5 curated starter templates
 * - Safe AI-generated Blueprint JSON parser (Plugin Architect preset)
 * - Clean compilation bridge -> PluginWorkspaceV2Package (installable + auto-MCP tools!)
 */

object StudioBlueprintEngine {
    const val MAX_HISTORY = 50
    const val MAX_NODES_PER_SCREEN = 64
    const val MAX_DEPTH = 4

    fun createInitialState(project: StudioProject = templates().first().project): StudioEditorState =
        StudioEditorState(
            project = project,
            activeScreenId = project.screens.firstOrNull()?.id ?: "home",
            selectedNodeId = project.screens.firstOrNull()?.nodes?.firstOrNull()?.id
        )

    fun templates(): List<StudioTemplateSpec> = listOf(
        StudioTemplateSpec(
            id = "habit_cockpit",
            name = "Habit Cockpit",
            tagline = "Track daily streaks, progress bar, checklist & instant AI review.",
            badge = "Popular",
            project = StudioProject(
                id = "habit_cockpit",
                name = "Habit Cockpit",
                summary = "Compact morning & evening momentum dashboard connected to Cairn.",
                placements = listOf(PluginPlacementOption.DEDICATED_SCREEN.id, PluginPlacementOption.TODAY_CARD.id),
                requestedCapabilities = listOf(
                    PluginWorkspaceCapability.PLUGIN_STORAGE.id,
                    PluginWorkspaceCapability.CAIRN_READ_HABITS_ROUTINES.id,
                    PluginWorkspaceCapability.CAIRN_WRITE_HABITS_ROUTINES.id
                ),
                screens = listOf(
                    StudioScreen(
                        id = "home",
                        title = "Today",
                        subtitle = "Key momentum snapshot",
                        nodes = listOf(
                            StudioNode(
                                id = "row_kpis",
                                type = StudioNodeKind.ROW.id,
                                label = "Daily Pulse",
                                children = listOf(
                                    StudioNode(
                                        id = "m_done",
                                        type = StudioNodeKind.LIVE_MCP_METRIC.id,
                                        label = "Completed",
                                        props = mapOf("toolName" to "inspect_today_overview", "jsonKey" to "completedCount", "unit" to "habits")
                                    ),
                                    StudioNode(
                                        id = "s_streak",
                                        type = StudioNodeKind.STREAK_BADGE.id,
                                        label = "Momentum",
                                        props = mapOf("days" to "5", "best" to "14", "caption" to "Keep it tiny")
                                    )
                                )
                            ),
                            StudioNode(
                                id = "p_bar",
                                type = StudioNodeKind.PROGRESS.id,
                                label = "Daily Target",
                                props = mapOf("current" to "3", "target" to "5", "unit" to "done")
                            ),
                            StudioNode(
                                id = "chk_core",
                                type = StudioNodeKind.CHECKLIST.id,
                                label = "Core Anchors",
                                props = mapOf("items" to "Water after waking|10m sunlight walk|Two-minute evening reset")
                            ),
                            StudioNode(
                                id = "ai_btn",
                                type = StudioNodeKind.AGENT_TRIGGER.id,
                                label = "Coach Check-In",
                                props = mapOf(
                                    "cta" to "Ask Habit Debugger",
                                    "prompt" to "Inspect my habits today and suggest one tiny friction fix."
                                ),
                                action = StudioActionBinding(
                                    kind = StudioActionKind.OPEN_AGENT_WITH_PROMPT,
                                    target = "Inspect my habits today and suggest one tiny friction fix.",
                                    requiresApproval = false
                                )
                            )
                        )
                    ),
                    StudioScreen(
                        id = "settings",
                        title = "Rituals",
                        subtitle = "Low-energy fallback plan",
                        nodes = listOf(
                            StudioNode(
                                id = "txt_mvd",
                                type = StudioNodeKind.TEXT_BLOCK.id,
                                label = "Minimum Viable Day",
                                props = mapOf("body" to "On low-energy days, keep just one 2-minute version of your anchor habit.")
                            ),
                            StudioNode(
                                id = "tog_mvd",
                                type = StudioNodeKind.TOGGLE.id,
                                label = "Low-Energy Mode",
                                props = mapOf("checked" to "false", "stateKey" to "mvd_enabled")
                            )
                        )
                    )
                ),
                exportedTools = listOf(
                    StudioToolExportSpec(
                        workflowId = "log_anchor",
                        title = "Log Anchor Check-In",
                        description = "Marks your daily anchor ritual complete from chat or automations.",
                        actionKind = StudioActionKind.LOG_HABIT.id,
                        target = "Daily Anchor"
                    )
                )
            )
        ),
        StudioTemplateSpec(
            id = "focus_journal",
            name = "Focus & Reflection",
            tagline = "25-minute timer, energy slider, quick note & zero-API share prompt.",
            badge = "Cozy",
            project = StudioProject(
                id = "focus_journal",
                name = "Focus & Reflection",
                summary = "Distraction-free single-task timer paired with calm energy check-ins.",
                requestedCapabilities = listOf(
                    PluginWorkspaceCapability.PLUGIN_STORAGE.id,
                    PluginWorkspaceCapability.CAIRN_READ_TASKS_TIMEBLOCKS.id
                ),
                screens = listOf(
                    StudioScreen(
                        id = "home",
                        title = "Session",
                        subtitle = "One gentle block at a time",
                        nodes = listOf(
                            StudioNode(
                                id = "t_focus",
                                type = StudioNodeKind.TIMER_CARD.id,
                                label = "Deep Work Sprint",
                                props = mapOf("minutes" to "25", "mode" to "Focus")
                            ),
                            StudioNode(
                                id = "sl_energy",
                                type = StudioNodeKind.SLIDER.id,
                                label = "Energy Before",
                                props = mapOf("value" to "6", "min" to "1", "max" to "10", "stateKey" to "energy_before")
                            ),
                            StudioNode(
                                id = "in_note",
                                type = StudioNodeKind.TEXT_INPUT.id,
                                label = "One-Line Takeaway",
                                props = mapOf("placeholder" to "What moved forward?", "stateKey" to "session_note")
                            ),
                            StudioNode(
                                id = "share_ext",
                                type = StudioNodeKind.PROMPT_SHORTCUT.id,
                                label = "Review Externally",
                                props = mapOf(
                                    "cta" to "Share to ChatGPT / Claude / Gemini",
                                    "prompt" to "Help me tighten my next 25-minute focus sprint based on my current schedule."
                                )
                            )
                        )
                    )
                )
            )
        ),
        StudioTemplateSpec(
            id = "ai_console",
            name = "Custom AI Console",
            tagline = "Dedicated MCP tool runner buttons & prompt deck with zero code.",
            badge = "AI & MCP",
            project = StudioProject(
                id = "ai_console",
                name = "Custom AI Console",
                summary = "Personal control board that runs Cairn MCP tools and external share prompts.",
                requestedCapabilities = listOf(
                    PluginWorkspaceCapability.PLUGIN_STORAGE.id,
                    PluginWorkspaceCapability.CAIRN_READ_GOALS.id,
                    PluginWorkspaceCapability.CAIRN_READ_TASKS_TIMEBLOCKS.id
                ),
                screens = listOf(
                    StudioScreen(
                        id = "home",
                        title = "Console",
                        subtitle = "Run tools & prompts safely",
                        nodes = listOf(
                            StudioNode(
                                id = "tr_today",
                                type = StudioNodeKind.TOOL_RUNNER.id,
                                label = "Inspect Today Overview",
                                props = mapOf("toolName" to "inspect_today_overview", "argsJson" to "{}", "cta" to "Run Read-Only Tool"),
                                action = StudioActionBinding(
                                    kind = StudioActionKind.RUN_MCP_TOOL,
                                    target = "inspect_today_overview",
                                    argsJson = "{}",
                                    requiresApproval = false
                                )
                            ),
                            StudioNode(
                                id = "tr_windows",
                                type = StudioNodeKind.TOOL_RUNNER.id,
                                label = "Find Free Time Windows",
                                props = mapOf("toolName" to "find_free_time_windows", "argsJson" to """{"minMinutes":30}""", "cta" to "Find 30m Gaps"),
                                action = StudioActionBinding(
                                    kind = StudioActionKind.RUN_MCP_TOOL,
                                    target = "find_free_time_windows",
                                    argsJson = """{"minMinutes":30}""",
                                    requiresApproval = false
                                )
                            ),
                            StudioNode(
                                id = "ag_plan",
                                type = StudioNodeKind.AGENT_TRIGGER.id,
                                label = "Plan Remaining Day",
                                props = mapOf(
                                    "cta" to "Draft Gentle Plan",
                                    "prompt" to "Look at my free windows and propose one realistic focus block."
                                ),
                                action = StudioActionBinding(
                                    kind = StudioActionKind.OPEN_AGENT_WITH_PROMPT,
                                    target = "Look at my free windows and propose one realistic focus block."
                                )
                            )
                        )
                    )
                )
            )
        ),
        StudioTemplateSpec(
            id = "recall_vault",
            name = "Learning & Recall",
            tagline = "Active recall checklist, KPI card, and Feynman study assistant.",
            badge = "Study",
            project = StudioProject(
                id = "recall_vault",
                name = "Learning & Recall",
                summary = "Simple companion workspace for spaced repetition and Feynman notes.",
                requestedCapabilities = listOf(
                    PluginWorkspaceCapability.PLUGIN_STORAGE.id,
                    PluginWorkspaceCapability.CAIRN_READ_LEARNING.id,
                    PluginWorkspaceCapability.CAIRN_WRITE_LEARNING.id
                ),
                screens = listOf(
                    StudioScreen(
                        id = "home",
                        title = "Recall",
                        subtitle = "Active retrieval queue",
                        nodes = listOf(
                            StudioNode(
                                id = "m_due",
                                type = StudioNodeKind.METRIC.id,
                                label = "Due Cards",
                                props = mapOf("value" to "3", "unit" to "cards", "delta" to "10 min")
                            ),
                            StudioNode(
                                id = "txt_feyn",
                                type = StudioNodeKind.TEXT_INPUT.id,
                                label = "Explain It Simply",
                                props = mapOf("placeholder" to "Teach the concept in 2 sentences...", "stateKey" to "feynman_draft")
                            ),
                            StudioNode(
                                id = "btn_quiz",
                                type = StudioNodeKind.AGENT_TRIGGER.id,
                                label = "Quiz Me",
                                props = mapOf(
                                    "cta" to "Generate 3 Recall Questions",
                                    "prompt" to "Check my due learning items and quiz me gently one question at a time."
                                )
                            )
                        )
                    )
                )
            )
        ),
        StudioTemplateSpec(
            id = "blank_canvas",
            name = "Blank Canvas",
            tagline = "Start fresh with an empty screen and drag in any blocks you want.",
            badge = "Blank",
            project = StudioProject(
                id = "custom_workspace",
                name = "My Workspace",
                summary = "Built visually inside Cairn Studio V3.",
                screens = listOf(
                    StudioScreen(id = "home", title = "Main", subtitle = "Drag or tap blocks to begin", nodes = emptyList())
                )
            )
        )
    )

    private fun pushHistory(state: StudioEditorState, nextProject: StudioProject, nextSelected: String? = state.selectedNodeId): StudioEditorState {
        if (nextProject == state.project) return state
        val nextUndo = (state.undoStack + state.project).takeLast(MAX_HISTORY)
        return state.copy(
            project = nextProject,
            selectedNodeId = nextSelected,
            undoStack = nextUndo,
            redoStack = emptyList()
        )
    }

    fun undo(state: StudioEditorState): StudioEditorState {
        val prev = state.undoStack.lastOrNull() ?: return state
        return state.copy(
            project = prev,
            undoStack = state.undoStack.dropLast(1),
            redoStack = (state.redoStack + state.project).takeLast(MAX_HISTORY),
            selectedNodeId = prev.screens.firstOrNull { it.id == state.activeScreenId }?.nodes?.firstOrNull()?.id
        )
    }

    fun redo(state: StudioEditorState): StudioEditorState {
        val next = state.redoStack.lastOrNull() ?: return state
        return state.copy(
            project = next,
            undoStack = (state.undoStack + state.project).takeLast(MAX_HISTORY),
            redoStack = state.redoStack.dropLast(1),
            selectedNodeId = next.screens.firstOrNull { it.id == state.activeScreenId }?.nodes?.firstOrNull()?.id
        )
    }

    fun selectScreen(state: StudioEditorState, screenId: String): StudioEditorState {
        val scr = state.project.screens.firstOrNull { it.id == screenId } ?: return state
        return state.copy(activeScreenId = scr.id, selectedNodeId = scr.nodes.firstOrNull()?.id)
    }

    fun addScreen(state: StudioEditorState, title: String): StudioEditorState {
        val clean = title.trim().ifBlank { "Screen ${state.project.screens.size + 1}" }.take(32)
        val slug = uniqueScreenId(state.project, clean)
        val newScreen = StudioScreen(id = slug, title = clean, subtitle = "")
        val nextProj = state.project.copy(screens = state.project.screens + newScreen)
        return pushHistory(state, nextProj, null).copy(activeScreenId = slug)
    }

    fun renameProject(state: StudioEditorState, name: String, summary: String = state.project.summary): StudioEditorState {
        val cleanName = name.trim().ifBlank { "Untitled Workspace" }.take(48)
        val next = state.project.copy(name = cleanName, summary = summary.trim().take(160))
        return pushHistory(state, next)
    }

    fun insertNode(
        state: StudioEditorState,
        kind: StudioNodeKind,
        parentContainerId: String? = null,
        labelOverride: String? = null,
        nowMs: Long = System.currentTimeMillis()
    ): StudioEditorState {
        val screen = state.activeScreen ?: return state
        if (countNodes(screen.nodes) >= MAX_NODES_PER_SCREEN) return state
        val newNode = StudioNode(
            id = DateTimeUtils.nextUniqueId("node_${kind.id}", nowMs),
            type = kind.id,
            label = (labelOverride ?: kind.label).take(48),
            props = kind.defaultProps,
            action = when (kind) {
                StudioNodeKind.AGENT_TRIGGER -> StudioActionBinding(
                    kind = StudioActionKind.OPEN_AGENT_WITH_PROMPT,
                    target = kind.defaultProps["prompt"].orEmpty(),
                    requiresApproval = false
                )
                StudioNodeKind.TOOL_RUNNER -> StudioActionBinding(
                    kind = StudioActionKind.RUN_MCP_TOOL,
                    target = kind.defaultProps["toolName"].orEmpty(),
                    argsJson = kind.defaultProps["argsJson"] ?: "{}",
                    requiresApproval = false
                )
                else -> StudioActionBinding()
            }
        )

        val updatedNodes = if (!parentContainerId.isNullOrBlank()) {
            insertIntoContainer(screen.nodes, parentContainerId, newNode, depth = 0)
                ?: (screen.nodes + newNode)
        } else {
            screen.nodes + newNode
        }
        return pushHistory(state, replaceScreenNodes(state.project, screen.id, updatedNodes), newNode.id)
    }

    fun updateNode(
        state: StudioEditorState,
        nodeId: String,
        transform: (StudioNode) -> StudioNode
    ): StudioEditorState {
        val screen = state.activeScreen ?: return state
        val updated = mapNodeTree(screen.nodes, nodeId, transform)
        return pushHistory(state, replaceScreenNodes(state.project, screen.id, updated), nodeId)
    }

    fun duplicateNode(
        state: StudioEditorState,
        nodeId: String,
        nowMs: Long = System.currentTimeMillis()
    ): StudioEditorState {
        val screen = state.activeScreen ?: return state
        val target = findNode(screen.nodes, nodeId) ?: return state
        if (countNodes(screen.nodes) >= MAX_NODES_PER_SCREEN) return state
        val copy = cloneWithFreshIds(target, nowMs)
        val updated = insertSiblingAfter(screen.nodes, nodeId, copy)
        return pushHistory(state, replaceScreenNodes(state.project, screen.id, updated), copy.id)
    }

    fun deleteNode(state: StudioEditorState, nodeId: String): StudioEditorState {
        val screen = state.activeScreen ?: return state
        val updated = removeNodeTree(screen.nodes, nodeId)
        val nextSel = if (state.selectedNodeId == nodeId) updated.firstOrNull()?.id else state.selectedNodeId
        return pushHistory(state, replaceScreenNodes(state.project, screen.id, updated), nextSel)
    }

    fun moveNodeDelta(state: StudioEditorState, nodeId: String, delta: Int): StudioEditorState {
        val screen = state.activeScreen ?: return state
        val updated = reorderInListTree(screen.nodes, nodeId, delta)
        return pushHistory(state, replaceScreenNodes(state.project, screen.id, updated), nodeId)
    }

    /**
     * Reorders top-level or sibling nodes by exact target index (used by drag-to-reorder).
     */
    fun moveRootNodeToIndex(state: StudioEditorState, nodeId: String, targetIndex: Int): StudioEditorState {
        val screen = state.activeScreen ?: return state
        val currentIdx = screen.nodes.indexOfFirst { it.id == nodeId }
        if (currentIdx < 0) return state
        val bounded = targetIndex.coerceIn(0, (screen.nodes.size - 1).coerceAtLeast(0))
        if (currentIdx == bounded) return state
        val mutable = screen.nodes.toMutableList()
        val item = mutable.removeAt(currentIdx)
        mutable.add(bounded, item)
        return pushHistory(state, replaceScreenNodes(state.project, screen.id, mutable), nodeId)
    }

    /**
     * Reparents a node into a container node with strict cycle protection
     * (never nests a node inside itself or inside any of its own descendants).
     */
    fun reparentNodeIntoContainer(
        state: StudioEditorState,
        nodeId: String,
        targetContainerId: String
    ): StudioEditorState {
        if (nodeId == targetContainerId) return state
        val screen = state.activeScreen ?: return state
        val moving = findNode(screen.nodes, nodeId) ?: return state
        val container = findNode(screen.nodes, targetContainerId) ?: return state
        if (!container.kind.isContainer) return state
        if (containsDescendant(moving, targetContainerId)) return state // Cycle guard!
        val stripped = removeNodeTree(screen.nodes, nodeId)
        val inserted = insertIntoContainer(stripped, targetContainerId, moving, depth = 0) ?: return state
        return pushHistory(state, replaceScreenNodes(state.project, screen.id, inserted), nodeId)
    }

    /**
     * Pulls a nested node back out to the root screen list.
     */
    fun liftNodeToRoot(state: StudioEditorState, nodeId: String): StudioEditorState {
        val screen = state.activeScreen ?: return state
        if (screen.nodes.any { it.id == nodeId }) return state
        val moving = findNode(screen.nodes, nodeId) ?: return state
        val stripped = removeNodeTree(screen.nodes, nodeId)
        return pushHistory(state, replaceScreenNodes(state.project, screen.id, stripped + moving), nodeId)
    }

    fun findNode(nodes: List<StudioNode>, id: String?): StudioNode? {
        if (id == null) return null
        for (node in nodes) {
            if (node.id == id) return node
            findNode(node.children, id)?.let { return it }
        }
        return null
    }

    fun listContainers(nodes: List<StudioNode>, excludeId: String? = null): List<StudioNode> = buildList {
        nodes.forEach { n ->
            if (n.kind.isContainer && n.id != excludeId) add(n)
            addAll(listContainers(n.children, excludeId))
        }
    }

    fun flattenNodes(nodes: List<StudioNode>, depth: Int = 0): List<Pair<StudioNode, Int>> = buildList {
        nodes.forEach { n ->
            add(n to depth)
            addAll(flattenNodes(n.children, depth + 1))
        }
    }

    fun countNodes(nodes: List<StudioNode>): Int = nodes.sumOf { 1 + countNodes(it.children) }

    fun exportProjectJson(project: StudioProject): String =
        CloudAiHubEngine.hubJson.encodeToString(StudioProject.serializer(), project)

    /**
     * Safely parses a Studio V3 blueprint generated by the Plugin Architect agent
     * (from local Ollama, API provider, or Zero-API Share Sheet paste).
     * Enforces nesting depth, unique node IDs, safe ID slugs, and bounded props.
     */
    fun parseBlueprintJson(rawJson: String): Result<StudioProject> = runCatching {
        val clean = rawJson.trim()
        require(clean.toByteArray(Charsets.UTF_8).size <= 128_000) { "Blueprint JSON exceeds 128 KB limit." }
        require('\u0000' !in clean) { "Blueprint JSON contains invalid null bytes." }
        require(!McpProtocolKernel.exceedsJsonNestingDepth(clean, 24)) { "Blueprint JSON nesting depth exceeds safe limit." }
        val decoded = CloudAiHubEngine.hubJson.decodeFromString(StudioProject.serializer(), clean)
        require(decoded.screens.isNotEmpty()) { "Blueprint must define at least one screen." }
        val sanitizedId = decoded.id.lowercase(Locale.US).replace(Regex("[^a-z0-9_]+"), "_").trim('_')
            .ifBlank {
                decoded.name.lowercase(Locale.US).replace(Regex("[^a-z0-9_]+"), "_").trim('_').ifBlank { "ai_studio_plugin" }
            }
        val usedScreenIds = mutableSetOf<String>()
        val sanitizedScreens = decoded.screens.take(8).mapIndexed { idx, scr ->
            val baseScrId = scr.id.lowercase(Locale.US).replace(Regex("[^a-z0-9_]+"), "_").trim('_')
                .ifBlank { "screen_${idx + 1}" }.take(28)
            var scrId = baseScrId
            var suffix = 2
            while (!usedScreenIds.add(scrId)) {
                scrId = "${baseScrId}_$suffix".take(32)
                suffix++
            }
            val usedNodeIds = mutableSetOf<String>()
            val remainingBudget = intArrayOf(MAX_NODES_PER_SCREEN)
            scr.copy(
                id = scrId,
                title = scr.title.trim().ifBlank { "Screen ${idx + 1}" }.take(32),
                subtitle = scr.subtitle.trim().take(120),
                nodes = sanitizeNodeList(scr.nodes, depth = 0, usedIds = usedNodeIds, remainingBudget = remainingBudget)
            )
        }
        decoded.copy(
            studioVersion = 3,
            id = sanitizedId.take(48),
            name = decoded.name.trim().ifBlank { "AI Workspace" }.take(48),
            summary = decoded.summary.trim().take(160),
            screens = sanitizedScreens
        )
    }

    private fun sanitizeNodeList(
        nodes: List<StudioNode>,
        depth: Int,
        usedIds: MutableSet<String>,
        remainingBudget: IntArray
    ): List<StudioNode> {
        if (depth >= MAX_DEPTH || remainingBudget[0] <= 0) return emptyList()
        return buildList {
            for (node in nodes) {
                if (remainingBudget[0] <= 0) break
                remainingBudget[0]--
                val baseId = node.id.lowercase(Locale.US).replace(Regex("[^a-z0-9_]+"), "_").trim('_')
                    .ifBlank { "node_${node.kind.id}" }.take(40)
                var uniqueId = baseId
                var suffix = 2
                while (!usedIds.add(uniqueId)) {
                    uniqueId = "${baseId}_$suffix".take(48)
                    suffix++
                }
                val safeProps = node.props.entries.take(12).associate { (k, v) ->
                    k.take(32) to v.take(600)
                }
                val safeChildren = if (node.kind.isContainer && depth + 1 < MAX_DEPTH) {
                    sanitizeNodeList(node.children, depth + 1, usedIds, remainingBudget)
                } else {
                    emptyList()
                }
                add(
                    node.copy(
                        id = uniqueId,
                        type = node.kind.id,
                        label = node.label.trim().ifBlank { node.kind.label }.take(48),
                        props = safeProps,
                        action = node.action.copy(
                            target = node.action.target.take(300),
                            argsJson = node.action.argsJson.take(2048).ifBlank { "{}" }
                        ),
                        children = safeChildren
                    )
                )
            }
        }
    }

    /**
     * Converts an installed/draft PluginWorkspaceV2Package into an editable Studio V3 project
     * so clicking Edit or Customize in Plugin Hub opens the real selected plugin.
     */
    fun fromPluginWorkspaceV2Package(pkg: PluginWorkspaceV2Package): StudioProject {
        val workflowById = pkg.workflows.associateBy { it.id }
        val usedNodeIds = mutableSetOf<String>()
        val screens = pkg.screens.ifEmpty {
            listOf(WorkspaceScreenDef(id = "home", title = "Main", blocks = emptyList()))
        }.take(8).mapIndexed { sIdx, scr ->
            val nodes = scr.blocks.take(MAX_NODES_PER_SCREEN).mapIndexed { bIdx, blk ->
                val baseId = blk.id.lowercase(Locale.US).replace(Regex("[^a-z0-9_]+"), "_").trim('_')
                    .ifBlank { "blk_${sIdx}_${bIdx}" }.take(40)
                var uniqueId = baseId
                var suffix = 2
                while (!usedNodeIds.add(uniqueId)) {
                    uniqueId = "${baseId}_$suffix".take(48)
                    suffix++
                }
                val wf = workflowById[blk.workflowId]
                val firstStep = wf?.steps?.firstOrNull()
                val action = when {
                    firstStep?.cairnActionType == "log_habit" -> StudioActionBinding(
                        kind = StudioActionKind.LOG_HABIT,
                        target = firstStep.cairnActionParams["title"] ?: blk.title
                    )
                    firstStep?.cairnActionType == "create_timeblock" -> StudioActionBinding(
                        kind = StudioActionKind.CREATE_TIMEBLOCK,
                        target = firstStep.cairnActionParams["title"] ?: blk.title
                    )
                    firstStep?.type == "navigate_screen" -> StudioActionBinding(
                        kind = StudioActionKind.NAVIGATE_SCREEN,
                        target = firstStep.targetScreenId.ifBlank { blk.targetScreenId }
                    )
                    blk.targetScreenId.isNotBlank() -> StudioActionBinding(
                        kind = StudioActionKind.NAVIGATE_SCREEN,
                        target = blk.targetScreenId
                    )
                    firstStep?.type == "show_message" -> StudioActionBinding(
                        kind = StudioActionKind.SHOW_MESSAGE,
                        target = firstStep.valueTemplate
                    )
                    else -> StudioActionBinding()
                }
                val (kind, props) = when (WorkspaceBlockType.fromId(blk.type)) {
                    WorkspaceBlockType.METRIC_SUMMARY -> StudioNodeKind.METRIC to mapOf(
                        "value" to "0",
                        "unit" to blk.unitLabel.ifBlank { "count" },
                        "delta" to blk.subtitle
                    )
                    WorkspaceBlockType.PROGRESS_BAR -> StudioNodeKind.PROGRESS to mapOf(
                        "current" to "0",
                        "target" to "10",
                        "unit" to blk.unitLabel
                    )
                    WorkspaceBlockType.TIMER -> StudioNodeKind.TIMER_CARD to mapOf(
                        "minutes" to blk.timerMinutes.coerceIn(1, 180).toString(),
                        "mode" to "Focus"
                    )
                    WorkspaceBlockType.FORM -> StudioNodeKind.TEXT_INPUT to mapOf(
                        "placeholder" to blk.subtitle.ifBlank { "Enter value..." },
                        "stateKey" to blk.variableKey.ifBlank { uniqueId }
                    )
                    WorkspaceBlockType.ACTION_BUTTON, WorkspaceBlockType.NAV_LINK -> StudioNodeKind.ACTION_BUTTON to mapOf(
                        "cta" to blk.actionLabel.ifBlank { blk.title }
                    )
                    else -> {
                        if (blk.body.isNotBlank()) {
                            StudioNodeKind.TEXT_BLOCK to mapOf("body" to blk.body)
                        } else {
                            StudioNodeKind.CARD to mapOf("subtitle" to blk.subtitle)
                        }
                    }
                }
                StudioNode(
                    id = uniqueId,
                    type = kind.id,
                    label = blk.title.ifBlank { kind.label }.take(48),
                    props = props,
                    action = action
                )
            }
            StudioScreen(
                id = scr.id.ifBlank { "screen_${sIdx + 1}" }.take(32),
                title = scr.title.ifBlank { "Screen ${sIdx + 1}" }.take(32),
                subtitle = scr.subtitle.take(120),
                nodes = nodes
            )
        }
        return StudioProject(
            studioVersion = 3,
            id = pkg.pluginId.ifBlank { "studio_plugin" }.take(48),
            name = pkg.name.ifBlank { "Imported Plugin" }.take(48),
            summary = pkg.description.take(160),
            version = pkg.version.ifBlank { "1.0.0" },
            placements = pkg.placements.ifEmpty { listOf(PluginPlacementOption.DEDICATED_SCREEN.id) },
            requestedCapabilities = pkg.requestedCapabilities.ifEmpty { listOf(PluginWorkspaceCapability.PLUGIN_STORAGE.id) },
            screens = screens
        )
    }

    /**
     * Compiles a Studio V3 project cleanly into an installable PluginPlatformV2Package
     * so every installed plugin immediately runs natively in Cairn AND contributes its
     * workflows as MCP tools inside the AI Harness.
     */
    fun toPluginWorkspaceV2Package(project: StudioProject): PluginWorkspaceV2Package {
        val safePluginId = project.id.lowercase(Locale.US).replace(Regex("[^a-z0-9_]+"), "_").trim('_')
            .ifBlank { "studio_plugin" }
        val v2Workflows = mutableListOf<WorkspaceWorkflowDef>()
        val usedWorkflowIds = mutableSetOf<String>()
        val v2Caps = project.requestedCapabilities.toMutableSet()
        v2Caps += PluginWorkspaceCapability.PLUGIN_STORAGE.id

        val v2Screens = project.screens.map { screen ->
            val flat = flattenNodes(screen.nodes).map { it.first }
            val blocks = flat.mapNotNull { node ->
                when (node.kind) {
                    StudioNodeKind.ROW, StudioNodeKind.GRID, StudioNodeKind.SECTION -> null
                    StudioNodeKind.CARD -> WorkspaceBlockDef(
                        id = node.id,
                        type = WorkspaceBlockType.CARD.id,
                        title = node.label,
                        subtitle = node.props["subtitle"].orEmpty()
                    )
                    StudioNodeKind.METRIC, StudioNodeKind.LIVE_MCP_METRIC, StudioNodeKind.STREAK_BADGE -> WorkspaceBlockDef(
                        id = node.id,
                        type = WorkspaceBlockType.METRIC_SUMMARY.id,
                        title = node.label,
                        subtitle = node.props["delta"] ?: node.props["caption"].orEmpty(),
                        unitLabel = node.props["unit"] ?: node.props["days"].orEmpty()
                    )
                    StudioNodeKind.PROGRESS -> WorkspaceBlockDef(
                        id = node.id,
                        type = WorkspaceBlockType.PROGRESS_BAR.id,
                        title = node.label,
                        unitLabel = node.props["unit"].orEmpty()
                    )
                    StudioNodeKind.TEXT_BLOCK, StudioNodeKind.CHECKLIST -> WorkspaceBlockDef(
                        id = node.id,
                        type = WorkspaceBlockType.CARD.id,
                        title = node.label,
                        body = node.props["body"] ?: node.props["items"].orEmpty().replace("|", "\n• ").let {
                            if (it.isBlank()) "" else "• $it"
                        }
                    )
                    StudioNodeKind.TIMER_CARD -> WorkspaceBlockDef(
                        id = node.id,
                        type = WorkspaceBlockType.TIMER.id,
                        title = node.label,
                        timerMinutes = node.props["minutes"]?.toIntOrNull()?.coerceIn(1, 180) ?: 25
                    )
                    StudioNodeKind.TEXT_INPUT, StudioNodeKind.TOGGLE, StudioNodeKind.SLIDER -> WorkspaceBlockDef(
                        id = node.id,
                        type = WorkspaceBlockType.FORM.id,
                        title = node.label,
                        subtitle = node.props["placeholder"].orEmpty(),
                        variableKey = node.props["stateKey"].orEmpty()
                    )
                    StudioNodeKind.ACTION_BUTTON,
                    StudioNodeKind.AGENT_TRIGGER,
                    StudioNodeKind.TOOL_RUNNER,
                    StudioNodeKind.PROMPT_SHORTCUT -> {
                        val baseWfId = "wf_${node.id}".take(42)
                        var wfId = baseWfId
                        var wfSuffix = 2
                        while (!usedWorkflowIds.add(wfId)) {
                            wfId = "${baseWfId}_$wfSuffix".take(48)
                            wfSuffix++
                        }
                        val step = when (node.action.kind) {
                            StudioActionKind.LOG_HABIT -> {
                                v2Caps += PluginWorkspaceCapability.CAIRN_WRITE_HABITS_ROUTINES.id
                                WorkspaceWorkflowStep(
                                    stepId = "st_1",
                                    type = "cairn_action",
                                    label = node.label,
                                    cairnActionType = "log_habit",
                                    cairnCapabilityRequired = PluginWorkspaceCapability.CAIRN_WRITE_HABITS_ROUTINES.id,
                                    cairnActionParams = mapOf("title" to node.action.target.ifBlank { node.label })
                                )
                            }
                            StudioActionKind.CREATE_TIMEBLOCK -> {
                                v2Caps += PluginWorkspaceCapability.CAIRN_WRITE_TASKS_TIMEBLOCKS.id
                                WorkspaceWorkflowStep(
                                    stepId = "st_1",
                                    type = "cairn_action",
                                    label = node.label,
                                    cairnActionType = "create_timeblock",
                                    cairnCapabilityRequired = PluginWorkspaceCapability.CAIRN_WRITE_TASKS_TIMEBLOCKS.id,
                                    cairnActionParams = mapOf("title" to node.action.target.ifBlank { node.label })
                                )
                            }
                            StudioActionKind.NAVIGATE_SCREEN -> WorkspaceWorkflowStep(
                                stepId = "st_1",
                                type = "navigate_screen",
                                label = node.label,
                                targetScreenId = node.action.target
                            )
                            else -> WorkspaceWorkflowStep(
                                stepId = "st_1",
                                type = "show_message",
                                label = node.label,
                                valueTemplate = node.props["prompt"] ?: node.props["toolName"] ?: "Triggered ${node.label}"
                            )
                        }
                        v2Workflows += WorkspaceWorkflowDef(
                            id = wfId,
                            name = node.label,
                            description = "Created by Studio V3 for '${node.label}'",
                            triggerType = "button_tap",
                            triggerSourceId = node.id,
                            steps = listOf(step)
                        )
                        WorkspaceBlockDef(
                            id = node.id,
                            type = WorkspaceBlockType.ACTION_BUTTON.id,
                            title = node.label,
                            actionLabel = node.props["cta"] ?: "Run",
                            workflowId = wfId
                        )
                    }
                }
            }
            WorkspaceScreenDef(id = screen.id, title = screen.title, subtitle = screen.subtitle, blocks = blocks)
        }

        // Export explicit Studio-declared MCP workflows
        project.exportedTools.forEach { spec ->
            if (v2Workflows.none { it.id == spec.workflowId }) {
                v2Workflows += WorkspaceWorkflowDef(
                    id = spec.workflowId,
                    name = spec.title,
                    description = spec.description,
                    triggerType = "button_tap",
                    steps = listOf(
                        WorkspaceWorkflowStep(
                            stepId = "st_exp",
                            type = if (spec.actionKind == StudioActionKind.LOG_HABIT.id) "cairn_action" else "show_message",
                            label = spec.title,
                            cairnActionType = if (spec.actionKind == StudioActionKind.LOG_HABIT.id) "log_habit" else "",
                            cairnCapabilityRequired = if (spec.actionKind == StudioActionKind.LOG_HABIT.id)
                                PluginWorkspaceCapability.CAIRN_WRITE_HABITS_ROUTINES.id else "",
                            valueTemplate = spec.target.ifBlank { spec.title }
                        )
                    )
                )
            }
        }

        return PluginWorkspaceV2Package(
            formatVersion = 2,
            pluginId = safePluginId,
            name = project.name,
            description = project.summary,
            author = "Cairn Studio V3",
            version = project.version,
            placements = project.placements.ifEmpty { listOf(PluginPlacementOption.DEDICATED_SCREEN.id) },
            requestedCapabilities = v2Caps.toList(),
            screens = v2Screens,
            workflows = v2Workflows
        )
    }

    // === Internal Tree Helpers ===

    private fun replaceScreenNodes(project: StudioProject, screenId: String, nodes: List<StudioNode>): StudioProject =
        project.copy(screens = project.screens.map { if (it.id == screenId) it.copy(nodes = nodes) else it })

    private fun insertIntoContainer(
        nodes: List<StudioNode>,
        containerId: String,
        child: StudioNode,
        depth: Int
    ): List<StudioNode>? {
        if (depth >= MAX_DEPTH) return null
        var changed = false
        val mapped = nodes.map { n ->
            if (n.id == containerId && n.kind.isContainer) {
                changed = true
                n.copy(children = n.children + child)
            } else if (n.children.isNotEmpty()) {
                val sub = insertIntoContainer(n.children, containerId, child, depth + 1)
                if (sub != null) {
                    changed = true
                    n.copy(children = sub)
                } else n
            } else n
        }
        return if (changed) mapped else null
    }

    private fun mapNodeTree(nodes: List<StudioNode>, targetId: String, fn: (StudioNode) -> StudioNode): List<StudioNode> =
        nodes.map { n ->
            val next = if (n.id == targetId) fn(n) else n
            if (next.children.isNotEmpty()) next.copy(children = mapNodeTree(next.children, targetId, fn)) else next
        }

    private fun removeNodeTree(nodes: List<StudioNode>, targetId: String): List<StudioNode> =
        nodes.filterNot { it.id == targetId }
            .map { n -> if (n.children.isNotEmpty()) n.copy(children = removeNodeTree(n.children, targetId)) else n }

    private fun insertSiblingAfter(nodes: List<StudioNode>, targetId: String, copy: StudioNode): List<StudioNode> = buildList {
        nodes.forEach { n ->
            if (n.id == targetId) {
                add(n)
                add(copy)
            } else {
                add(if (n.children.isNotEmpty()) n.copy(children = insertSiblingAfter(n.children, targetId, copy)) else n)
            }
        }
    }

    private fun reorderInListTree(nodes: List<StudioNode>, targetId: String, delta: Int): List<StudioNode> {
        val idx = nodes.indexOfFirst { it.id == targetId }
        if (idx >= 0) {
            val dest = (idx + delta).coerceIn(0, (nodes.size - 1).coerceAtLeast(0))
            if (idx == dest) return nodes
            val m = nodes.toMutableList()
            val item = m.removeAt(idx)
            m.add(dest, item)
            return m
        }
        return nodes.map { n ->
            if (n.children.isNotEmpty()) n.copy(children = reorderInListTree(n.children, targetId, delta)) else n
        }
    }

    private fun containsDescendant(root: StudioNode, targetId: String): Boolean =
        root.children.any { it.id == targetId || containsDescendant(it, targetId) }

    private fun cloneWithFreshIds(node: StudioNode, seed: Long, counter: IntArray = intArrayOf(1)): StudioNode {
        val seq = counter[0]++
        val newId = DateTimeUtils.nextUniqueId("dup_${node.kind.id}", seed + seq)
        return node.copy(
            id = newId,
            label = "${node.label} Copy".take(48),
            children = node.children.map { c -> cloneWithFreshIds(c, seed, counter) }
        )
    }

    private fun uniqueScreenId(project: StudioProject, title: String): String {
        val base = title.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "screen" }
        var candidate = base
        var i = 2
        while (project.screens.any { it.id == candidate }) {
            candidate = "${base}_$i"
            i++
        }
        return candidate
    }
}
