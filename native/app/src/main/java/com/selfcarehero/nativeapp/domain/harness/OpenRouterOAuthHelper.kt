package com.selfcarehero.nativeapp.domain.harness

import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.DirectAiTransportClient
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Compliant OAuth 2.0 PKCE client for OpenRouter (`https://openrouter.ai/auth` ->
 * `POST https://openrouter.ai/api/v1/auth/keys`) plus an honest policy catalog
 * covering every major AI provider's third-party OAuth rules so users never risk
 * account suspension by scraping consumer CLI/web tokens.
 */

enum class OAuthSupportStatus(val label: String) {
    SUPPORTED_PKCE("1-Tap OAuth PKCE"),
    SUPPORTED_BRIDGE("Local / CLI Bridge"),
    SUPPORTED_SHARE("Zero-API Share"),
    SUPPORTED_BYOK("API Key (BYOK)"),
    TOS_RESTRICTED("ToS Restricted")
}

@Serializable
data class OAuthProviderPolicy(
    val id: String,
    val providerName: String,
    val status: String, // OAuthSupportStatus.name
    val badge: String,
    val summary: String,
    val recommendedWorkaround: String,
    val hasFreeTier: Boolean = false
)

@Serializable
data class ByokProviderPreset(
    val id: String,
    val label: String,
    val baseUrl: String,
    val defaultModel: String,
    val freeModelHint: String,
    val docsUrl: String,
    val isOpenAiCompatible: Boolean = true
)

data class PkceSession(
    val codeVerifier: String,
    val codeChallenge: String,
    val callbackUrl: String,
    val authorizationUrl: String
)

data class OpenRouterOAuthExchangeResult(
    val apiKey: String,
    val userId: String? = null
)

object OpenRouterOAuthHelper {
    const val CALLBACK_SCHEME = "cairn"
    const val CALLBACK_HOST = "auth"
    const val CALLBACK_PATH = "/callback"
    const val DEFAULT_CALLBACK_URL = "$CALLBACK_SCHEME://$CALLBACK_HOST$CALLBACK_PATH"
    const val AUTH_ENDPOINT = "https://openrouter.ai/auth"
    const val TOKEN_EXCHANGE_ENDPOINT = "https://openrouter.ai/api/v1/auth/keys"
    const val MAX_CODE_LENGTH = 512
    const val MAX_VERIFIER_LENGTH = 256

    private val SAFE_OAUTH_CODE_REGEX = Regex("^[A-Za-z0-9._~\\-]{8,512}$")

    val OPENROUTER_RECOMMENDED_MODELS: List<Pair<String, String>> = listOf(
        "meta-llama/llama-3.3-70b-instruct:free" to "Llama 3.3 70B (Free · Strong Tool Calls)",
        "qwen/qwen-2.5-72b-instruct:free" to "Qwen 2.5 72B (Free · Multilingual)",
        "deepseek/deepseek-chat-v3-0324:free" to "DeepSeek V3 (Free · Deep Reasoning)",
        "mistralai/mistral-small-3.1-24b-instruct:free" to "Mistral Small 3.1 (Free · Fast)",
        "google/gemini-2.0-flash-exp:free" to "Gemini 2.0 Flash (Free · Experimental)",
        "anthropic/claude-3.7-sonnet" to "Claude 3.7 Sonnet (Paid Credits)",
        "openai/gpt-4o-mini" to "GPT-4o Mini (Low Cost Credits)"
    )

