package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.LibraryResourceEngine
import com.selfcarehero.nativeapp.domain.AiGatewayTransport
import com.selfcarehero.nativeapp.domain.AiGatewayTransportRequest
import com.selfcarehero.nativeapp.domain.AiGatewayTransportResult
import com.selfcarehero.nativeapp.domain.SensitiveDataSanitizer
import com.selfcarehero.nativeapp.domain.LocalCrashReporter
import com.selfcarehero.nativeapp.domain.SafeExternalLinkPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets
import java.util.Locale

class SecurityHardeningRound2Test {

    @Test
    fun safeExternalLinkPolicyBlocksDangerousSchemesAndAllowsHttpHttps() {
        assertNotNull(SafeExternalLinkPolicy.normalizeSafeHttpUrl("https://example.com/path?q=1"))
        assertNotNull(SafeExternalLinkPolicy.normalizeSafeHttpUrl("http://example.org/guide"))
        assertNull(SafeExternalLinkPolicy.normalizeSafeHttpUrl("javascript:alert(1)"))
        assertNull(SafeExternalLinkPolicy.normalizeSafeHttpUrl("file:///etc/passwd"))
        assertNull(SafeExternalLinkPolicy.normalizeSafeHttpUrl("content://com.android.contacts/data"))
        assertNull(SafeExternalLinkPolicy.normalizeSafeHttpUrl("intent://scan/#Intent;scheme=zxing;end"))
        assertNull(SafeExternalLinkPolicy.normalizeSafeHttpUrl("https://user:pass@example.com/"))
        assertNull(SafeExternalLinkPolicy.normalizeSafeHttpUrl("https://example.com/\r\nX-Injected: 1"))
        assertNull(SafeExternalLinkPolicy.normalizeSafeHttpUrl("https://a"))
        assertNull(SafeExternalLinkPolicy.normalizeSafeHttpUrl("   "))
    }

    @Test
    fun libraryResourceUrlValidationRejectsUserInfoAndControlChars() {
        assertTrue(LibraryResourceEngine.validateHttpUrl("https://example.com/video").ok)
        assertFalse(LibraryResourceEngine.validateHttpUrl("javascript:void(0)").ok)
        assertFalse(LibraryResourceEngine.validateHttpUrl("https://admin:secret@example.com/").ok)
        assertFalse(LibraryResourceEngine.validateHttpUrl("https://example.com/\nfoo").ok)
    }

    @Test
    fun gatewayBaseUrlValidationWorksUnderTurkishLocale() {
        val prev = Locale.getDefault()
        try {
            Locale.setDefault(Locale("tr", "TR"))
            assertTrue(SensitiveDataSanitizer.isSafeGatewayBaseUrl("HTTPS://API.EXAMPLE.COM"))
            assertTrue(SensitiveDataSanitizer.isSafeGatewayBaseUrl("HTTPS://CHAT.EXAMPLE.COM"))
            assertFalse(SensitiveDataSanitizer.isSafeGatewayBaseUrl("https://169.254.169.254/latest/meta-data"))
            assertFalse(SensitiveDataSanitizer.isSafeGatewayBaseUrl("https://api.example.com/\r\nHost: evil"))
            assertFalse(SensitiveDataSanitizer.isSafeGatewayBaseUrl("https://api.example.com with spaces"))
            assertFalse(SensitiveDataSanitizer.isSafeGatewayBaseUrl("https://user:pw@api.example.com"))
        } finally {
            Locale.setDefault(prev)
        }
    }

    @Test
    fun gatewayTransportBlocksModelTraversalHeaderCrlfAndOversizedStreams() {
        val validUrl = AiGatewayTransport.buildGeminiUrl("https://generativelanguage.googleapis.com", "gemini-2.5-flash")
        assertTrue(validUrl.endsWith("/v1beta/models/gemini-2.5-flash:generateContent"))

        try {
            val result = AiGatewayTransport.dispatch(
                AiGatewayTransportRequest("google_gemini", "google_gemini", "https://generativelanguage.googleapis.com", "../admin", "key", "sys", "user", 5),
                java.util.concurrent.atomic.AtomicBoolean(false)
            )
            assertTrue(result is AiGatewayTransportResult.Failure)
        } catch (_: Exception) {
            fail("Gateway must classify unsafe model IDs without throwing")
        }

        try {
            AiGatewayTransport.validateHeaderMap(mapOf("X-Test" to "ok\r\nEvil: 1"))
            fail("Expected SecurityException for CRLF header value")
        } catch (_: SecurityException) {
            // Expected
        }

        try {
            AiGatewayTransport.validateHeaderMap(mapOf("X-Bad\nName" to "ok"))
            fail("Expected SecurityException for CRLF header name")
        } catch (_: SecurityException) {
            // Expected
        }

        val controlKeyRes = AiGatewayTransport.dispatch(
            AiGatewayTransportRequest("google_gemini", "google_gemini", "https://generativelanguage.googleapis.com", "gemini-2.5-flash", "AIzaSyFakeKey12345678901234567890\r\nEvil:1", "sys", "user", 5),
            java.util.concurrent.atomic.AtomicBoolean(false)
        )
        assertTrue(controlKeyRes is AiGatewayTransportResult.Failure)

        val smallBytes = "hello".toByteArray(StandardCharsets.UTF_8)
        assertEquals("hello", AiGatewayTransport.readStreamBounded(ByteArrayInputStream(smallBytes), maxBytes = 10))

        try {
            AiGatewayTransport.readStreamBounded(ByteArrayInputStream(ByteArray(32) { 65 }), maxBytes = 16)
            fail("Expected IllegalStateException for oversized response stream")
        } catch (_: IllegalStateException) {
            // Expected
        }
    }

    @Test
    fun secretRedactionScrubsKeysTokensEmailsAndCrashHeaders() {
        val fakeGoogleKey = "AIzaSy" + "1234567890abcdefghij123456789"
        val fakeOpenAiKey = "sk-" + "abcdefghijklmnopqrstuvwxyz123456"
        val fakeGhToken = "ghp_" + "123456789012345678901234567890"
        val raw = "Err $fakeGoogleKey / $fakeOpenAiKey / $fakeGhToken / Bearer secretToken123456 / user@example.com / \$pbkdf2v2\$210000\$salt\$hash"
        val redacted = SensitiveDataSanitizer.redactSensitiveText(raw)
        assertFalse(redacted.contains(fakeGoogleKey))
        assertFalse(redacted.contains(fakeOpenAiKey))
        assertFalse(redacted.contains(fakeGhToken))
        assertFalse(redacted.contains("secretToken123456"))
        assertFalse(redacted.contains("user@example.com"))
        assertFalse(redacted.contains("salt\$hash"))
        assertTrue(redacted.contains("[REDACTED]"))

        val header = LocalCrashReporter.sanitizeHeaderField("main\nINJECTED=1\r\n$fakeGoogleKey")
        assertFalse(header.contains('\n'))
        assertFalse(header.contains('\r'))
        assertFalse(header.contains(fakeGoogleKey))

        val httpErr = AiGatewayTransport.extractErrorDetail(
            401,
            """{"error":{"message":"Incorrect API key provided: $fakeOpenAiKey"}}"""
        )
        assertFalse(httpErr.contains(fakeOpenAiKey))
        assertTrue(httpErr.contains("[REDACTED]"))
    }
}
