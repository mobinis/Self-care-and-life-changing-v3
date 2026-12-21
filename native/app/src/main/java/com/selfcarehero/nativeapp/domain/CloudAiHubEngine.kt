package com.selfcarehero.nativeapp.domain

import com.selfcarehero.nativeapp.plugins.AiDraftEnvelope
import com.selfcarehero.nativeapp.plugins.AiDraftFileEntry
import com.selfcarehero.nativeapp.plugins.AiDraftValidationPreview
import com.selfcarehero.nativeapp.plugins.CapabilityRegistry
import com.selfcarehero.nativeapp.plugins.HostCompatibilityProfile
import com.selfcarehero.nativeapp.plugins.PluginCapability
import com.selfcarehero.nativeapp.plugins.PluginCollectionDef
import com.selfcarehero.nativeapp.plugins.PluginDocument
import com.selfcarehero.nativeapp.plugins.PluginDraftImporter
import com.selfcarehero.nativeapp.plugins.PluginFieldDef
import com.selfcarehero.nativeapp.plugins.PluginManifest
import com.selfcarehero.nativeapp.plugins.PluginNodeDef
import com.selfcarehero.nativeapp.plugins.PluginNodeType
import com.selfcarehero.nativeapp.plugins.PluginPlatformJson
import com.selfcarehero.nativeapp.plugins.PluginScreenRouteDef
import com.selfcarehero.nativeapp.plugins.PluginSlotId
import com.selfcarehero.nativeapp.plugins.PluginStorageSpec
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URI
import java.net.URL
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

@Serializable
data class CloudModelSpec(
    val id: String,
    val providerId: String,
    val label: String,
    val supportsToolCalls: Boolean = true,
    val supportsStructuredOutput: Boolean = true,
    val contextWindow: Int = 128000,
    val costHint: String = "Server-metered tier",
    val available: Boolean = false,
    val isCustom: Boolean = false
)

@Serializable
data class CustomCloudPlatformSpec(
    val id: String,
    val label: String,
    val protocol: String = "openai_compatible", // "openai_compatible" | "anthropic_messages" | "google_gemini"
    val baseUrl: String,
    val apiKeyEnvVar: String = "NONE",
    val defaultModelId: String,
    val supportsToolCalls: Boolean = true,
    val supportsStructuredOutput: Boolean = true,
    val contextWindow: Int = 128000
)

@Serializable
data class CustomCloudModelEntry(
    val providerId: String,
    val id: String,
    val label: String,
    val supportsToolCalls: Boolean = true,
    val supportsStructuredOutput: Boolean = true,
    val contextWindow: Int = 128000,
    val costHint: String = "User-added model"
)

@Serializable
data class HarnessReadOnlyCheck(
    val tool: String,
    val ok: Boolean,
    val step: Int
)

@Serializable
data class HarnessTraceSummary(
    val adapterProtocol: String = "openai_compatible",
    val toolCallsMode: String = "none",
    val stepsExecuted: Int = 1,
    val readOnlyChecks: List<HarnessReadOnlyCheck> = emptyList(),
    val reasoningSummary: String? = null,
    val latencyMs: Long = 0L
)

@Serializable
data class CloudProviderSpec(
    val id: String,
    val label: String,
    val protocol: String = "openai_compatible",
    val baseUrl: String = "",
    val apiKeyEnvVar: String = "",
    val authModes: List<String> = listOf("server_env_key", "self_hosted_bridge", "add_api_later"),
    val noApiKeyHint: String = "",
    val accountLabel: String,
    val configured: Boolean = false,
    val status: String = "not_configured", // "ready" | "not_configured" | "unreachable" | "error"
    val statusDetail: String = "",
    val isCustom: Boolean = false,
    val models: List<CloudModelSpec> = emptyList()
)

@Serializable
data class CloudProvidersCatalog(
    val checkedAtUtc: String = "",
    val serverProxyActive: Boolean = false,
    val harnessVersion: String = "2.0.0-polyglot-react",
    val supportsCustomPlatforms: Boolean = true,
    val supportsGoogleAccountIdentity: Boolean = true,
    val supportsLocalNoKeyEndpoints: Boolean = true,
    val supportsSelfHostedAccountBridge: Boolean = true,
    val supportsAddApiLater: Boolean = true,
    val providers: List<CloudProviderSpec> = emptyList()
)

@Serializable
data class CloudContextSharePolicy(
    val includeTodaySummary: Boolean = true,
    val includeGoalsAndRoadmap: Boolean = false,
    val includeHabitsAndSkills: Boolean = false,
    val includeTimeBlocks: Boolean = false,
    val excludedItemIds: List<String> = emptyList(),
    val customRedactions: List<String> = emptyList()
)

@Serializable
data class PreflightContextEntry(
    val id: String,
    val section: String,
    val status: String, // "included" | "redacted" | "user_removed" | "excluded_by_default"
    val summary: String,
    val outgoingPreview: String = "",
    val redactedMatches: Int = 0
)

data class PreflightContextBundle(
    val outgoingText: String,
    val byteSize: Int,
    val entries: List<PreflightContextEntry>,
    val excludedDefaults: List<String>,
    val totalRedactedCount: Int
)

@Serializable
data class GoalRoadmapUndoSnapshot(
    val id: String,
    val createdAt: Long,
    val label: String,
    val connectedGoals: List<ConnectedGoal>? = null,
    val roadmapGoals: List<RoadmapGoal>,
    val roadmapSteps: List<RoadmapStep>
)

@Serializable
data class GoalAdjustmentPreview(
    val targetKind: String, // "goal" | "roadmap_goal" | "roadmap_step"
    val operation: String, // "add" | "update"
    val targetId: String? = null,
    val parentGoalId: String? = null,
    val beforeTitle: String? = null,
    val afterTitle: String,
    val description: String = "",
    val priority: String = "medium",
    val status: String = "active",
    val targetDate: String? = null,
    val rationale: String = ""
)

@Serializable
data class ReminderSchedulePreview(
    val title: String,
    val dateYmd: String,
    val timeHm: String,
    val timezone: String,
    val scheduledTimeMs: Long,
    val scheduledIso: String,
    val deliveryMode: String = "normal",
    val notes: String = ""
)

@Serializable
data class JournalSelectionDiffLine(
    val kind: String, // "same" | "removed" | "added"
    val text: String
)

@Serializable
data class JournalRewritePreview(
    val entryId: String? = null,
    val selectionStart: Int,
    val selectionEnd: Int,
    val originalSelection: String,
    val rewrittenSelection: String,
    val mergedFullBody: String,
    val diffLines: List<JournalSelectionDiffLine>,
    val rationale: String = "",
    val providerLabel: String = "Cloud AI Hub"
)

@Serializable
data class PluginDraftPreview(
    val pluginId: String,
    val displayName: String,
    val description: String,
    val tier: Int = 1,
    val requestedCapabilities: List<String>,
    val targetSlot: String = "approved.plugin.detail",
    val draftJson: String,
    val conformanceSummary: String
)

@Serializable
data class AgentToolProposal(
    val id: String,
    val toolName: String,
    val status: String = "pending_approval", // "pending_approval" | "approved_applied" | "rejected" | "failed" | "undone"
    val createdAt: Long = 0L,
    val validationErrors: List<String> = emptyList(),
    val goalPreview: GoalAdjustmentPreview? = null,
    val reminderPreview: ReminderSchedulePreview? = null,
    val journalRewritePreview: JournalRewritePreview? = null,
    val pluginPreview: PluginDraftPreview? = null,
    val undoSnapshotId: String? = null,
    val resultMessage: String? = null
)

@Serializable
data class CloudChatMessage(
    val id: String,
    val role: String, // "user" | "assistant" | "system"
    val text: String,
    val timestamp: Long,
    val providerId: String? = null,
    val modelId: String? = null,
    val proposalIds: List<String> = emptyList(),
    val harnessTrace: HarnessTraceSummary? = null
)

@Serializable
data class CloudChatError(
    val code: String,
    val message: String,
    val retryable: Boolean = true,
    val failedPrompt: String? = null
)

@Serializable
data class CloudAiHubSessionState(
    val schemaVersion: Int = 1,
    val gatewayBaseUrl: String = "",
    val selectedProviderId: String = "google_gemini",
    val selectedModelId: String = "gemini-4-hydrogen",
    val contextPolicy: CloudContextSharePolicy = CloudContextSharePolicy(),
    val messages: List<CloudChatMessage> = emptyList(),
    val proposals: List<AgentToolProposal> = emptyList(),
    val undoStack: List<GoalRoadmapUndoSnapshot> = emptyList(),
    val customPlatforms: List<CustomCloudPlatformSpec> = emptyList(),
    val customModels: List<CustomCloudModelEntry> = emptyList(),
    val draftPrompt: String = "",
    val inFlightRequestId: String? = null,
    val lastError: CloudChatError? = null
) {
    val serverBaseUrl: String get() = gatewayBaseUrl
}

data class SwitchModelOutcome(
    val switched: Boolean,
    val cancelledInFlight: Boolean,
    val blockedReason: String?,
    val session: CloudAiHubSessionState
)

data class RedactionResult(
    val redactedText: String,
    val count: Int
) {
    val redactedCount: Int get() = count
}

object CloudAiHubEngine {

    val hubJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val ALWAYS_EXCLUDED_CONTEXT_ITEMS = listOf(
        "PIN / lock passphrase hashes",
        "Encrypted Vault backups & recovery codes",
        "Server API keys & auth credentials",
        "Private Journal Hub entries & mood logs",
        "Internal friction diagnostics & database dumps"
    )

    private val DENIED_PLUGIN_CAPABILITIES = setOf(
        "exec",
        "shell",
        "spawn",
        "filesystem.write",
        "filesystem.delete",
        "net.raw",
        "alarm.bypass",
        "vault.export",
        "pin.read"
    )

    private val ALLOWED_PLUGIN_CAPABILITIES: Set<String> =
        PluginCapability.entries.map { it.id }.toSet()

