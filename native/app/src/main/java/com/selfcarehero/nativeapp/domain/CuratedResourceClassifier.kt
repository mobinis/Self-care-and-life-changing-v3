package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import java.net.URI
import java.util.Locale
import kotlin.math.min
import kotlin.math.round

data class MinimalClassificationPayload(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val description: String? = null,
    val canonicalUrl: String? = null,
    val author: String? = null,
    val publisher: String? = null,
    val kind: String,
    val tags: List<String>,
    val identifiers: ResourceIdentifiers,
    val userNotes: String? = null,
    val highlights: List<String>? = null
)

/**
 * Pure Kotlin deterministic classifier, evidence-aware router, AI JSON validator,
 * and correction-history engine (Prompt 8). Mirrors src/engines/curatedResourceClassifier.ts.
 *
 * Reuses real canonical taxonomies:
 * - 16 Whole-Life Domains (WholeLifeDomainCatalog.DOMAINS)
 * - 6 Personal Development Domains (PersonalDevelopmentCurriculumCatalog.DOMAINS)
 * - 7 Money Tracks (trk_awareness..trk_wealth)
 */
object CuratedResourceClassifier {

    const val CLASSIFIER_VERSION = "det_v1"
    const val HIGH_CONFIDENCE_THRESHOLD = 0.78
    const val MEDIUM_CONFIDENCE_THRESHOLD = 0.45
    private const val MAX_CORRECTION_HISTORY = 500

    private val MONEY_TRACK_LABELS: Map<String, String> = mapOf(
        "trk_awareness" to "Money Awareness",
        "trk_literacy" to "Financial Literacy",
        "trk_cashflow" to "Cashflow & Reserves",
        "trk_earning" to "Earning & Skills",
        "trk_distribution" to "Distribution & Audience",
        "trk_business" to "Business & Unit Economics",
        "trk_wealth" to "Wealth & Investing"
    )

    val CANONICAL_WL_DOMAIN_IDS: Set<String> by lazy {
        WholeLifeDomainCatalog.DOMAINS.map { it.id }.toSet()
    }

    val CANONICAL_PD_DOMAIN_IDS: Set<String> by lazy {
        PersonalDevelopmentCurriculumCatalog.DOMAINS.map { it.id }.toSet()
    }

    val CANONICAL_MONEY_TRACK_IDS: Set<String> = MONEY_TRACK_LABELS.keys

    private val WL_DOMAIN_KEYWORDS: Map<String, List<String>> = mapOf(
        "wl_physical_vitality" to listOf("workout", "strength", "cardio", "zone 2", "fitness", "exercise", "mobility", "hypertrophy", "running", "aerobic", "training"),
        "wl_sleep_recovery" to listOf("sleep", "circadian", "insomnia", "melatonin", "rem", "deep sleep", "wake time", "recovery", "nap"),
        "wl_nutrition_hydration" to listOf("nutrition", "protein", "diet", "hydration", "electrolytes", "micronutrient", "calories", "fasting", "gut health", "meal prep"),
        "wl_appearance_environment" to listOf("grooming", "wardrobe", "declutter", "minimalism", "workspace", "interior", "home organization", "cleaning"),
        "wl_posture_ergonomics" to listOf("posture", "ergonomic", "spine", "lumbar", "desk setup", "stretch", "back pain", "neck pain", "wrist"),
        "wl_emotional_wellbeing" to listOf("emotion", "anxiety", "stress", "burnout", "mindfulness", "meditation", "cbt", "regulation", "resilience", "grief", "therapy"),
        "wl_communication" to listOf("communication", "listening", "negotiation", "public speaking", "persuasion", "feedback", "conflict resolution", "assertive", "writing"),
        "wl_relationships_family" to listOf("relationship", "marriage", "parenting", "friendship", "family", "attachment", "empathy", "intimacy", "social dynamics"),
        "wl_career_craft" to listOf("career", "resume", "interview", "promotion", "leadership", "management", "mentorship", "deep work", "portfolio", "craftsmanship"),
        "wl_money_ventures" to listOf("finance", "investing", "budget", "cashflow", "savings", "startup", "saas", "freelance", "revenue", "pricing", "venture", "tax", "wealth", "money"),
        "wl_knowledge_stem" to listOf("mathematics", "physics", "biology", "chemistry", "statistics", "calculus", "science", "research paper", "epidemiology", "algorithm", "neuroscience"),
        "wl_digital_ai" to listOf("ai", "llm", "machine learning", "python", "typescript", "kotlin", "software", "programming", "api", "github", "documentation", "neural", "agent", "transformer"),
        "wl_habits_systems" to listOf("habit", "routine", "time blocking", "productivity", "atomic habits", "kanban", "notion", "pkm", "second brain", "systems thinking", "focus"),
        "wl_creativity_content" to listOf("design", "typography", "filmmaking", "music", "storytelling", "content creation", "youtube", "illustration", "creative writing", "photography"),
        "wl_practical_admin" to listOf("insurance", "legal", "contract", "passport", "visa", "estate", "admin", "maintenance", "household", "emergency fund"),
        "wl_values_purpose" to listOf("philosophy", "ethics", "stoicism", "meaning", "purpose", "values", "reflection", "journaling", "virtue", "life vision")
    )

