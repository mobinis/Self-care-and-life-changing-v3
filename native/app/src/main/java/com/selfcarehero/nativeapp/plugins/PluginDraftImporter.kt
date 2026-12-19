package com.selfcarehero.nativeapp.plugins

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

@Serializable
data class AiDraftFileEntry(
    val path: String,
    val content: String
)

@Serializable
data class AiDraftEnvelope(
    val draftFormat: Int,
    val contextVersion: String = "",
    val files: List<AiDraftFileEntry>
)

data class AiDraftValidationPreview(
    val valid: Boolean,
    val rawDraftJson: String,
    val contextVersion: String = "",
    val expectedContextVersion: String = "",
    val contextVersionWarning: String? = null,
    val pluginId: String = "",
    val displayName: String = "",
    val version: String = "",
    val layoutType: String = "",
    val isLocalUnsigned: Boolean = true,
    val provenanceLabel: String = "ai_draft_local_unsigned",
    val signatureLabel: String = "LOCAL_DRAFT_UNSIGNED_HUMAN_REVIEW_REQUIRED",
    val requestedCapabilities: List<String> = emptyList(),
    val targetSlots: List<String> = emptyList(),
    val storageNamespace: String = "",
    val storageQuotaBytes: Int = 0,
    val dataEffectSummary: String = "",
    val manifestSha256: String = "",
    val generatedSha256Sums: Map<String, String> = emptyMap(),
    val generatedPackageEntries: Map<String, ByteArray> = emptyMap(),
    val issues: List<PluginValidationIssue> = emptyList(),
    val validationReport: PluginValidationReport? = null,
    val copyableErrorText: String = ""
)

/**
 * S9.6 Import AI Draft validator & packager.
 *
 * Accepts a `.bloomdraft.json` payload (file or pasted JSON):
 * 1. Enforces strict JSON syntax, duplicate-key rejection, and text-files-only rules (no fonts/audio/binary).
 * 2. Strips any AI-supplied checksum files (checksums are NEVER trusted from an AI draft).
 * 3. Runs complete S2 / Native v1 path, size, schema, graph, SVG, and capability validation.
 * 4. Warns if the draft's `contextVersion` differs from or is older than the current host export.
 * 5. Only AFTER validation succeeds: stamps local/unsigned provenance, computes real SHA-256 digests,
 *    and re-verifies the finalized package bundle with strict integrity enabled.
 */
object PluginDraftImporter {
    private val allowedTextDraftExtensions: Set<String> = setOf("json", "md", "txt", "svg")
    private const val LOCAL_PROVENANCE = "ai_draft_local_unsigned"
    private const val LOCAL_SIGNATURE_STATUS = "LOCAL_DRAFT_UNSIGNED_HUMAN_REVIEW_REQUIRED"

    fun currentContextVersion(hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()): String =
        "${hostProfile.hostVersionName}/api-${hostProfile.pluginApiVersion}"

