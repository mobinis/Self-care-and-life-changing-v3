package com.selfcarehero.nativeapp.domain.harness

import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.DirectAiProviderKind
import java.net.URI
import java.util.Locale

data class ProviderModelOption(
    val id: String,
    val label: String,
    val providerKey: String,
    val isFreeTier: Boolean = false,
    val note: String = ""
)

/**
 * Single source of truth for provider-scoped model lists in Cairn's AI Hub.
 * Ensures OpenRouter model IDs never leak into Gemini, Anthropic, OpenAI,
 * OpenAI-compatible presets (Groq/DeepSeek/Mistral/Together/Fireworks/xAI),
 * OpenCode CLI, or local Ollama model pickers or active request payloads.
 */
object ProviderModelCatalog {

    private val OPENROUTER_MODEL_IDS: Set<String> by lazy {
        OpenRouterOAuthHelper.OPENROUTER_RECOMMENDED_MODELS.map { it.first.lowercase(Locale.ROOT) }.toSet()
    }

    private val FIREWORKS_MODELS: List<ProviderModelOption> = listOf(
        ProviderModelOption(
            id = "accounts/fireworks/models/llama-v3p3-70b-instruct",
            label = "Llama 3.3 70B Instruct",
            providerKey = "fireworks",
            note = "Fireworks function calling"
        ),
        ProviderModelOption(
            id = "accounts/fireworks/models/qwen2p5-72b-instruct",
            label = "Qwen 2.5 72B Instruct",
            providerKey = "fireworks",
            note = "Fireworks open weights"
        ),
        ProviderModelOption(
            id = "accounts/fireworks/models/deepseek-v3",
            label = "DeepSeek V3",
            providerKey = "fireworks",
            note = "Fireworks fast inference"
        )
    )

    private val OPENCODE_MODELS: List<ProviderModelOption> = listOf(
        ProviderModelOption(
            id = "opencode-default",
            label = "OpenCode Host Default",
            providerKey = "opencode_server",
            isFreeTier = true,
            note = "Uses the model configured on your local opencode serve host"
        )
    )

    private val OFFLINE_MODELS: List<ProviderModelOption> = listOf(
        ProviderModelOption(
            id = "cairn-offline-v2",
            label = "Cairn On-Device Planner",
            providerKey = "offline_planner",
            isFreeTier = true,
            note = "100% offline deterministic planner"
        )
    )

    /**
     * Resolves an OpenAI-compatible BYOK preset ID strictly from the endpoint host.
     * Never misclassifies arbitrary domains or OpenRouter as another preset.
     */
    fun resolveOpenAiPresetId(baseUrl: String?): String? {
        val raw = baseUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val host = runCatching { URI(raw).host?.lowercase(Locale.ROOT)?.trimEnd('.') }.getOrNull() ?: return null
        return when (host) {
            "openrouter.ai" -> "openrouter"
            "api.groq.com" -> "groq"
            "api.deepseek.com" -> "deepseek"
            "api.mistral.ai" -> "mistral"
            "api.together.xyz" -> "together"
            "api.fireworks.ai" -> "fireworks"
            "api.x.ai" -> "xai"
            "api.openai.com" -> "openai"
            else -> null
        }
    }

