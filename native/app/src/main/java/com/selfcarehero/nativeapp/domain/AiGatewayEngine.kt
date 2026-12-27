package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull

@Serializable
data class AiGatewayConsentEvent(
    val id: String = "",
    val atMs: Long = 0L,
    val action: String = "",
    val detail: String = ""
)

@Serializable
data class AiGatewayConfig(
    val schemaVersion: Int = 1,
    val enabled: Boolean = false,
    val providerId: String = "google_gemini",
    val modelId: String = "gemini-2.5-flash",
    val baseUrl: String = "",
    val credential: String = "",
    val allowedTaskIds: List<String> = emptyList(),
    val grantedScopes: List<String> = emptyList(),
    val recordConsents: List<String> = emptyList(),
    val consentHistory: List<AiGatewayConsentEvent> = emptyList(),
    val offlineFallbackEnabled: Boolean = true,
    val timeoutSeconds: Int = 30
) {
    val credentialConfigured: Boolean get() = credential.isNotBlank()
}

data class AiGatewayProviderSpec(
    val id: String,
    val label: String,
    val protocol: String,
    val defaultBaseUrl: String,
    val defaultModelId: String,
    val models: List<AiGatewayModelSpec>,
    val allowsCustomModelId: Boolean = false
)

data class AiGatewayModelSpec(
    val id: String,
    val label: String,
    val freeTier: Boolean
)

data class AiGatewayTaskSpec(
    val id: String,
    val label: String,
    val description: String,
    val allowedScopes: Set<String>,
    val nonClinicalNotice: Boolean,
    val requiresExplicitRecordConsent: Boolean,
    val requiresSources: Boolean,
    val schemaHint: String,
    val actionKind: String
)

data class AiGatewayScopeSpec(
    val id: String,
    val label: String,
    val excludedByDefault: Boolean,
    val alwaysBlocked: Boolean = false
)

data class AiGatewayContextItem(
    val id: String,
    val scope: String,
    val label: String,
    val text: String
)

data class AiGatewayScopedPayload(
    val taskId: String,
    val userPrompt: String,
    val includedIds: List<String>,
    val excludedCategories: List<String>,
    val dataToBeSentPreview: String,
    val estimatedTokens: Int,
    val citations: List<String>,
    val consentedRecordIds: List<String> = emptyList(),
    val requiresRecordConsent: Boolean = false,
    val blockedNotice: String? = null
)

data class AiGatewayProposalDiff(
    val id: String,
    val taskId: String,
    val title: String,
    val summary: String,
    val actionKind: String,
    val recallPrompt: String? = null,
    val recallAnswer: String? = null,
    val suggestedCaptureKind: String? = null,
    val targetRecordId: String? = null,
    val confidence: Double = 0.35,
    val uncertaintyLabel: String = "Uncertain — verify before relying on this draft",
    val requiresVerification: Boolean = true,
    val provenance: String = "AI-Generated Draft",
    val disclaimer: String,
    val citations: List<String>,
    val modelSuggestedSources: List<String> = emptyList(),
    val diffPreview: String = ""
)

sealed class AiGatewayParseResult {
    data class Valid(val proposal: AiGatewayProposalDiff) : AiGatewayParseResult()
    data class Invalid(
        val error: String,
        val editableDraftText: String
    ) : AiGatewayParseResult()
}

data class AiGatewayPermissionDecision(
    val allowed: Boolean,
    val reason: String? = null
)

data class AiGatewayTransportRequest(
    val providerId: String,
    val protocol: String,
    val baseUrl: String,
    val modelId: String,
    val credential: String,
    val systemPrompt: String,
    val userPrompt: String,
    val timeoutSeconds: Int
)

sealed class AiGatewayOutcome {
    data class ProposalReady(
        val proposal: AiGatewayProposalDiff,
        val payload: AiGatewayScopedPayload,
        val rawReply: String,
        val latencyMs: Long
    ) : AiGatewayOutcome()

    data class Failure(
        val code: String,
        val message: String,
        val offlinePrompt: String,
        val payload: AiGatewayScopedPayload? = null,
        val editableDraftText: String? = null
    ) : AiGatewayOutcome()
}

object AiGatewayEngine {

    const val MAX_USER_PROMPT_CHARS = 4_000
    const val MAX_REPLY_CHARS = 16_000
    const val MAX_CONTEXT_ITEMS = 10
    const val MAX_CONSENT_HISTORY = 100
    const val MAX_RECORD_CONSENTS = 60
    const val MAX_CREDENTIAL_CHARS = 512
    const val MAX_BASE_URL_CHARS = 2_048
    const val CONFIG_STORE_KEY = "ai_gateway_config_json"

    const val ACTION_NOTE_ONLY = "note_only"
    const val ACTION_CREATE_RECALL_CARD = "create_recall_card"
    const val ACTION_CLASSIFY_CAPTURE = "classify_capture"

    val APPLICABLE_ACTION_KINDS: Set<String> = setOf(
        ACTION_CREATE_RECALL_CARD,
        ACTION_CLASSIFY_CAPTURE
    )

    val SAFE_MODEL_ID_REGEX = Regex("^[A-Za-z0-9._:/\\-]{1,128}$")
    private val CREDENTIAL_CONTROL_REGEX = Regex("[\\u0000-\\u001F\\u007F]")
    private val SOURCE_URL_REGEX = Regex("^https://\\S+$")
    private val CAPTURE_KINDS = setOf("unsorted", "task", "note", "goal", "learning", "resource", "idea")

