package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.text.Normalizer
import java.time.Instant
import java.time.ZoneId

enum class JournalEntryType(val id: String, val label: String) {
    DAILY_REFLECTION("daily_reflection", "Daily Reflection"),
    QUICK_MOOD("quick_mood", "Mood Check-In"),
    MORNING_INTENTION("morning_intention", "Morning Intention"),
    EVENING_WIND_DOWN("evening_wind_down", "Evening Wind-Down"),
    STUDY_NOTE("study_note", "Study / Library Note"),
    GRATITUDE("gratitude", "Gratitude");

    companion object {
        fun fromId(raw: String?): JournalEntryType {
            return entries.firstOrNull { it.id == raw } ?: DAILY_REFLECTION
        }
    }
}

enum class JournalFolder(val id: String, val label: String) {
    RECENT("recent", "Recent"),
    CALENDAR("calendar", "Calendar"),
    LINKED("linked", "Linked"),
    ARCHIVED("archived", "Archived"),
    TRASH("trash", "Trash")
}

@Serializable
data class JournalEntityLink(
    val targetType: String, // "goal" | "domain" | "habit" | "book" | "video" | "timeblock"
    val targetId: String,
    val labelSnapshot: String
)

@Serializable
data class JournalHubMetadata(
    val entryId: String,
    val title: String = "",
    val entryType: String = JournalEntryType.DAILY_REFLECTION.id,
    val archived: Boolean = false,
    val deletedAtMs: Long? = null,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
    val links: List<JournalEntityLink> = emptyList(),
    val rewriteOriginalBody: String? = null,
    val rewriteProviderLabel: String? = null
)

@Serializable
data class JournalDraftSnapshot(
    val title: String = "",
    val text: String = "",
    val mood: Int = 3,
    val entryType: String = JournalEntryType.DAILY_REFLECTION.id,
    val tagsText: String = "",
    val links: List<JournalEntityLink> = emptyList(),
    val savedAtMs: Long = 0L
)

@Serializable
data class JournalCompanionStoreSnapshot(
    val version: Int = 1,
    val metadataById: Map<String, JournalHubMetadata> = emptyMap(),
    val activeDraft: JournalDraftSnapshot? = null
)

data class JournalHubRecord(
    val entry: JournalEntry,
    val metadata: JournalHubMetadata
)

data class JournalValidationResult(
    val ok: Boolean,
    val cleanText: String = "",
    val cleanTitle: String = "",
    val clampedMood: Int = 3,
    val error: String? = null
)

data class JournalFilterQuery(
    val query: String = "",
    val folder: JournalFolder = JournalFolder.RECENT,
    val moodFilter: Int? = null,
    val typeFilter: String? = null,
    val dateKey: String? = null
)

data class ResolvedJournalLinkDisplay(
    val link: JournalEntityLink,
    val resolvedLabel: String,
    val exists: Boolean
)

data class PrivacyRedactedHomeSummary(
    val todayCount: Int,
    val totalActiveCount: Int,
    val linkedCount: Int,
    val hasMoodToday: Boolean
)

object JournalHubEngine {

    private val journalJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val combiningMarksRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val punctuationSplitRegex = Regex("[^\\p{L}\\p{N}]+")

    fun validateJournalEntry(
        text: String,
        mood: Int,
        title: String = "",
        maxLength: Int = 20_000
    ): JournalValidationResult {
        if (text.indexOf('\u0000') >= 0 || title.indexOf('\u0000') >= 0) {
            return JournalValidationResult(ok = false, error = "Invalid null character detected in reflection.")
        }
        val trimmedText = text.trim()
        if (trimmedText.isEmpty()) {
            return JournalValidationResult(ok = false, error = "Write at least a sentence before saving.")
        }
        if (trimmedText.length > maxLength) {
            return JournalValidationResult(
                ok = false,
                error = "Entry exceeds the $maxLength-character limit (${trimmedText.length} characters)."
            )
        }
        val cleanTitle = title.trim().take(160)
        return JournalValidationResult(
            ok = true,
            cleanText = trimmedText,
            cleanTitle = cleanTitle,
            clampedMood = mood.coerceIn(0, 4)
        )
    }