    fun validateDraftJson(
        rawDraftJson: String,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): AiDraftValidationPreview {
        val expectedContext = currentContextVersion(hostProfile)
        val issues = mutableListOf<PluginValidationIssue>()

        if (rawDraftJson.isBlank()) {
            issues += PluginValidationIssue(
                "error",
                "EMPTY_DRAFT",
                "AI draft JSON is empty. Paste a .bloomdraft.json payload or choose a file."
            )
            return buildFailurePreview(rawDraftJson, "", expectedContext, null, issues)
        }

        val rawDraftBytes = rawDraftJson.toByteArray(Charsets.UTF_8)
        val maxTransportEnvelopeBytes = maxOf(hostProfile.quotas.maxPackageBytes, hostProfile.quotas.maxTier2PackageBytes) * 2
        if (rawDraftBytes.size > maxTransportEnvelopeBytes) {
            issues += PluginValidationIssue(
                "error",
                "QUOTA_EXCEEDED",
                "AI draft JSON (${rawDraftBytes.size} bytes) exceeds maximum allowed budget ($maxTransportEnvelopeBytes bytes)."
            )
            return buildFailurePreview(rawDraftJson, "", expectedContext, null, issues)
        }

        PluginJsonStrictScanner.findDuplicateKey(rawDraftJson)?.let { dupKey ->
            issues += PluginValidationIssue(
                "error",
                "DUPLICATE_JSON_KEY",
                "Duplicate JSON key '$dupKey' rejected in draft envelope."
            )
            return buildFailurePreview(rawDraftJson, "", expectedContext, null, issues)
        }

        val envelope = runCatching {
            PluginPlatformJson.json.decodeFromString<AiDraftEnvelope>(rawDraftJson)
        }.getOrElse { err ->
            issues += PluginValidationIssue(
                "error",
                "MALFORMED_DRAFT",
                "Malformed .bloomdraft.json envelope (expected draftFormat, contextVersion, files[]): ${err.message ?: "parse error"}"
            )
            return buildFailurePreview(rawDraftJson, "", expectedContext, null, issues)
        }

        val contextWarning = evaluateContextVersionWarning(envelope.contextVersion, expectedContext)
        if (contextWarning != null) {
            issues += PluginValidationIssue(
                severity = "warning",
                code = "OLDER_CONTEXT_VERSION",
                message = contextWarning
            )
        }

        if (envelope.draftFormat != 1) {
            issues += PluginValidationIssue(
                "error",
                "UNSUPPORTED_DRAFT_FORMAT",
                "Unsupported draftFormat=${envelope.draftFormat} (expected 1)."
            )
            return buildFailurePreview(rawDraftJson, envelope.contextVersion, expectedContext, contextWarning, issues)
        }

        if (envelope.files.isEmpty()) {
            issues += PluginValidationIssue(
                "error",
                "EMPTY_PACKAGE",
                "Draft files[] list is empty."
            )
            return buildFailurePreview(rawDraftJson, envelope.contextVersion, expectedContext, contextWarning, issues)
        }

        val peekedTier = runCatching {
            val rawManifest = envelope.files.firstOrNull {
                PluginCryptoAndPath.normalizeRelativePath(it.path) == "manifest.json"
            }?.content ?: return@runCatching 1
            val obj = Json.parseToJsonElement(rawManifest) as? JsonObject ?: return@runCatching 1
            (obj["tier"] as? JsonPrimitive)?.intOrNull ?: 1
        }.getOrDefault(1)
        val quotas = hostProfile.quotasForTier(if (peekedTier in hostProfile.supportedTiers) peekedTier else 1)

        if (envelope.files.size > quotas.maxFileCount) {
            issues += PluginValidationIssue(
                "error",
                "TOO_MANY_FILES",
                "Draft contains ${envelope.files.size} files (max ${quotas.maxFileCount} for Tier-$peekedTier)."
            )
            return buildFailurePreview(rawDraftJson, envelope.contextVersion, expectedContext, contextWarning, issues)
        }

        val preEntries = linkedMapOf<String, ByteArray>()
        val seenLowerPaths = hashSetOf<String>()
        var totalBytes = 0L

        for (file in envelope.files) {
            val normPath = PluginCryptoAndPath.normalizeRelativePath(file.path)
            if (normPath == null) {
                issues += PluginValidationIssue(
                    "error",
                    "PATH_TRAVERSAL",
                    "Unsafe, non-NFC Unicode, absolute, or hidden file path rejected: '${file.path}'."
                )
                continue
            }
            if (!seenLowerPaths.add(normPath.lowercase())) {
                issues += PluginValidationIssue(
                    "error",
                    "DUPLICATE_PATH",
                    "Duplicate or case-colliding draft file path rejected: '$normPath'."
                )
                continue
            }

            // AI never supplies trusted checksums — discard any checksum file before validation
            if (normPath.equals("checksums.sha256", ignoreCase = true) ||
                normPath.equals("SHA256SUMS.json", ignoreCase = true) ||
                normPath.endsWith(".sha256", ignoreCase = true)
            ) {
                issues += PluginValidationIssue(
                    "warning",
                    "AI_CHECKSUM_IGNORED",
                    "Ignored AI-supplied checksum file '$normPath'; Cairn computes real SHA-256 checksums only after validation passes."
                )
                continue
            }

            if (PluginCryptoAndPath.isForbiddenArtifactPath(normPath)) {
                issues += PluginValidationIssue(
                    "error",
                    "FORBIDDEN_ARTIFACT",
                    "Executable, script, or protected binary path rejected in draft: '$normPath'."
                )
                continue
            }

            val ext = normPath.substringAfterLast('.', "").lowercase()
            if (ext.isEmpty() || ext !in allowedTextDraftExtensions) {
                issues += PluginValidationIssue(
                    "error",
                    "TEXT_FILES_ONLY_DRAFT",
                    "File '$normPath' rejected: AI drafts support text files (.json, .md, .txt, .svg) only. Add fonts, audio, or binary assets later in the builder."
                )
                continue
            }

            val bytes = file.content.toByteArray(Charsets.UTF_8)
            if (PluginCryptoAndPath.hasBinaryMagicHeader(bytes)) {
                issues += PluginValidationIssue(
                    "error",
                    "FORBIDDEN_BINARY_HEADER",
                    "Binary/archive header rejected in text draft entry '$normPath'."
                )
                continue
            }
            if (normPath.startsWith("assets/") && bytes.size > quotas.maxAssetBytes) {
                issues += PluginValidationIssue(
                    "error",
                    "ASSET_TOO_LARGE",
                    "Asset '$normPath' (${bytes.size} bytes) exceeds maxAssetBytes (${quotas.maxAssetBytes})."
                )
                continue
            }
            totalBytes += bytes.size
            if (totalBytes > quotas.maxPackageBytes) {
                issues += PluginValidationIssue(
                    "error",
                    "PACKAGE_TOO_LARGE",
                    "Draft file content total (${totalBytes} bytes) exceeds Tier-$peekedTier maxPackageBytes (${quotas.maxPackageBytes})."
                )
                break
            }
            preEntries[normPath] = bytes
        }

        if (preEntries.isEmpty() && issues.none { it.severity == "error" }) {
            issues += PluginValidationIssue("error", "EMPTY_PACKAGE", "Draft contains zero valid plugin files.")
        }

        if (issues.any { it.severity == "error" }) {
            return buildFailurePreview(rawDraftJson, envelope.contextVersion, expectedContext, contextWarning, issues)
        }

        // Run full strict S2/v1 validation BEFORE generating checksums.
        val preReport = PluginPackageValidator.validateEntries(
            rawEntries = preEntries,
            hostProfile = hostProfile,
            skipIntegrityCheck = true
        )
        issues += preReport.issues

        val hasValidationErrors = issues.any { it.severity == "error" }
        if (hasValidationErrors || !preReport.valid || preReport.manifest == null || preReport.document == null) {
            return buildFailurePreview(
                rawDraftJson = rawDraftJson,
                contextVersion = envelope.contextVersion,
                expectedContext = expectedContext,
                contextWarning = contextWarning,
                issues = issues,
                partialReport = preReport
            )
        }

        // Validation succeeded -> stamp local & unsigned identity, compute real SHA-256 digests, and re-verify!
        val isS2 = S2PluginPackageNormalizer.isS2PackageLayout(preEntries)
        val finalizedEntries = finalizeValidatedDraftEntries(
            validatedEntries = preEntries,
            isS2 = isS2,
            normalizedManifest = preReport.manifest
        )

        val finalReport = PluginPackageValidator.validateEntries(
            rawEntries = finalizedEntries,
            hostProfile = hostProfile,
            skipIntegrityCheck = false
        )
        if (!finalReport.valid || finalReport.manifest == null) {
            val combinedIssues = issues + finalReport.issues
            return buildFailurePreview(
                rawDraftJson = rawDraftJson,
                contextVersion = envelope.contextVersion,
                expectedContext = expectedContext,
                contextWarning = contextWarning,
                issues = combinedIssues,
                partialReport = finalReport
            )
        }

        val finalManifest = finalReport.manifest
        val sumsMap = linkedMapOf<String, String>()
        finalizedEntries.toSortedMap().forEach { (rel, bytes) ->
            if (!rel.equals("checksums.sha256", ignoreCase = true) && !rel.equals(finalManifest.integrityFile, ignoreCase = true)) {
                sumsMap[rel] = PluginCryptoAndPath.sha256Hex(bytes)
            }
        }

        val combinedIssues = (issues + finalReport.issues)
            .distinctBy { "${it.severity}:${it.code}:${it.message}" }

        return AiDraftValidationPreview(
            valid = true,
            rawDraftJson = rawDraftJson,
            contextVersion = envelope.contextVersion.trim(),
            expectedContextVersion = expectedContext,
            contextVersionWarning = contextWarning,
            pluginId = finalManifest.pluginId,
            displayName = finalManifest.displayName,
            version = finalManifest.version,
            layoutType = if (isS2) "S2 Declarative Layout" else "Native v1 Layout",
            isLocalUnsigned = true,
            provenanceLabel = finalManifest.provenance,
            signatureLabel = finalManifest.signatureStatus,
            requestedCapabilities = finalManifest.requestedCapabilities,
            targetSlots = finalManifest.targetSlots,
            storageNamespace = finalManifest.storage.namespace.ifBlank { finalManifest.pluginId },
            storageQuotaBytes = finalManifest.storage.quotaBytes,
            dataEffectSummary = finalReport.dataEffectSummary,
            manifestSha256 = finalReport.manifestSha256,
            generatedSha256Sums = sumsMap,
            generatedPackageEntries = finalizedEntries,
            issues = combinedIssues,
            validationReport = finalReport.copy(isDevelopmentWarningRequired = true),
            copyableErrorText = ""
        )
    }

