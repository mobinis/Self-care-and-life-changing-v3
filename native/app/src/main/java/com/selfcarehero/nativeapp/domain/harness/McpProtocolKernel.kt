package com.selfcarehero.nativeapp.domain.harness

import com.selfcarehero.nativeapp.domain.AgentToolDefinition
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.ToolRiskTier
import com.selfcarehero.nativeapp.domain.WholeAppControlRegistry
import com.selfcarehero.nativeapp.plugins.InstalledPluginWorkspaceV2
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceCapability
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Package
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale

/**
 * Open-source standard MCP (Model Context Protocol) JSON-RPC 2.0 Kernel for Cairn.
 *
 * Implements the core MCP 2025-03-26 stateless wire methods:
 * - initialize
 * - tools/list (built-in WholeAppControlRegistry + enabled Plugin-contributed tools)
 * - tools/call (permission-gated, hard-alarm immutable, read-only or approval-required)
 * - resources/list & resources/read (safe non-sensitive summaries)
 * - prompts/list & prompts/get (open-source role presets)
 *
 * Plus export helpers for `.mcp.json` (Cursor / Claude Desktop / Cline / OpenCode / FastMCP)
 * and A2A (Agent-to-Agent) Agent Card JSON.
 */

object McpErrorCodes {
    const val PARSE_ERROR = -32700
    const val INVALID_REQUEST = -32600
    const val METHOD_NOT_FOUND = -32601
    const val INVALID_PARAMS = -32602
    const val INTERNAL_ERROR = -32603
    const val PERMISSION_DENIED = -32001
    const val SAFETY_LOCKED = -32002
}

@Serializable
data class McpToolDescriptor(
    val name: String,
    val title: String,
    val description: String,
    val inputSchema: JsonObject,
    val category: String,
    val riskTier: ToolRiskTier,
    val source: String = "builtin", // "builtin" | "plugin"
    val pluginId: String? = null,
    val pluginName: String? = null,
    val workflowId: String? = null,
    val requiredCapability: String? = null,
    val supportsUndo: Boolean = true,
    val readOnlyHint: Boolean = false
)

@Serializable
data class McpResourceDescriptor(
    val uri: String,
    val name: String,
    val description: String,
    val mimeType: String = "application/json"
)

@Serializable
data class McpPromptDescriptor(
    val name: String,
    val title: String,
    val description: String,
    val arguments: List<String> = emptyList()
)

@Serializable
data class PluginToolBindingSpec(
    val pluginId: String,
    val pluginName: String,
    val workflowId: String,
    val workflowTitle: String,
    val description: String,
    val requiredCapability: String = PluginWorkspaceCapability.PLUGIN_STORAGE.id,
    val riskTier: ToolRiskTier = ToolRiskTier.LOW_RISK,
    val parametersSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {})
    }
)

object McpProtocolKernel {
    const val PROTOCOL_VERSION = "2025-03-26"
    const val SERVER_NAME = "cairn-local-mcp"
    const val SERVER_VERSION = "3.0.0"
    const val MAX_RPC_BYTES = 128 * 1024
    const val MAX_ARGS_BYTES = 16 * 1024
    const val MAX_JSON_NESTING_DEPTH = 32

    private val SAFE_TOOL_NAME_REGEX = Regex("^[a-zA-Z0-9_.:-]{1,96}$")
    private val UNSAFE_SLUG_CHARS = Regex("[^a-z0-9_]+")
    private val LOCKED_DELIVERY_MODES = setOf("hard", "intrusive", "alarm", "wakeup", "wake_up", "medicine", "urgent")

    fun isSafeToolName(raw: String): Boolean = SAFE_TOOL_NAME_REGEX.matches(raw.trim())

