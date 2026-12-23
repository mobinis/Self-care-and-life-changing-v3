package com.selfcarehero.nativeapp.domain

import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URI
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.Locale

sealed class SsrfUrlCheckResult {
    data class Allowed(val canonicalUrl: String) : SsrfUrlCheckResult()
    data class Blocked(val reason: String) : SsrfUrlCheckResult()
}

sealed class UrlMetadataFetchResult {
    data class Success(
        val title: String? = null,
        val description: String? = null,
        val author: String? = null,
        val publisher: String? = null,
        val publishedDate: String? = null,
        val canonicalUrl: String? = null
    ) : UrlMetadataFetchResult()

    data class Failure(val error: String) : UrlMetadataFetchResult()
}

/**
 * Bounded opt-in URL metadata lookup + SSRF guard for Native Android.
 *
 * Security invariants:
 * - Blocks unsafe schemes, credentials, localhost, .local/.internal/.arpa, loopback, RFC1918,
 *   link-local (169.254/16, fe80::), CGNAT (100.64/10), and unique-local IPv6 (fc00::/7).
 * - Checks BOTH literal URL host AND resolved DNS InetAddress before every HTTP hop.
 * - Uses manual redirects (instanceFollowRedirects = false) capped at 3 hops with per-hop SSRF validation.
 * - Strictly reads <= 256 KB from allowlisted text/html/json responses; zero JS/HTML execution.
 */
object CuratedNetworkSafety {

    private const val CONNECT_TIMEOUT_MS = 5_000
    private const val READ_TIMEOUT_MS = 5_000
    private const val MAX_HTML_BYTES = 256 * 1024
    private const val MAX_REDIRECTS = 3

    private val IPV4_REGEX = Regex("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$")
    private val IPV4_MAPPED_REGEX = Regex("^::ffff:(\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3})$")
    private val TITLE_REGEX = Regex("<title[^>]*>([\\s\\S]{1,400}?)</title>", RegexOption.IGNORE_CASE)
    private val CANONICAL_LINK_REGEX = Regex(
        "<link[^>]*rel=[\"']canonical[\"'][^>]*href=[\"']([^\"']{1,1000})[\"']",
        RegexOption.IGNORE_CASE
    )
    private val WHITESPACE_REGEX = Regex("\\s+")

    fun checkSsrfSafeHttpUrl(rawUrl: String): SsrfUrlCheckResult {
        val canonical = CuratedResourceEngine.normalizeCanonicalUrl(rawUrl)
            ?: return SsrfUrlCheckResult.Blocked(
                "URL must use http:// or https:// without credentials, whitespace, or control characters."
            )

        val host = runCatching {
            URI(canonical).host?.lowercase(Locale.ROOT)?.trim('[', ']').orEmpty()
        }.getOrDefault("")
        if (host.isEmpty()) {
            return SsrfUrlCheckResult.Blocked("Malformed URL host.")
        }

        if (
            host == "localhost" ||
            host.endsWith(".localhost") ||
            host.endsWith(".local") ||
            host.endsWith(".internal") ||
            host.endsWith(".arpa")
        ) {
            return SsrfUrlCheckResult.Blocked("Blocked local or internal host \"$host\" for SSRF protection.")
        }

        val mappedIpv4 = IPV4_MAPPED_REGEX.find(host)?.groupValues?.getOrNull(1)
        val ipv4Target = mappedIpv4 ?: host
        val ipv4Match = IPV4_REGEX.matchEntire(ipv4Target)
        if (ipv4Match != null) {
            val octets = ipv4Match.groupValues.drop(1).mapNotNull { it.toIntOrNull() }
            if (octets.size != 4 || octets.any { it !in 0..255 }) {
                return SsrfUrlCheckResult.Blocked("Invalid IPv4 address.")
            }
            val a = octets[0]
            val b = octets[1]
            val isPrivate = a == 0 ||
                a == 10 ||
                a == 127 ||
                (a == 169 && b == 254) ||
                (a == 172 && b in 16..31) ||
                (a == 192 && b == 168) ||
                (a == 100 && b in 64..127)
            if (isPrivate) {
                return SsrfUrlCheckResult.Blocked(
                    "Blocked private, loopback, or link-local IP \"$host\" for SSRF protection."
                )
            }
        } else if (
            host == "::1" ||
            host == "::" ||
            host == "0:0:0:0:0:0:0:1" ||
            host.startsWith("fe80:") ||
            host.startsWith("fc") ||
            host.startsWith("fd")
        ) {
            return SsrfUrlCheckResult.Blocked(
                "Blocked loopback or private IPv6 host \"$host\" for SSRF protection."
            )
        }

        return SsrfUrlCheckResult.Allowed(canonical)
    }

    internal fun isInetAddressPublicSafe(addr: InetAddress): Boolean {
        if (addr.isAnyLocalAddress || addr.isLoopbackAddress || addr.isLinkLocalAddress ||
            addr.isSiteLocalAddress || addr.isMulticastAddress
        ) {
            return false
        }
        val bytes = addr.address
        if (bytes.size == 4) {
            val a = bytes[0].toInt() and 0xFF
            val b = bytes[1].toInt() and 0xFF
            if (a == 0 || a == 10 || a == 127 || (a == 169 && b == 254) ||
                (a == 172 && b in 16..31) || (a == 192 && b == 168) || (a == 100 && b in 64..127)
            ) {
                return false
            }
        } else if (bytes.size == 16) {
            val first = bytes[0].toInt() and 0xFF
            // Unique local fc00::/7
            if ((first and 0xFE) == 0xFC) return false
        }
        return true
    }

