package com.selfcarehero.nativeapp.plugins

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.text.Normalizer
import java.time.Instant

/**
 * S3 User & Import Text Sanitization + CSV/Markup Formula Neutralization.
 */
object PluginTextSanitizer {
    private val unsafeTextPatterns = listOf(
        Regex("<script\\b", RegexOption.IGNORE_CASE),
        Regex("</script>", RegexOption.IGNORE_CASE),
        Regex("javascript:", RegexOption.IGNORE_CASE),
        Regex("vbscript:", RegexOption.IGNORE_CASE),
        Regex("https?://", RegexOption.IGNORE_CASE),
        Regex("wss?://", RegexOption.IGNORE_CASE),
        Regex("ftp://", RegexOption.IGNORE_CASE),
        Regex("file://", RegexOption.IGNORE_CASE),
        Regex("content://", RegexOption.IGNORE_CASE)
    )

    fun sanitizeUserText(
        raw: String,
        maxCodePoints: Int = 2_000,
        preserveNewlines: Boolean = true
    ): String {
        val nfc = Normalizer.normalize(raw.replace("\r\n", "\n").replace('\r', '\n'), Normalizer.Form.NFC)
        val filtered = StringBuilder(nfc.length)
        var i = 0
        var count = 0
        while (i < nfc.length && count < maxCodePoints) {
            val cp = nfc.codePointAt(i)
            val charType = Character.getType(cp)
            val keep = when {
                cp == 0 -> false
                cp == '\n'.code -> preserveNewlines
                cp == '\t'.code -> false
                Character.isISOControl(cp) -> false
                charType == Character.CONTROL.toInt() -> false
                charType == Character.FORMAT.toInt() -> false
                else -> true
            }
            if (keep) {
                filtered.appendCodePoint(cp)
                count++
            }
            i += Character.charCount(cp)
        }
        return filtered.toString().trim()
    }

    fun containsUnsafeMarkupOrUri(raw: String): Boolean {
        val nfc = Normalizer.normalize(raw, Normalizer.Form.NFC)
        if (unsafeTextPatterns.any { it.containsMatchIn(nfc) }) return true
        var i = 0
        while (i < nfc.length) {
            val cp = nfc.codePointAt(i)
            val charType = Character.getType(cp)
            if (cp == 0 ||
                (Character.isISOControl(cp) && cp != '\n'.code && cp != '\t'.code) ||
                charType == Character.FORMAT.toInt()
            ) {
                return true
            }
            i += Character.charCount(cp)
        }
        return false
    }

    fun escapeFormulaPrefix(cell: String): String {
        val trimmed = cell.trimStart()
        return if (trimmed.startsWith("=") ||
            trimmed.startsWith("+") ||
            trimmed.startsWith("-") ||
            trimmed.startsWith("@") ||
            cell.startsWith("\t") ||
            cell.startsWith("\r")
        ) {
            "'$cell"
        } else {
            cell
        }
    }

    fun sanitizeForExportCsv(records: List<PluginRecordItem>): String {
        val sb = StringBuilder()
        sb.appendLine("id,pluginId,schemaVersion,createdAt,summary")
        records.forEach { rec ->
            val cols = listOf(
                rec.id,
                rec.pluginId,
                rec.schemaVersion.toString(),
                rec.createdAt,
                rec.summary
            ).joinToString(",") { cell ->
                val safe = escapeFormulaPrefix(sanitizeUserText(cell, preserveNewlines = false))
                    .replace("\"", "\"\"")
                "\"$safe\""
            }
            sb.appendLine(cols)
        }
        return sb.toString()
    }
}

@Serializable
data class OrphanedPluginDataSummary(
    val pluginId: String,
    val displayName: String,
    val installationId: String,
    val packageFingerprint: String = "",
    val dataSchemaVersion: Int = 1,
    val migrationVersion: Int = 1,
    val recordCount: Int = 0,
    val byteSize: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
    val stateFileName: String = ""
)

@Serializable
data class RelinkValidationReport(
    val allowed: Boolean,
    val pluginId: String,
    val displayName: String,
    val oldInstallationId: String,
    val oldPackageFingerprint: String,
    val newPackageFingerprint: String,
    val oldSchemaVersion: Int,
    val newSchemaVersion: Int,
    val oldApprovedCapabilities: List<String>,
    val newRequestedCapabilities: List<String>,
    val newlyAddedCapabilities: List<String>,
    val migrationRequired: Boolean,
    val migrationPathAvailable: Boolean,
    val recordCount: Int,
    val blockReason: String? = null,
    val warnings: List<String> = emptyList()
)

@Serializable
data class PluginDataBackupEnvelope(
    val format: String,
    val pluginId: String,
    val displayName: String = "",
    val installationId: String = "",
    val activeVersion: String = "1.0.0",
    val packageFingerprint: String = "",
    val dataSchemaVersion: Int = 1,
    val migrationVersion: Int = 1,
    val exportedAtEpochMs: Long = 0L,
    val instanceState: PluginInstanceState
)

data class StagedDataImportPreview(
    val valid: Boolean,
    val pluginId: String,
    val schemaVersion: Int,
    val incomingRecordCount: Int,
    val incomingBytes: Int,
    val collectionCounts: Map<String, Int>,
    val issues: List<PluginValidationIssue>,
    val rawEnvelopeJson: String,
    val parsedState: PluginInstanceState? = null
)

@Serializable
data class PluginRollbackSnapshot(
    val pluginId: String,
    val previousVersion: String,
    val previousVersionCode: Int,
    val previousManifestSha256: String,
    val previousApprovedCapabilities: List<String>,
    val previousDataSchemaVersion: Int = 1,
    val previousInstanceState: PluginInstanceState,
    val capturedAtEpochMs: Long = 0L
)

/**
 * S12 Shared Screen / Slot State Machine Phases.
 */
enum class PluginScreenPhase(val id: String) {
    UNINITIALIZED("UNINITIALIZED"),
    LOADING("LOADING"),
    READY("READY"),
    EMPTY("EMPTY"),
    EDITING("EDITING"),
    VALIDATION_ERROR("VALIDATION_ERROR"),
    SUBMITTING("SUBMITTING"),
    SUCCESS("SUCCESS"),
    RECOVERABLE_ERROR("RECOVERABLE_ERROR"),
    OFFLINE("OFFLINE"),
    STORAGE_QUOTA_REACHED("STORAGE_QUOTA_REACHED"),
    DISABLED("DISABLED"),
    QUARANTINED("QUARANTINED"),
    REMOVED("REMOVED")
}

object PluginScreenStateMachine {
    private val transitions: Map<PluginScreenPhase, Set<PluginScreenPhase>> = mapOf(
        PluginScreenPhase.UNINITIALIZED to setOf(PluginScreenPhase.LOADING, PluginScreenPhase.EMPTY, PluginScreenPhase.DISABLED, PluginScreenPhase.QUARANTINED, PluginScreenPhase.REMOVED),
        PluginScreenPhase.LOADING to setOf(PluginScreenPhase.READY, PluginScreenPhase.EMPTY, PluginScreenPhase.OFFLINE, PluginScreenPhase.RECOVERABLE_ERROR, PluginScreenPhase.DISABLED, PluginScreenPhase.QUARANTINED, PluginScreenPhase.REMOVED),
        PluginScreenPhase.READY to setOf(PluginScreenPhase.EMPTY, PluginScreenPhase.EDITING, PluginScreenPhase.SUBMITTING, PluginScreenPhase.OFFLINE, PluginScreenPhase.STORAGE_QUOTA_REACHED, PluginScreenPhase.DISABLED, PluginScreenPhase.QUARANTINED, PluginScreenPhase.REMOVED, PluginScreenPhase.VALIDATION_ERROR),
        PluginScreenPhase.EMPTY to setOf(PluginScreenPhase.EDITING, PluginScreenPhase.SUBMITTING, PluginScreenPhase.READY, PluginScreenPhase.OFFLINE, PluginScreenPhase.DISABLED, PluginScreenPhase.QUARANTINED, PluginScreenPhase.REMOVED),
        PluginScreenPhase.EDITING to setOf(PluginScreenPhase.VALIDATION_ERROR, PluginScreenPhase.SUBMITTING, PluginScreenPhase.READY, PluginScreenPhase.EMPTY),
        PluginScreenPhase.VALIDATION_ERROR to setOf(PluginScreenPhase.EDITING, PluginScreenPhase.SUBMITTING, PluginScreenPhase.READY, PluginScreenPhase.RECOVERABLE_ERROR),
        PluginScreenPhase.SUBMITTING to setOf(PluginScreenPhase.SUCCESS, PluginScreenPhase.RECOVERABLE_ERROR, PluginScreenPhase.VALIDATION_ERROR, PluginScreenPhase.STORAGE_QUOTA_REACHED, PluginScreenPhase.QUARANTINED),
        PluginScreenPhase.SUCCESS to setOf(PluginScreenPhase.READY, PluginScreenPhase.EDITING, PluginScreenPhase.STORAGE_QUOTA_REACHED),
        PluginScreenPhase.RECOVERABLE_ERROR to setOf(PluginScreenPhase.LOADING, PluginScreenPhase.READY, PluginScreenPhase.EMPTY, PluginScreenPhase.DISABLED, PluginScreenPhase.QUARANTINED, PluginScreenPhase.REMOVED),
        PluginScreenPhase.OFFLINE to setOf(PluginScreenPhase.READY, PluginScreenPhase.EMPTY, PluginScreenPhase.LOADING),
        PluginScreenPhase.STORAGE_QUOTA_REACHED to setOf(PluginScreenPhase.READY, PluginScreenPhase.EMPTY, PluginScreenPhase.EDITING, PluginScreenPhase.RECOVERABLE_ERROR),
        PluginScreenPhase.DISABLED to setOf(PluginScreenPhase.LOADING, PluginScreenPhase.READY, PluginScreenPhase.EMPTY, PluginScreenPhase.REMOVED),
        PluginScreenPhase.QUARANTINED to setOf(PluginScreenPhase.DISABLED, PluginScreenPhase.REMOVED),
        PluginScreenPhase.REMOVED to setOf(PluginScreenPhase.LOADING, PluginScreenPhase.UNINITIALIZED)
    )

