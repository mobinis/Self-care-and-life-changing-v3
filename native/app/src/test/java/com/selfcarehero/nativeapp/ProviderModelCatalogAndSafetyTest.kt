package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.DirectAiProviderKind
import com.selfcarehero.nativeapp.domain.MediaValidationPolicy
import com.selfcarehero.nativeapp.domain.MediaValidationResult
import com.selfcarehero.nativeapp.domain.harness.OpenRouterOAuthHelper
import com.selfcarehero.nativeapp.domain.harness.ProviderModelCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderModelCatalogAndSafetyTest {

    private val openRouterIds: Set<String> =
        OpenRouterOAuthHelper.OPENROUTER_RECOMMENDED_MODELS.map { it.first }.toSet()

    @Test
    fun openRouterModelsNeverLeakIntoNonOpenRouterProviders() {
        DirectAiProviderKind.entries
            .filter { it != DirectAiProviderKind.OPENROUTER }
            .forEach { kind ->
                val models = ProviderModelCatalog.modelsFor(kind)
                assertTrue("Expected at least one model for ${kind.id}", models.isNotEmpty())
                models.forEach { option ->
                    assertFalse(
                        "OpenRouter model ${option.id} leaked into ${kind.id}",
                        option.id in openRouterIds
                    )
                    assertFalse(
                        "Free OpenRouter suffix leaked into ${kind.id}: ${option.id}",
                        option.id.endsWith(":free", ignoreCase = true)
                    )
                }
            }
    }

    @Test
    fun openAiCompatiblePresetsReturnStrictlyPresetScopedModels() {
        OpenRouterOAuthHelper.BYOK_PRESETS
            .filter { it.id != "openrouter" }
            .forEach { preset ->
                val models = ProviderModelCatalog.modelsFor(
                    kind = DirectAiProviderKind.OPENAI_COMPATIBLE,
                    baseUrl = preset.baseUrl
                )
                assertTrue("Expected models for preset ${preset.id}", models.isNotEmpty())
                models.forEach { option ->
                    assertFalse(
                        "OpenRouter model ${option.id} leaked into preset ${preset.id}",
                        option.id in openRouterIds
                    )
                }
                assertEquals(
                    "Default model for ${preset.id} must match preset definition",
                    preset.defaultModel,
                    ProviderModelCatalog.defaultModelFor(DirectAiProviderKind.OPENAI_COMPATIBLE, preset.baseUrl)
                )
            }

        // Passing OpenRouter URL into generic OPENAI_COMPATIBLE must never expose OpenRouter list
        val fallbackModels = ProviderModelCatalog.modelsFor(
            kind = DirectAiProviderKind.OPENAI_COMPATIBLE,
            baseUrl = "https://openrouter.ai/api"
        )
        assertTrue(fallbackModels.none { it.id in openRouterIds })
    }

    @Test
    fun googleGeminiCatalogPreservesRequiredFreeTierModels() {
        val ids = ProviderModelCatalog.modelsFor(DirectAiProviderKind.GOOGLE_GEMINI).map { it.id }
        assertTrue(ids.contains("gemini-2.5-flash"))
        assertTrue(ids.contains("gemini-2.5-flash-lite"))
        assertTrue(ids.contains("gemini-2.0-flash"))
        assertTrue(ids.contains("gemini-2.5-pro"))
    }

    @Test
    fun sanitizeModelClearsStaleOpenRouterAndCrossProviderSelections() {
        assertEquals(
            "gemini-2.5-flash",
            ProviderModelCatalog.sanitizeModelForProvider(
                modelId = "meta-llama/llama-3.3-70b-instruct:free",
                kind = DirectAiProviderKind.GOOGLE_GEMINI
            )
        )
        assertEquals(
            "opencode-default",
            ProviderModelCatalog.sanitizeModelForProvider(
                modelId = "deepseek/deepseek-chat-v3-0324:free",
                kind = DirectAiProviderKind.OPENCODE_SERVER
            )
        )
        assertEquals(
            "qwen3:8b",
            ProviderModelCatalog.sanitizeModelForProvider(
                modelId = "gemini-2.5-flash",
                kind = DirectAiProviderKind.LOCAL_OLLAMA
            )
        )
        assertEquals(
            "meta-llama/llama-3.3-70b-instruct:free",
            ProviderModelCatalog.sanitizeModelForProvider(
                modelId = "meta-llama/llama-3.3-70b-instruct:free",
                kind = DirectAiProviderKind.OPENROUTER
            )
        )
        // Custom user-entered model IDs remain supported for compatible endpoints
        assertEquals(
            "my-custom-finetune-v2",
            ProviderModelCatalog.sanitizeModelForProvider(
                modelId = "my-custom-finetune-v2",
                kind = DirectAiProviderKind.OPENAI_COMPATIBLE,
                baseUrl = "https://api.openai.com"
            )
        )
        // Offline planner always snaps to cairn-offline-v2
        assertEquals(
            "cairn-offline-v2",
            ProviderModelCatalog.sanitizeModelForProvider(
                modelId = "gpt-4o-mini",
                kind = DirectAiProviderKind.OFFLINE_PLANNER
            )
        )
    }

    @Test
    fun iconValidationRejectsEmptyOversizedUnsupportedAndCorruptDimensions() {
        assertTrue(MediaValidationPolicy.validateIconDescriptor("image/png", "ok.png", 0L) is MediaValidationResult.Invalid)
        assertTrue(
            MediaValidationPolicy.validateIconDescriptor(
                "image/png",
                "huge.png",
                MediaValidationPolicy.MAX_ICON_BYTES + 1L
            ) is MediaValidationResult.Invalid
        )
        assertTrue(MediaValidationPolicy.validateIconDescriptor("image/svg+xml", "bad.svg", 1024L) is MediaValidationResult.Invalid)
        assertTrue(MediaValidationPolicy.validateIconDescriptor("application/octet-stream", "app.exe", 1024L) is MediaValidationResult.Invalid)

        val png = MediaValidationPolicy.validateIconDescriptor("image/png", "avatar.png", 4096L)
        assertTrue(png is MediaValidationResult.Valid && png.resolvedExtension == "png")

        val jpeg = MediaValidationPolicy.validateIconDescriptor(null, "photo.jpeg", 4096L)
        assertTrue(jpeg is MediaValidationResult.Valid && jpeg.resolvedExtension == "jpg")

        assertNotNull(MediaValidationPolicy.validateIconDimensions(0, 0))
        assertNotNull(MediaValidationPolicy.validateIconDimensions(-1, 128))
        assertNotNull(MediaValidationPolicy.validateIconDimensions(8, 8))
        assertNotNull(MediaValidationPolicy.validateIconDimensions(8192, 512))
        assertNull(MediaValidationPolicy.validateIconDimensions(256, 256))
    }
}
