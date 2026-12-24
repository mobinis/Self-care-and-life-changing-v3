package com.selfcarehero.nativeapp.domain

import com.selfcarehero.nativeapp.domain.harness.OpenSourceHarnessClient
import com.selfcarehero.nativeapp.domain.harness.UniversalToolCallParser
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.LockSupport

@Serializable
data class AgentConversationTurn(
    val role: String, // "user" | "assistant" | "tool_result"
    val text: String = "",
    val toolCalls: List<ParsedToolInvocation> = emptyList(),
    val toolResults: List<ToolCallResultEnvelope> = emptyList()
)

@Serializable
data class ParsedToolInvocation(
    val callId: String = "",
    val name: String,
    val args: JsonObject = buildJsonObject {},
    val rationale: String = ""
)

@Serializable
data class ToolCallResultEnvelope(
    val callId: String = "",
    val name: String,
    val resultJson: JsonObject
)

data class DirectAiTurnResponse(
    val text: String,
    val toolCalls: List<ParsedToolInvocation> = emptyList(),
    val protocolUsed: String,
    val modelUsed: String,
    val latencyMs: Long = 0L
)

object DirectAiTransportClient {

    fun buildGeminiGenerateContentPayload(
        systemPrompt: String,
        turns: List<AgentConversationTurn>,
        tools: List<AgentToolDefinition>
    ): JsonObject = buildJsonObject {
        put("system_instruction", buildJsonObject {
            put("parts", buildJsonArray {
                add(buildJsonObject { put("text", systemPrompt) })
            })
        })
        put("contents", buildJsonArray {
            turns.forEach { turn ->
                when (turn.role) {
                    "user" -> add(buildJsonObject {
                        put("role", "user")
                        put("parts", buildJsonArray {
                            add(buildJsonObject { put("text", turn.text) })
                        })
                    })
                    "assistant" -> add(buildJsonObject {
                        put("role", "model")
                        put("parts", buildJsonArray {
                            if (turn.text.isNotBlank()) {
                                add(buildJsonObject { put("text", turn.text) })
                            }
                            turn.toolCalls.forEach { call ->
                                add(buildJsonObject {
                                    put("functionCall", buildJsonObject {
                                        put("name", call.name)
                                        put("args", call.args)
                                    })
                                })
                            }
                        })
                    })
                    "tool_result" -> add(buildJsonObject {
                        put("role", "user")
                        put("parts", buildJsonArray {
                            turn.toolResults.forEach { res ->
                                add(buildJsonObject {
                                    put("functionResponse", buildJsonObject {
                                        put("name", res.name)
                                        put("response", res.resultJson)
                                    })
                                })
                            }
                        })
                    })
                }
            }
        })
        if (tools.isNotEmpty()) {
            put("tools", buildJsonArray {
                add(buildJsonObject {
                    put("functionDeclarations", buildJsonArray {
                        tools.forEach { tool ->
                            add(buildJsonObject {
                                put("name", tool.name)
                                put("description", tool.description)
                                put("parameters", tool.parametersSchema)
                            })
                        }
                    })
                })
            })
        }
        put("generationConfig", buildJsonObject {
            put("temperature", 0.35)
            put("maxOutputTokens", 1400)
        })
    }

    fun buildGeminiHeaders(apiKey: String): Map<String, String> = mapOf(
        "Content-Type" to "application/json; charset=utf-8",
        "Accept" to "application/json",
        "x-goog-api-key" to apiKey.trim()
    )

    const val MAX_HTTP_RESPONSE_BYTES = 2 * 1024 * 1024
    private val SAFE_MODEL_ID_REGEX = Regex("^[A-Za-z0-9._:\\-]{1,128}$")
    private val HEADER_CONTROL_CHAR_REGEX = Regex("[\\r\\n\\u0000-\\u001F\\u007F]")

    internal fun validateHeaderMap(headers: Map<String, String>) {
        headers.forEach { (key, value) ->
            if (key.isBlank() || HEADER_CONTROL_CHAR_REGEX.containsMatchIn(key)) {
                throw SecurityException("Rejected unsafe HTTP header name.")
            }
            if (HEADER_CONTROL_CHAR_REGEX.containsMatchIn(value)) {
                throw SecurityException("Rejected unsafe HTTP header value.")
            }
        }
    }

