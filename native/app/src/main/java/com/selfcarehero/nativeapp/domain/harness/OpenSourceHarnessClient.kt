package com.selfcarehero.nativeapp.domain.harness

import com.selfcarehero.nativeapp.domain.AgentConversationTurn
import com.selfcarehero.nativeapp.domain.AgentToolDefinition
import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.DirectAiTransportClient
import com.selfcarehero.nativeapp.domain.DirectAiTurnResponse
import com.selfcarehero.nativeapp.domain.ParsedToolInvocation
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.Base64
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Open-source Agent Harness Client & CLI Command Layer:
 * - Connects Cairn directly to an external headless OpenCode server (`opencode serve`, port 4096),
 *   Goose/OpenHands ACP-compatible HTTP bridge, or local MCP HTTP server.
 * - Enforces strict SSRF/TLS rules (`CloudAiHubEngine.isSafeServerBaseUrl`), disables redirects,
 *   validates headers, bounds response sizes, and supports HTTP Basic Auth.
 * - Provides deterministic slash/CLI commands (`/help`, `/status`, `/tools`, `/squad`, `/oauth`,
 *   `/server`, `/connect`, `/mcp`, `/export`, `/clear`) with zero shell execution.
 */

@Serializable
data class CliLaunchRecipe(
    val id: String,
    val title: String,
    val subtitle: String,
    val command: String,
    val defaultUrl: String
)

data class HarnessServerHealth(
    val reachable: Boolean,
    val statusCode: Int = 0,
    val label: String,
    val detail: String
)

sealed interface HarnessCliAction {
    data class ShowMessage(val title: String, val body: String) : HarnessCliAction
    data class RunSquad(val squadId: String, val prompt: String) : HarnessCliAction
    data object TriggerOpenRouterOAuth : HarnessCliAction
    data class ConfigureServer(val url: String) : HarnessCliAction
    data object ProbeServer : HarnessCliAction
    data class DryRunMcpTool(val toolName: String, val argsJson: JsonObject) : HarnessCliAction
    data class ExportConfig(val kind: String) : HarnessCliAction // "opencode" | "mcp" | "a2a"
    data object ClearThread : HarnessCliAction
    data class ForwardToAgent(val prompt: String) : HarnessCliAction
}

object OpenSourceHarnessClient {
    private val SAFE_SESSION_ID_REGEX = Regex("^[A-Za-z0-9._\\-]{2,128}$")

    val CLI_LAUNCH_RECIPES: List<CliLaunchRecipe> = listOf(
        CliLaunchRecipe(
            id = "opencode_usb",
            title = "OpenCode Server (USB)",
            subtitle = "Full CLI coding & multi-agent harness over USB",
            command = "opencode serve --port 4096 --hostname 127.0.0.1\nadb reverse tcp:4096 tcp:4096",
            defaultUrl = "http://127.0.0.1:4096"
        ),
        CliLaunchRecipe(
            id = "opencode_tailscale",
            title = "OpenCode (Tailscale HTTPS)",
            subtitle = "Reach your PC agent securely from any Wi-Fi or cellular",
            command = "opencode serve --port 4096 --hostname 127.0.0.1\ntailscale serve https / http://127.0.0.1:4096",
            defaultUrl = "https://your-machine.tailnet.ts.net"
        ),
        CliLaunchRecipe(
            id = "goose_acp",
            title = "Goose Agent (MCP + ACP)",
            subtitle = "Linux Foundation open-source agent with 70+ MCP extensions",
            command = "goose acp\n# Or expose web/HTTP gateway behind Tailscale Serve HTTPS",
            defaultUrl = "https://your-machine.tailnet.ts.net"
        ),
        CliLaunchRecipe(
            id = "ollama_usb",
            title = "Ollama Local Models",
            subtitle = "Zero-cost offline open weights with function calling",
            command = "ollama serve\nollama pull llama3.2\nadb reverse tcp:11434 tcp:11434",
            defaultUrl = "http://127.0.0.1:11434"
        )
    )

    fun buildBasicAuthHeader(username: String, password: String): String? {
        val u = username.trim()
        val p = password
        if (u.isEmpty() && p.isEmpty()) return null
        val raw = "$u:$p".toByteArray(StandardCharsets.UTF_8)
        return "Basic " + Base64.getEncoder().encodeToString(raw)
    }

    fun buildOpenCodeHeaders(username: String = "", password: String = "", apiKey: String = ""): Map<String, String> = buildMap {
        put("Content-Type", "application/json; charset=utf-8")
        put("Accept", "application/json")
        val basic = buildBasicAuthHeader(username, password)
        if (basic != null) {
            put("Authorization", basic)
        } else if (apiKey.isNotBlank()) {
            put("Authorization", "Bearer ${apiKey.trim()}")
        }
    }