    val PROVIDERS: List<AiGatewayProviderSpec> = listOf(
        AiGatewayProviderSpec(
            id = "google_gemini",
            label = "Google Gemini (BYOK)",
            protocol = "google_gemini",
            defaultBaseUrl = "https://generativelanguage.googleapis.com",
            defaultModelId = "gemini-2.5-flash",
            models = listOf(
                AiGatewayModelSpec("gemini-2.5-flash", "Gemini 2.5 Flash", freeTier = true),
                AiGatewayModelSpec("gemini-2.5-flash-lite", "Gemini 2.5 Flash-Lite", freeTier = true),
                AiGatewayModelSpec("gemini-2.0-flash", "Gemini 2.0 Flash", freeTier = true),
                AiGatewayModelSpec("gemini-2.5-pro", "Gemini 2.5 Pro (paid)", freeTier = false)
            ),
            allowsCustomModelId = false
        ),
        AiGatewayProviderSpec(
            id = "openai_compatible",
            label = "OpenAI-compatible (BYOK)",
            protocol = "openai_compatible",
            defaultBaseUrl = "https://api.openai.com/v1",
            defaultModelId = "gpt-4o-mini",
            models = listOf(
                AiGatewayModelSpec("gpt-4o-mini", "GPT-4o mini", freeTier = false)
            ),
            allowsCustomModelId = true
        ),
        AiGatewayProviderSpec(
            id = "openrouter",
            label = "OpenRouter (BYOK)",
            protocol = "openai_compatible",
            defaultBaseUrl = "https://openrouter.ai/api/v1",
            defaultModelId = "deepseek/deepseek-chat",
            models = listOf(
                AiGatewayModelSpec("deepseek/deepseek-chat", "DeepSeek Chat (OpenRouter)", freeTier = false),
                AiGatewayModelSpec("google/gemini-2.5-flash", "Gemini 2.5 Flash (OpenRouter)", freeTier = false)
            ),
            allowsCustomModelId = true
        )
    )

    val SCOPES: List<AiGatewayScopeSpec> = listOf(
        AiGatewayScopeSpec("learning_notes", "Learning notes & recall", excludedByDefault = true),
        AiGatewayScopeSpec("planning", "Goals, tasks & time blocks", excludedByDefault = true),
        AiGatewayScopeSpec("journal", "Journal entries", excludedByDefault = true),
        AiGatewayScopeSpec("recordings", "Voice & speaking recordings", excludedByDefault = true),
        AiGatewayScopeSpec("finance", "Finance & money data", excludedByDefault = true),
        AiGatewayScopeSpec("private_people", "Private People contacts", excludedByDefault = true),
        AiGatewayScopeSpec("security_secrets", "Security secrets (never sent)", excludedByDefault = true, alwaysBlocked = true)
    )

    val ALWAYS_BLOCKED_SCOPES: Set<String> = setOf("security_secrets")
    val DEFAULT_EXCLUDED_SCOPES: Set<String> = SCOPES.filter { it.excludedByDefault }.map { it.id }.toSet()

    val TASKS: List<AiGatewayTaskSpec> = listOf(
        AiGatewayTaskSpec(
            id = "TutorExplanation",
            label = "Tutor & Simpler Explanation",
            description = "Explain a concept simply with a tiny example.",
            allowedScopes = setOf("learning_notes"),
            nonClinicalNotice = false,
            requiresExplicitRecordConsent = false,
            requiresSources = false,
            schemaHint = """{"title": string, "summary": string, "prompt": string, "answer": string, "confidence": number}""",
            actionKind = ACTION_CREATE_RECALL_CARD
        ),
        AiGatewayTaskSpec(
            id = "PrerequisiteHelp",
            label = "Prerequisites & Foundations",
            description = "List the foundation ideas to learn first.",
            allowedScopes = setOf("learning_notes"),
            nonClinicalNotice = false,
            requiresExplicitRecordConsent = false,
            requiresSources = false,
            schemaHint = """{"title": string, "summary": string, "confidence": number}""",
            actionKind = ACTION_NOTE_ONLY
        ),
        AiGatewayTaskSpec(
            id = "SocraticQuestions",
            label = "Socratic Questions",
            description = "Ask guiding questions instead of giving answers.",
            allowedScopes = setOf("learning_notes"),
            nonClinicalNotice = false,
            requiresExplicitRecordConsent = false,
            requiresSources = false,
            schemaHint = """{"title": string, "summary": string, "prompt": string, "answer": string, "confidence": number}""",
            actionKind = ACTION_CREATE_RECALL_CARD
        ),
        AiGatewayTaskSpec(
            id = "PracticeScenario",
            label = "Practice & Scenarios",
            description = "Generate a safe practice scenario or drill.",
            allowedScopes = setOf("learning_notes", "planning"),
            nonClinicalNotice = false,
            requiresExplicitRecordConsent = false,
            requiresSources = false,
            schemaHint = """{"title": string, "summary": string, "prompt": string, "answer": string, "confidence": number}""",
            actionKind = ACTION_CREATE_RECALL_CARD
        ),
        AiGatewayTaskSpec(
            id = "FeedbackOnWork",
            label = "Feedback on Submitted Work",
            description = "Give structured feedback on work you explicitly submit.",
            allowedScopes = setOf("learning_notes"),
            nonClinicalNotice = false,
            requiresExplicitRecordConsent = false,
            requiresSources = false,
            schemaHint = """{"title": string, "summary": string, "prompt": string, "answer": string, "confidence": number}""",
            actionKind = ACTION_CREATE_RECALL_CARD
        ),
        AiGatewayTaskSpec(
            id = "ResearchWithSources",
            label = "Resources & Research",
            description = "Suggest research steps and sources to verify yourself.",
            allowedScopes = setOf("learning_notes"),
            nonClinicalNotice = false,
            requiresExplicitRecordConsent = false,
            requiresSources = true,
            schemaHint = """{"title": string, "summary": string, "sources": [string], "confidence": number}""",
            actionKind = ACTION_NOTE_ONLY
        ),
        AiGatewayTaskSpec(
            id = "ReflectionAssistance",
            label = "Reflection Assistance",
            description = "Offer gentle reflection prompts only for records you explicitly consent to share.",
            allowedScopes = setOf("journal"),
            nonClinicalNotice = true,
            requiresExplicitRecordConsent = true,
            requiresSources = false,
            schemaHint = """{"title": string, "summary": string, "confidence": number}""",
            actionKind = ACTION_NOTE_ONLY
        ),
        AiGatewayTaskSpec(
            id = "PlanningBreakdown",
            label = "Planning Breakdown & Review",
            description = "Break a goal into small steps for your review (no automatic changes).",
            allowedScopes = setOf("planning"),
            nonClinicalNotice = false,
            requiresExplicitRecordConsent = false,
            requiresSources = false,
            schemaHint = """{"title": string, "summary": string, "confidence": number}""",
            actionKind = ACTION_NOTE_ONLY
        ),
        AiGatewayTaskSpec(
            id = "PatternHypotheses",
            label = "Pattern Hypotheses",
            description = "Offer tentative patterns with explicit uncertainty labels.",
            allowedScopes = setOf("learning_notes", "planning"),
            nonClinicalNotice = true,
            requiresExplicitRecordConsent = false,
            requiresSources = false,
            schemaHint = """{"title": string, "summary": string, "confidence": number}""",
            actionKind = ACTION_NOTE_ONLY
        ),
        AiGatewayTaskSpec(
            id = "CaptureClassification",
            label = "Capture Classification",
            description = "Suggest one inbox classification for a capture you review.",
            allowedScopes = emptySet(),
            nonClinicalNotice = false,
            requiresExplicitRecordConsent = false,
            requiresSources = false,
            schemaHint = """{"title": string, "summary": string, "captureKind": string, "confidence": number}""",
            actionKind = ACTION_CLASSIFY_CAPTURE
        )
    )