    private val PD_DOMAIN_KEYWORDS: Map<String, List<String>> = mapOf(
        "dom_psych" to listOf("psychology", "cognitive bias", "personality", "self-awareness", "attachment", "psyche", "metacognition"),
        "dom_social" to listOf("social dynamics", "friendship", "networking", "empathy", "relationship", "charisma", "rapport"),
        "dom_comm" to listOf("communication", "persuasion", "rhetoric", "negotiation", "listening", "public speaking", "storytelling"),
        "dom_habits" to listOf("habit", "behaviour change", "behavior change", "cue", "routine", "dopamine", "procrastination", "discipline"),
        "dom_critical" to listOf("critical thinking", "reasoning", "logic", "bayesian", "first principles", "fallacy", "decision making", "epistemology"),
        "dom_emotion" to listOf("emotional regulation", "resilience", "stress", "anxiety", "mindfulness", "stoicism", "burnout")
    )

    private val MONEY_TRACK_KEYWORDS: Map<String, List<String>> = mapOf(
        "trk_awareness" to listOf("money mindset", "financial anxiety", "spending habits", "values spending", "scarcity"),
        "trk_literacy" to listOf("financial literacy", "compound interest", "inflation", "balance sheet", "accounting", "apr", "index fund"),
        "trk_cashflow" to listOf("budget", "cashflow", "cash flow", "savings rate", "emergency fund", "expense tracking", "runway"),
        "trk_earning" to listOf("freelancing", "salary", "consulting", "career income", "raise", "client work", "skill stack"),
        "trk_distribution" to listOf("marketing", "seo", "copywriting", "audience", "affiliate", "sales funnel", "distribution", "conversion"),
        "trk_business" to listOf("saas", "startup", "unit economics", "cac", "ltv", "pricing", "agency", "ecommerce", "business model"),
        "trk_wealth" to listOf("investing", "portfolio", "etf", "asset allocation", "diversification", "retirement", "dividend", "wealth")
    )

    private val STOP_WORDS = setOf(
        "the", "and", "for", "with", "that", "this", "from", "into", "your", "about", "guide",
        "how", "what", "when", "where", "why", "using", "learn", "introduction", "complete",
        "course", "book", "article", "video", "paper", "notes", "study", "plan", "my", "our"
    )

    private val FOUNDATIONS_REGEX = Regex("\\b(beginner|beginners|introductory|introduction to|for starters|fundamentals|foundational|101|crash course)\\b", RegexOption.IGNORE_CASE)
    private val INTERMEDIATE_REGEX = Regex("\\b(intermediate|practitioner|applied guide|beyond the basics)\\b", RegexOption.IGNORE_CASE)
    private val ADVANCED_REGEX = Regex("\\b(advanced|graduate-level|deep dive|formal proof|rigorous treatment)\\b", RegexOption.IGNORE_CASE)
    private val AUDIENCE_REGEX = Regex("\\bfor\\s+(beginners|engineers|developers|founders|designers|students|parents|clinicians|managers|researchers|writers|teams)\\b", RegexOption.IGNORE_CASE)
    private val NON_ALNUM_SPACE = Regex("[^a-z0-9\\s]+")
    private val WHITESPACE = Regex("\\s+")
    private val VALID_DIFFICULTIES = setOf("foundations", "intermediate", "advanced")

    private val jsonParser = Json { ignoreUnknownKeys = true; isLenient = false }

    private fun extractHost(url: String?): String? {
        if (url.isNullOrBlank()) return null
        return try {
            URI(url).host?.lowercase(Locale.ROOT)?.removePrefix("www.")
        } catch (_: Exception) {
            null
        }
    }

    fun getCanonicalCorrectionKey(record: CuratedResourceRecord): String {
        val doi = record.identifiers.doi?.trim()?.lowercase(Locale.ROOT)
        if (!doi.isNullOrEmpty()) return "doi:$doi"
        val isbn = record.identifiers.isbn?.trim()?.uppercase(Locale.ROOT)
        if (!isbn.isNullOrEmpty()) return "isbn:$isbn"
        val arxiv = record.identifiers.arxivId?.trim()?.lowercase(Locale.ROOT)
        if (!arxiv.isNullOrEmpty()) return "arxiv:$arxiv"
        val normUrl = CuratedResourceEngine.normalizeCanonicalUrl(record.canonicalUrl ?: record.sourceUrl)
        if (normUrl != null) return "url:$normUrl"
        return "id:${record.id}"
    }

    fun computeConfidenceTier(confidence: Double): String = when {
        confidence >= HIGH_CONFIDENCE_THRESHOLD -> "high"
        confidence >= MEDIUM_CONFIDENCE_THRESHOLD -> "medium"
        else -> "low"
    }

    private fun tokenizeSignificant(text: String): List<String> {
        return text.lowercase(Locale.ROOT)
            .replace(NON_ALNUM_SPACE, " ")
            .split(WHITESPACE)
            .filter { it.length >= 4 && !STOP_WORDS.contains(it) }
    }