    val BYOK_PRESETS: List<ByokProviderPreset> = listOf(
        ByokProviderPreset(
            id = "openrouter",
            label = "OpenRouter",
            baseUrl = "https://openrouter.ai/api",
            defaultModel = "meta-llama/llama-3.3-70b-instruct:free",
            freeModelHint = "Supports 1-tap OAuth PKCE & 75+ free/paid models",
            docsUrl = "https://openrouter.ai/keys"
        ),
        ByokProviderPreset(
            id = "groq",
            label = "Groq (Free Tier)",
            baseUrl = "https://api.groq.com/openai",
            defaultModel = "llama-3.3-70b-versatile",
            freeModelHint = "Generous free tier, ultra-fast tool calling",
            docsUrl = "https://console.groq.com/keys"
        ),
        ByokProviderPreset(
            id = "deepseek",
            label = "DeepSeek",
            baseUrl = "https://api.deepseek.com",
            defaultModel = "deepseek-chat",
            freeModelHint = "Very low token cost, strong planning",
            docsUrl = "https://platform.deepseek.com/api_keys"
        ),
        ByokProviderPreset(
            id = "mistral",
            label = "Mistral AI",
            baseUrl = "https://api.mistral.ai",
            defaultModel = "mistral-small-latest",
            freeModelHint = "Free Experiment tier available",
            docsUrl = "https://console.mistral.ai/api-keys"
        ),
        ByokProviderPreset(
            id = "together",
            label = "Together AI",
            baseUrl = "https://api.together.xyz",
            defaultModel = "meta-llama/Llama-3.3-70B-Instruct-Turbo",
            freeModelHint = "Open-source models at fast throughput",
            docsUrl = "https://api.together.xyz/settings/api-keys"
        ),
        ByokProviderPreset(
            id = "fireworks",
            label = "Fireworks AI",
            baseUrl = "https://api.fireworks.ai/inference",
            defaultModel = "accounts/fireworks/models/llama-v3p3-70b-instruct",
            freeModelHint = "Strong function calling on open weights",
            docsUrl = "https://fireworks.ai/account/api-keys"
        ),
        ByokProviderPreset(
            id = "xai",
            label = "xAI Grok",
            baseUrl = "https://api.x.ai",
            defaultModel = "grok-2-latest",
            freeModelHint = "OpenAI-compatible endpoint",
            docsUrl = "https://console.x.ai"
        )
    )

    val PROVIDER_OAUTH_POLICY_MATRIX: List<OAuthProviderPolicy> = listOf(
        OAuthProviderPolicy(
            id = "openrouter_pkce",
            providerName = "OpenRouter",
            status = OAuthSupportStatus.SUPPORTED_PKCE.name,
            badge = "1-Tap OAuth PKCE",
            summary = "Officially supports public-client OAuth 2.0 PKCE (S256) via Android browser redirect — issues a user-controlled scoped key stored in Cairn's Keystore-encrypted vault.",
            recommendedWorkaround = "Tap 'Sign in with OpenRouter' — unlocks free :free models and 75+ paid models with zero manual key copying.",
            hasFreeTier = true
        ),
        OAuthProviderPolicy(
            id = "opencode_goose_bridge",
            providerName = "OpenCode / Goose / OpenHands",
            status = OAuthSupportStatus.SUPPORTED_BRIDGE.name,
            badge = "CLI Client Bridge",
            summary = "Connect Cairn directly to your own open-source agent server running locally (adb reverse) or over Tailscale Serve HTTPS.",
            recommendedWorkaround = "Run `opencode serve --port 4096` on your computer and connect in the Open Harness section — full CLI & multi-agent tool loop.",
            hasFreeTier = true
        ),
        OAuthProviderPolicy(
            id = "zero_api_share",
            providerName = "ChatGPT / Claude / Gemini Apps",
            status = OAuthSupportStatus.SUPPORTED_SHARE.name,
            badge = "Zero-API Share",
            summary = "Use the consumer AI apps you already signed into via Android's native Share Sheet — paste replies back to trigger verified MCP tool calls.",
            recommendedWorkaround = "100% ToS-compliant, zero keys, zero suspension risk.",
            hasFreeTier = true
        ),
        OAuthProviderPolicy(
            id = "byok_keys",
            providerName = "Gemini AI Studio / Groq / Mistral / OpenAI / Anthropic",
            status = OAuthSupportStatus.SUPPORTED_BYOK.name,
            badge = "Official BYOK Key",
            summary = "Standard developer API keys stored encrypted on-device. Gemini AI Studio, Groq, OpenRouter (:free), and Mistral all offer free tiers.",
            recommendedWorkaround = "Paste a free or paid key in BYOK Vault; Cairn sends headers directly to the provider with no middleman server.",
            hasFreeTier = true
        ),
        OAuthProviderPolicy(
            id = "anthropic_consumer_oauth",
            providerName = "Anthropic Claude Subscription OAuth",
            status = OAuthSupportStatus.TOS_RESTRICTED.name,
            badge = "Restricted by ToS",
            summary = "Anthropic blocks extracting Claude Free/Pro/Max/Claude Code OAuth tokens for third-party agent harnesses and may revoke tokens or accounts.",
            recommendedWorkaround = "Use OpenRouter OAuth, an official Anthropic API key, or the Zero-API Share Round-Trip.",
            hasFreeTier = false
        ),
        OAuthProviderPolicy(
            id = "gemini_cli_oauth",
            providerName = "Google Gemini CLI / Code Assist OAuth",
            status = OAuthSupportStatus.TOS_RESTRICTED.name,
            badge = "Restricted by ToS",
            summary = "Google prohibits piggybacking Gemini CLI consumer OAuth credentials inside unauthorized third-party software (triggers automated service disables).",
            recommendedWorkaround = "Use a free Google AI Studio API key (`x-goog-api-key`) or OpenRouter OAuth.",
            hasFreeTier = false
        )
    )

