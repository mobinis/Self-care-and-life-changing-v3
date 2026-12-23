package com.selfcarehero.nativeapp.domain

import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.Inflater

object PdfExtractionStatuses {
    const val FULL_TEXT = "full_text"
    const val PARTIAL_TEXT = "partial_text"
    const val METADATA_ONLY = "metadata_only"
    const val ENCRYPTED_OR_UNSUPPORTED = "encrypted_or_unsupported"
    const val INVALID_PDF = "invalid_pdf"
}

data class PdfInspectionResult(
    val ok: Boolean,
    val fileName: String,
    val byteLength: Int,
    val title: String? = null,
    val author: String? = null,
    val subject: String? = null,
    val publishedDate: String? = null,
    val extractedText: String = "",
    val extractionStatus: String,
    val extractionNote: String
)

/**
 * Pure JVM local PDF metadata & bounded text extractor.
 * Mirrors src/engines/curatedPdfInspector.ts and strictly reports extraction honesty.
 */
object CuratedPdfInspector {

    const val MAX_PDF_BYTES = 10 * 1024 * 1024 // 10 MB ceiling
    private const val MAX_EXTRACTED_CHARS = 24_000
    private const val MAX_STREAMS_TO_SCAN = 24
    private const val MAX_INFLATED_STREAM_BYTES = 512 * 1024

    private val ENCRYPT_REGEX = Regex("/Encrypt\\s+\\d+\\s+\\d+\\s+R|/Filter\\s*/Standard")
    private val XMP_TITLE_REGEX = Regex(
        "<dc:title>\\s*<rdf:Alt>\\s*<rdf:li[^>]*>([^<]{1,400})</rdf:li>",
        RegexOption.IGNORE_CASE
    )
    private val XMP_CREATOR_REGEX = Regex(
        "<dc:creator>\\s*<rdf:Seq>\\s*<rdf:li[^>]*>([^<]{1,300})</rdf:li>",
        RegexOption.IGNORE_CASE
    )
    private val DATE_REGEX = Regex("^(\\d{4})(\\d{2})?(\\d{2})?")
    private val BT_ET_REGEX = Regex("BT([\\s\\S]{1,12000}?)ET")
    private val LIT_TJ_REGEX = Regex("\\(([^()]*(?:\\\\.[^()]*)*)\\)\\s*(?:Tj|'|\\\")")
    private val ARR_TJ_REGEX = Regex("\\[([^\\]]{1,8000})\\]\\s*TJ")
    private val ARR_PART_REGEX = Regex("\\(([^()]*(?:\\\\.[^()]*)*)\\)")
    private val WHITESPACE_REGEX = Regex("\\s+")

