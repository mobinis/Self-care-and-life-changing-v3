package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.net.InetAddress
import java.net.URI
import java.util.Locale

/**
 * Standalone secret/URL redaction helpers shared by crash diagnostics, privacy-safe logs
 * and the optional bounded AI Gateway. Kept free of legacy cloud/harness dependencies.
 */
object SensitiveDataSanitizer {

    private val CONTROL_CHAR_REGEX = Regex("[\\u0000-\\u001F\\u007F]")
    private val SECRET_PATTERNS = listOf(
        Regex("AIza[0-9A-Za-z_\\-]{20,}"),
        Regex("sk-[A-Za-z0-9_\\-]{16,}"),
        Regex("gh[pousr]_[A-Za-z0-9_]{20,}"),
        Regex("xox[baprs]-[A-Za-z0-9\\-]{10,}"),
        Regex("(?i)(bearer\\s+)[A-Za-z0-9._\\-]{12,}"),
        Regex("(?i)(x-goog-api-key|x-api-key|authorization)\\s*[:=]\\s*[^\\s,;\"'}]+"),
        Regex("\\\$pbkdf2v2\\\$[^\\s\"']+"),
        Regex("[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}")
    )

    fun redactSensitiveText(raw: String): String {
        var sanitized = raw
        SECRET_PATTERNS.forEachIndexed { idx, pattern ->
            sanitized = when (idx) {
                4 -> pattern.replace(sanitized) { "${it.groupValues[1]}[REDACTED]" }
                5 -> pattern.replace(sanitized) { "${it.groupValues[1]}: [REDACTED]" }
                else -> pattern.replace(sanitized, "[REDACTED]")
            }
        }
        return sanitized
    }

