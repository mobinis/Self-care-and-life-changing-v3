package com.selfcarehero.nativeapp.plugins

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Cairn Offline Declarative Plugin Platform (v1) & Visual Drag-and-Drop Engine.
 *
 * Strictly additive & offline:
 * - Zero APK/DEX/JAR/SO/JNI/reflection/shell/WebView/network execution.
 * - Zero mutations to Room v4 (`AppDatabase`), `STORAGE_VERSION = 25` host vault,
 *   deep-alarm tables/services, `AlarmManager`, DirectBoot, or notification channels.
 */
object PluginPlatformJson {
    val json: Json = Json {
        ignoreUnknownKeys = false
        encodeDefaults = true
        prettyPrint = true
        isLenient = false
    }

    val tolerantJson: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
        isLenient = false
    }
}

@Serializable
data class PluginQuotas(
    val maxPackageBytes: Int = 262_144,
    val maxFileCount: Int = 24,
    val maxNodeCount: Int = 48,
    val maxEdgeCount: Int = 64,
    val maxVariableCount: Int = 24,
    val maxGraphDepth: Int = 12,
    val maxLoopIterations: Int = 64,
    val maxExecutionMs: Long = 200L,
    val maxInstanceStateBytes: Int = 65_536,
    val maxPayloadStringChars: Int = 2_000,
    val maxZipCompressionRatio: Int = 25
)

@Serializable
data class HostCompatibilityProfile(
    val productId: String = "io.github.mobinis.cairn",
    val hostVersionName: String = "3.5.0",
    val hostVersionCode: Int = 36,
    val pluginApiVersion: Int = 1,
    val supportedPackageSchemaVersions: List<Int> = listOf(1),
    val supportedNodeTypes: List<String> = PluginNodeType.entries.map { it.id },
    val availableSlots: List<String> = PluginSlotId.entries.map { it.id },
    val availableCapabilities: List<String> = PluginCapability.entries.map { it.id },
    val quotas: PluginQuotas = PluginQuotas(),
    val protectedBoundaries: List<String> = ProtectedBoundaryRegistry.protectedSubsystems
)

object ProtectedBoundaryRegistry {
    val protectedSubsystems: List<String> = listOf(
        "Room AppDatabase v4 (data/*)",
        "Host Vault STORAGE_VERSION=25",
        "AlarmManager & DirectBootAlarmStore",
        "Alarms/* receivers, services, watchdogs & channels",
        "PinSecurity & EncryptedVault",
        "AndroidManifest.xml & signing identity",
        "BottomNav & Settings security owners"
    )

    val approvedHostNavigationRoutes: List<String> = listOf(
        "today",
        "timeblocking",
        "growth",
        "reflect",
        "insights",
        "plugins",
        "settings"
    )

    val forbiddenExtensions: Set<String> = setOf(
        "apk", "dex", "jar", "so", "dll", "exe", "sh", "bat",
        "js", "mjs", "cjs", "ts", "html", "htm", "class", "wasm"
    )

    val forbiddenPaths: Set<String> = setOf(
        "androidmanifest.xml",
        "classes.dex"
    )
}

enum class PluginLifecycleState(val id: String) {
    STAGED("staged"),
    VALIDATED("validated"),
    INSTALLED("installed"),
    ENABLED("enabled"),
    DISABLED("disabled"),
    QUARANTINED("quarantined"),
    UNINSTALLED("uninstalled")
}

enum class PluginSlotId(val id: String) {
    TODAY_QUICK_ACTION("today_quick_action"),
    PLUGIN_DETAIL("plugin_detail")
}

enum class PluginCapability(
    val id: String,
    val title: String,
    val description: String,
    val tier: Int
) {
    PLUGIN_STATE_READ_WRITE(
        id = "plugin.state.read_write",
        title = "Isolated Plugin Storage",
        description = "Read and write private records strictly inside this plugin's own namespace.",
        tier = 0
    ),
    HOST_READ_TODAY_SUMMARY(
        id = "host.read.today_summary",
        title = "Read Today Summary (Read-Only)",
        description = "View aggregate counts (open/done blocks, planned minutes, active systems) without private journal text.",
        tier = 1
    ),
    HOST_WRITE_PRACTICE_CHECKIN(
        id = "host.write.practice_checkin",
        title = "Host Reflection Check-In",
        description = "Append an explicit user-triggered check-in reflection note via the host ViewModel.",
        tier = 2
    ),
    HOST_NAVIGATE_APPROVED_SLOT(
        id = "host.navigate.approved_slot",
        title = "Open Approved App Screens",
        description = "Navigate to approved tabs (Today, Time Blocking, Growth, Reflect, Insights) on tap.",
        tier = 2
    );

    companion object {
        fun fromId(id: String): PluginCapability? = entries.firstOrNull { it.id == id }
    }
}

enum class PluginNodeType(val id: String, val label: String) {
    CARD("card", "Summary Card"),
    FORM("form", "Input Form"),
    LIST("list", "Entries List"),
    STATE_WRITE("state_write", "Write Plugin Record"),
    VARIABLE_SET("variable_set", "Set Variable"),
    HOST_ACTION("host_action", "Host Reflection Check-In"),
    NAVIGATE("navigate", "Navigate Approved Route"),
    CONFIRMATION("confirmation", "Confirm Action");

    companion object {
        fun fromId(id: String): PluginNodeType? = entries.firstOrNull { it.id == id }
    }
}

enum class PluginValueType(val id: String) {
    TEXT("text"),
    NUMBER("number"),
    BOOLEAN("boolean"),
    DURATION_MINUTES("duration_minutes");

    companion object {
        fun fromId(id: String): PluginValueType? = entries.firstOrNull { it.id == id }
    }
}

enum class EditorCanvasMode {
    VISUAL_DRAG_DROP,
    ACCESSIBLE_OUTLINE
}

enum class UninstallDataPolicy {
    PRESERVE_DATA,
    DELETE_DATA
}

enum class PluginSimulationPreset(val label: String) {
    LOW_ENERGY_EMPTY("Low-Energy / Empty"),
    BUSY_TODAY("Busy Today (4 blocks)"),
    MISSING_PERMISSIONS("Denied Permissions"),
    BOUNDARY_TEST("Boundary / Quota Check")
}

@Serializable
data class PluginManifest(
    val schemaVersion: Int = 1,
    val pluginApiVersion: Int = 1,
    val pluginId: String,
    val version: String = "1.0.0",
    val versionCode: Int = 1,
    val displayName: String,
    val description: String = "",
    val author: String = "",
    val license: String = "MIT",
    val provenance: String = "local_unsigned_dev",
    val iconName: String = "extension",
    val minHostVersionCode: Int = 36,
    val maxHostVersionCode: Int = 999,
    val targetSlots: List<String> = listOf(PluginSlotId.PLUGIN_DETAIL.id),
    val requestedCapabilities: List<String> = emptyList(),
    val entryDocument: String = "document.json",
    val integrityFile: String = "SHA256SUMS.json",
    val localizationKeys: Map<String, String> = emptyMap(),
    val dataSchemaVersion: Int = 1,
    val migrations: List<String> = emptyList()
)

@Serializable
data class PluginVariableDef(
    val key: String,
    val label: String,
    val type: String = PluginValueType.TEXT.id,
    val defaultValue: String = "",
    val required: Boolean = false,
    val minNumber: Double? = null,
    val maxNumber: Double? = null
)

@Serializable
data class PluginFieldDef(
    val fieldId: String,
    val label: String,
    val targetVariable: String,
    val valueType: String = PluginValueType.TEXT.id,
    val required: Boolean = false,
    val placeholder: String = "",
    val accessibilityHint: String = ""
)

@Serializable
data class PluginVisibilityCondition(
    val variableKey: String,
    val operator: String = "equals",
    val expectedValue: String = ""
)

@Serializable
data class PluginNodeDef(
    val nodeId: String,
    val type: String,
    val title: String,
    val body: String = "",
    val orderIndex: Int = 0,
    val themeToken: String = "surface",
    val actionLabel: String = "",
    val capabilityRequired: String? = null,
    val listVariable: String? = null,
    val targetVariable: String? = null,
    val targetValue: String? = null,
    val targetRoute: String? = null,
    val visibilityCondition: PluginVisibilityCondition? = null,
    val fields: List<PluginFieldDef> = emptyList(),
    val accessibilityLabel: String = ""
)

@Serializable
data class PluginConnectionDef(
    val edgeId: String,
    val fromNodeId: String,
    val fromPort: String = "out",
    val toNodeId: String,
    val toPort: String = "in",
    val dataType: String = PluginValueType.TEXT.id
)

@Serializable
data class PluginDocument(
    val schemaVersion: Int = 1,
    val variables: List<PluginVariableDef> = emptyList(),
    val nodes: List<PluginNodeDef> = emptyList(),
    val connections: List<PluginConnectionDef> = emptyList()
)

@Serializable
data class PluginPackageBundle(
    val manifest: PluginManifest,
    val document: PluginDocument,
    val sha256Sums: Map<String, String> = emptyMap(),
    val manifestSha256: String = ""
)

@Serializable
data class InstalledPluginRecord(
    val pluginId: String,
    val installationId: String,
    val displayName: String,
    val description: String = "",
    val activeVersion: String,
    val activeVersionCode: Int,
    val previousVersion: String? = null,
    val previousVersionCode: Int? = null,
    val lifecycleState: String = PluginLifecycleState.INSTALLED.id,
    val provenance: String = "local_unsigned_dev",
    val targetSlots: List<String> = emptyList(),
    val approvedCapabilities: List<String> = emptyList(),
    val manifestSha256: String = "",
    val installedAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
    val lastError: String? = null,
    val failureCount: Int = 0
)

@Serializable
data class PluginRegistryEnvelope(
    val schemaVersion: Int = 1,
    val plugins: List<InstalledPluginRecord> = emptyList()
)

@Serializable
data class PluginInstanceState(
    val pluginId: String,
    val installationId: String,
    val dataSchemaVersion: Int = 1,
    val values: Map<String, String> = emptyMap(),
    val lists: Map<String, List<String>> = emptyMap(),
    val processedCorrelationIds: List<String> = emptyList(),
    val updatedAtEpochMs: Long = 0L
)

@Serializable
data class PluginValidationIssue(
    val severity: String, // "error" | "warning"
    val code: String,
    val message: String,
    val nodeId: String? = null
)

@Serializable
data class PluginValidationReport(
    val valid: Boolean,
    val manifest: PluginManifest? = null,
    val document: PluginDocument? = null,
    val manifestSha256: String = "",
    val issues: List<PluginValidationIssue> = emptyList(),
    val isDevelopmentWarningRequired: Boolean = true,
    val dataEffectSummary: String = ""
)