    private fun keywordMatches(haystack: String, keyword: String): Boolean {
        if (haystack.isEmpty()) return false
        if (keyword.contains(" ")) return haystack.contains(keyword)
        return Regex("\\b${Regex.escape(keyword)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(haystack)
    }

    private fun round3(value: Double): Double = round(value * 1000.0) / 1000.0

    private fun detectKind(
        record: CuratedResourceRecord,
        host: String?,
        urlLower: String
    ): Pair<String?, List<ClassificationEvidence>> {
        if (!record.identifiers.arxivId.isNullOrBlank()) {
            return CuratedResourceKinds.ACADEMIC_PAPER to listOf(
                ClassificationEvidence("identifiers", record.identifiers.arxivId, "kind:academic_paper", 0.9, "arXiv identifier present")
            )
        }
        if (!record.identifiers.doi.isNullOrBlank()) {
            return CuratedResourceKinds.ACADEMIC_PAPER to listOf(
                ClassificationEvidence("identifiers", record.identifiers.doi, "kind:academic_paper", 0.85, "DOI identifier present")
            )
        }
        if (!record.identifiers.isbn.isNullOrBlank()) {
            return CuratedResourceKinds.BOOK to listOf(
                ClassificationEvidence("identifiers", record.identifiers.isbn, "kind:book", 0.85, "ISBN identifier present")
            )
        }
        if (host != null) {
            if (host.contains("arxiv.org") || host.contains("pubmed.ncbi.nlm.nih.gov") || host.contains("scholar.google.")) {
                return CuratedResourceKinds.ACADEMIC_PAPER to listOf(
                    ClassificationEvidence("url_host", host, "kind:academic_paper", 0.8, "Academic repository host ($host)")
                )
            }
            if (host.startsWith("docs.") || host.contains("developer.mozilla.org") || host.contains("developer.android.com") || urlLower.contains("/docs/")) {
                return CuratedResourceKinds.OFFICIAL_DOCS to listOf(
                    ClassificationEvidence("url_host", host, "kind:official_docs", 0.78, "Documentation host/path ($host)")
                )
            }
            if (host.contains("youtube.com") || host == "youtu.be" || host.contains("vimeo.com")) {
                return CuratedResourceKinds.VIDEO to listOf(
                    ClassificationEvidence("url_host", host, "kind:video", 0.85, "Video platform host ($host)")
                )
            }
            if (host.contains("github.com") || host.contains("gitlab.com")) {
                return CuratedResourceKinds.TOOL to listOf(
                    ClassificationEvidence("url_host", host, "kind:tool", 0.58, "Code repository host ($host)")
                )
            }
            if (host.contains("spotify.com") || host.contains("podcasts.apple.com") || urlLower.contains("/podcast")) {
                return CuratedResourceKinds.PODCAST to listOf(
                    ClassificationEvidence("url_host", host, "kind:podcast", 0.75, "Podcast host/path ($host)")
                )
            }
        }
        if (urlLower.endsWith(".pdf")) {
            return CuratedResourceKinds.PDF to listOf(
                ClassificationEvidence("url_path", ".pdf", "kind:pdf", 0.78, "PDF file extension in URL")
            )
        }
        return null to emptyList()
    }

    private fun matchUserEntities(
        recordText: String,
        state: AppState?
    ): Pair<List<ResourceEntityLink>, List<ClassificationEvidence>> {
        if (state == null) return emptyList<ResourceEntityLink>() to emptyList()
        val recordTokens = tokenizeSignificant(recordText).toSet()
        if (recordTokens.isEmpty()) return emptyList<ResourceEntityLink>() to emptyList()

        val candidates = mutableListOf<Triple<String, String, String>>()
        state.roadmapGoals.forEach { g ->
            if (g.id.isNotBlank() && g.title.isNotBlank()) candidates.add(Triple("roadmap_goal", g.id, g.title))
        }
        state.connectedGoals.orEmpty().forEach { g ->
            if (g.id.isNotBlank() && g.title.isNotBlank()) candidates.add(Triple("connected_goal", g.id, g.title))
        }
        state.courses.orEmpty().forEach { c ->
            if (c.id.isNotBlank() && c.title.isNotBlank()) candidates.add(Triple("course", c.id, c.title))
        }
        state.explorationItems.orEmpty().forEach { e ->
            if (e.id.isNotBlank() && e.title.isNotBlank()) candidates.add(Triple("exploration", e.id, e.title))
        }
        state.nodes.forEach { n ->
            if (n.id.isNotBlank() && n.n.isNotBlank()) candidates.add(Triple("node", n.id, n.n))
        }
        state.moneyPillar?.ventures.orEmpty().forEach { v ->
            if (v.id.isNotBlank() && v.name.isNotBlank()) candidates.add(Triple("venture", v.id, v.name))
        }

        val lowerText = recordText.lowercase(Locale.ROOT)
        val links = mutableListOf<ResourceEntityLink>()
        val evidence = mutableListOf<ClassificationEvidence>()

        for ((type, id, label) in candidates) {
            val normLabel = label.trim().lowercase(Locale.ROOT)
            val tokens = tokenizeSignificant(label)
            val exactHit = normLabel.length >= 6 && lowerText.contains(normLabel)
            val shared = tokens.filter { recordTokens.contains(it) }
            if (exactHit || shared.size >= 2) {
                links.add(ResourceEntityLink(type = type, id = id, label = label))
                evidence.add(
                    ClassificationEvidence(
                        field = "user_entity",
                        signal = if (exactHit) label else shared.take(3).joinToString(", "),
                        target = "$type:$id",
                        weight = if (exactHit) 0.55 else 0.42,
                        reason = if (exactHit) {
                            "Exact match with existing ${type.replace('_', ' ')} \"$label\""
                        } else {
                            "Shares ${shared.size} key terms with \"$label\""
                        }
                    )
                )
            }
            if (links.size >= 5) break
        }
        return links to evidence
    }

    fun classifyCuratedResource(
        record: CuratedResourceRecord,
        state: AppState? = null,
        corrections: List<ClassificationCorrectionRecord> = state?.curatedLibrary?.classificationCorrections.orEmpty(),
        nowMs: Long = 0L
    ): ResourceClassificationState {
        val canonicalKey = getCanonicalCorrectionKey(record)
        val urlLower = (record.canonicalUrl ?: record.sourceUrl).orEmpty().lowercase(Locale.ROOT)
        val host = extractHost(record.canonicalUrl ?: record.sourceUrl)
        val titleLower = record.title.lowercase(Locale.ROOT)
        val descLower = record.description.orEmpty().lowercase(Locale.ROOT)
        val tagsLower = record.tags.joinToString(" ").lowercase(Locale.ROOT)
        val pubLower = "${record.publisher.orEmpty()} ${record.author.orEmpty()}".lowercase(Locale.ROOT)
        val fullText = "${record.title} ${record.subtitle.orEmpty()} ${record.description.orEmpty()} $tagsLower $pubLower"

        val matchingCorrections = corrections.filter { c ->
            c.canonicalKey == canonicalKey || c.resourceId == record.id || (host != null && c.hostKey == host)
        }
        val rejectedDomains = mutableSetOf<String>()
        val acceptedBoosts = mutableMapOf<String, Pair<Double, String>>()
        var confirmedKindHint: String? = null

        for (corr in matchingCorrections) {
            val isExact = corr.canonicalKey == canonicalKey || corr.resourceId == record.id
            if (isExact) rejectedDomains.addAll(corr.rejectedDomainIds)
            for (d in corr.acceptedDomainIds) {
                val prev = acceptedBoosts[d]?.first ?: 0.0
                val next = if (isExact) 0.45 else 0.14
                if (next > prev) {
                    acceptedBoosts[d] = next to if (isExact) {
                        "Prior user confirmation for this resource"
                    } else {
                        "Prior user preference for host $host"
                    }
                }
            }
            if (isExact && !corr.confirmedKind.isNullOrBlank()) {
                confirmedKindHint = corr.confirmedKind
            }
        }

        val evidence = mutableListOf<ClassificationEvidence>()
        val (suggestedKind, kindEv) = if (confirmedKindHint != null) {
            confirmedKindHint to listOf(
                ClassificationEvidence("correction_history", confirmedKindHint, "kind:$confirmedKindHint", 0.9, "User previously confirmed kind")
            )
        } else {
            detectKind(record, host, urlLower)
        }
        evidence.addAll(kindEv)

        val wlScores = mutableMapOf<String, Double>()
        for (domain in WholeLifeDomainCatalog.DOMAINS) {
            if (rejectedDomains.contains(domain.id)) continue
            val keywords = WL_DOMAIN_KEYWORDS[domain.id].orEmpty()
            var score = 0.0
            var hits = 0
            for (kw in keywords) {
                when {
                    keywordMatches(titleLower, kw) -> {
                        score += 0.36; hits++
                        evidence.add(ClassificationEvidence("title", kw, domain.id, 0.36, "Title matched \"$kw\""))
                    }
                    keywordMatches(tagsLower, kw) -> {
                        score += 0.34; hits++
                        evidence.add(ClassificationEvidence("tags", kw, domain.id, 0.34, "Tag matched \"$kw\""))
                    }
                    keywordMatches(urlLower, kw) -> {
                        score += 0.26; hits++
                        evidence.add(ClassificationEvidence("url", kw, domain.id, 0.26, "URL matched \"$kw\""))
                    }
                    keywordMatches(descLower, kw) -> {
                        score += 0.20; hits++
                        evidence.add(ClassificationEvidence("description", kw, domain.id, 0.20, "Description matched \"$kw\""))
                    }
                    keywordMatches(pubLower, kw) -> {
                        score += 0.14; hits++
                        evidence.add(ClassificationEvidence("publisher", kw, domain.id, 0.14, "Author/publisher matched \"$kw\""))
                    }
                }
                if (hits >= 3) break
            }
            acceptedBoosts[domain.id]?.let { (boost, reason) ->
                score += boost
                evidence.add(ClassificationEvidence("correction_history", domain.id, domain.id, boost, reason))
            }
            if (score > 0.0) wlScores[domain.id] = round3(min(1.0, score))
        }

        val pdScores = mutableMapOf<String, Double>()
        for (pd in PersonalDevelopmentCurriculumCatalog.DOMAINS) {
            if (rejectedDomains.contains(pd.id)) continue
            var score = 0.0
            for (kw in PD_DOMAIN_KEYWORDS[pd.id].orEmpty()) {
                if (keywordMatches(titleLower, kw) || keywordMatches(tagsLower, kw)) {
                    score += 0.34
                    evidence.add(ClassificationEvidence("title_or_tags", kw, pd.id, 0.34, "Matched PD domain term \"$kw\""))
                } else if (keywordMatches(descLower, kw)) {
                    score += 0.20
                }
            }
            if (score > 0.0) pdScores[pd.id] = round3(min(1.0, score))
        }

        val moneyScores = mutableMapOf<String, Double>()
        for ((trackId, _) in MONEY_TRACK_LABELS) {
            if (rejectedDomains.contains(trackId)) continue
            var score = 0.0
            for (kw in MONEY_TRACK_KEYWORDS[trackId].orEmpty()) {
                if (keywordMatches(titleLower, kw) || keywordMatches(tagsLower, kw)) {
                    score += 0.38
                    evidence.add(ClassificationEvidence("title_or_tags", kw, trackId, 0.38, "Matched Money track term \"$kw\""))
                } else if (keywordMatches(descLower, kw)) {
                    score += 0.22
                }
            }
            if (score > 0.0) moneyScores[trackId] = round3(min(1.0, score))
        }

        val suggestedDomainIds = wlScores.entries
            .filter { it.value >= 0.30 }
            .sortedByDescending { it.value }
            .take(3)
            .map { it.key }
        val suggestedPdDomainIds = pdScores.entries
            .filter { it.value >= 0.34 }
            .sortedByDescending { it.value }
            .take(2)
            .map { it.key }
        val suggestedMoneyTrackIds = moneyScores.entries
            .filter { it.value >= 0.36 }
            .sortedByDescending { it.value }
            .take(2)
            .map { it.key }

        val suggestedDifficulty = when {
            FOUNDATIONS_REGEX.containsMatchIn(fullText) -> {
                evidence.add(ClassificationEvidence("text", "explicit foundations signal", "difficulty:foundations", 0.65, "Explicit introductory/beginner phrasing"))
                "foundations"
            }
            INTERMEDIATE_REGEX.containsMatchIn(fullText) -> {
                evidence.add(ClassificationEvidence("text", "explicit intermediate signal", "difficulty:intermediate", 0.62, "Explicit intermediate phrasing"))
                "intermediate"
            }
            ADVANCED_REGEX.containsMatchIn(fullText) -> {
                evidence.add(ClassificationEvidence("text", "explicit advanced signal", "difficulty:advanced", 0.65, "Explicit advanced phrasing"))
                "advanced"
            }
            else -> null
        }

        val suggestedAudience = AUDIENCE_REGEX.find(fullText)?.value?.lowercase(Locale.ROOT)
        val (entityLinks, entityEv) = matchUserEntities(fullText, state)
        evidence.addAll(entityEv)

        val suggestedTags = buildList {
            suggestedDomainIds.forEach { id ->
                WholeLifeDomainCatalog.DOMAINS.find { it.id == id }?.shortTitle?.lowercase(Locale.ROOT)?.let(::add)
            }
            suggestedMoneyTrackIds.forEach { id ->
                MONEY_TRACK_LABELS[id]?.lowercase(Locale.ROOT)?.let(::add)
            }
        }.distinct().take(6)

        val topWl = suggestedDomainIds.firstOrNull()?.let { wlScores[it] } ?: 0.0
        val topPd = suggestedPdDomainIds.firstOrNull()?.let { pdScores[it] } ?: 0.0
        val topMoney = suggestedMoneyTrackIds.firstOrNull()?.let { moneyScores[it] } ?: 0.0
        val hasStrongKind = kindEv.any { it.weight >= 0.78 }

        var confidence = maxOf(topWl, topPd, topMoney)
        if (confidence == 0.0 && hasStrongKind) {
            confidence = 0.52
        } else if (confidence > 0.0 && hasStrongKind && confidence < 0.92) {
            confidence = min(1.0, confidence + 0.08)
        }
        confidence = round3(confidence.coerceIn(0.0, 1.0))
        val confidenceTier = computeConfidenceTier(confidence)
        val status = when {
            confidenceTier == "high" && suggestedDomainIds.isNotEmpty() -> "auto_applied"
            confidenceTier == "medium" -> "needs_review"
            else -> "unclassified"
        }

        val topTitle = suggestedDomainIds.firstOrNull()?.let { id ->
            WholeLifeDomainCatalog.DOMAINS.find { it.id == id }?.title ?: id
        }
        val rationale = when {
            topTitle != null -> "Suggested $topTitle${if (suggestedDomainIds.size > 1) " (+${suggestedDomainIds.size - 1} more)" else ""} at ${(confidence * 100).toInt()}% deterministic confidence based on ${evidence.size} signal(s)."
            suggestedKind != null -> "Detected format \"${suggestedKind.replace('_', ' ')}\" without strong domain signals; kept conservative."
            else -> "Insufficient explicit metadata signals for automatic categorization."
        }

        return ResourceClassificationState(
            status = status,
            classifierVersion = CLASSIFIER_VERSION,
            origin = "deterministic",
            suggestedKind = suggestedKind,
            suggestedDomainIds = suggestedDomainIds,
            suggestedPdDomainIds = suggestedPdDomainIds,
            suggestedMoneyTrackIds = suggestedMoneyTrackIds,
            suggestedDifficulty = suggestedDifficulty,
            suggestedAudience = suggestedAudience,
            suggestedTags = suggestedTags,
            suggestedEntityLinks = entityLinks,
            confidence = confidence,
            confidenceTier = confidenceTier,
            evidence = evidence.take(20),
            rationale = rationale,
            evaluatedAtMs = nowMs
        )
    }

    /**
     * Privacy-first AI classifier payload builder.
     * Excludes private userNotes and highlights unless explicitly opted in.
     */
    fun buildMinimalClassificationPayload(
        record: CuratedResourceRecord,
        includeNotes: Boolean = false
    ): MinimalClassificationPayload {
        return MinimalClassificationPayload(
            id = record.id,
            title = record.title,
            subtitle = record.subtitle,
            description = record.description,
            canonicalUrl = record.canonicalUrl ?: record.sourceUrl,
            author = record.author,
            publisher = record.publisher,
            kind = record.kind,
            tags = record.tags,
            identifiers = record.identifiers,
            userNotes = if (includeNotes) record.userNotes else null,
            highlights = if (includeNotes) record.highlights.map { it.text } else null
        )
    }

    /**
     * Validates structured AI classifier JSON strictly against real canonical taxonomy IDs.
     * Falls back cleanly to deterministic classification on malformed/empty JSON or invalid outputs.
     */
    fun parseAndValidateAiClassificationResponse(
        rawJson: String,
        providerLabel: String,
        fallback: ResourceClassificationState,
        nowMs: Long = 0L
    ): ResourceClassificationState {
        if (rawJson.isBlank()) return fallback
        val obj: JsonObject = try {
            jsonParser.parseToJsonElement(rawJson).jsonObject
        } catch (_: Exception) {
            return fallback
        }

        fun extractValidIds(key: String, allowSet: Set<String>, limit: Int): List<String> {
            val arr = obj[key] as? JsonArray ?: return emptyList()
            return arr.mapNotNull { el ->
                val prim = el as? JsonPrimitive ?: return@mapNotNull null
                if (!prim.isString) return@mapNotNull null
                prim.content.trim().takeIf { allowSet.contains(it) }
            }.distinct().take(limit)
        }

        val domainIds = extractValidIds("suggestedDomainIds", CANONICAL_WL_DOMAIN_IDS, 3)
        val pdIds = extractValidIds("suggestedPdDomainIds", CANONICAL_PD_DOMAIN_IDS, 2)
        val moneyIds = extractValidIds("suggestedMoneyTrackIds", CANONICAL_MONEY_TRACK_IDS, 2)
        if (domainIds.isEmpty() && pdIds.isEmpty() && moneyIds.isEmpty()) return fallback

        val rawConf = (obj["confidence"] as? JsonPrimitive)?.doubleOrNull ?: 0.0
        val confidence = round3(if (rawConf.isFinite()) rawConf.coerceIn(0.0, 1.0) else 0.0)
        val kindRaw = (obj["suggestedKind"] as? JsonPrimitive)?.takeIf { it.isString }?.content
        val suggestedKind = kindRaw?.takeIf { it.isNotBlank() }?.let(CuratedResourceEngine::normalizeResourceKind)
            ?: fallback.suggestedKind
        val diffRaw = (obj["suggestedDifficulty"] as? JsonPrimitive)?.takeIf { it.isString }?.content
        val suggestedDifficulty = diffRaw?.takeIf { VALID_DIFFICULTIES.contains(it) }
            ?: fallback.suggestedDifficulty
        val rationaleRaw = (obj["rationale"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()
        val rationale = rationaleRaw?.takeIf { it.isNotEmpty() }?.take(400) ?: fallback.rationale
        val confidenceTier = computeConfidenceTier(confidence)
        val status = when {
            confidenceTier == "high" && domainIds.isNotEmpty() -> "auto_applied"
            confidenceTier == "medium" -> "needs_review"
            else -> "unclassified"
        }

        return ResourceClassificationState(
            status = status,
            classifierVersion = CLASSIFIER_VERSION,
            origin = "ai:${providerLabel.trim().ifEmpty { "provider" }}",
            suggestedKind = suggestedKind,
            suggestedDomainIds = domainIds,
            suggestedPdDomainIds = pdIds,
            suggestedMoneyTrackIds = moneyIds,
            suggestedDifficulty = suggestedDifficulty,
            suggestedAudience = (obj["suggestedAudience"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()?.ifEmpty { null }?.take(120)
                ?: fallback.suggestedAudience,
            suggestedTags = (obj["suggestedTags"] as? JsonArray)?.mapNotNull { el ->
                (el as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()?.lowercase(Locale.ROOT)?.ifEmpty { null }
            }?.distinct()?.take(8) ?: fallback.suggestedTags,
            suggestedEntityLinks = fallback.suggestedEntityLinks,
            confidence = confidence,
            confidenceTier = confidenceTier,
            evidence = listOf(
                ClassificationEvidence(
                    field = "ai_provider",
                    signal = providerLabel,
                    target = domainIds.firstOrNull() ?: moneyIds.firstOrNull() ?: pdIds.firstOrNull() ?: "none",
                    weight = confidence,
                    reason = rationale.take(220)
                )
            ),
            rationale = rationale,
            evaluatedAtMs = nowMs
        )
    }

    private fun mergeDomainLinkEdges(
        existing: List<ResourceEntityLink>,
        domainIds: List<String>,
        pdIds: List<String>,
        trackIds: List<String>,
        entityLinks: List<ResourceEntityLink>
    ): List<ResourceEntityLink> {
        val seen = existing.map { "${it.type}:${it.id}" }.toMutableSet()
        val out = existing.toMutableList()
        fun add(type: String, id: String, label: String? = null) {
            if (id.isBlank()) return
            if (seen.add("$type:$id")) out.add(ResourceEntityLink(type = type, id = id, label = label))
        }
        domainIds.forEach { id ->
            val label = WholeLifeDomainCatalog.DOMAINS.find { it.id == id }?.shortTitle ?: id
            add("domain", id, label)
        }
        pdIds.forEach { id ->
            val label = PersonalDevelopmentCurriculumCatalog.DOMAINS.find { it.id == id }?.title ?: id
            add("pd_domain", id, label)
        }
        trackIds.forEach { id ->
            add("money_track", id, MONEY_TRACK_LABELS[id] ?: id)
        }
        entityLinks.forEach { add(it.type, it.id, it.label) }
        return out
    }

    fun applyAutoClassificationOnImport(
        record: CuratedResourceRecord,
        state: AppState? = null,
        corrections: List<ClassificationCorrectionRecord> = state?.curatedLibrary?.classificationCorrections.orEmpty(),
        nowMs: Long = 0L
    ): CuratedResourceRecord {
        val cls = classifyCuratedResource(record, state, corrections, nowMs)
        return if (cls.status == "auto_applied" && cls.suggestedDomainIds.isNotEmpty()) {
            record.copy(
                domainId = record.domainId ?: cls.suggestedDomainIds.firstOrNull(),
                tags = (record.tags + cls.suggestedTags).distinct(),
                linkedEntities = mergeDomainLinkEdges(
                    record.linkedEntities,
                    cls.suggestedDomainIds,
                    cls.suggestedPdDomainIds,
                    cls.suggestedMoneyTrackIds,
                    cls.suggestedEntityLinks
                ),
                difficulty = record.difficulty ?: cls.suggestedDifficulty,
                intendedAudience = record.intendedAudience ?: cls.suggestedAudience,
                classification = cls,
                updatedAtMs = nowMs
            )
        } else {
            record.copy(classification = cls)
        }
    }

    private fun upsertCorrection(
        corrections: List<ClassificationCorrectionRecord>,
        entry: ClassificationCorrectionRecord
    ): List<ClassificationCorrectionRecord> {
        val list = corrections.toMutableList()
        val idx = list.indexOfFirst { it.resourceId == entry.resourceId && it.canonicalKey == entry.canonicalKey }
        if (idx >= 0) {
            val prev = list[idx]
            list[idx] = entry.copy(
                acceptedDomainIds = entry.acceptedDomainIds.distinct(),
                rejectedDomainIds = (prev.rejectedDomainIds.filterNot { entry.acceptedDomainIds.contains(it) } + entry.rejectedDomainIds).distinct(),
                userTags = entry.userTags.distinct()
            )
        } else {
            list.add(entry)
        }
        return list.takeLast(MAX_CORRECTION_HISTORY)
    }

    fun acceptClassificationSuggestion(
        library: CuratedLibraryState?,
        resourceId: String,
        nowMs: Long
    ): CuratedLibraryState {
        val base = library ?: CuratedLibraryState()
        val target = base.resources.find { it.id == resourceId } ?: return base
        val cls = target.classification ?: return base
        val primaryDomain = target.domainId ?: cls.suggestedDomainIds.firstOrNull()
        val nextLinks = mergeDomainLinkEdges(
            target.linkedEntities,
            cls.suggestedDomainIds,
            cls.suggestedPdDomainIds,
            cls.suggestedMoneyTrackIds,
            cls.suggestedEntityLinks
        )
        val nextTags = (target.tags + cls.suggestedTags).distinct()
        val updated = target.copy(
            domainId = primaryDomain,
            difficulty = target.difficulty ?: cls.suggestedDifficulty,
            intendedAudience = target.intendedAudience ?: cls.suggestedAudience,
            tags = nextTags,
            linkedEntities = nextLinks,
            classification = cls.copy(status = "confirmed", origin = "user", evaluatedAtMs = nowMs),
            updatedAtMs = nowMs
        )
        val nextCorrections = upsertCorrection(
            base.classificationCorrections,
            ClassificationCorrectionRecord(
                resourceId = target.id,
                canonicalKey = getCanonicalCorrectionKey(target),
                hostKey = extractHost(target.canonicalUrl ?: target.sourceUrl),
                acceptedDomainIds = (listOfNotNull(primaryDomain) + cls.suggestedDomainIds).distinct(),
                rejectedDomainIds = emptyList(),
                confirmedKind = updated.kind,
                userTags = nextTags,
                correctedAtMs = nowMs
            )
        )
        return base.copy(
            resources = base.resources.map { if (it.id == resourceId) updated else it },
            classificationCorrections = nextCorrections
        )
    }

    fun rejectClassificationSuggestion(
        library: CuratedLibraryState?,
        resourceId: String,
        rejectedDomainIds: List<String>? = null,
        nowMs: Long
    ): CuratedLibraryState {
        val base = library ?: CuratedLibraryState()
        val target = base.resources.find { it.id == resourceId } ?: return base
        val prevCls = target.classification
        val domainsToReject = if (!rejectedDomainIds.isNullOrEmpty()) rejectedDomainIds else prevCls?.suggestedDomainIds.orEmpty()
        val wasAutoApplied = prevCls?.status == "auto_applied"
        val nextDomainId = if (wasAutoApplied && target.domainId != null && domainsToReject.contains(target.domainId)) {
            null
        } else {
            target.domainId
        }
        val nextLinks = if (wasAutoApplied) {
            target.linkedEntities.filterNot { it.type == "domain" && domainsToReject.contains(it.id) }
        } else {
            target.linkedEntities
        }
        val updated = target.copy(
            domainId = nextDomainId,
            linkedEntities = nextLinks,
            classification = (prevCls ?: ResourceClassificationState(rationale = "Rejected by user")).copy(
                status = "rejected",
                origin = "user",
                evaluatedAtMs = nowMs
            ),
            updatedAtMs = nowMs
        )
        val nextCorrections = upsertCorrection(
            base.classificationCorrections,
            ClassificationCorrectionRecord(
                resourceId = target.id,
                canonicalKey = getCanonicalCorrectionKey(target),
                hostKey = extractHost(target.canonicalUrl ?: target.sourceUrl),
                acceptedDomainIds = emptyList(),
                rejectedDomainIds = domainsToReject,
                confirmedKind = null,
                userTags = target.tags,
                correctedAtMs = nowMs
            )
        )
        return base.copy(
            resources = base.resources.map { if (it.id == resourceId) updated else it },
            classificationCorrections = nextCorrections
        )
    }

    fun confirmUserClassification(
        library: CuratedLibraryState?,
        resourceId: String,
        confirmedDomainIds: List<String>,
        confirmedKind: String? = null,
        userTags: List<String>? = null,
        nowMs: Long
    ): CuratedLibraryState {
        val base = library ?: CuratedLibraryState()
        val target = base.resources.find { it.id == resourceId } ?: return base
        val validDomains = confirmedDomainIds.filter { CANONICAL_WL_DOMAIN_IDS.contains(it) }.distinct()
        val prevSuggested = target.classification?.suggestedDomainIds.orEmpty()
        val rejected = prevSuggested.filterNot { validDomains.contains(it) }
        val nextKind = confirmedKind?.let(CuratedResourceEngine::normalizeResourceKind) ?: target.kind
        val nextTags = userTags?.map { it.trim() }?.filter { it.isNotEmpty() }?.distinct() ?: target.tags
        val nonDomainLinks = target.linkedEntities.filterNot { it.type == "domain" }
        val nextLinks = mergeDomainLinkEdges(nonDomainLinks, validDomains, emptyList(), emptyList(), emptyList())
        val updated = target.copy(
            kind = nextKind,
            domainId = validDomains.firstOrNull(),
            tags = nextTags,
            linkedEntities = nextLinks,
            classification = ResourceClassificationState(
                status = "confirmed",
                classifierVersion = CLASSIFIER_VERSION,
                origin = "user",
                suggestedKind = nextKind,
                suggestedDomainIds = validDomains,
                suggestedPdDomainIds = target.classification?.suggestedPdDomainIds.orEmpty(),
                suggestedMoneyTrackIds = target.classification?.suggestedMoneyTrackIds.orEmpty(),
                suggestedDifficulty = target.difficulty ?: target.classification?.suggestedDifficulty,
                suggestedAudience = target.intendedAudience ?: target.classification?.suggestedAudience,
                suggestedTags = nextTags,
                suggestedEntityLinks = nextLinks,
                confidence = 1.0,
                confidenceTier = "high",
                evidence = listOf(
                    ClassificationEvidence(
                        field = "user_override",
                        signal = validDomains.joinToString(", ").ifEmpty { "none" },
                        target = validDomains.firstOrNull() ?: "unassigned",
                        weight = 1.0,
                        reason = "Confirmed explicitly by user"
                    )
                ),
                rationale = if (validDomains.isNotEmpty()) "Confirmed explicitly by user." else "User cleared domain assignment.",
                evaluatedAtMs = nowMs
            ),
            updatedAtMs = nowMs
        )
        val nextCorrections = upsertCorrection(
            base.classificationCorrections,
            ClassificationCorrectionRecord(
                resourceId = target.id,
                canonicalKey = getCanonicalCorrectionKey(target),
                hostKey = extractHost(target.canonicalUrl ?: target.sourceUrl),
                acceptedDomainIds = validDomains,
                rejectedDomainIds = rejected,
                confirmedKind = nextKind,
                userTags = nextTags,
                correctedAtMs = nowMs
            )
        )
        return base.copy(
            resources = base.resources.map { if (it.id == resourceId) updated else it },
            classificationCorrections = nextCorrections
        )
    }

    fun unlinkEntityFromResource(
        library: CuratedLibraryState?,
        resourceId: String,
        entityType: String,
        entityId: String,
        nowMs: Long
    ): CuratedLibraryState {
        val base = library ?: CuratedLibraryState()
        return base.copy(
            resources = base.resources.map { r ->
                if (r.id != resourceId) r else {
                    val nextLinks = r.linkedEntities.filterNot { it.type == entityType && it.id == entityId }
                    val nextDomain = if (entityType == "domain" && r.domainId == entityId) {
                        nextLinks.firstOrNull { it.type == "domain" }?.id
                    } else {
                        r.domainId
                    }
                    r.copy(domainId = nextDomain, linkedEntities = nextLinks, updatedAtMs = nowMs)
                }
            }
        )
    }

    fun markSourceAvailability(
        library: CuratedLibraryState?,
        resourceId: String,
        verificationStatus: String,
        nowMs: Long
    ): CuratedLibraryState {
        val base = library ?: CuratedLibraryState()
        val safeStatus = when (verificationStatus) {
            "unverified", "verified_by_user", "metadata_fetched", "broken_link" -> verificationStatus
            else -> "unverified"
        }
        return base.copy(
            resources = base.resources.map { r ->
                if (r.id == resourceId) r.copy(verificationStatus = safeStatus, updatedAtMs = nowMs) else r
            }
        )
    }

    fun reclassifyPendingResources(
        library: CuratedLibraryState?,
        state: AppState? = null,
        nowMs: Long
    ): CuratedLibraryState {
        val base = library ?: CuratedLibraryState()
        val corrections = base.classificationCorrections
        return base.copy(
            resources = base.resources.map { r ->
                val st = r.classification?.status
                if (r.archived || st == "confirmed" || st == "rejected") return@map r
                if (r.domainId != null && st != "auto_applied") return@map r
                applyAutoClassificationOnImport(r, state, corrections, nowMs)
            }
        )
    }
}