    /**
     * Executes one full turn against a headless `opencode serve` HTTP backend:
     * 1. `POST /api/session` (creates isolated session)
     * 2. `POST /api/session/{id}/prompt` (dispatches system + user + compact MCP manifest)
     * 3. Extracts assistant reply text + parses any tool calls via `UniversalToolCallParser`.
     */
    fun dispatchOpenCodeTurn(
        baseUrl: String,
        modelId: String,
        systemPrompt: String,
        turns: List<AgentConversationTurn>,
        tools: List<AgentToolDefinition>,
        username: String = "",
        password: String = "",
        apiKey: String = "",
        cancelFlag: AtomicBoolean = AtomicBoolean(false),
        httpExecutor: ((url: String, headers: Map<String, String>, body: String, cancelFlag: AtomicBoolean) -> Result<String>)? = null
    ): Result<DirectAiTurnResponse> {
        if (cancelFlag.get()) return Result.failure(IllegalStateException("OpenCode request cancelled."))
        val cleanBase = baseUrl.trim().trimEnd('/')
        if (!CloudAiHubEngine.isSafeServerBaseUrl(cleanBase)) {
            return Result.failure(
                IllegalArgumentException("OpenCode URL must use HTTPS for remote hosts or localhost / 127.0.0.1 / 10.0.2.2.")
            )
        }
        val headers = buildOpenCodeHeaders(username = username, password = password, apiKey = apiKey)
        val executor = httpExecutor ?: ::executePostNoRedirect
        val startMs = System.currentTimeMillis()

        // Step 1: Create isolated session
        val sessionUrl = "$cleanBase/api/session"
        val createBody = CloudAiHubEngine.hubJson.encodeToString(
            JsonObject.serializer(),
            buildJsonObject { put("title", "Cairn Mobile Harness") }
        )
        val sessionRes = executor(sessionUrl, headers, createBody, cancelFlag)
        if (sessionRes.isFailure) {
            return Result.failure(
                sessionRes.exceptionOrNull() ?: IllegalStateException("OpenCode session creation failed.")
            )
        }

        val sessionRaw = sessionRes.getOrThrow()
        val sessionId = extractSessionId(sessionRaw)
            ?: return Result.failure(IllegalStateException("OpenCode server did not return a valid session id."))
        if (!SAFE_SESSION_ID_REGEX.matches(sessionId)) {
            return Result.failure(IllegalStateException("Rejected unsafe OpenCode session identifier."))
        }

        // Step 2: Compose combined instruction + latest turn for the remote harness
        val promptText = buildString {
            appendLine(systemPrompt.take(4000))
            if (tools.isNotEmpty()) {
                appendLine()
                appendLine("Cairn On-Device MCP Tools (reply with JSON toolCalls or Hermes <tool_call> tags):")
                tools.take(20).forEach { t ->
                    appendLine("- ${t.name}: ${t.description.take(120)}")
                }
            }
            val recent = turns.takeLast(4)
            if (recent.isNotEmpty()) {
                appendLine()
                appendLine("Conversation:")
                recent.forEach { t ->
                    appendLine("[${t.role.uppercase(Locale.US)}] ${t.text.take(1200)}")
                }
            }
        }.trim()

        val promptUrl = "$cleanBase/api/session/$sessionId/prompt"
        val promptBody = CloudAiHubEngine.hubJson.encodeToString(
            JsonObject.serializer(),
            buildJsonObject {
                put("parts", buildJsonArray {
                    add(buildJsonObject {
                        put("type", "text")
                        put("text", promptText)
                    })
                })
                if (modelId.isNotBlank() && modelId != "opencode-default") {
                    put("model", modelId.trim())
                }
            }
        )

        return executor(promptUrl, headers, promptBody, cancelFlag).mapCatching { raw ->
            val replyText = extractOpenCodeReplyText(raw)
            val parsed = UniversalToolCallParser.parse(replyText)
            DirectAiTurnResponse(
                text = parsed.replyText.ifBlank { replyText.ifBlank { "Queued in OpenCode session $sessionId." } },
                toolCalls = parsed.toolCalls,
                protocolUsed = "opencode_serve_rest",
                modelUsed = modelId.ifBlank { "opencode-default" },
                latencyMs = System.currentTimeMillis() - startMs
            )
        }
    }

    internal fun extractSessionId(rawJson: String): String? = runCatching {
        if (McpProtocolKernel.exceedsJsonNestingDepth(rawJson)) return@runCatching null
        val root = CloudAiHubEngine.hubJson.parseToJsonElement(rawJson) as? JsonObject ?: return@runCatching null
        (root["id"] as? JsonPrimitive)?.contentOrNull?.trim()
            ?: ((root["session"] as? JsonObject)?.get("id") as? JsonPrimitive)?.contentOrNull?.trim()
    }.getOrNull()

