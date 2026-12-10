package com.selfcarehero.nativeapp.plugins

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.text.Normalizer
import java.time.Instant

/**
 * Phase 4 Tier-2 Multi-Screen Local-Domain Engine:
 * - Deterministic local search & filter across isolated plugin records (`tags`, `para_category`, drafts, favorites, archived)
 * - Offline `[[WikiLink]]` parser & backlink indexer with safe dangling-target state + explicit user-triggered note creation
 * - Deterministic 9-step rule-based note/transcript distillation (zero AI / zero network)
 * - Tier-2 reference package & S10 fixture builders (`psycho-cybernetics`, `second-brain`, `journal-hub`)
 */

@Serializable
data class SearchQueryOptions(
    val queryText: String = "",
    val collectionId: String? = null,
    val tagFilter: String? = null,
    val paraFilter: String? = null,
    val favoritesOnly: Boolean = false,
    val draftsOnly: Boolean = false,
    val includeArchived: Boolean = false,
    val limit: Int = 100
)

@Serializable
data class SearchResultItem(
    val collectionId: String,
    val record: PluginRecordItem,
    val matchSnippet: String,
    val relevanceScore: Int
)

object PluginTier2SearchEngine {
    fun searchRecords(
        recordsByCollection: Map<String, List<PluginRecordItem>>,
        options: SearchQueryOptions
    ): List<SearchResultItem> {
        val cleanQuery = PluginTextSanitizer.sanitizeUserText(
            options.queryText,
            maxCodePoints = 200,
            preserveNewlines = false
        ).lowercase()
        val cleanTag = options.tagFilter?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
        val cleanPara = options.paraFilter?.trim()?.lowercase()?.takeIf { it.isNotBlank() }

        val targetCollections = if (!options.collectionId.isNullOrBlank()) {
            listOfNotNull(options.collectionId to (recordsByCollection[options.collectionId] ?: emptyList()))
        } else {
            recordsByCollection.entries.map { it.key to it.value }
        }

        val matches = mutableListOf<SearchResultItem>()
        for ((colId, list) in targetCollections) {
            for (rec in list) {
                if (!options.includeArchived && rec.isArchived) continue
                if (options.favoritesOnly && !rec.isFavorite) continue
                if (options.draftsOnly && !rec.isDraft) continue

                val recordTags = collectEffectiveTags(rec)
                if (cleanTag != null && recordTags.none { it.lowercase() == cleanTag }) continue

                val paraVal = rec.fields["para_category"]?.trim()?.lowercase().orEmpty()
                if (cleanPara != null && paraVal != cleanPara) continue

                if (cleanQuery.isBlank()) {
                    matches += SearchResultItem(
                        collectionId = colId,
                        record = rec,
                        matchSnippet = PluginTextSanitizer.sanitizeUserText(rec.summary, 160, preserveNewlines = false),
                        relevanceScore = if (rec.isFavorite) 2 else 1
                    )
                } else {
                    var score = 0
                    val titleVal = rec.fields["title"]?.lowercase().orEmpty()
                    val summaryLower = rec.summary.lowercase()
                    if (titleVal.contains(cleanQuery)) score += 10
                    if (summaryLower.contains(cleanQuery)) score += 6
                    if (recordTags.any { it.lowercase().contains(cleanQuery) }) score += 5
                    val matchedFieldText = rec.fields.values.firstOrNull { it.lowercase().contains(cleanQuery) }
                    if (matchedFieldText != null) score += 4

                    if (score > 0) {
                        val rawSnippet = matchedFieldText ?: rec.summary
                        matches += SearchResultItem(
                            collectionId = colId,
                            record = rec,
                            matchSnippet = PluginTextSanitizer.sanitizeUserText(rawSnippet, 180, preserveNewlines = false),
                            relevanceScore = score
                        )
                    }
                }
            }
        }

        return matches
            .sortedWith(compareByDescending<SearchResultItem> { it.relevanceScore }.thenByDescending { it.record.updatedAt })
            .take(options.limit.coerceIn(1, 500))
    }

    fun collectEffectiveTags(record: PluginRecordItem): List<String> {
        val fromField = record.fields["tags"]
            ?.split(',', ';', ' ')
            ?.map { it.trim().removePrefix("#") }
            ?.filter { it.isNotBlank() }
            .orEmpty()
        return (record.tags + fromField).distinct()
    }
}

@Serializable
data class WikiLinkToken(
    val raw: String,
    val targetTitle: String,
    val alias: String? = null,
    val normalizedKey: String
)

@Serializable
data class BacklinkReference(
    val sourceRecordId: String,
    val sourceTitle: String,
    val targetTitle: String
)

@Serializable
data class DanglingWikiLink(
    val targetTitle: String,
    val normalizedKey: String,
    val referencedByIds: List<String>
)

@Serializable
data class WikiLinkIndexReport(
    val totalNotes: Int,
    val noteTitlesByKey: Map<String, String>,
    val outgoingByRecordId: Map<String, List<WikiLinkToken>>,
    val backlinksByRecordId: Map<String, List<BacklinkReference>>,
    val danglingLinks: List<DanglingWikiLink>
)

object PluginWikiLinkEngine {
    private val wikiLinkRegex = Regex("\\[\\[([^\\]\\r\\n]{1,120})\\]\\]")

    fun normalizeTargetKey(title: String): String =
        Normalizer.normalize(title, Normalizer.Form.NFC)
            .trim()
            .replace(Regex("\\s+"), " ")
            .lowercase()

    fun extractTokens(text: String): List<WikiLinkToken> {
        if (!text.contains("[[")) return emptyList()
        val out = mutableListOf<WikiLinkToken>()
        val seenKeys = hashSetOf<String>()
        wikiLinkRegex.findAll(text).forEach { m ->
            val inner = m.groupValues[1].trim()
            if (inner.isBlank()) return@forEach
            val parts = inner.split('|', limit = 2)
            val rawTarget = PluginTextSanitizer.sanitizeUserText(parts[0], 100, preserveNewlines = false)
            if (rawTarget.isBlank() || PluginTextSanitizer.containsUnsafeMarkupOrUri(rawTarget)) return@forEach
            val alias = parts.getOrNull(1)?.let {
                PluginTextSanitizer.sanitizeUserText(it, 80, preserveNewlines = false).ifBlank { null }
            }
            val key = normalizeTargetKey(rawTarget)
            if (key.isNotBlank() && seenKeys.add(key)) {
                out += WikiLinkToken(
                    raw = m.value,
                    targetTitle = rawTarget,
                    alias = alias,
                    normalizedKey = key
                )
            }
        }
        return out
    }

    fun extractTargetTitles(text: String): List<String> = extractTokens(text).map { it.targetTitle }

    fun buildIndex(notes: List<PluginRecordItem>): WikiLinkIndexReport {
        val activeNotes = notes.filterNot { it.isArchived }
        val keyToRecord = linkedMapOf<String, PluginRecordItem>()
        val titlesByKey = linkedMapOf<String, String>()
        activeNotes.forEach { note ->
            val title = resolveNoteTitle(note)
            val key = normalizeTargetKey(title)
            if (key.isNotBlank() && !keyToRecord.containsKey(key)) {
                keyToRecord[key] = note
                titlesByKey[key] = title
            }
        }

        val outgoing = linkedMapOf<String, List<WikiLinkToken>>()
        val backlinks = linkedMapOf<String, MutableList<BacklinkReference>>()
        val danglingCollectors = linkedMapOf<String, MutableList<String>>()
        val danglingDisplay = linkedMapOf<String, String>()

        activeNotes.forEach { note ->
            val sourceTitle = resolveNoteTitle(note)
            val bodyText = note.fields["body"].orEmpty()
            val noteText = note.fields["note"].orEmpty()
            val combinedText = buildString {
                if (bodyText.isNotBlank()) {
                    append(bodyText)
                }
                if (noteText.isNotBlank()) {
                    if (isNotEmpty()) append('\n')
                    append(noteText)
                }
                if (bodyText.isBlank() && noteText.isBlank() && note.summary.isNotBlank()) {
                    append(note.summary)
                }
            }
            val parsed = extractTokens(combinedText)
            val mergedTokens = (parsed + note.wikiLinks.mapNotNull { title ->
                val clean = PluginTextSanitizer.sanitizeUserText(title, 100, preserveNewlines = false)
                val key = normalizeTargetKey(clean)
                if (clean.isBlank() || key.isBlank()) null
                else WikiLinkToken("[[$clean]]", clean, null, key)
            }).distinctBy { it.normalizedKey }

            outgoing[note.id] = mergedTokens
            mergedTokens.forEach { tok ->
                val targetRec = keyToRecord[tok.normalizedKey]
                if (targetRec != null) {
                    if (targetRec.id != note.id) {
                        backlinks.getOrPut(targetRec.id) { mutableListOf() }.add(
                            BacklinkReference(
                                sourceRecordId = note.id,
                                sourceTitle = sourceTitle,
                                targetTitle = resolveNoteTitle(targetRec)
                            )
                        )
                    }
                } else {
                    danglingDisplay.putIfAbsent(tok.normalizedKey, tok.targetTitle)
                    danglingCollectors.getOrPut(tok.normalizedKey) { mutableListOf() }.add(note.id)
                }
            }
        }

        val dangling = danglingCollectors.map { (key, refs) ->
            DanglingWikiLink(
                targetTitle = danglingDisplay[key] ?: key,
                normalizedKey = key,
                referencedByIds = refs.distinct()
            )
        }

        return WikiLinkIndexReport(
            totalNotes = activeNotes.size,
            noteTitlesByKey = titlesByKey,
            outgoingByRecordId = outgoing,
            backlinksByRecordId = backlinks.mapValues { it.value.distinctBy { b -> b.sourceRecordId } },
            danglingLinks = dangling
        )
    }