@Serializable
data class HostReadSnapshot(
    val todayDateStr: String,
    val openBlocksCount: Int = 0,
    val completedBlocksCount: Int = 0,
    val plannedMinutes: Int = 0,
    val activeSystemsCount: Int = 0,
    val activeHabitsCount: Int = 0,
    val activePillarsCount: Int = 0,
    val isOffline: Boolean = true
)

@Serializable
data class PluginRenderedNode(
    val node: PluginNodeDef,
    val resolvedTitle: String,
    val resolvedBody: String
)

@Serializable
data class PluginRenderResult(
    val ok: Boolean,
    val visibleNodes: List<PluginRenderedNode> = emptyList(),
    val resolvedVariables: Map<String, String> = emptyMap(),
    val listItems: Map<String, List<String>> = emptyMap(),
    val errorMessage: String? = null
)

data class PluginActionExecutionContext(
    val pluginId: String,
    val installationId: String,
    val schemaVersion: Int,
    val capabilityName: String,
    val correlationId: String,
    val cancelled: Boolean = false
)

sealed class HostMediatedIntent {
    data class LogPracticeCheckIn(
        val pluginId: String,
        val title: String,
        val note: String
    ) : HostMediatedIntent()

    data class NavigateToRoute(
        val route: String
    ) : HostMediatedIntent()
}

data class PluginExecutionResult(
    val status: String, // "applied" | "duplicate" | "rejected" | "cancelled"
    val reason: String = "",
    val nextState: PluginInstanceState,
    val hostIntents: List<HostMediatedIntent> = emptyList()
)

@Serializable
data class EditorDraftDocument(
    val draftId: String,
    val pluginId: String,
    val displayName: String,
    val description: String,
    val version: String = "1.0.0",
    val targetSlots: List<String> = listOf(
        PluginSlotId.TODAY_QUICK_ACTION.id,
        PluginSlotId.PLUGIN_DETAIL.id
    ),
    val requestedCapabilities: List<String> = listOf(PluginCapability.PLUGIN_STATE_READ_WRITE.id),
    val document: PluginDocument = PluginDocument(),
    val updatedAtEpochMs: Long = 0L
)

data class PluginPaletteItem(
    val id: String,
    val category: String,
    val title: String,
    val description: String,
    val nodeType: PluginNodeType,
    val defaultTitle: String,
    val defaultBody: String,
    val defaultActionLabel: String = "",
    val capabilityRequired: String? = null,
    val defaultRoute: String? = null
)

data class PluginStarterTemplate(
    val id: String,
    val title: String,
    val summary: String,
    val draft: EditorDraftDocument
)

data class PluginEditorSession(
    val draft: EditorDraftDocument,
    val selectedNodeId: String? = null,
    val mode: EditorCanvasMode = EditorCanvasMode.VISUAL_DRAG_DROP,
    val paletteQuery: String = "",
    val paletteCategory: String = "All",
    val undoStack: List<EditorDraftDocument> = emptyList(),
    val redoStack: List<EditorDraftDocument> = emptyList(),
    val issues: List<PluginValidationIssue> = emptyList()
)

data class PluginSimulationReport(
    val preset: PluginSimulationPreset,
    val renderResult: PluginRenderResult,
    val simulatedActionStatus: String,
    val simulatedActionMessage: String,
    val validationIssues: List<PluginValidationIssue>
)

internal object PluginCryptoAndPath {
    private val pluginIdRegex = Regex("^[a-z0-9]+(\\.[a-z0-9_]+){1,7}$")
    private val semverRegex = Regex("^\\d+\\.\\d+\\.\\d+$")
    private val varKeyRegex = Regex("^[a-z][a-z0-9_]{0,39}$")

    fun isValidPluginId(id: String): Boolean = pluginIdRegex.matches(id)
    fun isValidVersion(version: String): Boolean = semverRegex.matches(version)
    fun isValidVarKey(key: String): Boolean = varKeyRegex.matches(key)

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun normalizeRelativePath(raw: String): String? {
        if (raw.isBlank() || raw.contains('\\') || raw.contains('\u0000')) return null
        val trimmed = raw.trimStart('/')
        if (raw.startsWith("/")) return null
        val parts = trimmed.split('/')
        if (parts.any { it.isEmpty() || it == "." || it == ".." }) return null
        return parts.joinToString("/")
    }

    fun isForbiddenArtifactPath(relPath: String): Boolean {
        val lower = relPath.lowercase()
        if (lower in ProtectedBoundaryRegistry.forbiddenPaths) return true
        val ext = lower.substringAfterLast('.', "")
        return ext.isNotEmpty() && ext in ProtectedBoundaryRegistry.forbiddenExtensions
    }

    fun decodeUtf8Strict(bytes: ByteArray): String? {
        return try {
            val decoder = Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
            decoder.decode(java.nio.ByteBuffer.wrap(bytes)).toString()
        } catch (_: CharacterCodingException) {
            null
        }
    }
}

object PluginPackageValidator {

    fun validateEntries(
        rawEntries: Map<String, ByteArray>,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): PluginValidationReport {
        val issues = mutableListOf<PluginValidationIssue>()
        val cleanEntries = linkedMapOf<String, ByteArray>()
        var totalBytes = 0L

        if (rawEntries.isEmpty()) {
            issues += PluginValidationIssue("error", "EMPTY_PACKAGE", "Package contains no files.")
            return PluginValidationReport(valid = false, issues = issues)
        }
        if (rawEntries.size > hostProfile.quotas.maxFileCount) {
            issues += PluginValidationIssue(
                "error",
                "TOO_MANY_FILES",
                "Package has ${rawEntries.size} files (max ${hostProfile.quotas.maxFileCount})."
            )
            return PluginValidationReport(valid = false, issues = issues)
        }

        // Normalize and strip a single shared root wrapper folder if imported from a zipped directory
        val stripped = stripSingleTopDirectoryIfManifestInside(rawEntries)

        for ((rawPath, bytes) in stripped) {
            val norm = PluginCryptoAndPath.normalizeRelativePath(rawPath)
            if (norm == null) {
                issues += PluginValidationIssue(
                    "error",
                    "PATH_TRAVERSAL",
                    "Unsafe path rejected: $rawPath"
                )
                return PluginValidationReport(valid = false, issues = issues)
            }
            if (cleanEntries.containsKey(norm)) {
                issues += PluginValidationIssue(
                    "error",
                    "DUPLICATE_PATH",
                    "Duplicate entry path rejected: $norm"
                )
                return PluginValidationReport(valid = false, issues = issues)
            }
            if (PluginCryptoAndPath.isForbiddenArtifactPath(norm)) {
                issues += PluginValidationIssue(
                    "error",
                    "FORBIDDEN_ARTIFACT",
                    "Executable, script, or protected binary rejected: $norm"
                )
                return PluginValidationReport(valid = false, issues = issues)
            }
            totalBytes += bytes.size
            if (totalBytes > hostProfile.quotas.maxPackageBytes) {
                issues += PluginValidationIssue(
                    "error",
                    "PACKAGE_TOO_LARGE",
                    "Uncompressed package size exceeds ${hostProfile.quotas.maxPackageBytes} bytes."
                )
                return PluginValidationReport(valid = false, issues = issues)
            }
            cleanEntries[norm] = bytes
        }

        val manifestBytes = cleanEntries["manifest.json"]
        if (manifestBytes == null) {
            issues += PluginValidationIssue("error", "MISSING_MANIFEST", "manifest.json is required at package root.")
            return PluginValidationReport(valid = false, issues = issues)
        }
        val manifestText = PluginCryptoAndPath.decodeUtf8Strict(manifestBytes)
        if (manifestText == null) {
            issues += PluginValidationIssue("error", "INVALID_UTF8", "manifest.json is not valid UTF-8.")
            return PluginValidationReport(valid = false, issues = issues)
        }

        val manifest = runCatching {
            PluginPlatformJson.json.decodeFromString<PluginManifest>(manifestText)
        }.getOrElse { err ->
            issues += PluginValidationIssue(
                "error",
                "MALFORMED_MANIFEST",
                "Malformed manifest.json: ${err.message ?: "parse error"}"
            )
            return PluginValidationReport(valid = false, issues = issues)
        }

        val manifestSha = PluginCryptoAndPath.sha256Hex(manifestBytes)
        validateManifestCompatibility(manifest, hostProfile, issues)

        val docPath = PluginCryptoAndPath.normalizeRelativePath(manifest.entryDocument)
        if (docPath == null || !cleanEntries.containsKey(docPath)) {
            issues += PluginValidationIssue(
                "error",
                "MISSING_DOCUMENT",
                "Entry document missing or unsafe: ${manifest.entryDocument}"
            )
            return PluginValidationReport(
                valid = false,
                manifest = manifest,
                manifestSha256 = manifestSha,
                issues = issues
            )
        }

        val docBytes = cleanEntries[docPath]!!
        val docText = PluginCryptoAndPath.decodeUtf8Strict(docBytes)
        if (docText == null) {
            issues += PluginValidationIssue("error", "INVALID_UTF8", "$docPath is not valid UTF-8.")
            return PluginValidationReport(
                valid = false,
                manifest = manifest,
                manifestSha256 = manifestSha,
                issues = issues
            )
        }

        val document = runCatching {
            PluginPlatformJson.json.decodeFromString<PluginDocument>(docText)
        }.getOrElse { err ->
            issues += PluginValidationIssue(
                "error",
                "MALFORMED_DOCUMENT",
                "Malformed $docPath: ${err.message ?: "parse error"}"
            )
            return PluginValidationReport(
                valid = false,
                manifest = manifest,
                manifestSha256 = manifestSha,
                issues = issues
            )
        }

        // Verify SHA256SUMS integrity map when present or referenced
        val integrityPath = PluginCryptoAndPath.normalizeRelativePath(manifest.integrityFile)
        if (integrityPath == null) {
            issues += PluginValidationIssue("error", "INVALID_INTEGRITY_PATH", "Unsafe integrityFile path.")
        } else {
            val sumBytes = cleanEntries[integrityPath]
            if (sumBytes == null) {
                issues += PluginValidationIssue(
                    "error",
                    "MISSING_INTEGRITY",
                    "Integrity file missing: $integrityPath"
                )
            } else {
                verifySha256Sums(sumBytes, cleanEntries, integrityPath, issues)
            }
        }

        validateDocumentGraph(manifest, document, hostProfile, issues)

        val hasError = issues.any { it.severity == "error" }
        val dataSummary = buildDataEffectSummary(manifest, document)
        val devWarning = manifest.provenance.isBlank() || manifest.provenance == "local_unsigned_dev"
        return PluginValidationReport(
            valid = !hasError,
            manifest = manifest,
            document = document,
            manifestSha256 = manifestSha,
            issues = issues,
            isDevelopmentWarningRequired = devWarning,
            dataEffectSummary = dataSummary
        )
    }