    fun inspectPdfBytes(bytes: ByteArray, fileName: String): PdfInspectionResult {
        val cleanName = fileName.trim().ifEmpty { "document.pdf" }
        if (bytes.isEmpty()) {
            return PdfInspectionResult(
                ok = false,
                fileName = cleanName,
                byteLength = 0,
                extractionStatus = PdfExtractionStatuses.INVALID_PDF,
                extractionNote = "PDF file is empty."
            )
        }
        if (bytes.size > MAX_PDF_BYTES) {
            return PdfInspectionResult(
                ok = false,
                fileName = cleanName,
                byteLength = bytes.size,
                extractionStatus = PdfExtractionStatuses.INVALID_PDF,
                extractionNote = String.format(
                    Locale.US,
                    "PDF exceeds the 10 MB local safety cap (%.1f MB).",
                    bytes.size.toDouble() / (1024.0 * 1024.0)
                )
            )
        }

        val header = String(bytes, 0, minOf(16, bytes.size), StandardCharsets.ISO_8859_1)
        if (!header.startsWith("%PDF-")) {
            return PdfInspectionResult(
                ok = false,
                fileName = cleanName,
                byteLength = bytes.size,
                extractionStatus = PdfExtractionStatuses.INVALID_PDF,
                extractionNote = "File does not start with a valid %PDF- header."
            )
        }

        val rawLatin1 = String(bytes, StandardCharsets.ISO_8859_1)
        val isEncrypted = ENCRYPT_REGEX.containsMatchIn(rawLatin1)

        val title = extractPdfInfoField(rawLatin1, "Title")
            ?: XMP_TITLE_REGEX.find(rawLatin1)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
        val author = extractPdfInfoField(rawLatin1, "Author")
            ?: XMP_CREATOR_REGEX.find(rawLatin1)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
        val subject = extractPdfInfoField(rawLatin1, "Subject")
        val publishedDate = normalizePdfDate(extractPdfInfoField(rawLatin1, "CreationDate"))

        if (isEncrypted) {
            return PdfInspectionResult(
                ok = true,
                fileName = cleanName,
                byteLength = bytes.size,
                title = title,
                author = author,
                subject = subject,
                publishedDate = publishedDate,
                extractedText = "",
                extractionStatus = PdfExtractionStatuses.ENCRYPTED_OR_UNSUPPORTED,
                extractionNote = "Encrypted PDF streams cannot be decoded locally; only unencrypted metadata and attachment reference were preserved."
            )
        }

        val collected = mutableListOf<String>()
        var totalStreams = 0
        var unreadableCompressed = 0

        collected.addAll(extractTextObjectsFromStreamText(rawLatin1))

        var searchPos = 0
        var scannedStreams = 0
        while (scannedStreams < MAX_STREAMS_TO_SCAN) {
            val streamIdx = rawLatin1.indexOf("stream", searchPos)
            if (streamIdx < 0) break
            val headerStart = maxOf(0, streamIdx - 220)
            val dictHeader = rawLatin1.substring(headerStart, streamIdx)

            var dataStart = streamIdx + 6
            if (dataStart < rawLatin1.length && rawLatin1[dataStart] == '\r') dataStart++
            if (dataStart < rawLatin1.length && rawLatin1[dataStart] == '\n') dataStart++

            val endIdx = rawLatin1.indexOf("endstream", dataStart)
            if (endIdx < 0) break
            searchPos = endIdx + 9
            totalStreams++
            scannedStreams++

            val isFlate = dictHeader.contains("/FlateDecode")
            val hasOtherFilter = dictHeader.contains("/Filter") && !isFlate
            if (hasOtherFilter) {
                unreadableCompressed++
                continue
            }

            if (isFlate) {
                var dataEnd = endIdx
                while (dataEnd > dataStart && (rawLatin1[dataEnd - 1] == '\n' || rawLatin1[dataEnd - 1] == '\r')) {
                    dataEnd--
                }
                val slice = bytes.copyOfRange(dataStart, dataEnd)
                val inflated = tryInflateBytes(slice)
                if (inflated == null) {
                    unreadableCompressed++
                } else {
                    val inflatedStr = String(inflated, StandardCharsets.ISO_8859_1)
                    collected.addAll(extractTextObjectsFromStreamText(inflatedStr))
                }
            }
            if (collected.sumOf { it.length } >= MAX_EXTRACTED_CHARS) break
        }

        val mergedText = collected
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(" ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
            .take(MAX_EXTRACTED_CHARS)

        val status: String
        val note: String
        when {
            mergedText.isNotEmpty() && unreadableCompressed == 0 && totalStreams <= MAX_STREAMS_TO_SCAN -> {
                status = PdfExtractionStatuses.FULL_TEXT
                note = "Extracted metadata and ${mergedText.length} characters of local PDF text."
            }
            mergedText.isNotEmpty() -> {
                status = PdfExtractionStatuses.PARTIAL_TEXT
                note = "Extracted partial local text (${mergedText.length} chars); $unreadableCompressed compressed or image streams could not be decoded locally."
            }
            title != null || author != null || subject != null || totalStreams == 0 -> {
                status = PdfExtractionStatuses.METADATA_ONLY
                note = "Preserved PDF metadata and attachment reference. Document appears scanned or uses custom font encoding without local full-text extraction."
            }
            else -> {
                status = PdfExtractionStatuses.ENCRYPTED_OR_UNSUPPORTED
                note = "No extractable text or document info found; preserved attachment reference only."
            }
        }

        return PdfInspectionResult(
            ok = true,
            fileName = cleanName,
            byteLength = bytes.size,
            title = title,
            author = author,
            subject = subject,
            publishedDate = publishedDate,
            extractedText = mergedText,
            extractionStatus = status,
            extractionNote = note
        )
    }

    private fun extractPdfInfoField(rawAscii: String, key: String): String? {
        val regex = Regex("/$key\\s*\\(([^)]{1,600})\\)")
        val raw = regex.find(rawAscii)?.groupValues?.getOrNull(1) ?: return null
        return decodePdfLiteralString(raw).takeIf { it.isNotEmpty() }
    }

    private fun normalizePdfDate(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val clean = raw.removePrefix("D:").removePrefix("d:").trim()
        val m = DATE_REGEX.find(clean) ?: return null
        val y = m.groupValues[1]
        val mo = m.groupValues[2]
        val d = m.groupValues[3]
        return when {
            mo.isNotEmpty() && d.isNotEmpty() -> "$y-$mo-$d"
            mo.isNotEmpty() -> "$y-$mo"
            else -> y
        }
    }

    private fun decodePdfLiteralString(raw: String): String {
        val out = StringBuilder()
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            if (ch != '\\') {
                out.append(ch)
                i++
                continue
            }
            if (i + 1 >= raw.length) break
            i++
            when (val next = raw[i]) {
                'n' -> out.append('\n')
                'r' -> out.append('\r')
                't' -> out.append('\t')
                'b' -> out.append('\b')
                'f' -> out.append('\u000C')
                '(', ')', '\\' -> out.append(next)
                in '0'..'7' -> {
                    val end = minOf(raw.length, i + 3)
                    val oct = raw.substring(i, end).takeWhile { it in '0'..'7' }
                    if (oct.isNotEmpty()) {
                        out.append(oct.toInt(8).toChar())
                        i += oct.length - 1
                    }
                }
                '\r', '\n' -> {
                    if (next == '\r' && i + 1 < raw.length && raw[i + 1] == '\n') i++
                }
                else -> out.append(next)
            }
            i++
        }
        val rawDecoded = out.toString()
        if (rawDecoded.length >= 2 && rawDecoded[0].code == 0xFE && rawDecoded[1].code == 0xFF) {
            val utf16 = StringBuilder()
            var k = 2
            while (k + 1 < rawDecoded.length) {
                val code = (rawDecoded[k].code shl 8) or rawDecoded[k + 1].code
                if (code >= 32 || code == 9 || code == 10) utf16.append(code.toChar())
                k += 2
            }
            return utf16.toString().trim()
        }
        return rawDecoded
            .map { if (it.code in 0..8 || it.code in 11..31 || it.code == 127) ' ' else it }
            .joinToString("")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
    }

