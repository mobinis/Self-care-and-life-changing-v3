package com.selfcarehero.nativeapp.domain.harness

import android.content.Context
import android.content.Intent
import com.selfcarehero.nativeapp.domain.AgentFlightMode
import com.selfcarehero.nativeapp.domain.AiContextGraphBundle
import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject

/**
 * Keyless External Model Bridges — connect Cairn's MCP harness to ANY external AI
 * WITHOUT API keys:
 *
 * 1. Zero-API Share-Sheet / Clipboard Round-Trip Bridge:
 *    Works with the user's existing logged-in ChatGPT, Claude, Gemini, Perplexity,
 *    DeepSeek, Kimi, Mistral, or Qwen app/web chat in 3 taps:
 *    Copy/Share Prompt -> Paste Reply -> Approve & Execute -> Copy Tool-Result Follow-Up.
 *
 * 2. Keyless Local Server Presets (Ollama, LM Studio, llama.cpp, vLLM, Jan):
 *    Includes exact setup commands for Android's network_security_config constraints
 *    (cleartext HTTP allowed strictly for 127.0.0.1 / 10.0.2.2 / localhost; use HTTPS
 *    via Tailscale Serve or `adb reverse` for physical phone -> PC links).
 */

@Serializable
data class LocalServerPreset(
    val id: String,
    val label: String,
    val baseUrl: String,
    val defaultModel: String,
    val healthEndpointPath: String,
    val apiStyle: String, // "openai_compatible"
    val setupHint: String
)

data class KeylessToolRoundTripResult(
    val toolName: String,
    val ok: Boolean,
    val summary: String,
    val outputJson: JsonObject
)

object KeylessExternalBridge {

    val LOCAL_PRESETS: List<LocalServerPreset> = listOf(
        LocalServerPreset(
            id = "ollama_usb",
            label = "Ollama (USB / adb reverse)",
            baseUrl = "http://127.0.0.1:11434",
            defaultModel = "llama3.2",
            healthEndpointPath = "/api/tags",
            apiStyle = "openai_compatible",
            setupHint = "On your PC run: adb reverse tcp:11434 tcp:11434 — works over USB with zero API key and stays local."
        ),
        LocalServerPreset(
            id = "ollama_emu",
            label = "Ollama (Android Emulator)",
            baseUrl = "http://10.0.2.2:11434",
            defaultModel = "llama3.2",
            healthEndpointPath = "/api/tags",
            apiStyle = "openai_compatible",
            setupHint = "Connects straight from the emulator to Ollama on your host computer."
        ),
        LocalServerPreset(
            id = "lm_studio",
            label = "LM Studio (Local Server)",
            baseUrl = "http://127.0.0.1:1234",
            defaultModel = "local-model",
            healthEndpointPath = "/v1/models",
            apiStyle = "openai_compatible",
            setupHint = "Start LM Studio's Developer Server on port 1234, then run: adb reverse tcp:1234 tcp:1234."
        ),
        LocalServerPreset(
            id = "llamacpp",
            label = "llama.cpp Server",
            baseUrl = "http://127.0.0.1:8080",
            defaultModel = "default",
            healthEndpointPath = "/v1/models",
            apiStyle = "openai_compatible",
            setupHint = "Run llama-server -m model.gguf --port 8080 and forward via adb reverse tcp:8080 tcp:8080."
        ),
        LocalServerPreset(
            id = "jan_ai",
            label = "Jan Local API",
            baseUrl = "http://127.0.0.1:1337",
            defaultModel = "default",
            healthEndpointPath = "/v1/models",
            apiStyle = "openai_compatible",
            setupHint = "Enable Local API Server in Jan (port 1337) and forward via adb reverse tcp:1337 tcp:1337."
        ),
        LocalServerPreset(
            id = "vllm_https",
            label = "Remote / Tailscale HTTPS",
            baseUrl = "https://your-machine.tailnet.ts.net",
            defaultModel = "default",
            healthEndpointPath = "/v1/models",
            apiStyle = "openai_compatible",
            setupHint = "Run `tailscale serve https / http://127.0.0.1:11434` on your PC to connect securely from any Wi-Fi or mobile network."
        )
    )

    val EXTERNAL_CHAT_TARGETS: List<Pair<String, String>> = listOf(
        "ChatGPT" to "Works with your logged-in ChatGPT app or web chat",
        "Claude" to "Works with Claude app / web (tool_use or JSON reply)",
        "Gemini" to "Works with Gemini app / web (functionCall or JSON)",
        "Perplexity" to "Great for research + structured Cairn plans",
        "DeepSeek" to "Great for step-by-step habit & schedule debugging",
        "Qwen / Kimi / Mistral" to "Supports Hermes <tool_call> & ReAct text natively"
    )