    private val secretPatterns = listOf(
        Regex("\\bAIza[0-9A-Za-z_-]{20,}\\b"),
        Regex("\\bsk-(?:proj-|ant-)?[0-9A-Za-z_-]{16,}\\b"),
        Regex("\\bBearer\\s+[0-9A-Za-z._-]{12,}\\b", RegexOption.IGNORE_CASE),
        Regex("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}")
    )

    fun defaultCatalog(statusDetail: String = "Connect a Cairn AI gateway host URL to inspect server-configured providers. Secrets never live in the app."): CloudProvidersCatalog {
        return CloudProvidersCatalog(
            checkedAtUtc = Instant.now().toString(),
            serverProxyActive = false,
            harnessVersion = "2.0.0-polyglot-react",
            supportsCustomPlatforms = true,
            providers = listOf(
                CloudProviderSpec(
                    id = "google_gemini",
                    label = "Google Gemini (Server Proxy)",
                    protocol = "google_gemini",
                    baseUrl = "https://generativelanguage.googleapis.com",
                    apiKeyEnvVar = "GEMINI_API_KEY",
                    authModes = listOf("account_oauth_ready", "server_env_key", "self_hosted_bridge", "add_api_later"),
                    noApiKeyHint = "Google account sign-in works without an API key. Add GEMINI_API_KEY later on server or register a local Account/OAuth bridge (http://10.0.2.2:8317/v1, NONE).",
                    accountLabel = "Server GEMINI_API_KEY",
                    configured = false,
                    status = "not_configured",
                    statusDetail = statusDetail,
                    models = listOf(
                        CloudModelSpec("gemini-4-hydrogen", "google_gemini", "Gemini 4 Hydrogen (Free Tier)", true, true, 1_000_000, "Balanced agentic default"),
                        CloudModelSpec("gemini-helium", "google_gemini", "Gemini Helium (Free Tier)", true, true, 1_000_000, "Fast everyday text & Q&A"),
                        CloudModelSpec("gemini-3.5-flash-lite", "google_gemini", "Gemini 3.5 Flash Lite (Free Tier)", true, true, 1_000_000, "Low-latency lightweight tier"),
                        CloudModelSpec("gemini-4-neon", "google_gemini", "Gemini 4 Neon (Paid Key)", true, true, 1_000_000, "Deep reasoning (requires paid API key)"),
                        CloudModelSpec("gemini-2.5-flash", "google_gemini", "Gemini 2.5 Flash (Legacy)", true, true, 1_000_000, "Legacy Gemini 2.5")
                    )
                ),
                CloudProviderSpec(
                    id = "qwen_dashscope",
                    label = "Alibaba Qwen / DashScope",
                    protocol = "openai_compatible",
                    baseUrl = "https://dashscope-intl.aliyuncs.com/compatible-mode/v1",
                    apiKeyEnvVar = "QWEN_API_KEY",
                    accountLabel = "Server QWEN_API_KEY / DASHSCOPE_API_KEY",
                    configured = false,
                    status = "not_configured",
                    statusDetail = "Not configured on host server",
                    models = listOf(
                        CloudModelSpec("qwen3-235b-a22b", "qwen_dashscope", "Qwen 3 235B A22B", true, true, 131_072, "Flagship MoE + tools"),
                        CloudModelSpec("qwen-max", "qwen_dashscope", "Qwen Max", true, true, 128_000, "DashScope Max tier"),
                        CloudModelSpec("qwen-plus", "qwen_dashscope", "Qwen Plus", true, true, 131_072, "Balanced Qwen tier"),
                        CloudModelSpec("qwq-32b", "qwen_dashscope", "QwQ 32B Reasoning (Harness)", false, true, 131_072, "Polyglot tool harness"),
                        CloudModelSpec("qwen2.5-72b-instruct", "qwen_dashscope", "Qwen 2.5 72B Instruct (Older)", true, true, 131_072, "Proven Qwen 2.5")
                    )
                ),
                CloudProviderSpec(
                    id = "deepseek",
                    label = "DeepSeek AI",
                    protocol = "openai_compatible",
                    baseUrl = "https://api.deepseek.com/v1",
                    apiKeyEnvVar = "DEEPSEEK_API_KEY",
                    accountLabel = "Server DEEPSEEK_API_KEY",
                    configured = false,
                    status = "not_configured",
                    statusDetail = "Not configured on host server",
                    models = listOf(
                        CloudModelSpec("deepseek-chat", "deepseek", "DeepSeek Chat (V3)", true, true, 128_000, "Native tool calling V3"),
                        CloudModelSpec("deepseek-reasoner", "deepseek", "DeepSeek Reasoner (R1 · Harness)", false, true, 128_000, "R1 + Polyglot tool harness")
                    )
                ),
                CloudProviderSpec(
                    id = "openai",
                    label = "OpenAI (ChatGPT / GPT)",
                    protocol = "openai_compatible",
                    baseUrl = "https://api.openai.com/v1",
                    apiKeyEnvVar = "OPENAI_API_KEY",
                    accountLabel = "Server OPENAI_API_KEY",
                    configured = false,
                    status = "not_configured",
                    statusDetail = "Not configured on host server",
                    models = listOf(
                        CloudModelSpec("gpt-4.1", "openai", "GPT-4.1", true, true, 1_000_000, "Latest OpenAI flagship"),
                        CloudModelSpec("gpt-4o", "openai", "GPT-4o", true, true, 128_000, "Omni balanced tier"),
                        CloudModelSpec("gpt-4o-mini", "openai", "GPT-4o mini", true, true, 128_000, "Low-cost OpenAI tier"),
                        CloudModelSpec("gpt-3.5-turbo", "openai", "GPT-3.5 Turbo (Legacy · Harness)", false, false, 16_385, "Legacy via harness")
                    )
                ),
                CloudProviderSpec(
                    id = "anthropic",
                    label = "Anthropic Claude",
                    protocol = "anthropic_messages",
                    baseUrl = "https://api.anthropic.com/v1",
                    apiKeyEnvVar = "ANTHROPIC_API_KEY",
                    accountLabel = "Server ANTHROPIC_API_KEY",
                    configured = false,
                    status = "not_configured",
                    statusDetail = "Not configured on host server",
                    models = listOf(
                        CloudModelSpec("claude-sonnet-4-20250514", "anthropic", "Claude Sonnet 4", true, true, 200_000, "Claude 4 tool-use"),
                        CloudModelSpec("claude-3-7-sonnet-latest", "anthropic", "Claude 3.7 Sonnet", true, true, 200_000, "Hybrid reasoning"),
                        CloudModelSpec("claude-3-5-haiku-latest", "anthropic", "Claude 3.5 Haiku", true, true, 200_000, "Fast Haiku tier")
                    )
                ),
                CloudProviderSpec(
                    id = "openrouter",
                    label = "OpenRouter (Any Model)",
                    protocol = "openai_compatible",
                    baseUrl = "https://openrouter.ai/api/v1",
                    apiKeyEnvVar = "OPENROUTER_API_KEY",
                    accountLabel = "Server OPENROUTER_API_KEY",
                    configured = false,
                    status = "not_configured",
                    statusDetail = "Not configured on host server",
                    models = listOf(
                        CloudModelSpec("qwen/qwen3-235b-a22b", "openrouter", "Qwen 3 235B (OpenRouter)", true, true, 131_072, "OpenRouter pay-as-you-go"),
                        CloudModelSpec("deepseek/deepseek-r1", "openrouter", "DeepSeek R1 (OpenRouter)", false, true, 128_000, "R1 + Polyglot harness"),
                        CloudModelSpec("meta-llama/llama-4-maverick", "openrouter", "Llama 4 Maverick", true, true, 256_000, "Meta Llama 4")
                    )
                ),
                CloudProviderSpec(
                    id = "xai_grok",
                    label = "xAI Grok",
                    protocol = "openai_compatible",
                    baseUrl = "https://api.x.ai/v1",
                    apiKeyEnvVar = "XAI_API_KEY",
                    accountLabel = "Server XAI_API_KEY",
                    configured = false,
                    status = "not_configured",
                    statusDetail = "Not configured on host server",
                    models = listOf(
                        CloudModelSpec("grok-3", "xai_grok", "Grok 3", true, true, 131_072, "xAI flagship"),
                        CloudModelSpec("grok-3-mini", "xai_grok", "Grok 3 mini", true, true, 131_072, "xAI fast tier")
                    )
                ),
                CloudProviderSpec(
                    id = "mistral",
                    label = "Mistral AI",
                    protocol = "openai_compatible",
                    baseUrl = "https://api.mistral.ai/v1",
                    apiKeyEnvVar = "MISTRAL_API_KEY",
                    accountLabel = "Server MISTRAL_API_KEY",
                    configured = false,
                    status = "not_configured",
                    statusDetail = "Not configured on host server",
                    models = listOf(
                        CloudModelSpec("mistral-large-latest", "mistral", "Mistral Large", true, true, 128_000, "Mistral flagship"),
                        CloudModelSpec("mistral-small-latest", "mistral", "Mistral Small", true, true, 128_000, "Fast Mistral")
                    )
                ),
                CloudProviderSpec(
                    id = "groq",
                    label = "Groq LPU Inference",
                    protocol = "openai_compatible",
                    baseUrl = "https://api.groq.com/openai/v1",
                    apiKeyEnvVar = "GROQ_API_KEY",
                    accountLabel = "Server GROQ_API_KEY",
                    configured = false,
                    status = "not_configured",
                    statusDetail = "Not configured on host server",
                    models = listOf(
                        CloudModelSpec("llama-3.3-70b-versatile", "groq", "Llama 3.3 70B (Groq)", true, true, 128_000, "Ultra-fast LPU"),
                        CloudModelSpec("qwen-qwq-32b", "groq", "Qwen QwQ 32B (Groq)", true, true, 128_000, "Fast QwQ reasoning")
                    )
                ),
                CloudProviderSpec(
                    id = "together_ai",
                    label = "Together AI",
                    protocol = "openai_compatible",
                    baseUrl = "https://api.together.xyz/v1",
                    apiKeyEnvVar = "TOGETHER_API_KEY",
                    accountLabel = "Server TOGETHER_API_KEY",
                    configured = false,
                    status = "not_configured",
                    statusDetail = "Not configured on host server",
                    models = listOf(
                        CloudModelSpec("Qwen/Qwen2.5-72B-Instruct-Turbo", "together_ai", "Qwen 2.5 72B Turbo", true, true, 131_072, "Together Turbo"),
                        CloudModelSpec("deepseek-ai/DeepSeek-V3", "together_ai", "DeepSeek V3 (Together)", true, true, 128_000, "Open-weights DeepSeek")
                    )
                ),
                CloudProviderSpec(
                    id = "ollama_local",
                    label = "Ollama / Local LLM Endpoint",
                    protocol = "openai_compatible",
                    baseUrl = "",
                    apiKeyEnvVar = "NONE",
                    authModes = listOf("local_no_auth", "self_hosted_bridge"),
                    noApiKeyHint = "Zero API key required. Set OLLAMA_BASE_URL on server or register http://10.0.2.2:11434/v1 via + Add Platform with NONE.",
                    accountLabel = "Local / No-Key Ready",
                    configured = false,
                    status = "not_configured",
                    statusDetail = "Not configured (OLLAMA_BASE_URL unset on server)",
                    models = listOf(
                        CloudModelSpec("qwen3:8b", "ollama_local", "Qwen 3 8B (Ollama)", true, true, 32_768, "Local host compute"),
                        CloudModelSpec("deepseek-r1:8b", "ollama_local", "DeepSeek R1 8B (Ollama · Harness)", false, true, 32_768, "Local R1 + Polyglot harness"),
                        CloudModelSpec("llama3.2:latest", "ollama_local", "Llama 3.2 (Local)", false, true, 32_768, "Local host compute")
                    )
                )
            )
        )
    }

