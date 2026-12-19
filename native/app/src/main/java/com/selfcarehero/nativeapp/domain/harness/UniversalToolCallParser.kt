package com.selfcarehero.nativeapp.domain.harness

import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.ParsedToolInvocation
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull

/**
 * Open-source polyglot tool-call parser supporting every major agent wire format
 * pasted from external chat apps (no API required) or returned by local models:
 *
 * 1. MCP JSON-RPC 2.0 `tools/call`
 * 2. OpenAI `tool_calls` (including stringified `function.arguments`)
 * 3. Anthropic `tool_use` blocks
 * 4. Gemini `functionCall` objects
 * 5. Hermes `<tool_call>{...}</tool_call>` XML tags (nested-brace safe)
 * 6. ReAct `Thought:` / `Action:` / `Action Input:` text blocks (nested-brace safe)
 * 7. Cairn fenced JSON / `cairn_action_plan` / `{"toolCalls":[...]}`
 *
 * Enforces strict payload bounds, UTF-8/depth checks, null-byte rejection, call count caps,
 * safe JSON type checks, and safe tool names.
 */

enum class DetectedToolProtocol(val id: String, val label: String) {
    MCP_JSON_RPC("mcp_jsonrpc", "MCP JSON-RPC 2.0"),
    OPENAI_TOOL_CALLS("openai_tool_calls", "OpenAI tool_calls"),
    ANTHROPIC_TOOL_USE("anthropic_tool_use", "Anthropic tool_use"),
    GEMINI_FUNCTION_CALL("gemini_function_call", "Gemini functionCall"),
    HERMES_XML("hermes_xml", "Hermes <tool_call> XML"),
    REACT_TEXT("react_text", "ReAct Action/Input"),
    CAIRN_JSON("cairn_json", "Cairn Action Plan JSON"),
    PLAIN_TEXT("plain_text", "Plain Reply")
}

@Serializable
data class UniversalParseResult(
    val protocol: DetectedToolProtocol,
    val replyText: String,
    val toolCalls: List<ParsedToolInvocation> = emptyList(),
    val rejectedReason: String? = null,
    val detectedStudioBlueprintJson: String? = null
)

object UniversalToolCallParser {
    const val MAX_INPUT_CHARS = 128_000
    const val MAX_TOOL_CALLS_PER_TURN = 16

