package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable
import java.security.MessageDigest

/**
 * Actionable bug reporting, strict default redaction, line-number-independent
 * fingerprinting, cascade grouping, and regression closure gates (Prompt 12).
 */
@Serializable
enum class BugReportCategory(val id: String, val label: String) {
    VISUAL_LAYOUT("visual_layout", "Visual / Layout"),
    NAVIGATION("navigation", "Navigation"),
    DATA_LOSS("data_loss", "Data Loss"),
    BROKEN_ACTION("broken_action", "Broken Action"),
    PERFORMANCE("performance", "Performance"),
    ACCESSIBILITY("accessibility", "Accessibility"),
    OTHER("other", "Other")
}

@Serializable
enum class BugReportStatus(val id: String) {
    OPEN("open"),
    TRIAGED("triaged"),
    FIX_CANDIDATE("fix_candidate"),
    VERIFIED_FIXED("verified_fixed"),
    WONT_FIX("wont_fix")
}

@Serializable
data class BugReportAttachment(
    val id: String,
    val kind: String,
    val label: String,
    val contentPreview: String,
    val included: Boolean = true
)

@Serializable
data class BugReportRecord(
    val id: String,
    val fingerprint: String,
    val title: String,
    val category: BugReportCategory,
    val severity: String,
    val severityRationale: String,
    val confidence: String = "user_reported",
    val status: BugReportStatus = BugReportStatus.OPEN,
    val route: String,
    val subArea: String = "",
    val appVersion: String,
    val buildSha: String,
    val androidVersion: String,
    val deviceModel: String,
    val screenSpec: String,
    val expectedBehavior: String,
    val actualBehavior: String,
    val reproSteps: String,
    val attachments: List<BugReportAttachment> = emptyList(),
    val rawDbAttached: Boolean = false,
    val fullStateAttached: Boolean = false,
    val recurrenceCount: Int = 1,
    val firstSeenIso: String,
    val lastSeenIso: String,
    val affectedCommits: List<String> = emptyList(),
    val verifiedFixedSha: String? = null,
    val regressionTestName: String? = null,
    val regressionTestPassed: Boolean = false
)

@Serializable
data class GroupedCascadeIncident(
    val parentLocation: String,
    val source: String,
    val summary: String,
    val severity: String,
    val childCount: Int,
    val childSummaries: List<String>
)

object BugReportEngine {

    private val GOOGLE_KEY_RE = Regex("""\bAIza[0-9A-Za-z_-]{20,}\b""")
    private val OPENAI_KEY_RE = Regex("""\bsk-[0-9A-Za-z_-]{16,}\b""")
    private val GH_TOKEN_RE = Regex("""\bgh[pousr]_[0-9A-Za-z]{20,}\b""")
    private val BEARER_RE = Regex("""(Bearer\s+)[A-Za-z0-9._~+/=-]{8,}""", RegexOption.IGNORE_CASE)
    private val KV_SECRET_RE = Regex(
        """((?:x-goog-api-key|api[_-]?key|(?:access[_-]?|auth[_-]?|refresh[_-]?|id[_-]?)?token|secret|password)\s*[:=]\s*)["']?[^\s"',;}]+["']?""",
        RegexOption.IGNORE_CASE
    )
    private val PIN_RE = Regex(
        """(\bpin(?:\s+(?:code|lock|hash|is|was)){0,2}\s*[:=#]?\s*["']?)\d{4,8}\b""",
        RegexOption.IGNORE_CASE
    )
    private val EMAIL_RE = Regex("""\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}\b""")
    private val PHONE_RE = Regex("""\b(?:\+?\d{1,3}[-.\s]?)?\(?\d{3}\)?[-.\s]\d{3}[-.\s]\d{4}\b""")
    private val URL_SECRET_RE = Regex(
        """([?&](?:token|key|api_key|apikey|code|auth|session|sig)=)[^&\s]+""",
        RegexOption.IGNORE_CASE
    )
    private val AMOUNT_RE = Regex("""([$€£৳¥]\s*)\d[\d,]*(?:\.\d{1,2})?""")
    private val PRIVATE_NOTE_RE = Regex(
        """((?:journal|private\s+note|userNotes|reflection|diary)\s*[:=]\s*)([^\n]{4,})""",
        RegexOption.IGNORE_CASE
    )

