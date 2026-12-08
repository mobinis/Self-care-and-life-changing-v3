package com.selfcarehero.nativeapp.plugins

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import java.nio.file.LinkOption
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

/**
 * S2/S3 Archive, Path, Special-File & Decompression Validator.
 * Separates raw transport safety (ZIP archives & local folders) from package-format normalization.
 */
object PluginArchiveValidator {
    private const val S_IFMT = 0xF000
    private const val S_IFIFO = 0x1000
    private const val S_IFCHR = 0x2000
    private const val S_IFDIR = 0x4000
    private const val S_IFBLK = 0x6000
    private const val S_IFREG = 0x8000
    private const val S_IFLNK = 0xA000
    private const val S_IFSOCK = 0xC000

    data class CentralDirEntryMeta(
        val rawName: String,
        val compressedSize: Long,
        val uncompressedSize: Long
    )

    fun inspectZipCentralDirectory(
        zipBytes: ByteArray,
        quotas: PluginQuotas = PluginQuotas()
    ): Result<Map<String, CentralDirEntryMeta>> {
        if (zipBytes.size < 22) {
            return Result.failure(SecurityException("MALFORMED_ZIP: Archive smaller than minimum ZIP header."))
        }
        val buf = ByteBuffer.wrap(zipBytes).order(ByteOrder.LITTLE_ENDIAN)
        var eocdOffset = -1
        val minScan = maxOf(0, zipBytes.size - 65_557)
        for (pos in (zipBytes.size - 22) downTo minScan) {
            if (zipBytes[pos] == 0x50.toByte() &&
                zipBytes[pos + 1] == 0x4B.toByte() &&
                zipBytes[pos + 2] == 0x05.toByte() &&
                zipBytes[pos + 3] == 0x06.toByte()
            ) {
                eocdOffset = pos
                break
            }
        }
        if (eocdOffset < 0) {
            return Result.failure(SecurityException("MALFORMED_ZIP: Missing End-of-Central-Directory record."))
        }
        val cdSize = buf.getInt(eocdOffset + 12).toLong() and 0xFFFFFFFFL
        val cdStart = buf.getInt(eocdOffset + 16).toLong() and 0xFFFFFFFFL
        if (cdStart + cdSize > zipBytes.size.toLong() || cdStart > eocdOffset.toLong()) {
            return Result.failure(SecurityException("MALFORMED_ZIP: Corrupt central directory offsets."))
        }

        val cdEnd = (cdStart + cdSize).toInt()
        val metaMap = linkedMapOf<String, CentralDirEntryMeta>()
        val seenRawNames = HashSet<String>()
        var declaredUncompressedSum = 0L
        var i = cdStart.toInt()
        while (i <= cdEnd - 46) {
            if (zipBytes[i] == 0x50.toByte() &&
                zipBytes[i + 1] == 0x4B.toByte() &&
                zipBytes[i + 2] == 0x01.toByte() &&
                zipBytes[i + 3] == 0x02.toByte()
            ) {
                val versionMadeBy = buf.getShort(i + 4).toInt() and 0xFFFF
                val hostOs = (versionMadeBy ushr 8) and 0xFF
                val compSize = buf.getInt(i + 20).toLong() and 0xFFFFFFFFL
                val uncompSize = buf.getInt(i + 24).toLong() and 0xFFFFFFFFL
                val nameLen = buf.getShort(i + 28).toInt() and 0xFFFF
                val extraLen = buf.getShort(i + 30).toInt() and 0xFFFF
                val commentLen = buf.getShort(i + 32).toInt() and 0xFFFF
                val extAttr = buf.getInt(i + 38)
                val unixMode = (extAttr ushr 16) and 0xFFFF
                val fileTypeBits = unixMode and S_IFMT

                if (unixMode != 0 && fileTypeBits == S_IFLNK && (hostOs == 3 || hostOs == 19)) {
                    return Result.failure(SecurityException("SYMLINK_PROHIBITED: ZIP archive contains a symbolic link entry."))
                }
                if (fileTypeBits == S_IFLNK) {
                    return Result.failure(SecurityException("SYMLINK_PROHIBITED: ZIP archive contains a symbolic link attribute."))
                }
                if (fileTypeBits != 0 && fileTypeBits != S_IFREG && fileTypeBits != S_IFDIR) {
                    val label = when (fileTypeBits) {
                        S_IFIFO -> "FIFO/named pipe"
                        S_IFCHR -> "character device"
                        S_IFBLK -> "block device"
                        S_IFSOCK -> "Unix socket"
                        else -> "mode 0x${fileTypeBits.toString(16)}"
                    }
                    return Result.failure(SecurityException("SPECIAL_FILE_PROHIBITED: ZIP archive contains unsupported special file ($label)."))
                }

                val nameStart = i + 46
                val nameEnd = nameStart + nameLen
                if (nameEnd > cdEnd) {
                    return Result.failure(SecurityException("MALFORMED_ZIP: Corrupt central directory header."))
                }
                val entryName = PluginCryptoAndPath.decodeUtf8Strict(zipBytes.copyOfRange(nameStart, nameEnd))
                    ?: return Result.failure(SecurityException("INVALID_UTF8: ZIP central directory entry name is not valid UTF-8."))

                if (!seenRawNames.add(entryName)) {
                    return Result.failure(SecurityException("DUPLICATE_PATH: Duplicate ZIP central directory entry '$entryName'."))
                }
                if (!entryName.endsWith("/")) {
                    declaredUncompressedSum += uncompSize
                    if (uncompSize > quotas.maxPackageBytes || declaredUncompressedSum > quotas.maxPackageBytes) {
                        return Result.failure(SecurityException("ZIP_BOMB: Central directory uncompressed size exceeds ${quotas.maxPackageBytes} bytes."))
                    }
                    if (compSize > 0 && uncompSize > compSize * quotas.maxZipCompressionRatio) {
                        return Result.failure(SecurityException("ZIP_BOMB: Central directory compression ratio exceeds ${quotas.maxZipCompressionRatio}x on '$entryName'."))
                    }
                    metaMap[entryName] = CentralDirEntryMeta(entryName, compSize, uncompSize)
                }
                i = nameEnd + extraLen + commentLen
                continue
            }
            i++
        }
        return Result.success(metaMap)
    }

    private fun transportQuotas(hostProfile: HostCompatibilityProfile): PluginQuotas {
        val q = hostProfile.quotas
        return q.copy(
            maxPackageBytes = maxOf(q.maxPackageBytes, q.maxTier2PackageBytes),
            maxFileCount = maxOf(q.maxFileCount, q.maxTier2FileCount)
        )
    }

