package com.selfcarehero.nativeapp.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.IntentCompat
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CuratedPdfInspector
import com.selfcarehero.nativeapp.domain.CuratedResourceEngine
import com.selfcarehero.nativeapp.domain.CuratedResourceImportEngine
import com.selfcarehero.nativeapp.domain.CuratedResourceKinds
import com.selfcarehero.nativeapp.domain.ImportStagePreview
import com.selfcarehero.nativeapp.domain.StagedImportResource
import com.selfcarehero.nativeapp.domain.StagedResearchPackDraft
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.Locale

/**
 * Safely extracts ACTION_SEND and ACTION_SEND_MULTIPLE share payloads into a staged ImportStagePreview.
 *
 * Security invariants:
 * - Never crashes or throws on missing extras, revoked ContentResolver grants, or oversized attachments.
 * - Isolates per-item failures so one unreadable URI or invalid URL never drops valid items in a batch.
 * - Enforces 10 MB PDF and 2 MB text read ceilings.
 */
object ShareIntentResourceExtractor {

    private val LINE_URL_DETECT_REGEX = Regex("(https?://\\S+|(?:javascript|data|file|ftp)://?\\S*)", RegexOption.IGNORE_CASE)

    fun parseSharedTextPayload(
        sharedText: String?,
        sharedSubject: String?,
        state: AppState
    ): ImportStagePreview? {
        val raw = sharedText?.trim().orEmpty()
        val subject = sharedSubject?.trim()?.takeIf { it.isNotEmpty() }
        if (raw.isEmpty() && subject == null) return null

        if (raw.length > CuratedResourceImportEngine.MAX_TEXT_IMPORT_BYTES) {
            return ImportStagePreview(
                format = "file_text",
                errors = listOf("Shared text exceeds the 2 MB local import safety limit."),
                hasAnyValid = false
            )
        }

        if (raw.startsWith("{") || raw.startsWith("[")) {
            val jsonStage = CuratedResourceImportEngine.stageJsonResearchPack(raw, state, provenance = "android_share")
            if (jsonStage.hasAnyValid || jsonStage.items.isNotEmpty()) return jsonStage
        }

        if (raw.contains("\n") && (raw.contains("# ") || raw.contains("## ") || raw.contains("]("))) {
            val mdStage = CuratedResourceImportEngine.stageMarkdownResearchPack(
                rawMarkdown = raw,
                state = state,
                fallbackTitle = subject ?: "Shared Research Note",
                provenance = "android_share"
            )
            if (mdStage.hasAnyValid) return mdStage
        }

        val urlMatches = LINE_URL_DETECT_REGEX.findAll(raw).toList()
        if (urlMatches.size == 1 && raw.lines().size <= 2) {
            val rawUrl = urlMatches.first().value.trimEnd(')', ',', '.', ';')
            val noteRemainder = raw.replace(urlMatches.first().value, "").trim()
            return CuratedResourceImportEngine.stageUrlInput(
                rawUrl = rawUrl,
                state = state,
                customTitle = subject,
                notes = noteRemainder,
                provenance = "android_share"
            )
        }

        if (urlMatches.isNotEmpty()) {
            return CuratedResourceImportEngine.stageMultiUrlLines(raw, state, provenance = "android_share")
        }

        // Plain note without URL
        val noteTitle = subject ?: raw.lines().firstOrNull()?.take(80)?.trim().orEmpty().ifEmpty { "Shared Note" }
        val item = StagedImportResource(
            tempId = CuratedResourceEngine.createStableResourceId("share_note", "${noteTitle}_${raw.take(48)}"),
            include = true,
            valid = true,
            kind = CuratedResourceKinds.RESEARCH_NOTE,
            title = noteTitle,
            userNotes = raw.take(12_000),
            provenance = "android_share",
            extractionStatus = "text_file",
            extractionNote = "Shared text captured locally as a research note."
        )
        return ImportStagePreview(
            format = "file_text",
            items = listOf(item),
            hasAnyValid = true
        )
    }

    fun isShareIntent(intent: Intent?): Boolean {
        val action = intent?.action ?: return false
        return action == Intent.ACTION_SEND || action == Intent.ACTION_SEND_MULTIPLE
    }