    private val ISO_TS_RE = Regex("""\b\d{4}-\d{2}-\d{2}[t ]\d{2}:\d{2}:\d{2}(?:\.\d+)?z?\b""")
    private val LINE_COL_RE = Regex(""":\d+:\d+""")
    private val LINE_ONLY_RE = Regex(""":\d+\b""")
    private val LINE_WORD_RE = Regex("""\bline\s+\d+\b""")
    private val HEX_ADDR_RE = Regex("""\b0x[0-9a-f]{4,}\b""")
    private val MULTI_WS_RE = Regex("""\s+""")

    fun redactSensitiveText(input: String): String {
        if (input.isEmpty()) return ""
        var out = input
        out = GOOGLE_KEY_RE.replace(out, "[REDACTED_API_KEY]")
        out = OPENAI_KEY_RE.replace(out, "[REDACTED_API_KEY]")
        out = GH_TOKEN_RE.replace(out, "[REDACTED_TOKEN]")
        out = BEARER_RE.replace(out, "$1[REDACTED_TOKEN]")
        out = KV_SECRET_RE.replace(out, "$1[REDACTED]")
        out = PIN_RE.replace(out, "$1[REDACTED_PIN]")
        out = EMAIL_RE.replace(out, "[REDACTED_EMAIL]")
        out = PHONE_RE.replace(out, "[REDACTED_PHONE]")
        out = URL_SECRET_RE.replace(out, "$1[REDACTED]")
        out = AMOUNT_RE.replace(out, "$1[REDACTED_AMOUNT]")
        out = PRIVATE_NOTE_RE.replace(out, "$1[REDACTED_PRIVATE_NOTE]")
        return out
    }

    fun normalizeSignature(raw: String): String = raw
        .trim()
        .lowercase()
        .replace(ISO_TS_RE, "<ts>")
        .replace(LINE_COL_RE, ":<loc>")
        .replace(LINE_ONLY_RE, ":<line>")
        .replace(LINE_WORD_RE, "line <n>")
        .replace(HEX_ADDR_RE, "<hex>")
        .replace(MULTI_WS_RE, " ")
        .take(160)

    fun computeStableFingerprint(
        source: String,
        category: String,
        route: String,
        signature: String
    ): String {
        val raw = listOf(
            source.trim().lowercase(),
            category.trim().lowercase(),
            route.trim().lowercase(),
            normalizeSignature(signature)
        ).joinToString("|")
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(12)
    }

    fun inferSeverity(category: BugReportCategory, actualBehavior: String): Pair<String, String> {
        val low = actualBehavior.lowercase()
        return when {
            category == BugReportCategory.DATA_LOSS || "wipe" in low || "corrupt" in low || "lost all" in low ->
                "critical" to "Potential loss or corruption of user-owned records."
            category == BugReportCategory.BROKEN_ACTION || category == BugReportCategory.NAVIGATION || "crash" in low || "stuck" in low ->
                "high" to "Blocks a user workflow or leaves a screen unusable."
            category == BugReportCategory.ACCESSIBILITY || category == BugReportCategory.PERFORMANCE ->
                "medium" to "Degrades usability or assistive access without blocking all flows."
            else ->
                "low" to "Cosmetic or localized issue with an available workaround."
        }
    }