    /**
     * Checks JSON nesting depth without invoking recursive parsers so depth-bombs
     * (`[[[[...]]]]` / `{{{{...}}}}`) fail fast without risking StackOverflowError.
     */
    fun exceedsJsonNestingDepth(rawJson: String, maxDepth: Int = MAX_JSON_NESTING_DEPTH): Boolean {
        var depth = 0
        var inString = false
        var escaped = false
        for (c in rawJson) {
            if (escaped) {
                escaped = false
                continue
            }
            if (c == '\\' && inString) {
                escaped = true
                continue
            }
            if (c == '"') {
                inString = !inString
                continue
            }
            if (!inString) {
                if (c == '{' || c == '[') {
                    depth++
                    if (depth > maxDepth) return true
                } else if (c == '}' || c == ']') {
                    if (depth > 0) depth--
                }
            }
        }
        return false
    }

    /**
     * Single canonical helper for plugin MCP tool names.
     * Appends a short deterministic hash suffix only when sanitization altered the raw
     * ID (e.g. `my-app` vs `my_app`) so distinct plugins can never silently collide.
     */
    fun buildPluginToolName(pluginId: String, workflowId: String): String {
        val pk = slugWithCollisionGuard(pluginId)
        val wk = slugWithCollisionGuard(workflowId)
        return "plugin_${pk}__${wk}".take(96)
    }

    private fun slugWithCollisionGuard(raw: String): String {
        val normalized = raw.trim()
        val slug = normalized.lowercase(Locale.US).replace(UNSAFE_SLUG_CHARS, "_").trim('_').ifBlank { "item" }
        val needsHash = slug != normalized.lowercase(Locale.US)
        if (!needsHash) return slug.take(32)
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(normalized.toByteArray(StandardCharsets.UTF_8))
        val shortHash = digest.take(2).joinToString("") { "%02x".format(it) }
        return "${slug.take(27)}_$shortHash"
    }

    /**
     * Strict hard-alarm lock shared across MCP Kernel, HITL Gatekeeper, and Harness.
     */
    fun isHardAlarmMutationAttempt(toolName: String, args: JsonObject): Boolean {
        if (toolName != "create_gentle_reminder") return false
        val mode = (args["deliveryMode"] as? JsonPrimitive)
            ?.takeIf { it.isString }
            ?.content
            ?.trim()
            ?.lowercase(Locale.US)
            .orEmpty()
        if (mode in LOCKED_DELIVERY_MODES) return true
        val hardFlag = (args["hardAlarmEnabled"] as? JsonPrimitive)?.booleanOrNull == true
        val hardStr = (args["hardAlarmEnabled"] as? JsonPrimitive)?.content?.trim()?.lowercase(Locale.US)
        return hardFlag || hardStr == "true" || hardStr == "1"
    }

    private fun safeString(obj: JsonObject, key: String): String =
        (obj[key] as? JsonPrimitive)?.takeIf { it.isString }?.content
            ?: (obj[key] as? JsonPrimitive)?.content
            ?: ""

    private fun utf8ByteSize(text: String): Int = text.toByteArray(StandardCharsets.UTF_8).size