    fun providerById(providerId: String): AiGatewayProviderSpec? =
        PROVIDERS.firstOrNull { it.id == providerId.trim() }

    fun taskById(taskId: String): AiGatewayTaskSpec? =
        TASKS.firstOrNull { it.id == taskId.trim() }

    fun scopeById(scopeId: String): AiGatewayScopeSpec? =
        SCOPES.firstOrNull { it.id == scopeId.trim() }

    fun defaultConfig(): AiGatewayConfig = AiGatewayConfig()

    fun effectiveBaseUrl(config: AiGatewayConfig): String {
        val provider = providerById(config.providerId)
        return config.baseUrl.trim().ifBlank { provider?.defaultBaseUrl.orEmpty() }
    }

    fun effectiveModelId(config: AiGatewayConfig): String {
        val provider = providerById(config.providerId)
        return config.modelId.trim().ifBlank { provider?.defaultModelId.orEmpty() }
    }

    fun permissionFor(config: AiGatewayConfig, taskId: String): AiGatewayPermissionDecision {
        val spec = taskById(taskId)
            ?: return AiGatewayPermissionDecision(false, "Unknown AI task.")
        if (taskId !in config.allowedTaskIds) {
            return AiGatewayPermissionDecision(
                false,
                "Task permission denied for ${spec.label}. Enable this task explicitly first."
            )
        }
        return AiGatewayPermissionDecision(true)
    }

    fun canSendOfflineFallbackNotice(config: AiGatewayConfig): String? = when {
        !config.enabled -> "AI Gateway is disabled (offline). Use the offline prompt package or enable AI explicitly."
        config.credential.isBlank() -> "No API key configured (offline). Add a key in the encrypted vault or copy the offline prompt."
        else -> null
    }

    fun canSend(config: AiGatewayConfig, taskId: String): AiGatewayPermissionDecision {
        val permission = permissionFor(config, taskId)
        if (!permission.allowed) return permission
        if (!config.enabled) {
            return AiGatewayPermissionDecision(false, "AI Gateway is disabled (offline mode).")
        }
        if (config.credential.isBlank()) {
            return AiGatewayPermissionDecision(false, "Add a provider API key before sending.")
        }
        validateConfig(config)?.let { err ->
            return AiGatewayPermissionDecision(false, err)
        }
        return AiGatewayPermissionDecision(true)
    }

    fun canSendPayload(config: AiGatewayConfig, payload: AiGatewayScopedPayload): AiGatewayPermissionDecision {
        val base = canSend(config, payload.taskId)
        if (!base.allowed) return base
        val spec = taskById(payload.taskId)
            ?: return AiGatewayPermissionDecision(false, "Unknown AI task.")
        val allowed = spec.allowedScopes.toSet()
        val scopeByPrefix = mapOf(
            "learning" to "learning_notes",
            "planning" to "planning",
            "journal" to "journal",
            "recording" to "recordings",
            "finance" to "finance",
            "people" to "private_people",
            "security" to "security_secrets"
        )
        if (payload.includedIds.any { id ->
                val prefix = id.substringBefore(':')
                val scope = scopeByPrefix[prefix]
                scope == null || scope !in allowed || scope !in config.grantedScopes || scope in ALWAYS_BLOCKED_SCOPES
            }) {
            return AiGatewayPermissionDecision(false, "Payload contains a scope that is not currently permitted.")
        }
        val selectedJournalIds = payload.includedIds.filter { it.startsWith("journal:") }
        if (selectedJournalIds.any { id -> id.substringAfter(':') !in config.recordConsents }) {
            return AiGatewayPermissionDecision(false, "Record-level consent was revoked before send.")
        }
        return AiGatewayPermissionDecision(true)
    }

    fun canApplyProposal(config: AiGatewayConfig, proposal: AiGatewayProposalDiff): AiGatewayPermissionDecision {
        val permission = permissionFor(config, proposal.taskId)
        if (!permission.allowed) return permission
        val spec = taskById(proposal.taskId)
        if (spec == null || spec.actionKind != proposal.actionKind) {
            return AiGatewayPermissionDecision(false, "Proposal action does not match the approved task contract.")
        }
        if (proposal.actionKind !in APPLICABLE_ACTION_KINDS) {
            return AiGatewayPermissionDecision(false, "This task is note-only and cannot modify app data.")
        }
        return AiGatewayPermissionDecision(true)
    }