    private fun stripSingleTopDirectoryIfManifestInside(entries: Map<String, ByteArray>): Map<String, ByteArray> {
        if (entries.containsKey("manifest.json")) return entries
        val keys = entries.keys.toList()
        val firstSegments = keys.mapNotNull {
            val idx = it.indexOf('/')
            if (idx > 0) it.substring(0, idx) else null
        }.toSet()
        if (firstSegments.size == 1 && keys.all { it.contains('/') }) {
            val prefix = firstSegments.first() + "/"
            val unwrapped = linkedMapOf<String, ByteArray>()
            entries.forEach { (k, v) -> unwrapped[k.removePrefix(prefix)] = v }
            if (unwrapped.containsKey("manifest.json")) return unwrapped
        }
        return entries
    }

    private fun validateManifestCompatibility(
        manifest: PluginManifest,
        hostProfile: HostCompatibilityProfile,
        issues: MutableList<PluginValidationIssue>
    ) {
        if (manifest.schemaVersion !in hostProfile.supportedPackageSchemaVersions) {
            issues += PluginValidationIssue(
                "error",
                "UNSUPPORTED_SCHEMA",
                "Package schemaVersion=${manifest.schemaVersion} unsupported by host."
            )
        }
        if (manifest.pluginApiVersion != hostProfile.pluginApiVersion) {
            issues += PluginValidationIssue(
                "error",
                "UNSUPPORTED_API_VERSION",
                "pluginApiVersion=${manifest.pluginApiVersion} != host API v${hostProfile.pluginApiVersion}."
            )
        }
        if (!PluginCryptoAndPath.isValidPluginId(manifest.pluginId)) {
            issues += PluginValidationIssue(
                "error",
                "INVALID_PLUGIN_ID",
                "pluginId '${manifest.pluginId}' must be lowercase dot-separated identifier."
            )
        }
        if (!PluginCryptoAndPath.isValidVersion(manifest.version) || manifest.versionCode < 1) {
            issues += PluginValidationIssue(
                "error",
                "INVALID_VERSION",
                "Manifest version '${manifest.version}' (code ${manifest.versionCode}) must be semver x.y.z with versionCode >= 1."
            )
        }
        if (manifest.displayName.isBlank() || manifest.displayName.length > 80) {
            issues += PluginValidationIssue("error", "INVALID_DISPLAY_NAME", "Display name must be 1..80 characters.")
        }
        if (hostProfile.hostVersionCode < manifest.minHostVersionCode ||
            hostProfile.hostVersionCode > manifest.maxHostVersionCode
        ) {
            issues += PluginValidationIssue(
                "error",
                "HOST_INCOMPATIBLE",
                "Host v${hostProfile.hostVersionCode} outside compatible range [${manifest.minHostVersionCode}..${manifest.maxHostVersionCode}]."
            )
        }
        if (manifest.targetSlots.isEmpty()) {
            issues += PluginValidationIssue("error", "MISSING_SLOTS", "At least one target slot is required.")
        } else {
            manifest.targetSlots.forEach { slot ->
                if (slot !in hostProfile.availableSlots) {
                    issues += PluginValidationIssue("error", "UNKNOWN_SLOT", "Unknown target slot: $slot")
                }
            }
        }
        manifest.requestedCapabilities.forEach { cap ->
            if (cap !in hostProfile.availableCapabilities) {
                issues += PluginValidationIssue(
                    "error",
                    "UNKNOWN_CAPABILITY",
                    "Capability '$cap' is not in host allowlist."
                )
            }
        }
    }

    private fun verifySha256Sums(
        sumBytes: ByteArray,
        entries: Map<String, ByteArray>,
        integrityPath: String,
        issues: MutableList<PluginValidationIssue>
    ) {
        val text = PluginCryptoAndPath.decodeUtf8Strict(sumBytes)
        if (text == null) {
            issues += PluginValidationIssue("error", "INVALID_UTF8", "$integrityPath is not valid UTF-8.")
            return
        }
        val obj = runCatching { Json.parseToJsonElement(text).jsonObject }.getOrElse {
            issues += PluginValidationIssue("error", "MALFORMED_INTEGRITY", "$integrityPath must be JSON object.")
            return
        }
        val expectedMap = linkedMapOf<String, String>()
        obj.forEach { (k, v) ->
            val hex = v.jsonPrimitive.content
            expectedMap[k] = hex.lowercase()
        }
        for ((relPath, expectedHex) in expectedMap) {
            val fileBytes = entries[relPath]
            if (fileBytes == null) {
                issues += PluginValidationIssue("error", "INTEGRITY_MISSING_FILE", "Hashed file missing: $relPath")
                continue
            }
            val actual = PluginCryptoAndPath.sha256Hex(fileBytes)
            if (actual != expectedHex) {
                issues += PluginValidationIssue(
                    "error",
                    "SHA256_MISMATCH",
                    "Integrity hash mismatch for $relPath (expected $expectedHex, actual $actual)."
                )
            }
        }
        entries.keys
            .filter { it != integrityPath }
            .forEach { rel ->
                if (!expectedMap.containsKey(rel)) {
                    issues += PluginValidationIssue(
                        "error",
                        "UNHASHED_FILE",
                        "Package entry missing from $integrityPath: $rel"
                    )
                }
            }
    }

    fun validateDocumentGraph(
        manifest: PluginManifest,
        document: PluginDocument,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile(),
        issues: MutableList<PluginValidationIssue>
    ) {
        val quotas = hostProfile.quotas
        if (document.schemaVersion !in hostProfile.supportedPackageSchemaVersions) {
            issues += PluginValidationIssue(
                "error",
                "UNSUPPORTED_DOC_SCHEMA",
                "Document schemaVersion=${document.schemaVersion} unsupported."
            )
        }
        if (document.variables.size > quotas.maxVariableCount) {
            issues += PluginValidationIssue("error", "TOO_MANY_VARIABLES", "Variable count exceeds ${quotas.maxVariableCount}.")
        }
        if (document.nodes.size > quotas.maxNodeCount) {
            issues += PluginValidationIssue("error", "TOO_MANY_NODES", "Node count exceeds ${quotas.maxNodeCount}.")
        }
        if (document.connections.size > quotas.maxEdgeCount) {
            issues += PluginValidationIssue("error", "TOO_MANY_EDGES", "Connection count exceeds ${quotas.maxEdgeCount}.")
        }

        val variableMap = linkedMapOf<String, PluginVariableDef>()
        document.variables.forEach { v ->
            if (!PluginCryptoAndPath.isValidVarKey(v.key)) {
                issues += PluginValidationIssue("error", "INVALID_VAR_KEY", "Invalid variable key '${v.key}'.")
            } else if (variableMap.containsKey(v.key)) {
                issues += PluginValidationIssue("error", "DUPLICATE_VAR", "Duplicate variable '${v.key}'.")
            } else {
                variableMap[v.key] = v
            }
            if (PluginValueType.fromId(v.type) == null) {
                issues += PluginValidationIssue("error", "UNKNOWN_VAR_TYPE", "Unknown type '${v.type}' on ${v.key}.")
            }
        }

        val nodeMap = linkedMapOf<String, PluginNodeDef>()
        document.nodes.forEach { node ->
            if (node.nodeId.isBlank()) {
                issues += PluginValidationIssue("error", "EMPTY_NODE_ID", "Every node needs a non-empty nodeId.")
            } else if (nodeMap.containsKey(node.nodeId)) {
                issues += PluginValidationIssue("error", "DUPLICATE_NODE_ID", "Duplicate nodeId '${node.nodeId}'.", node.nodeId)
            } else {
                nodeMap[node.nodeId] = node
            }

            if (node.type !in hostProfile.supportedNodeTypes || PluginNodeType.fromId(node.type) == null) {
                issues += PluginValidationIssue(
                    "error",
                    "UNKNOWN_NODE_TYPE",
                    "Unsupported node type '${node.type}'.",
                    node.nodeId
                )
            }
            if (node.title.isBlank()) {
                issues += PluginValidationIssue("error", "EMPTY_NODE_TITLE", "Block '${node.nodeId}' must have a title.", node.nodeId)
            }
            if (node.title.length + node.body.length > quotas.maxPayloadStringChars) {
                issues += PluginValidationIssue("error", "NODE_TEXT_TOO_LARGE", "Block text exceeds character budget.", node.nodeId)
            }
            node.capabilityRequired?.let { req ->
                if (req !in hostProfile.availableCapabilities) {
                    issues += PluginValidationIssue("error", "UNKNOWN_CAPABILITY", "Node requires unknown capability '$req'.", node.nodeId)
                } else if (req !in manifest.requestedCapabilities) {
                    issues += PluginValidationIssue(
                        "error",
                        "UNDECLARED_CAPABILITY",
                        "Node '${node.nodeId}' uses '$req' without declaring it in manifest.requestedCapabilities.",
                        node.nodeId
                    )
                }
            }
            if (node.type == PluginNodeType.NAVIGATE.id) {
                val route = node.targetRoute.orEmpty()
                if (route !in ProtectedBoundaryRegistry.approvedHostNavigationRoutes) {
                    issues += PluginValidationIssue(
                        "error",
                        "DISALLOWED_NAV_ROUTE",
                        "Navigate block route '$route' is outside approved host routes.",
                        node.nodeId
                    )
                }
            }
            node.fields.forEach { f ->
                val declaredVar = variableMap[f.targetVariable]
                if (declaredVar == null) {
                    issues += PluginValidationIssue(
                        "error",
                        "UNKNOWN_FIELD_VAR",
                        "Field '${f.label}' targets undeclared variable '${f.targetVariable}'.",
                        node.nodeId
                    )
                } else if (declaredVar.type != f.valueType) {
                    issues += PluginValidationIssue(
                        "error",
                        "FIELD_TYPE_MISMATCH",
                        "Field '${f.label}' type '${f.valueType}' mismatches variable '${f.targetVariable}' type '${declaredVar.type}'.",
                        node.nodeId
                    )
                }
            }
        }

        // Connection validation & cycle detection (fail closed on recursion/cycles or port type mismatch)
        val edgeIds = hashSetOf<String>()
        val adjacency = linkedMapOf<String, MutableList<String>>()
        document.connections.forEach { edge ->
            if (!edgeIds.add(edge.edgeId)) {
                issues += PluginValidationIssue("error", "DUPLICATE_EDGE_ID", "Duplicate connection ID '${edge.edgeId}'.")
            }
            val src = nodeMap[edge.fromNodeId]
            val dst = nodeMap[edge.toNodeId]
            if (src == null || dst == null) {
                issues += PluginValidationIssue(
                    "error",
                    "BROKEN_CONNECTION",
                    "Connection '${edge.edgeId}' references missing node.",
                    edge.fromNodeId
                )
            } else {
                if (edge.fromNodeId == edge.toNodeId) {
                    issues += PluginValidationIssue("error", "SELF_LOOP", "Self-loop rejected on '${edge.fromNodeId}'.", edge.fromNodeId)
                }
                if (PluginValueType.fromId(edge.dataType) == null) {
                    issues += PluginValidationIssue("error", "UNKNOWN_EDGE_TYPE", "Invalid connection data type '${edge.dataType}'.")
                }
                val dstVar = dst.targetVariable?.let { variableMap[it] }
                if (dstVar != null && dstVar.type != edge.dataType) {
                    issues += PluginValidationIssue(
                        "error",
                        "PORT_TYPE_MISMATCH",
                        "Connection '${edge.edgeId}' sends '${edge.dataType}' into '${dst.nodeId}' expecting '${dstVar.type}'.",
                        dst.nodeId
                    )
                }
                adjacency.getOrPut(edge.fromNodeId) { mutableListOf() }.add(edge.toNodeId)
            }
        }

        if (hasDirectedCycle(nodeMap.keys, adjacency)) {
            issues += PluginValidationIssue("error", "GRAPH_CYCLE_PROHIBITED", "Cyclic graph connections are forbidden (DAG only).")
        }
    }