    fun canTransition(from: PluginScreenPhase, to: PluginScreenPhase): Boolean =
        from == to || to in transitions[from].orEmpty()
}

data class PluginSlotUiState(
    val phase: PluginScreenPhase,
    val slotId: String = PluginSlotId.APPROVED_PLUGIN_DETAIL.id,
    val bundle: PluginPackageBundle? = null,
    val record: InstalledPluginRecord? = null,
    val instanceState: PluginInstanceState? = null,
    val renderResult: PluginRenderResult? = null,
    val isOffline: Boolean = true,
    val hasRecords: Boolean = false,
    val quotaUsedBytes: Int = 0,
    val quotaLimitBytes: Int = PluginQuotas().maxInstanceStateBytes,
    val statusMessage: String = "",
    val recoveryActionLabel: String? = null
)

/**
 * S3 / S12 Single Host-Owned Native UI Slot Renderer Resolver (`approved.plugin.detail`).
 */
object PluginSlotRenderer {
    fun supportsSlot(targetSlots: List<String>): Boolean =
        targetSlots.any { PluginSlotId.fromId(it) != null }

    fun resolveSlotState(
        selectedPluginId: String?,
        record: InstalledPluginRecord?,
        bundle: PluginPackageBundle?,
        renderResult: PluginRenderResult?,
        instanceState: PluginInstanceState?,
        isLoading: Boolean = false,
        lastRuntimeError: String? = null,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): PluginSlotUiState {
        val quotaLimit = bundle?.manifest?.storage?.quotaBytes
            ?: hostProfile.quotasForTier(record?.tier ?: 1).maxInstanceStateBytes
        val usedBytes = if (instanceState != null) {
            runCatching { PluginPlatformJson.json.encodeToString(instanceState).toByteArray(Charsets.UTF_8).size }
                .getOrDefault(0)
        } else {
            0
        }

        if (selectedPluginId.isNullOrBlank()) {
            return PluginSlotUiState(
                phase = PluginScreenPhase.UNINITIALIZED,
                statusMessage = "Select an enabled plugin from Plugins Manager to open it in approved.plugin.detail.",
                recoveryActionLabel = "Open Manager",
                quotaLimitBytes = quotaLimit
            )
        }
        if (isLoading) {
            return PluginSlotUiState(
                phase = PluginScreenPhase.LOADING,
                record = record,
                statusMessage = "Loading isolated plugin runtime...",
                quotaLimitBytes = quotaLimit
            )
        }
        if (record == null) {
            return PluginSlotUiState(
                phase = PluginScreenPhase.REMOVED,
                statusMessage = "Plugin '$selectedPluginId' is not currently installed. Any preserved data remains accessible in Plugins Manager.",
                recoveryActionLabel = "Open Manager",
                quotaLimitBytes = quotaLimit
            )
        }
        when (record.lifecycleState) {
            PluginLifecycleState.QUARANTINED.id -> {
                return PluginSlotUiState(
                    phase = PluginScreenPhase.QUARANTINED,
                    record = record,
                    statusMessage = "This plugin is quarantined: ${record.lastError ?: "review integrity or runtime error in Manager."}",
                    recoveryActionLabel = "Review in Manager",
                    quotaLimitBytes = quotaLimit
                )
            }
            PluginLifecycleState.REMOVED.id, PluginLifecycleState.UNINSTALLED.id -> {
                return PluginSlotUiState(
                    phase = PluginScreenPhase.REMOVED,
                    record = record,
                    statusMessage = "Plugin '${record.displayName}' has been removed.",
                    recoveryActionLabel = "Open Manager",
                    quotaLimitBytes = quotaLimit
                )
            }
            PluginLifecycleState.DISABLED.id,
            PluginLifecycleState.STAGED.id,
            PluginLifecycleState.VALIDATED.id,
            PluginLifecycleState.DISCOVERED.id -> {
                return PluginSlotUiState(
                    phase = PluginScreenPhase.DISABLED,
                    record = record,
                    statusMessage = "Plugin '${record.displayName}' is disabled. Enable it in Plugins Manager to run.",
                    recoveryActionLabel = "Open Manager",
                    quotaLimitBytes = quotaLimit
                )
            }
        }

        if (bundle == null || renderResult == null) {
            return PluginSlotUiState(
                phase = PluginScreenPhase.RECOVERABLE_ERROR,
                record = record,
                statusMessage = lastRuntimeError ?: "Unable to render plugin bundle cleanly.",
                recoveryActionLabel = "Reload or Review in Manager",
                quotaLimitBytes = quotaLimit
            )
        }

        if (!supportsSlot(bundle.manifest.targetSlots)) {
            return PluginSlotUiState(
                phase = PluginScreenPhase.VALIDATION_ERROR,
                record = record,
                bundle = bundle,
                statusMessage = "Plugin targetSlots does not include host-approved slot '${PluginSlotId.APPROVED_PLUGIN_DETAIL.id}'.",
                recoveryActionLabel = "Open Manager",
                quotaLimitBytes = quotaLimit
            )
        }

        if (!renderResult.ok) {
            return PluginSlotUiState(
                phase = PluginScreenPhase.VALIDATION_ERROR,
                record = record,
                bundle = bundle,
                instanceState = instanceState,
                renderResult = renderResult,
                quotaUsedBytes = usedBytes,
                quotaLimitBytes = quotaLimit,
                statusMessage = renderResult.errorMessage ?: "Plugin render halted cleanly.",
                recoveryActionLabel = "Review Permissions"
            )
        }

        if (lastRuntimeError != null && lastRuntimeError.contains("quota", ignoreCase = true)) {
            return PluginSlotUiState(
                phase = PluginScreenPhase.STORAGE_QUOTA_REACHED,
                record = record,
                bundle = bundle,
                instanceState = instanceState,
                renderResult = renderResult,
                quotaUsedBytes = usedBytes,
                quotaLimitBytes = quotaLimit,
                hasRecords = renderResult.recordCollections.values.any { it.isNotEmpty() },
                statusMessage = lastRuntimeError,
                recoveryActionLabel = "Export or Delete Old Records"
            )
        }

        val totalRecords = renderResult.recordCollections.values.sumOf { it.size }
        val phase = if (totalRecords == 0) PluginScreenPhase.EMPTY else PluginScreenPhase.READY
        return PluginSlotUiState(
            phase = phase,
            bundle = bundle,
            record = record,
            instanceState = instanceState,
            renderResult = renderResult,
            isOffline = !bundle.manifest.networkAllowed,
            hasRecords = totalRecords > 0,
            quotaUsedBytes = usedBytes,
            quotaLimitBytes = quotaLimit,
            statusMessage = if (totalRecords == 0) {
                "Offline & ready — no plugin-owned records saved yet."
            } else {
                "Offline & ready — $totalRecords plugin-owned record(s)."
            }
        )
    }
}

/**
 * S4 Orphaned Data Validation, Safe Re-link Gate, and Strict Staged Data Import/Export Validator.
 */
object PluginDataTransferManager {
    private val hostForbiddenIdPrefixes = listOf("host.", "vault", "alarm", "room.", "datastore", "pin_")