    fun isSafeGatewayBaseUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank() || trimmed.length > 2_048) return false
        if (CONTROL_CHAR_REGEX.containsMatchIn(trimmed) || trimmed.any { it.isWhitespace() }) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        if (!uri.userInfo.isNullOrBlank()) return false
        if (scheme == "https") {
            return !isPrivateOrMetadataHost(host)
        }
        if (scheme == "http") {
            return host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2" ||
                host == "::1" || host == "[::1]"
        }
        return false
    }

    private fun isPrivateIpv4Bytes(a: Int, b: Int, c: Int, d: Int): Boolean {
        if (a !in 0..255 || b !in 0..255 || c !in 0..255 || d !in 0..255) return true
        if (a == 0 || a == 10 || a == 127) return true
        if (a == 169 && b == 254) return true
        if (a == 192 && b == 168) return true
        if (a == 172 && b in 16..31) return true
        if (a == 100 && b in 64..127) return true
        if (a == 192 && b == 0 && (c == 0 || c == 2)) return true
        if (a == 192 && b == 88 && c == 99) return true
        if (a == 198 && (b == 18 || b == 19)) return true
        if (a == 198 && b == 51 && c == 100) return true
        if (a == 203 && b == 0 && c == 113) return true
        if (a >= 224) return true
        return false
    }

    private fun isPrivateOrMetadataHost(rawHost: String): Boolean {
        val host = rawHost.trim().lowercase(Locale.ROOT).removePrefix("[").removeSuffix("]")
        if (host.isBlank()) return true
        if (host.endsWith('.') || host.contains('%')) return true
        if (
            host == "localhost" ||
            host.endsWith(".localhost") ||
            host.endsWith(".local") ||
            host.endsWith(".localdomain") ||
            host.endsWith(".home.arpa") ||
            host.endsWith(".internal") ||
            host == "metadata" ||
            host == "metadata.google.internal" ||
            host == "0.0.0.0" ||
            host == "::" ||
            host == "::1"
        ) {
            return true
        }
        if (host.contains(':')) {
            val addr = runCatching { InetAddress.getByName(host) }.getOrNull() ?: return true
            if (
                addr.isLoopbackAddress ||
                addr.isAnyLocalAddress ||
                addr.isLinkLocalAddress ||
                addr.isSiteLocalAddress ||
                addr.isMulticastAddress
            ) {
                return true
            }
            val bytes = addr.address
            if (bytes.size == 4) {
                return isPrivateIpv4Bytes(
                    bytes[0].toInt() and 0xFF,
                    bytes[1].toInt() and 0xFF,
                    bytes[2].toInt() and 0xFF,
                    bytes[3].toInt() and 0xFF
                )
            }
            if (bytes.size == 16) {
                fun octet(index: Int): Int = bytes[index].toInt() and 0xFF
                val b0 = octet(0)
                val b1 = octet(1)
                if ((b0 and 0xFE) == 0xFC) return true
                if (b0 == 0xFE && (b1 and 0xC0) == 0x80) return true
                if (b0 == 0xFE && (b1 and 0xC0) == 0xC0) return true
                if (b0 == 0x00 && b1 == 0x64 && octet(2) == 0xFF && octet(3) == 0x9B) {
                    val isWellKnownNat64 = (4 until 12).all { octet(it) == 0 }
                    val isLocalNat64 = octet(4) == 0x00 && octet(5) == 0x01
                    if (isWellKnownNat64 || isLocalNat64) return true
                }
                if (b0 == 0x01 && b1 == 0x00 && (2 until 8).all { octet(it) == 0 }) return true
                if (b0 == 0x20 && b1 == 0x01 && octet(2) == 0x00 && octet(3) == 0x00) return true
                if (b0 == 0x20 && b1 == 0x01 && octet(2) == 0x00 && octet(3) == 0x02 && octet(4) == 0x00 && octet(5) == 0x00) return true
                if (b0 == 0x20 && b1 == 0x01 && octet(2) == 0x0D && octet(3) == 0xB8) return true
                if (b0 == 0x20 && b1 == 0x02) return true
                val first10Zero = (0 until 10).all { octet(it) == 0 }
                val isCompat = first10Zero && octet(10) == 0 && octet(11) == 0
                val isMapped = first10Zero && octet(10) == 0xFF && octet(11) == 0xFF
                if (isCompat || isMapped) {
                    return isPrivateIpv4Bytes(octet(12), octet(13), octet(14), octet(15))
                }
            }
            return false
        }
        val parts = host.split('.')
        val numericPartRegex = Regex("^(0[xX][0-9a-fA-F]+|[0-9]+)$")
        if (parts.isNotEmpty() && parts.all { numericPartRegex.matches(it) }) {
            if (parts.size != 4) return true
            if (parts.any { it.startsWith("0x", ignoreCase = true) || (it.length > 1 && it.startsWith("0")) }) {
                return true
            }
            val a = parts[0].toIntOrNull() ?: return true
            val b = parts[1].toIntOrNull() ?: return true
            val c = parts[2].toIntOrNull() ?: return true
            val d = parts[3].toIntOrNull() ?: return true
            return isPrivateIpv4Bytes(a, b, c, d)
        }
        if (!host.contains('.')) return true
        return false
    }
}

/**
 * Standalone bounded JSON helpers (safe nesting-depth guard + lenient codec).
 */
object SafeJsonSupport {
    const val MAX_JSON_NESTING_DEPTH = 24

    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    fun isValidYmdDate(raw: String): Boolean = try {
        LocalDate.parse(raw, DateTimeFormatter.ISO_LOCAL_DATE)
        true
    } catch (_: Exception) {
        false
    }

    fun zonedDateTimeToEpochMs(date: String, time: String, zoneId: String): Long = try {
        LocalDateTime.parse("$date $time", DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
            .atZone(ZoneId.of(zoneId))
            .toInstant()
            .toEpochMilli()
    } catch (_: Exception) {
        0L
    }

    /**
     * Checks JSON nesting depth without invoking recursive parsers so depth-bombs
     * fail fast without risking StackOverflowError.
     */
    fun exceedsJsonNestingDepth(rawJson: String, maxDepth: Int = MAX_JSON_NESTING_DEPTH): Boolean {
        var depth = 0
        var inString = false
        var escaped = false
        for (c in rawJson) {
            if (escaped) {
                escaped = false
                continue
            }
            if (c == '\\' && inString) {
                escaped = true
                continue
            }
            if (c == '"') {
                inString = !inString
                continue
            }
            if (!inString) {
                if (c == '{' || c == '[') {
                    depth++
                    if (depth > maxDepth) return true
                } else if (c == '}' || c == ']') {
                    if (depth > 0) depth--
                }
            }
        }
        return false
    }
}