    // Capture full inner body between tags so nested JSON objects never truncate at first '}'
    private val HERMES_REGEX = Regex("<tool_call>([\\s\\S]*?)</tool_call>", RegexOption.IGNORE_CASE)
    private val FENCED_BLOCK_REGEX = Regex("```(?:json|mcp|cairn_action_plan|cairn_studio_blueprint)?\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE)
    private val REACT_ACTION_HEADER_REGEX = Regex(
        "(?im)^Action\\s*:\\s*([a-zA-Z0-9_.:-]{1,96})\\s*\\R\\s*Action\\s*Input\\s*:\\s*"
    )

    private fun JsonElement?.asSafeString(): String? = (this as? JsonPrimitive)?.contentOrNull

    private fun safeParseJsonElement(raw: String): JsonElement? {
        if (raw.isBlank() || McpProtocolKernel.exceedsJsonNestingDepth(raw)) return null
        return runCatching { CloudAiHubEngine.hubJson.parseToJsonElement(raw) }.getOrNull()
    }

    private fun safeParseJsonObject(raw: String): JsonObject? =
        safeParseJsonElement(raw) as? JsonObject

    fun parse(rawInput: String): UniversalParseResult {
        if (rawInput.length > MAX_INPUT_CHARS) {
            return UniversalParseResult(
                protocol = DetectedToolProtocol.PLAIN_TEXT,
                replyText = "",
                rejectedReason = "Reply exceeded safety limit (${MAX_INPUT_CHARS} chars)."
            )
        }
        if ('\u0000' in rawInput) {
            return UniversalParseResult(
                protocol = DetectedToolProtocol.PLAIN_TEXT,
                replyText = "",
                rejectedReason = "Reply contained invalid null characters."
            )
        }

        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) {
            return UniversalParseResult(
                protocol = DetectedToolProtocol.PLAIN_TEXT,
                replyText = ""
            )
        }

        // Check for Studio V3 Blueprint JSON envelope first (from Plugin Architect preset)
        val studioBlueprint = extractStudioBlueprintJson(trimmed)

        // 1. Hermes <tool_call>{...}</tool_call> XML (balanced-JSON extraction supports nested args)
        val hermesMatches = HERMES_REGEX.findAll(trimmed).toList()
        if (hermesMatches.isNotEmpty()) {
            val calls = mutableListOf<ParsedToolInvocation>()
            hermesMatches.take(MAX_TOOL_CALLS_PER_TURN).forEachIndexed { idx, m ->
                val inner = m.groupValues[1].trim()
                val jsonCandidate = if (inner.startsWith("{")) inner else extractBalancedJsonObject(inner)
                if (jsonCandidate != null) {
                    parseSingleCallObject(jsonCandidate, "hermes_${idx + 1}")?.let { calls += it }
                }
            }
            if (calls.isNotEmpty()) {
                val cleaned = HERMES_REGEX.replace(trimmed, "").trim()
                return UniversalParseResult(
                    protocol = DetectedToolProtocol.HERMES_XML,
                    replyText = cleaned,
                    toolCalls = calls,
                    detectedStudioBlueprintJson = studioBlueprint
                )
            }
        }

        // 2. Gather candidate JSON objects/arrays (fenced code blocks + whole body + ALL balanced objects in prose)
        val jsonCandidates = buildList {
            FENCED_BLOCK_REGEX.findAll(trimmed).forEach { m ->
                val body = m.groupValues[1].trim()
                if (body.startsWith("{") || body.startsWith("[")) add(body)
            }
            if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
                add(trimmed)
            } else {
                addAll(extractAllBalancedJsonObjects(trimmed, maxCount = 8))
            }
        }.distinct()

        for (candidate in jsonCandidates) {
            val element = safeParseJsonElement(candidate) ?: continue
            parseStructuredJsonElement(element, trimmed, studioBlueprint)?.let { return it }
        }

        // 3. ReAct Thought / Action / Action Input text blocks (balanced JSON extraction handles nested objects!)
        val reactMatches = REACT_ACTION_HEADER_REGEX.findAll(trimmed).toList()
        if (reactMatches.isNotEmpty()) {
            val calls = mutableListOf<ParsedToolInvocation>()
            reactMatches.take(MAX_TOOL_CALLS_PER_TURN).forEachIndexed { idx, m ->
                val toolName = m.groupValues[1].trim()
                if (!McpProtocolKernel.isSafeToolName(toolName)) return@forEachIndexed
                val tail = trimmed.substring(m.range.last + 1)
                val argsObj = if (tail.trimStart().startsWith("{")) {
                    val balanced = extractBalancedJsonObject(tail)
                    balanced?.let { safeParseJsonObject(it) } ?: buildJsonObject {}
                } else {
                    val line = tail.lineSequence().firstOrNull().orEmpty().trim()
                    parseArgsFlexible(line)
                }
                calls += ParsedToolInvocation(
                    callId = "react_${idx + 1}",
                    name = toolName,
                    args = argsObj,
                    rationale = extractThoughtBefore(trimmed, m.range.first)
                )
            }
            if (calls.isNotEmpty()) {
                val firstActionIdx = reactMatches.first().range.first
                val intro = trimmed.substring(0, firstActionIdx)
                    .replace(Regex("(?im)^Thought\\s*:\\s*"), "")
                    .trim()
                return UniversalParseResult(
                    protocol = DetectedToolProtocol.REACT_TEXT,
                    replyText = intro,
                    toolCalls = calls,
                    detectedStudioBlueprintJson = studioBlueprint
                )
            }
        }