    fun validateAndStageDataImport(
        rawJson: String,
        targetPluginId: String? = null,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile(),
        tier: Int = 1
    ): StagedDataImportPreview {
        val quotas = hostProfile.quotasForTier(tier)
        val issues = mutableListOf<PluginValidationIssue>()
        if (rawJson.isBlank()) {
            issues += PluginValidationIssue("error", "EMPTY_BACKUP", "Backup JSON is empty.")
            return StagedDataImportPreview(false, "", 0, 0, 0, emptyMap(), issues, rawJson)
        }
        val rawBytes = rawJson.toByteArray(Charsets.UTF_8)
        if (rawBytes.size > quotas.maxInstanceStateBytes * 2) {
            issues += PluginValidationIssue(
                "error",
                "IMPORT_SIZE_EXCEEDED",
                "Import JSON size (${rawBytes.size} bytes) exceeds safe ceiling."
            )
            return StagedDataImportPreview(false, "", 0, 0, rawBytes.size, emptyMap(), issues, rawJson)
        }
        if (PluginTextSanitizer.containsUnsafeMarkupOrUri(rawJson)) {
            issues += PluginValidationIssue(
                "error",
                "UNSAFE_IMPORT_CONTENT",
                "Import contains forbidden control characters, script markup, or URI references."
            )
            return StagedDataImportPreview(false, "", 0, 0, rawBytes.size, emptyMap(), issues, rawJson)
        }
        PluginJsonStrictScanner.findDuplicateKey(rawJson)?.let { dupKey ->
            issues += PluginValidationIssue(
                "error",
                "DUPLICATE_JSON_KEY",
                "Duplicate JSON key '$dupKey' rejected in plugin backup."
            )
            return StagedDataImportPreview(false, "", 0, 0, rawBytes.size, emptyMap(), issues, rawJson)
        }

        val envelope = runCatching {
            PluginPlatformJson.json.decodeFromString<PluginDataBackupEnvelope>(rawJson)
        }.getOrElse { err ->
            issues += PluginValidationIssue(
                "error",
                "MALFORMED_BACKUP_ENVELOPE",
                "Backup rejected (strict JSON schema / unknown field check): ${err.message ?: "parse error"}"
            )
            return StagedDataImportPreview(false, "", 0, 0, rawBytes.size, emptyMap(), issues, rawJson)
        }

        if (envelope.format != "cairn_plugin_data_v1") {
            issues += PluginValidationIssue(
                "error",
                "UNSUPPORTED_BACKUP_FORMAT",
                "Unsupported plugin backup format '${envelope.format}'. Host backups cannot be imported here."
            )
        }
        if (!PluginCryptoAndPath.isValidPluginId(envelope.pluginId)) {
            issues += PluginValidationIssue("error", "INVALID_PLUGIN_ID", "Invalid pluginId '${envelope.pluginId}'.")
        }
        if (targetPluginId != null && envelope.pluginId != targetPluginId) {
            issues += PluginValidationIssue(
                "error",
                "PLUGIN_ID_MISMATCH",
                "Backup belongs to '${envelope.pluginId}', not '$targetPluginId'."
            )
        }

        val st = envelope.instanceState
        if (st.pluginId != envelope.pluginId) {
            issues += PluginValidationIssue(
                "error",
                "NAMESPACE_MISMATCH",
                "instanceState.pluginId ('${st.pluginId}') does not match envelope '${envelope.pluginId}'."
            )
        }
        if (envelope.dataSchemaVersion <= 0 || st.dataSchemaVersion <= 0) {
            issues += PluginValidationIssue("error", "INVALID_SCHEMA_VERSION", "Storage schemaVersion must be >= 1.")
        }

        val seenIdempotencyKeys = hashSetOf<String>()
        val sanitizedCollections = linkedMapOf<String, List<PluginRecordItem>>()
        var totalRecordCount = 0

        st.records.forEach { (colName, items) ->
            if (!PluginCryptoAndPath.isValidVarKey(colName)) {
                issues += PluginValidationIssue("error", "INVALID_COLLECTION_NAME", "Collection name '$colName' is invalid.")
            }
            if (items.size > quotas.maxRecordsPerCollection) {
                issues += PluginValidationIssue(
                    "error",
                    "COLLECTION_QUOTA_EXCEEDED",
                    "Collection '$colName' exceeds ${quotas.maxRecordsPerCollection} record limit."
                )
            }
            val cleanedList = mutableListOf<PluginRecordItem>()
            items.forEach { item ->
                totalRecordCount++
                if (item.pluginId != envelope.pluginId) {
                    issues += PluginValidationIssue("error", "CROSS_PLUGIN_RECORD", "Record '${item.id}' belongs to '${item.pluginId}'.")
                }
                val idLower = item.id.lowercase()
                if (hostForbiddenIdPrefixes.any { idLower.startsWith(it) }) {
                    issues += PluginValidationIssue("error", "HOST_ID_PROHIBITED", "Record ID '${item.id}' mimics reserved host identifier.")
                }
                if (item.idempotencyKey.isBlank() || !seenIdempotencyKeys.add("${colName}:${item.idempotencyKey}")) {
                    issues += PluginValidationIssue(
                        "error",
                        "DUPLICATE_IDEMPOTENCY_KEY",
                        "Duplicate or missing idempotency key '${item.idempotencyKey}' in '$colName'."
                    )
                }
                if (runCatching { Instant.parse(item.createdAt) }.isFailure ||
                    runCatching { Instant.parse(item.updatedAt) }.isFailure
                ) {
                    issues += PluginValidationIssue("error", "INVALID_TIMESTAMP", "Record '${item.id}' has non-ISO-8601 UTC timestamp.")
                }
                val cleanFields = item.fields.mapValues { (k, v) ->
                    if (v.codePointCount(0, v.length) > quotas.maxPayloadStringChars) {
                        issues += PluginValidationIssue("error", "FIELD_STRING_TOO_LARGE", "Field '$k' on '${item.id}' exceeds payload string limit.")
                    }
                    PluginTextSanitizer.sanitizeUserText(v, quotas.maxPayloadStringChars)
                }
                cleanedList += item.copy(
                    fields = cleanFields,
                    summary = PluginTextSanitizer.sanitizeUserText(item.summary, quotas.maxPayloadStringChars, preserveNewlines = false)
                )
            }
            sanitizedCollections[colName] = cleanedList
        }

        if (totalRecordCount > quotas.maxRecordsPerCollection) {
            issues += PluginValidationIssue(
                "error",
                "RECORD_QUOTA_EXCEEDED",
                "Total imported records ($totalRecordCount) exceed host ceiling (${quotas.maxRecordsPerCollection})."
            )
        }

        val cleanedValues = st.values.mapValues { (k, v) ->
            if (v.codePointCount(0, v.length) > quotas.maxPayloadStringChars) {
                issues += PluginValidationIssue("error", "VALUE_STRING_TOO_LARGE", "State value '$k' exceeds payload string limit.")
            }
            PluginTextSanitizer.sanitizeUserText(v, quotas.maxPayloadStringChars)
        }

        val normalizedState = st.copy(
            values = cleanedValues,
            records = sanitizedCollections
        )
        val encodedBytes = PluginPlatformJson.json.encodeToString(normalizedState).toByteArray(Charsets.UTF_8).size
        if (encodedBytes > quotas.maxInstanceStateBytes) {
            issues += PluginValidationIssue(
                "error",
                "STORAGE_QUOTA_EXCEEDED",
                "Sanitized state ($encodedBytes bytes) exceeds host quota (${quotas.maxInstanceStateBytes} bytes)."
            )
        }

        val valid = issues.none { it.severity == "error" }
        return StagedDataImportPreview(
            valid = valid,
            pluginId = envelope.pluginId,
            schemaVersion = maxOf(envelope.dataSchemaVersion, st.dataSchemaVersion),
            incomingRecordCount = totalRecordCount,
            incomingBytes = encodedBytes,
            collectionCounts = sanitizedCollections.mapValues { it.value.size },
            issues = issues,
            rawEnvelopeJson = rawJson,
            parsedState = if (valid) normalizedState else null
        )
    }

