package com.selfcarehero.nativeapp.plugins.studio

import kotlinx.serialization.Serializable

/**
 * Cairn Studio V3 — Clean, modular, declarative Visual Drag-and-Drop Builder models.
 *
 * Zero arbitrary code execution (no JS, Kotlin, DEX, HTML, WebView, or shell scripts).
 * Every node is a typed declarative component that can render natively in Compose,
 * bind to Cairn state or MCP tools, nest inside containers, undo/redo cleanly,
 * and compile straight into an installable PluginPlatformV2 package.
 */

@Serializable
enum class StudioNodeCategory(val id: String, val label: String) {
    LAYOUT("layout", "Layout"),
    DISPLAY("display", "Display"),
    INPUT("input", "Inputs"),
    AGENT("agent", "AI & MCP")
}

@Serializable
enum class StudioNodeKind(
    val id: String,
    val label: String,
    val category: StudioNodeCategory,
    val isContainer: Boolean = false,
    val defaultProps: Map<String, String> = emptyMap()
) {
    // Layout containers (support nested children)
    CARD(
        id = "card",
        label = "Card Group",
        category = StudioNodeCategory.LAYOUT,
        isContainer = true,
        defaultProps = mapOf("subtitle" to "Grouped section", "tone" to "surface")
    ),
    ROW(
        id = "row",
        label = "Horizontal Row",
        category = StudioNodeCategory.LAYOUT,
        isContainer = true,
        defaultProps = mapOf("gap" to "8")
    ),
    GRID(
        id = "grid",
        label = "2-Column Grid",
        category = StudioNodeCategory.LAYOUT,
        isContainer = true,
        defaultProps = mapOf("columns" to "2")
    ),
    SECTION(
        id = "section",
        label = "Collapsible Section",
        category = StudioNodeCategory.LAYOUT,
        isContainer = true,
        defaultProps = mapOf("collapsed" to "false")
    ),

    // Display blocks
    METRIC(
        id = "metric",
        label = "KPI Metric",
        category = StudioNodeCategory.DISPLAY,
        defaultProps = mapOf("value" to "0", "unit" to "today", "delta" to "+0%")
    ),
    PROGRESS(
        id = "progress",
        label = "Progress Bar",
        category = StudioNodeCategory.DISPLAY,
        defaultProps = mapOf("current" to "2", "target" to "5", "unit" to "steps")
    ),
    TEXT_BLOCK(
        id = "text",
        label = "Heading & Note",
        category = StudioNodeCategory.DISPLAY,
        defaultProps = mapOf("body" to "Describe what belongs here.")
    ),
    CHECKLIST(
        id = "checklist",
        label = "Checklist",
        category = StudioNodeCategory.DISPLAY,
        defaultProps = mapOf("items" to "Prepare space|Start 5-minute sprint|Log takeaway")
    ),
    STREAK_BADGE(
        id = "streak",
        label = "Streak Tile",
        category = StudioNodeCategory.DISPLAY,
        defaultProps = mapOf("days" to "4", "best" to "12", "caption" to "Steady pace")
    ),
    TIMER_CARD(
        id = "timer",
        label = "Focus Timer",
        category = StudioNodeCategory.DISPLAY,
        defaultProps = mapOf("minutes" to "25", "mode" to "Focus")
    ),

    // Interactive Inputs
    TEXT_INPUT(
        id = "input",
        label = "Text Input",
        category = StudioNodeCategory.INPUT,
        defaultProps = mapOf("placeholder" to "Type a note...", "stateKey" to "note")
    ),
    TOGGLE(
        id = "toggle",
        label = "Toggle Switch",
        category = StudioNodeCategory.INPUT,
        defaultProps = mapOf("checked" to "false", "stateKey" to "flag")
    ),
    SLIDER(
        id = "slider",
        label = "Range Slider",
        category = StudioNodeCategory.INPUT,
        defaultProps = mapOf("value" to "5", "min" to "1", "max" to "10", "stateKey" to "energy")
    ),
    ACTION_BUTTON(
        id = "button",
        label = "Action Button",
        category = StudioNodeCategory.INPUT,
        defaultProps = mapOf("cta" to "Run Action", "variant" to "primary")
    ),

    // First-class AI Harness & MCP Blocks
    AGENT_TRIGGER(
        id = "agent_trigger",
        label = "Agent Prompt Button",
        category = StudioNodeCategory.AGENT,
        defaultProps = mapOf(
            "cta" to "Ask Co-Pilot",
            "prompt" to "Review my progress here and suggest one small next step."
        )
    ),
    TOOL_RUNNER(
        id = "tool_runner",
        label = "MCP Tool Runner",
        category = StudioNodeCategory.AGENT,
        defaultProps = mapOf(
            "toolName" to "inspect_today_overview",
            "argsJson" to "{}",
            "cta" to "Run Tool"
        )
    ),
    LIVE_MCP_METRIC(
        id = "live_mcp_metric",
        label = "Live MCP Metric",
        category = StudioNodeCategory.AGENT,
        defaultProps = mapOf(
            "toolName" to "inspect_today_overview",
            "jsonKey" to "completedCount",
            "unit" to "done"
        )
    ),
    PROMPT_SHORTCUT(
        id = "prompt_shortcut",
        label = "Zero-API Share Card",
        category = StudioNodeCategory.AGENT,
        defaultProps = mapOf(
            "prompt" to "Help me plan around my current habits and free windows.",
            "cta" to "Share to External AI"
        )
    );

    companion object {
        fun fromId(raw: String?): StudioNodeKind =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: TEXT_BLOCK
    }
}