    fun validateZipArchive(
        zipBytes: ByteArray,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): Result<Map<String, ByteArray>> {
        val quotas = transportQuotas(hostProfile)
        if (zipBytes.size > quotas.maxPackageBytes * 2) {
            return Result.failure(SecurityException("ZIP archive exceeds maximum allowed byte budget."))
        }
        val cdMeta = inspectZipCentralDirectory(zipBytes, quotas).getOrElse { return Result.failure(it) }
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
                            ?: throw SecurityException("Unsafe or hidden ZIP path rejected: $name")
                        if (entries.containsKey(norm)) {
                            throw SecurityException("Duplicate ZIP entry rejected: $norm")
                        }
                        if (PluginCryptoAndPath.isForbiddenArtifactPath(norm)) {
                            throw SecurityException("Forbidden executable/binary artifact rejected: $norm")
                        }
                        val baos = ByteArrayOutputStream()
                        val buf = ByteArray(4096)
                        var entryBytes = 0L
                        var read = zis.read(buf)
                        while (read > 0) {
                            entryBytes += read
                            totalUncompressed += read
                            if (totalUncompressed > quotas.maxPackageBytes) {
                                throw SecurityException("Decompressed package exceeds ${quotas.maxPackageBytes} bytes (zip bomb protection).")
                            }
                            baos.write(buf, 0, read)
                            read = zis.read(buf)
                        }
                        val reportedCompSize = if (entry.compressedSize >= 0L) {
                            entry.compressedSize
                        } else {
                            cdMeta[name]?.compressedSize ?: -1L
                        }
                        if (reportedCompSize == 0L && entryBytes > 0L) {
                            throw SecurityException("ZIP_BOMB: Spoofed zero compressedSize on non-empty entry $norm.")
                        }
                        if (reportedCompSize > 0L && entryBytes > reportedCompSize * quotas.maxZipCompressionRatio) {
                            throw SecurityException("Suspicious compression ratio on $norm (zip bomb protection).")
                        }
                        val data = baos.toByteArray()
                        if (PluginCryptoAndPath.hasBinaryMagicHeader(data)) {
                            throw SecurityException("FORBIDDEN_BINARY_HEADER: Executable or nested archive signature rejected in $norm")
                        }
                        entries[norm] = data
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            entries
        }
    }

    fun validateFolderTree(
        folder: File,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): Result<Map<String, ByteArray>> {
        if (!folder.exists() || !folder.isDirectory) {
            return Result.failure(IllegalArgumentException("Plugin folder does not exist: ${folder.name}"))
        }
        val rootPath = folder.toPath()
        if (Files.isSymbolicLink(rootPath)) {
            return Result.failure(SecurityException("SYMLINK_PROHIBITED: Root plugin folder is a symbolic link."))
        }
        val rootCanonical = folder.canonicalFile
        val entries = linkedMapOf<String, ByteArray>()
        var totalBytes = 0L
        val quotas = transportQuotas(hostProfile)

        fun walkSafe(dir: File) {
            val children = dir.listFiles()?.sortedBy { it.name } ?: return
            for (child in children) {
                val childPath = child.toPath()
                if (Files.isSymbolicLink(childPath)) {
                    throw SecurityException("SYMLINK_PROHIBITED: Symbolic link rejected (${child.name}).")
                }
                val isDirNoFollow = Files.isDirectory(childPath, LinkOption.NOFOLLOW_LINKS)
                val isRegNoFollow = Files.isRegularFile(childPath, LinkOption.NOFOLLOW_LINKS)
                if (!isDirNoFollow && !isRegNoFollow) {
                    throw SecurityException("SPECIAL_FILE_PROHIBITED: Non-regular/special filesystem entry rejected (${child.name}).")
                }
                val childCanon = child.canonicalFile
                if (!childCanon.path.startsWith(rootCanonical.path + File.separator) && childCanon != rootCanonical) {
                    throw SecurityException("PATH_TRAVERSAL: Canonical escape blocked (${child.name}).")
                }
                val rel = child.relativeTo(folder).invariantSeparatorsPath
                val norm = PluginCryptoAndPath.normalizeRelativePath(rel)
                    ?: throw SecurityException("Unsafe or hidden folder entry rejected: $rel")
                if (isDirNoFollow) {
                    walkSafe(child)
                } else {
                    if (entries.size >= quotas.maxFileCount) {
                        throw SecurityException("Folder entry count exceeds ${quotas.maxFileCount}.")
                    }
                    if (entries.containsKey(norm)) {
                        throw SecurityException("Duplicate folder path rejected: $norm")
                    }
                    if (PluginCryptoAndPath.isForbiddenArtifactPath(norm)) {
                        throw SecurityException("Forbidden executable/binary artifact rejected: $norm")
                    }
                    val bytes = child.readBytes()
                    totalBytes += bytes.size
                    if (totalBytes > quotas.maxPackageBytes) {
                        throw SecurityException("Folder size exceeds ${quotas.maxPackageBytes} bytes.")
                    }
                    if (PluginCryptoAndPath.hasBinaryMagicHeader(bytes)) {
                        throw SecurityException("FORBIDDEN_BINARY_HEADER: Executable or nested archive signature rejected in $norm")
                    }
                    entries[norm] = bytes
                }
            }
        }

        return runCatching {
            walkSafe(folder)
            entries
        }
    }

    fun validateNormalizedEntryMap(
        rawEntries: Map<String, ByteArray>,
        hostProfile: HostCompatibilityProfile,
        issues: MutableList<PluginValidationIssue>
    ): LinkedHashMap<String, ByteArray>? {
        val cleanEntries = linkedMapOf<String, ByteArray>()
        var totalBytes = 0L

        if (rawEntries.isEmpty()) {
            issues += PluginValidationIssue("error", "EMPTY_PACKAGE", "Package contains no files.")
            return null
        }
        val quotas = transportQuotas(hostProfile)
        if (rawEntries.size > quotas.maxFileCount) {
            issues += PluginValidationIssue(
                "error",
                "TOO_MANY_FILES",
                "Package has ${rawEntries.size} files (max ${quotas.maxFileCount})."
            )
            return null
        }

        val stripped = stripSingleTopDirectoryIfManifestInside(rawEntries)
        val seenLowerPaths = HashSet<String>()

        for ((rawPath, bytes) in stripped) {
            val norm = PluginCryptoAndPath.normalizeRelativePath(rawPath)
            if (norm == null) {
                issues += PluginValidationIssue("error", "PATH_TRAVERSAL", "Unsafe, non-NFC Unicode, or hidden path rejected: $rawPath")
                return null
            }
            if (cleanEntries.containsKey(norm) || !seenLowerPaths.add(norm.lowercase())) {
                issues += PluginValidationIssue("error", "DUPLICATE_PATH", "Duplicate or colliding entry path rejected: $norm")
                return null
            }
            if (PluginCryptoAndPath.isForbiddenArtifactPath(norm)) {
                issues += PluginValidationIssue("error", "FORBIDDEN_ARTIFACT", "Executable, script, or protected binary rejected: $norm")
                return null
            }
            if (PluginCryptoAndPath.hasBinaryMagicHeader(bytes)) {
                issues += PluginValidationIssue("error", "FORBIDDEN_BINARY_HEADER", "Executable or nested archive signature rejected in $norm")
                return null
            }
            if (norm.startsWith("assets/") && bytes.size > quotas.maxAssetBytes) {
                issues += PluginValidationIssue(
                    "error",
                    "ASSET_TOO_LARGE",
                    "Asset '$norm' (${bytes.size} bytes) exceeds maxAssetBytes (${quotas.maxAssetBytes})."
                )
                return null
            }
            totalBytes += bytes.size
            if (totalBytes > quotas.maxPackageBytes) {
                issues += PluginValidationIssue(
                    "error",
                    "PACKAGE_TOO_LARGE",
                    "Uncompressed package size exceeds ${quotas.maxPackageBytes} bytes."
                )
                return null
            }
            cleanEntries[norm] = bytes
        }
        return cleanEntries
    }

    fun stripSingleTopDirectoryIfManifestInside(entries: Map<String, ByteArray>): Map<String, ByteArray> {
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
}

// =====================================================================
// Master Plan S2 Declarative Package Schema (Strict Fail-Closed Models)
// =====================================================================

@Serializable
data class S2AuthorInfo(
    val name: String,
    val source: String = "",
    val contact: String = ""
)

@Serializable
data class S2HostCompatibility(
    val pluginApi: String,
    val minimumHostVersion: String
)

@Serializable
data class S2Entrypoints(
    val screens: List<String> = emptyList(),
    val commands: List<String> = emptyList()
)

@Serializable
data class S2StorageSpec(
    val namespace: String,
    val schemaVersion: Int,
    val migrationVersion: Int = 1,
    val quotaBytes: Int,
    val retention: String = "user-controlled",
    val backupBehavior: String = ""
)

@Serializable
data class S2AllowedFlag(
    val allowed: Boolean = false
)

@Serializable
data class S2AccessibilityDecl(
    val status: String = "",
    val hostEnforcedSemantics: Boolean = false
)

@Serializable
data class S2LocalizationDecl(
    val defaultLocale: String = "en",
    val status: String = ""
)