    fun fetchSafeMetadata(rawUrl: String): UrlMetadataFetchResult {
        var currentUrl = rawUrl
        var hops = 0

        while (hops <= MAX_REDIRECTS) {
            val ssrf = checkSsrfSafeHttpUrl(currentUrl)
            if (ssrf is SsrfUrlCheckResult.Blocked) {
                return UrlMetadataFetchResult.Failure(ssrf.reason)
            }
            val safeUrl = (ssrf as SsrfUrlCheckResult.Allowed).canonicalUrl
            val host = runCatching { URI(safeUrl).host }.getOrNull()
                ?: return UrlMetadataFetchResult.Failure("Malformed URL host.")

            val resolvedAddrs = runCatching { InetAddress.getAllByName(host) }.getOrNull()
            if (resolvedAddrs == null || resolvedAddrs.isEmpty()) {
                return UrlMetadataFetchResult.Failure(
                    "Offline or DNS resolution failed; kept raw URL and user-supplied title."
                )
            }
            if (resolvedAddrs.any { !isInetAddressPublicSafe(it) }) {
                return UrlMetadataFetchResult.Failure(
                    "Blocked resolved private or loopback address for \"$host\" (SSRF protection)."
                )
            }

            var conn: HttpURLConnection? = null
            try {
                conn = (URL(safeUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("Accept", "text/html,application/xhtml+xml,text/plain,application/json")
                    setRequestProperty("User-Agent", "CairnAndroid/1.0 (+local-metadata-preview)")
                }
                val code = conn.responseCode
                if (code in listOf(301, 302, 303, 307, 308)) {
                    val location = conn.getHeaderField("Location")
                        ?: return UrlMetadataFetchResult.Failure("Redirect response missing Location header.")
                    val resolvedRedirect = runCatching { URI(safeUrl).resolve(location).toString() }.getOrNull()
                        ?: return UrlMetadataFetchResult.Failure("Invalid redirect target URL.")
                    currentUrl = resolvedRedirect
                    hops++
                    continue
                }
                if (code !in 200..299) {
                    return UrlMetadataFetchResult.Failure(
                        "Remote server returned HTTP $code. Kept local URL and user title."
                    )
                }
                val ctype = (conn.contentType ?: "").lowercase(Locale.ROOT)
                if (ctype.isNotEmpty() &&
                    !ctype.contains("text/html") &&
                    !ctype.contains("application/xhtml+xml") &&
                    !ctype.contains("text/plain") &&
                    !ctype.contains("application/json")
                ) {
                    return UrlMetadataFetchResult.Failure(
                        "Unsupported response content type ($ctype); skipped body read."
                    )
                }

                val html = conn.inputStream.use { input ->
                    val buf = ByteArray(8192)
                    val out = java.io.ByteArrayOutputStream()
                    var total = 0
                    while (total < MAX_HTML_BYTES) {
                        val read = input.read(buf, 0, minOf(buf.size, MAX_HTML_BYTES - total))
                        if (read <= 0) break
                        out.write(buf, 0, read)
                        total += read
                    }
                    String(out.toByteArray(), StandardCharsets.UTF_8)
                }
                return parseHtmlMetadata(html, safeUrl)
            } catch (err: Exception) {
                return UrlMetadataFetchResult.Failure(
                    "Metadata lookup failed (${err.message ?: err::class.java.simpleName}). Kept raw URL and user-supplied title."
                )
            } finally {
                conn?.disconnect()
            }
        }
        return UrlMetadataFetchResult.Failure("Too many redirects (>$MAX_REDIRECTS); kept local URL.")
    }

    internal fun parseHtmlMetadata(html: String, baseSafeUrl: String): UrlMetadataFetchResult.Success {
        val rawTitle = TITLE_REGEX.find(html)?.groupValues?.getOrNull(1)?.replace(WHITESPACE_REGEX, " ")?.trim()
        fun extractMeta(attr: String, name: String): String? {
            val escaped = Regex.escape(name)
            val r1 = Regex(
                "<meta[^>]*$attr=[\"']$escaped[\"'][^>]*content=[\"']([^\"']{1,600})[\"']",
                RegexOption.IGNORE_CASE
            )
            r1.find(html)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
            val r2 = Regex(
                "<meta[^>]*content=[\"']([^\"']{1,600})[\"'][^>]*$attr=[\"']$escaped[\"']",
                RegexOption.IGNORE_CASE
            )
            return r2.find(html)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
        }

        val canonicalAttr = CANONICAL_LINK_REGEX.find(html)?.groupValues?.getOrNull(1)?.trim()
        val safeCanonical = canonicalAttr?.let { raw ->
            val resolved = runCatching { URI(baseSafeUrl).resolve(raw).toString() }.getOrNull() ?: raw
            when (val res = checkSsrfSafeHttpUrl(resolved)) {
                is SsrfUrlCheckResult.Allowed -> res.canonicalUrl
                is SsrfUrlCheckResult.Blocked -> null
            }
        }

        return UrlMetadataFetchResult.Success(
            title = extractMeta("property", "og:title") ?: rawTitle?.takeIf { it.isNotEmpty() },
            description = extractMeta("name", "description") ?: extractMeta("property", "og:description"),
            author = extractMeta("name", "author") ?: extractMeta("name", "citation_author"),
            publisher = extractMeta("property", "og:site_name") ?: extractMeta("name", "citation_publisher"),
            publishedDate = extractMeta("property", "article:published_time")
                ?: extractMeta("name", "citation_publication_date"),
            canonicalUrl = safeCanonical
        )
    }
}