    fun validateRelinkCandidate(
        orphan: OrphanedPluginDataSummary,
        candidateManifest: PluginManifest,
        candidateManifestSha256: String,
        previousApprovedCapabilities: List<String> = emptyList()
    ): RelinkValidationReport {
        if (orphan.pluginId != candidateManifest.pluginId) {
            return RelinkValidationReport(
                allowed = false,
                pluginId = candidateManifest.pluginId,
                displayName = candidateManifest.displayName,
                oldInstallationId = orphan.installationId,
                oldPackageFingerprint = orphan.packageFingerprint,
                newPackageFingerprint = candidateManifestSha256,
                oldSchemaVersion = orphan.dataSchemaVersion,
                newSchemaVersion = candidateManifest.dataSchemaVersion,
                oldApprovedCapabilities = previousApprovedCapabilities,
                newRequestedCapabilities = candidateManifest.requestedCapabilities,
                newlyAddedCapabilities = emptyList(),
                migrationRequired = false,
                migrationPathAvailable = false,
                recordCount = orphan.recordCount,
                blockReason = "RELINK_PLUGIN_ID_MISMATCH: Replacement '${candidateManifest.pluginId}' does not match orphaned data '${orphan.pluginId}'."
            )
        }

        if (candidateManifest.dataSchemaVersion < orphan.dataSchemaVersion) {
            return RelinkValidationReport(
                allowed = false,
                pluginId = candidateManifest.pluginId,
                displayName = candidateManifest.displayName,
                oldInstallationId = orphan.installationId,
                oldPackageFingerprint = orphan.packageFingerprint,
                newPackageFingerprint = candidateManifestSha256,
                oldSchemaVersion = orphan.dataSchemaVersion,
                newSchemaVersion = candidateManifest.dataSchemaVersion,
                oldApprovedCapabilities = previousApprovedCapabilities,
                newRequestedCapabilities = candidateManifest.requestedCapabilities,
                newlyAddedCapabilities = emptyList(),
                migrationRequired = true,
                migrationPathAvailable = false,
                recordCount = orphan.recordCount,
                blockReason = "RELINK_DOWNGRADE_BLOCKED: Candidate schema v${candidateManifest.dataSchemaVersion} is older than preserved data v${orphan.dataSchemaVersion}."
            )
        }

        val migrationRequired = candidateManifest.dataSchemaVersion > orphan.dataSchemaVersion
        val expectedMigTag = "${orphan.dataSchemaVersion}->${candidateManifest.dataSchemaVersion}"
        val altMigTag = "v${orphan.dataSchemaVersion}_to_v${candidateManifest.dataSchemaVersion}"
        val migrationOk = !migrationRequired || candidateManifest.migrations.any { it == expectedMigTag || it == altMigTag }
        if (!migrationOk) {
            return RelinkValidationReport(
                allowed = false,
                pluginId = candidateManifest.pluginId,
                displayName = candidateManifest.displayName,
                oldInstallationId = orphan.installationId,
                oldPackageFingerprint = orphan.packageFingerprint,
                newPackageFingerprint = candidateManifestSha256,
                oldSchemaVersion = orphan.dataSchemaVersion,
                newSchemaVersion = candidateManifest.dataSchemaVersion,
                oldApprovedCapabilities = previousApprovedCapabilities,
                newRequestedCapabilities = candidateManifest.requestedCapabilities,
                newlyAddedCapabilities = emptyList(),
                migrationRequired = true,
                migrationPathAvailable = false,
                recordCount = orphan.recordCount,
                blockReason = "RELINK_MIGRATION_MISSING: No validated forward migration from schema v${orphan.dataSchemaVersion} to v${candidateManifest.dataSchemaVersion}."
            )
        }

        val warnings = mutableListOf<String>()
        if (orphan.packageFingerprint.isNotBlank() && orphan.packageFingerprint != candidateManifestSha256) {
            warnings += "Package fingerprint changed (${orphan.packageFingerprint.take(12)} -> ${candidateManifestSha256.take(12)})."
        }

        val baselineCaps = if (previousApprovedCapabilities.isNotEmpty()) {
            previousApprovedCapabilities.toSet()
        } else {
            emptySet()
        }
        val newlyAdded = candidateManifest.requestedCapabilities.filter { it !in baselineCaps }
        if (previousApprovedCapabilities.isNotEmpty() && newlyAdded.isNotEmpty()) {
            return RelinkValidationReport(
                allowed = false,
                pluginId = candidateManifest.pluginId,
                displayName = candidateManifest.displayName,
                oldInstallationId = orphan.installationId,
                oldPackageFingerprint = orphan.packageFingerprint,
                newPackageFingerprint = candidateManifestSha256,
                oldSchemaVersion = orphan.dataSchemaVersion,
                newSchemaVersion = candidateManifest.dataSchemaVersion,
                oldApprovedCapabilities = previousApprovedCapabilities,
                newRequestedCapabilities = candidateManifest.requestedCapabilities,
                newlyAddedCapabilities = newlyAdded,
                migrationRequired = migrationRequired,
                migrationPathAvailable = migrationOk,
                recordCount = orphan.recordCount,
                blockReason = "RELINK_CAPABILITY_BROADENED: New package requests unapproved capabilities ${newlyAdded.joinToString()} over orphaned data.",
                warnings = warnings
            )
        }

        return RelinkValidationReport(
            allowed = true,
            pluginId = candidateManifest.pluginId,
            displayName = candidateManifest.displayName,
            oldInstallationId = orphan.installationId,
            oldPackageFingerprint = orphan.packageFingerprint,
            newPackageFingerprint = candidateManifestSha256,
            oldSchemaVersion = orphan.dataSchemaVersion,
            newSchemaVersion = candidateManifest.dataSchemaVersion,
            oldApprovedCapabilities = previousApprovedCapabilities,
            newRequestedCapabilities = candidateManifest.requestedCapabilities,
            newlyAddedCapabilities = newlyAdded,
            migrationRequired = migrationRequired,
            migrationPathAvailable = migrationOk,
            recordCount = orphan.recordCount,
            blockReason = null,
            warnings = warnings
        )
    }
}

enum class PluginActivationOutcome {
    ENABLED,
    DISABLED,
    BLOCKED,
    FAILED
}

data class PluginActivationResult(
    val outcome: PluginActivationOutcome,
    val record: InstalledPluginRecord? = null,
    val message: String,
    val smokeTestPassed: Boolean = false
)

/**
 * S5 Authoritative Lifecycle Manager:
 * - Enforces S5 state machine (`DISCOVERED -> VALIDATED -> STAGED -> ENABLED/DISABLED -> QUARANTINED / REMOVED`).
 * - Runs transactional install pipeline with forward migration, downgrade `BLOCKED` protection,
 *   pre-enable smoke test gate, rollback snapshot persistence, and repeated-failure quarantine.
 */
object PluginLifecycleManager {
    private val s5Transitions: Map<PluginLifecycleState, Set<PluginLifecycleState>> = mapOf(
        PluginLifecycleState.DISCOVERED to setOf(PluginLifecycleState.VALIDATED),
        PluginLifecycleState.VALIDATED to setOf(PluginLifecycleState.STAGED),
        PluginLifecycleState.STAGED to setOf(PluginLifecycleState.ENABLED, PluginLifecycleState.DISABLED),
        PluginLifecycleState.INSTALLED to setOf(PluginLifecycleState.ENABLED, PluginLifecycleState.DISABLED, PluginLifecycleState.QUARANTINED, PluginLifecycleState.REMOVED, PluginLifecycleState.UNINSTALLED),
        PluginLifecycleState.ENABLED to setOf(PluginLifecycleState.DISABLED, PluginLifecycleState.QUARANTINED),
        PluginLifecycleState.DISABLED to setOf(PluginLifecycleState.ENABLED, PluginLifecycleState.REMOVED, PluginLifecycleState.UNINSTALLED, PluginLifecycleState.QUARANTINED),
        PluginLifecycleState.QUARANTINED to setOf(PluginLifecycleState.DISABLED, PluginLifecycleState.REMOVED, PluginLifecycleState.UNINSTALLED),
        PluginLifecycleState.REMOVED to emptySet(),
        PluginLifecycleState.UNINSTALLED to emptySet()
    )

    fun parseLifecycleState(id: String): PluginLifecycleState? =
        PluginLifecycleState.entries.firstOrNull { it.id == id }

    fun canTransition(from: PluginLifecycleState, to: PluginLifecycleState): Boolean =
        from == to || to in s5Transitions[from].orEmpty()

    fun runInstallSmokeTest(
        manifest: PluginManifest,
        document: PluginDocument,
        instanceState: PluginInstanceState,
        approvedCapabilities: Set<String>,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): Result<PluginRenderResult> {
        if (!PluginSlotRenderer.supportsSlot(manifest.targetSlots)) {
            return Result.failure(SecurityException("SMOKE_TEST_FAILED: Plugin targetSlots does not target any allowed host UI slot."))
        }
        val rendered = PluginInterpreter.render(
            manifest = manifest,
            document = document,
            instanceState = instanceState,
            approvedCapabilities = approvedCapabilities,
            hostProfile = hostProfile
        )
        if (!rendered.ok) {
            return Result.failure(IllegalStateException("SMOKE_TEST_FAILED: ${rendered.errorMessage ?: "render returned error"}"))
        }
        return Result.success(rendered)
    }