@Serializable
data class S2IntegrityDecl(
    val algorithm: String,
    val checksumsFile: String,
    val manifestHashRequired: Boolean = true,
    val filesHashRequired: Boolean = true
)

@Serializable
data class S2ProvenanceDecl(
    val generatedBy: String = "",
    val generatedAt: String = "",
    val sourcePrompt: String = "",
    val humanReviewed: Boolean = false
)

@Serializable
data class S2PluginManifest(
    val formatVersion: Int,
    val pluginId: String,
    val version: String,
    val displayName: String,
    val description: String = "",
    val author: S2AuthorInfo,
    val hostCompatibility: S2HostCompatibility,
    val entrypoints: S2Entrypoints,
    val slots: List<String>,
    val logicalRoute: String = "",
    val capabilities: List<String> = emptyList(),
    val hostDataRead: List<JsonElement> = emptyList(),
    val hostDataWrite: List<JsonElement> = emptyList(),
    val storage: S2StorageSpec,
    val network: S2AllowedFlag,
    val alarms: S2AllowedFlag,
    val notifications: S2AllowedFlag,
    val backgroundWork: S2AllowedFlag,
    val assets: List<String> = emptyList(),
    val accessibility: S2AccessibilityDecl,
    val localization: S2LocalizationDecl,
    val integrity: S2IntegrityDecl,
    val provenance: S2ProvenanceDecl,
    val humanReviewStatus: String = "UNSIGNED_DEVELOPMENT_HUMAN_REVIEW_REQUIRED",
    val tier: Int = 1
)

@Serializable
data class S2ScreenLimits(
    val maxNodes: Int,
    val maxDepth: Int,
    val maxTextLength: Int,
    val maxListItems: Int,
    val timeoutMs: Long
)

@Serializable
data class S2ScreenLayout(
    val minTouchTargetDp: Int,
    val supportsLargeText: Boolean,
    val supportsReducedMotion: Boolean,
    val dragRequired: Boolean = false
)

@Serializable
data class S2ScreenStateCopy(
    val title: String = "",
    val message: String
)

@Serializable
data class S2EnumOption(
    val value: String,
    val label: String,
    val accessibilityLabel: String = ""
)

@Serializable
data class S2ListActionButton(
    val id: String,
    val type: String,
    val label: String,
    val command: String,
    val minTouchTargetDp: Int = 48,
    val accessibilityLabel: String = "",
    val requiresExplicitConfirmation: Boolean = false,
    val specSupportStatus: String = "SUPPORTED_IN_SPEC"
)

@Serializable
data class S2ListItemTemplate(
    val primaryTextField: String,
    val secondaryTextField: String = "",
    val timestampField: String = "",
    val itemActionButton: S2ListActionButton? = null
)

@Serializable
data class S2ScreenNode(
    val id: String,
    val type: String,
    val title: String = "",
    val body: String = "",
    val themeToken: String = "",
    val accessibilityLabel: String = "",
    val accessibilityStateBinding: String = "",
    val requiredCapabilities: List<String> = emptyList(),
    val label: String = "",
    val options: List<S2EnumOption> = emptyList(),
    val required: Boolean = false,
    val minTouchTargetDp: Int = 48,
    val placeholder: String = "",
    val maxLength: Int? = null,
    val command: String = "",
    val source: String = "",
    val emptyStateRef: String = "",
    val itemTemplate: S2ListItemTemplate? = null
)

@Serializable
data class S2UnsupportedFeatureNotice(
    val requestedFeature: String,
    val specStatus: String,
    val reason: String
)

@Serializable
data class S2ScreenDef(
    val id: String,
    val slot: String,
    val logicalRoute: String = "",
    val title: String,
    val subtitle: String = "",
    val themeTokens: Map<String, String> = emptyMap(),
    val limits: S2ScreenLimits,
    val layout: S2ScreenLayout,
    val states: Map<String, S2ScreenStateCopy> = emptyMap(),
    val nodes: List<S2ScreenNode> = emptyList(),
    val unsupportedOrPendingSpecItems: List<S2UnsupportedFeatureNotice> = emptyList()
)

@Serializable
data class S2ScreensDocument(
    val schemaVersion: Int,
    val screens: List<S2ScreenDef>
)

@Serializable
data class S2WorkflowTrigger(
    val type: String,
    val command: String
)

@Serializable
data class S2WorkflowLimits(
    val maxNodes: Int,
    val maxLoopIterations: Int,
    val timeoutMs: Long,
    val allowRecursion: Boolean
)

@Serializable
data class S2WorkflowStateNotices(
    val empty: String = "",
    val loading: String = "",
    val permissionDenied: String = ""
)

@Serializable
data class S2MissingPrimitiveRef(
    val missingPrimitive: String,
    val reason: String
)

@Serializable
data class S2WorkflowNode(
    val id: String,
    val type: String,
    val predicate: String = "",
    val onTrue: String = "",
    val onFalse: String = "",
    val namespace: String = "",
    val collection: String = "",
    val record: JsonObject? = null,
    val hostWrites: Int = 0,
    val themeToken: String = "",
    val title: String = "",
    val body: String = ""
)

@Serializable
data class S2WorkflowDef(
    val graphId: String,
    val specSupportStatus: String = "SUPPORTED_IN_SPEC",
    val trigger: S2WorkflowTrigger,
    val inputs: JsonObject = JsonObject(emptyMap()),
    val outputs: JsonObject = JsonObject(emptyMap()),
    val limits: S2WorkflowLimits,
    val errorPath: String = "",
    val emptyLoadingPermissionStates: S2WorkflowStateNotices = S2WorkflowStateNotices(),
    val capabilitiesUsed: List<String> = emptyList(),
    val unsupportedNodesRequired: List<S2MissingPrimitiveRef> = emptyList(),
    val fallbackSafeBehavior: String = "",
    val nodes: List<S2WorkflowNode> = emptyList()
)

@Serializable
data class S2WorkflowsDocument(
    val schemaVersion: Int,
    val workflows: List<S2WorkflowDef>
)

@Serializable
data class S2LocalSelector(
    val id: String,
    val namespace: String,
    val description: String = "",
    val sortOrder: String = "",
    val maxItems: Int = 100,
    val redactsHostData: Boolean = true,
    val readsHostTables: Boolean = false
)

@Serializable
data class S2SelectorsDocument(
    val schemaVersion: Int,
    val hostSelectors: List<JsonElement> = emptyList(),
    val pluginLocalSelectors: List<S2LocalSelector> = emptyList()
)

@Serializable
data class S2PluginCommand(
    val id: String,
    val specSupportStatus: String = "SUPPORTED_IN_SPEC",
    val workflowRef: String,
    val idempotencyKeyField: String = "correlationId",
    val allowedNamespace: String,
    val requiresExplicitConfirmation: Boolean = false,
    val missingSpecPrimitives: List<String> = emptyList(),
    val fallbackBehavior: String = "",
    val hostDataRead: String = "none",
    val hostDataWritten: String = "none",
    val requiresCapabilities: List<String> = emptyList(),
    val offlineCapable: Boolean = true
)

@Serializable
data class S2CommandsDocument(
    val schemaVersion: Int,
    val hostCommands: List<JsonElement> = emptyList(),
    val pluginCommands: List<S2PluginCommand> = emptyList()
)

object S2PluginPackageNormalizer {
    private val shaLineRegex = Regex("^([a-fA-F0-9]{64}) [ *](.+)$")
    private val allowedScreenNodeTypes = setOf("ui.card", "form.enum", "form.text", "ui.button", "ui.list")
    private val allowedWorkflowNodeTypes = setOf("logic.condition", "write.record", "ui.card", "delete.record", "variable.set", "confirm.step")
    private val s2ThemeTokenMapping = mapOf(
        "surface" to "surface",
        "surfacePrimary" to "surface",
        "textPrimary" to "surface",
        "surfaceVariant" to "surfaceVariant",
        "surfaceSecondary" to "surfaceVariant",
        "textSecondary" to "surfaceVariant",
        "borderSubtle" to "surfaceVariant",
        "primary" to "primary",
        "accentFocus" to "primary",
        "secondary" to "secondary",
        "statusPositive" to "secondary",
        "error" to "error",
        "statusWarning" to "error"
    )