@Serializable
enum class StudioActionKind(val id: String, val label: String) {
    NONE("none", "No action"),
    RUN_MCP_TOOL("run_mcp_tool", "Run MCP Tool"),
    OPEN_AGENT_WITH_PROMPT("open_agent_prompt", "Send Prompt to AI Harness"),
    NAVIGATE_SCREEN("navigate_screen", "Go to Screen"),
    LOG_HABIT("log_habit", "Log Habit Check-In"),
    CREATE_TIMEBLOCK("create_timeblock", "Create Time Block"),
    SHOW_MESSAGE("show_message", "Show Confirmation Toast");

    companion object {
        fun fromId(raw: String?): StudioActionKind =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: NONE
    }
}

@Serializable
data class StudioActionBinding(
    val kind: StudioActionKind = StudioActionKind.NONE,
    val target: String = "", // toolName, screenId, prompt text, or toast text
    val argsJson: String = "{}",
    val requiresApproval: Boolean = true
)

@Serializable
data class StudioNode(
    val id: String,
    val type: String = StudioNodeKind.TEXT_BLOCK.id,
    val label: String,
    val props: Map<String, String> = emptyMap(),
    val action: StudioActionBinding = StudioActionBinding(),
    val children: List<StudioNode> = emptyList()
) {
    val kind: StudioNodeKind get() = StudioNodeKind.fromId(type)
}

@Serializable
data class StudioScreen(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val nodes: List<StudioNode> = emptyList()
)

@Serializable
data class StudioToolExportSpec(
    val workflowId: String,
    val title: String,
    val description: String,
    val actionKind: String = StudioActionKind.SHOW_MESSAGE.id,
    val target: String = ""
)

@Serializable
data class StudioProject(
    val studioVersion: Int = 3,
    val id: String,
    val name: String,
    val summary: String = "",
    val version: String = "1.0.0",
    val placements: List<String> = listOf("dedicated_screen", "today_card"),
    val requestedCapabilities: List<String> = listOf("plugin.storage"),
    val screens: List<StudioScreen> = emptyList(),
    val exportedTools: List<StudioToolExportSpec> = emptyList()
)

data class StudioTemplateSpec(
    val id: String,
    val name: String,
    val tagline: String,
    val badge: String,
    val project: StudioProject
)

data class StudioEditorState(
    val project: StudioProject,
    val activeScreenId: String,
    val selectedNodeId: String? = null,
    val undoStack: List<StudioProject> = emptyList(),
    val redoStack: List<StudioProject> = emptyList()
) {
    val activeScreen: StudioScreen?
        get() = project.screens.firstOrNull { it.id == activeScreenId } ?: project.screens.firstOrNull()
}