    /**
     * Bridges enabled Plugin Platform V2 workflows into typed MCP tools so the
     * AI Harness and external clients can discover & invoke plugin capabilities safely.
     */
    fun extractPluginToolSpecs(
        installed: List<InstalledPluginWorkspaceV2>,
        packagesById: Map<String, PluginWorkspaceV2Package> = emptyMap()
    ): List<PluginToolBindingSpec> = buildList {
        installed
            .filter { it.enabled }
            .forEach { record ->
                val pkg = packagesById[record.pluginId]
                if (record.pluginId.isBlank()) return@forEach

                if (pkg != null && pkg.workflows.isNotEmpty()) {
                    pkg.workflows.take(12).forEach { wf ->
                        if (wf.id.isBlank()) return@forEach
                        val explicitCap = wf.steps.firstNotNullOfOrNull { s ->
                            s.cairnCapabilityRequired.takeIf { it.isNotBlank() }
                        }
                        val hasCairnAction = wf.steps.any { s ->
                            s.type == "cairn_action" || s.cairnActionType.isNotBlank()
                        }
                        val hasWriteStep = hasCairnAction || wf.steps.any { step ->
                            step.type == "save_record" ||
                                step.type == "update_record" ||
                                step.type == "delete_record"
                        }
                        val reqCap = explicitCap ?: when {
                            wf.steps.any { it.cairnActionType == "log_habit" } ->
                                PluginWorkspaceCapability.CAIRN_WRITE_HABITS_ROUTINES.id
                            wf.steps.any { it.cairnActionType == "create_goal" } ->
                                PluginWorkspaceCapability.CAIRN_WRITE_GOALS.id
                            wf.steps.any { it.cairnActionType == "create_timeblock" } ->
                                PluginWorkspaceCapability.CAIRN_WRITE_TASKS_TIMEBLOCKS.id
                            wf.steps.any { it.cairnActionType == "create_reminder" } ->
                                PluginWorkspaceCapability.CAIRN_WRITE_REMINDERS_NON_ALARM.id
                            wf.steps.any { it.cairnActionType == "add_learning" } ->
                                PluginWorkspaceCapability.CAIRN_WRITE_LEARNING.id
                            else -> PluginWorkspaceCapability.PLUGIN_STORAGE.id
                        }
                        val risk = when {
                            reqCap == PluginWorkspaceCapability.CAIRN_WRITE_GOALS.id ||
                                reqCap == PluginWorkspaceCapability.CAIRN_WRITE_TASKS_TIMEBLOCKS.id ||
                                reqCap == PluginWorkspaceCapability.CAIRN_WRITE_REMINDERS_NON_ALARM.id ->
                                ToolRiskTier.CONSEQUENTIAL
                            hasWriteStep -> ToolRiskTier.LOW_RISK
                            else -> ToolRiskTier.READ_ONLY
                        }
                        add(
                            PluginToolBindingSpec(
                                pluginId = record.pluginId,
                                pluginName = record.name,
                                workflowId = wf.id,
                                workflowTitle = wf.name.ifBlank { wf.id },
                                description = "Run plugin '${record.name}' workflow '${wf.name.ifBlank { wf.id }}'.",
                                requiredCapability = reqCap,
                                riskTier = risk,
                                parametersSchema = buildJsonObject {
                                    put("type", "object")
                                    put("properties", buildJsonObject {
                                        put("input", buildJsonObject {
                                            put("type", "string")
                                            put("description", "Optional text or value passed into the workflow.")
                                        })
                                        put("recordId", buildJsonObject {
                                            put("type", "string")
                                            put("description", "Optional target plugin record ID.")
                                        })
                                    })
                                }
                            )
                        )
                    }
                } else {
                    add(
                        PluginToolBindingSpec(
                            pluginId = record.pluginId,
                            pluginName = record.name,
                            workflowId = "open_workspace",
                            workflowTitle = "Open ${record.name}",
                            description = "Open the '${record.name}' plugin workspace inside Cairn.",
                            requiredCapability = PluginWorkspaceCapability.PLUGIN_STORAGE.id,
                            riskTier = ToolRiskTier.READ_ONLY
                        )
                    )
                }
            }
    }