    /**
     * Builds a compact, privacy-filtered, zero-API handoff prompt containing the
     * MCP tool manifest so ANY external chat model can invoke Cairn tools safely.
     */
    fun buildRoundTripPrompt(
        userGoal: String,
        preset: AgentRolePreset,
        flightMode: AgentFlightMode,
        contextBundle: AiContextGraphBundle,
        tools: List<McpToolDescriptor>,
        deniedFeedback: List<DeniedActionFeedback> = emptyList()
    ): String = buildString {
        appendLine("# Cairn Agent Round-Trip Request (No API Required)")
        appendLine("Role: ${preset.label} — ${preset.description}")
        appendLine("Mode: ${flightMode.label} (all mutating actions require user approval on device)")
        appendLine()
        appendLine("## User Goal")
        appendLine(userGoal.trim().ifBlank { "Help me plan my next high-leverage step calmly." })
        appendLine()
        appendLine("## Filtered Context (on-device redacted)")
        appendLine(contextBundle.promptPrefix.take(2600))
        if (deniedFeedback.isNotEmpty()) {
            appendLine()
            appendLine("## Previously Denied Actions")
            deniedFeedback.takeLast(3).forEach { d ->
                appendLine("- ${d.toolName}: ${d.userReason.ifBlank { "Declined by user" }}")
            }
        }
        appendLine()
        appendLine("## Available Cairn MCP Tools")
        appendLine(McpProtocolKernel.formatCompactToolManifest(tools, maxTools = 22))
        appendLine()
        appendLine("## How to Reply")
        if (preset == AgentRolePreset.PLUGIN_ARCHITECT) {
            appendLine("Return a Studio V3 blueprint fenced as ```cairn_studio_blueprint ... ``` JSON.")
        } else {
            appendLine("Reply normally AND optionally include tool calls in ANY of these formats:")
            appendLine("1. JSON: {\"replyText\":\"...\",\"toolCalls\":[{\"name\":\"tool_name\",\"args\":{},\"rationale\":\"...\"}]}")
            appendLine("2. Hermes XML: <tool_call>{\"name\":\"tool_name\",\"arguments\":{}}</tool_call>")
            appendLine("3. MCP JSON-RPC 2.0: {\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/call\",\"params\":{\"name\":\"...\",\"arguments\":{}}}")
            appendLine("Never try to alter hard wake-up or medicine alarms.")
        }
    }.trim()

    /**
     * Formats exact executed/staged tool results so the user can paste them straight
     * back into their open ChatGPT/Claude/Gemini/DeepSeek thread for step 2.
     */
    fun buildToolResultFollowUpEnvelope(
        results: List<KeylessToolRoundTripResult>,
        nextQuestion: String = "Use these verified on-device results to finalize your answer or propose the next safe step."
    ): String = buildString {
        appendLine("# Cairn Verified Tool Results")
        results.forEach { r ->
            val status = if (r.ok) "OK" else "BLOCKED"
            appendLine()
            appendLine("## ${r.toolName} [$status]")
            appendLine("Summary: ${r.summary}")
            val json = CloudAiHubEngine.hubJson.encodeToString(JsonObject.serializer(), r.outputJson)
            appendLine("```json")
            appendLine(json.take(1800))
            appendLine("```")
        }
        appendLine()
        appendLine(nextQuestion)
    }.trim()

    /**
     * Opens the standard Android Share Sheet so the user can send the prompt directly
     * into ChatGPT, Claude, Gemini, Perplexity, DeepSeek, etc. (zero permissions needed).
     */
    fun shareTextViaAndroidSheet(context: Context, title: String, body: String): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, body)
            }
            val chooser = Intent.createChooser(intent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    /**
     * Validates a keyless endpoint URL against Cairn's existing network policy:
     * HTTPS for any remote host, or HTTP strictly for localhost / 127.0.0.1 / 10.0.2.2.
     */
    fun validateKeylessEndpointUrl(rawUrl: String): String? {
        val clean = rawUrl.trim()
        if (clean.isBlank()) return "Enter a server URL or use a preset above."
        if (!CloudAiHubEngine.isSafeServerBaseUrl(clean)) {
            return "Android allows plain HTTP only for localhost, 127.0.0.1, or 10.0.2.2. For remote servers, use HTTPS (e.g. Tailscale Serve)."
        }
        return null
    }
}
