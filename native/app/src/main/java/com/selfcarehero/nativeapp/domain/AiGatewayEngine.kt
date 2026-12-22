package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

data class AiGatewayTaskSpec(
    val id: String,
    val label: String,
    val description: String,
    val nonClinicalNotice: Boolean,
    val schemaHint: String,
    val actionKind: String
)

data class AiGatewaySensitiveRef(
    val id: String,
    val category: String,
    val label: String,
    val excerpt: String
)

data class AiGatewayScopedPayload(
    val taskId: String,
    val userPrompt: String,
    val includedIds: List<String>,
    val excludedCategories: List<String>,
    val dataToBeSentPreview: String,
    val estimatedTokens: Int,
    val citations: List<String>
)

data class AiGatewayProposalDiff(
    val id: String,
    val taskId: String,
    val title: String,
    val summary: String,
    val actionKind: String,
    val recallPrompt: String? = null,
    val recallAnswer: String? = null,
    val durationMinutes: Int? = null,
    val provenance: String = "AI-Generated Draft",
    val disclaimer: String,
    val citations: List<String>
)

sealed class AiGatewayParseResult {
    data class Valid(val proposal: AiGatewayProposalDiff) : AiGatewayParseResult()
    data class Invalid(val error: String, val editableDraftText: String) : AiGatewayParseResult()
}

object AiGatewayEngine {
    val TASKS: List<AiGatewayTaskSpec> = listOf(
        AiGatewayTaskSpec(
            id = "SummarizeVideoNotes",
            label = "Summarize Video Notes",
            description = "Condense raw notes into 3 crisp bullets.",
            nonClinicalNotice = false,
            schemaHint = """{"title": string, "summary": string}""",
            actionKind = "note_only"
        ),
        AiGatewayTaskSpec(
            id = "GenerateRecallPrompts",
            label = "Generate Recall Prompts",
            description = "Turn notes into an active-recall Q&A card.",
            nonClinicalNotice = false,
            schemaHint = """{"title": string, "prompt": string, "answer": string}""",
            actionKind = "create_recall_card"
        ),
        AiGatewayTaskSpec(
            id = "RoleplayCommunicationScenario",
            label = "Roleplay Communication",
            description = "Draft calm boundary reply options.",
            nonClinicalNotice = true,
            schemaHint = """{"title": string, "summary": string}""",
            actionKind = "note_only"
        ),
        AiGatewayTaskSpec(
            id = "ExtractStudyPlan",
            label = "Extract Study Plan",
            description = "Propose one focused time block.",
            nonClinicalNotice = false,
            schemaHint = """{"title": string, "durationMinutes": number, "summary": string}""",
            actionKind = "create_time_block"
        ),
        AiGatewayTaskSpec(
            id = "ScaffoldExtension",
            label = "Scaffold .cxext Draft",
            description = "Draft a safe declarative extension manifest.",
            nonClinicalNotice = false,
            schemaHint = """{"title": string, "summary": string}""",
            actionKind = "note_only"
        ),
        AiGatewayTaskSpec(
            id = "ScaffoldClxModule",
            label = "Scaffold .clx Module",
            description = "Outline a portable offline learning unit.",
            nonClinicalNotice = false,
            schemaHint = """{"title": string, "summary": string}""",
            actionKind = "note_only"
        ),
        AiGatewayTaskSpec(
            id = "AnalyzeVoiceTranscript",
            label = "Analyze Voice Transcript",
            description = "Extract cues from an opted-in transcript.",
            nonClinicalNotice = true,
            schemaHint = """{"title": string, "summary": string}""",
            actionKind = "note_only"
        )
    )

    private val json = Json { ignoreUnknownKeys = true }

    fun sensitivePool(state: AppState): List<AiGatewaySensitiveRef> {
        val out = mutableListOf<AiGatewaySensitiveRef>()
        state.jr.takeLast(8).forEach { j ->
            out += AiGatewaySensitiveRef(
                id = "jr:${j.id}",
                category = "journal",
                label = "Journal (${j.d})",
                excerpt = j.t.take(140)
            )
        }
        state.moneyPillar?.accounts?.take(4)?.forEach { acc ->
            out += AiGatewaySensitiveRef(
                id = "money:${acc.id}",
                category = "money",
                label = "Account: ${acc.name} (${acc.currencyCode})",
                excerpt = "Opening balance ${acc.openingBalanceMinor / 100}.${(kotlin.math.abs(acc.openingBalanceMinor) % 100).toString().padStart(2, '0')} ${acc.currencyCode}"
            )
        }
        return out
    }