    fun validateCredential(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return "API key is empty."
        if (trimmed.length > MAX_CREDENTIAL_CHARS) return "API key exceeds maximum length."
        if (CREDENTIAL_CONTROL_REGEX.containsMatchIn(trimmed) || trimmed.any { it.isWhitespace() }) {
            return "API key contains invalid characters."
        }
        return null
    }

    fun validateConfig(config: AiGatewayConfig): String? {
        val provider = providerById(config.providerId) ?: return "Unknown AI provider."
        val modelId = effectiveModelId(config)
        if (!SAFE_MODEL_ID_REGEX.matches(modelId)) return "Model ID contains invalid characters."
        if (!provider.allowsCustomModelId && provider.models.none { it.id == modelId }) {
            return "Model is not supported for ${provider.label}."
        }
        val baseUrl = effectiveBaseUrl(config)
        if (baseUrl.length > MAX_BASE_URL_CHARS || !SensitiveDataSanitizer.isSafeGatewayBaseUrl(baseUrl)) {
            return "Base URL must be https:// (public host) or localhost / 10.0.2.2."
        }
        if (config.credential.isNotBlank()) {
            validateCredential(config.credential)?.let { return it }
        }
        if (config.timeoutSeconds !in 5..120) return "Timeout must be between 5 and 120 seconds."
        return null
    }

    fun sanitizeConfig(raw: AiGatewayConfig, nowMs: Long = System.currentTimeMillis()): AiGatewayConfig {
        val provider = providerById(raw.providerId) ?: PROVIDERS.firstOrNull() ?: return AiGatewayConfig()
        val modelId = raw.modelId.trim().take(128).ifBlank { provider.defaultModelId }
        val baseUrl = raw.baseUrl.trim().take(MAX_BASE_URL_CHARS)
        val credential = raw.credential.trim().let { candidate ->
            if (candidate.isEmpty() || candidate.length > MAX_CREDENTIAL_CHARS || CREDENTIAL_CONTROL_REGEX.containsMatchIn(candidate) || candidate.any { it.isWhitespace() }) {
                if (candidate.isNotEmpty() && candidate.length <= MAX_CREDENTIAL_CHARS && CREDENTIAL_CONTROL_REGEX.containsMatchIn(candidate)) {
                    ""
                } else {
                    candidate
                }
            } else {
                candidate
            }
        }
        val allowedTasks = raw.allowedTaskIds.map { it.trim() }.filter { taskById(it) != null }.distinct()
        val grantedScopes = raw.grantedScopes.map { it.trim() }
            .filter { scopeById(it) != null && it !in ALWAYS_BLOCKED_SCOPES }
            .distinct()
        val recordConsents = raw.recordConsents.map { it.trim() }
            .filter { it.isNotEmpty() && it.length <= 120 }
            .distinct()
            .takeLast(MAX_RECORD_CONSENTS)
        val history = raw.consentHistory
            .map { ev ->
                ev.copy(
                    detail = SensitiveDataSanitizer.redactSensitiveText(ev.detail).take(160),
                    action = ev.action.take(48)
                )
            }
            .takeLast(MAX_CONSENT_HISTORY)
        return raw.copy(
            providerId = provider.id,
            modelId = modelId,
            baseUrl = baseUrl,
            credential = credential,
            allowedTaskIds = allowedTasks,
            grantedScopes = grantedScopes,
            recordConsents = recordConsents,
            consentHistory = history,
            timeoutSeconds = raw.timeoutSeconds.coerceIn(5, 120)
        )
    }

    private fun appendEvent(config: AiGatewayConfig, action: String, detail: String, nowMs: Long): AiGatewayConfig {
        val event = AiGatewayConsentEvent(
            id = DateTimeUtils.nextUniqueId("ai_evt", nowMs),
            atMs = nowMs,
            action = action,
            detail = SensitiveDataSanitizer.redactSensitiveText(detail).take(160)
        )
        return config.copy(consentHistory = (config.consentHistory + event).takeLast(MAX_CONSENT_HISTORY))
    }

    fun withEnabled(config: AiGatewayConfig, enabled: Boolean, nowMs: Long = System.currentTimeMillis()): AiGatewayConfig =
        appendEvent(config.copy(enabled = enabled), if (enabled) "GATEWAY_ENABLED" else "GATEWAY_DISABLED", "AI Gateway ${if (enabled) "enabled" else "disabled"}", nowMs)

    fun withProvider(config: AiGatewayConfig, providerId: String, modelId: String, baseUrl: String, nowMs: Long = System.currentTimeMillis()): AiGatewayConfig {
        val provider = providerById(providerId) ?: PROVIDERS.firstOrNull() ?: return config
        return appendEvent(
            config.copy(
                providerId = provider.id,
                modelId = modelId.trim().take(128).ifBlank { provider.defaultModelId },
                baseUrl = baseUrl.trim().take(MAX_BASE_URL_CHARS)
            ),
            "PROVIDER_UPDATED",
            "Provider set to ${provider.label}",
            nowMs
        )
    }

    fun withCredential(config: AiGatewayConfig, rawCredential: String, nowMs: Long = System.currentTimeMillis()): AiGatewayConfig {
        val clean = rawCredential.trim()
        return appendEvent(
            config.copy(credential = clean),
            "CREDENTIAL_SET",
            if (clean.isBlank()) "Credential cleared" else "API key stored in encrypted vault",
            nowMs
        )
    }

    fun withoutCredential(config: AiGatewayConfig, nowMs: Long = System.currentTimeMillis()): AiGatewayConfig =
        appendEvent(
            config.copy(credential = ""),
            "CREDENTIAL_DELETED",
            "API key removed from encrypted vault",
            nowMs
        )

    fun withTaskPermission(config: AiGatewayConfig, taskId: String, allowed: Boolean, nowMs: Long = System.currentTimeMillis()): AiGatewayConfig {
        val spec = taskById(taskId) ?: return config
        val next = if (allowed) (config.allowedTaskIds + spec.id).distinct() else config.allowedTaskIds - spec.id
        return appendEvent(
            config.copy(allowedTaskIds = next),
            if (allowed) "TASK_GRANTED" else "TASK_REVOKED",
            "Task ${spec.id}",
            nowMs
        )
    }

