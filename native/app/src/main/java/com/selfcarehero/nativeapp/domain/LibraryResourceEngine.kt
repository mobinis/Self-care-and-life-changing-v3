package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.URI
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@Serializable
data class VideoPlaybackProgress(
    val videoId: String,
    val watchedSeconds: Int = 0,
    val durationSeconds: Int = 0,
    val completed: Boolean = false,
    val updatedAtMs: Long = 0L
)

@Serializable
data class VideoProgressStoreSnapshot(
    val version: Int = 1,
    val items: Map<String, VideoPlaybackProgress> = emptyMap()
)

data class LibraryValidationResult(
    val ok: Boolean,
    val normalizedUrl: String = "",
    val error: String? = null
)

object LibraryResourceEngine {

    val SEEDED_SAMPLE_BOOK_IDS: Set<String> = setOf(
        "book_carnegie",
        "book_boundaries",
        "book_crucial_convos",
        "book_permission_feel"
    )

    val SEEDED_SAMPLE_VIDEO_IDS: Set<String> = setOf(
        "vid_breathing",
        "vid_listening",
        "vid_boundaries",
        "vid_conflict",
        "vid_confidence",
        "vid_friends",
        "vid_eq_emotions"
    )

    private val progressJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun isSeededSampleBook(book: BookResourceItem): Boolean {
        return SEEDED_SAMPLE_BOOK_IDS.contains(book.id)
    }

    fun isSeededSampleVideo(video: VideoResourceItem): Boolean {
        return video.isCustom != true && SEEDED_SAMPLE_VIDEO_IDS.contains(video.id)
    }

    fun removeSeededSampleBooks(books: List<BookResourceItem>): List<BookResourceItem> {
        return books.filterNot { isSeededSampleBook(it) }
    }

    fun removeSeededSampleVideos(videos: List<VideoResourceItem>): List<VideoResourceItem> {
        return videos.filterNot { isSeededSampleVideo(it) }
    }