    fun resolveNoteTitle(record: PluginRecordItem): String =
        record.fields["title"]?.takeIf { it.isNotBlank() }
            ?: record.summary.substringBefore(" • ").ifBlank { record.id }

    fun createNoteRecordForDanglingTarget(
        pluginId: String,
        schemaVersion: Int,
        targetTitle: String,
        paraCategory: String = "Resource",
        nowEpochMs: Long,
        correlationId: String
    ): PluginRecordItem {
        val cleanTitle = PluginTextSanitizer.sanitizeUserText(targetTitle, 100, preserveNewlines = false)
        val nowIso = Instant.ofEpochMilli(nowEpochMs).toString()
        val recId = "rec_${nowEpochMs}_${PluginCryptoAndPath.sha256Hex((correlationId + ":" + cleanTitle).toByteArray()).take(8)}"
        return PluginRecordItem(
            id = recId,
            pluginId = pluginId,
            schemaVersion = schemaVersion,
            fields = linkedMapOf(
                "title" to cleanTitle,
                "para_category" to paraCategory,
                "body" to "Created from dangling [[${cleanTitle}]] link.",
                "tags" to "wikilink"
            ),
            summary = "Title: $cleanTitle • PARA: $paraCategory",
            createdAt = nowIso,
            updatedAt = nowIso,
            idempotencyKey = correlationId,
            tags = listOf("wikilink"),
            isDraft = false
        )
    }
}

@Serializable
data class RuleDistillationResult(
    val noticeBanner: String,
    val normalizedInputLength: Int,
    val wasTruncated: Boolean,
    val headings: List<String>,
    val bullets: List<String>,
    val openQuestions: List<String>,
    val nextActions: List<String>,
    val wikiLinks: List<String>,
    val preservedSourceLines: List<String>,
    val structuredMarkdown: String
)

/**
 * S10 Deterministic 9-Step Rule-Based Note/Transcript Distiller:
 * 1. Normalize & cap input.
 * 2. Split by headings, lines, and sentence boundaries.
 * 3. Extract bullet-like lines.
 * 4. Extract lines/clauses ending in `?` as questions.
 * 5. Detect action prefixes using fixed local list.
 * 6. Generate structured sections.
 * 7. Parse and index `[[WikiLink]]` tokens.
 * 8. Preserve unrecognized text as source material.
 * 9. Never claim AI-generated insight when only rules ran.
 */
object DeterministicRuleDistiller {
    const val NON_AI_NOTICE = "Deterministic rule-based local extraction — no AI used"

    private val actionPrefixes = listOf(
        "todo:", "action:", "next:", "follow up:", "followup:", "review:",
        "practice:", "schedule:", "try:", "decide:", "write:", "check:"
    )

    private val bulletPrefixRegex = Regex("^([-*+•]|\\d+[.)])\\s+(.+)$")

    fun distill(rawInput: String, maxChars: Int = 8_000): RuleDistillationResult {
        // Step 1: normalize & cap input safely
        val rawCodePoints = rawInput.codePointCount(0, rawInput.length)
        val normalized = PluginTextSanitizer.sanitizeUserText(rawInput, maxCodePoints = maxChars, preserveNewlines = true)
        val wasTruncated = rawCodePoints > maxChars

        if (normalized.isBlank()) {
            return RuleDistillationResult(
                noticeBanner = NON_AI_NOTICE,
                normalizedInputLength = 0,
                wasTruncated = false,
                headings = emptyList(),
                bullets = emptyList(),
                openQuestions = emptyList(),
                nextActions = emptyList(),
                wikiLinks = emptyList(),
                preservedSourceLines = emptyList(),
                structuredMarkdown = "[$NON_AI_NOTICE]\nNo source text provided."
            )
        }

        // Step 2: split by lines & sentence boundaries
        val rawLines = normalized.split('\n').map { it.trim() }.filter { it.isNotBlank() }

        val headings = mutableListOf<String>()
        val bullets = mutableListOf<String>()
        val openQuestions = mutableListOf<String>()
        val nextActions = mutableListOf<String>()
        val preservedSourceLines = mutableListOf<String>()

        for (line in rawLines) {
            // Check headings first
            if (line.startsWith("#")) {
                val cleanHeading = line.trimStart('#').trim()
                if (cleanHeading.isNotBlank()) headings += cleanHeading
                continue
            }

            var matchedStructure = false

            // Step 3: extract bullet-like lines
            val bulletMatch = bulletPrefixRegex.matchEntire(line)
            val contentText = if (bulletMatch != null) {
                val b = bulletMatch.groupValues[2].trim()
                if (b.isNotBlank()) {
                    bullets += b
                    matchedStructure = true
                }
                b
            } else {
                line
            }

            // Step 4: extract lines or sentences ending in '?'
            val sentences = contentText
                .split(Regex("(?<=[.!?])\\s+"))
                .map { it.trim() }
                .filter { it.isNotBlank() }

            for (sentence in sentences) {
                if (sentence.endsWith("?")) {
                    openQuestions += sentence
                    matchedStructure = true
                }
            }

            // Step 5: detect action prefixes from fixed local list
            val lowerLine = contentText.lowercase()
            if (actionPrefixes.any { lowerLine.startsWith(it) }) {
                nextActions += contentText
                matchedStructure = true
            }

            // Step 8: preserve unrecognized lines as source material
            if (!matchedStructure) {
                preservedSourceLines += line
            }
        }

        // Step 7: parse & index [[WikiLink]] tokens
        val wikiLinks = PluginWikiLinkEngine.extractTargetTitles(normalized)

        // Step 6 & Step 9: generate structured sections with explicit non-AI disclaimer
        val md = buildString {
            appendLine("Notice: $NON_AI_NOTICE")
            if (wasTruncated) {
                appendLine("(Input capped cleanly at $maxChars Unicode characters.)")
            }
            if (headings.isNotEmpty()) {
                appendLine()
                appendLine("Headings:")
                headings.distinct().forEach { appendLine("- $it") }
            }
            if (bullets.isNotEmpty()) {
                appendLine()
                appendLine("Key Points:")
                bullets.distinct().forEach { appendLine("- $it") }
            }
            if (nextActions.isNotEmpty()) {
                appendLine()
                appendLine("Next Actions (Rule Prefix Match):")
                nextActions.distinct().forEach { appendLine("- $it") }
            }
            if (openQuestions.isNotEmpty()) {
                appendLine()
                appendLine("Open Questions:")
                openQuestions.distinct().forEach { appendLine("- $it") }
            }
            if (wikiLinks.isNotEmpty()) {
                appendLine()
                appendLine("Linked Notes Index:")
                wikiLinks.distinct().forEach { appendLine("- [[$it]]") }
            }
            if (preservedSourceLines.isNotEmpty()) {
                appendLine()
                appendLine("Preserved Source Material:")
                preservedSourceLines.forEach { appendLine(it) }
            }
        }.trim()

        return RuleDistillationResult(
            noticeBanner = NON_AI_NOTICE,
            normalizedInputLength = normalized.length,
            wasTruncated = wasTruncated,
            headings = headings.distinct(),
            bullets = bullets.distinct(),
            openQuestions = openQuestions.distinct(),
            nextActions = nextActions.distinct(),
            wikiLinks = wikiLinks.distinct(),
            preservedSourceLines = preservedSourceLines,
            structuredMarkdown = md
        )
    }
}