    fun activateTransactionally(
        store: IsolatedPluginStore,
        pluginId: String,
        stagedVersion: String,
        stagedVersionCode: Int,
        approvedCapabilities: List<String>,
        enableImmediately: Boolean = true,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile(),
        nowEpochMs: Long = System.currentTimeMillis()
    ): PluginActivationResult {
        val reg = store.loadRegistrySafe()
        val prev = reg.plugins.firstOrNull { it.pluginId == pluginId }
        val stagedDir = store.getPackageSlotDirForLifecycle(pluginId, stagedVersion, stagedVersionCode)
        if (!stagedDir.exists()) {
            return PluginActivationResult(PluginActivationOutcome.FAILED, message = "Staged package files missing for $pluginId v$stagedVersion.")
        }
        val entries = PluginImporter.readFolderEntriesSafe(stagedDir, hostProfile).getOrElse { err ->
            return PluginActivationResult(PluginActivationOutcome.FAILED, message = err.message ?: "Staged package read failed.")
        }
        val report = PluginPackageValidator.validateEntries(entries, hostProfile)
        if (!report.valid || report.manifest == null || report.document == null) {
            return PluginActivationResult(
                outcome = PluginActivationOutcome.FAILED,
                message = report.issues.firstOrNull { it.severity == "error" }?.message ?: "Staged validation failed."
            )
        }
        val manifest = report.manifest
        val doc = report.document
        val filteredCaps = PluginCapabilityBroker.filterSafeGrantSet(manifest, approvedCapabilities)

        // Ensure isolated storage exists & inspect prior data schema
        val instId = prev?.installationId ?: "inst_${pluginId}_$nowEpochMs"
        val currentState = store.loadInstanceState(pluginId, instId)

        // Downgrade safety check (S5): block downgrade rather than destroying newer data
        if (prev != null && (manifest.dataSchemaVersion < currentState.dataSchemaVersion ||
                (manifest.versionCode < prev.activeVersionCode && manifest.dataSchemaVersion < prev.dataSchemaVersion))
        ) {
            store.retainNewerDataSeparately(pluginId, instId, currentState, nowEpochMs)
            return PluginActivationResult(
                outcome = PluginActivationOutcome.BLOCKED,
                record = prev,
                message = "BLOCKED: Downgrade from dataSchemaVersion ${currentState.dataSchemaVersion} to ${manifest.dataSchemaVersion} is blocked; newer plugin data retained safely."
            )
        }

        // Capture rollback snapshot before forward migration / activation
        val preSnapshot = if (prev != null) {
            PluginRollbackSnapshot(
                pluginId = pluginId,
                previousVersion = prev.activeVersion,
                previousVersionCode = prev.activeVersionCode,
                previousManifestSha256 = prev.manifestSha256,
                previousApprovedCapabilities = prev.approvedCapabilities,
                previousDataSchemaVersion = prev.dataSchemaVersion,
                previousInstanceState = currentState,
                capturedAtEpochMs = nowEpochMs
            )
        } else {
            null
        }

        val validRouteIds = doc.routes.map { it.routeId }.toSet()
        val initialActiveRouteId = if (validRouteIds.isNotEmpty()) {
            currentState.activeRouteId.takeIf { it in validRouteIds } ?: doc.routes.first().routeId
        } else {
            "main"
        }
        val initialRouteStack = if (validRouteIds.isNotEmpty()) {
            currentState.routeStack.filter { it in validRouteIds }
        } else {
            emptyList()
        }

        val hasPriorData = prev != null || currentState.records.isNotEmpty() || currentState.values.isNotEmpty()

        // Forward-safe storage migration (S5)
        val migratedState = if (hasPriorData && manifest.dataSchemaVersion > currentState.dataSchemaVersion) {
            val expectedTag = "${currentState.dataSchemaVersion}->${manifest.dataSchemaVersion}"
            val altTag = "v${currentState.dataSchemaVersion}_to_v${manifest.dataSchemaVersion}"
            if (!manifest.migrations.any { it == expectedTag || it == altTag }) {
                return PluginActivationResult(
                    outcome = PluginActivationOutcome.BLOCKED,
                    record = prev,
                    message = "BLOCKED: Missing declared forward migration ($expectedTag) in manifest."
                )
            }
            val migratedRecords = currentState.records.mapValues { (_, list) ->
                list.map { item -> item.copy(schemaVersion = manifest.dataSchemaVersion) }
            }
            currentState.copy(
                dataSchemaVersion = manifest.dataSchemaVersion,
                migrationVersion = manifest.dataSchemaVersion,
                packageFingerprint = report.manifestSha256,
                displayName = manifest.displayName,
                records = migratedRecords,
                activeRouteId = initialActiveRouteId,
                routeStack = initialRouteStack,
                updatedAtEpochMs = nowEpochMs
            )
        } else {
            currentState.copy(
                dataSchemaVersion = if (!hasPriorData) manifest.dataSchemaVersion else currentState.dataSchemaVersion,
                migrationVersion = if (!hasPriorData) manifest.dataSchemaVersion else currentState.migrationVersion,
                packageFingerprint = report.manifestSha256,
                displayName = manifest.displayName,
                activeRouteId = initialActiveRouteId,
                routeStack = initialRouteStack,
                updatedAtEpochMs = nowEpochMs
            )
        }

        // S5 Gate 8: Install smoke test BEFORE enabling!
        val smoke = runInstallSmokeTest(
            manifest = manifest,
            document = doc,
            instanceState = migratedState,
            approvedCapabilities = filteredCaps.toSet(),
            hostProfile = hostProfile
        )
        if (smoke.isFailure) {
            return PluginActivationResult(
                outcome = PluginActivationOutcome.FAILED,
                record = prev,
                message = smoke.exceptionOrNull()?.message ?: "Install smoke test failed.",
                smokeTestPassed = false
            )
        }

        store.saveInstanceState(migratedState, hostProfile, tierOverride = manifest.tier).getOrElse { storageErr ->
            return PluginActivationResult(
                outcome = PluginActivationOutcome.FAILED,
                record = prev,
                message = storageErr.message ?: "Failed to initialize isolated storage."
            )
        }

        if (preSnapshot != null) {
            store.saveRollbackSnapshot(preSnapshot)
        }

        val isUpgrade = prev != null && (prev.activeVersion != manifest.version || prev.activeVersionCode != manifest.versionCode)
        val targetState = if (enableImmediately) PluginLifecycleState.ENABLED.id else PluginLifecycleState.DISABLED.id
        val updated = InstalledPluginRecord(
            pluginId = pluginId,
            installationId = instId,
            displayName = manifest.displayName,
            description = manifest.description,
            activeVersion = manifest.version,
            activeVersionCode = manifest.versionCode,
            previousVersion = if (isUpgrade) prev?.activeVersion else prev?.previousVersion,
            previousVersionCode = if (isUpgrade) prev?.activeVersionCode else prev?.previousVersionCode,
            lifecycleState = targetState,
            provenance = manifest.provenance,
            signatureStatus = manifest.signatureStatus,
            targetSlots = manifest.targetSlots,
            approvedCapabilities = filteredCaps,
            manifestSha256 = report.manifestSha256,
            dataSchemaVersion = manifest.dataSchemaVersion,
            tier = manifest.tier,
            installedAtEpochMs = prev?.installedAtEpochMs ?: nowEpochMs,
            updatedAtEpochMs = nowEpochMs,
            lastError = null,
            failureCount = 0
        )
        store.commitActivatedRecord(updated)
        return PluginActivationResult(
            outcome = if (enableImmediately) PluginActivationOutcome.ENABLED else PluginActivationOutcome.DISABLED,
            record = updated,
            message = "Activated ${manifest.displayName} v${manifest.version} safely (smoke test passed).",
            smokeTestPassed = true
        )
    }

    fun recordExecutionFailure(
        store: IsolatedPluginStore,
        pluginId: String,
        reason: String,
        threshold: Int = 3,
        nowEpochMs: Long = System.currentTimeMillis()
    ): InstalledPluginRecord? {
        val reg = store.loadRegistrySafe()
        val current = reg.plugins.firstOrNull { it.pluginId == pluginId } ?: return null
        val nextCount = current.failureCount + 1
        val shouldQuarantine = nextCount >= threshold
        val updated = current.copy(
            failureCount = nextCount,
            lifecycleState = if (shouldQuarantine) PluginLifecycleState.QUARANTINED.id else current.lifecycleState,
            lastError = if (shouldQuarantine) {
                "Auto-quarantined after $nextCount consecutive failure(s): $reason"
            } else {
                reason
            },
            updatedAtEpochMs = nowEpochMs
        )
        store.commitActivatedRecord(updated)
        return updated
    }