    fun withScopePermission(config: AiGatewayConfig, scopeId: String, granted: Boolean, nowMs: Long = System.currentTimeMillis()): AiGatewayConfig {
        val scope = scopeById(scopeId) ?: return config
        if (scope.alwaysBlocked) {
            return appendEvent(config.copy(grantedScopes = config.grantedScopes - scope.id), "SCOPE_BLOCKED", "${scope.label} is always blocked", nowMs)
        }
        val next = if (granted) (config.grantedScopes + scope.id).distinct() else config.grantedScopes - scope.id
        return appendEvent(
            config.copy(
                grantedScopes = next,
                recordConsents = if (granted || scope.id != "journal") config.recordConsents else emptyList()
            ),
            if (granted) "SCOPE_GRANTED" else "SCOPE_REVOKED",
            "Scope ${scope.id}",
            nowMs
        )
    }

    fun withRecordConsent(config: AiGatewayConfig, recordId: String, consented: Boolean, nowMs: Long = System.currentTimeMillis()): AiGatewayConfig {
        val rawId = recordId.trim()
        val clean = (if (rawId.startsWith("journal:")) rawId.substringAfter(':') else rawId).take(120)
        if (clean.isEmpty()) return config
        val next = if (consented) {
            (config.recordConsents + clean).distinct().takeLast(MAX_RECORD_CONSENTS)
        } else {
            config.recordConsents - clean
        }
        return appendEvent(
            config.copy(recordConsents = next),
            if (consented) "RECORD_CONSENT_GRANTED" else "RECORD_CONSENT_REVOKED",
            "Record ${clean.take(60)}",
            nowMs
        )
    }

    fun encodeConfig(config: AiGatewayConfig): String =
        SafeJsonSupport.json.encodeToString(AiGatewayConfig.serializer(), sanitizeConfig(config))

    fun decodeConfig(rawJson: String): Result<AiGatewayConfig> = runCatching {
        val decoded = SafeJsonSupport.json.decodeFromString(AiGatewayConfig.serializer(), rawJson)
        sanitizeConfig(decoded)
    }

    fun contextPool(state: AppState): List<AiGatewayContextItem> {
        val out = mutableListOf<AiGatewayContextItem>()

        state.learnedItems.orEmpty().takeLast(8).forEach { item ->
            val body = listOf(item.title, item.takeaway, item.recallPrompt.orEmpty(), item.recallAnswer.orEmpty())
                .filter { it.isNotBlank() }
                .joinToString(" | ")
            out += AiGatewayContextItem(
                id = "learning:${item.id}",
                scope = "learning_notes",
                label = "Learning note: ${item.title.take(60)}",
                text = SensitiveDataSanitizer.redactSensitiveText(body).take(320)
            )
        }
        state.connectedGoals.orEmpty().takeLast(4).forEach { goal ->
            val body = listOf(goal.title, goal.description, "status=${goal.status}", "progress=${goal.progressPercent}%")
                .filter { it.isNotBlank() }
                .joinToString(" | ")
            out += AiGatewayContextItem(
                id = "planning:goal:${goal.id}",
                scope = "planning",
                label = "Goal: ${goal.title.take(60)}",
                text = SensitiveDataSanitizer.redactSensitiveText(body).take(280)
            )
        }
        state.connectedTasks.orEmpty().takeLast(4).forEach { task ->
            val body = listOf(task.title, task.description.orEmpty(), "status=${task.status}", "priority=${task.priority}")
                .filter { it.isNotBlank() }
                .joinToString(" | ")
            out += AiGatewayContextItem(
                id = "planning:task:${task.id}",
                scope = "planning",
                label = "Task: ${task.title.take(60)}",
                text = SensitiveDataSanitizer.redactSensitiveText(body).take(260)
            )
        }
        state.timeBlocks.orEmpty().takeLast(4).forEach { block ->
            val body = listOf(block.title, "date=${block.date}", "time=${block.scheduledTime}", block.notes.orEmpty())
                .filter { it.isNotBlank() }
                .joinToString(" | ")
            out += AiGatewayContextItem(
                id = "planning:block:${block.id}",
                scope = "planning",
                label = "Time block: ${block.title.take(60)}",
                text = SensitiveDataSanitizer.redactSensitiveText(body).take(240)
            )
        }
        state.jr.takeLast(8).forEach { entry ->
            out += AiGatewayContextItem(
                id = "journal:${entry.id}",
                scope = "journal",
                label = "Journal entry (${entry.d})",
                text = SensitiveDataSanitizer.redactSensitiveText(entry.t).take(320)
            )
        }
        state.englishPracticeStudio?.speakingHistory.orEmpty().takeLast(4).forEach { rec ->
            val body = listOf(rec.promptTitle, rec.spokenDraftText, rec.draftFeedbackSummary)
                .filter { it.isNotBlank() }
                .joinToString(" | ")
            out += AiGatewayContextItem(
                id = "recording:${rec.id}",
                scope = "recordings",
                label = "Speaking practice (${rec.dateStr})",
                text = SensitiveDataSanitizer.redactSensitiveText(body).take(280)
            )
        }
        state.moneyPillar?.accounts.orEmpty().takeLast(4).forEach { acc ->
            val body = "${acc.name} (${acc.kind.name.lowercase()}, ${acc.currencyCode}) balance=${acc.openingBalanceMinor / 100}.${(kotlin.math.abs(acc.openingBalanceMinor) % 100).toString().padStart(2, '0')} ${acc.currencyCode}" +
                acc.notes.takeIf { it.isNotBlank() }?.let { " | $it" }.orEmpty()
            out += AiGatewayContextItem(
                id = "finance:account:${acc.id}",
                scope = "finance",
                label = "Finance account: ${acc.name.take(60)}",
                text = SensitiveDataSanitizer.redactSensitiveText(body).take(240)
            )
        }
        state.moneyPillar?.transactions.orEmpty().takeLast(4).forEach { tx ->
            val body = "${tx.dateStr} ${tx.direction.name.lowercase()} ${tx.amountMinor / 100}.${(kotlin.math.abs(tx.amountMinor) % 100).toString().padStart(2, '0')} ${tx.currencyCode} ${tx.category} ${tx.note}"
            out += AiGatewayContextItem(
                id = "finance:tx:${tx.id}",
                scope = "finance",
                label = "Finance transaction (${tx.dateStr})",
                text = SensitiveDataSanitizer.redactSensitiveText(body).take(240)
            )
        }
        state.relationshipContacts.takeLast(6).forEach { contact ->
            val body = listOf(contact.name, contact.relationshipType, contact.notes.orEmpty(), "channel=${contact.preferredChannel}")
                .filter { it.isNotBlank() }
                .joinToString(" | ")
            out += AiGatewayContextItem(
                id = "people:${contact.id}",
                scope = "private_people",
                label = "Private person: ${contact.name.take(50)}",
                text = SensitiveDataSanitizer.redactSensitiveText(body).take(240)
            )
        }
        return out
    }