/**
 * Phase 4b–4d Canonical Tier-2 Reference Plugins & S10 Conformance Fixtures.
 */
object Tier2ReferencePluginFactory {

    fun buildAllReferencePackageEntries(): Map<String, Map<String, ByteArray>> = linkedMapOf(
        "psycho-cybernetics.bloomplugin" to buildPsychoCyberneticsPackageEntries(),
        "second-brain.bloomplugin" to buildSecondBrainPackageEntries(),
        "journal-hub.bloomplugin" to buildJournalHubPackageEntries()
    )

    fun starterTemplatesForTier2(): List<PluginStarterTemplate> = listOf(
        PluginStarterTemplate(
            id = "tpl_psycho_cybernetics",
            title = "Psycho-Cybernetics (Tier 2)",
            summary = "Non-clinical multi-screen reflective workspace: Belief Audit, Theater of the Mind timer, Success Log.",
            draft = draftFromPackage(
                draftId = "draft_psycho_cybernetics",
                manifest = psychoCyberneticsManifest(),
                document = psychoCyberneticsDocument()
            )
        ),
        PluginStarterTemplate(
            id = "tpl_second_brain",
            title = "Second Brain Notes (Tier 2)",
            summary = "Daily Scratchpad, Atomic Notes with [[WikiLink]] backlinks & PARA tags, 9-step Rule Distiller, Search.",
            draft = draftFromPackage(
                draftId = "draft_second_brain",
                manifest = secondBrainManifest(),
                document = secondBrainDocument()
            )
        ),
        PluginStarterTemplate(
            id = "tpl_journal_hub",
            title = "Journal Hub (Tier 2)",
            summary = "Multi-screen private journal with entry templates, user-authored mood labels, drafts/tags/favorites & search.",
            draft = draftFromPackage(
                draftId = "draft_journal_hub",
                manifest = journalHubManifest(),
                document = journalHubDocument()
            )
        )
    )

    private fun draftFromPackage(
        draftId: String,
        manifest: PluginManifest,
        document: PluginDocument
    ): EditorDraftDocument {
        return EditorDraftDocument(
            draftId = draftId,
            pluginId = manifest.pluginId,
            displayName = manifest.displayName,
            description = manifest.description,
            version = manifest.version,
            tier = manifest.tier,
            targetSlots = manifest.targetSlots,
            requestedCapabilities = manifest.requestedCapabilities,
            document = document,
            routes = document.routes.map { r ->
                BuilderRouteDef(
                    routeId = r.routeId,
                    path = "plugin://${manifest.pluginId}/${r.routeId}",
                    screenId = "screen_${r.routeId}",
                    slotId = PluginSlotId.APPROVED_PLUGIN_DETAIL.id
                )
            }
        )
    }

    // =========================================================================
    // 4b. PSYCHO-CYBERNETICS (org.cairn.psycho-cybernetics, Tier 2)
    // =========================================================================
    fun psychoCyberneticsManifest(): PluginManifest = PluginManifest(
        schemaVersion = 1,
        pluginApiVersion = 1,
        pluginId = "org.cairn.psycho-cybernetics",
        version = "1.0.0",
        versionCode = 1,
        tier = 2,
        displayName = "Psycho-Cybernetics",
        description = "Reflective self-image audit, Theater of the Mind rehearsal, and Success Log inspired by Maxwell Maltz (non-clinical reflection only).",
        author = "Cairn Contributors",
        license = "MIT",
        provenance = "local_unsigned_dev",
        signatureStatus = "UNSIGNED_DEVELOPMENT_HUMAN_REVIEW_REQUIRED",
        targetSlots = listOf(PluginSlotId.APPROVED_PLUGIN_DETAIL.id),
        requestedCapabilities = listOf(
            PluginCapability.PLUGIN_METADATA.id,
            PluginCapability.PLUGIN_STORAGE.id,
            PluginCapability.PLUGIN_THEME_TOKENS.id,
            PluginCapability.PLUGIN_LOCAL_COMPUTATION.id
        ),
        storage = PluginStorageSpec(
            namespace = "org.cairn.psycho-cybernetics",
            schemaVersion = 1,
            quotaBytes = 2_097_152,
            retention = "user-controlled"
        ),
        assets = listOf("assets/icon.svg"),
        dataSchemaVersion = 1
    )