    private fun evaluateContextVersionWarning(rawContextVersion: String, expectedContext: String): String? {
        val trimmed = rawContextVersion.trim()
        if (trimmed.isBlank()) {
            return "Draft omits contextVersion (current host export is '$expectedContext'). Verify compatibility before staging."
        }
        if (trimmed != expectedContext) {
            return "Draft was written from older or different context '$trimmed' (current host export is '$expectedContext'). Review requested capabilities and manifest carefully."
        }
        return null
    }

    private fun finalizeValidatedDraftEntries(
        validatedEntries: Map<String, ByteArray>,
        isS2: Boolean,
        normalizedManifest: PluginManifest
    ): Map<String, ByteArray> {
        val result = validatedEntries.toMutableMap()

        // Always enforce local/unsigned provenance metadata on imported AI drafts
        val rawManifestText = PluginCryptoAndPath.decodeUtf8Strict(result["manifest.json"] ?: ByteArray(0)).orEmpty()
        val manifestObj = (runCatching { Json.parseToJsonElement(rawManifestText) as? JsonObject }.getOrNull())
            ?: JsonObject(emptyMap())
        val patchedManifest = buildJsonObject {
            manifestObj.forEach { (k, v) ->
                when (k) {
                    "provenance" -> {
                        if (isS2 && v is JsonObject) {
                            put(k, buildJsonObject {
                                v.forEach { (pk, pv) ->
                                    if (pk == "humanReviewed") put(pk, JsonPrimitive(false)) else put(pk, pv)
                                }
                                if (!v.containsKey("humanReviewed")) put("humanReviewed", JsonPrimitive(false))
                            })
                        } else {
                            put(k, JsonPrimitive(LOCAL_PROVENANCE))
                        }
                    }
                    "signatureStatus" -> put(k, JsonPrimitive(LOCAL_SIGNATURE_STATUS))
                    "humanReviewStatus" -> put(k, JsonPrimitive(LOCAL_SIGNATURE_STATUS))
                    else -> put(k, v)
                }
            }
            if (isS2 && !manifestObj.containsKey("humanReviewStatus")) {
                put("humanReviewStatus", JsonPrimitive(LOCAL_SIGNATURE_STATUS))
            }
            if (!isS2) {
                if (!manifestObj.containsKey("provenance")) put("provenance", JsonPrimitive(LOCAL_PROVENANCE))
                if (!manifestObj.containsKey("signatureStatus")) put("signatureStatus", JsonPrimitive(LOCAL_SIGNATURE_STATUS))
            }
        }
        result["manifest.json"] = PluginPlatformJson.json.encodeToString(JsonObject.serializer(), patchedManifest).toByteArray(Charsets.UTF_8)

        if (isS2) {
            val sigLine = "$LOCAL_SIGNATURE_STATUS\nGenerated from AI Draft — human review required before enabling.\n"
            result["SIGNATURE_STATUS.txt"] = sigLine.toByteArray(Charsets.UTF_8)

            val checksumPath = PluginCryptoAndPath.normalizeRelativePath(normalizedManifest.integrityFile)
                ?.takeIf { it.isNotBlank() } ?: "checksums.sha256"
            val checksumLines = buildString {
                result.toSortedMap().forEach { (rel, bytes) ->
                    if (rel != checksumPath) {
                        append(PluginCryptoAndPath.sha256Hex(bytes))
                        append("  ")
                        appendLine(rel)
                    }
                }
            }
            result[checksumPath] = checksumLines.toByteArray(Charsets.UTF_8)
        } else {
            val integrityPath = PluginCryptoAndPath.normalizeRelativePath(normalizedManifest.integrityFile)
                ?.takeIf { it.isNotBlank() } ?: "SHA256SUMS.json"
            val sumsObj = buildJsonObject {
                result.toSortedMap().forEach { (rel, bytes) ->
                    if (rel != integrityPath) {
                        put(rel, JsonPrimitive(PluginCryptoAndPath.sha256Hex(bytes)))
                    }
                }
            }
            result[integrityPath] = PluginPlatformJson.json.encodeToString(JsonObject.serializer(), sumsObj).toByteArray(Charsets.UTF_8)
        }

        return result
    }