    fun normalizeTags(rawTags: List<String>): List<String> {
        val seen = LinkedHashSet<String>()
        val result = ArrayList<String>()
        rawTags.forEach { raw ->
            val trimmed = raw.trim()
            if (trimmed.isNotEmpty()) {
                val withHash = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
                val key = withHash.lowercase()
                if (seen.add(key)) {
                    result.add(withHash)
                }
            }
        }
        return result
    }

    fun normalizeSearchFold(input: String): String {
        if (input.isBlank()) return ""
        val decomposed = Normalizer.normalize(input, Normalizer.Form.NFD)
        val stripped = combiningMarksRegex.replace(decomposed, "")
        return punctuationSplitRegex.replace(stripped.lowercase(), " ").trim()
    }

    fun toLocalDateKey(epochMs: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalDate().toString()
    }

    fun resolveLinkLabel(link: JournalEntityLink, state: AppState): ResolvedJournalLinkDisplay {
        val liveLabel: String? = when (link.targetType) {
            "goal" -> state.connectedGoals.orEmpty().firstOrNull { it.id == link.targetId }?.title
            "domain" -> state.connectedDomains.orEmpty().firstOrNull { it.id == link.targetId }?.name
            "becoming" -> state.becomingPathways.orEmpty().firstOrNull { it.id == link.targetId }?.let {
                "${it.domainName}: ${it.directionStatement}".take(72)
            }
            "habit" -> state.nodes.firstOrNull { it.id == link.targetId }?.n
            "book" -> state.bookResources.firstOrNull { it.id == link.targetId }?.title
            "video" -> state.videoResources.firstOrNull { it.id == link.targetId }?.title
            "course" -> state.courses.orEmpty().firstOrNull { it.id == link.targetId }?.title
            "timeblock" -> state.timeBlocks.orEmpty().firstOrNull { it.id == link.targetId }?.title
            "exploration" -> state.explorationItems.orEmpty().firstOrNull { it.id == link.targetId }?.title
            "lesson" -> state.learnedItems.orEmpty().firstOrNull { it.id == link.targetId }?.title
            "virtue" -> VirtueEngine.FRANKLIN_VIRTUES.firstOrNull { it.key == link.targetId }?.name
            "roadmap" -> state.roadmapGoals.firstOrNull { it.id == link.targetId }?.title
            "target" -> state.measurableTargets.firstOrNull { it.id == link.targetId }?.title
            "workout" -> state.workoutSessions.firstOrNull { it.id == link.targetId }?.let { "${it.routineName} (${it.date})" }
            "fieldbook" -> state.fieldbookGuides.orEmpty().firstOrNull { it.id == link.targetId }?.title
            else -> null
        }
        return if (!liveLabel.isNullOrBlank()) {
            ResolvedJournalLinkDisplay(link = link, resolvedLabel = liveLabel, exists = true)
        } else {
            val fallback = if (link.labelSnapshot.isNotBlank()) {
                "${link.labelSnapshot} (Linked item removed)"
            } else {
                "Linked item removed"
            }
            ResolvedJournalLinkDisplay(link = link, resolvedLabel = fallback, exists = false)
        }
    }

    private fun extractNumericTimestampFromId(id: String): Long {
        val digits = id.substringAfterLast('_', "")
        return digits.toLongOrNull()?.takeIf { it > 1_000_000_000_000L } ?: 0L
    }