    fun psychoCyberneticsDocument(): PluginDocument = PluginDocument(
        schemaVersion = 1,
        routes = listOf(
            PluginScreenRouteDef("overview", "Overview", "Non-clinical disclaimer & hub navigation"),
            PluginScreenRouteDef("belief_audit", "Belief Audit", "Separate observable facts from opinion and optional reframe"),
            PluginScreenRouteDef("theater_of_mind", "Theater of the Mind", "4-step guided mental rehearsal + bounded countdown"),
            PluginScreenRouteDef("success_log", "Success Log", "Track wins and Course-Correction adjustments")
        ),
        collections = listOf(
            PluginCollectionDef("beliefs", "Self-Image Beliefs", searchableFields = listOf("belief", "evidence_facts", "assumptions_opinion", "reframe_optional")),
            PluginCollectionDef("theater_sessions", "Mental Rehearsal Sessions", searchableFields = listOf("step_1_cue", "step_2_sensory", "step_4_reflection")),
            PluginCollectionDef("success_logs", "Success & Course-Correction Log", searchableFields = listOf("success_win", "trigger", "automatic_response", "objective_observation", "next_small_adjustment"))
        ),
        variables = listOf(
            PluginVariableDef("belief", "Self-image belief to examine", PluginValueType.TEXT.id, required = true, maxLength = 400),
            PluginVariableDef("evidence_facts", "Observable facts (what a camera would see)", PluginValueType.TEXT.id, required = true, maxLength = 1_000),
            PluginVariableDef("assumptions_opinion", "Unverified assumptions or opinion", PluginValueType.TEXT.id, required = true, maxLength = 1_000),
            PluginVariableDef("reframe_optional", "Optional grounded reframe", PluginValueType.TEXT.id, required = false, maxLength = 600),
            PluginVariableDef("step_1_cue", "Step 1: Physical relaxation cue", PluginValueType.TEXT.id, required = true, maxLength = 400),
            PluginVariableDef("step_2_sensory", "Step 2: Calm sensory rehearsal detail", PluginValueType.TEXT.id, required = true, maxLength = 800),
            PluginVariableDef("step_3_action", "Step 3: Intended steady response", PluginValueType.TEXT.id, required = true, maxLength = 600),
            PluginVariableDef("step_4_reflection", "Step 4: Post-session reflection", PluginValueType.TEXT.id, required = false, maxLength = 800),
            PluginVariableDef("success_win", "Completed win or steady follow-through", PluginValueType.TEXT.id, required = true, maxLength = 400),
            PluginVariableDef("trigger", "Trigger situation", PluginValueType.TEXT.id, required = true, maxLength = 400),
            PluginVariableDef("automatic_response", "Automatic habit response", PluginValueType.TEXT.id, required = true, maxLength = 400),
            PluginVariableDef("objective_observation", "Objective observation (no judgment)", PluginValueType.TEXT.id, required = true, maxLength = 600),
            PluginVariableDef("next_small_adjustment", "Next small adjustment", PluginValueType.TEXT.id, required = true, maxLength = 500),
            PluginVariableDef("tags", "Comma-separated tags (optional)", PluginValueType.TEXT.id, required = false, maxLength = 120)
        ),
        nodes = listOf(
            // Overview
            PluginNodeDef(
                nodeId = "card_pc_disclaimer",
                routeId = "overview",
                type = PluginNodeType.CARD.id,
                title = "Reflective Practice Notice (Non-Clinical)",
                body = "Inspired by Maxwell Maltz's Psycho-Cybernetics. This offline workspace is a self-guided reflective exercise only — it is not medical care, therapy, psychological diagnosis, or treatment.",
                orderIndex = 0,
                themeToken = "primary",
                capabilityRequired = PluginCapability.PLUGIN_METADATA.id,
                accessibilityLabel = "Non-clinical reflection disclaimer"
            ),
            PluginNodeDef(
                nodeId = "nav_pc_belief",
                routeId = "overview",
                type = PluginNodeType.NAVIGATE_ROUTE.id,
                title = "Self-Image Belief Audit",
                body = "Separate observable facts from opinion and draft an optional grounded reframe.",
                orderIndex = 1,
                themeToken = "surface",
                actionLabel = "Open Belief Audit",
                targetRouteId = "belief_audit",
                capabilityRequired = PluginCapability.PLUGIN_LOCAL_COMPUTATION.id
            ),
            PluginNodeDef(
                nodeId = "nav_pc_theater",
                routeId = "overview",
                type = PluginNodeType.NAVIGATE_ROUTE.id,
                title = "Theater of the Mind (Guided)",
                body = "4-step sensory rehearsal with bounded 5-minute countdown and post-session reflection.",
                orderIndex = 2,
                themeToken = "surfaceVariant",
                actionLabel = "Open Mental Rehearsal",
                targetRouteId = "theater_of_mind",
                capabilityRequired = PluginCapability.PLUGIN_LOCAL_COMPUTATION.id
            ),
            PluginNodeDef(
                nodeId = "nav_pc_success",
                routeId = "overview",
                type = PluginNodeType.NAVIGATE_ROUTE.id,
                title = "Success Log & Course Correction",
                body = "Record wins and step through trigger -> response -> observation -> next small adjustment.",
                orderIndex = 3,
                themeToken = "surface",
                actionLabel = "Open Success Log",
                targetRouteId = "success_log",
                capabilityRequired = PluginCapability.PLUGIN_LOCAL_COMPUTATION.id
            ),

            // Screen 2: Belief Audit
            PluginNodeDef(
                nodeId = "form_belief_audit",
                routeId = "belief_audit",
                type = PluginNodeType.FORM.id,
                title = "Self-Image Belief Audit",
                body = "Write the belief, separate objective facts from assumptions/opinion, and add an optional reframe.",
                orderIndex = 4,
                themeToken = "surface",
                actionLabel = "Save Belief Audit",
                capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
                recordCollection = "beliefs",
                fields = listOf(
                    PluginFieldDef("f_pc_belief", "Belief under review", "belief", PluginValueType.TEXT.id, required = true, maxLength = 400, placeholder = "e.g. I always freeze on hard tasks"),
                    PluginFieldDef("f_pc_facts", "Observable Facts (objective evidence)", "evidence_facts", PluginValueType.TEXT.id, required = true, maxLength = 1000, placeholder = "e.g. Completed 3 small sprints this week"),
                    PluginFieldDef("f_pc_opinion", "Assumptions / Opinion", "assumptions_opinion", PluginValueType.TEXT.id, required = true, maxLength = 1000, placeholder = "e.g. Discomfort means inability"),
                    PluginFieldDef("f_pc_reframe", "Optional Balanced Reframe", "reframe_optional", PluginValueType.TEXT.id, required = false, maxLength = 600, placeholder = "e.g. Pausing before starting is trainable"),
                    PluginFieldDef("f_pc_belief_tags", "Tags", "tags", PluginValueType.TEXT.id, required = false, maxLength = 120, placeholder = "self-image, focus")
                )
            ),
            PluginNodeDef(
                nodeId = "list_beliefs",
                routeId = "belief_audit",
                type = PluginNodeType.RECORD_LIST.id,
                title = "Saved Belief Audits",
                body = "Stored privately inside org.cairn.psycho-cybernetics.",
                orderIndex = 5,
                themeToken = "surfaceVariant",
                capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
                recordCollection = "beliefs",
                emptyStateMessage = "No belief audits recorded yet."
            ),
            PluginNodeDef(
                nodeId = "del_belief",
                routeId = "belief_audit",
                type = PluginNodeType.DELETE_RECORD.id,
                title = "Delete Belief Audit",
                orderIndex = 6,
                themeToken = "error",
                actionLabel = "Delete Audit",
                capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
                recordCollection = "beliefs",
                requiresConfirmation = true,
                confirmationPrompt = "Remove this belief audit from plugin storage?"
            ),

            // Screen 3: Theater of the Mind
            PluginNodeDef(
                nodeId = "timer_theater",
                routeId = "theater_of_mind",
                type = PluginNodeType.TIMER_COUNTDOWN.id,
                title = "Guided Rehearsal Countdown (5 min UI timer)",
                body = "Optional calm visual timer (in-memory UI only — never schedules system alarms).",
                orderIndex = 7,
                themeToken = "secondary",
                timerMinutes = 5,
                capabilityRequired = PluginCapability.PLUGIN_LOCAL_COMPUTATION.id
            ),
            PluginNodeDef(
                nodeId = "form_theater",
                routeId = "theater_of_mind",
                type = PluginNodeType.FORM.id,
                title = "Theater of the Mind — 4-Step Practice",
                body = "Follow steps 1 through 4 calmly and save your post-session reflection.",
                orderIndex = 8,
                themeToken = "surface",
                actionLabel = "Save Rehearsal Session",
                capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
                recordCollection = "theater_sessions",
                fields = listOf(
                    PluginFieldDef("f_th_1", "Step 1: Relaxation cue (shoulders/breath)", "step_1_cue", PluginValueType.TEXT.id, required = true, maxLength = 400, placeholder = "Unclench jaw, slow exhale"),
                    PluginFieldDef("f_th_2", "Step 2: Sensory rehearsal detail", "step_2_sensory", PluginValueType.TEXT.id, required = true, maxLength = 800, placeholder = "See workspace clearly, calm posture"),
                    PluginFieldDef("f_th_3", "Step 3: Intended steady action", "step_3_action", PluginValueType.TEXT.id, required = true, maxLength = 600, placeholder = "Open first file for 10 calm minutes"),
                    PluginFieldDef("f_th_4", "Step 4: Post-session reflection", "step_4_reflection", PluginValueType.TEXT.id, required = false, maxLength = 800, placeholder = "Noticed less resistance")
                )
            ),
            PluginNodeDef(
                nodeId = "list_theater",
                routeId = "theater_of_mind",
                type = PluginNodeType.RECORD_LIST.id,
                title = "Recent Rehearsal Sessions",
                orderIndex = 9,
                themeToken = "surfaceVariant",
                capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
                recordCollection = "theater_sessions",
                emptyStateMessage = "No rehearsal sessions saved yet."
            ),

            // Screen 4: Success Log + Course Correction
            PluginNodeDef(
                nodeId = "form_success_log",
                routeId = "success_log",
                type = PluginNodeType.FORM.id,
                title = "Success Log & Course-Correction Loop",
                body = "Log a win and trace: Trigger -> Automatic Response -> Objective Observation -> Next Small Adjustment.",
                orderIndex = 10,
                themeToken = "surface",
                actionLabel = "Save Course Correction",
                capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
                recordCollection = "success_logs",
                fields = listOf(
                    PluginFieldDef("f_sl_win", "Success / Steady Moment", "success_win", PluginValueType.TEXT.id, required = true, maxLength = 400, placeholder = "Stayed with single task 20m"),
                    PluginFieldDef("f_sl_trig", "Trigger", "trigger", PluginValueType.TEXT.id, required = true, maxLength = 400, placeholder = "Felt rushed at 2pm"),
                    PluginFieldDef("f_sl_auto", "Automatic Response", "automatic_response", PluginValueType.TEXT.id, required = true, maxLength = 400, placeholder = "Reached for phone"),
                    PluginFieldDef("f_sl_obs", "Objective Observation", "objective_observation", PluginValueType.TEXT.id, required = true, maxLength = 600, placeholder = "Needed a 2-min break between blocks"),
                    PluginFieldDef("f_sl_adj", "Next Small Adjustment", "next_small_adjustment", PluginValueType.TEXT.id, required = true, maxLength = 500, placeholder = "Put phone outside reach before starting")
                )
            ),
            PluginNodeDef(
                nodeId = "search_success",
                routeId = "success_log",
                type = PluginNodeType.SEARCH_BAR.id,
                title = "Filter Success Log",
                body = "Offline local search across saved course-correction entries.",
                orderIndex = 11,
                themeToken = "surfaceVariant",
                recordCollection = "success_logs",
                capabilityRequired = PluginCapability.PLUGIN_STORAGE.id
            ),
            PluginNodeDef(
                nodeId = "list_success_log",
                routeId = "success_log",
                type = PluginNodeType.RECORD_LIST.id,
                title = "Success & Adjustment History",
                orderIndex = 12,
                themeToken = "surfaceVariant",
                capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
                recordCollection = "success_logs",
                emptyStateMessage = "No course-correction logs saved yet."
            ),
            PluginNodeDef(
                nodeId = "del_success",
                routeId = "success_log",
                type = PluginNodeType.DELETE_RECORD.id,
                title = "Delete Success Log Entry",
                orderIndex = 13,
                themeToken = "error",
                actionLabel = "Delete Entry",
                capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
                recordCollection = "success_logs",
                requiresConfirmation = true,
                confirmationPrompt = "Delete this success log entry from plugin storage?"
            )
        )
    )