    fun listAllTools(
        pluginSpecs: List<PluginToolBindingSpec> = emptyList(),
        grantedCapsByPlugin: Map<String, Set<String>> = emptyMap(),
        includeDisabledPlugins: Boolean = false
    ): List<McpToolDescriptor> = buildList {
        WholeAppControlRegistry.TOOLS.forEach { def ->
            add(def.toMcpDescriptor())
        }
        val usedNames = WholeAppControlRegistry.TOOLS.map { it.name }.toMutableSet()
        pluginSpecs.forEach { spec ->
            val granted = grantedCapsByPlugin[spec.pluginId].orEmpty()
            val allowed = spec.requiredCapability == PluginWorkspaceCapability.PLUGIN_STORAGE.id ||
                spec.requiredCapability in granted
            if (!allowed && !includeDisabledPlugins) return@forEach
            val toolName = buildPluginToolName(spec.pluginId, spec.workflowId)
            if (!usedNames.add(toolName)) return@forEach
            add(
                McpToolDescriptor(
                    name = toolName,
                    title = "${spec.pluginName}: ${spec.workflowTitle}",
                    description = spec.description,
                    inputSchema = spec.parametersSchema,
                    category = "plugin",
                    riskTier = spec.riskTier,
                    source = "plugin",
                    pluginId = spec.pluginId,
                    pluginName = spec.pluginName,
                    workflowId = spec.workflowId,
                    requiredCapability = spec.requiredCapability,
                    supportsUndo = false,
                    readOnlyHint = spec.riskTier == ToolRiskTier.READ_ONLY
                )
            )
        }
    }

    fun AgentToolDefinition.toMcpDescriptor(): McpToolDescriptor = McpToolDescriptor(
        name = name,
        title = label,
        description = description,
        inputSchema = parametersSchema,
        category = category,
        riskTier = riskTier,
        source = "builtin",
        supportsUndo = supportsUndo,
        readOnlyHint = riskTier == ToolRiskTier.READ_ONLY
    )

    fun listResources(): List<McpResourceDescriptor> = listOf(
        McpResourceDescriptor(
            uri = "cairn://today/overview",
            name = "Today Overview",
            description = "Active habits, completion progress, and minimum viable day status."
        ),
        McpResourceDescriptor(
            uri = "cairn://timeblocks/today",
            name = "Today Time Blocks",
            description = "Scheduled and flexible time blocks for the current date."
        ),
        McpResourceDescriptor(
            uri = "cairn://goals/roadmap",
            name = "Goals & Roadmap",
            description = "Active goals and open roadmap milestones."
        ),
        McpResourceDescriptor(
            uri = "cairn://learning/due",
            name = "Due Recall & Learning",
            description = "Spaced repetition and Feynman recall items due today."
        ),
        McpResourceDescriptor(
            uri = "cairn://plugins/registry",
            name = "Installed Plugins & Capabilities",
            description = "Enabled declarative plugins and their granted MCP capabilities."
        )
    )

    fun listPrompts(): List<McpPromptDescriptor> = AgentRolePreset.entries.map { preset ->
        McpPromptDescriptor(
            name = preset.id,
            title = preset.label,
            description = preset.description,
            arguments = listOf("user_goal")
        )
    }