    internal fun extractOpenCodeReplyText(rawJson: String): String {
        val parsed = runCatching {
            if (McpProtocolKernel.exceedsJsonNestingDepth(rawJson)) return@runCatching null
            CloudAiHubEngine.hubJson.parseToJsonElement(rawJson) as? JsonObject
        }.getOrNull() ?: return rawJson.trim()

        val direct = (parsed["text"] as? JsonPrimitive)?.contentOrNull
            ?: (parsed["replyText"] as? JsonPrimitive)?.contentOrNull
            ?: (parsed["content"] as? JsonPrimitive)?.contentOrNull
        if (!direct.isNullOrBlank()) return direct.trim()

        val parts = parsed["parts"] as? JsonArray
            ?: ((parsed["message"] as? JsonObject)?.get("parts") as? JsonArray)
        if (parts != null) {
            val joined = parts.mapNotNull { el ->
                val obj = el as? JsonObject ?: return@mapNotNull null
                (obj["text"] as? JsonPrimitive)?.contentOrNull
            }.joinToString("\n").trim()
            if (joined.isNotBlank()) return joined
        }
        return rawJson.trim()
    }

    fun probeServerHealth(
        baseUrl: String,
        username: String = "",
        password: String = "",
        httpGetExecutor: ((url: String, headers: Map<String, String>) -> Result<Pair<Int, String>>)? = null
    ): HarnessServerHealth {
        val cleanBase = baseUrl.trim().trimEnd('/')
        if (!CloudAiHubEngine.isSafeServerBaseUrl(cleanBase)) {
            return HarnessServerHealth(
                reachable = false,
                label = "Blocked URL",
                detail = "Use HTTPS for remote hosts, or localhost / 127.0.0.1 / 10.0.2.2 for local bridges."
            )
        }
        val headers = buildOpenCodeHeaders(username = username, password = password)
        val probePaths = listOf("/global/health", "/api/session", "/v1/models", "/api/tags")
        val getter = httpGetExecutor ?: ::executeGetNoRedirect
        var lastError = "No health endpoint responded."
        var lastCode = 0
        for (path in probePaths) {
            val res = getter("$cleanBase$path", headers)
            if (res.isSuccess) {
                val (code, body) = res.getOrThrow()
                lastCode = code
                if (code in 200..299) {
                    val kind = when (path) {
                        "/global/health", "/api/session" -> "OpenCode Server"
                        "/api/tags" -> "Ollama Server"
                        else -> "OpenAI-Compatible Server"
                    }
                    val safeSnippet = CloudAiHubEngine.redactSensitiveText(body)
                        .take(80)
                        .replace('\n', ' ')
                        .replace('\r', ' ')
                    return HarnessServerHealth(
                        reachable = true,
                        statusCode = code,
                        label = "Connected · $kind",
                        detail = "HTTP $code from $path ($safeSnippet)"
                    )
                }
                if (code == 401 || code == 403) {
                    return HarnessServerHealth(
                        reachable = true,
                        statusCode = code,
                        label = "Auth Required",
                        detail = "Server responded HTTP $code — enter Basic Auth username/password."
                    )
                }
                lastError = "HTTP $code at $path"
            } else {
                lastError = CloudAiHubEngine.redactSensitiveText(res.exceptionOrNull()?.message ?: "Connection failed")
            }
        }
        return HarnessServerHealth(
            reachable = false,
            statusCode = lastCode,
            label = "Unreachable",
            detail = lastError.take(180)
        )
    }

    /**
     * Generates a ready-to-drop `opencode.json` configuration enabling OpenRouter free models
     * and linking Cairn's MCP bridge documentation.
     */
    fun exportOpenCodeConfigJson(includePluginCount: Int = 0): String = CloudAiHubEngine.hubJson.encodeToString(
        JsonObject.serializer(),
        buildJsonObject {
            put("\$schema", "https://opencode.ai/config.json")
            put("model", "openrouter/meta-llama/llama-3.3-70b-instruct:free")
            put("mcp", buildJsonObject {
                put("cairn", buildJsonObject {
                    put("type", "local")
                    put("enabled", false)
                    put("comment", "Paste Cairn .mcp.json bridge command here (${includePluginCount} plugin tool(s) active).")
                })
            })
        }
    )

    private fun executePostNoRedirect(
        urlStr: String,
        headers: Map<String, String>,
        bodyJson: String,
        cancelFlag: AtomicBoolean
    ): Result<String> = runCatching {
        if (cancelFlag.get()) throw IllegalStateException("Cancelled by user.")
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 45_000
            doOutput = true
            doInput = true
            DirectAiTransportClient.validateHeaderMap(headers)
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        try {
            conn.outputStream.use { os ->
                os.write(bodyJson.toByteArray(StandardCharsets.UTF_8))
                os.flush()
            }
            val code = conn.responseCode
            if (code in 300..399) throw SecurityException("Redirects blocked for security (HTTP $code).")
            val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val text = DirectAiTransportClient.readStreamBounded(stream, DirectAiTransportClient.MAX_HTTP_RESPONSE_BYTES)
            if (code !in 200..299) throw IllegalStateException(DirectAiTransportClient.extractErrorDetail(code, text))
            text
        } finally {
            conn.disconnect()
        }
    }