    fun buildPsychoCyberneticsPackageEntries(): Map<String, ByteArray> {
        val manifest = psychoCyberneticsManifest()
        val doc = psychoCyberneticsDocument()
        val validFixture = """
            {
              "suite": "psycho-cybernetics-conformance",
              "pluginId": "org.cairn.psycho-cybernetics",
              "deterministicClockUtc": "2026-12-07T08:00:00Z",
              "steps": [
                {
                  "stepId": "pc-valid-belief-1",
                  "nodeId": "form_belief_audit",
                  "collection": "beliefs",
                  "input": {
                    "belief": "I lose momentum after interruptions",
                    "evidence_facts": "Resumed task twice within 3 minutes today",
                    "assumptions_opinion": "Interruptions always ruin the whole block",
                    "reframe_optional": "Restarting takes one calm breath",
                    "tags": "focus, self-image",
                    "correlationId": "pc-corr-1"
                  },
                  "expectedOutcome": { "status": "saved", "recordsCreated": 1 }
                },
                {
                  "stepId": "pc-valid-success-2",
                  "nodeId": "form_success_log",
                  "collection": "success_logs",
                  "input": {
                    "success_win": "Returned cleanly after midday pause",
                    "trigger": "Inbox alert",
                    "automatic_response": "Tab switching",
                    "objective_observation": "Single step note kept focus grounded",
                    "next_small_adjustment": "Mute tabs during 25m block",
                    "correlationId": "pc-corr-2"
                  },
                  "expectedOutcome": { "status": "saved", "recordsCreated": 1 }
                }
              ]
            }
        """.trimIndent() + "\n"

        val invalidFixture = """
            {
              "suite": "psycho-cybernetics-conformance",
              "pluginId": "org.cairn.psycho-cybernetics",
              "deterministicClockUtc": "2026-12-07T08:00:00Z",
              "cases": [
                {
                  "caseId": "pc-missing-facts",
                  "nodeId": "form_belief_audit",
                  "input": { "belief": "Hard task", "evidence_facts": "", "assumptions_opinion": "Maybe too hard", "correlationId": "pc-bad-1" },
                  "expectedOutcome": { "status": "rejected" }
                },
                {
                  "caseId": "pc-host-read-denied",
                  "syntheticPackageMutation": { "screenNodeType": "audio.play", "requestedCapability": "host.read.today_summary" },
                  "expectedOutcome": { "status": "rejected" }
                }
              ]
            }
        """.trimIndent() + "\n"

        val offlineReopenFixture = """
            {
              "suite": "psycho-cybernetics-conformance",
              "pluginId": "org.cairn.psycho-cybernetics",
              "collection": "success_logs",
              "seededRecord": {
                "id": "rec-pc-seed-1",
                "fields": { "success_win": "Calm start", "trigger": "Morning", "automatic_response": "Hesitate", "objective_observation": "2m start helped", "next_small_adjustment": "Keep timer visible" },
                "summary": "Calm start • Next: Keep timer visible",
                "correlationId": "pc-seed-1"
              },
              "deleteNodeId": "del_success"
            }
        """.trimIndent() + "\n"

        val expectedResults = """
            {
              "suite": "psycho-cybernetics-conformance",
              "tier": 2,
              "globalInvariants": {
                "hostDataRead": "none",
                "hostDataWritten": "none",
                "networkCallsAllowed": 0,
                "alarmAccess": "denied",
                "nonClinicalDisclaimerRequired": true
              }
            }
        """.trimIndent() + "\n"

        val iconSvg = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64" width="64" height="64" role="img" aria-label="Psycho-Cybernetics Compass">
              <circle cx="32" cy="32" r="24" fill="none" stroke="#3D7D62" stroke-width="4"/>
              <circle cx="32" cy="32" r="6" fill="#E86A24"/>
            </svg>
        """.trimIndent() + "\n"

        val readme = """
            # Psycho-Cybernetics (v1.0.0 — Tier 2)
            - Reflective self-guided workspace inspired by Maxwell Maltz's *Psycho-Cybernetics*.
            - Non-clinical tool: never provides medical advice, therapy, or diagnosis.
            - Offline-only isolated plugin storage under `org.cairn.psycho-cybernetics`.
        """.trimIndent() + "\n"

        return packageEntriesWithChecksums(
            manifest = manifest,
            document = doc,
            extraTextFiles = mapOf(
                "assets/icon.svg" to iconSvg,
                "docs/README.md" to readme,
                "tests/valid-submit.json" to validFixture,
                "tests/invalid-submit.json" to invalidFixture,
                "tests/offline-reopen.json" to offlineReopenFixture,
                "tests/expected-results.json" to expectedResults
            )
        )
    }

    // =========================================================================
    // 4c. SECOND BRAIN NOTES (org.cairn.second-brain, Tier 2)
    // =========================================================================
    fun secondBrainManifest(): PluginManifest = PluginManifest(
        schemaVersion = 1,
        pluginApiVersion = 1,
        pluginId = "org.cairn.second-brain",
        version = "1.0.0",
        versionCode = 1,
        tier = 2,
        displayName = "Second Brain Notes",
        description = "Daily scratchpad, atomic notes with [[WikiLink]] backlinks & PARA tags, deterministic 9-step rule distillation, and offline local search.",
        author = "Cairn Contributors",
        license = "MIT",
        provenance = "local_unsigned_dev",
        signatureStatus = "UNSIGNED_DEVELOPMENT_HUMAN_REVIEW_REQUIRED",
        targetSlots = listOf(PluginSlotId.APPROVED_PLUGIN_DETAIL.id),
        requestedCapabilities = listOf(
            PluginCapability.PLUGIN_METADATA.id,
            PluginCapability.PLUGIN_STORAGE.id,
            PluginCapability.PLUGIN_THEME_TOKENS.id,
            PluginCapability.PLUGIN_LOCAL_COMPUTATION.id
        ),
        storage = PluginStorageSpec(
            namespace = "org.cairn.second-brain",
            schemaVersion = 1,
            quotaBytes = 2_097_152,
            retention = "user-controlled"
        ),
        assets = listOf("assets/icon.svg"),
        dataSchemaVersion = 1
    )

    fun secondBrainDocument(): PluginDocument = PluginDocument(
        schemaVersion = 1,
        routes = listOf(
            PluginScreenRouteDef("scratchpad", "Scratchpad", "Quick daily capture and links to atomic notes"),
            PluginScreenRouteDef("notes", "Atomic Notes", "PARA notes with offline [[WikiLink]] parsing, backlinks, and dangling-link creation"),
            PluginScreenRouteDef("distill", "Rule Distill", "Deterministic 9-step rule-based extraction (no AI used)"),
            PluginScreenRouteDef("search", "Search & PARA", "Offline local full-text, PARA, tag, draft, and favorite filter")
        ),
        collections = listOf(
            PluginCollectionDef("scratchpad", "Daily Scratchpad", searchableFields = listOf("scratch_text")),
            PluginCollectionDef("notes", "Atomic Notes", searchableFields = listOf("title", "para_category", "body", "tags")),
            PluginCollectionDef("distillations", "Rule-Based Distillations", searchableFields = listOf("source_text", "distilled_summary"))
        ),
        variables = listOf(
            PluginVariableDef("scratch_text", "Quick daily capture", PluginValueType.TEXT.id, required = true, maxLength = 2_000),
            PluginVariableDef("title", "Atomic note title", PluginValueType.TEXT.id, required = true, maxLength = 120),
            PluginVariableDef("para_category", "PARA category", PluginValueType.ENUM.id, required = true, enumOptions = listOf("Project", "Area", "Resource", "Archive"), defaultValue = "Project"),
            PluginVariableDef("body", "Note content (supports [[WikiLink]] syntax)", PluginValueType.TEXT.id, required = true, maxLength = 8_000),
            PluginVariableDef("tags", "Tags (comma-separated)", PluginValueType.TEXT.id, required = false, maxLength = 200),
            PluginVariableDef("is_draft", "Save as draft", PluginValueType.BOOLEAN.id, required = false, defaultValue = "false"),
            PluginVariableDef("distill_input", "Source text to distill offline", PluginValueType.TEXT.id, required = false, maxLength = 8_000)
        ),
        nodes = listOf(
            // Screen 1: Daily Scratchpad
            PluginNodeDef(
                nodeId = "card_sb_home",
                routeId = "scratchpad",
                type = PluginNodeType.CARD.id,
                title = "Second Brain Workspace (Zettelkasten & PARA)",
                body = "Capture fast thoughts here, link concepts with [[Note Title]] inside Atomic Notes, and organize by Project, Area, Resource, or Archive — 100% offline.",
                orderIndex = 0,
                themeToken = "primary",
                capabilityRequired = PluginCapability.PLUGIN_METADATA.id
            ),
            PluginNodeDef(
                nodeId = "form_scratchpad",
                routeId = "scratchpad",
                type = PluginNodeType.FORM.id,
                title = "Daily Scratchpad",
                body = "Quick fleeting notes saved in isolated plugin storage.",
                orderIndex = 1,
                themeToken = "surface",
                actionLabel = "Capture Thought",
                capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
                recordCollection = "scratchpad",
                fields = listOf(
                    PluginFieldDef("f_sb_scratch", "Fleeting note", "scratch_text", PluginValueType.TEXT.id, required = true, maxLength = 2000, placeholder = "Idea, quote, or [[Topic]] to revisit later")
                )
            ),
            PluginNodeDef(
                nodeId = "list_scratchpad",
                routeId = "scratchpad",
                type = PluginNodeType.RECORD_LIST.id,
                title = "Recent Scratchpad Captures",
                orderIndex = 2,
                themeToken = "surfaceVariant",
                capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
                recordCollection = "scratchpad",
                emptyStateMessage = "Scratchpad is empty."
            ),

            // Screen 2: Atomic Notes + WikiLinks + Backlinks
            PluginNodeDef(
                nodeId = "form_atomic_note",
                routeId = "notes",
                type = PluginNodeType.FORM.id,
                title = "Atomic Note Capture (PARA + [[WikiLink]])",
                body = "Link existing or new ideas with [[Target Note]]. Safe text rendering prevents markup/formula injection.",
                orderIndex = 3,
                themeToken = "surface",
                actionLabel = "Save Atomic Note",
                capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
                recordCollection = "notes",
                fields = listOf(
                    PluginFieldDef("f_sb_title", "Note title", "title", PluginValueType.TEXT.id, required = true, maxLength = 120, placeholder = "e.g. Zettelkasten Method"),
                    PluginFieldDef("f_sb_para", "PARA tag", "para_category", PluginValueType.ENUM.id, required = true, enumOptions = listOf("Project", "Area", "Resource", "Archive")),
                    PluginFieldDef("f_sb_body", "Body (use [[Title]] links)", "body", PluginValueType.TEXT.id, required = true, maxLength = 8000, placeholder = "Explain one atomic idea and connect [[Related Note]]"),
                    PluginFieldDef("f_sb_tags", "Additional tags", "tags", PluginValueType.TEXT.id, required = false, maxLength = 200, placeholder = "pkm, synthesis"),
                    PluginFieldDef("f_sb_draft", "Keep as Draft", "is_draft", PluginValueType.BOOLEAN.id, required = false)
                )
            ),
            PluginNodeDef(
                nodeId = "wikilinks_notes",
                routeId = "notes",
                type = PluginNodeType.WIKILINK_INDEX.id,
                title = "[[WikiLink]] Backlinks & Dangling Links",
                body = "Uncreated targets show a safe uncreated state. Tap Create Note to instantiate one cleanly.",
                orderIndex = 4,
                themeToken = "secondary",
                recordCollection = "notes",
                linkTargetCollection = "notes",
                capabilityRequired = PluginCapability.PLUGIN_STORAGE.id
            ),
            PluginNodeDef(
                nodeId = "list_atomic_notes",
                routeId = "notes",
                type = PluginNodeType.RECORD_LIST.id,
                title = "Atomic Notes Collection",
                orderIndex = 5,
                themeToken = "surfaceVariant",
                capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
                recordCollection = "notes",
                emptyStateMessage = "No atomic notes created yet."
            ),
            PluginNodeDef(
                nodeId = "del_atomic_note",
                routeId = "notes",
                type = PluginNodeType.DELETE_RECORD.id,
                title = "Delete Atomic Note",
                orderIndex = 6,
                themeToken = "error",
                actionLabel = "Delete Note",
                capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
                recordCollection = "notes",
                requiresConfirmation = true,
                confirmationPrompt = "Delete this atomic note from plugin storage?"
            ),

            // Screen 3: Deterministic 9-Step Rule Distiller
            PluginNodeDef(
                nodeId = "distill_notes",
                routeId = "distill",
                type = PluginNodeType.DISTILL_NOTE.id,
                title = "Note & Transcript Distillation (Rule-Based)",
                body = "Deterministic 9-step rule-based local extraction — no AI used. Extracts headings, bullets, questions (?), fixed action prefixes, and [[WikiLinks]].",
                orderIndex = 7,
                themeToken = "primary",
                actionLabel = "Run 9-Step Rule Distillation",
                recordCollection = "distillations",
                linkTargetCollection = "notes",
                sourceNodeId = "form_atomic_note",
                capabilityRequired = PluginCapability.PLUGIN_LOCAL_COMPUTATION.id
            ),
            PluginNodeDef(
                nodeId = "list_distillations",
                routeId = "distill",
                type = PluginNodeType.RECORD_LIST.id,
                title = "Saved Distillations",
                orderIndex = 8,
                themeToken = "surfaceVariant",
                capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
                recordCollection = "distillations",
                emptyStateMessage = "No rule-based distillations saved yet."
            ),

            // Screen 4: Search & PARA
            PluginNodeDef(
                nodeId = "search_sb_all",
                routeId = "search",
                type = PluginNodeType.SEARCH_BAR.id,
                title = "Local Search & PARA Filter",
                body = "Filter notes by keyword, PARA category, tag, favorite, draft, or archive state.",
                orderIndex = 9,
                themeToken = "surface",
                recordCollection = "notes",
                capabilityRequired = PluginCapability.PLUGIN_STORAGE.id
            )
        )
    )

    fun buildSecondBrainPackageEntries(): Map<String, ByteArray> {
        val manifest = secondBrainManifest()
        val doc = secondBrainDocument()
        val validFixture = """
            {
              "suite": "second-brain-conformance",
              "pluginId": "org.cairn.second-brain",
              "deterministicClockUtc": "2026-12-07T08:00:00Z",
              "steps": [
                {
                  "stepId": "sb-valid-note-1",
                  "nodeId": "form_atomic_note",
                  "collection": "notes",
                  "input": {
                    "title": "Evergreen Synthesis",
                    "para_category": "Resource",
                    "body": "Atomic notes connect to [[Spacing Effect]] for review.\nAction: draft summary",
                    "tags": "learning, pkm",
                    "is_draft": "false",
                    "correlationId": "sb-corr-1"
                  },
                  "expectedOutcome": { "status": "saved", "recordsCreated": 1 }
                }
              ]
            }
        """.trimIndent() + "\n"

        val invalidFixture = """
            {
              "suite": "second-brain-conformance",
              "pluginId": "org.cairn.second-brain",
              "deterministicClockUtc": "2026-12-07T08:00:00Z",
              "cases": [
                {
                  "caseId": "sb-invalid-para-enum",
                  "nodeId": "form_atomic_note",
                  "input": { "title": "Bad Note", "para_category": "UnknownBucket", "body": "Test", "correlationId": "sb-bad-1" },
                  "expectedOutcome": { "status": "rejected" }
                },
                {
                  "caseId": "sb-script-blocked",
                  "syntheticPackageMutation": { "screenNodeType": "webview", "requestedCapability": "host.network.fetch" },
                  "expectedOutcome": { "status": "rejected" }
                }
              ]
            }
        """.trimIndent() + "\n"

        val offlineReopenFixture = """
            {
              "suite": "second-brain-conformance",
              "pluginId": "org.cairn.second-brain",
              "collection": "notes",
              "seededRecord": {
                "id": "rec-sb-seed-1",
                "fields": { "title": "Spacing Effect", "para_category": "Resource", "body": "Links cleanly back to [[Evergreen Synthesis]]", "tags": "memory" },
                "summary": "Spacing Effect • Resource",
                "correlationId": "sb-seed-1"
              },
              "deleteNodeId": "del_atomic_note"
            }
        """.trimIndent() + "\n"

        val expectedResults = """
            {
              "suite": "second-brain-conformance",
              "tier": 2,
              "globalInvariants": {
                "hostDataRead": "none",
                "hostDataWritten": "none",
                "networkCallsAllowed": 0,
                "alarmAccess": "denied",
                "ruleBasedDistillerNoAi": true
              }
            }
        """.trimIndent() + "\n"

        val iconSvg = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64" width="64" height="64" role="img" aria-label="Second Brain Graph">
              <circle cx="20" cy="32" r="7" fill="#3D7D62"/>
              <circle cx="44" cy="20" r="7" fill="#5D9A80"/>
              <circle cx="44" cy="44" r="7" fill="#E86A24"/>
              <line x1="27" y1="29" x2="37" y2="23" stroke="#3D7D62" stroke-width="3"/>
              <line x1="27" y1="35" x2="37" y2="41" stroke="#3D7D62" stroke-width="3"/>
            </svg>
        """.trimIndent() + "\n"

        val readme = """
            # Second Brain Notes (v1.0.0 — Tier 2)
            - Inspired by Zettelkasten atomic notes & the PARA organization method.
            - Includes Daily Scratchpad, `[[WikiLink]]` backlink indexer, deterministic 9-step rule distiller (zero AI), and offline search.
        """.trimIndent() + "\n"

        return packageEntriesWithChecksums(
            manifest = manifest,
            document = doc,
            extraTextFiles = mapOf(
                "assets/icon.svg" to iconSvg,
                "docs/README.md" to readme,
                "tests/valid-submit.json" to validFixture,
                "tests/invalid-submit.json" to invalidFixture,
                "tests/offline-reopen.json" to offlineReopenFixture,
                "tests/expected-results.json" to expectedResults
            )
        )
    }