    fun buildScopedPayload(
        state: AppState,
        config: AiGatewayConfig,
        taskId: String,
        userPrompt: String,
        selectedContextIds: Set<String> = emptySet()
    ): AiGatewayScopedPayload {
        val spec = taskById(taskId) ?: TASKS.firstOrNull() ?: return AiGatewayScopedPayload(
            taskId = taskId,
            userPrompt = userPrompt.take(MAX_USER_PROMPT_CHARS),
            includedIds = emptyList(),
            excludedCategories = SCOPES.map { it.id },
            dataToBeSentPreview = "Task unavailable.",
            estimatedTokens = 12,
            citations = listOf("User Input"),
            blockedNotice = "No AI tasks are available."
        )
        val granted = config.grantedScopes.toSet()
        val pool = contextPool(state)
        val eligibleScopes = spec.allowedScopes.filter { it in granted && it !in ALWAYS_BLOCKED_SCOPES }
        val selected = pool.filter { item ->
            item.id in selectedContextIds &&
                item.scope in eligibleScopes &&
                item.scope in granted &&
                item.scope !in ALWAYS_BLOCKED_SCOPES &&
                (item.scope != "journal" || item.id.substringAfter(':') in config.recordConsents)
        }.take(MAX_CONTEXT_ITEMS)

        val excluded = SCOPES.map { it.id }.filter { id ->
            id == "security_secrets" || id !in granted || id !in spec.allowedScopes
        }
        val cleanPrompt = SensitiveDataSanitizer.redactSensitiveText(userPrompt.trim()).take(MAX_USER_PROMPT_CHARS)
        val citations = mutableListOf("User Input")
        val lines = mutableListOf(
            "Task: ${spec.id}",
            "User Request: ${cleanPrompt.ifEmpty { "(none)" }}"
        )
        if (spec.id == "CaptureClassification" && cleanPrompt.isNotBlank()) {
            lines += "[CAPTURE INPUT] ${cleanPrompt.take(1_000)}"
        }
        val notice = when {
            spec.requiresExplicitRecordConsent && selected.isEmpty() -> {
                "Reflection requires explicit record-level consent for each journal entry you want included."
            }
            spec.requiresExplicitRecordConsent -> {
                "Reflection consent granted for ${selected.size} selected journal record(s)."
            }
            else -> null
        }
        if (selected.isNotEmpty()) {
            lines += "--- Explicitly Permitted Context (${selected.size}) ---"
            selected.forEach { item ->
                lines += "[${item.scope.uppercase()}] ${item.label}: ${item.text}"
                citations += item.label
            }
        } else {
            lines += "--- Vault Context ---"
            lines += "NONE — excluded by default unless you explicitly grant scope and record consent."
        }
        val preview = lines.joinToString("\n").take(6_000)
        return AiGatewayScopedPayload(
            taskId = spec.id,
            userPrompt = cleanPrompt,
            includedIds = selected.map { it.id },
            excludedCategories = excluded,
            dataToBeSentPreview = preview,
            estimatedTokens = (preview.length / 4).coerceAtLeast(12),
            citations = citations.distinct(),
            consentedRecordIds = selected.filter { it.scope == "journal" }.map { it.id.substringAfter(':') },
            requiresRecordConsent = spec.requiresExplicitRecordConsent,
            blockedNotice = notice
        )
    }

    fun buildSystemPrompt(spec: AiGatewayTaskSpec, payload: AiGatewayScopedPayload): String = buildString {
        appendLine("You are Cairn's optional bounded AI assistant.")
        appendLine("Task contract: ${spec.id} — ${spec.label}.")
        appendLine(spec.description)
        appendLine("Return ONE strict JSON object matching: ${spec.schemaHint}")
        appendLine("Use only the provided task input and explicitly permitted context. Never invent app records, progress, evidence, metrics or citations.")
        appendLine("If uncertain, lower the confidence number and state uncertainty in the summary.")
        appendLine("Label every claim as an AI-generated draft for user review. Never instruct autonomous modification of goals, assessments, schedules or vault data.")
        if (spec.requiresSources) {
            appendLine("For factual research, provide only real https URLs in a \"sources\" array and clearly say when no source is verified. Never fabricate citations.")
        }
        if (spec.nonClinicalNotice) {
            appendLine("Boundary: educational support only. Do not diagnose, treat, or provide medical, legal or financial advice.")
        }
        if (spec.requiresExplicitRecordConsent) {
            appendLine("Reflection is allowed only using records the user explicitly consented to in the provided context.")
        }
        if (spec.actionKind == ACTION_CLASSIFY_CAPTURE) {
            appendLine("captureKind must be one of: ${CAPTURE_KINDS.joinToString(", ")}. Return a suggestion only; the user must approve it.")
        }
        appendLine("Excluded scopes: ${payload.excludedCategories.joinToString(", ")}. Never ask for PINs, passwords, API keys or security secrets.")
    }.trim()