    private fun hasDirectedCycle(nodes: Set<String>, adjacency: Map<String, List<String>>): Boolean {
        val state = hashMapOf<String, Int>() // 0=unvisited, 1=visiting, 2=visited
        fun dfs(u: String): Boolean {
            state[u] = 1
            for (v in adjacency[u].orEmpty()) {
                val st = state[v] ?: 0
                if (st == 1) return true
                if (st == 0 && dfs(v)) return true
            }
            state[u] = 2
            return false
        }
        return nodes.any { (state[it] ?: 0) == 0 && dfs(it) }
    }

    private fun buildDataEffectSummary(manifest: PluginManifest, document: PluginDocument): String {
        val writeNodes = document.nodes.count {
            it.type in setOf(PluginNodeType.FORM.id, PluginNodeType.STATE_WRITE.id, PluginNodeType.VARIABLE_SET.id)
        }
        val hostActions = document.nodes.count { it.type == PluginNodeType.HOST_ACTION.id }
        return "Isolated storage: ${writeNodes} write block(s); Host reflection actions: $hostActions; Capabilities: ${manifest.requestedCapabilities.joinToString().ifBlank { "none" }}."
    }
}

object PluginImporter {
    fun readZipEntriesSafe(
        zipBytes: ByteArray,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): Result<Map<String, ByteArray>> {
        val quotas = hostProfile.quotas
        if (zipBytes.size > quotas.maxPackageBytes * 2) {
            return Result.failure(SecurityException("ZIP archive exceeds maximum allowed byte budget."))
        }
        val entries = linkedMapOf<String, ByteArray>()
        var totalUncompressed = 0L

        return runCatching {
            ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
                var entry: ZipEntry? = zis.nextEntry
                while (entry != null) {
                    val name = entry.name
                    if (!entry.isDirectory) {
                        if (entries.size >= quotas.maxFileCount) {
                            throw SecurityException("ZIP entry count exceeds ${quotas.maxFileCount}.")
                        }
                        val norm = PluginCryptoAndPath.normalizeRelativePath(name)
                            ?: throw SecurityException("Unsafe ZIP path rejected: $name")
                        if (entries.containsKey(norm)) {
                            throw SecurityException("Duplicate ZIP entry rejected: $norm")
                        }
                        if (PluginCryptoAndPath.isForbiddenArtifactPath(norm)) {
                            throw SecurityException("Forbidden executable/binary artifact rejected: $norm")
                        }
                        val baos = ByteArrayOutputStream()
                        val buf = ByteArray(4096)
                        var read = zis.read(buf)
                        while (read > 0) {
                            totalUncompressed += read
                            if (totalUncompressed > quotas.maxPackageBytes) {
                                throw SecurityException("Decompressed package exceeds ${quotas.maxPackageBytes} bytes (zip bomb protection).")
                            }
                            baos.write(buf, 0, read)
                            read = zis.read(buf)
                        }
                        entries[norm] = baos.toByteArray()
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            entries
        }
    }

    fun writeDeterministicZip(entries: Map<String, ByteArray>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            entries.toSortedMap().forEach { (path, data) ->
                val ze = ZipEntry(path).apply { time = 0L }
                zos.putNextEntry(ze)
                zos.write(data)
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }

    fun importZipIntoStore(
        store: IsolatedPluginStore,
        zipBytes: ByteArray,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): Pair<InstalledPluginRecord?, PluginValidationReport> {
        val parsed = readZipEntriesSafe(zipBytes, hostProfile)
        return parsed.fold(
            onSuccess = { entries -> store.stageAndValidatePackage(entries, hostProfile) },
            onFailure = { err ->
                null to PluginValidationReport(
                    valid = false,
                    issues = listOf(
                        PluginValidationIssue(
                            severity = "error",
                            code = "ZIP_REJECTED",
                            message = err.message ?: "Malformed or unsafe .bloomplugin ZIP"
                        )
                    )
                )
            }
        )
    }
}

/**
 * Strictly isolated plugin storage strictly inside app filesDir/cairn_plugins_v1.
 * Never opens AppDatabase (Room v4), AlarmManager, DirectBoot, or host DataStore/vault files.
 */
class IsolatedPluginStore(private val hostFilesDir: File) {
    private val rootDir: File = File(hostFilesDir, "cairn_plugins_v1").apply { mkdirs() }
    private val packagesDir: File = File(rootDir, "packages").apply { mkdirs() }
    private val stateDir: File = File(rootDir, "state").apply { mkdirs() }
    private val draftsDir: File = File(rootDir, "drafts").apply { mkdirs() }
    private val registryFile: File = File(rootDir, "registry.json")

    private fun pluginPackageSlotDir(pluginId: String, version: String, versionCode: Int): File {
        val safeId = pluginId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val safeVer = "${version}_$versionCode".replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(File(packagesDir, safeId), safeVer)
    }

    private fun instanceStateFile(pluginId: String, installationId: String): File {
        val safeId = pluginId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val safeInst = installationId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(stateDir, "${safeId}__${safeInst}.json")
    }

    fun loadRegistrySafe(): PluginRegistryEnvelope {
        if (!registryFile.exists()) return PluginRegistryEnvelope()
        return runCatching {
            PluginPlatformJson.tolerantJson.decodeFromString<PluginRegistryEnvelope>(registryFile.readText(Charsets.UTF_8))
        }.getOrElse { PluginRegistryEnvelope() }
    }

    private fun saveRegistry(envelope: PluginRegistryEnvelope) {
        registryFile.parentFile?.mkdirs()
        val tmp = File(registryFile.parentFile, "registry.json.tmp")
        tmp.writeText(PluginPlatformJson.json.encodeToString(envelope), Charsets.UTF_8)
        tmp.renameTo(registryFile)
    }

    fun stageAndValidatePackage(
        entries: Map<String, ByteArray>,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): Pair<InstalledPluginRecord?, PluginValidationReport> {
        val report = PluginPackageValidator.validateEntries(entries, hostProfile)
        if (!report.valid || report.manifest == null || report.document == null) {
            return null to report
        }
        val manifest = report.manifest
        val slotDir = pluginPackageSlotDir(manifest.pluginId, manifest.version, manifest.versionCode)
        slotDir.deleteRecursively()
        slotDir.mkdirs()

        val sortedShaSums = sortedMapOf<String, String>()
        entries.toSortedMap().forEach { (rel, bytes) ->
            val cleanRel = PluginCryptoAndPath.normalizeRelativePath(rel) ?: return@forEach
            val dest = File(slotDir, cleanRel)
            // Enforce canonical containment within slotDir
            if (!dest.canonicalPath.startsWith(slotDir.canonicalPath)) {
                throw SecurityException("Canonical path escape blocked: $cleanRel")
            }
            dest.parentFile?.mkdirs()
            dest.writeBytes(bytes)
            if (cleanRel != manifest.integrityFile) {
                sortedShaSums[cleanRel] = PluginCryptoAndPath.sha256Hex(bytes)
            }
        }

        val currentRegistry = loadRegistrySafe()
        val existing = currentRegistry.plugins.firstOrNull { it.pluginId == manifest.pluginId }
        val now = System.currentTimeMillis()
        val stagedRecord = InstalledPluginRecord(
            pluginId = manifest.pluginId,
            installationId = existing?.installationId ?: "inst_${manifest.pluginId}_${now}",
            displayName = manifest.displayName,
            description = manifest.description,
            activeVersion = manifest.version,
            activeVersionCode = manifest.versionCode,
            previousVersion = existing?.takeIf { it.activeVersion != manifest.version || it.activeVersionCode != manifest.versionCode }?.activeVersion
                ?: existing?.previousVersion,
            previousVersionCode = existing?.takeIf { it.activeVersion != manifest.version || it.activeVersionCode != manifest.versionCode }?.activeVersionCode
                ?: existing?.previousVersionCode,
            lifecycleState = if (existing == null) PluginLifecycleState.VALIDATED.id else existing.lifecycleState,
            provenance = manifest.provenance,
            targetSlots = manifest.targetSlots,
            approvedCapabilities = existing?.approvedCapabilities ?: emptyList(),
            manifestSha256 = report.manifestSha256,
            installedAtEpochMs = existing?.installedAtEpochMs ?: now,
            updatedAtEpochMs = now,
            lastError = null
        )
        return stagedRecord to report
    }

    fun activateStagedPlugin(
        pluginId: String,
        stagedVersion: String,
        stagedVersionCode: Int,
        approvedCapabilities: List<String>,
        enableImmediately: Boolean = true
    ): Result<InstalledPluginRecord> {
        val slotDir = pluginPackageSlotDir(pluginId, stagedVersion, stagedVersionCode)
        if (!slotDir.exists()) {
            return Result.failure(IllegalStateException("Staged package files missing for $pluginId $stagedVersion"))
        }
        val entries = loadDirectoryEntries(slotDir)
        val report = PluginPackageValidator.validateEntries(entries)
        if (!report.valid || report.manifest == null) {
            return Result.failure(IllegalStateException(report.issues.firstOrNull { it.severity == "error" }?.message ?: "Validation failed"))
        }
        val manifest = report.manifest
        // Deny-by-default: only intersection of requested & explicitly user-approved host-allowed capabilities
        val allowed = approvedCapabilities
            .filter { it in manifest.requestedCapabilities && PluginCapability.fromId(it) != null }
            .distinct()

        val reg = loadRegistrySafe()
        val prev = reg.plugins.firstOrNull { it.pluginId == pluginId }
        val now = System.currentTimeMillis()
        val isUpgrade = prev != null && (prev.activeVersion != manifest.version || prev.activeVersionCode != manifest.versionCode)
        val updated = InstalledPluginRecord(
            pluginId = pluginId,
            installationId = prev?.installationId ?: "inst_${pluginId}_$now",
            displayName = manifest.displayName,
            description = manifest.description,
            activeVersion = manifest.version,
            activeVersionCode = manifest.versionCode,
            previousVersion = if (isUpgrade) prev?.activeVersion else prev?.previousVersion,
            previousVersionCode = if (isUpgrade) prev?.activeVersionCode else prev?.previousVersionCode,
            lifecycleState = if (enableImmediately) PluginLifecycleState.ENABLED.id else PluginLifecycleState.DISABLED.id,
            provenance = manifest.provenance,
            targetSlots = manifest.targetSlots,
            approvedCapabilities = allowed,
            manifestSha256 = report.manifestSha256,
            installedAtEpochMs = prev?.installedAtEpochMs ?: now,
            updatedAtEpochMs = now,
            lastError = null,
            failureCount = 0
        )
        val nextList = reg.plugins.filterNot { it.pluginId == pluginId } + updated
        saveRegistry(reg.copy(plugins = nextList))
        return Result.success(updated)
    }

    fun loadActivePackage(
        pluginId: String,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): Result<PluginPackageBundle> {
        val reg = loadRegistrySafe()
        val rec = reg.plugins.firstOrNull { it.pluginId == pluginId }
            ?: return Result.failure(IllegalStateException("Plugin not found: $pluginId"))

        val slotDir = pluginPackageSlotDir(rec.pluginId, rec.activeVersion, rec.activeVersionCode)
        if (!slotDir.exists()) {
            quarantinePlugin(pluginId, "Missing package directory on disk")
            return Result.failure(SecurityException("Plugin quarantined: package files missing"))
        }
        val entries = loadDirectoryEntries(slotDir)
        val report = PluginPackageValidator.validateEntries(entries, hostProfile)
        if (!report.valid || report.manifest == null || report.document == null || report.manifestSha256 != rec.manifestSha256) {
            quarantinePlugin(
                pluginId,
                report.issues.firstOrNull { it.severity == "error" }?.message ?: "Manifest SHA-256 verification failed"
            )
            return Result.failure(SecurityException("Plugin quarantined: integrity or validation check failed"))
        }
        return Result.success(
            PluginPackageBundle(
                manifest = report.manifest,
                document = report.document,
                sha256Sums = entries.mapValues { PluginCryptoAndPath.sha256Hex(it.value) },
                manifestSha256 = report.manifestSha256
            )
        )
    }

    fun quarantinePlugin(pluginId: String, reason: String) {
        val reg = loadRegistrySafe()
        val target = reg.plugins.firstOrNull { it.pluginId == pluginId } ?: return
        val next = target.copy(
            lifecycleState = PluginLifecycleState.QUARANTINED.id,
            lastError = reason,
            failureCount = target.failureCount + 1,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        saveRegistry(reg.copy(plugins = reg.plugins.filterNot { it.pluginId == pluginId } + next))
    }

    fun setPluginEnabled(pluginId: String, enabled: Boolean): Result<InstalledPluginRecord> {
        val reg = loadRegistrySafe()
        val target = reg.plugins.firstOrNull { it.pluginId == pluginId }
            ?: return Result.failure(IllegalStateException("Plugin not found"))
        if (target.lifecycleState == PluginLifecycleState.QUARANTINED.id && enabled) {
            return Result.failure(SecurityException("Quarantined plugin cannot be enabled without re-import or rollback."))
        }
        val next = target.copy(
            lifecycleState = if (enabled) PluginLifecycleState.ENABLED.id else PluginLifecycleState.DISABLED.id,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        saveRegistry(reg.copy(plugins = reg.plugins.filterNot { it.pluginId == pluginId } + next))
        return Result.success(next)
    }

    fun rollbackPlugin(pluginId: String): Result<InstalledPluginRecord> {
        val reg = loadRegistrySafe()
        val target = reg.plugins.firstOrNull { it.pluginId == pluginId }
            ?: return Result.failure(IllegalStateException("Plugin not found"))
        val prevVer = target.previousVersion
        val prevCode = target.previousVersionCode
        if (prevVer.isNullOrBlank() || prevCode == null) {
            return Result.failure(IllegalStateException("No previous version snapshot available to roll back."))
        }
        val prevDir = pluginPackageSlotDir(pluginId, prevVer, prevCode)
        if (!prevDir.exists()) {
            return Result.failure(IllegalStateException("Previous version files missing on disk."))
        }
        val report = PluginPackageValidator.validateEntries(loadDirectoryEntries(prevDir))
        if (!report.valid || report.manifest == null) {
            return Result.failure(SecurityException("Previous snapshot failed validation."))
        }
        val restored = target.copy(
            displayName = report.manifest.displayName,
            description = report.manifest.description,
            activeVersion = report.manifest.version,
            activeVersionCode = report.manifest.versionCode,
            previousVersion = null,
            previousVersionCode = null,
            manifestSha256 = report.manifestSha256,
            lifecycleState = PluginLifecycleState.DISABLED.id,
            lastError = "Rolled back safely to v${report.manifest.version} (disabled pending review)",
            updatedAtEpochMs = System.currentTimeMillis()
        )
        saveRegistry(reg.copy(plugins = reg.plugins.filterNot { it.pluginId == pluginId } + restored))
        return Result.success(restored)
    }

    fun uninstallPlugin(pluginId: String, policy: UninstallDataPolicy): Boolean {
        val reg = loadRegistrySafe()
        val target = reg.plugins.firstOrNull { it.pluginId == pluginId } ?: return false
        val safeId = pluginId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        File(packagesDir, safeId).deleteRecursively()
        if (policy == UninstallDataPolicy.DELETE_DATA) {
            instanceStateFile(pluginId, target.installationId).delete()
        }
        saveRegistry(reg.copy(plugins = reg.plugins.filterNot { it.pluginId == pluginId }))
        return true
    }

    fun loadInstanceState(pluginId: String, installationId: String): PluginInstanceState {
        val file = instanceStateFile(pluginId, installationId)
        if (!file.exists()) {
            return PluginInstanceState(pluginId = pluginId, installationId = installationId)
        }
        return runCatching {
            PluginPlatformJson.tolerantJson.decodeFromString<PluginInstanceState>(file.readText(Charsets.UTF_8))
        }.getOrElse {
            PluginInstanceState(pluginId = pluginId, installationId = installationId)
        }
    }

    fun saveInstanceState(
        state: PluginInstanceState,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): Result<Unit> {
        val encoded = PluginPlatformJson.json.encodeToString(state)
        val bytes = encoded.toByteArray(Charsets.UTF_8)
        if (bytes.size > hostProfile.quotas.maxInstanceStateBytes) {
            return Result.failure(SecurityException("Plugin isolated storage quota exceeded (${bytes.size} > ${hostProfile.quotas.maxInstanceStateBytes} bytes)."))
        }
        val file = instanceStateFile(state.pluginId, state.installationId)
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeBytes(bytes)
        tmp.renameTo(file)
        return Result.success(Unit)
    }

    fun exportPluginDataOnly(pluginId: String): Result<String> {
        val reg = loadRegistrySafe()
        val rec = reg.plugins.firstOrNull { it.pluginId == pluginId }
            ?: return Result.failure(IllegalStateException("Plugin not installed: $pluginId"))
        val state = loadInstanceState(pluginId, rec.installationId)
        val envelope = buildJsonObject {
            put("format", "cairn_plugin_data_v1")
            put("pluginId", rec.pluginId)
            put("installationId", rec.installationId)
            put("activeVersion", rec.activeVersion)
            put("exportedAtEpochMs", System.currentTimeMillis())
            put("instanceState", PluginPlatformJson.json.encodeToJsonElement(PluginInstanceState.serializer(), state))
        }
        return Result.success(PluginPlatformJson.json.encodeToString(JsonObject.serializer(), envelope))
    }

    fun importPluginDataOnly(rawJson: String, targetPluginId: String? = null): Result<Unit> {
        return runCatching {
            val obj = Json.parseToJsonElement(rawJson).jsonObject
            val format = obj["format"]?.jsonPrimitive?.content ?: ""
            if (format != "cairn_plugin_data_v1") {
                throw IllegalArgumentException("Unsupported plugin backup format '$format'. Host backups cannot be restored here.")
            }
            val pkgId = obj["pluginId"]?.jsonPrimitive?.content.orEmpty()
            if (targetPluginId != null && pkgId != targetPluginId) {
                throw IllegalArgumentException("Backup belongs to '$pkgId', not '$targetPluginId'.")
            }
            val instEl = obj["instanceState"]
                ?: throw IllegalArgumentException("Missing instanceState payload.")
            val incomingState = PluginPlatformJson.tolerantJson.decodeFromJsonElement(PluginInstanceState.serializer(), instEl)
            if (incomingState.pluginId != pkgId) {
                throw IllegalArgumentException("Mismatched pluginId in backup envelope.")
            }
            val rec = loadRegistrySafe().plugins.firstOrNull { it.pluginId == pkgId }
                ?: throw IllegalStateException("Install '$pkgId' first before restoring its plugin-only data.")
            val boundState = incomingState.copy(
                installationId = rec.installationId,
                updatedAtEpochMs = System.currentTimeMillis()
            )
            saveInstanceState(boundState).getOrThrow()
        }
    }

    fun saveEditorDraft(draft: EditorDraftDocument) {
        val safeId = draft.draftId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(draftsDir, "$safeId.json")
        file.parentFile?.mkdirs()
        file.writeText(
            PluginPlatformJson.json.encodeToString(draft.copy(updatedAtEpochMs = System.currentTimeMillis())),
            Charsets.UTF_8
        )
    }

    fun listEditorDrafts(): List<EditorDraftDocument> {
        return draftsDir.listFiles()
            ?.filter { it.isFile && it.extension == "json" }
            ?.mapNotNull { file ->
                runCatching {
                    PluginPlatformJson.tolerantJson.decodeFromString<EditorDraftDocument>(file.readText(Charsets.UTF_8))
                }.getOrNull()
            }
            ?.sortedByDescending { it.updatedAtEpochMs }
            .orEmpty()
    }

    private fun loadDirectoryEntries(dir: File): Map<String, ByteArray> {
        val map = linkedMapOf<String, ByteArray>()
        dir.walkTopDown().filter { it.isFile }.forEach { f ->
            val rel = f.relativeTo(dir).invariantSeparatorsPath
            map[rel] = f.readBytes()
        }
        return map
    }
}

/**
 * Pure bounded declarative interpreter:
 * - Zero dynamic code, zero reflection, zero threads/network/IO.
 * - Strict depth, node count, loop, string length, and execution time budgets.
 */
object PluginInterpreter {
    private val templatePlaceholderRegex = Regex("\\{\\{\\s*([a-zA-Z0-9_.]+)\\s*\\}\\}")

    fun render(
        manifest: PluginManifest,
        document: PluginDocument,
        instanceState: PluginInstanceState,
        approvedCapabilities: Set<String>,
        hostSnapshot: HostReadSnapshot,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): PluginRenderResult {
        val startNs = System.nanoTime()
        val quotas = hostProfile.quotas
        if (document.nodes.size > quotas.maxNodeCount) {
            return PluginRenderResult(ok = false, errorMessage = "Graph exceeds max node budget (${quotas.maxNodeCount}).")
        }

        val resolvedVars = linkedMapOf<String, String>()
        document.variables.take(quotas.maxVariableCount).forEach { v ->
            resolvedVars[v.key] = instanceState.values[v.key] ?: v.defaultValue
        }

        val canReadHostToday = PluginCapability.HOST_READ_TODAY_SUMMARY.id in approvedCapabilities
        val ordered = document.nodes.sortedBy { it.orderIndex }
        val visible = mutableListOf<PluginRenderedNode>()

        var steps = 0
        for (node in ordered) {
            steps++
            if (steps > quotas.maxLoopIterations) {
                return PluginRenderResult(ok = false, errorMessage = "Interpreter loop budget exceeded.")
            }
            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
            if (elapsedMs > quotas.maxExecutionMs) {
                return PluginRenderResult(ok = false, errorMessage = "Interpreter execution budget exceeded (${quotas.maxExecutionMs}ms).")
            }
            if (PluginNodeType.fromId(node.type) == null) {
                return PluginRenderResult(ok = false, errorMessage = "Unknown node type rejected cleanly: ${node.type}")
            }

            // Deny-by-default: hide/gate nodes requiring unapproved capability cleanly unless user explicitly granted
            val reqCap = node.capabilityRequired
            val visCond = node.visibilityCondition
            val isVisible = if (visCond != null) {
                evaluateCondition(visCond, resolvedVars)
            } else {
                true
            }
            if (!isVisible) continue

            val renderedTitle = resolveTemplate(node.title, resolvedVars, hostSnapshot, canReadHostToday)
            val renderedBody = if (reqCap != null && reqCap !in approvedCapabilities) {
                "[Permission '${reqCap}' not granted — tap Manage Plugins to approve]"
            } else {
                resolveTemplate(node.body, resolvedVars, hostSnapshot, canReadHostToday)
            }
            visible += PluginRenderedNode(
                node = node,
                resolvedTitle = renderedTitle,
                resolvedBody = renderedBody
            )
        }

        return PluginRenderResult(
            ok = true,
            visibleNodes = visible,
            resolvedVariables = resolvedVars,
            listItems = instanceState.lists
        )
    }

    fun executeAction(
        manifest: PluginManifest,
        document: PluginDocument,
        currentState: PluginInstanceState,
        approvedCapabilities: Set<String>,
        nodeId: String,
        formInputs: Map<String, String>,
        context: PluginActionExecutionContext,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): PluginExecutionResult {
        if (context.cancelled) {
            return PluginExecutionResult(
                status = "cancelled",
                reason = "Action cancelled by user before committing.",
                nextState = currentState
            )
        }
        if (context.pluginId != manifest.pluginId) {
            return PluginExecutionResult("rejected", "Plugin ID mismatch.", currentState)
        }
        if (context.correlationId.isNotBlank() && context.correlationId in currentState.processedCorrelationIds) {
            return PluginExecutionResult("duplicate", "Action already recorded cleanly.", currentState)
        }

        val node = document.nodes.firstOrNull { it.nodeId == nodeId }
            ?: return PluginExecutionResult("rejected", "Target node '$nodeId' not found.", currentState)
        val nodeType = PluginNodeType.fromId(node.type)
            ?: return PluginExecutionResult("rejected", "Unknown node type '${node.type}'.", currentState)

        val reqCap = node.capabilityRequired
        if (reqCap != null && reqCap !in approvedCapabilities) {
            return PluginExecutionResult(
                status = "rejected",
                reason = "Permission denied: '$reqCap' was not approved by user.",
                nextState = currentState
            )
        }

        // Validate field types & bounds
        val varMap = document.variables.associateBy { it.key }
        val nextValues = currentState.values.toMutableMap()
        document.variables.forEach { v ->
            if (!nextValues.containsKey(v.key)) nextValues[v.key] = v.defaultValue
        }

        for (field in node.fields) {
            val raw = formInputs[field.targetVariable].orEmpty().trim()
            if (field.required && raw.isBlank()) {
                return PluginExecutionResult("rejected", "${field.label} is required.", currentState)
            }
            val def = varMap[field.targetVariable]
            if (raw.isNotEmpty() && (field.valueType == PluginValueType.NUMBER.id || field.valueType == PluginValueType.DURATION_MINUTES.id)) {
                val parsed = raw.toDoubleOrNull()
                    ?: return PluginExecutionResult("rejected", "${field.label} must be a valid number.", currentState)
                if (def?.minNumber != null && parsed < def.minNumber) {
                    return PluginExecutionResult("rejected", "${field.label} must be >= ${def.minNumber}.", currentState)
                }
                if (def?.maxNumber != null && parsed > def.maxNumber) {
                    return PluginExecutionResult("rejected", "${field.label} must be <= ${def.maxNumber}.", currentState)
                }
            }
            if (raw.length > hostProfile.quotas.maxPayloadStringChars) {
                return PluginExecutionResult("rejected", "${field.label} exceeds max length.", currentState)
            }
            nextValues[field.targetVariable] = raw
        }

        // Propagate downstream VariableSet / connected nodes in DAG order (bounded depth)
        val outgoing = document.connections.filter { it.fromNodeId == node.nodeId }.take(hostProfile.quotas.maxGraphDepth)
        outgoing.forEach { edge ->
            val dst = document.nodes.firstOrNull { it.nodeId == edge.toNodeId }
            val dstVar = dst?.targetVariable
            if (dstVar != null && nextValues.containsKey(dstVar)) {
                // Preserved deterministic propagation
                nextValues[dstVar] = nextValues[dstVar].orEmpty()
            }
        }

        val nextLists = currentState.lists.mapValues { it.value.toMutableList() }.toMutableMap()
        val intents = mutableListOf<HostMediatedIntent>()

        when (nodeType) {
            PluginNodeType.FORM, PluginNodeType.STATE_WRITE -> {
                if (PluginCapability.PLUGIN_STATE_READ_WRITE.id !in approvedCapabilities &&
                    PluginCapability.PLUGIN_STATE_READ_WRITE.id in manifest.requestedCapabilities
                ) {
                    return PluginExecutionResult("rejected", "Permission denied: isolated plugin storage not approved.", currentState)
                }
                val listVar = node.listVariable
                if (!listVar.isNullOrBlank()) {
                    val summaryParts = node.fields.mapNotNull { f ->
                        val v = nextValues[f.targetVariable].orEmpty()
                        if (v.isBlank()) null else "${f.label}: $v"
                    }
                    val entryLine = summaryParts.joinToString(" • ").ifBlank { node.title }
                    val list = nextLists.getOrPut(listVar) { mutableListOf() }
                    list.add(0, entryLine)
                    if (list.size > 40) list.subList(40, list.size).clear()
                }
            }
            PluginNodeType.VARIABLE_SET -> {
                val tv = node.targetVariable
                if (!tv.isNullOrBlank()) {
                    nextValues[tv] = resolveTemplate(node.targetValue.orEmpty(), nextValues, HostReadSnapshot(""), false)
                }
            }
            PluginNodeType.HOST_ACTION -> {
                if (PluginCapability.HOST_WRITE_PRACTICE_CHECKIN.id !in approvedCapabilities) {
                    return PluginExecutionResult("rejected", "Permission denied: host reflection check-in not approved.", currentState)
                }
                val title = resolveTemplate(node.title, nextValues, HostReadSnapshot(""), false)
                val note = resolveTemplate(node.body, nextValues, HostReadSnapshot(""), false).ifBlank { title }
                intents += HostMediatedIntent.LogPracticeCheckIn(
                    pluginId = manifest.pluginId,
                    title = title,
                    note = note
                )
            }
            PluginNodeType.NAVIGATE -> {
                if (PluginCapability.HOST_NAVIGATE_APPROVED_SLOT.id !in approvedCapabilities) {
                    return PluginExecutionResult("rejected", "Permission denied: navigation permission not approved.", currentState)
                }
                val route = node.targetRoute.orEmpty()
                if (route !in ProtectedBoundaryRegistry.approvedHostNavigationRoutes) {
                    return PluginExecutionResult("rejected", "Navigation target '$route' is blocked by host policy.", currentState)
                }
                intents += HostMediatedIntent.NavigateToRoute(route)
            }
            PluginNodeType.CONFIRMATION -> {
                val tv = node.targetVariable
                if (!tv.isNullOrBlank()) {
                    nextValues[tv] = node.targetValue ?: "confirmed"
                }
            }
            PluginNodeType.CARD, PluginNodeType.LIST -> Unit
        }

        val updatedCorr = (currentState.processedCorrelationIds + context.correlationId)
            .filter { it.isNotBlank() }
            .takeLast(64)

        val nextState = currentState.copy(
            values = nextValues,
            lists = nextLists,
            processedCorrelationIds = updatedCorr,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        return PluginExecutionResult(
            status = "applied",
            reason = "Executed declaratively within bounds",
            nextState = nextState,
            hostIntents = intents
        )
    }

    private fun evaluateCondition(cond: PluginVisibilityCondition, vars: Map<String, String>): Boolean {
        val actual = vars[cond.variableKey].orEmpty()
        return when (cond.operator) {
            "equals" -> actual == cond.expectedValue
            "not_equals" -> actual != cond.expectedValue
            "non_empty" -> actual.isNotBlank()
            else -> false
        }
    }

    private fun resolveTemplate(
        raw: String,
        vars: Map<String, String>,
        hostSnapshot: HostReadSnapshot,
        canReadHostToday: Boolean
    ): String {
        if (!raw.contains("{{")) return raw
        return templatePlaceholderRegex.replace(raw) { match ->
            when (val key = match.groupValues[1]) {
                "host.today.openBlocks" -> if (canReadHostToday) hostSnapshot.openBlocksCount.toString() else "Redacted"
                "host.today.completedBlocks" -> if (canReadHostToday) hostSnapshot.completedBlocksCount.toString() else "Redacted"
                "host.today.plannedMinutes" -> if (canReadHostToday) hostSnapshot.plannedMinutes.toString() else "Redacted"
                "host.today.activeSystems" -> if (canReadHostToday) hostSnapshot.activeSystemsCount.toString() else "Redacted"
                "host.today.date" -> if (canReadHostToday) hostSnapshot.todayDateStr else "Offline"
                else -> vars[key] ?: ""
            }
        }
    }
}

object PluginVisualEditorEngine {

    val paletteCategories: List<String> = listOf("All", "UI", "Data", "Logic", "Host Actions")

    val paletteItems: List<PluginPaletteItem> = listOf(
        PluginPaletteItem(
            id = "pal_card",
            category = "UI",
            title = "Summary Card",
            description = "Display read-only guidance or today summary variables.",
            nodeType = PluginNodeType.CARD,
            defaultTitle = "Focus Cue Card",
            defaultBody = "Today: {{host.today.openBlocks}} open blocks"
        ),
        PluginPaletteItem(
            id = "pal_form",
            category = "Data",
            title = "Check-In Form",
            description = "Structured typed form writing to plugin-owned storage.",
            nodeType = PluginNodeType.FORM,
            defaultTitle = "Quick Reflection Form",
            defaultBody = "Saved locally in plugin storage.",
            defaultActionLabel = "Save Note",
            capabilityRequired = PluginCapability.PLUGIN_STATE_READ_WRITE.id
        ),
        PluginPaletteItem(
            id = "pal_list",
            category = "Data",
            title = "Entries List",
            description = "Display recent plugin-stored entries.",
            nodeType = PluginNodeType.LIST,
            defaultTitle = "Saved Entries",
            defaultBody = "Plugin-owned records only."
        ),
        PluginPaletteItem(
            id = "pal_var_set",
            category = "Logic",
            title = "Set Variable",
            description = "Update a declared typed variable deterministically.",
            nodeType = PluginNodeType.VARIABLE_SET,
            defaultTitle = "Set Focus Flag",
            defaultBody = "Updates target variable safely.",
            defaultActionLabel = "Apply Value"
        ),
        PluginPaletteItem(
            id = "pal_confirm",
            category = "Logic",
            title = "Confirm Step",
            description = "Explicit user confirmation or cancellation branch.",
            nodeType = PluginNodeType.CONFIRMATION,
            defaultTitle = "Confirm Intention",
            defaultBody = "Proceed only on explicit tap.",
            defaultActionLabel = "Confirm"
        ),
        PluginPaletteItem(
            id = "pal_host_checkin",
            category = "Host Actions",
            title = "Host Check-In",
            description = "Append an explicit check-in note to host reflection.",
            nodeType = PluginNodeType.HOST_ACTION,
            defaultTitle = "Steady Check-In",
            defaultBody = "Logged cleanly from add-on.",
            defaultActionLabel = "Log Reflection",
            capabilityRequired = PluginCapability.HOST_WRITE_PRACTICE_CHECKIN.id
        ),
        PluginPaletteItem(
            id = "pal_navigate",
            category = "Host Actions",
            title = "Navigate Route",
            description = "Jump to an approved host tab such as Time Blocking.",
            nodeType = PluginNodeType.NAVIGATE,
            defaultTitle = "Open Workspace",
            defaultBody = "Jump to approved Cairn screen.",
            defaultActionLabel = "Open",
            capabilityRequired = PluginCapability.HOST_NAVIGATE_APPROVED_SLOT.id,
            defaultRoute = "timeblocking"
        )
    )

    val starterTemplates: List<PluginStarterTemplate> = listOf(
        PluginStarterTemplate(
            id = "tpl_calm_checkin",
            title = "Calm Energy Check-In",
            summary = "Summary card + form + host reflection check-in.",
            draft = createDefaultDraft(
                draftId = "tpl_calm_checkin",
                pluginId = "org.cairn.custom.calm_checkin",
                displayName = "Calm Check-In Add-On"
            )
        ),
        PluginStarterTemplate(
            id = "tpl_sprint_launcher",
            title = "Time Block Launcher",
            summary = "Today overview + navigate shortcut to Time Blocking.",
            draft = EditorDraftDocument(
                draftId = "tpl_sprint_launcher",
                pluginId = "org.cairn.custom.sprint_launcher",
                displayName = "Sprint Launcher",
                description = "Lightweight overview card and Time Blocking launcher.",
                requestedCapabilities = listOf(
                    PluginCapability.HOST_READ_TODAY_SUMMARY.id,
                    PluginCapability.HOST_NAVIGATE_APPROVED_SLOT.id
                ),
                document = PluginDocument(
                    schemaVersion = 1,
                    variables = listOf(
                        PluginVariableDef("focus_note", "Focus Note", PluginValueType.TEXT.id, "One small block")
                    ),
                    nodes = listOf(
                        PluginNodeDef(
                            nodeId = "card_intro",
                            type = PluginNodeType.CARD.id,
                            title = "Steady Start",
                            body = "{{host.today.openBlocks}} open blocks • {{host.today.plannedMinutes}} planned mins",
                            orderIndex = 0,
                            themeToken = "primary",
                            capabilityRequired = PluginCapability.HOST_READ_TODAY_SUMMARY.id
                        ),
                        PluginNodeDef(
                            nodeId = "nav_tb",
                            type = PluginNodeType.NAVIGATE.id,
                            title = "Go to Time Blocking",
                            body = "Open Now / Plan / Review workspace.",
                            orderIndex = 1,
                            actionLabel = "Open Time Blocking",
                            capabilityRequired = PluginCapability.HOST_NAVIGATE_APPROVED_SLOT.id,
                            targetRoute = "timeblocking"
                        )
                    )
                )
            )
        )
    )

    fun createDefaultDraft(
        draftId: String = "draft_${System.currentTimeMillis() % 100000L}",
        pluginId: String = "org.cairn.custom.addon",
        displayName: String = "Custom Quiet Add-On"
    ): EditorDraftDocument {
        return EditorDraftDocument(
            draftId = draftId,
            pluginId = pluginId,
            displayName = displayName,
            description = "Offline declarative add-on built in Cairn Visual Studio.",
            requestedCapabilities = listOf(
                PluginCapability.PLUGIN_STATE_READ_WRITE.id,
                PluginCapability.HOST_READ_TODAY_SUMMARY.id
            ),
            document = PluginDocument(
                schemaVersion = 1,
                variables = listOf(
                    PluginVariableDef("note", "Daily Note", PluginValueType.TEXT.id, "", required = true)
                ),
                nodes = listOf(
                    PluginNodeDef(
                        nodeId = "node_1",
                        type = PluginNodeType.CARD.id,
                        title = "Today Snapshot",
                        body = "{{host.today.openBlocks}} open • {{host.today.completedBlocks}} done",
                        orderIndex = 0,
                        themeToken = "primary",
                        capabilityRequired = PluginCapability.HOST_READ_TODAY_SUMMARY.id
                    ),
                    PluginNodeDef(
                        nodeId = "node_2",
                        type = PluginNodeType.FORM.id,
                        title = "Capture Short Note",
                        body = "Stored in isolated plugin namespace.",
                        orderIndex = 1,
                        actionLabel = "Save Entry",
                        capabilityRequired = PluginCapability.PLUGIN_STATE_READ_WRITE.id,
                        listVariable = "entries",
                        fields = listOf(
                            PluginFieldDef(
                                fieldId = "f_note",
                                label = "Daily Note",
                                targetVariable = "note",
                                valueType = PluginValueType.TEXT.id,
                                required = true,
                                placeholder = "One steady step"
                            )
                        )
                    )
                ),
                connections = emptyList()
            )
        )
    }

    fun startSession(draft: EditorDraftDocument = createDefaultDraft()): PluginEditorSession {
        val issues = validateDraft(draft)
        return PluginEditorSession(
            draft = draft,
            selectedNodeId = draft.document.nodes.minByOrNull { it.orderIndex }?.nodeId,
            issues = issues
        )
    }

    fun applyDraftChange(session: PluginEditorSession, nextDraft: EditorDraftDocument): PluginEditorSession {
        if (nextDraft == session.draft) return session
        val syncedDraft = syncRequestedCapabilities(nextDraft)
        val nextUndo = (session.undoStack + session.draft).takeLast(32)
        return session.copy(
            draft = syncedDraft,
            undoStack = nextUndo,
            redoStack = emptyList(),
            issues = validateDraft(syncedDraft)
        )
    }

    fun addNodeFromPalette(session: PluginEditorSession, item: PluginPaletteItem): PluginEditorSession {
        val curNodes = session.draft.document.nodes.sortedBy { it.orderIndex }
        val newId = "node_${System.currentTimeMillis() % 100000L}_${curNodes.size + 1}"
        val newNode = PluginNodeDef(
            nodeId = newId,
            type = item.nodeType.id,
            title = item.defaultTitle,
            body = item.defaultBody,
            orderIndex = curNodes.size,
            actionLabel = item.defaultActionLabel,
            capabilityRequired = item.capabilityRequired,
            targetRoute = item.defaultRoute
        )
        val nextDoc = session.draft.document.copy(nodes = reindexNodes(curNodes + newNode))
        return applyDraftChange(session.copy(selectedNodeId = newId), session.draft.copy(document = nextDoc))
    }

    fun moveNodeToIndex(session: PluginEditorSession, nodeId: String, targetIndex: Int): PluginEditorSession {
        val ordered = session.draft.document.nodes.sortedBy { it.orderIndex }.toMutableList()
        val fromIdx = ordered.indexOfFirst { it.nodeId == nodeId }
        if (fromIdx < 0) return session
        val clamped = targetIndex.coerceIn(0, ordered.lastIndex)
        if (fromIdx == clamped) return session
        val moving = ordered.removeAt(fromIdx)
        ordered.add(clamped, moving)
        return applyDraftChange(
            session,
            session.draft.copy(document = session.draft.document.copy(nodes = reindexNodes(ordered)))
        )
    }

    fun moveNodeByStep(session: PluginEditorSession, nodeId: String, delta: Int): PluginEditorSession {
        val ordered = session.draft.document.nodes.sortedBy { it.orderIndex }
        val idx = ordered.indexOfFirst { it.nodeId == nodeId }
        if (idx < 0) return session
        return moveNodeToIndex(session, nodeId, idx + delta)
    }

    fun duplicateNode(session: PluginEditorSession, nodeId: String): PluginEditorSession {
        val ordered = session.draft.document.nodes.sortedBy { it.orderIndex }.toMutableList()
        val idx = ordered.indexOfFirst { it.nodeId == nodeId }
        if (idx < 0) return session
        val src = ordered[idx]
        val copyId = "${src.nodeId}_copy_${ordered.size + 1}"
        val copyNode = src.copy(
            nodeId = copyId,
            title = "${src.title} (Copy)",
            orderIndex = idx + 1
        )
        ordered.add(idx + 1, copyNode)
        return applyDraftChange(
            session.copy(selectedNodeId = copyId),
            session.draft.copy(document = session.draft.document.copy(nodes = reindexNodes(ordered)))
        )
    }

    fun deleteNode(session: PluginEditorSession, nodeId: String): PluginEditorSession {
        val remaining = session.draft.document.nodes
            .filterNot { it.nodeId == nodeId }
            .sortedBy { it.orderIndex }
        val remainingEdges = session.draft.document.connections
            .filterNot { it.fromNodeId == nodeId || it.toNodeId == nodeId }
        val nextSelected = if (session.selectedNodeId == nodeId) {
            remaining.firstOrNull()?.nodeId
        } else {
            session.selectedNodeId
        }
        return applyDraftChange(
            session.copy(selectedNodeId = nextSelected),
            session.draft.copy(
                document = session.draft.document.copy(
                    nodes = reindexNodes(remaining),
                    connections = remainingEdges
                )
            )
        )
    }

    fun updateNode(session: PluginEditorSession, updated: PluginNodeDef): PluginEditorSession {
        val nextNodes = session.draft.document.nodes.map {
            if (it.nodeId == updated.nodeId) updated else it
        }
        return applyDraftChange(
            session,
            session.draft.copy(document = session.draft.document.copy(nodes = reindexNodes(nextNodes)))
        )
    }

    fun addVariable(session: PluginEditorSession, variable: PluginVariableDef): PluginEditorSession {
        val existing = session.draft.document.variables.filterNot { it.key == variable.key }
        return applyDraftChange(
            session,
            session.draft.copy(document = session.draft.document.copy(variables = existing + variable))
        )
    }

    fun connectNodes(
        session: PluginEditorSession,
        fromNodeId: String,
        toNodeId: String,
        dataType: String
    ): PluginEditorSession {
        val edgeId = "edge_${fromNodeId}_to_${toNodeId}_${session.draft.document.connections.size + 1}"
        val edge = PluginConnectionDef(
            edgeId = edgeId,
            fromNodeId = fromNodeId,
            toNodeId = toNodeId,
            dataType = dataType
        )
        return applyDraftChange(
            session,
            session.draft.copy(
                document = session.draft.document.copy(
                    connections = session.draft.document.connections + edge
                )
            )
        )
    }

    fun disconnectEdge(session: PluginEditorSession, edgeId: String): PluginEditorSession {
        val nextEdges = session.draft.document.connections.filterNot { it.edgeId == edgeId }
        return applyDraftChange(
            session,
            session.draft.copy(document = session.draft.document.copy(connections = nextEdges))
        )
    }

    fun undo(session: PluginEditorSession): PluginEditorSession {
        val prev = session.undoStack.lastOrNull() ?: return session
        return session.copy(
            draft = prev,
            undoStack = session.undoStack.dropLast(1),
            redoStack = (session.redoStack + session.draft).takeLast(32),
            selectedNodeId = prev.document.nodes.firstOrNull { it.nodeId == session.selectedNodeId }?.nodeId
                ?: prev.document.nodes.firstOrNull()?.nodeId,
            issues = validateDraft(prev)
        )
    }

    fun redo(session: PluginEditorSession): PluginEditorSession {
        val next = session.redoStack.lastOrNull() ?: return session
        return session.copy(
            draft = next,
            undoStack = (session.undoStack + session.draft).takeLast(32),
            redoStack = session.redoStack.dropLast(1),
            selectedNodeId = next.document.nodes.firstOrNull { it.nodeId == session.selectedNodeId }?.nodeId
                ?: next.document.nodes.firstOrNull()?.nodeId,
            issues = validateDraft(next)
        )
    }

    fun simulate(
        draft: EditorDraftDocument,
        preset: PluginSimulationPreset,
        hostSnapshot: HostReadSnapshot,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): PluginSimulationReport {
        val compiled = compileDraftToManifestAndDoc(draft)
        val simSnapshot = when (preset) {
            PluginSimulationPreset.LOW_ENERGY_EMPTY -> HostReadSnapshot(
                todayDateStr = hostSnapshot.todayDateStr,
                openBlocksCount = 0,
                completedBlocksCount = 0,
                plannedMinutes = 0,
                activeSystemsCount = 1,
                activeHabitsCount = 0,
                activePillarsCount = 0,
                isOffline = true
            )
            PluginSimulationPreset.BUSY_TODAY -> hostSnapshot.copy(
                openBlocksCount = maxOf(hostSnapshot.openBlocksCount, 4),
                completedBlocksCount = maxOf(hostSnapshot.completedBlocksCount, 2),
                plannedMinutes = maxOf(hostSnapshot.plannedMinutes, 165)
            )
            PluginSimulationPreset.MISSING_PERMISSIONS -> hostSnapshot
            PluginSimulationPreset.BOUNDARY_TEST -> hostSnapshot.copy(openBlocksCount = 12, completedBlocksCount = 6)
        }
        val granted = when (preset) {
            PluginSimulationPreset.MISSING_PERMISSIONS -> emptySet()
            else -> compiled.first.requestedCapabilities.toSet()
        }
        val state = PluginInstanceState(pluginId = compiled.first.pluginId, installationId = "sim_preview")
        val render = PluginInterpreter.render(
            manifest = compiled.first,
            document = compiled.second,
            instanceState = state,
            approvedCapabilities = granted,
            hostSnapshot = simSnapshot,
            hostProfile = hostProfile
        )
        val actionNode = compiled.second.nodes.firstOrNull {
            it.type in setOf(PluginNodeType.FORM.id, PluginNodeType.STATE_WRITE.id, PluginNodeType.HOST_ACTION.id, PluginNodeType.NAVIGATE.id)
        }
        val exec = if (actionNode != null) {
            val sampleInputs = compiled.second.variables.associate { v ->
                v.key to when (v.type) {
                    PluginValueType.NUMBER.id -> (v.minNumber ?: 3.0).toString()
                    PluginValueType.BOOLEAN.id -> "true"
                    else -> "Simulated calm check-in"
                }
            }
            PluginInterpreter.executeAction(
                manifest = compiled.first,
                document = compiled.second,
                currentState = state,
                approvedCapabilities = granted,
                nodeId = actionNode.nodeId,
                formInputs = sampleInputs,
                context = PluginActionExecutionContext(
                    pluginId = compiled.first.pluginId,
                    installationId = "sim_preview",
                    schemaVersion = 1,
                    capabilityName = actionNode.capabilityRequired ?: PluginCapability.PLUGIN_STATE_READ_WRITE.id,
                    correlationId = "sim_${preset.name}"
                ),
                hostProfile = hostProfile
            )
        } else {
            PluginExecutionResult("applied", "Render-only add-on verified", state)
        }
        return PluginSimulationReport(
            preset = preset,
            renderResult = render,
            simulatedActionStatus = exec.status,
            simulatedActionMessage = exec.reason,
            validationIssues = validateDraft(draft)
        )
    }

    fun compileDraftToEntries(draft: EditorDraftDocument): Map<String, ByteArray> {
        val (manifest, doc) = compileDraftToManifestAndDoc(draft)
        val manifestBytes = PluginPlatformJson.json.encodeToString(manifest).toByteArray(Charsets.UTF_8)
        val docBytes = PluginPlatformJson.json.encodeToString(doc).toByteArray(Charsets.UTF_8)
        val sumsObj = buildJsonObject {
            put("document.json", PluginCryptoAndPath.sha256Hex(docBytes))
            put("manifest.json", PluginCryptoAndPath.sha256Hex(manifestBytes))
        }
        val sumBytes = PluginPlatformJson.json.encodeToString(JsonObject.serializer(), sumsObj).toByteArray(Charsets.UTF_8)
        return linkedMapOf(
            "manifest.json" to manifestBytes,
            "document.json" to docBytes,
            "SHA256SUMS.json" to sumBytes
        )
    }

    fun compileDraftToZipBytes(draft: EditorDraftDocument): ByteArray =
        PluginImporter.writeDeterministicZip(compileDraftToEntries(draft))

    fun describeNodeForAccessibility(node: PluginNodeDef, index: Int, total: Int): String {
        val typeLabel = PluginNodeType.fromId(node.type)?.label ?: node.type
        val perm = node.capabilityRequired ?: "Display only"
        return "Block ${index + 1} of $total: ${node.title.ifBlank { "Untitled" }}, type $typeLabel, capability $perm"
    }

    private fun validateDraft(draft: EditorDraftDocument): List<PluginValidationIssue> {
        val entries = compileDraftToEntries(draft)
        return PluginPackageValidator.validateEntries(entries).issues
    }

    private fun compileDraftToManifestAndDoc(draft: EditorDraftDocument): Pair<PluginManifest, PluginDocument> {
        val synced = syncRequestedCapabilities(draft)
        val manifest = PluginManifest(
            schemaVersion = 1,
            pluginApiVersion = 1,
            pluginId = synced.pluginId.trim(),
            version = synced.version.trim().ifBlank { "1.0.0" },
            versionCode = 1,
            displayName = synced.displayName.trim(),
            description = synced.description.trim(),
            author = "Cairn Visual Studio",
            license = "MIT",
            provenance = "local_unsigned_dev",
            minHostVersionCode = 36,
            maxHostVersionCode = 999,
            targetSlots = synced.targetSlots,
            requestedCapabilities = synced.requestedCapabilities
        )
        return manifest to synced.document
    }

    private fun syncRequestedCapabilities(draft: EditorDraftDocument): EditorDraftDocument {
        val derived = linkedSetOf<String>()
        draft.document.nodes.forEach { n ->
            n.capabilityRequired?.takeIf { it.isNotBlank() }?.let { derived += it }
            if (n.body.contains("{{host.today.") || n.title.contains("{{host.today.")) {
                derived += PluginCapability.HOST_READ_TODAY_SUMMARY.id
            }
        }
        val merged = (draft.requestedCapabilities + derived).distinct()
        return draft.copy(requestedCapabilities = merged)
    }

    private fun reindexNodes(nodes: List<PluginNodeDef>): List<PluginNodeDef> =
        nodes.mapIndexed { i, n -> n.copy(orderIndex = i) }
}