    private fun extractTextObjectsFromStreamText(streamText: String): List<String> {
        val chunks = mutableListOf<String>()
        for (block in BT_ET_REGEX.findAll(streamText)) {
            val body = block.groupValues[1]
            for (lit in LIT_TJ_REGEX.findAll(body)) {
                val decoded = decodePdfLiteralString(lit.groupValues[1])
                if (decoded.isNotEmpty()) chunks.add(decoded)
            }
            for (arr in ARR_TJ_REGEX.findAll(body)) {
                val parts = ARR_PART_REGEX.findAll(arr.groupValues[1])
                    .map { decodePdfLiteralString(it.groupValues[1]) }
                    .filter { it.isNotEmpty() }
                    .toList()
                if (parts.isNotEmpty()) chunks.add(parts.joinToString(""))
            }
        }
        return chunks
    }

    private fun tryInflateBytes(compressed: ByteArray): ByteArray? {
        var lastError: String? = null
        for (nowrap in listOf(false, true)) {
            val inflater = Inflater(nowrap)
            try {
                inflater.setInput(compressed)
                val out = ByteArrayOutputStream()
                val buf = ByteArray(4096)
                while (!inflater.finished() && out.size() < MAX_INFLATED_STREAM_BYTES) {
                    val count = inflater.inflate(buf)
                    if (count == 0) {
                        if (inflater.needsInput() || inflater.needsDictionary()) break
                    } else {
                        out.write(buf, 0, count)
                    }
                }
                if (out.size() > 0) return out.toByteArray()
            } catch (ex: Exception) {
                lastError = ex::class.java.simpleName
            } finally {
                inflater.end()
            }
        }
        if (lastError != null) {
            return null
        }
        return null
    }
}