    /**
     * Returns curated models strictly belonging to the given provider (and preset URL).
     * OpenRouter models are returned ONLY for [DirectAiProviderKind.OPENROUTER].
     */
    fun modelsFor(
        kind: DirectAiProviderKind,
        baseUrl: String? = null
    ): List<ProviderModelOption> {
        val catalogById = CloudAiHubEngine.defaultCatalog().providers.associateBy { it.id }

        fun fromCatalog(catalogId: String): List<ProviderModelOption> {
            return catalogById[catalogId]?.models.orEmpty().map { spec ->
                ProviderModelOption(
                    id = spec.id,
                    label = spec.label,
                    providerKey = catalogId,
                    isFreeTier = spec.label.contains("Free", ignoreCase = true) ||
                        spec.id.endsWith(":free", ignoreCase = true),
                    note = spec.costHint
                )
            }
        }

        return when (kind) {
            DirectAiProviderKind.GOOGLE_GEMINI,
            DirectAiProviderKind.CAIRN_GATEWAY -> fromCatalog("google_gemini")

            DirectAiProviderKind.OPENROUTER -> OpenRouterOAuthHelper.OPENROUTER_RECOMMENDED_MODELS.map { (id, label) ->
                ProviderModelOption(
                    id = id,
                    label = label,
                    providerKey = "openrouter",
                    isFreeTier = id.endsWith(":free", ignoreCase = true),
                    note = if (id.endsWith(":free", ignoreCase = true)) "Free OpenRouter tier" else "Paid OpenRouter credits"
                )
            }

            DirectAiProviderKind.ANTHROPIC_MESSAGES -> fromCatalog("anthropic")

            DirectAiProviderKind.OPENAI_COMPATIBLE -> when (resolveOpenAiPresetId(baseUrl)) {
                "groq" -> fromCatalog("groq")
                "deepseek" -> fromCatalog("deepseek")
                "mistral" -> fromCatalog("mistral")
                "together" -> fromCatalog("together_ai")
                "fireworks" -> FIREWORKS_MODELS
                "xai" -> fromCatalog("xai_grok")
                // OpenRouter must use DirectAiProviderKind.OPENROUTER; fall back to OpenAI list for openai/openrouter/null/custom hosts.
                else -> fromCatalog("openai")
            }

            DirectAiProviderKind.OPENCODE_SERVER -> OPENCODE_MODELS

            DirectAiProviderKind.LOCAL_OLLAMA -> fromCatalog("ollama_local")

            DirectAiProviderKind.OFFLINE_PLANNER -> OFFLINE_MODELS
        }
    }

    fun providerDisplayLabel(kind: DirectAiProviderKind, baseUrl: String? = null): String {
        if (kind == DirectAiProviderKind.OPENAI_COMPATIBLE) {
            return when (resolveOpenAiPresetId(baseUrl)) {
                "groq" -> "Groq"
                "deepseek" -> "DeepSeek"
                "mistral" -> "Mistral AI"
                "together" -> "Together AI"
                "fireworks" -> "Fireworks AI"
                "xai" -> "xAI Grok"
                "openai" -> "OpenAI"
                else -> kind.label
            }
        }
        return kind.label
    }

    fun defaultModelFor(kind: DirectAiProviderKind, baseUrl: String? = null): String {
        if (kind == DirectAiProviderKind.OPENAI_COMPATIBLE) {
            val presetId = resolveOpenAiPresetId(baseUrl)
            if (presetId != null && presetId != "openrouter") {
                OpenRouterOAuthHelper.BYOK_PRESETS.firstOrNull { it.id == presetId }?.defaultModel?.let { return it }
            }
        }
        return modelsFor(kind, baseUrl).firstOrNull()?.id ?: kind.defaultModelId
    }

    fun isKnownOpenRouterOnlyModel(modelId: String?): Boolean {
        val clean = modelId?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.isNotEmpty() } ?: return false
        return clean in OPENROUTER_MODEL_IDS || clean.endsWith(":free")
    }

    /**
     * Prevents stale OpenRouter model IDs (or blank/invalid values) from leaking
     * into non-OpenRouter providers after switching providers or presets.
     */
    fun sanitizeModelForProvider(
        modelId: String?,
        kind: DirectAiProviderKind,
        baseUrl: String? = null
    ): String {
        val clean = modelId?.trim().orEmpty()
        if (clean.isEmpty()) return defaultModelFor(kind, baseUrl)
        if (kind == DirectAiProviderKind.OFFLINE_PLANNER) return kind.defaultModelId
        if (kind != DirectAiProviderKind.OPENROUTER && isKnownOpenRouterOnlyModel(clean)) {
            return defaultModelFor(kind, baseUrl)
        }
        // Reject another provider's catalog ID when it doesn't belong to the active provider.
        val activeIds = modelsFor(kind, baseUrl).map { it.id.lowercase(Locale.ROOT) }.toSet()
        val lower = clean.lowercase(Locale.ROOT)
        if (lower in activeIds) return clean

        val belongsToDifferentProvider = DirectAiProviderKind.entries
            .filter { it != kind }
            .any { otherKind ->
                modelsFor(otherKind).any { it.id.equals(lower, ignoreCase = true) }
            }
        if (belongsToDifferentProvider) {
            return defaultModelFor(kind, baseUrl)
        }

        // Allow custom user-entered model IDs for OpenAI-compatible, OpenRouter, Ollama, and OpenCode.
        return clean
    }
}