    // =========================================================================
    // 4d. DEDICATED JOURNAL HUB (org.cairn.journal-hub, Tier 2)
    // =========================================================================
    fun journalHubManifest(): PluginManifest = PluginManifest(
        schemaVersion = 1,
        pluginApiVersion = 1,
        pluginId = "org.cairn.journal-hub",
        version = "1.0.0",
        versionCode = 1,
        tier = 2,
        displayName = "Journal Hub",
        description = "Private multi-screen offline journal with entry templates, user-authored mood labels, drafts/tags/favorites, local search, and review prompts.",
        author = "Cairn Contributors",
        license = "MIT",
        provenance = "local_unsigned_dev",
        signatureStatus = "UNSIGNED_DEVELOPMENT_HUMAN_REVIEW_REQUIRED",
        targetSlots = listOf(PluginSlotId.APPROVED_PLUGIN_DETAIL.id),
        requestedCapabilities = listOf(
            PluginCapability.PLUGIN_METADATA.id,
            PluginCapability.PLUGIN_STORAGE.id,
            PluginCapability.PLUGIN_THEME_TOKENS.id,
            PluginCapability.PLUGIN_LOCAL_COMPUTATION.id
        ),
        storage = PluginStorageSpec(
            namespace = "org.cairn.journal-hub",
            schemaVersion = 1,
            quotaBytes = 2_097_152,
            retention = "user-controlled"
        ),
        assets = listOf("assets/icon.svg"),
        dataSchemaVersion = 1
    )