    private fun executeGetNoRedirect(urlStr: String, headers: Map<String, String>): Result<Pair<Int, String>> = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            requestMethod = "GET"
            connectTimeout = 5_000
            readTimeout = 8_000
            DirectAiTransportClient.validateHeaderMap(headers)
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        try {
            val code = conn.responseCode
            if (code in 300..399) throw SecurityException("Redirects blocked for security (HTTP $code).")
            val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val body = DirectAiTransportClient.readStreamBounded(stream, 64 * 1024)
            code to body
        } finally {
            conn.disconnect()
        }
    }
}

object HarnessCliCommandParser {

    const val HELP_TEXT = """Available Cairn Harness CLI commands:
/help — list all commands
/status — show active provider, mode, tool count & OAuth state
/tools [query] — list matching MCP tools
/squad <plan_audit|deep_study|plugin_build|whole_life> <goal> — run multi-agent squad
/oauth — start OpenRouter 1-tap OAuth PKCE sign-in
/server <url> — set OpenCode / Ollama / local endpoint URL
/connect — test reachability of configured harness server
/mcp <tool_name> [json_args] — dry-run a read-only MCP tool
/export <opencode|mcp|a2a> — copy open-source config JSON
/clear — clear thread and staged queue"""

    fun parse(rawInput: String): HarnessCliAction {
        val trimmed = rawInput.trim()
        if (!trimmed.startsWith('/')) return HarnessCliAction.ForwardToAgent(trimmed)

        val parts = trimmed.split(Regex("\\s+"), limit = 3)
        val cmd = parts[0].lowercase(Locale.US)
        val arg1 = parts.getOrNull(1).orEmpty()
        val arg2 = parts.getOrNull(2).orEmpty()

        return when (cmd) {
            "/help", "/h", "/?" -> HarnessCliAction.ShowMessage("CLI Command Reference", HELP_TEXT)
            "/status" -> HarnessCliAction.ShowMessage("STATUS_REQUEST", "status")
            "/tools" -> HarnessCliAction.ShowMessage("TOOLS_QUERY", trimmed.removePrefix("/tools").trim())
            "/oauth", "/login" -> HarnessCliAction.TriggerOpenRouterOAuth
            "/connect", "/ping", "/health" -> HarnessCliAction.ProbeServer
            "/clear", "/reset" -> HarnessCliAction.ClearThread
            "/server" -> {
                if (arg1.isBlank()) {
                    HarnessCliAction.ShowMessage("Usage", "/server http://127.0.0.1:4096")
                } else {
                    HarnessCliAction.ConfigureServer(arg1)
                }
            }
            "/squad" -> {
                val squad = AgentSquadPreset.fromId(arg1)
                if (squad == null) {
                    HarnessCliAction.ShowMessage(
                        "Choose a Squad",
                        AgentSquadPreset.entries.joinToString("\n") { "- /squad ${it.id} <your goal> — ${it.description}" }
                    )
                } else {
                    HarnessCliAction.RunSquad(squad.id, arg2.ifBlank { "Analyze my current day and propose a calm plan." })
                }
            }
            "/mcp" -> {
                if (arg1.isBlank()) {
                    HarnessCliAction.ShowMessage("Usage", "/mcp inspect_today_overview {}")
                } else {
                    val rawArgs = arg2.ifBlank { "{}" }
                    val parsedObj = runCatching {
                        if (McpProtocolKernel.exceedsJsonNestingDepth(rawArgs)) null
                        else CloudAiHubEngine.hubJson.parseToJsonElement(rawArgs) as? JsonObject
                    }.getOrNull()
                    if (parsedObj == null) {
                        HarnessCliAction.ShowMessage("Invalid JSON Args", "Example: /mcp find_free_time_windows {\"minMinutes\":30}")
                    } else {
                        HarnessCliAction.DryRunMcpTool(arg1, parsedObj)
                    }
                }
            }
            "/export" -> {
                val kind = arg1.lowercase(Locale.US).ifBlank { "opencode" }
                if (kind in setOf("opencode", "mcp", "a2a")) {
                    HarnessCliAction.ExportConfig(kind)
                } else {
                    HarnessCliAction.ShowMessage("Usage", "/export opencode | mcp | a2a")
                }
            }
            else -> HarnessCliAction.ShowMessage(
                "Unknown command: $cmd",
                "Type /help to see all slash commands."
            )
        }
    }
}