    private val CONTROL_CHAR_REGEX = Regex("[\\u0000-\\u001F\\u007F]")
    private val SECRET_PATTERNS = listOf(
        Regex("AIza[0-9A-Za-z_\\-]{20,}"),
        Regex("sk-[A-Za-z0-9_\\-]{16,}"),
        Regex("gh[pousr]_[A-Za-z0-9_]{20,}"),
        Regex("xox[baprs]-[A-Za-z0-9\\-]{10,}"),
        Regex("(?i)(bearer\\s+)[A-Za-z0-9._\\-]{12,}"),
        Regex("(?i)(x-goog-api-key|x-api-key|authorization)\\s*[:=]\\s*[^\\s,;\"'}]+"),
        Regex("\\\$pbkdf2v2\\\$[^\\s\"']+"),
        Regex("[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}")
    )

    fun redactSensitiveText(raw: String): String {
        var sanitized = raw
        SECRET_PATTERNS.forEachIndexed { idx, pattern ->
            sanitized = when (idx) {
                4 -> pattern.replace(sanitized) { "${it.groupValues[1]}[REDACTED]" }
                5 -> pattern.replace(sanitized) { "${it.groupValues[1]}: [REDACTED]" }
                else -> pattern.replace(sanitized, "[REDACTED]")
            }
        }
        return sanitized
    }