    fun extractFromIntent(context: Context, intent: Intent?, state: AppState): ImportStagePreview? {
        if (!isShareIntent(intent) || intent == null) return null

        val items = mutableListOf<StagedImportResource>()
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        var packDraft: StagedResearchPackDraft? = null
        var resolvedFormat = "single_url"

        val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
        val sharedSubject = intent.getStringExtra(Intent.EXTRA_SUBJECT)
            ?: intent.getStringExtra(Intent.EXTRA_TITLE)

        val textPreview = parseSharedTextPayload(sharedText, sharedSubject, state)
        if (textPreview != null) {
            resolvedFormat = textPreview.format
            items.addAll(textPreview.items)
            errors.addAll(textPreview.errors)
            warnings.addAll(textPreview.warnings)
            packDraft = textPreview.packDraft
        }

        val uris = collectSharedUris(intent)
        for (uri in uris) {
            val filePreview = extractUriSafely(context, uri, state)
            resolvedFormat = filePreview.format
            items.addAll(filePreview.items)
            errors.addAll(filePreview.errors)
            warnings.addAll(filePreview.warnings)
            if (packDraft == null && filePreview.packDraft != null) {
                packDraft = filePreview.packDraft
            }
        }

        if (items.isEmpty() && errors.isEmpty()) {
            errors.add("No supported text, URL, or file was attached to this Android Share payload.")
        }

        return ImportStagePreview(
            format = resolvedFormat,
            items = items,
            packDraft = packDraft,
            errors = errors,
            warnings = warnings,
            hasAnyValid = items.any { it.valid } || (packDraft?.claims?.isNotEmpty() == true)
        )
    }

    private fun collectSharedUris(intent: Intent): List<Uri> {
        val uris = linkedSetOf<Uri>()
        if (intent.action == Intent.ACTION_SEND) {
            IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let(uris::add)
        } else if (intent.action == Intent.ACTION_SEND_MULTIPLE) {
            IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                ?.forEach(uris::add)
        }
        val clip = intent.clipData
        if (clip != null) {
            for (i in 0 until clip.itemCount) {
                clip.getItemAt(i)?.uri?.let(uris::add)
            }
        }
        return uris.toList()
    }

    internal fun extractUriSafely(context: Context, uri: Uri, state: AppState): ImportStagePreview {
        val scheme = uri.scheme?.lowercase(Locale.ROOT).orEmpty()
        if (scheme != "content" && scheme != "file") {
            return ImportStagePreview(
                format = "file_text",
                errors = listOf("Blocked unsupported shared URI scheme \"$scheme\"."),
                hasAnyValid = false
            )
        }
        val resolver = context.contentResolver
        val mime = runCatching { resolver.getType(uri) }.getOrNull()?.lowercase(Locale.ROOT).orEmpty()
        var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "shared_resource"
        var declaredSize = -1L

        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIdx >= 0) cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) declaredSize = cursor.getLong(sizeIdx)
                    }
                }
        }

        val lowerName = displayName.lowercase(Locale.ROOT)
        val isPdf = mime == "application/pdf" || lowerName.endsWith(".pdf")
        val maxBytes = if (isPdf) CuratedPdfInspector.MAX_PDF_BYTES else CuratedResourceImportEngine.MAX_TEXT_IMPORT_BYTES

        if (declaredSize > maxBytes) {
            return ImportStagePreview(
                format = if (isPdf) "file_pdf" else "file_text",
                errors = listOf("Shared file \"$displayName\" exceeds the ${maxBytes / (1024 * 1024)} MB safety cap."),
                hasAnyValid = false
            )
        }

        val isSupportedText = mime.startsWith("text/") ||
            mime == "application/json" ||
            lowerName.endsWith(".md") ||
            lowerName.endsWith(".markdown") ||
            lowerName.endsWith(".txt") ||
            lowerName.endsWith(".json") ||
            lowerName.endsWith(".csv") ||
            lowerName.endsWith(".bib")

        if (!isPdf && !isSupportedText) {
            return ImportStagePreview(
                format = "file_text",
                errors = listOf("Unsupported shared file format ($displayName · ${mime.ifEmpty { "unknown" }}). Supported: .pdf, .md, .txt, .json, .csv, .bib."),
                hasAnyValid = false
            )
        }

        val bytes = runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = stream.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes + 1) {
                        throw IllegalStateException("File exceeds ${maxBytes / (1024 * 1024)} MB limit")
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
        }.getOrElse { err ->
            return ImportStagePreview(
                format = if (isPdf) "file_pdf" else "file_text",
                errors = listOf("Unable to read shared file \"$displayName\": ${err.message ?: "permission denied"}."),
                hasAnyValid = false
            )
        } ?: return ImportStagePreview(
            format = if (isPdf) "file_pdf" else "file_text",
            errors = listOf("Unable to open shared file stream for \"$displayName\"."),
            hasAnyValid = false
        )

        return if (isPdf) {
            CuratedResourceImportEngine.stagePdfFileImport(bytes, displayName, state, provenance = "android_share")
        } else {
            val text = String(bytes, StandardCharsets.UTF_8)
            CuratedResourceImportEngine.stageTextFileImport(text, displayName, state, provenance = "android_share")
        }
    }
}