    fun journalHubDocument(): PluginDocument = PluginDocument(
        schemaVersion = 1,
        routes = listOf(
            PluginScreenRouteDef("journal_home", "Journal Home", "Chronological entry feed, quick search, and sub-route links"),
            PluginScreenRouteDef("new_entry", "New Entry", "Structured templates, user-authored mood label, tags, and draft/publish"),
            PluginScreenRouteDef("search_prompts", "Search & Prompts", "Local filter + evening/weekly review prompts"),
            PluginScreenRouteDef("privacy_archive", "Privacy & Archive", "Isolated quota disclosure, archive browse, and plugin-only export notes")
        ),
        collections = listOf(
            PluginCollectionDef("entries", "Journal Entries", searchableFields = listOf("title", "mood_label", "template", "body", "tags"))
        ),
        variables = listOf(
            PluginVariableDef("template", "Entry template", PluginValueType.ENUM.id, required = true, enumOptions = listOf("Daily Reflection", "Gratitude", "Check-in", "Freeform"), defaultValue = "Daily Reflection"),
            PluginVariableDef("title", "Entry title", PluginValueType.TEXT.id, required = true, maxLength = 120),
            PluginVariableDef("mood_label", "Mood label (user-authored, optional)", PluginValueType.TEXT.id, required = false, maxLength = 60),
            PluginVariableDef("body", "Journal entry", PluginValueType.TEXT.id, required = true, maxLength = 10_000),
            PluginVariableDef("tags", "Tags (comma-separated)", PluginValueType.TEXT.id, required = false, maxLength = 200),
            PluginVariableDef("is_draft", "Save as draft", PluginValueType.BOOLEAN.id, required = false, defaultValue = "false")
        ),
        nodes = listOf(
            // Screen 1: Journal Home
            PluginNodeDef(
                nodeId = "card_jh_home",
                routeId = "journal_home",
                type = PluginNodeType.CARD.id,
                title = "Private Offline Journal Hub",
                body = "Entries stay strictly inside org.cairn.journal-hub isolated plugin storage. Never shared externally, never clinical diagnosis, and hidden when host PIN lock is active.",
                orderIndex = 0,
                themeToken = "primary",
                capabilityRequired = PluginCapability.PLUGIN_METADATA.id
            ),
            PluginNodeDef(
                nodeId = "nav_jh_new",
                routeId = "journal_home",
                type = PluginNodeType.NAVIGATE_ROUTE.id,
                title = "Write a New Entry",
                body = "Choose a structured template, add your own mood label, and save as draft or final entry.",
                orderIndex = 1,
                themeToken = "secondary",
                actionLabel = "Compose New Entry",
                targetRouteId = "new_entry",
                capabilityRequired = PluginCapability.PLUGIN_LOCAL_COMPUTATION.id
            ),
            PluginNodeDef(
                nodeId = "search_jh_quick",
                routeId = "journal_home",
                type = PluginNodeType.SEARCH_BAR.id,
                title = "Quick Entry Search & Filters",
                body = "Search titles, body text, tags, favorites, or drafts offline.",
                orderIndex = 2,
                themeToken = "surface",
                recordCollection = "entries",
                capabilityRequired = PluginCapability.PLUGIN_STORAGE.id
            ),
            PluginNodeDef(
                nodeId = "list_jh_home",
                routeId = "journal_home",
                type = PluginNodeType.RECORD_LIST.id,
                title = "Chronological Journal Feed",
                orderIndex = 3,
                themeToken = "surfaceVariant",
                capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
                recordCollection = "entries",
                emptyStateMessage = "No journal entries yet. Tap Compose New Entry above to start privately."
            ),

            // Screen 2: New Entry
            PluginNodeDef(
                nodeId = "form_journal_entry",
                routeId = "new_entry",
                type = PluginNodeType.FORM.id,
                title = "Compose Journal Entry",
                body = "Templates and user-authored mood labels stay private on this device.",
                orderIndex = 4,
                themeToken = "surface",
                actionLabel = "Save Entry",
                capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
                recordCollection = "entries",
                fields = listOf(
                    PluginFieldDef("f_jh_tpl", "Template", "template", PluginValueType.ENUM.id, required = true, enumOptions = listOf("Daily Reflection", "Gratitude", "Check-in", "Freeform")),
                    PluginFieldDef("f_jh_title", "Entry title", "title", PluginValueType.TEXT.id, required = true, maxLength = 120, placeholder = "e.g. Evening decompression"),
                    PluginFieldDef("f_jh_mood", "Your mood word (optional)", "mood_label", PluginValueType.TEXT.id, required = false, maxLength = 60, placeholder = "In your own words (e.g. steady, tired)"),
                    PluginFieldDef("f_jh_body", "Journal text", "body", PluginValueType.TEXT.id, required = true, maxLength = 10000, placeholder = "Write freely offline..."),
                    PluginFieldDef("f_jh_tags", "Tags", "tags", PluginValueType.TEXT.id, required = false, maxLength = 200, placeholder = "evening, gratitude"),
                    PluginFieldDef("f_jh_draft", "Save as Draft", "is_draft", PluginValueType.BOOLEAN.id, required = false)
                )
            ),
            PluginNodeDef(
                nodeId = "del_journal_entry",
                routeId = "new_entry",
                type = PluginNodeType.DELETE_RECORD.id,
                title = "Delete Journal Entry",
                orderIndex = 5,
                themeToken = "error",
                actionLabel = "Delete Entry",
                capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
                recordCollection = "entries",
                requiresConfirmation = true,
                confirmationPrompt = "Permanently remove this journal entry from plugin storage?"
            ),

            // Screen 3: Search & Prompts
            PluginNodeDef(
                nodeId = "card_jh_prompts",
                routeId = "search_prompts",
                type = PluginNodeType.CARD.id,
                title = "Guided Review Prompts",
                body = "1) What felt grounding or worth repeating today?\n2) Where did friction show up, and what is one gentle adjustment?\n3) What open loop can wait until tomorrow?",
                orderIndex = 6,
                themeToken = "primary",
                capabilityRequired = PluginCapability.PLUGIN_METADATA.id
            ),
            PluginNodeDef(
                nodeId = "search_jh_prompts",
                routeId = "search_prompts",
                type = PluginNodeType.SEARCH_BAR.id,
                title = "Search Prompts & Entries",
                body = "Search and filter favorites, drafts, tags, or archived notes.",
                orderIndex = 7,
                themeToken = "surface",
                recordCollection = "entries",
                capabilityRequired = PluginCapability.PLUGIN_STORAGE.id
            ),

            // Screen 4: Privacy & Archive
            PluginNodeDef(
                nodeId = "card_jh_privacy",
                routeId = "privacy_archive",
                type = PluginNodeType.CARD.id,
                title = "Privacy, Quotas & Export Guide",
                body = "• Isolated storage only (2 MB Tier-2 quota) under cairn_plugins_v1/state/.\n• Excluded from Export Context AI markdown automatically.\n• Never written to host Room DB or Vault.\n• Use Plugins Manager -> Export Plugin Data JSON to back up journal entries.",
                orderIndex = 8,
                themeToken = "surfaceVariant",
                capabilityRequired = PluginCapability.PLUGIN_METADATA.id
            ),
            PluginNodeDef(
                nodeId = "search_jh_archive",
                routeId = "privacy_archive",
                type = PluginNodeType.SEARCH_BAR.id,
                title = "Browse All & Archived Entries",
                body = "Toggle Include Archived below to inspect or unarchive older entries.",
                orderIndex = 9,
                themeToken = "surface",
                recordCollection = "entries",
                capabilityRequired = PluginCapability.PLUGIN_STORAGE.id
            )
        )
    )