        return UniversalParseResult(
            protocol = DetectedToolProtocol.PLAIN_TEXT,
            replyText = trimmed,
            detectedStudioBlueprintJson = studioBlueprint
        )
    }

    private fun parseStructuredJsonElement(
        element: JsonElement,
        originalText: String,
        studioBlueprint: String?
    ): UniversalParseResult? {
        if (element is JsonArray) {
            val calls = element.take(MAX_TOOL_CALLS_PER_TURN).mapIndexedNotNull { idx, item ->
                (item as? JsonObject)?.let { parseToolCallFromJsonObject(it, "arr_${idx + 1}") }
            }
            return if (calls.isNotEmpty()) {
                UniversalParseResult(
                    protocol = DetectedToolProtocol.CAIRN_JSON,
                    replyText = stripFencedJson(originalText),
                    toolCalls = calls,
                    detectedStudioBlueprintJson = studioBlueprint
                )
            } else null
        }

        val obj = element as? JsonObject ?: return null

        // 2a. MCP JSON-RPC 2.0 `tools/call`
        val method = obj["method"].asSafeString()
        if (obj["jsonrpc"].asSafeString() == "2.0" && method == "tools/call") {
            val params = obj["params"] as? JsonObject ?: return null
            val name = params["name"].asSafeString()?.trim().orEmpty()
            if (!McpProtocolKernel.isSafeToolName(name)) return null
            val args = (params["arguments"] as? JsonObject) ?: buildJsonObject {}
            val id = obj["id"].asSafeString() ?: "mcp_1"
            return UniversalParseResult(
                protocol = DetectedToolProtocol.MCP_JSON_RPC,
                replyText = stripFencedJson(originalText),
                toolCalls = listOf(ParsedToolInvocation(callId = id, name = name, args = args)),
                detectedStudioBlueprintJson = studioBlueprint
            )
        }

        // 2b. OpenAI `tool_calls`
        val firstChoiceMsg = ((obj["choices"] as? JsonArray)?.firstOrNull() as? JsonObject)?.get("message") as? JsonObject
        val openAiCalls = (obj["tool_calls"] as? JsonArray) ?: (firstChoiceMsg?.get("tool_calls") as? JsonArray)
        if (openAiCalls != null && openAiCalls.isNotEmpty()) {
            val calls = openAiCalls.take(MAX_TOOL_CALLS_PER_TURN).mapIndexedNotNull { idx, el ->
                val item = el as? JsonObject ?: return@mapIndexedNotNull null
                val fn = (item["function"] as? JsonObject) ?: item
                val name = fn["name"].asSafeString()?.trim().orEmpty()
                if (!McpProtocolKernel.isSafeToolName(name)) return@mapIndexedNotNull null
                val args = parseArgsElement(fn["arguments"] ?: fn["args"])
                val id = item["id"].asSafeString() ?: "oai_${idx + 1}"
                ParsedToolInvocation(callId = id, name = name, args = args)
            }
            if (calls.isNotEmpty()) {
                val reply = obj["content"].asSafeString() ?: firstChoiceMsg?.get("content").asSafeString() ?: stripFencedJson(originalText)
                return UniversalParseResult(
                    protocol = DetectedToolProtocol.OPENAI_TOOL_CALLS,
                    replyText = reply,
                    toolCalls = calls,
                    detectedStudioBlueprintJson = studioBlueprint
                )
            }
        }

        // 2c. Anthropic `content` array with `tool_use` blocks or direct single `tool_use`
        if (obj["type"].asSafeString() == "tool_use") {
            val name = obj["name"].asSafeString()?.trim().orEmpty()
            if (McpProtocolKernel.isSafeToolName(name)) {
                return UniversalParseResult(
                    protocol = DetectedToolProtocol.ANTHROPIC_TOOL_USE,
                    replyText = stripFencedJson(originalText),
                    toolCalls = listOf(
                        ParsedToolInvocation(
                            callId = obj["id"].asSafeString() ?: "anth_1",
                            name = name,
                            args = parseArgsElement(obj["input"])
                        )
                    ),
                    detectedStudioBlueprintJson = studioBlueprint
                )
            }
        }
        val anthContent = obj["content"] as? JsonArray
        if (anthContent != null) {
            val calls = mutableListOf<ParsedToolInvocation>()
            val texts = mutableListOf<String>()
            anthContent.forEachIndexed { idx, el ->
                val block = el as? JsonObject ?: return@forEachIndexed
                when (block["type"].asSafeString()) {
                    "text" -> block["text"].asSafeString()?.let { texts += it }
                    "tool_use" -> {
                        val name = block["name"].asSafeString()?.trim().orEmpty()
                        if (McpProtocolKernel.isSafeToolName(name) && calls.size < MAX_TOOL_CALLS_PER_TURN) {
                            calls += ParsedToolInvocation(
                                callId = block["id"].asSafeString() ?: "anth_${idx + 1}",
                                name = name,
                                args = parseArgsElement(block["input"])
                            )
                        }
                    }
                }
            }
            if (calls.isNotEmpty()) {
                return UniversalParseResult(
                    protocol = DetectedToolProtocol.ANTHROPIC_TOOL_USE,
                    replyText = texts.joinToString("\n").trim(),
                    toolCalls = calls,
                    detectedStudioBlueprintJson = studioBlueprint
                )
            }
        }

        // 2d. Gemini `functionCall`
        val geminiDirect = obj["functionCall"] as? JsonObject
        if (geminiDirect != null) {
            val name = geminiDirect["name"].asSafeString()?.trim().orEmpty()
            if (McpProtocolKernel.isSafeToolName(name)) {
                return UniversalParseResult(
                    protocol = DetectedToolProtocol.GEMINI_FUNCTION_CALL,
                    replyText = stripFencedJson(originalText),
                    toolCalls = listOf(
                        ParsedToolInvocation(
                            callId = "gem_1",
                            name = name,
                            args = parseArgsElement(geminiDirect["args"])
                        )
                    ),
                    detectedStudioBlueprintJson = studioBlueprint
                )
            }
        }

        // 2e. Cairn action plan JSON (`toolCalls` / `actions` / single `{name, args}`)
        val cairnCalls = (obj["toolCalls"] as? JsonArray) ?: (obj["actions"] as? JsonArray)
        if (cairnCalls != null) {
            val calls = cairnCalls.take(MAX_TOOL_CALLS_PER_TURN).mapIndexedNotNull { idx, el ->
                (el as? JsonObject)?.let { parseToolCallFromJsonObject(it, "cairn_${idx + 1}") }
            }
            val reply = obj["replyText"].asSafeString()
                ?: obj["summary"].asSafeString()
                ?: stripFencedJson(originalText)
            if (calls.isNotEmpty() || obj.containsKey("replyText")) {
                return UniversalParseResult(
                    protocol = DetectedToolProtocol.CAIRN_JSON,
                    replyText = reply,
                    toolCalls = calls,
                    detectedStudioBlueprintJson = studioBlueprint
                )
            }
        }

        // Single bare `{name, arguments/args}` object
        parseToolCallFromJsonObject(obj, "call_1")?.let { single ->
            return UniversalParseResult(
                protocol = DetectedToolProtocol.CAIRN_JSON,
                replyText = stripFencedJson(originalText),
                toolCalls = listOf(single),
                detectedStudioBlueprintJson = studioBlueprint
            )
        }

        return null
    }

    private fun parseSingleCallObject(jsonText: String, fallbackId: String): ParsedToolInvocation? {
        val obj = safeParseJsonObject(jsonText) ?: return null
        return parseToolCallFromJsonObject(obj, fallbackId)
    }

    private fun parseToolCallFromJsonObject(obj: JsonObject, fallbackId: String): ParsedToolInvocation? {
        val fn = (obj["function"] as? JsonObject) ?: obj
        val name = (fn["name"] ?: fn["tool"] ?: fn["action"]).asSafeString()?.trim().orEmpty()
        if (!McpProtocolKernel.isSafeToolName(name)) return null
        val argsEl = fn["arguments"] ?: fn["args"] ?: fn["input"] ?: fn["params"]
        val rationale = (obj["rationale"] ?: obj["reason"] ?: fn["rationale"]).asSafeString().orEmpty()
        val id = (obj["id"] ?: obj["callId"]).asSafeString() ?: fallbackId
        return ParsedToolInvocation(
            callId = id,
            name = name,
            args = parseArgsElement(argsEl),
            rationale = rationale.take(280)
        )
    }

    private fun parseArgsElement(el: JsonElement?): JsonObject = when (el) {
        is JsonObject -> el
        is JsonPrimitive -> {
            val content = el.contentOrNull.orEmpty().trim()
            if (content.startsWith("{")) {
                safeParseJsonObject(content) ?: buildJsonObject {}
            } else {
                buildJsonObject {}
            }
        }
        else -> buildJsonObject {}
    }

    private fun parseArgsFlexible(raw: String): JsonObject {
        if (raw.startsWith("{")) {
            return safeParseJsonObject(raw) ?: buildJsonObject {}
        }
        val clean = raw.trim().trim('"', '\'')
        return if (clean.isBlank() || clean.equals("none", ignoreCase = true)) {
            buildJsonObject {}
        } else {
            buildJsonObject { put("input", JsonPrimitive(clean.take(400))) }
        }
    }

    private fun extractThoughtBefore(text: String, endIdx: Int): String {
        val safeEnd = endIdx.coerceIn(0, text.length)
        val prefix = text.substring(0, safeEnd)
        val match = Regex("(?im)^Thought\\s*:\\s*(.+)$").findAll(prefix).lastOrNull()
        return match?.groupValues?.getOrNull(1)?.trim()?.take(240).orEmpty()
    }

    private fun stripFencedJson(text: String): String =
        FENCED_BLOCK_REGEX.replace(text, "").trim()

    private fun extractStudioBlueprintJson(text: String): String? {
        fun isValidBlueprintObject(candidate: String): Boolean {
            if (!candidate.startsWith("{")) return false
            val obj = safeParseJsonObject(candidate) ?: return false
            val hasVersion = obj["studioVersion"].asSafeString()?.toIntOrNull() != null
            val screens = obj["screens"] as? JsonArray
            return hasVersion && screens != null && screens.isNotEmpty()
        }
        FENCED_BLOCK_REGEX.findAll(text).forEach { m ->
            val candidate = m.groupValues[1].trim()
            if (isValidBlueprintObject(candidate)) return candidate
        }
        if (isValidBlueprintObject(text)) return text
        extractAllBalancedJsonObjects(text, maxCount = 6).forEach { candidate ->
            if (isValidBlueprintObject(candidate)) return candidate
        }
        return null
    }

    private fun extractBalancedJsonObject(text: String, fromIndex: Int = 0): String? {
        val start = text.indexOf('{', fromIndex)
        if (start < 0) return null
        var depth = 0
        var inString = false
        var escaped = false
        for (i in start until text.length) {
            val c = text[i]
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
                if (c == '{') {
                    depth++
                    if (depth > McpProtocolKernel.MAX_JSON_NESTING_DEPTH) return null
                } else if (c == '}') {
                    depth--
                    if (depth == 0) return text.substring(start, i + 1)
                }
            }
        }
        return null
    }

    private fun extractAllBalancedJsonObjects(text: String, maxCount: Int): List<String> = buildList {
        var cursor = 0
        while (cursor < text.length && size < maxCount) {
            val start = text.indexOf('{', cursor)
            if (start < 0) break
            val candidate = extractBalancedJsonObject(text, start)
            if (candidate != null) {
                add(candidate)
                cursor = start + candidate.length
            } else {
                cursor = start + 1
            }
        }
    }
}