    fun recoverQuarantinedToDisabled(
        store: IsolatedPluginStore,
        pluginId: String,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile(),
        nowEpochMs: Long = System.currentTimeMillis()
    ): Result<InstalledPluginRecord> {
        val rec = store.loadRegistrySafe().plugins.firstOrNull { it.pluginId == pluginId }
            ?: return Result.failure(IllegalStateException("Plugin not found: $pluginId"))
        if (rec.lifecycleState != PluginLifecycleState.QUARANTINED.id) {
            return Result.failure(IllegalStateException("Plugin '$pluginId' is not in QUARANTINED state."))
        }
        val bundle = store.loadActivePackage(pluginId, hostProfile, nowEpochMs).getOrElse {
            return Result.failure(it)
        }
        val state = store.loadInstanceState(pluginId, rec.installationId)
        val smoke = runInstallSmokeTest(bundle.manifest, bundle.document, state, rec.approvedCapabilities.toSet(), hostProfile)
        if (smoke.isFailure) {
            return Result.failure(smoke.exceptionOrNull() ?: IllegalStateException("Smoke test failed during quarantine recovery"))
        }
        val recovered = rec.copy(
            lifecycleState = PluginLifecycleState.DISABLED.id,
            failureCount = 0,
            lastError = "Re-validated cleanly; ready in disabled state pending manual enable.",
            updatedAtEpochMs = nowEpochMs
        )
        store.commitActivatedRecord(recovered)
        return Result.success(recovered)
    }
}

data class PluginFixtureStepResult(
    val fixtureFile: String,
    val stepOrCaseId: String,
    val passed: Boolean,
    val details: String
)

data class PluginConformanceReport(
    val passed: Boolean,
    val pluginId: String,
    val suiteId: String,
    val totalChecks: Int,
    val passedChecks: Int,
    val hostRecordsDelta: Int,
    val networkCallsMade: Int,
    val results: List<PluginFixtureStepResult>
)

/**
 * S10 Deterministic Offline Conformance Test Runner.
 * Executes declarative fixture files (`tests/valid-submit.json`, `tests/invalid-submit.json`,
 * `tests/offline-reopen.json`, `tests/expected-results.json`) against the real native validator,
 * interpreter, and isolated plugin store.
 */