    fun buildSanitizedReport(
        category: BugReportCategory,
        route: String,
        subArea: String = "",
        appVersion: String,
        buildSha: String,
        androidVersion: String,
        deviceModel: String,
        screenSpec: String,
        expectedBehavior: String,
        actualBehavior: String,
        reproSteps: String,
        sanitizedLogExcerpt: String = "",
        includeScreenshotNotice: Boolean = false,
        includeRecordingOptIn: Boolean = false,
        nowIso: String
    ): BugReportRecord {
        val expected = redactSensitiveText(expectedBehavior.trim())
        val actual = redactSensitiveText(actualBehavior.trim())
        val repro = redactSensitiveText(reproSteps.trim())
        val safeRoute = route.trim().ifBlank { "unknown" }
        val title = redactSensitiveText("${category.label} on $safeRoute: ${actual.take(60)}")
        val (sev, rationale) = inferSeverity(category, actual)
        val fp = computeStableFingerprint("user_report", category.id, safeRoute, "$title $actual")
        val attachments = buildList {
            if (sanitizedLogExcerpt.isNotBlank()) {
                val tail = redactSensitiveText(sanitizedLogExcerpt.trim()).lines().takeLast(20).joinToString("\n")
                add(BugReportAttachment("att_log_$fp", "sanitized_log_excerpt", "Sanitized log excerpt (max 20 lines)", tail, true))
            }
            if (includeScreenshotNotice) {
                add(
                    BugReportAttachment(
                        "att_shot_$fp",
                        "screenshot_notice",
                        "Screenshot metadata (no automatic background capture)",
                        "Route=$safeRoute, Device=$deviceModel, Screen=$screenSpec",
                        true
                    )
                )
            }
            if (includeRecordingOptIn) {
                add(
                    BugReportAttachment(
                        "att_rec_$fp",
                        "screen_recording_opt_in",
                        "Opt-in screen recording consent (manual attach only)",
                        "Never recorded automatically in the background.",
                        true
                    )
                )
            }
        }
        return BugReportRecord(
            id = "bug_${fp}_${nowIso.filter { it.isDigit() }.take(14)}",
            fingerprint = fp,
            title = title,
            category = category,
            severity = sev,
            severityRationale = rationale,
            status = BugReportStatus.OPEN,
            route = safeRoute,
            subArea = subArea.trim(),
            appVersion = appVersion,
            buildSha = buildSha,
            androidVersion = androidVersion,
            deviceModel = deviceModel,
            screenSpec = screenSpec,
            expectedBehavior = expected,
            actualBehavior = actual,
            reproSteps = repro,
            attachments = attachments,
            rawDbAttached = false,
            fullStateAttached = false,
            firstSeenIso = nowIso,
            lastSeenIso = nowIso,
            affectedCommits = listOf(buildSha).filter { it.isNotBlank() }
        )
    }

    /**
     * Enforces regression closure: marking VERIFIED_FIXED requires a fixed SHA,
     * regression test name, and passing result.
     */
    fun canMarkVerifiedFixed(
        verifiedFixedSha: String?,
        regressionTestName: String?,
        regressionTestPassed: Boolean
    ): Boolean = !verifiedFixedSha.isNullOrBlank() &&
        !regressionTestName.isNullOrBlank() &&
        regressionTestPassed

    fun groupCascadingFindings(
        items: List<Triple<String, String, String>> // (source, location, message)
    ): List<GroupedCascadeIncident> {
        val grouped = linkedMapOf<String, MutableList<Pair<String, String>>>()
        for ((source, location, message) in items) {
            val baseFile = location.replace(Regex(""":\d+(?::\d+)?$"""), "").trim().ifBlank { source }
            val key = "${source.lowercase()}|${baseFile.lowercase()}"
            grouped.getOrPut(key) { mutableListOf() }.add(source to redactSensitiveText(message))
        }
        return grouped.entries.map { (key, entries) ->
            val src = key.substringBefore('|')
            val file = key.substringAfter('|')
            GroupedCascadeIncident(
                parentLocation = file,
                source = src,
                summary = entries.first().second,
                severity = if (src == "gradle_compile") "high" else "medium",
                childCount = (entries.size - 1).coerceAtLeast(0),
                childSummaries = entries.drop(1).map { it.second }
            )
        }
    }

    fun formatMarkdown(report: BugReportRecord): String = buildString {
        appendLine("# [Cairn Bug] ${report.title}")
        appendLine()
        appendLine("- **Fingerprint:** `${report.fingerprint}`")
        appendLine("- **Category:** `${report.category.id}` | **Severity:** `${report.severity}` (${report.severityRationale})")
        appendLine("- **Route:** `${report.route}`${if (report.subArea.isNotBlank()) " (${report.subArea})" else ""}")
        appendLine("- **Build:** `v${report.appVersion}` (`${report.buildSha}`) | **Android:** `${report.androidVersion}` | **Device:** `${report.deviceModel}` (`${report.screenSpec}`)")
        appendLine("- **Raw DB attached:** `false` | **Full state attached:** `false`")
        appendLine()
        appendLine("## Expected Behavior")
        appendLine(report.expectedBehavior.ifBlank { "_Not provided_" })
        appendLine()
        appendLine("## Actual Behavior")
        appendLine(report.actualBehavior.ifBlank { "_Not provided_" })
        appendLine()
        appendLine("## Reproduction Steps")
        appendLine(report.reproSteps.ifBlank { "_Not provided_" })
        val included = report.attachments.filter { it.included }
        if (included.isNotEmpty()) {
            appendLine()
            appendLine("## Sanitized Attachments")
            included.forEach { att ->
                appendLine("- **${att.label}**")
                appendLine("```")
                appendLine(att.contentPreview)
                appendLine("```")
            }
        }
    }
}