    private fun buildFailurePreview(
        rawDraftJson: String,
        contextVersion: String,
        expectedContext: String,
        contextWarning: String?,
        issues: List<PluginValidationIssue>,
        partialReport: PluginValidationReport? = null
    ): AiDraftValidationPreview {
        val uniqueIssues = issues.distinctBy { "${it.severity}:${it.code}:${it.message}" }
        return AiDraftValidationPreview(
            valid = false,
            rawDraftJson = rawDraftJson,
            contextVersion = contextVersion.trim(),
            expectedContextVersion = expectedContext,
            contextVersionWarning = contextWarning,
            pluginId = partialReport?.manifest?.pluginId.orEmpty(),
            displayName = partialReport?.manifest?.displayName.orEmpty(),
            version = partialReport?.manifest?.version.orEmpty(),
            issues = uniqueIssues,
            validationReport = partialReport,
            copyableErrorText = formatCopyableErrors(uniqueIssues, contextVersion, expectedContext)
        )
    }

    fun formatCopyableErrors(
        issues: List<PluginValidationIssue>,
        contextVersion: String = "",
        expectedContext: String = ""
    ): String = buildString {
        appendLine("Cairn AI Draft Validation Errors (Host Context: $expectedContext)")
        if (contextVersion.isNotBlank()) {
            appendLine("Draft contextVersion: $contextVersion")
        }
        issues.filter { it.severity == "error" }.forEach { err ->
            val nodeSuffix = err.nodeId?.let { " (node: $it)" } ?: ""
            appendLine("- [${err.code}]$nodeSuffix ${err.message}")
        }
    }.trimEnd()
}