    fun isS2PackageLayout(cleanEntries: Map<String, ByteArray>): Boolean {
        val manifestBytes = cleanEntries["manifest.json"] ?: return false
        val text = PluginCryptoAndPath.decodeUtf8Strict(manifestBytes) ?: return false
        val rootObj = runCatching { Json.parseToJsonElement(text) as? JsonObject }.getOrNull() ?: return false
        return rootObj.containsKey("formatVersion") ||
            cleanEntries.containsKey("graph/screens.json") ||
            cleanEntries.containsKey("checksums.sha256")
    }

    fun validateAndNormalize(
        cleanEntries: Map<String, ByteArray>,
        hostProfile: HostCompatibilityProfile,
        skipIntegrityCheck: Boolean = false
    ): PluginValidationReport {
        val issues = mutableListOf<PluginValidationIssue>()
        val manifestBytes = cleanEntries["manifest.json"]
            ?: return PluginValidationReport(
                valid = false,
                issues = listOf(PluginValidationIssue("error", "MISSING_MANIFEST", "manifest.json is required at package root."))
            )
        val manifestText = PluginCryptoAndPath.decodeUtf8Strict(manifestBytes)
            ?: return PluginValidationReport(
                valid = false,
                issues = listOf(PluginValidationIssue("error", "INVALID_UTF8", "manifest.json is not valid UTF-8."))
            )
        PluginJsonStrictScanner.findDuplicateKey(manifestText)?.let { dup ->
            return PluginValidationReport(
                valid = false,
                issues = listOf(PluginValidationIssue("error", "DUPLICATE_JSON_KEY", "Duplicate JSON key '$dup' in manifest.json."))
            )
        }
        val manifestSha = PluginCryptoAndPath.sha256Hex(manifestBytes)
        val s2Manifest = runCatching {
            PluginPlatformJson.json.decodeFromString<S2PluginManifest>(manifestText)
        }.getOrElse { err ->
            return PluginValidationReport(
                valid = false,
                manifestSha256 = manifestSha,
                issues = listOf(PluginValidationIssue("error", "MALFORMED_MANIFEST", "Malformed S2 manifest.json: ${err.message ?: "parse error"}"))
            )
        }

        val s2Quotas = hostProfile.quotasForTier(s2Manifest.tier)
        if (cleanEntries.size > s2Quotas.maxFileCount) {
            issues += PluginValidationIssue(
                "error",
                "TOO_MANY_FILES",
                "S2 package has ${cleanEntries.size} files (max ${s2Quotas.maxFileCount} for Tier-${s2Manifest.tier})."
            )
        }
        val s2TotalBytes = cleanEntries.values.sumOf { it.size }
        if (s2TotalBytes > s2Quotas.maxPackageBytes) {
            issues += PluginValidationIssue(
                "error",
                "PACKAGE_TOO_LARGE",
                "S2 package uncompressed size ($s2TotalBytes B) exceeds Tier-${s2Manifest.tier} ceiling (${s2Quotas.maxPackageBytes} B)."
            )
        }
        validateS2Manifest(s2Manifest, cleanEntries, hostProfile, issues)

        val requiredPaths = buildList {
            add("graph/screens.json")
            add("graph/workflows.json")
            add("graph/selectors.json")
            add("graph/commands.json")
            if (!skipIntegrityCheck) {
                add("SIGNATURE_STATUS.txt")
            }
        }
        requiredPaths.forEach { reqPath ->
            if (!cleanEntries.containsKey(reqPath)) {
                issues += PluginValidationIssue("error", "MISSING_DOCUMENT", "Required S2 package file missing: $reqPath")
            }
        }

        val sigStatusLine = cleanEntries["SIGNATURE_STATUS.txt"]?.let { sigBytes ->
            PluginCryptoAndPath.decodeUtf8Strict(sigBytes)?.lineSequence()?.firstOrNull()?.trim()
        }?.takeIf { it.isNotBlank() } ?: s2Manifest.humanReviewStatus

        // Verify S2 checksums.sha256 (standard `sha256sum` lines) unless running pre-checksum AI draft validation
        if (!skipIntegrityCheck) {
            val integrityPath = PluginCryptoAndPath.normalizeRelativePath(s2Manifest.integrity.checksumsFile)
            if (integrityPath == null) {
                issues += PluginValidationIssue("error", "INVALID_INTEGRITY_PATH", "Unsafe integrity checksums path.")
            } else {
                val sumBytes = cleanEntries[integrityPath]
                if (sumBytes == null) {
                    issues += PluginValidationIssue("error", "MISSING_INTEGRITY", "Integrity file missing: $integrityPath")
                } else {
                    verifyChecksumsSha256File(sumBytes, cleanEntries, integrityPath, issues)
                }
            }
        }

        // Validate every entry for SVG safety, strict UTF-8, duplicate JSON keys, and prohibited network/code content
        cleanEntries.forEach { (rel, bytes) ->
            when {
                rel.endsWith(".svg", ignoreCase = true) -> {
                    if (!PluginCryptoAndPath.isSafeSvgAsset(bytes)) {
                        issues += PluginValidationIssue("error", "UNSAFE_SVG_ASSET", "SVG asset '$rel' contains disallowed tags, scripts, or external URLs.")
                    }
                }
                rel.endsWith(".json", ignoreCase = true) -> {
                    val utf8 = PluginCryptoAndPath.decodeUtf8Strict(bytes)
                    if (utf8 == null) {
                        issues += PluginValidationIssue("error", "INVALID_UTF8", "$rel is not valid UTF-8.")
                    } else {
                        PluginJsonStrictScanner.findDuplicateKey(utf8)?.let { dup ->
                            issues += PluginValidationIssue("error", "DUPLICATE_JSON_KEY", "Duplicate JSON key '$dup' in $rel.")
                        }
                        runCatching { Json.parseToJsonElement(utf8) }.onFailure { err ->
                            issues += PluginValidationIssue("error", "MALFORMED_DOCUMENT", "Malformed JSON in $rel: ${err.message ?: "parse error"}")
                        }
                        PluginCryptoAndPath.hasForbiddenScriptOrNetworkContent(utf8)?.let { pat ->
                            issues += PluginValidationIssue("error", "FORBIDDEN_CONTENT", "File '$rel' contains forbidden network/code reference ($pat).")
                        }
                    }
                }
                else -> {
                    val utf8 = PluginCryptoAndPath.decodeUtf8Strict(bytes)
                    if (utf8 == null) {
                        issues += PluginValidationIssue("error", "INVALID_UTF8", "$rel is not valid UTF-8.")
                    } else {
                        PluginCryptoAndPath.hasForbiddenScriptOrNetworkContent(utf8)?.let { pat ->
                            issues += PluginValidationIssue("error", "FORBIDDEN_CONTENT", "File '$rel' contains forbidden network/code reference ($pat).")
                        }
                    }
                }
            }
        }

        val screensDoc = decodeStrictJson<S2ScreensDocument>(cleanEntries["graph/screens.json"], "graph/screens.json", issues)
        val workflowsDoc = decodeStrictJson<S2WorkflowsDocument>(cleanEntries["graph/workflows.json"], "graph/workflows.json", issues)
        val selectorsDoc = decodeStrictJson<S2SelectorsDocument>(cleanEntries["graph/selectors.json"], "graph/selectors.json", issues)
        val commandsDoc = decodeStrictJson<S2CommandsDocument>(cleanEntries["graph/commands.json"], "graph/commands.json", issues)

        if (screensDoc != null && workflowsDoc != null && selectorsDoc != null && commandsDoc != null) {
            validateS2GraphSemantics(s2Manifest, screensDoc, workflowsDoc, selectorsDoc, commandsDoc, hostProfile, issues)
        }

        val normalizedManifest = PluginManifest(
            schemaVersion = s2Manifest.formatVersion,
            pluginApiVersion = hostProfile.pluginApiVersion,
            pluginId = s2Manifest.pluginId,
            version = s2Manifest.version,
            versionCode = 1,
            tier = s2Manifest.tier,
            displayName = s2Manifest.displayName,
            description = s2Manifest.description,
            author = s2Manifest.author.name,
            license = "MIT",
            provenance = s2Manifest.provenance.sourcePrompt.ifBlank { "local_unsigned_dev" },
            signatureStatus = sigStatusLine,
            minHostVersionCode = hostProfile.hostVersionCode,
            maxHostVersionCode = 999,
            targetSlots = s2Manifest.slots,
            requestedCapabilities = s2Manifest.capabilities,
            networkAllowed = s2Manifest.network.allowed,
            alarmsAllowed = s2Manifest.alarms.allowed,
            notificationsAllowed = s2Manifest.notifications.allowed,
            backgroundWorkAllowed = s2Manifest.backgroundWork.allowed,
            storage = PluginStorageSpec(
                namespace = s2Manifest.storage.namespace,
                schemaVersion = s2Manifest.storage.schemaVersion,
                quotaBytes = s2Manifest.storage.quotaBytes,
                retention = s2Manifest.storage.retention
            ),
            entryDocument = "graph/screens.json",
            integrityFile = s2Manifest.integrity.checksumsFile,
            assets = s2Manifest.assets,
            dataSchemaVersion = s2Manifest.storage.schemaVersion
        )

        val normalizedDocument = if (screensDoc != null && workflowsDoc != null) {
            buildNormalizedDocument(s2Manifest, screensDoc, selectorsDoc, hostProfile, issues)
        } else {
            PluginDocument()
        }

        if (issues.none { it.severity == "error" }) {
            PluginPackageValidator.validateDocumentGraph(normalizedManifest, normalizedDocument, hostProfile, issues)
        }

        val hasError = issues.any { it.severity == "error" }
        val devWarning = !s2Manifest.provenance.humanReviewed ||
            s2Manifest.humanReviewStatus.contains("UNSIGNED", ignoreCase = true) ||
            sigStatusLine.contains("UNSIGNED", ignoreCase = true)
        return PluginValidationReport(
            valid = !hasError,
            manifest = normalizedManifest,
            document = normalizedDocument,
            manifestSha256 = manifestSha,
            issues = issues,
            isDevelopmentWarningRequired = devWarning,
            dataEffectSummary = "Isolated plugin storage only (${s2Manifest.pluginId}); S2 declarative package normalized cleanly; host data read/written: none."
        )
    }