    /**
     * Handles a single raw JSON-RPC 2.0 MCP message deterministically.
     * Mutating tools are never auto-executed here unless [allowWrite] is true AND
     * hard-alarm safety boundaries pass.
     */
    fun dispatchJsonRpc(
        rawJson: String,
        state: AppState,
        pluginSpecs: List<PluginToolBindingSpec> = emptyList(),
        grantedCapsByPlugin: Map<String, Set<String>> = emptyMap(),
        allowWrite: Boolean = false,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis(),
        onPluginToolInvoke: ((PluginToolBindingSpec, JsonObject) -> Result<JsonObject>)? = null
    ): JsonObject {
        if ('\u0000' in rawJson || utf8ByteSize(rawJson) > MAX_RPC_BYTES) {
            return errorResponse(JsonNull, McpErrorCodes.INVALID_REQUEST, "Payload rejected (UTF-8 size limit or null byte).")
        }
        if (exceedsJsonNestingDepth(rawJson)) {
            return errorResponse(JsonNull, McpErrorCodes.INVALID_REQUEST, "Payload exceeded maximum JSON nesting depth ($MAX_JSON_NESTING_DEPTH).")
        }
        val root = runCatching { CloudAiHubEngine.hubJson.parseToJsonElement(rawJson) as? JsonObject }.getOrNull()
            ?: return errorResponse(JsonNull, McpErrorCodes.PARSE_ERROR, "Invalid JSON object payload.")

        val rpcId: JsonElement = root["id"] ?: JsonNull
        val jsonrpc = safeString(root, "jsonrpc")
        val method = safeString(root, "method").trim()
        if (jsonrpc != "2.0" || method.isBlank()) {
            return errorResponse(rpcId, McpErrorCodes.INVALID_REQUEST, "Expected jsonrpc='2.0' and non-empty method.")
        }
        val params = (root["params"] as? JsonObject) ?: buildJsonObject {}

        return when (method) {
            "initialize" -> okResponse(
                rpcId,
                buildJsonObject {
                    put("protocolVersion", PROTOCOL_VERSION)
                    put("serverInfo", buildJsonObject {
                        put("name", SERVER_NAME)
                        put("version", SERVER_VERSION)
                    })
                    put("capabilities", buildJsonObject {
                        put("tools", buildJsonObject { put("listChanged", true) })
                        put("resources", buildJsonObject { put("listChanged", false) })
                        put("prompts", buildJsonObject { put("listChanged", false) })
                    })
                }
            )
            "tools/list" -> {
                val allTools = listAllTools(pluginSpecs, grantedCapsByPlugin)
                okResponse(
                    rpcId,
                    buildJsonObject {
                        put("tools", buildJsonArray {
                            allTools.forEach { t ->
                                add(buildJsonObject {
                                    put("name", t.name)
                                    put("title", t.title)
                                    put("description", t.description)
                                    put("inputSchema", t.inputSchema)
                                    put("annotations", buildJsonObject {
                                        put("readOnlyHint", t.readOnlyHint)
                                        put("riskTier", t.riskTier.name)
                                        put("source", t.source)
                                        t.pluginId?.let { put("pluginId", it) }
                                    })
                                })
                            }
                        })
                    }
                )
            }
            "tools/call" -> {
                val name = safeString(params, "name").trim()
                if (!isSafeToolName(name)) {
                    return errorResponse(rpcId, McpErrorCodes.INVALID_PARAMS, "Invalid or missing tool name.")
                }
                val argsRaw = params["arguments"]
                val args: JsonObject = when (argsRaw) {
                    null, JsonNull -> buildJsonObject {}
                    is JsonObject -> argsRaw
                    else -> return errorResponse(rpcId, McpErrorCodes.INVALID_PARAMS, "Tool arguments must be a JSON object.")
                }
                if (utf8ByteSize(args.toString()) > MAX_ARGS_BYTES) {
                    return errorResponse(rpcId, McpErrorCodes.INVALID_PARAMS, "Tool arguments exceed $MAX_ARGS_BYTES UTF-8 byte limit.")
                }

                // Hard alarm safety lock applies to all callers unconditionally
                if (isHardAlarmMutationAttempt(name, args)) {
                    return errorResponse(
                        rpcId,
                        McpErrorCodes.SAFETY_LOCKED,
                        "Hard wake-up and medicine alarms are permanently locked against AI or MCP edits."
                    )
                }

                // Check plugin-contributed tools first
                if (name.startsWith("plugin_")) {
                    val matched = pluginSpecs.firstOrNull { spec ->
                        name == buildPluginToolName(spec.pluginId, spec.workflowId)
                    } ?: return errorResponse(rpcId, McpErrorCodes.METHOD_NOT_FOUND, "Unknown plugin tool '$name'.")

                    val granted = grantedCapsByPlugin[matched.pluginId].orEmpty()
                    val permitted = matched.requiredCapability == PluginWorkspaceCapability.PLUGIN_STORAGE.id ||
                        matched.requiredCapability in granted
                    if (!permitted) {
                        return errorResponse(
                            rpcId,
                            McpErrorCodes.PERMISSION_DENIED,
                            "Plugin '${matched.pluginName}' lacks granted capability '${matched.requiredCapability}'."
                        )
                    }
                    if (matched.riskTier != ToolRiskTier.READ_ONLY && !allowWrite) {
                        return okResponse(
                            rpcId,
                            buildJsonObject {
                                put("isError", false)
                                put("stagedForApproval", true)
                                put("content", buildJsonArray {
                                    add(buildJsonObject {
                                        put("type", "text")
                                        put("text", "Approval required before running plugin workflow '${matched.workflowTitle}'.")
                                    })
                                })
                            }
                        )
                    }
                    val invoker = onPluginToolInvoke
                    val pluginOutcome = if (invoker != null) {
                        invoker(matched, args)
                    } else {
                        Result.success(buildJsonObject {
                            put("pluginId", matched.pluginId)
                            put("workflowId", matched.workflowId)
                            put("dryRun", true)
                            put("message", "Ready to run '${matched.workflowTitle}' inside ${matched.pluginName}.")
                        })
                    }
                    return pluginOutcome.fold(
                        onSuccess = { payload ->
                            okResponse(
                                rpcId,
                                buildJsonObject {
                                    put("isError", false)
                                    put("content", buildJsonArray {
                                        add(buildJsonObject {
                                            put("type", "text")
                                            put("text", CloudAiHubEngine.hubJson.encodeToString(JsonObject.serializer(), payload))
                                        })
                                    })
                                }
                            )
                        },
                        onFailure = { err ->
                            okResponse(
                                rpcId,
                                buildJsonObject {
                                    put("isError", true)
                                    put("content", buildJsonArray {
                                        add(buildJsonObject {
                                            put("type", "text")
                                            put("text", err.message ?: "Plugin workflow failed.")
                                        })
                                    })
                                }
                            )
                        }
                    )
                }

                // Built-in WholeAppControlRegistry tool
                val def = WholeAppControlRegistry.findTool(name)
                    ?: return errorResponse(rpcId, McpErrorCodes.METHOD_NOT_FOUND, "Unknown MCP tool '$name'.")

                if (def.riskTier != ToolRiskTier.READ_ONLY && !allowWrite) {
                    val summary = WholeAppControlRegistry.describeArgumentsSummary(name, args)
                    return okResponse(
                        rpcId,
                        buildJsonObject {
                            put("isError", false)
                            put("stagedForApproval", true)
                            put("riskTier", def.riskTier.name)
                            put("content", buildJsonArray {
                                add(buildJsonObject {
                                    put("type", "text")
                                    put("text", "Approval required: $summary")
                                })
                            })
                        }
                    )
                }

                val exec = WholeAppControlRegistry.executeTool(
                    state = state,
                    toolName = name,
                    args = args,
                    todayStr = todayStr,
                    nowMs = nowMs,
                    allowWrite = allowWrite && def.riskTier != ToolRiskTier.READ_ONLY
                )
                okResponse(
                    rpcId,
                    buildJsonObject {
                        put("isError", !exec.ok)
                        put("summary", exec.summary)
                        put("content", buildJsonArray {
                            add(buildJsonObject {
                                put("type", "text")
                                put("text", CloudAiHubEngine.hubJson.encodeToString(JsonObject.serializer(), exec.outputJson))
                            })
                        })
                    }
                )
            }
            "resources/list" -> okResponse(
                rpcId,
                buildJsonObject {
                    put("resources", buildJsonArray {
                        listResources().forEach { r ->
                            add(buildJsonObject {
                                put("uri", r.uri)
                                put("name", r.name)
                                put("description", r.description)
                                put("mimeType", r.mimeType)
                            })
                        }
                    })
                }
            )
            "resources/read" -> {
                val uri = safeString(params, "uri").trim()
                val text = when (uri) {
                    "cairn://today/overview" -> {
                        val r = WholeAppControlRegistry.executeTool(state, "inspect_today_overview", buildJsonObject {}, todayStr, nowMs, false)
                        CloudAiHubEngine.hubJson.encodeToString(JsonObject.serializer(), r.outputJson)
                    }
                    "cairn://timeblocks/today" -> {
                        val r = WholeAppControlRegistry.executeTool(state, "list_time_blocks", buildJsonObject {}, todayStr, nowMs, false)
                        CloudAiHubEngine.hubJson.encodeToString(JsonObject.serializer(), r.outputJson)
                    }
                    "cairn://goals/roadmap" -> {
                        val r = WholeAppControlRegistry.executeTool(state, "list_goals_and_roadmap", buildJsonObject {}, todayStr, nowMs, false)
                        CloudAiHubEngine.hubJson.encodeToString(JsonObject.serializer(), r.outputJson)
                    }
                    "cairn://learning/due" -> {
                        val r = WholeAppControlRegistry.executeTool(state, "list_due_recall_and_learning", buildJsonObject {}, todayStr, nowMs, false)
                        CloudAiHubEngine.hubJson.encodeToString(JsonObject.serializer(), r.outputJson)
                    }
                    "cairn://plugins/registry" -> CloudAiHubEngine.hubJson.encodeToString(
                        buildJsonObject {
                            put("pluginTools", buildJsonArray {
                                pluginSpecs.forEach { s ->
                                    add(buildJsonObject {
                                        put("toolName", buildPluginToolName(s.pluginId, s.workflowId))
                                        put("pluginId", s.pluginId)
                                        put("pluginName", s.pluginName)
                                        put("workflowId", s.workflowId)
                                        put("requiredCapability", s.requiredCapability)
                                    })
                                }
                            })
                        }
                    )
                    else -> return errorResponse(rpcId, McpErrorCodes.INVALID_PARAMS, "Unknown resource URI '$uri'.")
                }
                okResponse(
                    rpcId,
                    buildJsonObject {
                        put("contents", buildJsonArray {
                            add(buildJsonObject {
                                put("uri", uri)
                                put("mimeType", "application/json")
                                put("text", text)
                            })
                        })
                    }
                )
            }
            "prompts/list" -> okResponse(
                rpcId,
                buildJsonObject {
                    put("prompts", buildJsonArray {
                        listPrompts().forEach { p ->
                            add(buildJsonObject {
                                put("name", p.name)
                                put("title", p.title)
                                put("description", p.description)
                            })
                        }
                    })
                }
            )
            "prompts/get" -> {
                val promptName = safeString(params, "name").trim()
                val preset = AgentRolePreset.fromId(promptName)
                    ?: return errorResponse(rpcId, McpErrorCodes.INVALID_PARAMS, "Unknown prompt '$promptName'.")
                val promptArgs = params["arguments"] as? JsonObject
                val goal = promptArgs?.let { safeString(it, "user_goal") }.orEmpty()
                okResponse(
                    rpcId,
                    buildJsonObject {
                        put("description", preset.description)
                        put("messages", buildJsonArray {
                            add(buildJsonObject {
                                put("role", "user")
                                put("content", buildJsonObject {
                                    put("type", "text")
                                    put("text", buildString {
                                        appendLine(preset.systemInstruction)
                                        if (goal.isNotBlank()) {
                                            appendLine()
                                            appendLine("Goal: $goal")
                                        }
                                    }.trim())
                                })
                            })
                        })
                    }
                )
            }
            else -> errorResponse(rpcId, McpErrorCodes.METHOD_NOT_FOUND, "Unsupported MCP method '$method'.")
        }
    }