    internal fun readStreamBounded(stream: InputStream?, maxBytes: Int = MAX_HTTP_RESPONSE_BYTES): String {
        if (stream == null) return ""
        val out = java.io.ByteArrayOutputStream()
        stream.use { input ->
            val buf = ByteArray(8_192)
            var total = 0
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                if (total > maxBytes) {
                    throw IllegalStateException("Response exceeded safe size limit (${maxBytes / (1024 * 1024)} MiB).")
                }
                out.write(buf, 0, read)
            }
        }
        return out.toString(StandardCharsets.UTF_8.name())
    }

    fun buildGeminiUrl(baseUrl: String, modelId: String): String {
        val cleanBase = baseUrl.trim().trimEnd('/').ifBlank { "https://generativelanguage.googleapis.com" }
        val cleanModel = modelId.trim().ifBlank { "gemini-4-hydrogen" }
        if (!SAFE_MODEL_ID_REGEX.matches(cleanModel) || cleanModel.contains("..")) {
            throw IllegalArgumentException("Invalid model identifier format.")
        }
        val encodedModel = URLEncoder.encode(cleanModel, "UTF-8").replace("+", "%20")
        return "$cleanBase/v1beta/models/$encodedModel:generateContent"
    }

    fun dispatchTurn(
        providerKind: DirectAiProviderKind,
        baseUrl: String,
        modelId: String,
        apiKey: String,
        systemPrompt: String,
        turns: List<AgentConversationTurn>,
        tools: List<AgentToolDefinition>,
        cancelFlag: AtomicBoolean = AtomicBoolean(false),
        openCodeUsername: String = "",
        openCodePassword: String = "",
        httpExecutor: ((url: String, headers: Map<String, String>, body: String, cancelFlag: AtomicBoolean) -> Result<String>)? = null
    ): Result<DirectAiTurnResponse> {
        if (cancelFlag.get()) {
            return Result.failure(IllegalStateException("Request cancelled"))
        }
        val effectiveUrl = baseUrl.trim().ifBlank { providerKind.defaultBaseUrl }
        if (providerKind != DirectAiProviderKind.OFFLINE_PLANNER && !CloudAiHubEngine.isSafeServerBaseUrl(effectiveUrl)) {
            return Result.failure(IllegalArgumentException("Endpoint URL must be https:// or localhost / 10.0.2.2"))
        }
        if (providerKind.requiresApiKey && apiKey.isBlank()) {
            return Result.failure(IllegalStateException("Enter an API key in Provider Vault or switch to On-Device Planner."))
        }
        if (HEADER_CONTROL_CHAR_REGEX.containsMatchIn(apiKey.trim())) {
            return Result.failure(IllegalArgumentException("API key contains invalid control characters."))
        }
        val safeModelId = modelId.trim().ifBlank { providerKind.defaultModelId }
        if (providerKind == DirectAiProviderKind.GOOGLE_GEMINI &&
            (!SAFE_MODEL_ID_REGEX.matches(safeModelId) || safeModelId.contains(".."))
        ) {
            return Result.failure(IllegalArgumentException("Invalid Gemini model identifier."))
        }

        val executor = httpExecutor ?: ::executeHttpPostWithRetry
        val startMs = System.currentTimeMillis()

        return when (providerKind) {
            DirectAiProviderKind.GOOGLE_GEMINI -> {
                val url = buildGeminiUrl(effectiveUrl, safeModelId)
                val headers = buildGeminiHeaders(apiKey)
                val body = CloudAiHubEngine.hubJson.encodeToString(buildGeminiGenerateContentPayload(systemPrompt, turns, tools))
                executor(url, headers, body, cancelFlag).mapCatching { raw ->
                    val parsed = parseGeminiResponse(raw, safeModelId, System.currentTimeMillis() - startMs)
                    if (parsed.text.isBlank() && parsed.toolCalls.isEmpty()) {
                        val blockReason = runCatching {
                            val root = safeRootObject(raw)
                            ((root["promptFeedback"] as? JsonObject)?.get("blockReason") as? JsonPrimitive)?.contentOrNull
                        }.getOrNull()?.trim().orEmpty()
                        val detail = if (blockReason.isNotBlank()) {
                            "Gemini returned no candidate response (blockReason=${CloudAiHubEngine.redactSensitiveText(blockReason).take(64)})."
                        } else {
                            "Gemini returned an empty response with no candidates."
                        }
                        throw IllegalStateException(detail)
                    }
                    parsed
                }
            }
            DirectAiProviderKind.OPENROUTER,
            DirectAiProviderKind.OPENAI_COMPATIBLE,
            DirectAiProviderKind.LOCAL_OLLAMA -> {
                val cleanBase = effectiveUrl.trimEnd('/')
                val endpoint = if (cleanBase.endsWith("/chat/completions") || cleanBase.endsWith("/v1/chat/completions")) {
                    cleanBase
                } else if (cleanBase.endsWith("/v1")) {
                    "$cleanBase/chat/completions"
                } else {
                    "$cleanBase/v1/chat/completions"
                }
                val headers = buildMap {
                    put("Content-Type", "application/json; charset=utf-8")
                    put("Accept", "application/json")
                    if (apiKey.isNotBlank()) put("Authorization", "Bearer ${apiKey.trim()}")
                    if (providerKind == DirectAiProviderKind.OPENROUTER) {
                        put("HTTP-Referer", "https://cairn.local")
                        put("X-Title", "Cairn")
                    }
                }
                val payload = buildOpenAiChatPayload(safeModelId, systemPrompt, turns, tools)
                executor(endpoint, headers, CloudAiHubEngine.hubJson.encodeToString(payload), cancelFlag).mapCatching { raw ->
                    parseOpenAiResponse(raw, safeModelId, providerKind.id, System.currentTimeMillis() - startMs)
                }
            }
            DirectAiProviderKind.OPENCODE_SERVER -> {
                OpenSourceHarnessClient.dispatchOpenCodeTurn(
                    baseUrl = effectiveUrl,
                    modelId = safeModelId,
                    systemPrompt = systemPrompt,
                    turns = turns,
                    tools = tools,
                    username = openCodeUsername,
                    password = openCodePassword,
                    apiKey = apiKey,
                    cancelFlag = cancelFlag,
                    httpExecutor = httpExecutor
                )
            }
            DirectAiProviderKind.ANTHROPIC_MESSAGES -> {
                val cleanBase = effectiveUrl.trimEnd('/')
                val endpoint = if (cleanBase.endsWith("/v1/messages")) cleanBase else "$cleanBase/v1/messages"
                val headers = mapOf(
                    "Content-Type" to "application/json; charset=utf-8",
                    "Accept" to "application/json",
                    "x-api-key" to apiKey.trim(),
                    "anthropic-version" to "2023-06-01"
                )
                val payload = buildAnthropicPayload(safeModelId, systemPrompt, turns, tools)
                executor(endpoint, headers, CloudAiHubEngine.hubJson.encodeToString(payload), cancelFlag).mapCatching { raw ->
                    parseAnthropicResponse(raw, safeModelId, System.currentTimeMillis() - startMs)
                }
            }
            DirectAiProviderKind.CAIRN_GATEWAY -> {
                val endpoint = "${effectiveUrl.trimEnd('/')}/api/ai/chat"
                val headers = mapOf("Content-Type" to "application/json; charset=utf-8", "Accept" to "application/json")
                val latestUser = turns.lastOrNull { it.role == "user" }?.text.orEmpty()
                val body = buildJsonObject {
                    put("providerId", "gateway")
                    put("modelId", safeModelId)
                    put("message", latestUser)
                    put("context", systemPrompt)
                }
                executor(endpoint, headers, CloudAiHubEngine.hubJson.encodeToString(body), cancelFlag).mapCatching { raw ->
                    val root = runCatching {
                        if (com.selfcarehero.nativeapp.domain.harness.McpProtocolKernel.exceedsJsonNestingDepth(raw)) null
                        else CloudAiHubEngine.hubJson.parseToJsonElement(raw) as? JsonObject
                    }.getOrNull()
                    val replyText = (root?.get("replyText") as? JsonPrimitive)?.contentOrNull
                        ?: (root?.get("text") as? JsonPrimitive)?.contentOrNull
                        ?: raw
                    val calls = parsePolyglotJsonToolCalls(replyText)
                    DirectAiTurnResponse(
                        text = stripJsonCodeBlockIfNeeded(replyText, calls.isNotEmpty()),
                        toolCalls = calls,
                        protocolUsed = "cairn_gateway",
                        modelUsed = safeModelId,
                        latencyMs = System.currentTimeMillis() - startMs
                    )
                }
            }
            DirectAiProviderKind.OFFLINE_PLANNER -> {
                Result.failure(IllegalStateException("Handled locally via offline planner"))
            }
        }
    }

    private fun buildOpenAiChatPayload(
        modelId: String,
        systemPrompt: String,
        turns: List<AgentConversationTurn>,
        tools: List<AgentToolDefinition>
    ): JsonObject = buildJsonObject {
        put("model", modelId.ifBlank { "gpt-4o-mini" })
        put("temperature", 0.35)
        put("messages", buildJsonArray {
            add(buildJsonObject { put("role", "system"); put("content", systemPrompt) })
            turns.forEach { turn ->
                when (turn.role) {
                    "user" -> add(buildJsonObject { put("role", "user"); put("content", turn.text) })
                    "assistant" -> add(buildJsonObject {
                        put("role", "assistant")
                        put("content", turn.text)
                        if (turn.toolCalls.isNotEmpty()) {
                            put("tool_calls", buildJsonArray {
                                turn.toolCalls.forEachIndexed { idx, tc ->
                                    add(buildJsonObject {
                                        put("id", tc.callId.ifBlank { "call_$idx" })
                                        put("type", "function")
                                        put("function", buildJsonObject {
                                            put("name", tc.name)
                                            put("arguments", CloudAiHubEngine.hubJson.encodeToString(tc.args))
                                        })
                                    })
                                }
                            })
                        }
                    })
                    "tool_result" -> {
                        turn.toolResults.forEachIndexed { idx, res ->
                            add(buildJsonObject {
                                put("role", "tool")
                                put("tool_call_id", res.callId.ifBlank { "call_$idx" })
                                put("content", CloudAiHubEngine.hubJson.encodeToString(res.resultJson))
                            })
                        }
                    }
                }
            }
        })
        if (tools.isNotEmpty()) {
            put("tools", buildJsonArray {
                tools.forEach { t ->
                    add(buildJsonObject {
                        put("type", "function")
                        put("function", buildJsonObject {
                            put("name", t.name)
                            put("description", t.description)
                            put("parameters", t.parametersSchema)
                        })
                    })
                }
            })
        }
    }

    private fun buildAnthropicPayload(
        modelId: String,
        systemPrompt: String,
        turns: List<AgentConversationTurn>,
        tools: List<AgentToolDefinition>
    ): JsonObject = buildJsonObject {
        put("model", modelId.ifBlank { "claude-3-7-sonnet-latest" })
        put("max_tokens", 1400)
        put("system", systemPrompt)
        put("messages", buildJsonArray {
            turns.forEach { turn ->
                when (turn.role) {
                    "user" -> add(buildJsonObject { put("role", "user"); put("content", turn.text) })
                    "assistant" -> add(buildJsonObject {
                        put("role", "assistant")
                        put("content", buildJsonArray {
                            if (turn.text.isNotBlank()) add(buildJsonObject { put("type", "text"); put("text", turn.text) })
                            turn.toolCalls.forEachIndexed { idx, tc ->
                                add(buildJsonObject {
                                    put("type", "tool_use")
                                    put("id", tc.callId.ifBlank { "toolu_$idx" })
                                    put("name", tc.name)
                                    put("input", tc.args)
                                })
                            }
                        })
                    })
                    "tool_result" -> add(buildJsonObject {
                        put("role", "user")
                        put("content", buildJsonArray {
                            turn.toolResults.forEachIndexed { idx, res ->
                                add(buildJsonObject {
                                    put("type", "tool_result")
                                    put("tool_use_id", res.callId.ifBlank { "toolu_$idx" })
                                    put("content", CloudAiHubEngine.hubJson.encodeToString(res.resultJson))
                                })
                            }
                        })
                    })
                }
            }
        })
        if (tools.isNotEmpty()) {
            put("tools", buildJsonArray {
                tools.forEach { t ->
                    add(buildJsonObject {
                        put("name", t.name)
                        put("description", t.description)
                        put("input_schema", t.parametersSchema)
                    })
                }
            })
        }
    }

    private fun safeRootObject(rawJson: String): JsonObject {
        if (com.selfcarehero.nativeapp.domain.harness.McpProtocolKernel.exceedsJsonNestingDepth(rawJson)) {
            throw IllegalStateException("Provider response exceeded safe JSON nesting depth.")
        }
        return CloudAiHubEngine.hubJson.parseToJsonElement(rawJson) as? JsonObject
            ?: throw IllegalStateException("Provider response was not a JSON object.")
    }

    internal fun parseGeminiResponse(rawJson: String, modelId: String, latencyMs: Long): DirectAiTurnResponse {
        val root = safeRootObject(rawJson)
        val candidate = (root["candidates"] as? JsonArray)?.firstOrNull() as? JsonObject
            ?: return DirectAiTurnResponse(
                text = "",
                toolCalls = emptyList(),
                protocolUsed = "google_gemini_rest",
                modelUsed = modelId,
                latencyMs = latencyMs
            )
        val parts = ((candidate["content"] as? JsonObject)?.get("parts") as? JsonArray) ?: JsonArray(emptyList())
        val textParts = mutableListOf<String>()
        val toolCalls = mutableListOf<ParsedToolInvocation>()
        parts.forEachIndexed { idx, el ->
            val part = el as? JsonObject ?: return@forEachIndexed
            (part["text"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }?.let { textParts += it }
            val fc = part["functionCall"] as? JsonObject
            if (fc != null) {
                val name = (fc["name"] as? JsonPrimitive)?.contentOrNull.orEmpty()
                val args = fc["args"] as? JsonObject ?: buildJsonObject {}
                if (name.isNotBlank()) {
                    toolCalls += ParsedToolInvocation(callId = "gem_$idx", name = name, args = args)
                }
            }
        }
        val combinedText = textParts.joinToString("\n").trim()
        val fallbackCalls = if (toolCalls.isEmpty()) parsePolyglotJsonToolCalls(combinedText) else toolCalls
        return DirectAiTurnResponse(
            text = stripJsonCodeBlockIfNeeded(combinedText, toolCalls.isEmpty() && fallbackCalls.isNotEmpty()),
            toolCalls = fallbackCalls,
            protocolUsed = "google_gemini_rest",
            modelUsed = modelId,
            latencyMs = latencyMs
        )
    }

    internal fun parseOpenAiResponse(rawJson: String, modelId: String, protocol: String, latencyMs: Long): DirectAiTurnResponse {
        val root = safeRootObject(rawJson)
        val msg = ((root["choices"] as? JsonArray)?.firstOrNull() as? JsonObject)?.get("message") as? JsonObject
            ?: return DirectAiTurnResponse(
                text = "",
                toolCalls = emptyList(),
                protocolUsed = protocol,
                modelUsed = modelId,
                latencyMs = latencyMs
            )
        val text = (msg["content"] as? JsonPrimitive)?.contentOrNull.orEmpty().trim()
        val nativeCalls = (msg["tool_calls"] as? JsonArray).orEmpty().mapIndexedNotNull { idx, item ->
            val obj = item as? JsonObject ?: return@mapIndexedNotNull null
            val fn = obj["function"] as? JsonObject ?: return@mapIndexedNotNull null
            val name = (fn["name"] as? JsonPrimitive)?.contentOrNull.orEmpty()
            if (name.isBlank()) return@mapIndexedNotNull null
            val rawArgsEl = fn["arguments"]
            val parsedArgs = when (rawArgsEl) {
                is JsonObject -> rawArgsEl
                is JsonPrimitive -> {
                    val rawArgs = rawArgsEl.contentOrNull.orEmpty()
                    runCatching {
                        if (com.selfcarehero.nativeapp.domain.harness.McpProtocolKernel.exceedsJsonNestingDepth(rawArgs)) null
                        else CloudAiHubEngine.hubJson.parseToJsonElement(rawArgs) as? JsonObject
                    }.getOrNull() ?: buildJsonObject {}
                }
                else -> buildJsonObject {}
            }
            ParsedToolInvocation(
                callId = (obj["id"] as? JsonPrimitive)?.contentOrNull ?: "oa_$idx",
                name = name,
                args = parsedArgs
            )
        }
        val effectiveCalls = if (nativeCalls.isNotEmpty()) nativeCalls else parsePolyglotJsonToolCalls(text)
        return DirectAiTurnResponse(
            text = stripJsonCodeBlockIfNeeded(text, nativeCalls.isEmpty() && effectiveCalls.isNotEmpty()),
            toolCalls = effectiveCalls,
            protocolUsed = protocol,
            modelUsed = modelId,
            latencyMs = latencyMs
        )
    }

    internal fun parseAnthropicResponse(rawJson: String, modelId: String, latencyMs: Long): DirectAiTurnResponse {
        val root = safeRootObject(rawJson)
        val blocks = (root["content"] as? JsonArray) ?: JsonArray(emptyList())
        val textParts = mutableListOf<String>()
        val calls = mutableListOf<ParsedToolInvocation>()
        blocks.forEachIndexed { idx, el ->
            val b = el as? JsonObject ?: return@forEachIndexed
            when ((b["type"] as? JsonPrimitive)?.contentOrNull) {
                "text" -> (b["text"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }?.let { textParts += it }
                "tool_use" -> {
                    val name = (b["name"] as? JsonPrimitive)?.contentOrNull.orEmpty()
                    val args = b["input"] as? JsonObject ?: buildJsonObject {}
                    if (name.isNotBlank()) {
                        calls += ParsedToolInvocation(
                            callId = (b["id"] as? JsonPrimitive)?.contentOrNull ?: "ant_$idx",
                            name = name,
                            args = args
                        )
                    }
                }
            }
        }
        val combined = textParts.joinToString("\n").trim()
        val effectiveCalls = if (calls.isNotEmpty()) calls else parsePolyglotJsonToolCalls(combined)
        return DirectAiTurnResponse(
            text = stripJsonCodeBlockIfNeeded(combined, calls.isEmpty() && effectiveCalls.isNotEmpty()),
            toolCalls = effectiveCalls,
            protocolUsed = "anthropic_messages",
            modelUsed = modelId,
            latencyMs = latencyMs
        )
    }

    internal fun parsePolyglotJsonToolCalls(text: String): List<ParsedToolInvocation> =
        UniversalToolCallParser.parse(text).toolCalls

    private fun stripJsonCodeBlockIfNeeded(text: String, hadPolyglotCalls: Boolean): String {
        if (!hadPolyglotCalls) return text
        val parsed = UniversalToolCallParser.parse(text)
        return parsed.replyText.ifBlank { text }
    }

    private fun executeHttpPostWithRetry(
        urlStr: String,
        headers: Map<String, String>,
        bodyJson: String,
        cancelFlag: AtomicBoolean
    ): Result<String> {
        var attempt = 0
        var lastError: Throwable? = null
        while (attempt < 3) {
            if (cancelFlag.get()) {
                return Result.failure(IllegalStateException("Cancelled by user"))
            }
            val res = runCatching {
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    requestMethod = "POST"
                    connectTimeout = 12_000
                    readTimeout = 45_000
                    doOutput = true
                    doInput = true
                    validateHeaderMap(headers)
                    headers.forEach { (k, v) -> setRequestProperty(k, v) }
                }
                try {
                    conn.outputStream.use { os ->
                        os.write(bodyJson.toByteArray(StandardCharsets.UTF_8))
                        os.flush()
                    }
                    val code = conn.responseCode
                    if (code in 300..399) {
                        throw SecurityException("HTTP redirects are blocked for security (HTTP $code).")
                    }
                    val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
                    val responseBody = readStreamBounded(stream, MAX_HTTP_RESPONSE_BYTES)
                    if (code in 200..299) {
                        responseBody
                    } else if (code == 429 || code == 503) {
                        throw TransientHttpException(code, extractErrorDetail(code, responseBody))
                    } else {
                        throw IllegalStateException(extractErrorDetail(code, responseBody))
                    }
                } finally {
                    conn.disconnect()
                }
            }
            if (res.isSuccess) return res
            val err = res.exceptionOrNull()
            lastError = err
            if (err is TransientHttpException && attempt < 2 && !cancelFlag.get()) {
                attempt++
                val sleepEndNs = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(600L * attempt)
                while (!cancelFlag.get()) {
                    val remainingNs = sleepEndNs - System.nanoTime()
                    if (remainingNs <= 0L) break
                    val stepNs = minOf(TimeUnit.MILLISECONDS.toNanos(100L), remainingNs)
                    LockSupport.parkNanos(stepNs)
                }
                continue
            }
            return res
        }
        return Result.failure(lastError ?: IllegalStateException("Request failed"))
    }

    internal fun extractErrorDetail(code: Int, raw: String): String {
        val parsedMsg = runCatching {
            val root = CloudAiHubEngine.hubJson.parseToJsonElement(raw) as? JsonObject ?: return@runCatching null
            root["error"]?.let { el ->
                when (el) {
                    is JsonObject -> (el["message"] as? JsonPrimitive)?.contentOrNull
                    is JsonPrimitive -> el.contentOrNull
                    else -> null
                }
            } ?: (root["message"] as? JsonPrimitive)?.contentOrNull
        }.getOrNull()
        val detail = CloudAiHubEngine.redactSensitiveText(parsedMsg ?: raw).take(200)
        return "HTTP $code: $detail"
    }

    private class TransientHttpException(val code: Int, message: String) : IllegalStateException(message)
}