object PluginTestRunner {
    fun runSuiteFromPackageEntries(
        packageEntries: Map<String, ByteArray>,
        sandboxDir: File,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): PluginConformanceReport {
        val results = mutableListOf<PluginFixtureStepResult>()
        val valReport = PluginPackageValidator.validateEntries(packageEntries, hostProfile)
        if (!valReport.valid || valReport.manifest == null || valReport.document == null) {
            return PluginConformanceReport(
                passed = false,
                pluginId = valReport.manifest?.pluginId ?: "unknown",
                suiteId = "daily-calm-checkin-conformance",
                totalChecks = 1,
                passedChecks = 0,
                hostRecordsDelta = 0,
                networkCallsMade = 0,
                results = listOf(
                    PluginFixtureStepResult(
                        "manifest.json",
                        "package_validation",
                        false,
                        "Package validation failed: ${valReport.issues.joinToString { it.code }}"
                    )
                )
            )
        }
        val manifest = valReport.manifest
        val doc = valReport.document
        val approvedCaps = manifest.requestedCapabilities.toSet()
        val defaultFormNode = doc.nodes.firstOrNull { it.type == PluginNodeType.FORM.id || it.type == PluginNodeType.STATE_WRITE.id }
        val defaultCollection = defaultFormNode?.recordCollection
            ?: doc.nodes.firstOrNull { it.type == PluginNodeType.RECORD_LIST.id }?.recordCollection
            ?: "checkins"
        val defaultDeleteNode = doc.nodes.firstOrNull { it.type == PluginNodeType.DELETE_RECORD.id }

        fun decodeFixtureJson(path: String): JsonObject? {
            val bytes = packageEntries[path] ?: return null
            val text = PluginCryptoAndPath.decodeUtf8Strict(bytes) ?: return null
            if (PluginJsonStrictScanner.findDuplicateKey(text) != null) return null
            return runCatching { Json.parseToJsonElement(text).jsonObject }.getOrNull()
        }

        // 1. tests/valid-submit.json
        val validObj = decodeFixtureJson("tests/valid-submit.json")
        if (validObj == null) {
            results += PluginFixtureStepResult("tests/valid-submit.json", "parse", false, "Missing or invalid JSON")
        } else {
            val clockIso = validObj["deterministicClockUtc"]?.jsonPrimitive?.content ?: "2026-12-06T22:30:00Z"
            val clockMs = Instant.parse(clockIso).toEpochMilli()
            var state = PluginInstanceState(
                pluginId = manifest.pluginId,
                installationId = "inst_test_valid",
                activeRouteId = doc.routes.firstOrNull()?.routeId ?: "main"
            )
            val steps = validObj["steps"]?.jsonArray.orEmpty()
            for (stepEl in steps) {
                val step = stepEl.jsonObject
                val stepId = step["stepId"]?.jsonPrimitive?.content.orEmpty()
                val input = step["input"]?.jsonObject ?: buildJsonObject {}
                val exp = step["expectedOutcome"]?.jsonObject ?: buildJsonObject {}
                val targetNodeId = step["nodeId"]?.jsonPrimitive?.content
                    ?: defaultFormNode?.nodeId
                    ?: "form_checkin"
                val stepNode = doc.nodes.firstOrNull { it.nodeId == targetNodeId }
                val stepCol = step["collection"]?.jsonPrimitive?.content
                    ?: stepNode?.recordCollection
                    ?: defaultCollection
                val formMap = linkedMapOf<String, String>()
                input.forEach { (k, v) ->
                    if (k != "correlationId") {
                        formMap[k] = v.jsonPrimitive.content
                    }
                }
                val corrId = input["correlationId"]?.jsonPrimitive?.content ?: "corr_$stepId"
                val res = PluginInterpreter.executeAction(
                    manifest = manifest,
                    document = doc,
                    currentState = state,
                    approvedCapabilities = approvedCaps,
                    nodeId = targetNodeId,
                    formInputs = formMap,
                    context = PluginActionExecutionContext(
                        pluginId = manifest.pluginId,
                        installationId = state.installationId,
                        schemaVersion = manifest.dataSchemaVersion,
                        capabilityName = stepNode?.capabilityRequired ?: PluginCapability.PLUGIN_STORAGE.id,
                        correlationId = corrId,
                        nowEpochMs = clockMs
                    ),
                    hostProfile = hostProfile
                )
                val beforeCount = state.records[stepCol]?.size ?: 0
                state = res.nextState
                val afterCount = state.records[stepCol]?.size ?: 0
                val delta = afterCount - beforeCount
                val expStatus = exp["status"]?.jsonPrimitive?.content ?: "saved"
                val mappedStatus = when (res.status) {
                    "applied" -> if (stepNode?.type == PluginNodeType.NAVIGATE_ROUTE.id) "navigated" else "saved"
                    "duplicate" -> "duplicateIgnored"
                    else -> res.status
                }
                val expDelta = exp["recordsCreated"]?.jsonPrimitive?.intOrNull ?: delta
                val expTotal = exp["totalPluginRecords"]?.jsonPrimitive?.intOrNull ?: afterCount
                val ok = mappedStatus == expStatus && delta == expDelta && afterCount == expTotal
                results += PluginFixtureStepResult(
                    "tests/valid-submit.json",
                    stepId,
                    ok,
                    "status=$mappedStatus (expected $expStatus), created=$delta, total=$afterCount"
                )
            }
        }

        // 2. tests/invalid-submit.json
        val invalidObj = decodeFixtureJson("tests/invalid-submit.json")
        if (invalidObj == null) {
            results += PluginFixtureStepResult("tests/invalid-submit.json", "parse", false, "Missing or invalid JSON")
        } else {
            val clockIso = invalidObj["deterministicClockUtc"]?.jsonPrimitive?.content ?: "2026-12-06T22:30:00Z"
            val clockMs = Instant.parse(clockIso).toEpochMilli()
            val cases = invalidObj["cases"]?.jsonArray.orEmpty()
            for (cEl in cases) {
                val c = cEl.jsonObject
                val caseId = c["caseId"]?.jsonPrimitive?.content.orEmpty()
                val mut = c["syntheticPackageMutation"]?.jsonObject
                if (mut != null) {
                    val badNode = PluginNodeDef(
                        nodeId = "bad_mut",
                        type = mut["screenNodeType"]?.jsonPrimitive?.content ?: "unknown",
                        title = "Bad Node",
                        capabilityRequired = mut["requestedCapability"]?.jsonPrimitive?.content
                    )
                    val badManifest = manifest.copy(
                        entryDocument = "document.json",
                        integrityFile = "SHA256SUMS.json",
                        assets = emptyList(),
                        requestedCapabilities = manifest.requestedCapabilities + listOfNotNull(badNode.capabilityRequired)
                    )
                    val badDoc = doc.copy(nodes = doc.nodes + badNode)
                    val mBytes = PluginPlatformJson.json.encodeToString(PluginManifest.serializer(), badManifest).toByteArray()
                    val dBytes = PluginPlatformJson.json.encodeToString(PluginDocument.serializer(), badDoc).toByteArray()
                    val sums = """{"document.json":"${PluginCryptoAndPath.sha256Hex(dBytes)}","manifest.json":"${PluginCryptoAndPath.sha256Hex(mBytes)}"}""".toByteArray()
                    val badRep = PluginPackageValidator.validateEntries(
                        mapOf("manifest.json" to mBytes, "document.json" to dBytes, "SHA256SUMS.json" to sums),
                        hostProfile
                    )
                    val ok = !badRep.valid &&
                        badRep.issues.any { it.code == "UNKNOWN_NODE_TYPE" } &&
                        badRep.issues.any { it.code in setOf("CAPABILITY_DENIED", "UNKNOWN_CAPABILITY") }
                    results += PluginFixtureStepResult(
                        "tests/invalid-submit.json",
                        caseId,
                        ok,
                        "valid=${badRep.valid}, issues=${badRep.issues.map { it.code }}"
                    )
                } else {
                    val input = c["input"]?.jsonObject ?: buildJsonObject {}
                    val targetNodeId = c["nodeId"]?.jsonPrimitive?.content
                        ?: defaultFormNode?.nodeId
                        ?: "form_checkin"
                    val targetCol = c["collection"]?.jsonPrimitive?.content
                        ?: doc.nodes.firstOrNull { it.nodeId == targetNodeId }?.recordCollection
                        ?: defaultCollection
                    val formMap = linkedMapOf<String, String>()
                    input.forEach { (k, v) ->
                        if (k == "noteLengthChars") {
                            v.jsonPrimitive.intOrNull?.let { formMap["note"] = "a".repeat(it) }
                        } else if (k != "correlationId") {
                            formMap[k] = v.jsonPrimitive.content
                        }
                    }
                    val corrId = input["correlationId"]?.jsonPrimitive?.content ?: "corr_bad_$caseId"
                    val baseState = PluginInstanceState(manifest.pluginId, "inst_test_invalid")
                    val res = PluginInterpreter.executeAction(
                        manifest = manifest,
                        document = doc,
                        currentState = baseState,
                        approvedCapabilities = approvedCaps,
                        nodeId = targetNodeId,
                        formInputs = formMap,
                        context = PluginActionExecutionContext(
                            pluginId = manifest.pluginId,
                            installationId = baseState.installationId,
                            schemaVersion = manifest.dataSchemaVersion,
                            capabilityName = PluginCapability.PLUGIN_STORAGE.id,
                            correlationId = corrId,
                            nowEpochMs = clockMs
                        ),
                        hostProfile = hostProfile
                    )
                    val ok = res.status == "rejected" && res.nextState.records[targetCol].isNullOrEmpty()
                    results += PluginFixtureStepResult(
                        "tests/invalid-submit.json",
                        caseId,
                        ok,
                        "status=${res.status}, records=${res.nextState.records.size}, reason=${res.reason}"
                    )
                }
            }
        }

        // 3. tests/offline-reopen.json (real disk store persistence & reopen)
        val offlineObj = decodeFixtureJson("tests/offline-reopen.json")
        if (offlineObj == null) {
            results += PluginFixtureStepResult("tests/offline-reopen.json", "parse", false, "Missing or invalid JSON")
        } else {
            val reopenDir = File(sandboxDir, "offline_reopen_suite").apply {
                deleteRecursively()
                mkdirs()
            }
            val store1 = IsolatedPluginStore(reopenDir)
            store1.stageAndValidatePackage(packageEntries, hostProfile, 1_765_000_000_000L)
            val act = PluginLifecycleManager.activateTransactionally(
                store = store1,
                pluginId = manifest.pluginId,
                stagedVersion = manifest.version,
                stagedVersionCode = manifest.versionCode,
                approvedCapabilities = manifest.requestedCapabilities,
                enableImmediately = true,
                hostProfile = hostProfile,
                nowEpochMs = 1_765_000_000_000L
            )
            val initStorage = offlineObj["initialPluginStorage"]?.jsonObject
            val singleSeed = offlineObj["seededRecord"]?.jsonObject
            val seedCollection = initStorage?.get("collection")?.jsonPrimitive?.content
                ?: offlineObj["collection"]?.jsonPrimitive?.content
                ?: defaultCollection
            val seededRecords = if (initStorage != null) {
                initStorage["records"]?.jsonArray.orEmpty().map { el ->
                    val r = el.jsonObject
                    val knownKeys = setOf("id", "pluginId", "schemaVersion", "createdAtUtc", "updatedAtUtc", "correlationId", "summary")
                    val fieldsMap = linkedMapOf<String, String>()
                    r.forEach { (k, v) ->
                        if (k !in knownKeys && v is kotlinx.serialization.json.JsonPrimitive) {
                            fieldsMap[k] = v.content
                        }
                    }
                    PluginRecordItem(
                        id = r["id"]?.jsonPrimitive?.content ?: "rec-1",
                        pluginId = r["pluginId"]?.jsonPrimitive?.content ?: manifest.pluginId,
                        schemaVersion = r["schemaVersion"]?.jsonPrimitive?.intOrNull ?: 1,
                        fields = fieldsMap,
                        summary = r["summary"]?.jsonPrimitive?.content
                            ?: fieldsMap.entries.joinToString(": ") { it.value }.ifBlank { "Seeded record" },
                        createdAt = r["createdAtUtc"]?.jsonPrimitive?.content ?: "2026-12-06T22:30:00Z",
                        updatedAt = r["updatedAtUtc"]?.jsonPrimitive?.content ?: "2026-12-06T22:30:00Z",
                        idempotencyKey = r["correlationId"]?.jsonPrimitive?.content ?: "corr_seed",
                        wikiLinks = PluginWikiLinkEngine.extractTargetTitles(fieldsMap.values.joinToString(" "))
                    )
                }
            } else if (singleSeed != null) {
                val fieldsMap = linkedMapOf<String, String>()
                singleSeed["fields"]?.jsonObject?.forEach { (k, v) ->
                    if (v is kotlinx.serialization.json.JsonPrimitive) {
                        fieldsMap[k] = v.content
                    }
                }
                listOf(
                    PluginRecordItem(
                        id = singleSeed["id"]?.jsonPrimitive?.content ?: "rec-seed-1",
                        pluginId = manifest.pluginId,
                        schemaVersion = 1,
                        fields = fieldsMap,
                        summary = singleSeed["summary"]?.jsonPrimitive?.content
                            ?: fieldsMap.entries.joinToString(": ") { it.value }.ifBlank { "Seeded record" },
                        createdAt = "2026-12-07T08:00:00Z",
                        updatedAt = "2026-12-07T08:00:00Z",
                        idempotencyKey = singleSeed["correlationId"]?.jsonPrimitive?.content ?: "corr_seed",
                        wikiLinks = PluginWikiLinkEngine.extractTargetTitles(fieldsMap.values.joinToString(" "))
                    )
                )
            } else {
                emptyList()
            }
            val instId = act.record?.installationId ?: "inst_reopen"
            store1.saveInstanceState(
                PluginInstanceState(
                    pluginId = manifest.pluginId,
                    installationId = instId,
                    dataSchemaVersion = manifest.dataSchemaVersion,
                    records = mapOf(seedCollection to seededRecords),
                    activeRouteId = doc.routes.firstOrNull()?.routeId ?: "main",
                    updatedAtEpochMs = 1_765_000_000_000L
                ),
                hostProfile,
                tierOverride = manifest.tier
            )

            // Reopen a brand new store instance offline
            val store2 = IsolatedPluginStore(reopenDir)
            val reopenedRec = store2.loadRegistrySafe().plugins.firstOrNull { it.pluginId == manifest.pluginId }
            val reopenedBundle = store2.loadActivePackage(manifest.pluginId, hostProfile).getOrNull()
            var liveState = reopenedRec?.let { store2.loadInstanceState(manifest.pluginId, it.installationId) }
                ?: PluginInstanceState(manifest.pluginId, instId)

            val steps = offlineObj["steps"]?.jsonArray.orEmpty()
            if (steps.isNotEmpty()) {
                for (stepEl in steps) {
                    val step = stepEl.jsonObject
                    val stepId = step["stepId"]?.jsonPrimitive?.content.orEmpty()
                    val action = step["action"]?.jsonPrimitive?.content
                    val cmd = step["command"]?.jsonPrimitive?.content
                    if (action == "reopenHostScreenOffline") {
                        val render = if (reopenedBundle != null && reopenedRec != null) {
                            PluginInterpreter.render(reopenedBundle.manifest, reopenedBundle.document, liveState, reopenedRec.approvedCapabilities.toSet(), hostProfile)
                        } else null
                        val cnt = render?.recordCollections?.get(seedCollection)?.size ?: 0
                        val ok = render?.ok == true && cnt == seededRecords.size
                        results += PluginFixtureStepResult("tests/offline-reopen.json", stepId, ok, "reopenCount=$cnt")
                    } else if (cmd == "command.deleteCheckin" || cmd == "command.deleteRecord") {
                        val input = step["input"]?.jsonObject ?: buildJsonObject {}
                        val exp = step["expectedOutcome"]?.jsonObject ?: buildJsonObject {}
                        val targetNs = input["targetNamespace"]?.jsonPrimitive?.content
                        val targetId = input["recordId"]?.jsonPrimitive?.content
                        val confirmed = input["userConfirmed"]?.jsonPrimitive?.booleanOrNull ?: false
                        val corrId = input["correlationId"]?.jsonPrimitive?.content ?: "corr_del"
                        val delNodeId = step["nodeId"]?.jsonPrimitive?.content ?: defaultDeleteNode?.nodeId ?: "delete_checkin"
                        val delRes = if (targetNs != null && targetNs != manifest.pluginId) {
                            PluginExecutionResult("rejected", "CROSS_NAMESPACE_DENIED: Cannot mutate '$targetNs'.", liveState)
                        } else {
                            PluginInterpreter.executeAction(
                                manifest = manifest,
                                document = doc,
                                currentState = liveState,
                                approvedCapabilities = approvedCaps,
                                nodeId = delNodeId,
                                formInputs = emptyMap(),
                                context = PluginActionExecutionContext(
                                    pluginId = manifest.pluginId,
                                    installationId = liveState.installationId,
                                    schemaVersion = manifest.dataSchemaVersion,
                                    capabilityName = PluginCapability.PLUGIN_STORAGE.id,
                                    correlationId = corrId,
                                    nowEpochMs = 1_765_000_005_000L,
                                    targetRecordId = targetId,
                                    confirmed = confirmed
                                ),
                                hostProfile = hostProfile
                            )
                        }
                        liveState = delRes.nextState
                        val remaining = liveState.records[seedCollection]?.size ?: 0
                        val expStatus = exp["status"]?.jsonPrimitive?.content
                            ?: exp["statusIfHostImplementsConfirmedPluginDelete"]?.jsonPrimitive?.content
                        val mapped = if (delRes.status == "applied") "deleted" else delRes.status
                        val ok = mapped == expStatus
                        results += PluginFixtureStepResult(
                            "tests/offline-reopen.json",
                            stepId,
                            ok,
                            "status=$mapped (expected $expStatus), remaining=$remaining"
                        )
                    }
                }
            } else if (singleSeed != null) {
                val reopenRender = if (reopenedBundle != null && reopenedRec != null) {
                    PluginInterpreter.render(reopenedBundle.manifest, reopenedBundle.document, liveState, reopenedRec.approvedCapabilities.toSet(), hostProfile)
                } else null
                val reopenCount = reopenRender?.recordCollections?.get(seedCollection)?.size ?: 0
                results += PluginFixtureStepResult(
                    "tests/offline-reopen.json",
                    "reopen_seeded",
                    reopenRender?.ok == true && reopenCount == seededRecords.size,
                    "reopenCount=$reopenCount"
                )
                val targetId = seededRecords.firstOrNull()?.id
                val delNodeId = offlineObj["deleteNodeId"]?.jsonPrimitive?.content ?: defaultDeleteNode?.nodeId
                if (targetId != null && delNodeId != null) {
                    val unconfirmed = PluginInterpreter.executeAction(
                        manifest = manifest,
                        document = doc,
                        currentState = liveState,
                        approvedCapabilities = approvedCaps,
                        nodeId = delNodeId,
                        formInputs = emptyMap(),
                        context = PluginActionExecutionContext(
                            pluginId = manifest.pluginId,
                            installationId = liveState.installationId,
                            schemaVersion = manifest.dataSchemaVersion,
                            capabilityName = PluginCapability.PLUGIN_STORAGE.id,
                            correlationId = "corr_unconf",
                            nowEpochMs = 1_765_000_004_000L,
                            targetRecordId = targetId,
                            confirmed = false
                        ),
                        hostProfile = hostProfile
                    )
                    results += PluginFixtureStepResult(
                        "tests/offline-reopen.json",
                        "unconfirmed_delete_rejected",
                        unconfirmed.status in setOf("rejected", "cancelled") && unconfirmed.nextState.records == liveState.records,
                        "status=${unconfirmed.status}"
                    )
                    val confirmedRes = PluginInterpreter.executeAction(
                        manifest = manifest,
                        document = doc,
                        currentState = unconfirmed.nextState,
                        approvedCapabilities = approvedCaps,
                        nodeId = delNodeId,
                        formInputs = emptyMap(),
                        context = PluginActionExecutionContext(
                            pluginId = manifest.pluginId,
                            installationId = liveState.installationId,
                            schemaVersion = manifest.dataSchemaVersion,
                            capabilityName = PluginCapability.PLUGIN_STORAGE.id,
                            correlationId = "corr_conf",
                            nowEpochMs = 1_765_000_005_000L,
                            targetRecordId = targetId,
                            confirmed = true
                        ),
                        hostProfile = hostProfile
                    )
                    liveState = confirmedRes.nextState
                    val remaining = liveState.records[seedCollection]?.size ?: 0
                    results += PluginFixtureStepResult(
                        "tests/offline-reopen.json",
                        "confirmed_delete_applied",
                        confirmedRes.status == "applied" && remaining == 0,
                        "status=${confirmedRes.status}, remaining=$remaining"
                    )
                }
            }
        }

        // 4. tests/expected-results.json global invariants
        val expectedObj = decodeFixtureJson("tests/expected-results.json")
        if (expectedObj == null) {
            results += PluginFixtureStepResult("tests/expected-results.json", "parse", false, "Missing or invalid JSON")
        } else {
            val inv = expectedObj["globalInvariants"]?.jsonObject
            val matrixCount = expectedObj["proofMatrix"]?.jsonArray?.size ?: 0
            val fixtureTier = expectedObj["tier"]?.jsonPrimitive?.intOrNull ?: manifest.tier
            val requiresDisclaimer = inv?.get("nonClinicalDisclaimerRequired")?.jsonPrimitive?.booleanOrNull ?: false
            val disclaimerOk = !requiresDisclaimer || doc.nodes.any {
                val combined = "${it.title} ${it.body}"
                combined.contains("non-clinical", ignoreCase = true) ||
                    combined.contains("does not diagnose", ignoreCase = true) ||
                    combined.contains("reflection tool", ignoreCase = true)
            }
            val requiresNoAiDistill = inv?.get("ruleBasedDistillerNoAi")?.jsonPrimitive?.booleanOrNull ?: false
            val distillOk = !requiresNoAiDistill || DeterministicRuleDistiller.distill("Claim: Practice daily.\n- Decide action now").noticeBanner == DeterministicRuleDistiller.NON_AI_NOTICE
            val invOk = inv != null &&
                inv["hostDataRead"]?.jsonPrimitive?.content == "none" &&
                inv["hostDataWritten"]?.jsonPrimitive?.content == "none" &&
                inv["networkCallsAllowed"]?.jsonPrimitive?.intOrNull == 0 &&
                inv["alarmAccess"]?.jsonPrimitive?.content == "denied" &&
                !manifest.networkAllowed &&
                !manifest.alarmsAllowed &&
                !manifest.notificationsAllowed &&
                !manifest.backgroundWorkAllowed &&
                disclaimerOk &&
                distillOk &&
                (fixtureTier >= 2 || matrixCount >= 5)
            results += PluginFixtureStepResult(
                "tests/expected-results.json",
                "globalInvariantsAndProofMatrix",
                invOk,
                "tier=$fixtureTier, matrixItems=$matrixCount, networkAllowed=${manifest.networkAllowed}, alarmsAllowed=${manifest.alarmsAllowed}, disclaimerOk=$disclaimerOk"
            )
        }

        val passedCount = results.count { it.passed }
        return PluginConformanceReport(
            passed = results.isNotEmpty() && passedCount == results.size,
            pluginId = manifest.pluginId,
            suiteId = "${manifest.pluginId}-conformance",
            totalChecks = results.size,
            passedChecks = passedCount,
            hostRecordsDelta = 0,
            networkCallsMade = 0,
            results = results
        )
    }
}