    fun isSafeServerBaseUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank() || trimmed.length > 2_048) return false
        if (CONTROL_CHAR_REGEX.containsMatchIn(trimmed) || trimmed.any { it.isWhitespace() }) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        if (!uri.userInfo.isNullOrBlank()) return false
        if (scheme == "https") {
            return !isPrivateOrMetadataHost(host)
        }
        if (scheme == "http") {
            return host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2" || host == "::1" || host == "[::1]"
        }
        return false
    }

    private fun isPrivateIpv4Bytes(a: Int, b: Int, c: Int, d: Int): Boolean {
        if (a !in 0..255 || b !in 0..255 || c !in 0..255 || d !in 0..255) return true
        if (a == 0 || a == 10 || a == 127) return true
        if (a == 169 && b == 254) return true
        if (a == 192 && b == 168) return true
        if (a == 172 && b in 16..31) return true
        if (a == 100 && b in 64..127) return true
        if (a == 192 && b == 0 && (c == 0 || c == 2)) return true
        if (a == 192 && b == 88 && c == 99) return true
        if (a == 198 && (b == 18 || b == 19)) return true
        if (a == 198 && b == 51 && c == 100) return true
        if (a == 203 && b == 0 && c == 113) return true
        if (a >= 224) return true
        return false
    }

    private fun isPrivateOrMetadataHost(rawHost: String): Boolean {
        val host = rawHost.trim().lowercase(Locale.ROOT).removePrefix("[").removeSuffix("]")
        if (host.isBlank()) return true
        if (host.endsWith('.') || host.contains('%')) return true
        if (
            host == "localhost" ||
            host.endsWith(".localhost") ||
            host.endsWith(".local") ||
            host.endsWith(".localdomain") ||
            host.endsWith(".home.arpa") ||
            host.endsWith(".internal") ||
            host == "metadata" ||
            host == "metadata.google.internal" ||
            host == "0.0.0.0" ||
            host == "::" ||
            host == "::1"
        ) {
            return true
        }
        if (host.contains(':')) {
            val addr = runCatching { InetAddress.getByName(host) }.getOrNull() ?: return true
            if (
                addr.isLoopbackAddress ||
                addr.isAnyLocalAddress ||
                addr.isLinkLocalAddress ||
                addr.isSiteLocalAddress ||
                addr.isMulticastAddress
            ) {
                return true
            }
            val bytes = addr.address
            if (bytes.size == 4) {
                return isPrivateIpv4Bytes(
                    bytes[0].toInt() and 0xFF,
                    bytes[1].toInt() and 0xFF,
                    bytes[2].toInt() and 0xFF,
                    bytes[3].toInt() and 0xFF
                )
            }
            if (bytes.size == 16) {
                fun octet(index: Int): Int = bytes[index].toInt() and 0xFF
                val b0 = octet(0)
                val b1 = octet(1)
                if ((b0 and 0xFE) == 0xFC) return true // ULA fc00::/7
                if (b0 == 0xFE && (b1 and 0xC0) == 0x80) return true // Link-local fe80::/10
                if (b0 == 0xFE && (b1 and 0xC0) == 0xC0) return true // Site-local fec0::/10
                if (b0 == 0x00 && b1 == 0x64 && octet(2) == 0xFF && octet(3) == 0x9B) {
                    val isWellKnownNat64 = (4 until 12).all { octet(it) == 0 }
                    val isLocalNat64 = octet(4) == 0x00 && octet(5) == 0x01
                    if (isWellKnownNat64 || isLocalNat64) return true
                }
                if (b0 == 0x01 && b1 == 0x00 && (2 until 8).all { octet(it) == 0 }) return true // Discard 100::/64
                if (b0 == 0x20 && b1 == 0x01 && octet(2) == 0x00 && octet(3) == 0x00) return true // Teredo 2001:0000::/32
                if (b0 == 0x20 && b1 == 0x01 && octet(2) == 0x00 && octet(3) == 0x02 && octet(4) == 0x00 && octet(5) == 0x00) return true // Benchmarking 2001:0002::/48
                if (b0 == 0x20 && b1 == 0x01 && octet(2) == 0x0D && octet(3) == 0xB8) return true // Documentation 2001:0db8::/32
                if (b0 == 0x20 && b1 == 0x02) return true // 6to4 2002::/16
                val first10Zero = (0 until 10).all { octet(it) == 0 }
                val isCompat = first10Zero && octet(10) == 0 && octet(11) == 0
                val isMapped = first10Zero && octet(10) == 0xFF && octet(11) == 0xFF
                if (isCompat || isMapped) {
                    return isPrivateIpv4Bytes(octet(12), octet(13), octet(14), octet(15))
                }
            }
            return false
        }
        val parts = host.split('.')
        val numericPartRegex = Regex("^(0[xX][0-9a-fA-F]+|[0-9]+)$")
        if (parts.isNotEmpty() && parts.all { numericPartRegex.matches(it) }) {
            if (parts.size != 4) return true
            if (parts.any { it.startsWith("0x", ignoreCase = true) || (it.length > 1 && it.startsWith("0")) }) {
                return true
            }
            val a = parts[0].toIntOrNull() ?: return true
            val b = parts[1].toIntOrNull() ?: return true
            val c = parts[2].toIntOrNull() ?: return true
            val d = parts[3].toIntOrNull() ?: return true
            return isPrivateIpv4Bytes(a, b, c, d)
        }
        if (!host.contains('.')) return true
        return false
    }

    fun isSafeEnvVarName(rawName: String): Boolean {
        val clean = rawName.trim()
        if (clean.isEmpty() || clean == "NONE") return true
        if (
            clean.startsWith("sk-") ||
            clean.startsWith("AIza") ||
            clean.startsWith("ghp_") ||
            clean.length > 64
        ) {
            return false
        }
        return Regex("^[A-Z][A-Z0-9_]{1,63}$").matches(clean)
    }

    fun buildCustomPlatformSpec(
        labelRaw: String,
        protocolRaw: String,
        baseUrlRaw: String,
        apiKeyEnvVarRaw: String,
        defaultModelIdRaw: String,
        supportsToolCalls: Boolean = true,
        supportsStructuredOutput: Boolean = true,
        contextWindow: Int = 128_000
    ): Pair<CustomCloudPlatformSpec?, String?> {
        val label = sanitizePlainText(labelRaw, 64, false)
        val baseUrl = baseUrlRaw.trim().trimEnd('/')
        val apiKeyEnvVar = apiKeyEnvVarRaw.trim().ifBlank { "NONE" }
        val defaultModelId = sanitizePlainText(defaultModelIdRaw, 96, false)
        val protocol = when (protocolRaw) {
            "anthropic_messages", "google_gemini" -> protocolRaw
            else -> "openai_compatible"
        }

        if (label.isBlank()) return null to "Platform display name is required."
        if (!isSafeServerBaseUrl(baseUrl)) {
            return null to "Base URL must be https:// (public host) or http://localhost / 127.0.0.1 / 10.0.2.2."
        }
        if (!isSafeEnvVarName(apiKeyEnvVar)) {
            return null to "Provide only a server environment variable name (e.g. QWEN_API_KEY or NONE), never a raw API key."
        }
        if (defaultModelId.isBlank()) return null to "Initial model ID is required."

        val slug = label.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(28)
            .ifBlank { "platform" }
        val id = "custom_${slug}_${kotlin.math.abs(baseUrl.length * 31 + label.length)}"
        val ctx = contextWindow.coerceIn(2048, 4_000_000)

        return CustomCloudPlatformSpec(
            id = id,
            label = label,
            protocol = protocol,
            baseUrl = baseUrl,
            apiKeyEnvVar = apiKeyEnvVar,
            defaultModelId = defaultModelId,
            supportsToolCalls = supportsToolCalls,
            supportsStructuredOutput = supportsStructuredOutput,
            contextWindow = ctx
        ) to null
    }

    fun mergeCatalogWithCustomRegistry(
        baseCatalog: CloudProvidersCatalog,
        customPlatforms: List<CustomCloudPlatformSpec>,
        customModels: List<CustomCloudModelEntry>
    ): CloudProvidersCatalog {
        val map = LinkedHashMap<String, CloudProviderSpec>()
        baseCatalog.providers.forEach { p ->
            map[p.id] = p.copy(models = p.models.toList())
        }
        customPlatforms.forEach { cp ->
            val parsedUri = runCatching { URI(cp.baseUrl.trim()) }.getOrNull()
            val parsedHost = parsedUri?.host?.lowercase(Locale.ROOT)
            val isLoopbackHttp = parsedUri?.scheme?.equals("http", ignoreCase = true) == true &&
                parsedUri.userInfo == null &&
                (parsedHost == "localhost" || parsedHost == "127.0.0.1" || parsedHost == "10.0.2.2" || parsedHost == "::1" || parsedHost == "[::1]")
            val isLocal = isLoopbackHttp || cp.apiKeyEnvVar == "NONE"
            map[cp.id] = CloudProviderSpec(
                id = cp.id,
                label = cp.label,
                protocol = cp.protocol,
                baseUrl = cp.baseUrl,
                apiKeyEnvVar = cp.apiKeyEnvVar,
                authModes = if (isLocal) {
                    listOf("local_no_auth", "self_hosted_bridge")
                } else {
                    listOf("server_env_key", "self_hosted_bridge", "add_api_later")
                },
                noApiKeyHint = if (isLocal) {
                    "No API key required (local server or self-hosted account bridge)."
                } else {
                    "Add ${cp.apiKeyEnvVar} later in host server secrets, or switch to a local NONE bridge."
                },
                accountLabel = if (cp.apiKeyEnvVar.isNotBlank() && cp.apiKeyEnvVar != "NONE") {
                    "Server secret ref (${cp.apiKeyEnvVar})"
                } else {
                    "Local / Account Bridge (No Key)"
                },
                configured = true,
                status = "ready",
                statusDetail = if (isLocal) {
                    "Custom ${cp.protocol} host ready (${cp.baseUrl})"
                } else {
                    "Custom ${cp.protocol} host proxied via server env ${cp.apiKeyEnvVar}"
                },
                isCustom = true,
                models = listOf(
                    CloudModelSpec(
                        id = cp.defaultModelId,
                        providerId = cp.id,
                        label = cp.defaultModelId,
                        supportsToolCalls = cp.supportsToolCalls,
                        supportsStructuredOutput = cp.supportsStructuredOutput,
                        contextWindow = cp.contextWindow,
                        costHint = if (cp.supportsToolCalls) "Native tool calls" else "Polyglot tool harness",
                        available = true,
                        isCustom = true
                    )
                )
            )
        }
        customModels.forEach { cm ->
            val target = map[cm.providerId] ?: return@forEach
            if (target.models.any { it.id == cm.id }) return@forEach
            map[cm.providerId] = target.copy(
                models = target.models + CloudModelSpec(
                    id = cm.id,
                    providerId = cm.providerId,
                    label = cm.label.ifBlank { cm.id },
                    supportsToolCalls = cm.supportsToolCalls,
                    supportsStructuredOutput = cm.supportsStructuredOutput,
                    contextWindow = cm.contextWindow.coerceAtLeast(2048),
                    costHint = cm.costHint.ifBlank {
                        if (cm.supportsToolCalls) "User-added model" else "Legacy · Polyglot harness"
                    },
                    available = target.configured,
                    isCustom = true
                )
            )
        }
        return baseCatalog.copy(
            supportsGoogleAccountIdentity = true,
            supportsLocalNoKeyEndpoints = true,
            supportsSelfHostedAccountBridge = true,
            supportsAddApiLater = true,
            providers = map.values.toList()
        )
    }

    fun getPlatformAuthGuidance(provider: CloudProviderSpec): String {
        if (provider.noApiKeyHint.isNotBlank()) return provider.noApiKeyHint
        val envRef = provider.apiKeyEnvVar.trim()
        return if (envRef.isBlank() || envRef == "NONE") {
            "Zero API key required. Connect your local Ollama / Account OAuth CLI bridge directly."
        } else {
            "No key needed now. Add $envRef later on server, or register a local Account / OAuth CLI bridge with NONE."
        }
    }

    fun redactSensitiveText(input: String, customRedactions: List<String> = emptyList()): RedactionResult {
        var text = input
        var count = 0
        secretPatterns.forEach { rx ->
            text = rx.replace(text) {
                count += 1
                "[REDACTED]"
            }
        }
        customRedactions
            .map { it.trim() }
            .filter { it.length >= 2 }
            .sortedByDescending { it.length }
            .forEach { term ->
                val escaped = Regex(Regex.escape(term), RegexOption.IGNORE_CASE)
                text = escaped.replace(text) {
                    count += 1
                    "[REDACTED]"
                }
            }
        return RedactionResult(redactedText = text, count = count)
    }

    fun sanitizePlainText(input: String, maxLen: Int, preserveNewlines: Boolean = true): String {
        val cleaned = input.replace("\u0000", "").let {
            if (preserveNewlines) it.replace("\r\n", "\n") else it.replace(Regex("[\\r\\n]+"), " ")
        }.trim()
        return if (cleaned.length <= maxLen) cleaned else cleaned.substring(0, maxLen)
    }

    fun buildPreflightContextDiff(
        state: AppState,
        policy: CloudContextSharePolicy
    ): PreflightContextBundle {
        val excluded = policy.excludedItemIds.toSet()
        val entries = mutableListOf<PreflightContextEntry>()
        val outgoingChunks = mutableListOf<String>()
        var totalRedacted = 0

        fun appendSection(id: String, sectionTitle: String, enabled: Boolean, rawText: String, summary: String) {
            if (!enabled) {
                entries += PreflightContextEntry(
                    id = id,
                    section = sectionTitle,
                    status = "user_removed",
                    summary = "Excluded by context toggle"
                )
                return
            }
            if (id in excluded) {
                entries += PreflightContextEntry(
                    id = id,
                    section = sectionTitle,
                    status = "user_removed",
                    summary = "Removed by user in pre-flight inspector"
                )
                return
            }
            val redacted = redactSensitiveText(rawText, policy.customRedactions)
            totalRedacted += redacted.count
            outgoingChunks += "[$sectionTitle]\n${redacted.redactedText}"
            entries += PreflightContextEntry(
                id = id,
                section = sectionTitle,
                status = if (redacted.count > 0) "redacted" else "included",
                summary = if (redacted.count > 0) "$summary (${redacted.count} redacted)" else summary,
                outgoingPreview = redacted.redactedText,
                redactedMatches = redacted.count
            )
        }

        val todayStr = DateTimeUtils.todayStr()
        val todayXp = state.ev.filter { it.d == todayStr }.sumOf { it.x }
        val todaySummary = "Date: $todayStr | XP Today: $todayXp | Coins: ${state.coins} | Daily-3 Streak: ${state.dailyThreeStreak.cur} | MVD Mode: ${if (state.lowEnergyMode) "Active" else "Off"}"
        appendSection("today_summary", "Today Aggregate Summary (No Notes)", policy.includeTodaySummary, todaySummary, "Aggregate stats only")

        val activeGoals = (state.connectedGoals ?: emptyList()).filter { it.status != "completed" && it.status != "archived" }.take(8)
        val activeRoadmaps = state.roadmapGoals.filter { it.status != "completed" && it.status != "archived" }.take(6)
        val goalsText = buildString {
            activeGoals.forEach { g -> appendLine("- Goal [${g.id}]: ${g.title} (${g.priority}, target=${g.targetDate ?: "none"})") }
            activeRoadmaps.forEach { r -> appendLine("- Roadmap [${r.id}]: ${r.title} (target=${r.targetCompletionDate ?: "none"})") }
        }.ifBlank { "No active goals or roadmap items." }.trim()
        appendSection("goals_roadmap", "Active Goals & Roadmap Titles", policy.includeGoalsAndRoadmap, goalsText, "${activeGoals.size} goals, ${activeRoadmaps.size} roadmap goals")

        val habitsText = buildString {
            val activeNodes = state.nodes.filter { it.isArchived != true }.take(12)
            activeNodes.forEach { n ->
                appendLine("- [Skill/Habit id=${n.id}] ${n.n} (${n.nature}, importance=${n.importance})")
            }
        }.ifBlank { "No active skills or habits recorded yet." }.trim()
        appendSection("habits_skills", "Active Habits & Skills", policy.includeHabitsAndSkills, habitsText, "${state.nodes.count { it.isArchived != true }} active skills/habits")

        val blocks = (state.connectedTimeBlocks ?: emptyList()).takeLast(8)
        val blocksText = if (blocks.isEmpty()) "No recent time blocks scheduled." else blocks.joinToString("\n") { b ->
            "- Block: ${b.title} (${b.date} ${b.startTime}-${b.endTime}, ${b.outcome})"
        }
        appendSection("time_blocks", "Recent Time Blocks Overview", policy.includeTimeBlocks, blocksText, "${blocks.size} time blocks")

        ALWAYS_EXCLUDED_CONTEXT_ITEMS.forEach { item ->
            entries += PreflightContextEntry(
                id = "locked_${item.lowercase().replace(Regex("[^a-z0-9]+"), "_")}",
                section = item,
                status = "excluded_by_default",
                summary = "Always blocked from cloud AI context"
            )
        }

        val outgoing = outgoingChunks.joinToString("\n\n")
        return PreflightContextBundle(
            outgoingText = outgoing,
            byteSize = outgoing.toByteArray(StandardCharsets.UTF_8).size,
            entries = entries,
            excludedDefaults = ALWAYS_EXCLUDED_CONTEXT_ITEMS,
            totalRedactedCount = totalRedacted
        )
    }

    fun switchCloudChatTarget(
        session: CloudAiHubSessionState,
        nextProviderId: String,
        nextModelId: String,
        nextModelLabel: String,
        finishFirstIfBusy: Boolean = true,
        nowMs: Long = System.currentTimeMillis()
    ): SwitchModelOutcome {
        if (session.selectedProviderId == nextProviderId && session.selectedModelId == nextModelId) {
            return SwitchModelOutcome(switched = false, cancelledInFlight = false, blockedReason = null, session = session)
        }
        val wasBusy = !session.inFlightRequestId.isNullOrBlank()
        if (wasBusy && finishFirstIfBusy) {
            return SwitchModelOutcome(
                switched = false,
                cancelledInFlight = false,
                blockedReason = "An active AI request is currently running. Wait for it to finish or cancel & switch.",
                session = session
            )
        }

        val addedNotices = mutableListOf<CloudChatMessage>()
        if (wasBusy) {
            addedNotices += CloudChatMessage(
                id = DateTimeUtils.nextUniqueId("msg_sys_cancel", nowMs),
                role = "system",
                text = "Cancelled in-flight request cleanly before switching model.",
                timestamp = nowMs
            )
        }
        addedNotices += CloudChatMessage(
            id = "msg_sys_switch_${nowMs + 1}",
            role = "system",
            text = "Switched active model to $nextModelLabel ($nextProviderId). Visible conversation, approved context, drafts, and tool proposals remain intact. Hidden provider reasoning tokens are not transferred across providers.",
            timestamp = nowMs + 1
        )

        return SwitchModelOutcome(
            switched = true,
            cancelledInFlight = wasBusy,
            blockedReason = null,
            session = session.copy(
                selectedProviderId = nextProviderId,
                selectedModelId = nextModelId,
                inFlightRequestId = null,
                messages = session.messages + addedNotices
            )
        )
    }

    fun isValidYmdDate(raw: String): Boolean {
        return runCatching { LocalDate.parse(raw.trim()) }.isSuccess
    }

    fun isValidHmTime(raw: String): Boolean {
        val m = Regex("^(\\d{2}):(\\d{2})$").matchEntire(raw.trim()) ?: return false
        val h = m.groupValues[1].toIntOrNull() ?: return false
        val min = m.groupValues[2].toIntOrNull() ?: return false
        return h in 0..23 && min in 0..59
    }

    fun isValidIanaTimezone(raw: String): Boolean {
        val clean = raw.trim()
        if (clean.isBlank()) return false
        return runCatching { ZoneId.of(clean) }.isSuccess
    }

    fun zonedDateTimeToEpochMs(dateYmd: String, timeHm: String, timezone: String): Long {
        return runCatching {
            val d = DateTimeUtils.parseDateISO(dateYmd.trim())
            val t = LocalTime.parse(timeHm.trim())
            val zone = ZoneId.of(timezone.trim())
            ZonedDateTime.of(d, t, zone).toInstant().toEpochMilli()
        }.getOrDefault(0L)
    }

    fun validateGoalAdjustmentArgs(
        targetKindRaw: String,
        operationRaw: String,
        titleRaw: String,
        targetId: String? = null,
        parentGoalId: String? = null,
        targetDate: String? = null,
        descriptionRaw: String = "",
        priorityRaw: String = "medium",
        statusRaw: String = "active",
        rationaleRaw: String = "Proposed in Cloud AI Hub",
        state: AppState
    ): Triple<Boolean, List<String>, GoalAdjustmentPreview> {
        val errors = mutableListOf<String>()
        val targetKind = when (targetKindRaw.trim()) {
            "goal", "roadmap_goal", "roadmap_step" -> targetKindRaw.trim()
            else -> {
                errors += "Unsupported targetKind '$targetKindRaw'. Use goal, roadmap_goal, or roadmap_step."
                "goal"
            }
        }
        val operation = when (operationRaw.trim()) {
            "add", "update" -> operationRaw.trim()
            else -> {
                errors += "Unsupported operation '$operationRaw'. Use add or update."
                "add"
            }
        }
        val title = sanitizePlainText(titleRaw, 140, preserveNewlines = false)
        if (title.isBlank()) {
            errors += "Goal or step title must not be empty."
        }
        var beforeTitle: String? = null
        if (operation == "update") {
            if (targetId.isNullOrBlank()) {
                errors += "targetId is required when updating an existing goal or step."
            } else {
                beforeTitle = when (targetKind) {
                    "goal" -> state.connectedGoals?.firstOrNull { it.id == targetId }?.title
                    "roadmap_goal" -> state.roadmapGoals.firstOrNull { it.id == targetId }?.title
                    else -> state.roadmapSteps.firstOrNull { it.id == targetId }?.title
                }
                if (beforeTitle == null) {
                    errors += "Target '$targetId' was not found for $targetKind."
                }
            }
        }
        if (operation == "add" && targetKind == "roadmap_step") {
            val parent = if (!parentGoalId.isNullOrBlank()) {
                state.roadmapGoals.firstOrNull { it.id == parentGoalId }
            } else {
                state.roadmapGoals.firstOrNull()
            }
            if (parent == null) {
                errors += "Cannot add a roadmap step without an existing parent roadmap goal."
            }
        }
        val cleanDate = targetDate?.trim()?.ifBlank { null }
        if (cleanDate != null && !isValidYmdDate(cleanDate)) {
            errors += "Invalid targetDate '$cleanDate'. Expected YYYY-MM-DD."
        }

        val preview = GoalAdjustmentPreview(
            targetKind = targetKind,
            operation = operation,
            targetId = targetId?.trim()?.ifBlank { null },
            parentGoalId = parentGoalId?.trim()?.ifBlank { null },
            beforeTitle = beforeTitle,
            afterTitle = title.ifBlank { "(untitled)" },
            description = sanitizePlainText(descriptionRaw, 500, preserveNewlines = true),
            priority = sanitizePlainText(priorityRaw, 24, false).lowercase().ifBlank { "medium" },
            status = sanitizePlainText(statusRaw, 24, false).lowercase().ifBlank { "active" },
            targetDate = cleanDate,
            rationale = sanitizePlainText(rationaleRaw, 280, false)
        )
        return Triple(errors.isEmpty(), errors, preview)
    }

    data class GoalApplyResult(
        val ok: Boolean,
        val error: String? = null,
        val undoSnapshot: GoalRoadmapUndoSnapshot? = null,
        val nextState: AppState? = null
    )

    fun applyGoalAdjustmentProposal(
        preview: GoalAdjustmentPreview,
        state: AppState,
        nowMs: Long = System.currentTimeMillis()
    ): GoalApplyResult {
        val undoSnapshot = GoalRoadmapUndoSnapshot(
            id = DateTimeUtils.nextUniqueId("undo_ai", nowMs),
            createdAt = nowMs,
            label = "${if (preview.operation == "add") "Added" else "Updated"} ${preview.targetKind.replace('_', ' ')}: ${preview.afterTitle}",
            connectedGoals = state.connectedGoals,
            roadmapGoals = state.roadmapGoals,
            roadmapSteps = state.roadmapSteps
        )

        val nextState = when (preview.targetKind) {
            "goal" -> {
                if (preview.operation == "add") {
                    val created = ConnectedGoal(
                        id = DateTimeUtils.nextUniqueId("cg_ai", nowMs),
                        title = preview.afterTitle,
                        description = preview.description.ifBlank { preview.rationale },
                        priority = preview.priority,
                        status = preview.status,
                        targetDate = preview.targetDate,
                        tags = listOf("ai-reviewed"),
                        notes = "Approved in Cloud AI Hub",
                        createdAt = nowMs,
                        updatedAt = nowMs
                    )
                    val existing = state.connectedGoals ?: emptyList()
                    state.copy(connectedGoals = listOf(created) + existing)
                } else {
                    val existing = state.connectedGoals ?: emptyList()
                    state.copy(
                        connectedGoals = existing.map { g ->
                            if (g.id == preview.targetId) {
                                g.copy(
                                    title = preview.afterTitle,
                                    description = preview.description.ifBlank { g.description },
                                    priority = preview.priority,
                                    status = preview.status,
                                    targetDate = preview.targetDate ?: g.targetDate,
                                    updatedAt = nowMs
                                )
                            } else g
                        }
                    )
                }
            }
            "roadmap_goal" -> {
                if (preview.operation == "add") {
                    val created = RoadmapGoal(
                        id = DateTimeUtils.nextUniqueId("rg_ai", nowMs),
                        title = preview.afterTitle,
                        description = preview.description.ifBlank { preview.rationale },
                        targetCompletionDate = preview.targetDate,
                        priority = preview.priority,
                        status = preview.status,
                        createdAt = nowMs,
                        updatedAt = nowMs
                    )
                    state.copy(roadmapGoals = listOf(created) + state.roadmapGoals)
                } else {
                    state.copy(
                        roadmapGoals = state.roadmapGoals.map { g ->
                            if (g.id == preview.targetId) {
                                g.copy(
                                    title = preview.afterTitle,
                                    description = preview.description.ifBlank { g.description },
                                    priority = preview.priority,
                                    status = preview.status,
                                    targetCompletionDate = preview.targetDate ?: g.targetCompletionDate,
                                    updatedAt = nowMs
                                )
                            } else g
                        }
                    )
                }
            }
            else -> {
                val resolvedParent = preview.parentGoalId ?: state.roadmapGoals.firstOrNull()?.id.orEmpty()
                if (resolvedParent.isBlank() && preview.operation == "add") {
                    return GoalApplyResult(ok = false, error = "Parent roadmap goal required.")
                }
                if (preview.operation == "add") {
                    val created = RoadmapStep(
                        id = DateTimeUtils.nextUniqueId("rs_ai", nowMs),
                        goalId = resolvedParent,
                        title = preview.afterTitle,
                        description = preview.description.ifBlank { null },
                        plannedDate = preview.targetDate,
                        order = state.roadmapSteps.count { it.goalId == resolvedParent },
                        createdAt = nowMs,
                        updatedAt = nowMs
                    )
                    state.copy(roadmapSteps = state.roadmapSteps + created)
                } else {
                    state.copy(
                        roadmapSteps = state.roadmapSteps.map { s ->
                            if (s.id == preview.targetId) {
                                s.copy(
                                    title = preview.afterTitle,
                                    description = preview.description.ifBlank { s.description },
                                    plannedDate = preview.targetDate ?: s.plannedDate,
                                    updatedAt = nowMs
                                )
                            } else s
                        }
                    )
                }
            }
        }
        return GoalApplyResult(ok = true, undoSnapshot = undoSnapshot, nextState = nextState)
    }

    fun undoLastGoalRoadmapChange(
        session: CloudAiHubSessionState,
        state: AppState
    ): Triple<Boolean, CloudAiHubSessionState, AppState> {
        val snap = session.undoStack.lastOrNull() ?: return Triple(false, session, state)
        val restoredState = state.copy(
            connectedGoals = snap.connectedGoals,
            roadmapGoals = snap.roadmapGoals,
            roadmapSteps = snap.roadmapSteps
        )
        val nextProposals = session.proposals.map { prop ->
            if (prop.undoSnapshotId == snap.id) {
                prop.copy(status = "undone", resultMessage = "Reverted (${snap.label})")
            } else prop
        }
        val nextSession = session.copy(
            undoStack = session.undoStack.dropLast(1),
            proposals = nextProposals
        )
        return Triple(true, nextSession, restoredState)
    }

    fun validateReminderScheduleArgs(
        titleRaw: String,
        dateYmdRaw: String,
        timeHmRaw: String,
        timezoneRaw: String = ZoneId.systemDefault().id,
        deliveryModeRaw: String = "normal",
        notesRaw: String = ""
    ): Triple<Boolean, List<String>, ReminderSchedulePreview> {
        val errors = mutableListOf<String>()
        val title = sanitizePlainText(titleRaw, 120, false)
        val dateYmd = dateYmdRaw.trim()
        val timeHm = timeHmRaw.trim()
        val tz = timezoneRaw.trim().ifBlank { ZoneId.systemDefault().id }
        val mode = if (deliveryModeRaw.trim() == "hard") "hard" else "normal"
        val notes = sanitizePlainText(notesRaw, 240, false)

        if (title.isBlank()) errors += "Reminder title is required."
        if (!isValidYmdDate(dateYmd)) errors += "Invalid date '$dateYmd'. Must be YYYY-MM-DD."
        if (!isValidHmTime(timeHm)) errors += "Invalid time '$timeHm'. Must be 24-hour HH:mm."
        if (!isValidIanaTimezone(tz)) errors += "Invalid IANA timezone '$tz'."

        var epochMs = 0L
        var iso = ""
        if (errors.isEmpty()) {
            epochMs = zonedDateTimeToEpochMs(dateYmd, timeHm, tz)
            iso = Instant.ofEpochMilli(epochMs).toString()
        }

        val preview = ReminderSchedulePreview(
            title = title.ifBlank { "(untitled reminder)" },
            dateYmd = dateYmd,
            timeHm = timeHm,
            timezone = tz,
            scheduledTimeMs = epochMs,
            scheduledIso = iso,
            deliveryMode = mode,
            notes = notes
        )
        return Triple(errors.isEmpty(), errors, preview)
    }

    fun buildMultiDayAlarmFromProposal(
        preview: ReminderSchedulePreview,
        nowMs: Long = System.currentTimeMillis()
    ): MultiDayAlarm {
        val message = buildString {
            if (preview.notes.isNotBlank()) {
                append(preview.notes)
                append(" · ")
            }
            append("${preview.dateYmd} ${preview.timeHm} (${preview.timezone})")
        }
        return MultiDayAlarm(
            id = DateTimeUtils.nextUniqueId("mda_ai", nowMs),
            label = preview.title,
            times = listOf(preview.timeHm),
            intervalDays = 1,
            startDate = preview.dateYmd,
            targetDate = preview.dateYmd,
            enabled = true,
            soundChime = true,
            vibrate = true,
            customMessage = message,
            category = "general",
            deliveryMode = preview.deliveryMode,
            snoozeDurationMinutes = 10
        )
    }

    fun buildSelectionLineDiff(original: String, rewritten: String): List<JournalSelectionDiffLine> {
        val oldLines = original.split(Regex("\\r?\\n"))
        val newLines = rewritten.split(Regex("\\r?\\n"))
        val out = mutableListOf<JournalSelectionDiffLine>()
        val max = maxOf(oldLines.size, newLines.size)
        for (i in 0 until max) {
            val prev = oldLines.getOrNull(i)
            val next = newLines.getOrNull(i)
            if (prev != null && prev == next) {
                out += JournalSelectionDiffLine("same", prev)
            } else {
                if (prev != null) out += JournalSelectionDiffLine("removed", prev)
                if (next != null) out += JournalSelectionDiffLine("added", next)
            }
        }
        return out
    }

    fun validateJournalSelectionRewrite(
        entryId: String?,
        fullBody: String,
        selectionStart: Int,
        selectionEnd: Int,
        rewrittenSelection: String,
        rationale: String = "Selected excerpt clarification",
        providerLabel: String = "Cloud AI Hub"
    ): Triple<Boolean, List<String>, JournalRewritePreview> {
        val errors = mutableListOf<String>()
        val safeStart = selectionStart.coerceIn(0, fullBody.length)
        val safeEnd = selectionEnd.coerceIn(safeStart, fullBody.length)
        val originalSel = fullBody.substring(safeStart, safeEnd)
        if (originalSel.isBlank()) {
            errors += "Highlight a non-empty portion of your journal text first."
        }
        val cleanRewritten = rewrittenSelection.trim()
        if (cleanRewritten.isBlank()) {
            errors += "Provider returned an empty rewrite proposal."
        }
        val merged = fullBody.substring(0, safeStart) + cleanRewritten + fullBody.substring(safeEnd)
        val preview = JournalRewritePreview(
            entryId = entryId,
            selectionStart = safeStart,
            selectionEnd = safeEnd,
            originalSelection = originalSel,
            rewrittenSelection = cleanRewritten,
            mergedFullBody = merged,
            diffLines = buildSelectionLineDiff(originalSel, cleanRewritten),
            rationale = sanitizePlainText(rationale, 240, false),
            providerLabel = sanitizePlainText(providerLabel, 64, false)
        )
        return Triple(errors.isEmpty(), errors, preview)
    }

    fun buildAndValidatePluginDraft(
        pluginIdRaw: String,
        displayNameRaw: String,
        descriptionRaw: String,
        tier: Int = 1,
        targetSlotRaw: String = "approved.plugin.detail",
        nodesArray: JsonArray,
        requestedCapabilities: List<String> = emptyList(),
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): Triple<Boolean, List<String>, Pair<PluginDraftPreview?, AiDraftValidationPreview?>> {
        val errors = mutableListOf<String>()
        val pluginId = sanitizePlainText(pluginIdRaw, 80, false).lowercase().replace(Regex("[^a-z0-9.-]"), "")
        val displayName = sanitizePlainText(displayNameRaw, 64, false)
        val description = sanitizePlainText(descriptionRaw, 280, false)
        val normalizedTier = if (tier >= 2) 2 else 1

        requestedCapabilities.forEach { cap ->
            if (cap in DENIED_PLUGIN_CAPABILITIES || CapabilityRegistry.isExplicitlyDenied(cap) || cap !in ALLOWED_PLUGIN_CAPABILITIES) {
                errors += "Denied or disallowed capability '$cap' is forbidden in Cairn plugins."
            }
        }
        if (!Regex("^[a-z][a-z0-9-]*(\\.[a-z0-9-]+)+$").matches(pluginId)) {
            errors += "Invalid reverse-domain pluginId '$pluginId'."
        }
        if (displayName.isBlank()) errors += "displayName is required."
        if (description.isBlank()) errors += "description is required."
        if (nodesArray.isEmpty()) errors += "At least one declarative block node is required."

        val resolvedPluginId = pluginId.ifBlank { "org.cairn.draft" }
        val resolvedDisplayName = displayName.ifBlank { "Draft Plugin" }
        val resolvedDescription = description.ifBlank { "Declarative offline block" }
        val resolvedSlot = PluginSlotId.fromId(targetSlotRaw)?.id ?: PluginSlotId.APPROVED_PLUGIN_DETAIL.id

        val derivedCaps = linkedSetOf(
            PluginCapability.PLUGIN_METADATA.id,
            PluginCapability.PLUGIN_THEME_TOKENS.id,
            PluginCapability.PLUGIN_LOCAL_COMPUTATION.id
        )
        val normalizedNodes = mutableListOf<PluginNodeDef>()
        val collectionsMap = linkedMapOf<String, PluginCollectionDef>()

        nodesArray.forEachIndexed { idx, el ->
            val obj = el as? JsonObject
            val rawType = (obj?.get("type") as? JsonPrimitive)?.contentOrNull ?: "card"
            val mappedType = PluginNodeType.fromId(rawType) ?: when (rawType) {
                "stat" -> PluginNodeType.CARD
                "checklist" -> PluginNodeType.RECORD_LIST
                "note" -> PluginNodeType.FORM
                else -> PluginNodeType.CARD
            }
            val nType = mappedType.id
            mappedType.requiredCapabilityDefault?.let { derivedCaps += it }

            val nId = ((obj?.get("nodeId") as? JsonPrimitive)?.contentOrNull ?: "node_${idx + 1}")
                .lowercase()
                .replace(Regex("[^a-z0-9_-]"), "_")
                .ifBlank { "node_${idx + 1}" }
            val nTitle = sanitizePlainText((obj?.get("title") as? JsonPrimitive)?.contentOrNull ?: "Block ${idx + 1}", 96, false)
                .ifBlank { "Block ${idx + 1}" }
            val nBody = sanitizePlainText((obj?.get("body") as? JsonPrimitive)?.contentOrNull ?: "", 1200, true)
            val nEmpty = sanitizePlainText(
                (obj?.get("emptyStateMessage") as? JsonPrimitive)?.contentOrNull ?: "No entries recorded yet.",
                160,
                false
            ).ifBlank { "No entries recorded yet." }
            val nDuration = ((obj?.get("durationMinutes") as? JsonPrimitive)?.contentOrNull?.toIntOrNull()
                ?: (obj?.get("timerMinutes") as? JsonPrimitive)?.contentOrNull?.toIntOrNull()
                ?: 5).coerceIn(1, 30)
            val nCollection = (obj?.get("recordCollection") as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                ?: if (nType == "form" || nType == "record_list" || nType == "state_write" || nType == "delete_record") "entries" else null
            if (nCollection != null && !collectionsMap.containsKey(nCollection)) {
                collectionsMap[nCollection] = PluginCollectionDef(
                    collectionId = nCollection,
                    title = "Local Entries"
                )
            }
            val nFields = (obj?.get("fields") as? JsonArray)?.mapIndexedNotNull { fIdx, fel ->
                val fObj = fel as? JsonObject ?: return@mapIndexedNotNull null
                PluginFieldDef(
                    fieldId = sanitizePlainText((fObj["fieldId"] as? JsonPrimitive)?.contentOrNull ?: "field_${fIdx + 1}", 40, false),
                    label = sanitizePlainText((fObj["label"] as? JsonPrimitive)?.contentOrNull ?: "Field ${fIdx + 1}", 64, false),
                    targetVariable = sanitizePlainText((fObj["targetVariable"] as? JsonPrimitive)?.contentOrNull ?: "var_${fIdx + 1}", 40, false),
                    valueType = (fObj["valueType"] as? JsonPrimitive)?.contentOrNull ?: "text"
                )
            } ?: emptyList()

            normalizedNodes += PluginNodeDef(
                nodeId = nId,
                type = nType,
                title = nTitle,
                body = nBody,
                orderIndex = idx,
                themeToken = if (idx == 0 && nType == "card") "primary" else "surface",
                actionLabel = if (nType == "form" || nType == "timer_countdown" || nType == "confirmation") "Save" else "",
                capabilityRequired = mappedType.requiredCapabilityDefault ?: PluginCapability.PLUGIN_METADATA.id,
                recordCollection = nCollection,
                requiresConfirmation = nType == "delete_record" || nType == "confirmation",
                confirmationPrompt = if (nType == "delete_record" || nType == "confirmation") "Permanently remove item?" else "",
                emptyStateMessage = nEmpty,
                fields = nFields,
                accessibilityLabel = nTitle,
                minTouchTargetDp = 48,
                routeId = "main",
                timerMinutes = nDuration
            )
        }
        if (normalizedTier >= 2) {
            derivedCaps += PluginCapability.PLUGIN_STORAGE.id
        }
        requestedCapabilities.forEach { cap ->
            if (cap in ALLOWED_PLUGIN_CAPABILITIES && !CapabilityRegistry.isExplicitlyDenied(cap)) {
                derivedCaps += cap
            }
        }

        val manifest = PluginManifest(
            schemaVersion = 1,
            pluginApiVersion = hostProfile.pluginApiVersion,
            pluginId = resolvedPluginId,
            version = "1.0.0",
            versionCode = 1,
            tier = normalizedTier,
            displayName = resolvedDisplayName,
            description = resolvedDescription,
            targetSlots = listOf(resolvedSlot),
            requestedCapabilities = derivedCaps.toList(),
            storage = PluginStorageSpec(namespace = resolvedPluginId),
            entryDocument = "document.json",
            integrityFile = "SHA256SUMS.json",
            dataSchemaVersion = 1
        )

        val document = PluginDocument(
            schemaVersion = 1,
            routes = listOf(PluginScreenRouteDef(routeId = "main", title = resolvedDisplayName, description = "Primary plugin screen")),
            collections = collectionsMap.values.toList(),
            variables = emptyList(),
            nodes = normalizedNodes,
            connections = emptyList()
        )

        val envelope = AiDraftEnvelope(
            draftFormat = 1,
            contextVersion = PluginDraftImporter.currentContextVersion(hostProfile),
            files = listOf(
                AiDraftFileEntry("manifest.json", PluginPlatformJson.json.encodeToString(manifest)),
                AiDraftFileEntry("document.json", PluginPlatformJson.json.encodeToString(document))
            )
        )
        val draftJson = hubJson.encodeToString(envelope)

        if (errors.isNotEmpty()) {
            return Triple(
                false,
                errors,
                PluginDraftPreview(
                    pluginId = pluginId,
                    displayName = displayName,
                    description = description,
                    tier = normalizedTier,
                    requestedCapabilities = derivedCaps.toList(),
                    targetSlot = targetSlotRaw,
                    draftJson = draftJson,
                    conformanceSummary = "Rejected before install"
                ) to null
            )
        }

        val aiDraftPreview = PluginDraftImporter.validateDraftJson(draftJson, hostProfile)
        if (!aiDraftPreview.valid) {
            aiDraftPreview.issues.filter { it.severity == "error" }.forEach {
                errors += "${it.code}: ${it.message}"
            }
        }

        val preview = PluginDraftPreview(
            pluginId = aiDraftPreview.pluginId.ifBlank { pluginId },
            displayName = aiDraftPreview.displayName.ifBlank { displayName },
            description = description,
            tier = normalizedTier,
            requestedCapabilities = aiDraftPreview.requestedCapabilities.ifEmpty { derivedCaps.toList() },
            targetSlot = targetSlotRaw,
            draftJson = draftJson,
            conformanceSummary = if (aiDraftPreview.valid) "Validated & staged ready (${aiDraftPreview.requestedCapabilities.size} capabilities)" else "Validation blocked"
        )
        return Triple(errors.isEmpty(), errors, preview to aiDraftPreview)
    }

    fun fetchRemoteProvidersCatalog(baseUrl: String): Result<CloudProvidersCatalog> = runCatching {
        val clean = baseUrl.trim().trimEnd('/')
        if (!isSafeServerBaseUrl(clean)) {
            throw SecurityException("Gateway URL must be https:// (public host) or http://localhost / 10.0.2.2.")
        }
        val conn = (URL("$clean/api/ai/providers").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = false
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = conn.responseCode
            if (code in 300..399) {
                throw SecurityException("Gateway redirects are blocked for security (HTTP $code). Configure the final HTTPS endpoint directly.")
            }
            val rawStream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val body = DirectAiTransportClient.readStreamBounded(rawStream, DirectAiTransportClient.MAX_HTTP_RESPONSE_BYTES)
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code from AI gateway: ${redactSensitiveText(body).take(200)}")
            }
            hubJson.decodeFromString(CloudProvidersCatalog.serializer(), body)
        } catch (t: Throwable) {
            if (
                t is SecurityException &&
                t.message?.contains("Gateway URL must be") == false &&
                t.message?.contains("Gateway redirects are blocked") == false
            ) {
                throw SecurityException("Network access blocked by Android security policy or cleartext traffic restriction.", t)
            }
            throw t
        } finally {
            conn.disconnect()
        }
    }

    data class RemoteChatResponse(
        val ok: Boolean,
        val replyText: String = "",
        val proposals: List<AgentToolProposal> = emptyList(),
        val harnessTrace: HarnessTraceSummary? = null,
        val errorCode: String? = null,
        val errorMessage: String? = null,
        val retryable: Boolean = true
    )

    fun dispatchRemoteChatCompletion(
        baseUrl: String,
        providerId: String,
        modelId: String,
        mode: String,
        approvedContextText: String,
        messages: List<CloudChatMessage>,
        selectedExcerpt: String = "",
        prompt: String = "",
        state: AppState,
        activeJournalEntryId: String? = null,
        activeJournalBody: String = "",
        selectionStart: Int = 0,
        selectionEnd: Int = 0,
        supportsToolCalls: Boolean = true,
        customProviderConfig: CustomCloudPlatformSpec? = null,
        cancelled: AtomicBoolean = AtomicBoolean(false),
        timeoutMs: Int = 25000
    ): RemoteChatResponse {
        val clean = baseUrl.trim().trimEnd('/')
        if (!isSafeServerBaseUrl(clean)) {
            return RemoteChatResponse(
                ok = false,
                errorCode = "GATEWAY_UNCONFIGURED",
                errorMessage = "Configure a valid host Cairn AI server URL (or use Local Command Helper offline).",
                retryable = false
            )
        }
        if (cancelled.get()) {
            return RemoteChatResponse(ok = false, errorCode = "CANCELLED", errorMessage = "Request cancelled.", retryable = true)
        }

        val reqBody = buildJsonObject {
            put("providerId", providerId)
            put("modelId", modelId)
            put("mode", mode)
            put("approvedContextText", approvedContextText)
            put("supportsToolCalls", supportsToolCalls)
            if (customProviderConfig != null) {
                put("customProviderConfig", buildJsonObject {
                    put("id", customProviderConfig.id)
                    put("label", customProviderConfig.label)
                    put("protocol", customProviderConfig.protocol)
                    put("baseUrl", customProviderConfig.baseUrl)
                    put("apiKeyEnvVar", customProviderConfig.apiKeyEnvVar)
                })
            }
            if (selectedExcerpt.isNotBlank()) put("selectedExcerpt", selectedExcerpt)
            if (prompt.isNotBlank()) put("prompt", prompt)
            put("messages", buildJsonArray {
                messages.filter { it.role == "user" || it.role == "assistant" }.forEach { m ->
                    add(buildJsonObject {
                        put("role", m.role)
                        put("text", m.text)
                    })
                }
            })
            put("timeoutMs", timeoutMs)
        }

        val conn = (URL("$clean/api/ai/chat").openConnection() as HttpURLConnection)
        return try {
            conn.requestMethod = "POST"
            conn.instanceFollowRedirects = false
            conn.doOutput = true
            conn.connectTimeout = minOf(10_000, timeoutMs)
            conn.readTimeout = timeoutMs
            conn.setRequestProperty("Content-Type", "application/json")
            conn.outputStream.use { os ->
                os.write(reqBody.toString().toByteArray(StandardCharsets.UTF_8))
            }
            if (cancelled.get()) {
                return RemoteChatResponse(ok = false, errorCode = "CANCELLED", errorMessage = "Request cancelled.", retryable = true)
            }
            val code = conn.responseCode
            if (code in 300..399) {
                return RemoteChatResponse(
                    ok = false,
                    errorCode = "REDIRECT_BLOCKED",
                    errorMessage = "Gateway redirects are blocked for security (HTTP $code). Configure the final HTTPS endpoint directly.",
                    retryable = false
                )
            }
            val rawStream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val bodyText = DirectAiTransportClient.readStreamBounded(rawStream, DirectAiTransportClient.MAX_HTTP_RESPONSE_BYTES)
            val jsonObj = runCatching { Json.parseToJsonElement(bodyText) as? JsonObject }.getOrNull()
            if (code !in 200..299 || (jsonObj?.get("ok") as? JsonPrimitive)?.contentOrNull != "true") {
                val errCode = (jsonObj?.get("code") as? JsonPrimitive)?.contentOrNull ?: "HTTP_$code"
                val rawErrMsg = (jsonObj?.get("error") as? JsonPrimitive)?.contentOrNull ?: "Provider request failed (HTTP $code)"
                val errMsg = redactSensitiveText(rawErrMsg).take(240)
                return RemoteChatResponse(ok = false, errorCode = errCode, errorMessage = errMsg, retryable = code >= 500 || code == 429)
            }

            val replyText = (jsonObj["replyText"] as? JsonPrimitive)?.contentOrNull ?: "Completed."
            val parsedTrace = jsonObj["harnessTrace"]?.let { traceEl ->
                runCatching { hubJson.decodeFromJsonElement(HarnessTraceSummary.serializer(), traceEl) }.getOrNull()
            }
            val toolArray = (jsonObj["toolCalls"] as? JsonArray) ?: JsonArray(emptyList())
            val parsedProposals = toolArray.mapIndexedNotNull { index, el ->
                val obj = el as? JsonObject ?: return@mapIndexedNotNull null
                val name = (obj["name"] as? JsonPrimitive)?.contentOrNull ?: return@mapIndexedNotNull null
                val args = (obj["args"] as? JsonObject) ?: JsonObject(emptyMap())
                convertRemoteToolCallToProposal(
                    id = DateTimeUtils.nextUniqueId("prop_$index"),
                    toolName = name,
                    args = args,
                    state = state,
                    activeJournalEntryId = activeJournalEntryId,
                    activeJournalBody = activeJournalBody,
                    selectionStart = selectionStart,
                    selectionEnd = selectionEnd,
                    providerLabel = "$providerId · $modelId"
                )
            }

            RemoteChatResponse(
                ok = true,
                replyText = replyText,
                proposals = parsedProposals,
                harnessTrace = parsedTrace
            )
        } catch (t: Throwable) {
            val isSec = t is SecurityException || (t.message?.contains("permission", ignoreCase = true) == true)
            RemoteChatResponse(
                ok = false,
                errorCode = if (cancelled.get()) "CANCELLED" else if (isSec) "PERMISSION_BLOCKED" else "NETWORK_UNREACHABLE",
                errorMessage = if (cancelled.get()) {
                    "Request cancelled before completion."
                } else if (isSec) {
                    "Network access blocked by OS security policy or cleartext traffic restriction. Local Command Helper stays usable offline."
                } else {
                    "Network unreachable: ${t.message ?: "offline"}. Local Command Helper stays usable."
                },
                retryable = !isSec
            )
        } finally {
            conn.disconnect()
        }
    }

    private fun convertRemoteToolCallToProposal(
        id: String,
        toolName: String,
        args: JsonObject,
        state: AppState,
        activeJournalEntryId: String?,
        activeJournalBody: String,
        selectionStart: Int,
        selectionEnd: Int,
        providerLabel: String
    ): AgentToolProposal {
        val now = System.currentTimeMillis()
        fun str(key: String): String = args[key]?.let { (it as? JsonPrimitive)?.content }.orEmpty()

        return when (toolName) {
            "propose_goal_or_roadmap_adjustment" -> {
                val (valid, errs, preview) = validateGoalAdjustmentArgs(
                    targetKindRaw = str("targetKind"),
                    operationRaw = str("operation"),
                    titleRaw = str("title"),
                    targetId = str("targetId").ifBlank { null },
                    parentGoalId = str("parentGoalId").ifBlank { null },
                    targetDate = str("targetDate").ifBlank { null },
                    descriptionRaw = str("description"),
                    priorityRaw = str("priority").ifBlank { "medium" },
                    statusRaw = str("status").ifBlank { "active" },
                    rationaleRaw = str("rationale").ifBlank { "Suggested by Cloud AI Hub" },
                    state = state
                )
                AgentToolProposal(
                    id = id,
                    toolName = toolName,
                    status = if (valid) "pending_approval" else "failed",
                    createdAt = now,
                    validationErrors = errs,
                    goalPreview = preview,
                    resultMessage = errs.firstOrNull()
                )
            }
            "propose_reminder_schedule" -> {
                val (valid, errs, preview) = validateReminderScheduleArgs(
                    titleRaw = str("title"),
                    dateYmdRaw = str("dateYmd"),
                    timeHmRaw = str("timeHm"),
                    timezoneRaw = str("timezone").ifBlank { ZoneId.systemDefault().id },
                    deliveryModeRaw = str("deliveryMode").ifBlank { "normal" },
                    notesRaw = str("notes")
                )
                AgentToolProposal(
                    id = id,
                    toolName = toolName,
                    status = if (valid) "pending_approval" else "failed",
                    createdAt = now,
                    validationErrors = errs,
                    reminderPreview = preview,
                    resultMessage = errs.firstOrNull()
                )
            }
            "propose_journal_selection_rewrite" -> {
                val (valid, errs, preview) = validateJournalSelectionRewrite(
                    entryId = activeJournalEntryId,
                    fullBody = activeJournalBody,
                    selectionStart = selectionStart,
                    selectionEnd = selectionEnd,
                    rewrittenSelection = str("rewrittenSelection").ifBlank { str("rewrittenText") },
                    rationale = str("rationale").ifBlank { "Selected excerpt polish" },
                    providerLabel = providerLabel
                )
                AgentToolProposal(
                    id = id,
                    toolName = toolName,
                    status = if (valid) "pending_approval" else "failed",
                    createdAt = now,
                    validationErrors = errs,
                    journalRewritePreview = preview,
                    resultMessage = errs.firstOrNull()
                )
            }
            "propose_declarative_plugin_draft" -> {
                val nodesArr = (args["nodes"] as? JsonArray)
                    ?: runCatching {
                        val raw = str("nodesJson")
                        if (raw.isNotBlank()) Json.parseToJsonElement(raw) as? JsonArray else null
                    }.getOrNull()
                    ?: JsonArray(emptyList())
                val capsArr = (args["requestedCapabilities"] as? JsonArray)
                    ?: runCatching {
                        val raw = str("requestedCapabilitiesJson")
                        if (raw.isNotBlank()) Json.parseToJsonElement(raw) as? JsonArray else null
                    }.getOrNull()
                    ?: JsonArray(emptyList())
                val capsList = capsArr.mapNotNull { (it as? JsonPrimitive)?.content }
                val (valid, errs, pair) = buildAndValidatePluginDraft(
                    pluginIdRaw = str("pluginId"),
                    displayNameRaw = str("displayName"),
                    descriptionRaw = str("description"),
                    tier = str("tier").toIntOrNull() ?: 1,
                    targetSlotRaw = str("targetSlot").ifBlank { "approved.plugin.detail" },
                    nodesArray = nodesArr,
                    requestedCapabilities = capsList
                )
                AgentToolProposal(
                    id = id,
                    toolName = toolName,
                    status = if (valid) "pending_approval" else "failed",
                    createdAt = now,
                    validationErrors = errs,
                    pluginPreview = pair.first,
                    resultMessage = errs.firstOrNull()
                )
            }
            else -> AgentToolProposal(
                id = id,
                toolName = toolName,
                status = "failed",
                createdAt = now,
                validationErrors = listOf("Tool '$toolName' is outside Cairn's safe allowlist."),
                resultMessage = "Blocked disallowed tool call."
            )
        }
    }
}