    fun buildJournalHubPackageEntries(): Map<String, ByteArray> {
        val manifest = journalHubManifest()
        val doc = journalHubDocument()
        val validFixture = """
            {
              "suite": "journal-hub-conformance",
              "pluginId": "org.cairn.journal-hub",
              "deterministicClockUtc": "2026-12-07T08:00:00Z",
              "steps": [
                {
                  "stepId": "jh-valid-entry-1",
                  "nodeId": "form_journal_entry",
                  "collection": "entries",
                  "input": {
                    "template": "Daily Reflection",
                    "title": "Quiet Evening Walk",
                    "mood_label": "grounded",
                    "body": "Slow walk cleared residual fatigue from deep work.",
                    "tags": "evening, outdoors",
                    "is_draft": "false",
                    "correlationId": "jh-corr-1"
                  },
                  "expectedOutcome": { "status": "saved", "recordsCreated": 1 }
                }
              ]
            }
        """.trimIndent() + "\n"

        val invalidFixture = """
            {
              "suite": "journal-hub-conformance",
              "pluginId": "org.cairn.journal-hub",
              "deterministicClockUtc": "2026-12-07T08:00:00Z",
              "cases": [
                {
                  "caseId": "jh-missing-title",
                  "nodeId": "form_journal_entry",
                  "input": { "template": "Gratitude", "title": "", "body": "Grateful for quiet morning", "correlationId": "jh-bad-1" },
                  "expectedOutcome": { "status": "rejected" }
                },
                {
                  "caseId": "jh-denied-room-cap",
                  "syntheticPackageMutation": { "screenNodeType": "room.query", "requestedCapability": "host.room.raw_query" },
                  "expectedOutcome": { "status": "rejected" }
                }
              ]
            }
        """.trimIndent() + "\n"

        val offlineReopenFixture = """
            {
              "suite": "journal-hub-conformance",
              "pluginId": "org.cairn.journal-hub",
              "collection": "entries",
              "seededRecord": {
                "id": "rec-jh-seed-1",
                "fields": { "template": "Gratitude", "title": "Morning Tea", "mood_label": "calm", "body": "Ten minutes before screens.", "tags": "morning" },
                "summary": "Morning Tea • calm",
                "correlationId": "jh-seed-1"
              },
              "deleteNodeId": "del_journal_entry"
            }
        """.trimIndent() + "\n"

        val expectedResults = """
            {
              "suite": "journal-hub-conformance",
              "tier": 2,
              "globalInvariants": {
                "hostDataRead": "none",
                "hostDataWritten": "none",
                "networkCallsAllowed": 0,
                "alarmAccess": "denied",
                "isolatedFromExportContext": true
              }
            }
        """.trimIndent() + "\n"

        val iconSvg = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64" width="64" height="64" role="img" aria-label="Journal Hub Book">
              <rect x="14" y="10" width="36" height="44" rx="6" fill="#3D7D62"/>
              <rect x="20" y="18" width="24" height="5" rx="2" fill="#FFFFFF"/>
              <rect x="20" y="28" width="24" height="4" rx="2" fill="#D2ECE0"/>
              <rect x="20" y="36" width="16" height="4" rx="2" fill="#E86A24"/>
            </svg>
        """.trimIndent() + "\n"

        val readme = """
            # Journal Hub (v1.0.0 — Tier 2)
            - Private multi-screen local journal plugin (`Journal Home`, `New Entry`, `Search & Prompts`, `Privacy & Archive`).
            - Supports templates, user-authored mood labels, drafts, tags, favorites, archiving, and offline local search.
        """.trimIndent() + "\n"

        return packageEntriesWithChecksums(
            manifest = manifest,
            document = doc,
            extraTextFiles = mapOf(
                "assets/icon.svg" to iconSvg,
                "docs/README.md" to readme,
                "tests/valid-submit.json" to validFixture,
                "tests/invalid-submit.json" to invalidFixture,
                "tests/offline-reopen.json" to offlineReopenFixture,
                "tests/expected-results.json" to expectedResults
            )
        )
    }

    private fun packageEntriesWithChecksums(
        manifest: PluginManifest,
        document: PluginDocument,
        extraTextFiles: Map<String, String>
    ): Map<String, ByteArray> {
        val manifestBytes = PluginPlatformJson.json.encodeToString(PluginManifest.serializer(), manifest).toByteArray(Charsets.UTF_8)
        val docBytes = PluginPlatformJson.json.encodeToString(PluginDocument.serializer(), document).toByteArray(Charsets.UTF_8)
        val rawMap = linkedMapOf<String, ByteArray>(
            "manifest.json" to manifestBytes,
            "document.json" to docBytes
        )
        extraTextFiles.toSortedMap().forEach { (rel, content) ->
            rawMap[rel] = content.toByteArray(Charsets.UTF_8)
        }
        val sumsObj = buildJsonObject {
            rawMap.toSortedMap().forEach { (rel, bytes) ->
                put(rel, PluginCryptoAndPath.sha256Hex(bytes))
            }
        }
        val sumsBytes = PluginPlatformJson.json.encodeToString(JsonObject.serializer(), sumsObj).toByteArray(Charsets.UTF_8)
        return rawMap + ("SHA256SUMS.json" to sumsBytes)
    }
}