    private inline fun <reified T> decodeStrictJson(
        bytes: ByteArray?,
        path: String,
        issues: MutableList<PluginValidationIssue>
    ): T? {
        if (bytes == null) return null
        val text = PluginCryptoAndPath.decodeUtf8Strict(bytes) ?: return null
        return runCatching {
            PluginPlatformJson.json.decodeFromString<T>(text)
        }.getOrElse { err ->
            issues += PluginValidationIssue("error", "MALFORMED_DOCUMENT", "Malformed $path: ${err.message ?: "parse error"}")
            null
        }
    }

    private fun validateS2Manifest(
        manifest: S2PluginManifest,
        entries: Map<String, ByteArray>,
        hostProfile: HostCompatibilityProfile,
        issues: MutableList<PluginValidationIssue>
    ) {
        if (manifest.formatVersion !in hostProfile.supportedPackageSchemaVersions) {
            issues += PluginValidationIssue("error", "UNSUPPORTED_SCHEMA", "formatVersion=${manifest.formatVersion} unsupported by host.")
        }
        if (!PluginCryptoAndPath.isValidPluginId(manifest.pluginId)) {
            issues += PluginValidationIssue("error", "INVALID_PLUGIN_ID", "pluginId '${manifest.pluginId}' failed canonical RFC/NFC identifier validation.")
        }
        if (!PluginCryptoAndPath.isValidVersion(manifest.version)) {
            issues += PluginValidationIssue("error", "INVALID_VERSION", "version '${manifest.version}' must be semver x.y.z.")
        }
        if (manifest.displayName.isBlank() || manifest.displayName.length > 80) {
            issues += PluginValidationIssue("error", "INVALID_DISPLAY_NAME", "Display name must be 1..80 characters.")
        }
        if (!isApiRangeCompatible(manifest.hostCompatibility.pluginApi, hostProfile.pluginApiVersion)) {
            issues += PluginValidationIssue(
                "error",
                "UNSUPPORTED_API_VERSION",
                "hostCompatibility.pluginApi '${manifest.hostCompatibility.pluginApi}' incompatible with host API v${hostProfile.pluginApiVersion}."
            )
        }
        if (!isMinHostVersionSatisfied(manifest.hostCompatibility.minimumHostVersion, hostProfile.hostVersionName)) {
            issues += PluginValidationIssue(
                "error",
                "HOST_INCOMPATIBLE",
                "minimumHostVersion '${manifest.hostCompatibility.minimumHostVersion}' exceeds host '${hostProfile.hostVersionName}'."
            )
        }
        if (manifest.hostDataRead.isNotEmpty() || manifest.hostDataWrite.isNotEmpty()) {
            issues += PluginValidationIssue("error", "HOST_DATA_ACCESS_DENIED", "hostDataRead and hostDataWrite must both be empty.")
        }
        if (manifest.network.allowed || manifest.alarms.allowed || manifest.notifications.allowed || manifest.backgroundWork.allowed) {
            issues += PluginValidationIssue("error", "DENIED_SUBSYSTEM_REQUEST", "Network, alarms, notifications, and backgroundWork must all be false.")
        }
        if (manifest.storage.namespace != manifest.pluginId) {
            issues += PluginValidationIssue("error", "STORAGE_NAMESPACE_MISMATCH", "storage.namespace '${manifest.storage.namespace}' must match pluginId '${manifest.pluginId}'.")
        }
        if (manifest.storage.schemaVersion !in hostProfile.supportedPackageSchemaVersions) {
            issues += PluginValidationIssue("error", "UNSUPPORTED_SCHEMA", "storage.schemaVersion=${manifest.storage.schemaVersion} unsupported.")
        }
        if (manifest.tier !in hostProfile.supportedTiers) {
            issues += PluginValidationIssue("error", "UNSUPPORTED_TIER", "S2 tier=${manifest.tier} unsupported; active host tiers=${hostProfile.supportedTiers}.")
        }
        val tierQuotas = hostProfile.quotasForTier(manifest.tier)
        if (manifest.storage.quotaBytes <= 0 || manifest.storage.quotaBytes > tierQuotas.maxInstanceStateBytes) {
            issues += PluginValidationIssue("error", "INVALID_STORAGE_QUOTA", "storage.quotaBytes (${manifest.storage.quotaBytes}) exceeds Tier-${manifest.tier} ceiling (${tierQuotas.maxInstanceStateBytes}).")
        }
        if (manifest.slots.isEmpty()) {
            issues += PluginValidationIssue("error", "MISSING_SLOTS", "At least one target slot is required.")
        } else {
            manifest.slots.forEach { slot ->
                if (slot !in hostProfile.availableSlots) {
                    issues += PluginValidationIssue("error", "UNKNOWN_SLOT", "Slot '$slot' is outside host allowed slots ${hostProfile.availableSlots}.")
                }
            }
        }
        if (manifest.logicalRoute.isNotBlank() && !manifest.logicalRoute.startsWith("plugin://${manifest.pluginId}/")) {
            issues += PluginValidationIssue("error", "INVALID_ROUTE", "logicalRoute must be scoped under plugin://${manifest.pluginId}/.")
        }
        manifest.capabilities.forEach { cap ->
            if (CapabilityRegistry.isExplicitlyDenied(cap)) {
                issues += PluginValidationIssue("error", "CAPABILITY_DENIED", "Capability '$cap' is explicitly denied by host security policy.")
            } else if (cap !in hostProfile.availableCapabilities) {
                issues += PluginValidationIssue("error", "UNKNOWN_CAPABILITY", "Capability '$cap' is not in host allowlist.")
            }
        }
        if (!manifest.accessibility.hostEnforcedSemantics) {
            issues += PluginValidationIssue("error", "ACCESSIBILITY_DECLARATION_INVALID", "accessibility.hostEnforcedSemantics must be true.")
        }
        if (manifest.localization.defaultLocale.isBlank()) {
            issues += PluginValidationIssue("error", "LOCALIZATION_INVALID", "localization.defaultLocale must be non-empty.")
        }
        if (!manifest.integrity.algorithm.equals("sha256", ignoreCase = true) || !manifest.integrity.filesHashRequired) {
            issues += PluginValidationIssue("error", "INVALID_INTEGRITY_DECL", "integrity must require sha256 verification for all files.")
        }
        manifest.assets.forEach { assetPath ->
            val norm = PluginCryptoAndPath.normalizeRelativePath(assetPath)
            if (norm == null || !entries.containsKey(norm)) {
                issues += PluginValidationIssue("error", "MISSING_DECLARED_ASSET", "Declared asset missing or unsafe: $assetPath")
            }
        }
    }