    fun hydrateJournalHubRecords(
        entries: List<JournalEntry>,
        metadataMap: Map<String, JournalHubMetadata>
    ): List<JournalHubRecord> {
        return entries.mapIndexed { index, entry ->
            val existing = metadataMap[entry.id]
            val inferredTs = extractNumericTimestampFromId(entry.id)
            val entryType = existing?.entryType ?: if (entry.g.any { it.equals("#mood_checkin", ignoreCase = true) || it.equals("checkin", ignoreCase = true) }) {
                JournalEntryType.QUICK_MOOD.id
            } else {
                JournalEntryType.DAILY_REFLECTION.id
            }
            val meta = if (existing != null) {
                val created = existing.createdAtMs.takeIf { it > 0L } ?: inferredTs
                val updated = existing.updatedAtMs.takeIf { it > 0L } ?: created
                existing.copy(createdAtMs = created, updatedAtMs = updated)
            } else {
                JournalHubMetadata(
                    entryId = entry.id,
                    title = "",
                    entryType = entryType,
                    archived = false,
                    deletedAtMs = null,
                    createdAtMs = inferredTs,
                    updatedAtMs = inferredTs,
                    links = emptyList()
                )
            }
            index to JournalHubRecord(entry = entry, metadata = meta)
        }.sortedWith(
            compareByDescending<Pair<Int, JournalHubRecord>> { it.second.entry.d }
                .thenByDescending { maxOf(it.second.metadata.updatedAtMs, it.second.metadata.createdAtMs) }
                .thenBy { it.first }
        ).map { it.second }
    }

    fun filterJournalRecords(
        records: List<JournalHubRecord>,
        filter: JournalFilterQuery
    ): List<JournalHubRecord> {
        val foldedQuery = normalizeSearchFold(filter.query)
        val queryTokens = if (foldedQuery.isEmpty()) emptyList() else foldedQuery.split(" ").filter { it.isNotEmpty() }

        return records.filter { rec ->
            val meta = rec.metadata
            val inTrash = meta.deletedAtMs != null
            val inArchive = !inTrash && meta.archived

            val folderOk = when (filter.folder) {
                JournalFolder.TRASH -> inTrash
                JournalFolder.ARCHIVED -> inArchive
                JournalFolder.LINKED -> !inTrash && !inArchive && (meta.links.isNotEmpty() || !rec.entry.timeBlockingSessionDate.isNullOrBlank())
                JournalFolder.CALENDAR -> !inTrash && !inArchive
                JournalFolder.RECENT -> !inTrash && !inArchive
            }
            if (!folderOk) return@filter false

            if (filter.moodFilter != null && rec.entry.m != filter.moodFilter) {
                return@filter false
            }
            if (!filter.typeFilter.isNullOrBlank() && meta.entryType != filter.typeFilter) {
                return@filter false
            }
            if (!filter.dateKey.isNullOrBlank() && rec.entry.d != filter.dateKey) {
                return@filter false
            }

            if (queryTokens.isEmpty()) return@filter true

            val searchable = normalizeSearchFold(
                buildString {
                    append(meta.title).append(' ')
                    append(rec.entry.t).append(' ')
                    append(rec.entry.g.joinToString(" ")).append(' ')
                    append(meta.links.joinToString(" ") { it.labelSnapshot })
                }
            )
            queryTokens.all { token -> searchable.contains(token) }
        }
    }

    fun createPrivacyRedactedHomeSummary(
        records: List<JournalHubRecord>,
        todayStr: String = DateTimeUtils.todayStr()
    ): PrivacyRedactedHomeSummary {
        val active = records.filter { it.metadata.deletedAtMs == null && !it.metadata.archived }
        val todayActive = active.filter { it.entry.d == todayStr }
        val linkedCount = active.count { it.metadata.links.isNotEmpty() || !it.entry.timeBlockingSessionDate.isNullOrBlank() }
        return PrivacyRedactedHomeSummary(
            todayCount = todayActive.size,
            totalActiveCount = active.size,
            linkedCount = linkedCount,
            hasMoodToday = todayActive.isNotEmpty()
        )
    }

    fun serializeStoreSnapshot(snapshot: JournalCompanionStoreSnapshot): String {
        return journalJson.encodeToString(JournalCompanionStoreSnapshot.serializer(), snapshot)
    }

    fun decodeStoreSnapshotResult(rawJson: String?): Result<JournalCompanionStoreSnapshot> {
        if (rawJson.isNullOrBlank()) return Result.success(JournalCompanionStoreSnapshot())
        return runCatching {
            journalJson.decodeFromString(JournalCompanionStoreSnapshot.serializer(), rawJson)
        }
    }

    fun deserializeStoreSnapshot(rawJson: String?): JournalCompanionStoreSnapshot {
        return decodeStoreSnapshotResult(rawJson).getOrDefault(JournalCompanionStoreSnapshot())
    }
}