    fun generateCodeVerifier(secureRandom: SecureRandom = SecureRandom()): String {
        val bytes = ByteArray(32)
        secureRandom.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun generateCodeChallenge(codeVerifier: String): String {
        val clean = codeVerifier.trim()
        require(clean.length in 16..MAX_VERIFIER_LENGTH) { "Invalid PKCE code_verifier length." }
        val digest = MessageDigest.getInstance("SHA-256").digest(clean.toByteArray(StandardCharsets.US_ASCII))
        return Base64.getUrlEncoder().withoutPadding().encodeToString(digest)
    }

    fun createPkceSession(
        callbackUrl: String = DEFAULT_CALLBACK_URL,
        secureRandom: SecureRandom = SecureRandom()
    ): PkceSession {
        val verifier = generateCodeVerifier(secureRandom)
        val challenge = generateCodeChallenge(verifier)
        val authUrl = buildAuthorizationUrl(callbackUrl = callbackUrl, codeChallenge = challenge)
        return PkceSession(
            codeVerifier = verifier,
            codeChallenge = challenge,
            callbackUrl = callbackUrl,
            authorizationUrl = authUrl
        )
    }

    fun buildAuthorizationUrl(
        callbackUrl: String = DEFAULT_CALLBACK_URL,
        codeChallenge: String
    ): String {
        val encodedCb = URLEncoder.encode(callbackUrl, StandardCharsets.UTF_8.name())
        val encodedCh = URLEncoder.encode(codeChallenge, StandardCharsets.UTF_8.name())
        return "$AUTH_ENDPOINT?callback_url=$encodedCb&code_challenge=$encodedCh&code_challenge_method=S256"
    }

    /**
     * Strictly validates and extracts an OAuth authorization code from `cairn://auth/callback?code=...`.
     * Rejects unexpected schemes, hosts, paths, userInfo, explicit ports, oversized tokens,
     * control characters, encoded/case-variant key names, malformed percent-encoding,
     * and duplicate `code` or `state` query parameters.
     */
    fun parseCallbackCode(rawUri: String?): String? {
        val clean = rawUri?.trim()?.takeIf { it.isNotEmpty() && it.length <= 2048 } ?: return null
        if (clean.any { it <= '\u001F' || it == '\u007F' }) return null
        val uri = runCatching { URI(clean) }.getOrNull() ?: return null
        if (uri.rawUserInfo != null || uri.port != -1) return null
        if (!CALLBACK_SCHEME.equals(uri.scheme, ignoreCase = true)) return null
        if (!CALLBACK_HOST.equals(uri.host, ignoreCase = true)) return null
        val path = uri.path.orEmpty()
        if (path != CALLBACK_PATH && path != "$CALLBACK_PATH/") return null
        val query = uri.rawQuery.orEmpty()
        if (query.isEmpty()) return null
        val codes = mutableListOf<String>()
        val states = mutableListOf<String>()
        for (pair in query.split('&')) {
            if (pair.isEmpty()) continue
            val idx = pair.indexOf('=')
            val rawKey = if (idx < 0) pair else pair.substring(0, idx)
            val rawVal = if (idx < 0) "" else pair.substring(idx + 1)
            val decodedKey = runCatching {
                java.net.URLDecoder.decode(rawKey, StandardCharsets.UTF_8.name())
            }.getOrNull() ?: return null
            if (decodedKey.any { it <= '\u001F' || it == '\u007F' }) return null
            when {
                decodedKey.equals("code", ignoreCase = true) -> {
                    if (rawKey != "code" || idx <= 0) return null
                    val decodedVal = runCatching {
                        java.net.URLDecoder.decode(rawVal, StandardCharsets.UTF_8.name())
                    }.getOrNull() ?: return null
                    if (decodedVal.any { it <= '\u001F' || it == '\u007F' || it.isWhitespace() }) return null
                    codes.add(decodedVal)
                }
                decodedKey.equals("state", ignoreCase = true) -> {
                    if (rawKey != "state" || idx <= 0) return null
                    val decodedVal = runCatching {
                        java.net.URLDecoder.decode(rawVal, StandardCharsets.UTF_8.name())
                    }.getOrNull() ?: return null
                    if (decodedVal.any { it <= '\u001F' || it == '\u007F' }) return null
                    states.add(decodedVal)
                }
            }
        }
        if (codes.size != 1 || states.size > 1) return null
        val codeParam = codes[0]
        if (codeParam.length > MAX_CODE_LENGTH || !SAFE_OAUTH_CODE_REGEX.matches(codeParam)) return null
        return codeParam
    }

    /**
     * Exchanges the authorization code + PKCE verifier at OpenRouter's public key-exchange endpoint.
     */
    fun exchangeCodeForApiKey(
        authCode: String,
        codeVerifier: String,
        cancelFlag: AtomicBoolean = AtomicBoolean(false),
        httpExecutor: ((url: String, headers: Map<String, String>, body: String, cancelFlag: AtomicBoolean) -> Result<String>)? = null
    ): Result<OpenRouterOAuthExchangeResult> {
        if (cancelFlag.get()) return Result.failure(IllegalStateException("OAuth exchange cancelled."))
        val cleanCode = authCode.trim()
        val cleanVerifier = codeVerifier.trim()
        if (!SAFE_OAUTH_CODE_REGEX.matches(cleanCode)) {
            return Result.failure(IllegalArgumentException("Invalid OAuth authorization code format."))
        }
        if (cleanVerifier.length !in 16..MAX_VERIFIER_LENGTH) {
            return Result.failure(IllegalArgumentException("Missing or expired PKCE verifier — restart sign-in."))
        }
        val headers = mapOf(
            "Content-Type" to "application/json; charset=utf-8",
            "Accept" to "application/json"
        )
        val body = CloudAiHubEngine.hubJson.encodeToString(
            JsonObject.serializer(),
            buildJsonObject {
                put("code", cleanCode)
                put("code_verifier", cleanVerifier)
                put("code_challenge_method", "S256")
            }
        )
        val executor = httpExecutor ?: ::executeTlsPostNoRedirect
        return executor(TOKEN_EXCHANGE_ENDPOINT, headers, body, cancelFlag).mapCatching { raw ->
            if (McpProtocolKernel.exceedsJsonNestingDepth(raw)) {
                throw IllegalStateException("OAuth response exceeded safe nesting depth.")
            }
            val root = CloudAiHubEngine.hubJson.parseToJsonElement(raw) as? JsonObject
                ?: throw IllegalStateException("OAuth response was not valid JSON.")
            val key = (root["key"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            if (key.length < 10) {
                val err = (root["message"] as? JsonPrimitive)?.contentOrNull ?: "No API key returned by OpenRouter."
                throw IllegalStateException(CloudAiHubEngine.redactSensitiveText(err).take(180))
            }
            val userId = (root["user_id"] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            OpenRouterOAuthExchangeResult(apiKey = key, userId = userId)
        }
    }

    private fun executeTlsPostNoRedirect(
        urlStr: String,
        headers: Map<String, String>,
        bodyJson: String,
        cancelFlag: AtomicBoolean
    ): Result<String> = runCatching {
        if (cancelFlag.get()) throw IllegalStateException("OAuth exchange cancelled.")
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            requestMethod = "POST"
            connectTimeout = 12_000
            readTimeout = 20_000
            doOutput = true
            doInput = true
            DirectAiTransportClient.validateHeaderMap(headers)
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        try {
            conn.outputStream.use { os ->
                os.write(bodyJson.toByteArray(StandardCharsets.UTF_8))
                os.flush()
            }
            val code = conn.responseCode
            if (code in 300..399) {
                throw SecurityException("OAuth redirects are blocked for security (HTTP $code).")
            }
            val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val responseText = DirectAiTransportClient.readStreamBounded(stream, DirectAiTransportClient.MAX_HTTP_RESPONSE_BYTES)
            if (code !in 200..299) {
                throw IllegalStateException(DirectAiTransportClient.extractErrorDetail(code, responseText))
            }
            responseText
        } finally {
            conn.disconnect()
        }
    }
}