    fun exportOfflinePrompt(payload: AiGatewayScopedPayload): String {
        val spec = taskById(payload.taskId) ?: TASKS.firstOrNull() ?: return "No AI tasks are available."
        val boundary = when {
            spec.nonClinicalNotice -> "Boundary: Educational support only. Do NOT diagnose or provide medical/legal/financial advice."
            spec.requiresSources -> "Boundary: Return strict JSON with only verified https source URLs; never invent citations."
            else -> "Boundary: Return ONE strict JSON object grounded strictly in the provided text."
        }
        return listOf(
            "=== CAIRN BOUNDED AI · OFFLINE PROMPT PACKAGE ===",
            "Task Contract: ${spec.id} — ${spec.label}",
            "Expected Strict JSON Output: ${spec.schemaHint}",
            boundary,
            "All context below is permission-gated by the user; excluded: ${payload.excludedCategories.joinToString(", ")}",
            "",
            payload.dataToBeSentPreview
        ).joinToString("\n")
    }

    fun offlinePrompt(
        state: AppState,
        config: AiGatewayConfig,
        taskId: String,
        userPrompt: String,
        selectedContextIds: Set<String> = emptySet()
    ): String = exportOfflinePrompt(buildScopedPayload(state, config, taskId, userPrompt, selectedContextIds))

    private fun stringField(obj: JsonObject, key: String, maxLen: Int): String? =
        (obj[key] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }?.take(maxLen)

    private fun confidenceField(obj: JsonObject): Double? {
        val raw = obj["confidence"] ?: return null
        val primitive = raw as? JsonPrimitive ?: return null
        primitive.doubleOrNull?.let { return it.coerceIn(0.0, 1.0) }
        return when (primitive.contentOrNull?.trim()?.lowercase()) {
            "high" -> 0.85
            "medium" -> 0.6
            "low" -> 0.3
            else -> null
        }
    }