    private fun verifyChecksumsSha256File(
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
        val expectedMap = linkedMapOf<String, String>()
        text.lineSequence().forEachIndexed { idx, rawLine ->
            val line = rawLine.trimEnd('\r')
            if (line.isBlank()) return@forEachIndexed
            val match = shaLineRegex.matchEntire(line)
            if (match == null) {
                issues += PluginValidationIssue("error", "MALFORMED_INTEGRITY", "Malformed line ${idx + 1} in $integrityPath.")
                return@forEachIndexed
            }
            val hex = match.groupValues[1].lowercase()
            val rawRel = match.groupValues[2].trim()
            val normRel = PluginCryptoAndPath.normalizeRelativePath(rawRel)
            if (normRel == null) {
                issues += PluginValidationIssue("error", "PATH_TRAVERSAL", "Unsafe path '$rawRel' in $integrityPath.")
                return@forEachIndexed
            }
            if (expectedMap.containsKey(normRel)) {
                issues += PluginValidationIssue("error", "DUPLICATE_PATH", "Duplicate checksum entry '$normRel' in $integrityPath.")
                return@forEachIndexed
            }
            expectedMap[normRel] = hex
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
                    issues += PluginValidationIssue("error", "UNHASHED_FILE", "Package entry missing from $integrityPath: $rel")
                }
            }
    }

    private fun validateS2GraphSemantics(
        manifest: S2PluginManifest,
        screensDoc: S2ScreensDocument,
        workflowsDoc: S2WorkflowsDocument,
        selectorsDoc: S2SelectorsDocument,
        commandsDoc: S2CommandsDocument,
        hostProfile: HostCompatibilityProfile,
        issues: MutableList<PluginValidationIssue>
    ) {
        val quotas = hostProfile.quotasForTier(manifest.tier)
        val screenIds = screensDoc.screens.map { it.id }.toSet()
        manifest.entrypoints.screens.forEach { sId ->
            if (sId !in screenIds) {
                issues += PluginValidationIssue("error", "BROKEN_CONNECTION", "Manifest screen entrypoint '$sId' not found in graph/screens.json.")
            }
        }

        if (selectorsDoc.hostSelectors.isNotEmpty()) {
            issues += PluginValidationIssue("error", "HOST_DATA_ACCESS_DENIED", "hostSelectors must be empty in v1 packages.")
        }
        val selectorIds = hashSetOf<String>()
        selectorsDoc.pluginLocalSelectors.forEach { sel ->
            selectorIds += sel.id
            if (sel.namespace != manifest.pluginId) {
                issues += PluginValidationIssue("error", "STORAGE_NAMESPACE_MISMATCH", "Selector '${sel.id}' namespace '${sel.namespace}' must match '${manifest.pluginId}'.")
            }
            if (sel.readsHostTables) {
                issues += PluginValidationIssue("error", "HOST_DATA_ACCESS_DENIED", "Selector '${sel.id}' cannot read host tables.")
            }
            if (sel.maxItems !in 1..quotas.maxRecordsPerCollection) {
                issues += PluginValidationIssue("error", "QUOTA_EXCEEDED", "Selector '${sel.id}' maxItems=${sel.maxItems} outside 1..${quotas.maxRecordsPerCollection}.")
            }
        }

        if (commandsDoc.hostCommands.isNotEmpty()) {
            issues += PluginValidationIssue("error", "HOST_COMMAND_DENIED", "hostCommands must be empty in v1 packages.")
        }
        val commandMap = commandsDoc.pluginCommands.associateBy { it.id }
        manifest.entrypoints.commands.forEach { cmdId ->
            if (!commandMap.containsKey(cmdId)) {
                issues += PluginValidationIssue("error", "BROKEN_CONNECTION", "Manifest command entrypoint '$cmdId' not found in graph/commands.json.")
            }
        }
        val workflowMap = workflowsDoc.workflows.associateBy { it.graphId }
        commandsDoc.pluginCommands.forEach { cmd ->
            if (cmd.allowedNamespace != manifest.pluginId) {
                issues += PluginValidationIssue("error", "STORAGE_NAMESPACE_MISMATCH", "Command '${cmd.id}' namespace must match '${manifest.pluginId}'.")
            }
            if (cmd.hostDataRead != "none" || cmd.hostDataWritten != "none") {
                issues += PluginValidationIssue("error", "HOST_DATA_ACCESS_DENIED", "Command '${cmd.id}' must declare hostDataRead=none and hostDataWritten=none.")
            }
            if (!cmd.offlineCapable) {
                issues += PluginValidationIssue("error", "NETWORK_PROHIBITED", "Command '${cmd.id}' must set offlineCapable=true.")
            }
            if (!workflowMap.containsKey(cmd.workflowRef)) {
                issues += PluginValidationIssue("error", "BROKEN_CONNECTION", "Command '${cmd.id}' references missing workflow '${cmd.workflowRef}'.")
            }
            cmd.requiresCapabilities.forEach { cap ->
                validateCapDeclared(cap, "command '${cmd.id}'", manifest.capabilities, hostProfile, issues)
            }
        }

        var totalGraphNodes = 0
        workflowsDoc.workflows.forEach { wf ->
            if (wf.limits.allowRecursion) {
                issues += PluginValidationIssue("error", "RECURSION_PROHIBITED", "Workflow '${wf.graphId}' must set allowRecursion=false.")
            }
            if (wf.limits.maxLoopIterations < 0 || wf.limits.maxLoopIterations > quotas.maxLoopIterations) {
                issues += PluginValidationIssue("error", "LOOP_LIMIT_EXCEEDED", "Workflow '${wf.graphId}' maxLoopIterations exceeds ${quotas.maxLoopIterations}.")
            }
            if (wf.limits.maxNodes > quotas.maxNodeCount || wf.nodes.size > quotas.maxNodeCount || wf.nodes.size > wf.limits.maxNodes) {
                issues += PluginValidationIssue("error", "TOO_MANY_NODES", "Workflow '${wf.graphId}' exceeds node budget.")
            }
            if (wf.limits.timeoutMs <= 0L || wf.limits.timeoutMs > quotas.maxExecutionMs) {
                issues += PluginValidationIssue("error", "EXECUTION_TIMEOUT_EXCEEDED", "Workflow '${wf.graphId}' timeout exceeds ${quotas.maxExecutionMs}ms.")
            }
            wf.capabilitiesUsed.forEach { cap ->
                validateCapDeclared(cap, "workflow '${wf.graphId}'", manifest.capabilities, hostProfile, issues)
            }
            totalGraphNodes += wf.nodes.size
            val wfNodeIds = wf.nodes.map { it.id }.toSet()
            if (wf.errorPath.isNotBlank()) {
                val errId = wf.errorPath.removePrefix("node.")
                if (errId !in wfNodeIds) {
                    issues += PluginValidationIssue("error", "BROKEN_CONNECTION", "Workflow '${wf.graphId}' errorPath '${wf.errorPath}' not found.")
                }
            }
            val adjacency = linkedMapOf<String, MutableList<String>>()
            wf.nodes.forEach { wn ->
                if (wn.type !in allowedWorkflowNodeTypes) {
                    issues += PluginValidationIssue("error", "UNKNOWN_NODE_TYPE", "Unknown workflow node type '${wn.type}' in '${wf.graphId}'.", wn.id)
                }
                if (wn.type == "logic.condition") {
                    if (wn.onTrue !in wfNodeIds || wn.onFalse !in wfNodeIds) {
                        issues += PluginValidationIssue("error", "BROKEN_CONNECTION", "Condition '${wn.id}' in '${wf.graphId}' has missing branch target.", wn.id)
                    } else {
                        adjacency.getOrPut(wn.id) { mutableListOf() }.apply {
                            add(wn.onTrue)
                            add(wn.onFalse)
                        }
                    }
                }
                if (wn.type == "write.record") {
                    if (wn.hostWrites != 0) {
                        issues += PluginValidationIssue("error", "HOST_DATA_ACCESS_DENIED", "Workflow node '${wn.id}' hostWrites must be 0.", wn.id)
                    }
                    if (wn.namespace != manifest.pluginId) {
                        issues += PluginValidationIssue("error", "STORAGE_NAMESPACE_MISMATCH", "Workflow node '${wn.id}' namespace must match '${manifest.pluginId}'.", wn.id)
                    }
                }
            }
            if (hasCycle(wfNodeIds, adjacency)) {
                issues += PluginValidationIssue("error", "GRAPH_CYCLE_PROHIBITED", "Workflow '${wf.graphId}' contains a directed cycle.")
            }
        }

        screensDoc.screens.forEach { screen ->
            if (screen.slot !in manifest.slots || screen.slot !in hostProfile.availableSlots) {
                issues += PluginValidationIssue("error", "UNKNOWN_SLOT", "Screen '${screen.id}' targets disallowed slot '${screen.slot}'.")
            }
            if (screen.limits.maxNodes > quotas.maxNodeCount || screen.nodes.size > quotas.maxNodeCount) {
                issues += PluginValidationIssue("error", "TOO_MANY_NODES", "Screen '${screen.id}' exceeds node limit.")
            }
            if (screen.limits.maxDepth > quotas.maxGraphDepth) {
                issues += PluginValidationIssue("error", "GRAPH_DEPTH_EXCEEDED", "Screen '${screen.id}' depth exceeds ${quotas.maxGraphDepth}.")
            }
            if (screen.limits.timeoutMs <= 0L || screen.limits.timeoutMs > quotas.maxExecutionMs) {
                issues += PluginValidationIssue("error", "EXECUTION_TIMEOUT_EXCEEDED", "Screen '${screen.id}' timeout exceeds ${quotas.maxExecutionMs}ms.")
            }
            if (screen.layout.minTouchTargetDp < 48 || !screen.layout.supportsLargeText || !screen.layout.supportsReducedMotion) {
                issues += PluginValidationIssue("error", "ACCESSIBILITY_VIOLATION", "Screen '${screen.id}' must support >=48dp touch targets, large text, and reduced motion.")
            }
            screen.themeTokens.values.forEach { tok ->
                if (!s2ThemeTokenMapping.containsKey(tok)) {
                    issues += PluginValidationIssue("error", "UNKNOWN_THEME_TOKEN", "Screen '${screen.id}' uses unknown theme token '$tok'.")
                }
            }
            totalGraphNodes += screen.nodes.size
            screen.nodes.forEach { node ->
                if (node.type !in allowedScreenNodeTypes) {
                    issues += PluginValidationIssue("error", "UNKNOWN_NODE_TYPE", "Unsupported screen node type '${node.type}'.", node.id)
                }
                if (node.minTouchTargetDp < 48) {
                    issues += PluginValidationIssue("error", "ACCESSIBILITY_VIOLATION", "Node '${node.id}' minTouchTargetDp (${node.minTouchTargetDp}) < 48.", node.id)
                }
                if (node.themeToken.isNotBlank() && !s2ThemeTokenMapping.containsKey(node.themeToken)) {
                    issues += PluginValidationIssue("error", "UNKNOWN_THEME_TOKEN", "Node '${node.id}' uses unknown theme token '${node.themeToken}'.", node.id)
                }
                node.requiredCapabilities.forEach { cap ->
                    validateCapDeclared(cap, "screen node '${node.id}'", manifest.capabilities, hostProfile, issues)
                }
                if (node.command.isNotBlank() && !commandMap.containsKey(node.command)) {
                    issues += PluginValidationIssue("error", "BROKEN_CONNECTION", "Button '${node.id}' references missing command '${node.command}'.", node.id)
                }
                if (node.source.isNotBlank() && node.source !in selectorIds) {
                    issues += PluginValidationIssue("error", "BROKEN_CONNECTION", "List '${node.id}' references missing selector '${node.source}'.", node.id)
                }
                node.itemTemplate?.itemActionButton?.let { btn ->
                    if (btn.minTouchTargetDp < 48) {
                        issues += PluginValidationIssue("error", "ACCESSIBILITY_VIOLATION", "Item button '${btn.id}' minTouchTargetDp < 48.", btn.id)
                    }
                    if (!commandMap.containsKey(btn.command)) {
                        issues += PluginValidationIssue("error", "BROKEN_CONNECTION", "Item button '${btn.id}' references missing command '${btn.command}'.", btn.id)
                    }
                }
            }
        }
        if (totalGraphNodes > quotas.maxNodeCount) {
            issues += PluginValidationIssue("error", "TOO_MANY_NODES", "Combined S2 graph node count ($totalGraphNodes) exceeds maxNodeCount=${quotas.maxNodeCount}.")
        }
    }

    private fun validateCapDeclared(
        cap: String,
        owner: String,
        declaredCaps: List<String>,
        hostProfile: HostCompatibilityProfile,
        issues: MutableList<PluginValidationIssue>
    ) {
        if (CapabilityRegistry.isExplicitlyDenied(cap)) {
            issues += PluginValidationIssue("error", "CAPABILITY_DENIED", "$owner uses denied capability '$cap'.")
        } else if (cap !in hostProfile.availableCapabilities) {
            issues += PluginValidationIssue("error", "UNKNOWN_CAPABILITY", "$owner uses unknown capability '$cap'.")
        } else if (cap !in declaredCaps) {
            issues += PluginValidationIssue("error", "CAPABILITY_MISMATCH", "$owner requires '$cap' without declaring it in manifest.capabilities.")
        }
    }

    private fun buildNormalizedDocument(
        manifest: S2PluginManifest,
        screensDoc: S2ScreensDocument,
        selectorsDoc: S2SelectorsDocument?,
        hostProfile: HostCompatibilityProfile,
        issues: MutableList<PluginValidationIssue>
    ): PluginDocument {
        val screen = screensDoc.screens.firstOrNull() ?: return PluginDocument()
        val vars = mutableListOf<PluginVariableDef>()
        val fields = mutableListOf<PluginFieldDef>()
        val docNodes = mutableListOf<PluginNodeDef>()
        val defaultCollection = selectorsDoc?.pluginLocalSelectors?.firstOrNull()?.id
            ?.removePrefix("plugin.records.")
            ?.ifBlank { "checkins" } ?: "checkins"

        var orderIdx = 0
        var submitLabel = "Save"
        var submitCap = PluginCapability.PLUGIN_STORAGE.id
        var deleteBtnSpec: S2ListActionButton? = null

        screen.nodes.forEach { sn ->
            when (sn.type) {
                "ui.card" -> {
                    val mappedTok = s2ThemeTokenMapping[sn.themeToken] ?: "surface"
                    docNodes += PluginNodeDef(
                        nodeId = sn.id,
                        type = PluginNodeType.CARD.id,
                        title = sn.title.ifBlank { screen.title },
                        body = sn.body,
                        orderIndex = orderIdx++,
                        themeToken = mappedTok,
                        capabilityRequired = sn.requiredCapabilities.firstOrNull() ?: PluginCapability.PLUGIN_METADATA.id,
                        accessibilityLabel = sn.accessibilityLabel
                    )
                }
                "form.enum" -> {
                    val varKey = normalizeS2VarKey(sn.id, "choice")
                    val opts = sn.options.map { it.value }
                    vars += PluginVariableDef(
                        key = varKey,
                        label = sn.label.ifBlank { varKey },
                        type = PluginValueType.ENUM.id,
                        defaultValue = "",
                        required = sn.required,
                        enumOptions = opts
                    )
                    fields += PluginFieldDef(
                        fieldId = sn.id,
                        label = sn.label.ifBlank { varKey },
                        targetVariable = varKey,
                        valueType = PluginValueType.ENUM.id,
                        required = sn.required,
                        enumOptions = opts,
                        accessibilityHint = sn.accessibilityLabel
                    )
                }
                "form.text" -> {
                    val varKey = normalizeS2VarKey(sn.id, "note")
                    val maxLen = sn.maxLength ?: hostProfile.quotas.maxNoteUnicodeChars
                    vars += PluginVariableDef(
                        key = varKey,
                        label = sn.label.ifBlank { varKey },
                        type = PluginValueType.TEXT.id,
                        defaultValue = "",
                        required = sn.required,
                        maxLength = maxLen
                    )
                    fields += PluginFieldDef(
                        fieldId = sn.id,
                        label = sn.label.ifBlank { varKey },
                        targetVariable = varKey,
                        valueType = PluginValueType.TEXT.id,
                        required = sn.required,
                        maxLength = maxLen,
                        placeholder = sn.placeholder,
                        accessibilityHint = sn.accessibilityLabel
                    )
                }
                "ui.button" -> {
                    if (sn.label.isNotBlank()) submitLabel = sn.label
                    if (sn.requiredCapabilities.isNotEmpty()) submitCap = sn.requiredCapabilities.first()
                }
                "ui.list" -> {
                    val col = sn.source.removePrefix("plugin.records.").ifBlank { defaultCollection }
                    val emptyMsg = screen.states["empty"]?.message ?: "No saved entries yet."
                    docNodes += PluginNodeDef(
                        nodeId = sn.id,
                        type = PluginNodeType.RECORD_LIST.id,
                        title = sn.label.ifBlank { "Recent Entries" },
                        body = "Stored only inside ${manifest.pluginId}.",
                        orderIndex = orderIdx++,
                        themeToken = "surfaceVariant",
                        capabilityRequired = sn.requiredCapabilities.firstOrNull() ?: PluginCapability.PLUGIN_STORAGE.id,
                        recordCollection = col,
                        emptyStateMessage = emptyMsg,
                        accessibilityLabel = sn.label
                    )
                    sn.itemTemplate?.itemActionButton?.let { btn -> deleteBtnSpec = btn }
                }
                else -> {
                    issues += PluginValidationIssue("error", "UNKNOWN_NODE_TYPE", "Unsupported screen node '${sn.type}'.", sn.id)
                }
            }
        }

        if (fields.isNotEmpty()) {
            val formNode = PluginNodeDef(
                nodeId = "form_checkin",
                type = PluginNodeType.FORM.id,
                title = screen.title,
                body = screen.subtitle.ifBlank { "Saved locally in plugin storage." },
                orderIndex = 1,
                themeToken = "surface",
                actionLabel = submitLabel,
                capabilityRequired = submitCap,
                recordCollection = defaultCollection,
                fields = fields,
                accessibilityLabel = "${screen.title} form"
            )
            val listIndex = docNodes.indexOfFirst { it.type == PluginNodeType.RECORD_LIST.id }
            if (listIndex >= 0) {
                docNodes.add(listIndex, formNode)
            } else {
                docNodes.add(formNode)
            }
        }

        deleteBtnSpec?.let { delBtn ->
            docNodes += PluginNodeDef(
                nodeId = "delete_checkin",
                type = PluginNodeType.DELETE_RECORD.id,
                title = delBtn.label.ifBlank { "Delete Entry" },
                body = "Remove one selected plugin record after explicit confirmation.",
                orderIndex = docNodes.size,
                themeToken = "error",
                actionLabel = delBtn.label.ifBlank { "Delete" },
                capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
                recordCollection = defaultCollection,
                requiresConfirmation = true,
                confirmationPrompt = "Delete this plugin-owned entry? This cannot be undone.",
                accessibilityLabel = delBtn.accessibilityLabel.ifBlank { "Delete selected entry" }
            )
        }

        val reindexed = docNodes.mapIndexed { idx, n -> n.copy(orderIndex = idx) }
        return PluginDocument(
            schemaVersion = 1,
            variables = vars,
            nodes = reindexed,
            connections = emptyList()
        )
    }

    private fun hasCycle(nodes: Set<String>, adjacency: Map<String, List<String>>): Boolean {
        val state = hashMapOf<String, Int>()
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

    private fun parseSemverTriple(raw: String): Triple<Int, Int, Int>? {
        val parts = raw.trim().split('.')
        if (parts.size != 3) return null
        val a = parts[0].toIntOrNull() ?: return null
        val b = parts[1].toIntOrNull() ?: return null
        val c = parts[2].toIntOrNull() ?: return null
        return Triple(a, b, c)
    }

    private fun compareSemver(a: Triple<Int, Int, Int>, b: Triple<Int, Int, Int>): Int {
        if (a.first != b.first) return a.first.compareTo(b.first)
        if (a.second != b.second) return a.second.compareTo(b.second)
        return a.third.compareTo(b.third)
    }

    private fun isMinHostVersionSatisfied(minHost: String, currentHost: String): Boolean {
        val minT = parseSemverTriple(minHost) ?: return false
        val curT = parseSemverTriple(currentHost) ?: return false
        return compareSemver(curT, minT) >= 0
    }

    private fun isApiRangeCompatible(rangeSpec: String, hostApiMajor: Int): Boolean {
        val hostVer = Triple(hostApiMajor, 0, 0)
        val tokens = rangeSpec.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return false
        return tokens.all { tok ->
            when {
                tok.startsWith(">=") -> parseSemverTriple(tok.removePrefix(">="))?.let { compareSemver(hostVer, it) >= 0 } ?: false
                tok.startsWith("<=") -> parseSemverTriple(tok.removePrefix("<="))?.let { compareSemver(hostVer, it) <= 0 } ?: false
                tok.startsWith(">") -> parseSemverTriple(tok.removePrefix(">"))?.let { compareSemver(hostVer, it) > 0 } ?: false
                tok.startsWith("<") -> parseSemverTriple(tok.removePrefix("<"))?.let { compareSemver(hostVer, it) < 0 } ?: false
                tok.startsWith("==") -> parseSemverTriple(tok.removePrefix("=="))?.let { compareSemver(hostVer, it) == 0 } ?: false
                else -> parseSemverTriple(tok)?.let { it.first == hostApiMajor } ?: false
            }
        }
    }

    private fun normalizeS2VarKey(rawId: String, fallback: String): String {
        val cleaned = rawId
            .removeSuffix("Field")
            .lowercase()
            .replace(Regex("[^a-z0-9_]"), "_")
            .trim('_')
        val candidate = when {
            cleaned.isEmpty() -> fallback
            !cleaned[0].isLetter() -> "v_$cleaned"
            else -> cleaned
        }.take(40)
        return if (PluginCryptoAndPath.isValidVarKey(candidate)) candidate else fallback
    }
}
