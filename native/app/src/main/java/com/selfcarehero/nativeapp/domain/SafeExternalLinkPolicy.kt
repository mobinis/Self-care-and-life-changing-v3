package com.selfcarehero.nativeapp.domain

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URI
import java.util.Locale

object SafeExternalLinkPolicy {

    const val MAX_URL_LENGTH = 2_048

    private val CONTROL_CHAR_REGEX = Regex("[\\u0000-\\u001F\\u007F]")

    /**
     * Validates an external web URL before launching a browser/viewer Intent.
     * Allows only http/https schemes with a non-blank host, no userinfo (`user:pass@`),
     * and no control characters or CRLF sequences.
     */
    fun normalizeSafeHttpUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_URL_LENGTH) return null
        if (CONTROL_CHAR_REGEX.containsMatchIn(trimmed)) return null
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
        if (scheme != "https" && scheme != "http") return null
        if (!uri.userInfo.isNullOrBlank()) return null
        val host = uri.host?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (host.length < 2 || host.any { it.isWhitespace() }) return null
        return uri.toASCIIString()
    }

    /**
     * Safely opens a validated http/https URL using ACTION_VIEW.
     * Returns false when the URL is rejected or no handler exists on device.
     */
    fun openSafeHttpUrl(context: Context, rawUrl: String): Boolean {
        val safeUrl = normalizeSafeHttpUrl(rawUrl) ?: return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(intent)
        }.isSuccess
    }
}