    fun buildScopedPayload(
        state: AppState,
        taskId: String,
        userPrompt: String,
        optedInIds: Set<String>
    ): AiGatewayScopedPayload {
        val included = sensitivePool(state).filter { it.id in optedInIds }
        val includedCats = included.map { it.category }.toSet()
        val excluded = listOf("journal", "voice", "money").filter { it !in includedCats }
        val lines = mutableListOf(
            "Task: $taskId",
            "User Request: ${userPrompt.trim().ifEmpty { "(none)" }}"
        )
        val citations = mutableListOf("User Input")
        if (included.isNotEmpty()) {
            lines += "--- Explicitly Opted-In Context ---"
            included.forEach { item ->
                lines += "[${item.category.uppercase()}] ${item.label}: ${item.excerpt}"
                citations += item.label
            }
        } else {
            lines += "--- Sensitive Vault Context ---"
            lines += "NONE (Journal, Voice, and Money excluded by default)"
        }
        val preview = lines.joinToString("\n")
        return AiGatewayScopedPayload(
            taskId = taskId,
            userPrompt = userPrompt.trim(),
            includedIds = included.map { it.id },
            excludedCategories = excluded,
            dataToBeSentPreview = preview,
            estimatedTokens = (preview.length / 4).coerceAtLeast(12),
            citations = citations
        )
    }

    fun exportOfflinePrompt(payload: AiGatewayScopedPayload): String {
        val spec = TASKS.firstOrNull { it.id == payload.taskId } ?: TASKS.firstOrNull()
        val boundary = if (spec?.nonClinicalNotice == true) {
            "Boundary: Educational communication only. Do NOT diagnose or provide medical/legal/financial advice."
        } else {
            "Boundary: Return ONE valid JSON object grounded strictly in the provided text."
        }
        return listOf(
            "=== CAIRN AIR-GAPPED OFFLINE PROMPT PACKAGE ===",
            "Task Contract: ${spec?.id ?: payload.taskId} — ${spec?.label ?: payload.taskId}",
            "Expected Strict JSON Output: ${spec?.schemaHint ?: "{}"}",
            boundary,
            "",
            payload.dataToBeSentPreview
        ).joinToString("\n")
    }

    fun parseDraftJson(
        taskId: String,
        rawReply: String,
        citations: List<String>
    ): AiGatewayParseResult {
        val trimmed = rawReply.trim()
        if (trimmed.isEmpty()) {
            return AiGatewayParseResult.Invalid("Reply is empty.", "")
        }
        val clean = trimmed
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val obj = try {
            json.parseToJsonElement(clean) as? JsonObject
        } catch (_: Exception) {
            return AiGatewayParseResult.Invalid(
                "Malformed JSON — preserved as editable text (max 1 retry allowed).",
                trimmed
            )
        } ?: return AiGatewayParseResult.Invalid("Expected JSON object — preserved as editable text.", trimmed)

        val spec = TASKS.firstOrNull { it.id == taskId } ?: TASKS.firstOrNull()
        val title = obj["title"]?.jsonPrimitive?.contentOrNull?.take(140)?.ifBlank { null }
            ?: "${spec?.label ?: taskId} Draft"
        val summary = obj["summary"]?.jsonPrimitive?.contentOrNull?.take(600)?.ifBlank { null }
            ?: trimmed.take(400)
        val disclaimer = if (spec?.nonClinicalNotice == true) {
            "AI-Generated Draft · Not Medical/Clinical Advice"
        } else {
            "AI-Generated Draft · Review before applying"
        }
        return AiGatewayParseResult.Valid(
            AiGatewayProposalDiff(
                id = DateTimeUtils.nextUniqueId("ai_prop"),
                taskId = taskId,
                title = title,
                summary = summary,
                actionKind = spec?.actionKind ?: "note_only",
                recallPrompt = obj["prompt"]?.jsonPrimitive?.contentOrNull?.take(400),
                recallAnswer = obj["answer"]?.jsonPrimitive?.contentOrNull?.take(600),
                durationMinutes = obj["durationMinutes"]?.jsonPrimitive?.intOrNull?.coerceIn(10, 180),
                disclaimer = disclaimer,
                citations = citations.ifEmpty { listOf("User Input") }
            )
        )
    }
}