    fun isLocalBridgeUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank() || trimmed.length > 2_048) return false
        if (trimmed.any { it.isISOControl() || it.isWhitespace() }) return false
        val uri = runCatching { java.net.URI(trimmed) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
        if (scheme != "http" && scheme != "https") return false
        if (!uri.userInfo.isNullOrBlank()) return false
        val host = uri.host?.lowercase(Locale.ROOT)?.removePrefix("[")?.removeSuffix("]") ?: return false
        return host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2" || host == "::1"
    }

    /**
     * Generates a portable `.mcp.json` configuration usable by Cursor, Claude Desktop,
     * Cline, OpenCode, or FastMCP local bridges without embedding any API keys.
     */
    fun exportMcpJsonConfig(
        localBridgeUrl: String = "http://127.0.0.1:8787/mcp",
        includePluginCount: Int = 0
    ): String {
        val safeUrl = if (isLocalBridgeUrl(localBridgeUrl)) localBridgeUrl.trim() else "http://127.0.0.1:8787/mcp"
        val doc = buildJsonObject {
            put("mcpServers", buildJsonObject {
                put(SERVER_NAME, buildJsonObject {
                    put("type", "http")
                    put("url", safeUrl)
                    put("description", "Cairn local MCP tool server (${WholeAppControlRegistry.TOOLS.size} built-in + $includePluginCount plugin tools)")
                    put("headers", buildJsonObject {
                        put("X-Cairn-Protocol", PROTOCOL_VERSION)
                    })
                })
            })
        }
        return formatPrettyJson(doc)
    }

    /**
     * Generates an A2A (Agent-to-Agent) Agent Card describing Cairn's capabilities,
     * supported protocols, and human-approval guarantees.
     */
    fun exportA2aAgentCard(
        pluginSpecs: List<PluginToolBindingSpec> = emptyList()
    ): String {
        val card = buildJsonObject {
            put("name", "Cairn Personal Action Agent")
            put("version", SERVER_VERSION)
            put("description", "Privacy-first local planning, habit, focus, learning, and visual plugin agent with strict human-in-the-loop approval.")
            put("protocols", buildJsonArray {
                add(JsonPrimitive("mcp/$PROTOCOL_VERSION"))
                add(JsonPrimitive("hermes-xml"))
                add(JsonPrimitive("react-text"))
                add(JsonPrimitive("openai-tool-calls"))
                add(JsonPrimitive("anthropic-tool-use"))
                add(JsonPrimitive("gemini-function-call"))
                add(JsonPrimitive("cairn-share-roundtrip-v3"))
            })
            put("capabilities", buildJsonObject {
                put("streaming", false)
                put("humanInTheLoop", true)
                put("undoCheckpoints", true)
                put("hardAlarmLocked", true)
                put("keylessRoundTrip", true)
            })
            put("skills", buildJsonArray {
                AgentRolePreset.entries.forEach { preset ->
                    add(buildJsonObject {
                        put("id", preset.id)
                        put("name", preset.label)
                        put("description", preset.description)
                    })
                }
            })
            put("toolCount", WholeAppControlRegistry.TOOLS.size + pluginSpecs.size)
        }
        return formatPrettyJson(card)
    }

    fun formatCompactToolManifest(
        tools: List<McpToolDescriptor>,
        maxTools: Int = 24
    ): String = buildString {
        tools.take(maxTools).forEach { tool ->
            val tier = when (tool.riskTier) {
                ToolRiskTier.READ_ONLY -> "READ"
                ToolRiskTier.LOW_RISK -> "LOW"
                ToolRiskTier.CONSEQUENTIAL -> "APPROVE"
                ToolRiskTier.SENSITIVE -> "SENSITIVE"
            }
            val props = (tool.inputSchema["properties"] as? JsonObject)?.keys?.take(6)?.joinToString(", ").orEmpty()
            appendLine("- ${tool.name}($props) [$tier]: ${tool.description.take(110)}")
        }
    }.trim()

    private fun okResponse(id: JsonElement, result: JsonObject): JsonObject = buildJsonObject {
        put("jsonrpc", "2.0")
        put("id", id)
        put("result", result)
    }

    private fun errorResponse(id: JsonElement, code: Int, message: String): JsonObject = buildJsonObject {
        put("jsonrpc", "2.0")
        put("id", id)
        put("error", buildJsonObject {
            put("code", code)
            put("message", message)
        })
    }

    private fun formatPrettyJson(obj: JsonObject): String =
        CloudAiHubEngine.hubJson.encodeToString(JsonObject.serializer(), obj)
}