    private fun extractSuggestedSources(obj: JsonObject): List<String> {
        val raw = obj["sources"] ?: return emptyList()
        val arr = raw as? kotlinx.serialization.json.JsonArray ?: return emptyList()
        return arr.mapNotNull { el ->
            val value = (el as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull?.trim().orEmpty()
            if (value.length in 8..300 && SOURCE_URL_REGEX.matches(value) && SensitiveDataSanitizer.isSafeGatewayBaseUrl(value) && !value.contains("localhost") && !value.contains("127.0.0.1")) {
                value
            } else {
                null
            }
        }.distinct().take(5)
    }

    fun parseDraftJson(
        taskId: String,
        rawReply: String,
        citations: List<String>,
        targetRecordId: String? = null
    ): AiGatewayParseResult {
        val trimmed = rawReply.trim()
        if (trimmed.isEmpty()) {
            return AiGatewayParseResult.Invalid("Reply is empty.", "")
        }
        if (trimmed.length > MAX_REPLY_CHARS) {
            return AiGatewayParseResult.Invalid(
                "Reply exceeds the ${MAX_REPLY_CHARS / 1000}KB response limit — preserved as editable text.",
                trimmed.take(4_000)
            )
        }
        if (SafeJsonSupport.exceedsJsonNestingDepth(trimmed, SafeJsonSupport.MAX_JSON_NESTING_DEPTH)) {
            return AiGatewayParseResult.Invalid(
                "Reply exceeded safe JSON nesting depth — preserved as editable text.",
                trimmed.take(4_000)
            )
        }
        val clean = trimmed
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val obj = try {
            SafeJsonSupport.json.parseToJsonElement(clean) as? JsonObject
        } catch (_: Exception) {
            null
        } ?: return AiGatewayParseResult.Invalid(
            "Malformed or non-object JSON — preserved as editable text (max 1 retry allowed).",
            trimmed.take(4_000)
        )
        val spec = taskById(taskId) ?: return AiGatewayParseResult.Invalid("Unknown AI task.", trimmed.take(4_000))
        val titleRaw = stringField(obj, "title", 140) ?: "${spec.label} Draft"
        val summaryRaw = stringField(obj, "summary", 800)
            ?: stringField(obj, "explanation", 800)
            ?: trimmed.take(400)
        val confidence = confidenceField(obj) ?: 0.35
        val uncertaintyLabel = when {
            spec.id == "PatternHypotheses" -> "Tentative pattern hypothesis — not a diagnosis or established fact"
            confidence >= 0.8 -> "Higher confidence estimate — still verify against your own records"
            confidence >= 0.5 -> "Medium confidence — verify against your own records"
            else -> "High uncertainty — treat as a tentative suggestion"
        }
        val disclaimer = when {
            spec.nonClinicalNotice -> "AI-Generated Draft · Not Medical/Clinical Advice · Review before use"
            spec.requiresSources -> "AI-Generated Draft · Check every source yourself before relying on it"
            else -> "AI-Generated Draft · Review and confirm before applying any change"
        }
        val appCitations = citations.filter { it.isNotBlank() }.distinct().ifEmpty { listOf("User Input") }
        val modelSources = extractSuggestedSources(obj)
        val combinedCitations = appCitations + modelSources.map { "Unverified external link: $it" }
        val suggestedCaptureKind = stringField(obj, "captureKind", 24)?.lowercase()
            ?.takeIf { it in CAPTURE_KINDS }
        val recallPrompt = stringField(obj, "prompt", 500)
        val recallAnswer = stringField(obj, "answer", 800)
        val confidenceLabel = "%.2f".format(java.util.Locale.US, confidence)
        val diffPreview = buildString {
            appendLine("+ Title: $titleRaw")
            appendLine("+ Summary: $summaryRaw")
            if (recallPrompt != null) appendLine("+ Recall prompt: $recallPrompt")
            if (recallAnswer != null) appendLine("+ Recall answer: $recallAnswer")
            if (suggestedCaptureKind != null) appendLine("+ Suggested capture kind: $suggestedCaptureKind")
            appendLine("~ Confidence: $confidenceLabel (${uncertaintyLabel})")
            appendLine("~ Provenance: AI-Generated Draft · Requires user approval")
        }.trim().take(1_400)
        return AiGatewayParseResult.Valid(
            AiGatewayProposalDiff(
                id = DateTimeUtils.nextUniqueId("ai_prop"),
                taskId = spec.id,
                title = titleRaw,
                summary = summaryRaw,
                actionKind = spec.actionKind,
                recallPrompt = recallPrompt,
                recallAnswer = recallAnswer,
                suggestedCaptureKind = suggestedCaptureKind,
                targetRecordId = targetRecordId?.trim()?.take(120),
                confidence = confidence,
                uncertaintyLabel = uncertaintyLabel,
                requiresVerification = true,
                provenance = "AI-Generated Draft",
                disclaimer = disclaimer,
                citations = combinedCitations,
                modelSuggestedSources = modelSources,
                diffPreview = diffPreview
            )
        )
    }

    fun requestAssistance(
        state: AppState,
        config: AiGatewayConfig,
        taskId: String,
        userPrompt: String,
        targetRecordId: String? = null,
        selectedContextIds: Set<String> = emptySet(),
        cancelFlag: java.util.concurrent.atomic.AtomicBoolean = java.util.concurrent.atomic.AtomicBoolean(false),
        transport: (AiGatewayTransportRequest, java.util.concurrent.atomic.AtomicBoolean) -> AiGatewayTransportResult = { request, flag ->
            AiGatewayTransport.dispatch(request, flag)
        }
    ): AiGatewayOutcome {
        val sanitizedConfig = sanitizeConfig(config)
        val permission = permissionFor(sanitizedConfig, taskId)
        if (!permission.allowed) {
            return AiGatewayOutcome.Failure(
                code = "PERMISSION_DENIED",
                message = permission.reason ?: "Task permission denied.",
                offlinePrompt = "",
                payload = null
            )
        }
        val payload = buildScopedPayload(state, sanitizedConfig, taskId, userPrompt, selectedContextIds)
        val offline = exportOfflinePrompt(payload)
        val sendDecision = canSendPayload(sanitizedConfig, payload)
        if (!sendDecision.allowed) {
            val offlineFallback = sanitizedConfig.offlineFallbackEnabled
            return AiGatewayOutcome.Failure(
                code = "OFFLINE_ONLY",
                message = if (offlineFallback) {
                    "${sendDecision.reason ?: "AI unavailable."} Offline prompt package is ready."
                } else {
                    sendDecision.reason ?: "AI unavailable."
                },
                offlinePrompt = offline,
                payload = payload
            )
        }
        if (cancelFlag.get()) {
            return AiGatewayOutcome.Failure("CANCELLED", "Request cancelled before sending.", offline, payload)
        }
        val spec = taskById(taskId) ?: return AiGatewayOutcome.Failure("UNKNOWN_TASK", "Unknown AI task.", "")
        val provider = providerById(sanitizedConfig.providerId) ?: PROVIDERS.firstOrNull()
            ?: return AiGatewayOutcome.Failure("NO_PROVIDER", "No AI provider is available.", "")
        val request = AiGatewayTransportRequest(
            providerId = provider.id,
            protocol = provider.protocol,
            baseUrl = effectiveBaseUrl(sanitizedConfig),
            modelId = effectiveModelId(sanitizedConfig),
            credential = sanitizedConfig.credential,
            systemPrompt = buildSystemPrompt(spec, payload),
            userPrompt = payload.dataToBeSentPreview,
            timeoutSeconds = sanitizedConfig.timeoutSeconds
        )
        val started = System.currentTimeMillis()
        val transportResult = transport(request, cancelFlag)
        val latency = (System.currentTimeMillis() - started).coerceAtLeast(0L)
        if (cancelFlag.get()) {
            return AiGatewayOutcome.Failure("CANCELLED", "AI request cancelled.", offline, payload)
        }
        return when (transportResult) {
            is AiGatewayTransportResult.Failure -> AiGatewayOutcome.Failure(
                code = transportResult.category.name,
                message = transportResult.safeMessage,
                offlinePrompt = offline,
                payload = payload
            )
            is AiGatewayTransportResult.Success -> when (val parsed = parseDraftJson(spec.id, transportResult.replyText, payload.citations, targetRecordId)) {
                is AiGatewayParseResult.Invalid -> AiGatewayOutcome.Failure(
                    code = "MALFORMED_REPLY",
                    message = parsed.error,
                    offlinePrompt = offline,
                    payload = payload,
                    editableDraftText = parsed.editableDraftText
                )
                is AiGatewayParseResult.Valid -> AiGatewayOutcome.ProposalReady(
                    proposal = parsed.proposal.copy(
                        targetRecordId = targetRecordId?.trim()?.take(120),
                        diffPreview = buildString {
                            if (targetRecordId != null) appendLine("~ Capture ID: ${targetRecordId.take(120)}")
                            append(parsed.proposal.diffPreview)
                        }.take(1_500)
                    ),
                    payload = payload,
                    rawReply = transportResult.replyText,
                    latencyMs = transportResult.latencyMs
                )
            }
        }
    }

    fun redactSensitiveText(raw: String): String = SensitiveDataSanitizer.redactSensitiveText(raw)

    fun isSafeServerBaseUrl(rawUrl: String): Boolean = SensitiveDataSanitizer.isSafeGatewayBaseUrl(rawUrl)

    fun exceedsJsonNestingDepth(rawJson: String, maxDepth: Int = SafeJsonSupport.MAX_JSON_NESTING_DEPTH): Boolean =
        SafeJsonSupport.exceedsJsonNestingDepth(rawJson, maxDepth)
}