    fun calcReadingPercent(
        pagesRead: Int,
        totalPages: Int,
        chapters: List<BookChapter> = emptyList()
    ): Int {
        if (totalPages > 0) {
            if (pagesRead <= 0) return 0
            if (pagesRead >= totalPages) return 100
            return ((pagesRead.toDouble() / totalPages.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        }
        if (chapters.isNotEmpty()) {
            val readCount = chapters.count { it.read }
            return ((readCount.toDouble() / chapters.size.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        }
        return 0
    }

    fun validateHttpUrl(rawUrl: String, allowEmpty: Boolean = false): LibraryValidationResult {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return if (allowEmpty) {
                LibraryValidationResult(ok = true, normalizedUrl = "")
            } else {
                LibraryValidationResult(
                    ok = false,
                    error = "Please enter a valid web URL starting with https:// or http://."
                )
            }
        }
        return try {
            val safeNormalized = SafeExternalLinkPolicy.normalizeSafeHttpUrl(trimmed)
            if (safeNormalized == null) {
                val uri = URI(trimmed)
                val scheme = (uri.scheme ?: "").lowercase(Locale.ROOT)
                val err = if (scheme != "http" && scheme != "https") {
                    "Unsupported URL scheme '$scheme'. Only https:// and http:// links are allowed."
                } else {
                    "URL must include a valid website host without embedded credentials or control characters."
                }
                LibraryValidationResult(ok = false, error = err)
            } else {
                LibraryValidationResult(ok = true, normalizedUrl = safeNormalized)
            }
        } catch (_: Exception) {
            LibraryValidationResult(
                ok = false,
                error = "Invalid URL format. Include https:// (e.g. https://youtube.com/watch?v=...)."
            )
        }
    }

    fun validateCustomBookInput(
        title: String,
        totalPages: Int?,
        initialPagesRead: Int = 0,
        externalUrl: String = ""
    ): LibraryValidationResult {
        if (title.trim().isEmpty()) {
            return LibraryValidationResult(ok = false, error = "Enter a book title.")
        }
        if (totalPages == null || totalPages < 1) {
            return LibraryValidationResult(ok = false, error = "Total pages must be at least 1.")
        }
        if (totalPages > 20_000) {
            return LibraryValidationResult(ok = false, error = "Total pages cannot exceed 20,000.")
        }
        if (initialPagesRead < 0) {
            return LibraryValidationResult(ok = false, error = "Pages read cannot be negative.")
        }
        if (initialPagesRead > totalPages) {
            return LibraryValidationResult(
                ok = false,
                error = "Pages read ($initialPagesRead) cannot exceed total pages ($totalPages)."
            )
        }
        if (externalUrl.trim().isNotEmpty()) {
            val urlCheck = validateHttpUrl(externalUrl, allowEmpty = false)
            if (!urlCheck.ok) return urlCheck
            return urlCheck
        }
        return LibraryValidationResult(ok = true)
    }

    fun validateBookChapterInput(
        title: String,
        summary: String = "",
        practicalExercise: String = ""
    ): LibraryValidationResult {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            return LibraryValidationResult(ok = false, error = "Enter a chapter title.")
        }
        if (cleanTitle.length > 200) {
            return LibraryValidationResult(ok = false, error = "Chapter title cannot exceed 200 characters.")
        }
        if (cleanTitle.contains('\u0000') || summary.contains('\u0000') || practicalExercise.contains('\u0000')) {
            return LibraryValidationResult(ok = false, error = "Chapter fields contain unsupported control characters.")
        }
        return LibraryValidationResult(ok = true)
    }

    fun buildBookChapter(
        index: Int,
        title: String,
        summary: String = "",
        practicalExercise: String = "",
        keyTakeaways: List<String> = emptyList(),
        read: Boolean = false,
        timestampMs: Long = System.currentTimeMillis()
    ): BookChapter {
        return BookChapter(
            id = "ch_${timestampMs}_${index}",
            title = title.trim(),
            summary = summary.trim(),
            keyTakeaways = keyTakeaways.map { it.trim() }.filter { it.isNotEmpty() },
            practicalExercise = practicalExercise.trim(),
            read = read
        )
    }

    fun validateReadingSessionInput(
        startPage: Int,
        endPage: Int,
        totalPages: Int,
        durationMinutes: Int
    ): LibraryValidationResult {
        if (startPage < 0 || endPage < 0) {
            return LibraryValidationResult(ok = false, error = "Page numbers cannot be negative.")
        }
        if (endPage < startPage) {
            return LibraryValidationResult(
                ok = false,
                error = "End page ($endPage) cannot be less than start page ($startPage)."
            )
        }
        if (totalPages > 0 && endPage > totalPages) {
            return LibraryValidationResult(
                ok = false,
                error = "End page ($endPage) cannot exceed the book's total pages ($totalPages)."
            )
        }
        if (durationMinutes < 1) {
            return LibraryValidationResult(ok = false, error = "Duration must be at least 1 minute.")
        }
        return LibraryValidationResult(ok = true)
    }

    fun validateMasterclassInput(title: String, url: String): LibraryValidationResult {
        if (title.trim().isEmpty()) {
            return LibraryValidationResult(ok = false, error = "Enter a video title.")
        }
        return validateHttpUrl(url, allowEmpty = false)
    }

    fun updateVideoResource(
        existing: VideoResourceItem,
        title: String,
        instructor: String,
        url: String,
        category: String,
        durationLabel: String = existing.durationLabel,
        description: String = existing.description
    ): Pair<VideoResourceItem?, LibraryValidationResult> {
        val check = validateMasterclassInput(title, url)
        if (!check.ok) return null to check
        val cleanCategory = category.trim().ifEmpty { existing.category.ifEmpty { "Masterclass" } }
        val cleanInstructor = instructor.trim().takeIf { it.isNotEmpty() }
        val cleanDuration = durationLabel.trim().ifEmpty { existing.durationLabel }
        val cleanDescription = description.trim()
        val updated = existing.copy(
            title = title.trim(),
            instructor = cleanInstructor,
            url = check.normalizedUrl,
            category = cleanCategory,
            durationLabel = cleanDuration,
            description = cleanDescription
        )
        return updated to check
    }

    fun parseDurationLabelToSeconds(label: String): Int {
        val raw = label.trim().lowercase()
        if (raw.isEmpty()) return 0

        val colonMatch = Regex("^(\\d+):(\\d{1,2})(?::(\\d{1,2}))?$").find(raw)
        if (colonMatch != null) {
            val p1 = colonMatch.groupValues[1].toIntOrNull() ?: 0
            val p2 = colonMatch.groupValues[2].toIntOrNull() ?: 0
            val p3 = colonMatch.groupValues[3].toIntOrNull()
            return if (p3 != null) {
                p1 * 3600 + p2 * 60 + p3
            } else {
                p1 * 60 + p2
            }
        }

        var total = 0
        val hrMatch = Regex("(\\d+)\\s*h").find(raw)
        val minMatch = Regex("(\\d+)\\s*m").find(raw)
        val secMatch = Regex("(\\d+)\\s*s").find(raw)
        if (hrMatch != null) total += (hrMatch.groupValues[1].toIntOrNull() ?: 0) * 3600
        if (minMatch != null) total += (minMatch.groupValues[1].toIntOrNull() ?: 0) * 60
        if (secMatch != null) total += secMatch.groupValues[1].toIntOrNull() ?: 0
        if (total > 0) return total

        val plainNum = raw.toIntOrNull()
        return if (plainNum != null && plainNum > 0) plainNum * 60 else 0
    }

    fun computeVideoProgressPercent(
        video: VideoResourceItem,
        progress: VideoPlaybackProgress?
    ): Int {
        if (progress == null) return 0
        if (progress.completed) return 100
        val durationSec = max(progress.durationSeconds, parseDurationLabelToSeconds(video.durationLabel))
        if (durationSec <= 0 || progress.watchedSeconds <= 0) return 0
        return ((progress.watchedSeconds.toDouble() / durationSec.toDouble()) * 100.0)
            .roundToInt()
            .coerceIn(0, 100)
    }

    fun serializeVideoProgressStore(snapshot: VideoProgressStoreSnapshot): String {
        return progressJson.encodeToString(VideoProgressStoreSnapshot.serializer(), snapshot)
    }

    fun decodeVideoProgressStoreResult(rawJson: String?): Result<VideoProgressStoreSnapshot> {
        if (rawJson.isNullOrBlank()) return Result.success(VideoProgressStoreSnapshot())
        return runCatching {
            progressJson.decodeFromString(VideoProgressStoreSnapshot.serializer(), rawJson)
        }
    }

    fun deserializeVideoProgressStore(rawJson: String?): VideoProgressStoreSnapshot {
        return decodeVideoProgressStoreResult(rawJson).getOrDefault(VideoProgressStoreSnapshot())
    }

    fun validateQuoteInput(quote: String): LibraryValidationResult {
        val clean = quote.trim()
        if (clean.isEmpty()) {
            return LibraryValidationResult(ok = false, error = "Enter a quote or key insight to save.")
        }
        if (clean.length > 600) {
            return LibraryValidationResult(ok = false, error = "Quote cannot exceed 600 characters.")
        }
        if (clean.contains('\u0000')) {
            return LibraryValidationResult(ok = false, error = "Quote contains unsupported control characters.")
        }
        return LibraryValidationResult(ok = true)
    }

    fun addQuoteToBook(book: BookResourceItem, quote: String): BookResourceItem {
        val clean = quote.trim()
        if (clean.isEmpty()) return book
        val existing = book.favoriteQuotes.orEmpty()
        if (existing.any { it.equals(clean, ignoreCase = true) }) return book
        return book.copy(favoriteQuotes = listOf(clean) + existing)
    }

    fun removeQuoteFromBook(book: BookResourceItem, index: Int): BookResourceItem {
        val existing = book.favoriteQuotes.orEmpty()
        if (index !in existing.indices) return book
        return book.copy(favoriteQuotes = existing.filterIndexed { i, _ -> i != index })
    }
}
