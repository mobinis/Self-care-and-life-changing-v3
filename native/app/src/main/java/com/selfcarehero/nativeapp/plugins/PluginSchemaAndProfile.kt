package com.selfcarehero.nativeapp.plugins

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest
import java.text.Normalizer
import java.time.Instant
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Cairn Offline Declarative Plugin Platform (v1) & Visual Builder Engine.
 *
 * Strictly additive, offline, and deny-by-default:
 * - Zero APK/AAB/DEX/JAR/SO/ELF/JNI/reflection/ClassLoader/shell/WebView/JS/network execution.
 * - Zero access to Room v4 (`AppDatabase`), host JSON vault (`STORAGE_VERSION = 25`),
 *   AlarmManager, DirectBoot, BootReceiver, HardAlarmActivity, AlarmRingingService,
 *   protected notification channels, watchdogs, PIN/security, or AndroidManifest identity.
 * - First implementation allowlist permits ONLY:
 *   `plugin.metadata`, `plugin.storage`, `plugin.themeTokens`, `plugin.localComputation`.
 */
object PluginPlatformJson {
    val json: Json = Json {
        ignoreUnknownKeys = false
        encodeDefaults = true
        prettyPrint = true
        isLenient = false
    }

    val compactJson: Json = Json {
        ignoreUnknownKeys = false
        encodeDefaults = true
        prettyPrint = false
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
    val maxFileCount: Int = 32,
    val maxNodeCount: Int = 100,
    val maxEdgeCount: Int = 128,
    val maxVariableCount: Int = 24,
    val maxGraphDepth: Int = 10,
    val maxLoopIterations: Int = 64,
    val maxExecutionMs: Long = 2000L,
    val maxInstanceStateBytes: Int = 65_536,
    val maxRecordsPerCollection: Int = 500,
    val maxPayloadStringChars: Int = 2_000,
    val maxNoteUnicodeChars: Int = 280,
    val maxAssetBytes: Int = 65_536,
    val maxZipCompressionRatio: Int = 25,
    // Phase 4 Tier-2 quota ceilings [D-004]
    val maxTier2PackageBytes: Int = 1_048_576,
    val maxTier2FileCount: Int = 64,
    val maxTier2NodeCount: Int = 250,
    val maxTier2EdgeCount: Int = 320,
    val maxTier2VariableCount: Int = 64,
    val maxTier2LoopIterations: Int = 256,
    val maxTier2InstanceStateBytes: Int = 2_097_152,
    val maxTier2RecordsPerCollection: Int = 5_000,
    val maxTier2PayloadStringChars: Int = 12_000
)

@Serializable
data class HostCompatibilityProfile(
    val productId: String = "io.github.mobinis.cairn",
    val namespace: String = "com.selfcarehero.nativeapp",
    val hostVersionName: String = "3.5.0",
    val hostVersionCode: Int = 36,
    val sourceRevision: String = "UNKNOWN",
    val pluginApiVersion: Int = 1,
    val pluginApiSemverRange: String = ">=1.0.0 <2.0.0",
    val packageFormatVersion: Int = 1,
    val supportedPackageSchemaVersions: List<Int> = listOf(1),
    val acceptedManifestFields: List<String> = listOf(
        "schemaVersion", "pluginApiVersion", "pluginId", "version", "versionCode", "tier",
        "displayName", "description", "author", "license", "provenance",
        "signatureStatus", "iconName", "minHostVersionCode", "maxHostVersionCode",
        "targetSlots", "requestedCapabilities", "networkAllowed", "alarmsAllowed",
        "notificationsAllowed", "backgroundWorkAllowed", "storage",
        "entryDocument", "integrityFile", "assets", "localizationKeys",
        "dataSchemaVersion", "migrations"
    ),
    val supportedNodeTypes: List<String> = PluginNodeType.entries.map { it.id },
    val supportedValueTypes: List<String> = PluginValueType.entries.map { it.id },
    val availableSlots: List<String> = PluginSlotId.entries.map { it.id },
    val availableCapabilities: List<String> = PluginCapability.entries.map { it.id },
    val deniedCapabilities: List<String> = CapabilityRegistry.explicitlyDeniedCapabilities,
    val localAiAssistStatus: String = "UNAVAILABLE_NEEDS_DECISION",
    val supportedTiers: List<Int> = listOf(1, 2, 3, 4),
    val plannedOrDeferredTiers: List<Int> = emptyList(),
    val hostNativeOnlyTiers: List<Int> = listOf(5),
    val allowedThemeTokens: List<String> = PluginThemeTokenRegistry.allowedTokens,
    val lifecycleStates: List<String> = PluginLifecycleState.entries.map { it.id },
    val executionCancellable: Boolean = true,
    val migrationAndRollbackRules: String = "Forward-safe plugin storage migrations only; rollback restores previous validated snapshot in disabled state pending user review; incompatible downgrades are blocked rather than destroying data.",
    val backupAndImportBehavior: String = "Plugin-owned records are isolated from host encrypted backups and Room v4 by default; plugin-only JSON export/import validates schema, ID, and quotas separately.",
    val accessibilityRequirements: List<String> = listOf(
        "Minimum 48dp touch targets on interactive controls",
        "Explicit contentDescription/stateDescription and liveRegion alerts",
        "Material 3 semantic color tokens only (no hardcoded dark/light hex bypass)",
        "Full outline/list alternative for drag-and-drop actions",
        "Respect host reduced-motion settings"
    ),
    val offlineBehavior: String = "OFFLINE_ONLY_NO_NETWORK",
    val quotas: PluginQuotas = PluginQuotas(),
    val protectedBoundaries: List<String> = ProtectedBoundaryRegistry.protectedSubsystems,
    val unsupportedFeatures: List<String> = listOf(
        "Tier 5 hardware wearable SDK telemetry sync & unmediated host OS ringtone receiver injection"
    ),
    val profileContractVersion: Int = 1,
    val verificationState: String = "PHASE_7_TIER4_APPEARANCE_MEDIA_ON_DISK_BUILD_UNVERIFIED_IN_CONTAINER"
) {
    fun quotasForTier(tier: Int): PluginQuotas = if (tier >= 2) {
        quotas.copy(
            maxPackageBytes = quotas.maxTier2PackageBytes,
            maxFileCount = quotas.maxTier2FileCount,
            maxNodeCount = quotas.maxTier2NodeCount,
            maxEdgeCount = quotas.maxTier2EdgeCount,
            maxVariableCount = quotas.maxTier2VariableCount,
            maxLoopIterations = quotas.maxTier2LoopIterations,
            maxInstanceStateBytes = quotas.maxTier2InstanceStateBytes,
            maxRecordsPerCollection = quotas.maxTier2RecordsPerCollection,
            maxPayloadStringChars = quotas.maxTier2PayloadStringChars
        )
    } else {
        quotas
    }
}

object ProtectedBoundaryRegistry {
    val protectedSubsystems: List<String> = listOf(
        "AlarmManager and alarm scheduling (alarms/*)",
        "Direct Boot storage (DeviceProtectedAlarmStore, DirectBootAlarmCodec)",
        "Boot/time receivers (BootReceiver, AlarmReceiver)",
        "Ringing/full-screen alarm services (HardAlarmActivity, AlarmRingingService)",
        "Protected notification channels (AlarmChannelManager)",
        "Watchdogs and diagnostics (AlarmWatchdogWorker, DeviceSelfTestRunner)",
        "PIN/security & keystore cipher (PinSecurity, PinAttemptLimiter, AndroidKeystoreJournalCipher)",
        "Application ID (io.github.mobinis.cairn), namespace (com.selfcarehero.nativeapp), signing & AndroidManifest.xml",
        "Host Room AppDatabase v4 (data/*), DataStore & JSON Vault STORAGE_VERSION=25",
        "Host migrations (1->2->3->4) and host backup/import (BackupEngine, BackupSafManager)"
    )

    val forbiddenExtensions: Set<String> = setOf(
        "apk", "aab", "dex", "jar", "so", "elf", "dll", "exe", "sh", "bat", "cmd",
        "ps1", "js", "mjs", "cjs", "ts", "tsx", "jsx", "html", "htm", "xhtml",
        "class", "wasm", "py", "rb", "pl", "php", "kt", "java",
        "zip", "7z", "rar", "tar", "gz", "bz2", "xz"
    )

    val forbiddenPaths: Set<String> = setOf(
        "androidmanifest.xml",
        "classes.dex",
        "resources.arsc"
    )

    val forbiddenContentPatterns: List<Regex> = listOf(
        Regex("https?://", RegexOption.IGNORE_CASE),
        Regex("wss?://", RegexOption.IGNORE_CASE),
        Regex("ftp://", RegexOption.IGNORE_CASE),
        Regex("<script\\b", RegexOption.IGNORE_CASE),
        Regex("\\bjavascript:", RegexOption.IGNORE_CASE),
        Regex("\\bRuntime\\.getRuntime\\b"),
        Regex("\\bProcessBuilder\\b"),
        Regex("\\bClassLoader\\b"),
        Regex("\\bSystem\\.loadLibrary\\b"),
        Regex("\\bAlarmManager\\b"),
        Regex("\\bDirectBoot", RegexOption.IGNORE_CASE),
        Regex("\\bWebView\\b")
    )
}

object PluginThemeTokenRegistry {
    val allowedTokens: List<String> = listOf(
        "surface",
        "surfaceVariant",
        "primary",
        "secondary",
        "error"
    )

    val tokenDescriptions: Map<String, String> = linkedMapOf(
        "surface" to "MaterialTheme.colorScheme.surface card container with onSurface text",
        "surfaceVariant" to "MaterialTheme.colorScheme.surfaceVariant card container with onSurfaceVariant secondary text",
        "primary" to "MaterialTheme.colorScheme.primaryContainer emphasis card with primary ink",
        "secondary" to "MaterialTheme.colorScheme.secondaryContainer ember accent card",
        "error" to "MaterialTheme.colorScheme.errorContainer validation/error surface with error ink"
    )
}

enum class PluginLifecycleState(val id: String) {
    DISCOVERED("discovered"),
    VALIDATED("validated"),
    STAGED("staged"),
    INSTALLED("installed"),
    ENABLED("enabled"),
    DISABLED("disabled"),
    QUARANTINED("quarantined"),
    REMOVED("removed"),
    UNINSTALLED("uninstalled")
}

enum class PluginSlotId(
    val id: String,
    val label: String,
    val description: String,
    val isTier3Contribution: Boolean = false
) {
    APPROVED_PLUGIN_DETAIL(
        id = "approved.plugin.detail",
        label = "Plugin Detail Slot",
        description = "Host-owned full detail container inside PluginDetailScreen; host owns Scaffold, top bar, back navigation, lock gate, and error boundaries.",
        isTier3Contribution = false
    ),
    TODAY_QUICK_ACTION(
        id = "today_quick_action",
        label = "Today Quick Action",
        description = "Quick action shortcut on Today screen.",
        isTier3Contribution = false
    ),
    HOME_CARD(
        id = "home.card",
        label = "Today Home Card",
        description = "Bounded, error-isolated summary card slot inside TodayScreen; host enforces node budgets and redacts all private records.",
        isTier3Contribution = true
    ),
    QUICK_ACTION(
        id = "quick.action",
        label = "Today Quick Action",
        description = "Bounded quick action chip/card strip on TodayScreen triggering isolated plugin actions or confirmed broker proposals.",
        isTier3Contribution = true
    ),
    GROWTH_HUB(
        id = "growth.hub",
        label = "Growth Hub Contribution",
        description = "Opt-in companion section inside GrowthScreen alongside host domains and systems.",
        isTier3Contribution = true
    ),
    SYSTEMS_SPECIALIST_HUB(
        id = "systems.specialist_hub",
        label = "Systems Specialist Hub",
        description = "Specialist system rhythm card inside Growth -> Life Systems.",
        isTier3Contribution = true
    ),
    INSIGHTS_TOOL(
        id = "insights.tool",
        label = "Insights Companion Tool",
        description = "Offline interpretive reflection tool slot on InsightsScreen.",
        isTier3Contribution = true
    ),
    TIME_BLOCK_COMPANION(
        id = "time_block.companion",
        label = "Time-Block Companion",
        description = "Bounded companion card on TimeBlockingScreen with redacted minute/next-window projections only.",
        isTier3Contribution = true
    ),
    SETTINGS_SECTION(
        id = "settings.section",
        label = "Settings Add-On Section",
        description = "Sandboxed customization/status card inside SettingsScreen (zero PIN/Keystore/alarm mutation).",
        isTier3Contribution = true
    ),
    SEARCH_PROVIDER(
        id = "search.provider",
        label = "Local Federated Search Provider",
        description = "Opt-in local keyword search contributor queried strictly within this plugin's isolated namespace.",
        isTier3Contribution = true
    );

    companion object {
        fun fromId(id: String): PluginSlotId? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Capability allowlist (4 core + 5 Tier-3 host contribution + 6 Tier-4 appearance/media = 15 allowed capabilities).
 */
enum class PluginCapability(
    val id: String,
    val title: String,
    val description: String,
    val tier: Int
) {
    PLUGIN_METADATA(
        id = "plugin.metadata",
        title = "Read Own Package Metadata",
        description = "Read this plugin's own declared name, version, description, and schema info.",
        tier = 0
    ),
    PLUGIN_STORAGE(
        id = "plugin.storage",
        title = "Isolated Plugin Storage",
        description = "Create, list, and confirm-delete private records strictly inside this plugin's own storage namespace.",
        tier = 0
    ),
    PLUGIN_THEME_TOKENS(
        id = "plugin.themeTokens",
        title = "Host Semantic Theme Tokens",
        description = "Use Cairn Material 3 semantic surface, primary, secondary, and error theme tokens and accessible defaults.",
        tier = 0
    ),
    PLUGIN_LOCAL_COMPUTATION(
        id = "plugin.localComputation",
        title = "Bounded Local Computation",
        description = "Run deterministic form validation, enum checks, idempotency deduplication, and local variable updates offline.",
        tier = 0
    ),
    PLUGIN_SLOT_CONTRIBUTE(
        id = "plugin.slot.contribute",
        title = "Host Contribution Slots",
        description = "Render bounded, error-isolated declarative cards inside opt-in Today, Growth, Systems, Time Blocking, Insights, Settings, or Search slots.",
        tier = 3
    ),
    PLUGIN_PROJECTION_TODAY_SUMMARY(
        id = "plugin.projection.todaySummary",
        title = "Redacted Today Summary Projection",
        description = "Read strictly redacted daily counts (done/open tasks, energy tier, active systems) with zero personal notes or PINs.",
        tier = 3
    ),
    PLUGIN_PROJECTION_TIME_BLOCK_SUMMARY(
        id = "plugin.projection.timeBlockSummary",
        title = "Redacted Time-Block Summary Projection",
        description = "Read strictly redacted daily planned/completed minutes and next block window with zero private task notes.",
        tier = 3
    ),
    PLUGIN_COMMAND_QUEUE_SUGGESTION(
        id = "plugin.command.queueSuggestion",
        title = "User-Confirmed Suggestion Queue",
        description = "Propose an uncommitted habit or time-block draft suggestion; applies ONLY after explicit user confirmation inside the rate-limited broker.",
        tier = 3
    ),
    PLUGIN_COMMAND_OPEN_HOST_ROUTE(
        id = "plugin.command.openHostRoute",
        title = "User-Confirmed Safe Navigation",
        description = "Navigate to an approved non-sensitive host tab on explicit user tap (never triggers alarms or lock settings).",
        tier = 3
    ),
    PLUGIN_APPEARANCE_THEME_PACK(
        id = "plugin.appearance.themePack",
        title = "WCAG-Audited Theme Pack",
        description = "Declare light/dark palette tokens validated offline for >= 4.5:1 text / >= 3.0:1 UI contrast with automatic rollback.",
        tier = 4
    ),
    PLUGIN_APPEARANCE_FONT_PACK(
        id = "plugin.appearance.fontPack",
        title = "Local Font Pack & Scale",
        description = "Select allowlisted local typography pairings and dynamic scale multipliers without remote font URLs.",
        tier = 4
    ),
    PLUGIN_APPEARANCE_MOTION_PACK(
        id = "plugin.appearance.motionPack",
        title = "Bounded Motion & Animation Pack",
        description = "Declare <= 350ms easing presets that automatically collapse to 0ms when host reduced-motion is enabled.",
        tier = 4
    ),
    PLUGIN_MEDIA_AUDIO_PACK(
        id = "plugin.media.audioPack",
        title = "Offline Non-Alarm Audio Pack",
        description = "Play bounded procedural mindfulness chimes and focus bells strictly outside protected phone alarm channels.",
        tier = 4
    ),
    PLUGIN_MEDIA_RINGTONE_CATALOG(
        id = "plugin.media.ringtoneCatalog",
        title = "Guarded Ringtone Catalog Preview",
        description = "Browse and preview user-confirmed mindfulness cue tones isolated from Direct Boot and phone alarm channels.",
        tier = 4
    ),
    PLUGIN_APPEARANCE_WATCH_CATALOG(
        id = "plugin.appearance.watchCatalog",
        title = "Preview-Only Watch & Dial Catalog",
        description = "Preview radial dials and watch faces offline inside Cairn Studio (hardware wearable sync remains preview-only).",
        tier = 4
    );

    companion object {
        fun fromId(id: String): PluginCapability? = entries.firstOrNull { it.id == id }
    }
}

object CapabilityRegistry {
    val allowedCapabilities: List<PluginCapability> = PluginCapability.entries.toList()
    val allowedIds: Set<String> = allowedCapabilities.map { it.id }.toSet()

    val explicitlyDeniedCapabilities: List<String> = listOf(
        "host.read.*",
        "host.write.*",
        "host.navigate.*",
        "host.read.today_summary",
        "host.write.practice_checkin",
        "host.navigate.approved_slot",
        "host.alarm.*",
        "host.reminder.*",
        "host.notification.*",
        "host.background.*",
        "host.network.*",
        "host.filesystem.*",
        "host.contacts.*",
        "host.location.*",
        "host.microphone.*",
        "host.camera.*",
        "host.media.*",
        "host.direct_boot.*",
        "host.intent.*",
        "host.room.*",
        "host.datastore.*",
        "host.security.*",
        "host.identity.*",
        "host.manifest.*",
        "host.webview.*",
        "host.reflection.*"
    )

    fun isExplicitlyDenied(capabilityId: String): Boolean {
        if (capabilityId in allowedIds) return false
        if (capabilityId in explicitlyDeniedCapabilities) return true
        return explicitlyDeniedCapabilities.any { pattern ->
            pattern.endsWith(".*") && capabilityId.startsWith(pattern.removeSuffix("*"))
        }
    }
}

data class BrokerAuthorizationResult(
    val allowed: Boolean,
    val capability: String,
    val reason: String
)

/**
 * Deny-by-default capability broker enforced before staging activation, rendering, and action execution.
 */
object PluginCapabilityBroker {
    fun authorize(
        manifest: PluginManifest,
        approvedCapabilities: Set<String>,
        requiredCapability: String?
    ): BrokerAuthorizationResult {
        if (requiredCapability.isNullOrBlank()) {
            return BrokerAuthorizationResult(
                allowed = false,
                capability = "",
                reason = "Deny-by-default: missing required capability declaration."
            )
        }
        if (CapabilityRegistry.isExplicitlyDenied(requiredCapability) ||
            PluginCapability.fromId(requiredCapability) == null
        ) {
            return BrokerAuthorizationResult(
                allowed = false,
                capability = requiredCapability,
                reason = "Capability '$requiredCapability' is denied by host security policy."
            )
        }
        if (requiredCapability !in manifest.requestedCapabilities) {
            return BrokerAuthorizationResult(
                allowed = false,
                capability = requiredCapability,
                reason = "Capability '$requiredCapability' was not declared in manifest.requestedCapabilities."
            )
        }
        if (requiredCapability !in approvedCapabilities) {
            return BrokerAuthorizationResult(
                allowed = false,
                capability = requiredCapability,
                reason = "Permission '$requiredCapability' has not been granted by user."
            )
        }
        return BrokerAuthorizationResult(
            allowed = true,
            capability = requiredCapability,
            reason = "Authorized by host capability broker."
        )
    }

    fun filterSafeGrantSet(
        manifest: PluginManifest,
        userApprovedCapabilities: Collection<String>
    ): List<String> {
        return userApprovedCapabilities
            .filter { cap ->
                PluginCapability.fromId(cap) != null &&
                    !CapabilityRegistry.isExplicitlyDenied(cap) &&
                    cap in manifest.requestedCapabilities
            }
            .distinct()
    }
}

enum class PluginNodeType(val id: String, val label: String, val requiredCapabilityDefault: String?) {
    CARD("card", "Summary Card", PluginCapability.PLUGIN_METADATA.id),
    FORM("form", "Input Form", PluginCapability.PLUGIN_STORAGE.id),
    RECORD_LIST("record_list", "Recent Records List", PluginCapability.PLUGIN_STORAGE.id),
    STATE_WRITE("state_write", "Write Plugin Record", PluginCapability.PLUGIN_STORAGE.id),
    DELETE_RECORD("delete_record", "Delete Plugin Record (Confirmed)", PluginCapability.PLUGIN_STORAGE.id),
    VARIABLE_SET("variable_set", "Set Local Variable", PluginCapability.PLUGIN_LOCAL_COMPUTATION.id),
    CONFIRMATION("confirmation", "Confirm Step", PluginCapability.PLUGIN_LOCAL_COMPUTATION.id),
    CONTAINER("container", "Section Container", null),
    NAVIGATE_ROUTE("navigate_route", "Sub-Screen Route Link", PluginCapability.PLUGIN_LOCAL_COMPUTATION.id),
    SEARCH_BAR("search_bar", "Local Search & Filter", PluginCapability.PLUGIN_STORAGE.id),
    TIMER_COUNTDOWN("timer_countdown", "Bounded UI Countdown", PluginCapability.PLUGIN_LOCAL_COMPUTATION.id),
    DISTILL_NOTE("distill_note", "Rule-Based Distiller", PluginCapability.PLUGIN_LOCAL_COMPUTATION.id),
    WIKILINK_INDEX("wikilink_index", "[[WikiLink]] Backlinks", PluginCapability.PLUGIN_STORAGE.id);

    companion object {
        fun fromId(id: String): PluginNodeType? = entries.firstOrNull { it.id == id }
    }
}

enum class PluginValueType(val id: String) {
    TEXT("text"),
    ENUM("enum"),
    BOOLEAN("boolean"),
    NUMBER("number"),
    DURATION_MINUTES("duration_minutes"),
    UTC_TIMESTAMP("utc_timestamp"),
    RECORD_LIST("record_list");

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
    EMPTY_OFFLINE("Empty Offline"),
    SAVED_RECORD("Saved Calm Record"),
    MISSING_PERMISSIONS("Denied Permissions"),
    BOUNDARY_QUOTA("Quota / Length Check")
}

@Serializable
data class PluginStorageSpec(
    val namespace: String = "",
    val schemaVersion: Int = 1,
    val quotaBytes: Int = 65_536,
    val retention: String = "user-controlled"
)

@Serializable
data class PluginManifest(
    val schemaVersion: Int = 1,
    val pluginApiVersion: Int = 1,
    val pluginId: String,
    val version: String = "1.0.0",
    val versionCode: Int = 1,
    val tier: Int = 1,
    val displayName: String,
    val description: String = "",
    val author: String = "",
    val license: String = "MIT",
    val provenance: String = "local_unsigned_dev",
    val signatureStatus: String = "UNSIGNED_DEVELOPMENT_HUMAN_REVIEW_REQUIRED",
    val iconName: String = "extension",
    val minHostVersionCode: Int = 36,
    val maxHostVersionCode: Int = 999,
    val targetSlots: List<String> = listOf(PluginSlotId.APPROVED_PLUGIN_DETAIL.id),
    val requestedCapabilities: List<String> = listOf(
        PluginCapability.PLUGIN_METADATA.id,
        PluginCapability.PLUGIN_STORAGE.id,
        PluginCapability.PLUGIN_THEME_TOKENS.id,
        PluginCapability.PLUGIN_LOCAL_COMPUTATION.id
    ),
    val networkAllowed: Boolean = false,
    val alarmsAllowed: Boolean = false,
    val notificationsAllowed: Boolean = false,
    val backgroundWorkAllowed: Boolean = false,
    val storage: PluginStorageSpec = PluginStorageSpec(),
    val entryDocument: String = "document.json",
    val integrityFile: String = "SHA256SUMS.json",
    val assets: List<String> = emptyList(),
    val localizationKeys: Map<String, String> = emptyMap(),
    val dataSchemaVersion: Int = 1,
    val migrations: List<String> = emptyList()
)

@Serializable
data class PluginScreenRouteDef(
    val routeId: String = "main",
    val title: String = "Main Screen",
    val description: String = ""
)

@Serializable
data class PluginCollectionDef(
    val collectionId: String,
    val title: String = "",
    val searchableFields: List<String> = emptyList(),
    val supportsTags: Boolean = true,
    val supportsDrafts: Boolean = true
)

@Serializable
data class PluginVariableDef(
    val key: String,
    val label: String,
    val type: String = PluginValueType.TEXT.id,
    val defaultValue: String = "",
    val required: Boolean = false,
    val enumOptions: List<String> = emptyList(),
    val maxLength: Int? = null,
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
    val enumOptions: List<String> = emptyList(),
    val maxLength: Int? = null,
    val placeholder: String = "",
    val accessibilityHint: String = ""
)

@Serializable
data class PluginVisibilityCondition(
    val variableKey: String,
    val operator: String = "equals", // "equals" | "not_equals" | "non_empty"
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
    val recordCollection: String? = null,
    val targetVariable: String? = null,
    val targetValue: String? = null,
    val requiresConfirmation: Boolean = false,
    val confirmationPrompt: String = "",
    val emptyStateMessage: String = "No saved entries yet.",
    val visibilityCondition: PluginVisibilityCondition? = null,
    val fields: List<PluginFieldDef> = emptyList(),
    val accessibilityLabel: String = "",
    val parentId: String? = null,
    val minTouchTargetDp: Int = 48,
    // Phase 4 Tier-2 multi-screen & local domain properties
    val routeId: String = "main",
    val targetRouteId: String? = null,
    val targetRouteArgs: Map<String, String> = emptyMap(),
    val timerMinutes: Int = 5,
    val sourceNodeId: String? = null,
    val linkTargetCollection: String? = null,
    // Phase 5 Tier-2 Visual Authoring UI properties
    val debounceMs: Int = 300,
    val autoPause: Boolean = true,
    val soundHook: String? = null,
    val includeBacklinks: Boolean = true,
    val excludeArchived: Boolean = true,
    val allowDanglingCreation: Boolean = true,
    val hostCommand: PluginHostCommandTrigger? = null
)

@Serializable
data class PluginHostCommandTrigger(
    val label: String,
    val commandType: String,
    val title: String,
    val summary: String,
    val targetRoute: String? = null,
    val suggestionKind: String? = null,
    val suggestionDurationMin: Int? = null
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
    val routes: List<PluginScreenRouteDef> = emptyList(),
    val collections: List<PluginCollectionDef> = emptyList(),
    val variables: List<PluginVariableDef> = emptyList(),
    val nodes: List<PluginNodeDef> = emptyList(),
    val connections: List<PluginConnectionDef> = emptyList(),
    val appearancePack: PluginAppearancePackBundle? = null
)

@Serializable
data class PluginPackageBundle(
    val manifest: PluginManifest,
    val document: PluginDocument,
    val sha256Sums: Map<String, String> = emptyMap(),
    val manifestSha256: String = ""
)

typealias PluginSchema = PluginDocument

@Serializable
data class InstalledPluginRecord(
    val pluginId: String,
    val installationId: String,
    val displayName: String,
    val description: String = "",
    val activeVersion: String,
    val activeVersionCode: Int,
    val tier: Int = 1,
    val previousVersion: String? = null,
    val previousVersionCode: Int? = null,
    val lifecycleState: String = PluginLifecycleState.INSTALLED.id,
    val provenance: String = "local_unsigned_dev",
    val signatureStatus: String = "UNSIGNED_DEVELOPMENT_HUMAN_REVIEW_REQUIRED",
    val targetSlots: List<String> = listOf(PluginSlotId.APPROVED_PLUGIN_DETAIL.id),
    val approvedCapabilities: List<String> = emptyList(),
    val manifestSha256: String = "",
    val dataSchemaVersion: Int = 1,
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
data class PluginRecordItem(
    val id: String,
    val pluginId: String,
    val schemaVersion: Int = 1,
    val fields: Map<String, String> = emptyMap(),
    val summary: String = "",
    val createdAt: String,
    val updatedAt: String,
    val idempotencyKey: String,
    val tags: List<String> = emptyList(),
    val isDraft: Boolean = false,
    val isFavorite: Boolean = false,
    val isArchived: Boolean = false,
    val wikiLinks: List<String> = emptyList(),
    val editHistoryCount: Int = 0
)

@Serializable
data class PluginInstanceState(
    val pluginId: String,
    val installationId: String,
    val dataSchemaVersion: Int = 1,
    val packageFingerprint: String = "",
    val migrationVersion: Int = 1,
    val displayName: String = "",
    val values: Map<String, String> = emptyMap(),
    val lists: Map<String, List<String>> = emptyMap(),
    val records: Map<String, List<PluginRecordItem>> = emptyMap(),
    val processedCorrelationIds: List<String> = emptyList(),
    val updatedAtEpochMs: Long = 0L,
    val activeRouteId: String = "main",
    val routeStack: List<String> = emptyList(),
    val routeArgs: Map<String, String> = emptyMap()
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
    val recordCollections: Map<String, List<PluginRecordItem>> = emptyMap(),
    val errorMessage: String? = null,
    val activeRouteId: String = "main",
    val availableRoutes: List<PluginScreenRouteDef> = emptyList(),
    val routeStack: List<String> = emptyList(),
    val wikiLinkIndex: WikiLinkIndexReport? = null
)

data class PluginActionExecutionContext(
    val pluginId: String,
    val installationId: String,
    val schemaVersion: Int,
    val capabilityName: String,
    val correlationId: String,
    val nowEpochMs: Long = System.currentTimeMillis(),
    val targetRecordId: String? = null,
    val confirmed: Boolean = false,
    val cancelled: Boolean = false
)

data class PluginExecutionResult(
    val status: String, // "applied" | "duplicate" | "rejected" | "cancelled"
    val reason: String = "",
    val nextState: PluginInstanceState
)

@Serializable
data class EditorDraftDocument(
    val draftId: String,
    val pluginId: String,
    val displayName: String,
    val description: String,
    val version: String = "1.0.0",
    val tier: Int = 1,
    val targetSlots: List<String> = listOf(PluginSlotId.APPROVED_PLUGIN_DETAIL.id),
    val requestedCapabilities: List<String> = listOf(
        PluginCapability.PLUGIN_METADATA.id,
        PluginCapability.PLUGIN_STORAGE.id,
        PluginCapability.PLUGIN_THEME_TOKENS.id,
        PluginCapability.PLUGIN_LOCAL_COMPUTATION.id
    ),
    val manifestExtraCapabilities: List<String> = emptyList(),
    val document: PluginDocument = PluginDocument(),
    val updatedAtEpochMs: Long = 0L,
    val contextVersion: String = "3.5.0/api-1",
    val originType: String = "local_draft_unsigned",
    val trustLabel: String = "LOCAL DRAFT / UNSIGNED / NOT YET VERIFIED",
    val routes: List<BuilderRouteDef> = emptyList(),
    val screens: List<BuilderScreenDef> = emptyList(),
    val components: List<BuilderComponentDef> = emptyList(),
    val workflows: List<BuilderWorkflowDef> = emptyList(),
    val collections: List<BuilderCollectionDef> = emptyList(),
    val queries: List<BuilderQueryDef> = emptyList(),
    val hostContributions: List<BuilderHostContributionDecl> = emptyList(),
    val assets: List<BuilderAssetRef> = emptyList(),
    val tests: List<BuilderTestCaseDecl> = emptyList(),
    val editorMetadata: BuilderEditorMetadata = BuilderEditorMetadata()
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
    val defaultCollection: String? = null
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
    val issues: List<PluginValidationIssue> = emptyList(),
    val lastActionNotice: String? = null,
    val lastContextVersionWarning: String? = null
)

data class PluginSimulationReport(
    val preset: PluginSimulationPreset,
    val renderResult: PluginRenderResult,
    val simulatedActionStatus: String,
    val simulatedActionMessage: String,
    val validationIssues: List<PluginValidationIssue>
)

internal object PluginJsonStrictScanner {
    fun findDuplicateKey(jsonText: String): String? {
        var idx = 0
        val len = jsonText.length

        fun skipWs() {
            while (idx < len && jsonText[idx].isWhitespace()) idx++
        }

        fun readString(): String? {
            if (idx >= len || jsonText[idx] != '\u0022') return null
            idx++
            val sb = StringBuilder()
            while (idx < len) {
                val ch = jsonText[idx++]
                if (ch == '\u0022') return sb.toString()
                if (ch == '\\') {
                    if (idx >= len) return null
                    val esc = jsonText[idx++]
                    when (esc) {
                        '\u0022', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (idx + 4 > len) return null
                            val hex = jsonText.substring(idx, idx + 4)
                            idx += 4
                            val code = hex.toIntOrNull(16) ?: return null
                            sb.append(code.toChar())
                        }
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(ch)
                }
            }
            return null
        }

        fun scanValue(): String? {
            skipWs()
            if (idx >= len) return null
            return when (val ch = jsonText[idx]) {
                '{' -> {
                    idx++
                    val keys = HashSet<String>()
                    skipWs()
                    if (idx < len && jsonText[idx] == '}') {
                        idx++
                        return null
                    }
                    while (idx < len) {
                        skipWs()
                        val key = readString() ?: return null
                        if (!keys.add(key)) {
                            return key
                        }
                        skipWs()
                        if (idx >= len || jsonText[idx] != ':') return null
                        idx++
                        val dup = scanValue()
                        if (dup != null) return dup
                        skipWs()
                        if (idx >= len) return null
                        if (jsonText[idx] == ',') {
                            idx++
                        } else if (jsonText[idx] == '}') {
                            idx++
                            return null
                        } else {
                            return null
                        }
                    }
                    null
                }
                '[' -> {
                    idx++
                    skipWs()
                    if (idx < len && jsonText[idx] == ']') {
                        idx++
                        return null
                    }
                    while (idx < len) {
                        val dup = scanValue()
                        if (dup != null) return dup
                        skipWs()
                        if (idx >= len) return null
                        if (jsonText[idx] == ',') {
                            idx++
                        } else if (jsonText[idx] == ']') {
                            idx++
                            return null
                        } else {
                            return null
                        }
                    }
                    null
                }
                '\u0022' -> {
                    readString()
                    null
                }
                else -> {
                    if (ch == '-' || ch.isDigit() || ch == 't' || ch == 'f' || ch == 'n') {
                        while (idx < len && jsonText[idx] !in charArrayOf(',', '}', ']', ' ', '\t', '\r', '\n')) {
                            idx++
                        }
                    } else {
                        idx++
                    }
                    null
                }
            }
        }

        return scanValue()
    }
}

internal object PluginCryptoAndPath {
    private val pluginIdRegex = Regex("^[a-z][a-z0-9]*(\\.[a-z0-9]+(-[a-z0-9]+)*)+$")
    private val semverRegex = Regex("^\\d+\\.\\d+\\.\\d+$")
    private val varKeyRegex = Regex("^[a-z][a-z0-9_]{0,39}$")
    private val svgEventAttrRegex = Regex("\\bon[a-z]+\\s*=", RegexOption.IGNORE_CASE)

    fun hasDisallowedUnicodeOrControl(value: String): Boolean {
        if (!Normalizer.isNormalized(value, Normalizer.Form.NFC)) return true
        var i = 0
        while (i < value.length) {
            val cp = value.codePointAt(i)
            val type = Character.getType(cp)
            if (cp == 0 ||
                Character.isISOControl(cp) ||
                type == Character.FORMAT.toInt() ||
                type == Character.CONTROL.toInt() ||
                type == Character.NON_SPACING_MARK.toInt() ||
                type == Character.COMBINING_SPACING_MARK.toInt() ||
                type == Character.ENCLOSING_MARK.toInt()
            ) {
                return true
            }
            i += Character.charCount(cp)
        }
        return false
    }

    fun isValidPluginId(id: String): Boolean {
        if (id.isBlank() || id.length > 128) return false
        if (hasDisallowedUnicodeOrControl(id)) return false
        if (id.any { it.isWhitespace() } || id.contains('/') || id.contains('\\') || id.contains("..")) return false
        return pluginIdRegex.matches(id)
    }

    fun isValidVersion(version: String): Boolean = semverRegex.matches(version)
    fun isValidVarKey(key: String): Boolean = varKeyRegex.matches(key)

    fun safeStorageSegment(raw: String): String {
        require(!hasDisallowedUnicodeOrControl(raw)) { "Ambiguous or control characters in storage identifier" }
        val normalized = Normalizer.normalize(raw, Normalizer.Form.NFC)
        return normalized.replace(Regex("[^a-zA-Z0-9._-]"), "_")
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(Locale.ROOT, it) }
    }

    fun normalizeRelativePath(raw: String): String? {
        if (raw.isBlank() || raw.contains('\\') || raw.contains('\u0000') || raw.contains(':')) return null
        if (hasDisallowedUnicodeOrControl(raw)) return null
        if (raw.startsWith("/")) return null
        val parts = raw.split('/')
        if (parts.any { seg ->
                seg.isEmpty() || seg == "." || seg == ".." || seg.startsWith(".") || seg != seg.trim()
            }
        ) {
            return null
        }
        return parts.joinToString("/")
    }

    fun isForbiddenArtifactPath(relPath: String): Boolean {
        val lower = relPath.lowercase(Locale.ROOT)
        if (lower in ProtectedBoundaryRegistry.forbiddenPaths) return true
        val ext = lower.substringAfterLast('.', "")
        return ext.isNotEmpty() && ext in ProtectedBoundaryRegistry.forbiddenExtensions
    }

    fun hasBinaryMagicHeader(bytes: ByteArray): Boolean {
        if (bytes.size >= 2) {
            // PE / DOS executable (MZ)
            if (bytes[0] == 'M'.code.toByte() && bytes[1] == 'Z'.code.toByte()) return true
            // GZIP nested archive
            if (bytes[0] == 0x1F.toByte() && bytes[1] == 0x8B.toByte()) return true
        }
        if (bytes.size >= 4) {
            // ELF
            if (bytes[0] == 0x7F.toByte() && bytes[1] == 'E'.code.toByte() && bytes[2] == 'L'.code.toByte() && bytes[3] == 'F'.code.toByte()) return true
            // DEX
            if (bytes[0] == 'd'.code.toByte() && bytes[1] == 'e'.code.toByte() && bytes[2] == 'x'.code.toByte() && bytes[3] == '\n'.code.toByte()) return true
            // Embedded ZIP/JAR/APK/AAB
            if (bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte() && bytes[2] == 0x03.toByte() && bytes[3] == 0x04.toByte()) return true
            // WebAssembly
            if (bytes[0] == 0x00.toByte() && bytes[1] == 'a'.code.toByte() && bytes[2] == 's'.code.toByte() && bytes[3] == 'm'.code.toByte()) return true
            // Java class / Mach-O universal or 32/64-bit binary
            if (bytes[0] == 0xCA.toByte() && bytes[1] == 0xFE.toByte() && bytes[2] == 0xBA.toByte() && bytes[3] == 0xBE.toByte()) return true
            if (bytes[0] == 0xFE.toByte() && bytes[1] == 0xED.toByte() && bytes[2] == 0xFA.toByte() && (bytes[3] == 0xCE.toByte() || bytes[3] == 0xCF.toByte())) return true
        }
        return false
    }

    fun hasForbiddenScriptOrNetworkContent(text: String): String? {
        for (pattern in ProtectedBoundaryRegistry.forbiddenContentPatterns) {
            if (pattern.containsMatchIn(text)) {
                return pattern.pattern
            }
        }
        return null
    }

    fun isSafeSvgAsset(bytes: ByteArray): Boolean {
        val text = decodeUtf8Strict(bytes) ?: return false
        val trimmed = text.trim()
        if (!trimmed.contains("<svg", ignoreCase = true)) return false
        val lower = trimmed.lowercase(Locale.ROOT)
            .replace("xmlns=\"http://www.w3.org/2000/svg\"", "")
            .replace("xmlns='http://www.w3.org/2000/svg'", "")
        if (!lower.contains("</svg>") && !lower.contains("/>")) return false
        if (lower.contains("<!doctype") ||
            lower.contains("<!entity") ||
            lower.contains("<script") ||
            lower.contains("<foreignobject") ||
            lower.contains("<iframe") ||
            lower.contains("<embed") ||
            lower.contains("<object") ||
            svgEventAttrRegex.containsMatchIn(lower) ||
            lower.contains("xlink:href") ||
            lower.contains("@import") ||
            lower.contains("url(") ||
            lower.contains("javascript:") ||
            lower.contains("vbscript:") ||
            lower.contains("data:") ||
            lower.contains("content://") ||
            lower.contains("android.resource://") ||
            lower.contains("http://") ||
            lower.contains("https://") ||
            lower.contains("wss://") ||
            lower.contains("ws://") ||
            lower.contains("ftp://") ||
            lower.contains("file://")
        ) {
            return false
        }
        return true
    }

    fun decodeUtf8Strict(bytes: ByteArray): String? {
        return try {
            val decoder = Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
            decoder.decode(ByteBuffer.wrap(bytes)).toString()
        } catch (_: CharacterCodingException) {
            null
        }
    }
}

object PluginPackageValidator {

    fun validateEntries(
        rawEntries: Map<String, ByteArray>,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile(),
        skipIntegrityCheck: Boolean = false
    ): PluginValidationReport {
        val issues = mutableListOf<PluginValidationIssue>()
        val cleanEntries = PluginArchiveValidator.validateNormalizedEntryMap(rawEntries, hostProfile, issues)
            ?: return PluginValidationReport(valid = false, issues = issues)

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
        PluginJsonStrictScanner.findDuplicateKey(manifestText)?.let { dupKey ->
            issues += PluginValidationIssue("error", "DUPLICATE_JSON_KEY", "Duplicate JSON key '$dupKey' in manifest.json.")
            return PluginValidationReport(valid = false, issues = issues)
        }

        if (S2PluginPackageNormalizer.isS2PackageLayout(cleanEntries)) {
            return S2PluginPackageNormalizer.validateAndNormalize(cleanEntries, hostProfile, skipIntegrityCheck)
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
        if (manifest.tier !in hostProfile.supportedTiers) {
            issues += PluginValidationIssue(
                "error",
                "UNSUPPORTED_TIER",
                "Plugin tier=${manifest.tier} is unsupported; active host tiers=${hostProfile.supportedTiers}."
            )
        }
        val effectiveQuotas = hostProfile.quotasForTier(manifest.tier)
        if (cleanEntries.size > effectiveQuotas.maxFileCount) {
            issues += PluginValidationIssue(
                "error",
                "TOO_MANY_FILES",
                "Package file count (${cleanEntries.size}) exceeds Tier-${manifest.tier} ceiling (${effectiveQuotas.maxFileCount})."
            )
        }
        val totalPackageBytes = cleanEntries.values.sumOf { it.size }
        if (totalPackageBytes > effectiveQuotas.maxPackageBytes) {
            issues += PluginValidationIssue(
                "error",
                "PACKAGE_TOO_LARGE",
                "Package uncompressed size ($totalPackageBytes bytes) exceeds Tier-${manifest.tier} ceiling (${effectiveQuotas.maxPackageBytes} bytes)."
            )
        }
        validateManifestCompatibility(manifest, cleanEntries, hostProfile, issues)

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

        val docBytes = cleanEntries[docPath]
        if (docBytes == null) {
            issues += PluginValidationIssue(
                "error",
                "MISSING_DOCUMENT",
                "Entry document missing or unsafe: ${manifest.entryDocument}"
            )
            return PluginValidationReport(valid = false, manifest = manifest, manifestSha256 = manifestSha, issues = issues)
        }
        val docText = PluginCryptoAndPath.decodeUtf8Strict(docBytes)
        if (docText == null) {
            issues += PluginValidationIssue("error", "INVALID_UTF8", "$docPath is not valid UTF-8.")
            return PluginValidationReport(valid = false, manifest = manifest, manifestSha256 = manifestSha, issues = issues)
        }
        PluginJsonStrictScanner.findDuplicateKey(docText)?.let { dupKey ->
            issues += PluginValidationIssue("error", "DUPLICATE_JSON_KEY", "Duplicate JSON key '$dupKey' in $docPath.")
            return PluginValidationReport(valid = false, manifest = manifest, manifestSha256 = manifestSha, issues = issues)
        }

        val document = runCatching {
            PluginPlatformJson.json.decodeFromString<PluginDocument>(docText)
        }.getOrElse { err ->
            issues += PluginValidationIssue(
                "error",
                "MALFORMED_DOCUMENT",
                "Malformed $docPath: ${err.message ?: "parse error"}"
            )
            return PluginValidationReport(valid = false, manifest = manifest, manifestSha256 = manifestSha, issues = issues)
        }

        if (!skipIntegrityCheck) {
            val integrityPath = PluginCryptoAndPath.normalizeRelativePath(manifest.integrityFile)
            if (integrityPath == null) {
                issues += PluginValidationIssue("error", "INVALID_INTEGRITY_PATH", "Unsafe integrityFile path.")
            } else {
                val sumBytes = cleanEntries[integrityPath]
                if (sumBytes == null) {
                    issues += PluginValidationIssue("error", "MISSING_INTEGRITY", "Integrity file missing: $integrityPath")
                } else {
                    verifySha256Sums(sumBytes, cleanEntries, integrityPath, issues)
                }
            }
        }

        // Validate optional declared assets & reject forbidden script/network patterns across text/JSON entries
        validateEntryContents(cleanEntries, issues, validateJsonSyntax = false)

        validateDocumentGraph(manifest, document, hostProfile, issues)

        val hasError = issues.any { it.severity == "error" }
        val dataSummary = buildDataEffectSummary(manifest, document)
        val devWarning = manifest.provenance.isBlank() ||
            manifest.provenance == "local_unsigned_dev" ||
            manifest.signatureStatus.contains("UNSIGNED", ignoreCase = true)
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

    private fun stripSingleTopDirectoryIfManifestInside(entries: Map<String, ByteArray>): Map<String, ByteArray> =
        PluginArchiveValidator.stripSingleTopDirectoryIfManifestInside(entries)

    private fun validateManifestCompatibility(
        manifest: PluginManifest,
        entries: Map<String, ByteArray>,
        hostProfile: HostCompatibilityProfile,
        issues: MutableList<PluginValidationIssue>
    ) {
        if (manifest.schemaVersion !in hostProfile.supportedPackageSchemaVersions) {
            issues += PluginValidationIssue("error", "UNSUPPORTED_SCHEMA", "Package schemaVersion=${manifest.schemaVersion} unsupported by host.")
        }
        if (manifest.pluginApiVersion != hostProfile.pluginApiVersion) {
            issues += PluginValidationIssue("error", "UNSUPPORTED_API_VERSION", "pluginApiVersion=${manifest.pluginApiVersion} != host API v${hostProfile.pluginApiVersion}.")
        }
        if (!PluginCryptoAndPath.isValidPluginId(manifest.pluginId)) {
            issues += PluginValidationIssue("error", "INVALID_PLUGIN_ID", "pluginId '${manifest.pluginId}' must be lowercase dot-separated identifier.")
        }
        if (!PluginCryptoAndPath.isValidVersion(manifest.version) || manifest.versionCode < 1) {
            issues += PluginValidationIssue("error", "INVALID_VERSION", "Manifest version '${manifest.version}' (code ${manifest.versionCode}) must be semver x.y.z with versionCode >= 1.")
        }
        if (manifest.displayName.isBlank() || manifest.displayName.length > 80) {
            issues += PluginValidationIssue("error", "INVALID_DISPLAY_NAME", "Display name must be 1..80 characters.")
        }
        if (hostProfile.hostVersionCode < manifest.minHostVersionCode ||
            hostProfile.hostVersionCode > manifest.maxHostVersionCode
        ) {
            issues += PluginValidationIssue("error", "HOST_INCOMPATIBLE", "Host v${hostProfile.hostVersionCode} outside compatible range [${manifest.minHostVersionCode}..${manifest.maxHostVersionCode}].")
        }
        if (manifest.networkAllowed || manifest.alarmsAllowed || manifest.notificationsAllowed || manifest.backgroundWorkAllowed) {
            issues += PluginValidationIssue("error", "DENIED_SUBSYSTEM_REQUEST", "Network, alarms, notifications, and background work must all be false.")
        }
        if (manifest.storage.namespace.isNotBlank() && manifest.storage.namespace != manifest.pluginId) {
            issues += PluginValidationIssue("error", "STORAGE_NAMESPACE_MISMATCH", "storage.namespace '${manifest.storage.namespace}' must match pluginId '${manifest.pluginId}'.")
        }
        validateCommonQuotaSlotCapabilityAndAssets(
            tier = manifest.tier,
            quotaBytes = manifest.storage.quotaBytes,
            targetSlots = manifest.targetSlots,
            requestedCapabilities = manifest.requestedCapabilities,
            assets = manifest.assets,
            entries = entries,
            hostProfile = hostProfile,
            issues = issues
        )
    }

    internal fun validateEntryContents(
        cleanEntries: Map<String, ByteArray>,
        issues: MutableList<PluginValidationIssue>,
        validateJsonSyntax: Boolean = false
    ) {
        cleanEntries.forEach { (rel, bytes) ->
            when {
                rel.endsWith(".svg", ignoreCase = true) -> {
                    if (!PluginCryptoAndPath.isSafeSvgAsset(bytes)) {
                        issues += PluginValidationIssue("error", "UNSAFE_SVG_ASSET", "SVG asset '$rel' contains disallowed tags, scripts, or external URLs.")
                    }
                }
                else -> {
                    val utf8 = PluginCryptoAndPath.decodeUtf8Strict(bytes)
                    if (utf8 == null) {
                        issues += PluginValidationIssue("error", "INVALID_UTF8", "File '$rel' is not valid UTF-8.")
                    } else {
                        if (rel.endsWith(".json", ignoreCase = true)) {
                            PluginJsonStrictScanner.findDuplicateKey(utf8)?.let { dup ->
                                issues += PluginValidationIssue("error", "DUPLICATE_JSON_KEY", "Duplicate JSON key '$dup' in $rel.")
                            }
                            if (validateJsonSyntax) {
                                runCatching { Json.parseToJsonElement(utf8) }.onFailure { err ->
                                    issues += PluginValidationIssue("error", "MALFORMED_DOCUMENT", "Malformed JSON in $rel: ${err.message ?: "parse error"}")
                                }
                            }
                        }
                        PluginCryptoAndPath.hasForbiddenScriptOrNetworkContent(utf8)?.let { pattern ->
                            issues += PluginValidationIssue(
                                "error",
                                "FORBIDDEN_CONTENT",
                                "File '$rel' contains forbidden network/code reference ($pattern)."
                            )
                        }
                    }
                }
            }
        }
    }

    internal fun validateCommonQuotaSlotCapabilityAndAssets(
        tier: Int,
        quotaBytes: Int,
        targetSlots: List<String>,
        requestedCapabilities: List<String>,
        assets: List<String>,
        entries: Map<String, ByteArray>,
        hostProfile: HostCompatibilityProfile,
        issues: MutableList<PluginValidationIssue>
    ) {
        val tierQuotas = hostProfile.quotasForTier(tier)
        if (quotaBytes <= 0 || quotaBytes > tierQuotas.maxInstanceStateBytes) {
            issues += PluginValidationIssue("error", "INVALID_STORAGE_QUOTA", "storage.quotaBytes ($quotaBytes) exceeds Tier-$tier ceiling (${tierQuotas.maxInstanceStateBytes}).")
        }
        if (targetSlots.isEmpty()) {
            issues += PluginValidationIssue("error", "MISSING_SLOTS", "At least one target slot is required.")
        } else {
            var hasTier3Slot = false
            targetSlots.forEach { slot ->
                if (slot !in hostProfile.availableSlots) {
                    issues += PluginValidationIssue("error", "UNKNOWN_SLOT", "Slot '$slot' is outside host allowed slots ${hostProfile.availableSlots}.")
                } else if (PluginSlotId.fromId(slot)?.isTier3Contribution == true) {
                    hasTier3Slot = true
                }
            }
            if (hasTier3Slot && PluginCapability.PLUGIN_SLOT_CONTRIBUTE.id !in requestedCapabilities) {
                issues += PluginValidationIssue(
                    "error",
                    "CAPABILITY_MISMATCH",
                    "Targeting Tier-3 host contribution slots requires declaring 'plugin.slot.contribute' in requestedCapabilities."
                )
            }
        }
        requestedCapabilities.forEach { cap ->
            if (CapabilityRegistry.isExplicitlyDenied(cap)) {
                issues += PluginValidationIssue("error", "CAPABILITY_DENIED", "Capability '$cap' is explicitly denied by host security policy.")
            } else if (cap !in hostProfile.availableCapabilities) {
                issues += PluginValidationIssue("error", "UNKNOWN_CAPABILITY", "Capability '$cap' is not in host allowlist.")
            }
        }
        assets.forEach { assetPath ->
            val norm = PluginCryptoAndPath.normalizeRelativePath(assetPath)
            if (norm == null || !entries.containsKey(norm)) {
                issues += PluginValidationIssue("error", "MISSING_DECLARED_ASSET", "Declared asset missing or unsafe: $assetPath")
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
        PluginJsonStrictScanner.findDuplicateKey(text)?.let { dup ->
            issues += PluginValidationIssue("error", "DUPLICATE_JSON_KEY", "Duplicate JSON key '$dup' in $integrityPath.")
            return
        }
        val obj = runCatching { Json.parseToJsonElement(text).jsonObject }.getOrElse {
            issues += PluginValidationIssue("error", "MALFORMED_INTEGRITY", "$integrityPath must be JSON object.")
            return
        }
        val expectedMap = linkedMapOf<String, String>()
        for ((k, v) in obj) {
            val prim = v as? JsonPrimitive
            if (prim == null || !prim.isString) {
                issues += PluginValidationIssue("error", "MALFORMED_INTEGRITY", "$integrityPath entry '$k' must be a hex hash string.")
                return
            }
            expectedMap[k] = prim.content.lowercase()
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

    fun validateDocumentGraph(
        manifest: PluginManifest,
        document: PluginDocument,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile(),
        issues: MutableList<PluginValidationIssue>
    ) {
        val quotas = hostProfile.quotasForTier(manifest.tier)
        if (document.schemaVersion !in hostProfile.supportedPackageSchemaVersions) {
            issues += PluginValidationIssue("error", "UNSUPPORTED_DOC_SCHEMA", "Document schemaVersion=${document.schemaVersion} unsupported.")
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
        if (manifest.tier == 1 && document.routes.size > 1) {
            issues += PluginValidationIssue("error", "INVALID_ROUTE", "Tier-1 plugins may define at most 1 route; declare manifest.tier = 2 for multi-screen hubs.")
        }
        document.appearancePack?.let { pack ->
            val appRes = PluginAppearanceAndMediaEngine.validateAppearancePackBundle(pack)
            if (!appRes.valid) {
                issues += PluginValidationIssue(
                    "error",
                    "APPEARANCE_PACK_INVALID",
                    "Appearance pack invalid: ${appRes.issues.joinToString("; ")}"
                )
            }
        }
        val declaredRoutes = linkedSetOf<String>()
        document.routes.forEach { route ->
            if (route.routeId.isBlank() || route.title.isBlank()) {
                issues += PluginValidationIssue("error", "INVALID_ROUTE", "Every screen route must declare non-blank routeId and title.")
            } else if (!declaredRoutes.add(route.routeId)) {
                issues += PluginValidationIssue("error", "DUPLICATE_ROUTE_ID", "Duplicate routeId '${route.routeId}'.")
            }
        }
        val declaredCollections = linkedSetOf<String>()
        document.collections.forEach { col ->
            if (col.collectionId.isBlank() || col.title.isBlank()) {
                issues += PluginValidationIssue("error", "INVALID_COLLECTION", "Collection entries must declare non-blank collectionId and title.")
            } else if (!declaredCollections.add(col.collectionId)) {
                issues += PluginValidationIssue("error", "DUPLICATE_COLLECTION", "Duplicate collectionId '${col.collectionId}'.")
            }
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
            if (v.type !in hostProfile.supportedValueTypes || PluginValueType.fromId(v.type) == null) {
                issues += PluginValidationIssue("error", "UNKNOWN_VAR_TYPE", "Unknown type '${v.type}' on ${v.key}.")
            }
            if (v.type == PluginValueType.ENUM.id && v.enumOptions.isEmpty()) {
                issues += PluginValidationIssue("error", "EMPTY_ENUM_OPTIONS", "Enum variable '${v.key}' must declare enumOptions.")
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

            val resolvedNodeType = PluginNodeType.fromId(node.type)
            if (node.type !in hostProfile.supportedNodeTypes || resolvedNodeType == null) {
                issues += PluginValidationIssue("error", "UNKNOWN_NODE_TYPE", "Unsupported node type '${node.type}'.", node.nodeId)
            }
            if (node.title.isBlank()) {
                issues += PluginValidationIssue("error", "EMPTY_NODE_TITLE", "Block '${node.nodeId}' must have a title.", node.nodeId)
            }
            if (node.title.length + node.body.length > quotas.maxPayloadStringChars) {
                issues += PluginValidationIssue("error", "NODE_TEXT_TOO_LARGE", "Block text exceeds character budget.", node.nodeId)
            }
            if (node.themeToken !in hostProfile.allowedThemeTokens) {
                issues += PluginValidationIssue("error", "UNKNOWN_THEME_TOKEN", "Theme token '${node.themeToken}' is not in host semantic token catalog.", node.nodeId)
            } else if (node.themeToken != "surface" && PluginCapability.PLUGIN_THEME_TOKENS.id !in manifest.requestedCapabilities) {
                issues += PluginValidationIssue("error", "CAPABILITY_MISMATCH", "Node '${node.nodeId}' uses themeToken '${node.themeToken}' without declaring '${PluginCapability.PLUGIN_THEME_TOKENS.id}'.", node.nodeId)
            }

            val effectiveRequiredCap = node.capabilityRequired ?: resolvedNodeType?.requiredCapabilityDefault
            if (effectiveRequiredCap != null) {
                if (CapabilityRegistry.isExplicitlyDenied(effectiveRequiredCap) ||
                    effectiveRequiredCap !in hostProfile.availableCapabilities
                ) {
                    issues += PluginValidationIssue("error", "CAPABILITY_DENIED", "Node requires denied/unknown capability '$effectiveRequiredCap'.", node.nodeId)
                } else if (effectiveRequiredCap !in manifest.requestedCapabilities) {
                    issues += PluginValidationIssue(
                        "error",
                        "CAPABILITY_MISMATCH",
                        "Node '${node.nodeId}' (${node.type}) requires '$effectiveRequiredCap' without declaring it in manifest.requestedCapabilities.",
                        node.nodeId
                    )
                }
            }

            if (declaredRoutes.isNotEmpty() && node.routeId !in declaredRoutes) {
                issues += PluginValidationIssue("error", "UNKNOWN_ROUTE_ID", "Node '${node.nodeId}' references undeclared routeId '${node.routeId}'.", node.nodeId)
            }
            if (node.type == PluginNodeType.NAVIGATE_ROUTE.id) {
                val target = node.targetRouteId
                if (target.isNullOrBlank() || (declaredRoutes.isNotEmpty() && target !in declaredRoutes)) {
                    issues += PluginValidationIssue("error", "INVALID_ROUTE", "Navigation node '${node.nodeId}' targets missing/undeclared route '$target'.", node.nodeId)
                }
            }
            if (node.type == PluginNodeType.TIMER_COUNTDOWN.id && node.timerMinutes !in 1..30) {
                issues += PluginValidationIssue("error", "QUOTA_EXCEEDED", "Bounded UI countdown timer '${node.nodeId}' must stay within 1..30 minutes.", node.nodeId)
            }
            if (node.type in setOf(
                    PluginNodeType.FORM.id,
                    PluginNodeType.RECORD_LIST.id,
                    PluginNodeType.DELETE_RECORD.id,
                    PluginNodeType.SEARCH_BAR.id,
                    PluginNodeType.WIKILINK_INDEX.id
                ) && node.recordCollection.isNullOrBlank()
            ) {
                issues += PluginValidationIssue("error", "MISSING_RECORD_COLLECTION", "Node '${node.nodeId}' (${node.type}) must declare recordCollection.", node.nodeId)
            }
            if (node.type == PluginNodeType.VARIABLE_SET.id && node.targetVariable.isNullOrBlank()) {
                issues += PluginValidationIssue("error", "MISSING_TARGET_VARIABLE", "Set Local Variable block '${node.nodeId}' must declare targetVariable.", node.nodeId)
            }
            if (node.type == PluginNodeType.DELETE_RECORD.id && !node.requiresConfirmation) {
                issues += PluginValidationIssue("error", "DELETE_REQUIRES_CONFIRMATION", "Delete block '${node.nodeId}' must enforce requiresConfirmation = true.", node.nodeId)
            }
            if (node.minTouchTargetDp < 48) {
                issues += PluginValidationIssue("error", "ACCESSIBILITY_VIOLATION", "Block '${node.nodeId}' touch target ${node.minTouchTargetDp}dp < 48dp minimum.", node.nodeId)
            }
            if (node.type == PluginNodeType.RECORD_LIST.id && node.emptyStateMessage.isBlank()) {
                issues += PluginValidationIssue("warning", "MISSING_EMPTY_STATE", "Record list '${node.nodeId}' should provide emptyStateMessage.", node.nodeId)
            }
            if (node.accessibilityLabel.isBlank()) {
                issues += PluginValidationIssue("warning", "ACCESSIBILITY_MISSING_LABEL", "Block '${node.nodeId}' has no custom accessibilityLabel; falling back to title.", node.nodeId)
            }

            node.hostCommand?.let { cmd ->
                val combinedCmdText = "${cmd.label} ${cmd.title} ${cmd.summary} ${cmd.targetRoute.orEmpty()}".lowercase()
                val forbidden = Regex("\\b(alarm|directboot|room|keystore|pin_lock|backup|sql)\\b")
                if (forbidden.containsMatchIn(combinedCmdText)) {
                    issues += PluginValidationIssue("error", "FORBIDDEN_HOST_COMMAND", "Host command on '${node.nodeId}' references a protected host subsystem.", node.nodeId)
                }
                if (cmd.commandType !in setOf("queue_suggestion", "open_host_route")) {
                    issues += PluginValidationIssue("error", "INVALID_HOST_COMMAND_TYPE", "Unsupported hostCommand.commandType '${cmd.commandType}' on '${node.nodeId}'.", node.nodeId)
                } else if (cmd.commandType == "queue_suggestion") {
                    if (PluginCapability.PLUGIN_COMMAND_QUEUE_SUGGESTION.id !in manifest.requestedCapabilities) {
                        issues += PluginValidationIssue("error", "CAPABILITY_MISMATCH", "Node '${node.nodeId}' hostCommand uses queue_suggestion without '${PluginCapability.PLUGIN_COMMAND_QUEUE_SUGGESTION.id}'.", node.nodeId)
                    }
                } else if (cmd.commandType == "open_host_route") {
                    if (cmd.targetRoute !in setOf("today", "timeblocking", "growth", "insights", "settings")) {
                        issues += PluginValidationIssue("error", "INVALID_HOST_ROUTE", "Node '${node.nodeId}' hostCommand route '${cmd.targetRoute}' is not allowlisted.", node.nodeId)
                    }
                    if (PluginCapability.PLUGIN_COMMAND_OPEN_HOST_ROUTE.id !in manifest.requestedCapabilities) {
                        issues += PluginValidationIssue("error", "CAPABILITY_MISMATCH", "Node '${node.nodeId}' hostCommand uses open_host_route without '${PluginCapability.PLUGIN_COMMAND_OPEN_HOST_ROUTE.id}'.", node.nodeId)
                    }
                }
                if (combinedCmdText.contains("{{host.today.") && PluginCapability.PLUGIN_PROJECTION_TODAY_SUMMARY.id !in manifest.requestedCapabilities) {
                    issues += PluginValidationIssue("error", "CAPABILITY_MISMATCH", "Node '${node.nodeId}' hostCommand uses today summary tokens without declaring '${PluginCapability.PLUGIN_PROJECTION_TODAY_SUMMARY.id}'.", node.nodeId)
                }
                if (combinedCmdText.contains("{{host.timeblock.") && PluginCapability.PLUGIN_PROJECTION_TIME_BLOCK_SUMMARY.id !in manifest.requestedCapabilities) {
                    issues += PluginValidationIssue("error", "CAPABILITY_MISMATCH", "Node '${node.nodeId}' hostCommand uses timeblock summary tokens without declaring '${PluginCapability.PLUGIN_PROJECTION_TIME_BLOCK_SUMMARY.id}'.", node.nodeId)
                }
            }

            node.visibilityCondition?.let { vc ->
                if (!variableMap.containsKey(vc.variableKey)) {
                    issues += PluginValidationIssue("error", "UNKNOWN_CONDITION_VAR", "Visibility condition references unknown variable '${vc.variableKey}'.", node.nodeId)
                }
                if (vc.operator !in setOf("equals", "not_equals", "non_empty")) {
                    issues += PluginValidationIssue("error", "UNKNOWN_CONDITION_OPERATOR", "Unknown condition operator '${vc.operator}'.", node.nodeId)
                }
            }

            node.fields.forEach { f ->
                val declaredVar = variableMap[f.targetVariable]
                if (declaredVar == null) {
                    issues += PluginValidationIssue("error", "UNKNOWN_FIELD_VAR", "Field '${f.label}' targets undeclared variable '${f.targetVariable}'.", node.nodeId)
                } else if (declaredVar.type != f.valueType) {
                    issues += PluginValidationIssue("error", "FIELD_TYPE_MISMATCH", "Field '${f.label}' type '${f.valueType}' mismatches variable '${f.targetVariable}' type '${declaredVar.type}'.", node.nodeId)
                }
                if (f.valueType == PluginValueType.ENUM.id && f.enumOptions.isEmpty() && declaredVar?.enumOptions.isNullOrEmpty()) {
                    issues += PluginValidationIssue("error", "EMPTY_ENUM_OPTIONS", "Enum field '${f.label}' must define allowed options.", node.nodeId)
                }
            }
        }

        // Container parent-child hierarchy validation (cycles, orphans, non-container parents, maxGraphDepth)
        document.nodes.forEach { node ->
            val pid = node.parentId ?: return@forEach
            if (pid == node.nodeId) {
                issues += PluginValidationIssue("error", "SELF_LOOP", "Block '${node.nodeId}' cannot be its own container parent.", node.nodeId)
            } else {
                val parent = nodeMap[pid]
                if (parent == null) {
                    issues += PluginValidationIssue("error", "ORPHANED_NODE", "Block '${node.nodeId}' references missing parentId '$pid'.", node.nodeId)
                } else if (parent.type != PluginNodeType.CONTAINER.id) {
                    issues += PluginValidationIssue("error", "INVALID_PARENT_CHILD", "Block '${node.nodeId}' parent '$pid' is '${parent.type}' instead of Section Container.", node.nodeId)
                } else {
                    var cur: String? = pid
                    var hops = 1
                    val seen = hashSetOf(node.nodeId)
                    while (cur != null) {
                        if (!seen.add(cur)) {
                            issues += PluginValidationIssue("error", "GRAPH_CYCLE_PROHIBITED", "Container nesting cycle detected involving '${node.nodeId}'.", node.nodeId)
                            break
                        }
                        hops++
                        if (hops > quotas.maxGraphDepth) {
                            issues += PluginValidationIssue("error", "GRAPH_DEPTH_EXCEEDED", "Container nesting depth ($hops) exceeds maxGraphDepth=${quotas.maxGraphDepth}.", node.nodeId)
                            break
                        }
                        cur = nodeMap[cur]?.parentId
                    }
                }
            }
        }

        val edgeIds = hashSetOf<String>()
        val adjacency = linkedMapOf<String, MutableList<String>>()
        document.connections.forEach { edge ->
            if (!edgeIds.add(edge.edgeId)) {
                issues += PluginValidationIssue("error", "DUPLICATE_EDGE_ID", "Duplicate connection ID '${edge.edgeId}'.")
            }
            val src = nodeMap[edge.fromNodeId]
            val dst = nodeMap[edge.toNodeId]
            if (src == null || dst == null) {
                issues += PluginValidationIssue("error", "BROKEN_CONNECTION", "Connection '${edge.edgeId}' references missing node.", edge.fromNodeId)
            } else {
                if (edge.fromNodeId == edge.toNodeId) {
                    issues += PluginValidationIssue("error", "SELF_LOOP", "Self-loop rejected on '${edge.fromNodeId}'.", edge.fromNodeId)
                }
                if (PluginValueType.fromId(edge.dataType) == null) {
                    issues += PluginValidationIssue("error", "UNKNOWN_EDGE_TYPE", "Invalid connection data type '${edge.dataType}'.")
                }
                val dstVar = dst.targetVariable?.let { variableMap[it] }
                if (dstVar != null && dstVar.type != edge.dataType) {
                    issues += PluginValidationIssue("error", "PORT_TYPE_MISMATCH", "Connection '${edge.edgeId}' sends '${edge.dataType}' into '${dst.nodeId}' expecting '${dstVar.type}'.", dst.nodeId)
                }
                adjacency.getOrPut(edge.fromNodeId) { mutableListOf() }.add(edge.toNodeId)
            }
        }

        if (hasDirectedCycle(nodeMap.keys, adjacency)) {
            issues += PluginValidationIssue("error", "GRAPH_CYCLE_PROHIBITED", "Cyclic graph connections are forbidden (DAG only).")
        } else {
            val depth = computeMaxDagDepth(nodeMap.keys, adjacency)
            if (depth > quotas.maxGraphDepth) {
                issues += PluginValidationIssue("error", "GRAPH_DEPTH_EXCEEDED", "Graph depth ($depth) exceeds maxGraphDepth=${quotas.maxGraphDepth}.")
            }
        }
    }

    private fun hasDirectedCycle(nodes: Set<String>, adjacency: Map<String, List<String>>): Boolean {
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

    private fun computeMaxDagDepth(nodes: Set<String>, adjacency: Map<String, List<String>>): Int {
        if (nodes.isEmpty()) return 0
        val memo = hashMapOf<String, Int>()
        fun depthFrom(u: String): Int {
            memo[u]?.let { return it }
            val next = adjacency[u].orEmpty()
            val d = if (next.isEmpty()) 1 else 1 + next.maxOf { depthFrom(it) }
            memo[u] = d
            return d
        }
        return nodes.maxOf { depthFrom(it) }
    }

    private fun buildDataEffectSummary(manifest: PluginManifest, document: PluginDocument): String {
        val writeNodes = document.nodes.count {
            it.type in setOf(PluginNodeType.FORM.id, PluginNodeType.STATE_WRITE.id, PluginNodeType.DELETE_RECORD.id)
        }
        return "Isolated plugin storage only (${manifest.pluginId}); $writeNodes record action block(s); host data read/written: none; capabilities: ${manifest.requestedCapabilities.joinToString().ifBlank { "none" }}."
    }
}

typealias PluginPackageImporter = PluginImporter

object PluginImporter {
    private fun extractArchiveIssueCode(message: String?, defaultCode: String): String {
        val msg = message.orEmpty()
        return when {
            msg.contains("SYMLINK_PROHIBITED") -> "SYMLINK_PROHIBITED"
            msg.contains("SPECIAL_FILE_PROHIBITED") -> "SPECIAL_FILE_PROHIBITED"
            msg.contains("DUPLICATE_PATH") -> "DUPLICATE_PATH"
            msg.contains("ZIP_BOMB") -> "ZIP_BOMB"
            msg.contains("FORBIDDEN_BINARY_HEADER") -> "FORBIDDEN_BINARY_HEADER"
            msg.contains("PATH_TRAVERSAL") -> "PATH_TRAVERSAL"
            msg.contains("INVALID_UTF8") -> "INVALID_UTF8"
            msg.contains("MALFORMED_ZIP") -> "MALFORMED_ZIP"
            else -> defaultCode
        }
    }

    fun readZipEntriesSafe(
        zipBytes: ByteArray,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): Result<Map<String, ByteArray>> = PluginArchiveValidator.validateZipArchive(zipBytes, hostProfile)

    /**
     * Reads an extracted folder safely with explicit symlink & special-file rejection and canonical containment,
     * producing the exact same entry map format as [readZipEntriesSafe].
     */
    fun readFolderEntriesSafe(
        folder: File,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): Result<Map<String, ByteArray>> = PluginArchiveValidator.validateFolderTree(folder, hostProfile)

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
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile(),
        nowEpochMs: Long = System.currentTimeMillis()
    ): Pair<InstalledPluginRecord?, PluginValidationReport> {
        val parsed = readZipEntriesSafe(zipBytes, hostProfile)
        return parsed.fold(
            onSuccess = { entries -> store.stageAndValidatePackage(entries, hostProfile, nowEpochMs) },
            onFailure = { err ->
                null to PluginValidationReport(
                    valid = false,
                    issues = listOf(
                        PluginValidationIssue(
                            severity = "error",
                            code = extractArchiveIssueCode(err.message, "ZIP_REJECTED"),
                            message = err.message ?: "Malformed or unsafe .bloomplugin ZIP"
                        )
                    )
                )
            }
        )
    }

    fun importFolderIntoStore(
        store: IsolatedPluginStore,
        folder: File,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile(),
        nowEpochMs: Long = System.currentTimeMillis()
    ): Pair<InstalledPluginRecord?, PluginValidationReport> {
        val parsed = readFolderEntriesSafe(folder, hostProfile)
        return parsed.fold(
            onSuccess = { entries -> store.stageAndValidatePackage(entries, hostProfile, nowEpochMs) },
            onFailure = { err ->
                null to PluginValidationReport(
                    valid = false,
                    issues = listOf(
                        PluginValidationIssue(
                            severity = "error",
                            code = extractArchiveIssueCode(err.message, "FOLDER_REJECTED"),
                            message = err.message ?: "Malformed or unsafe plugin folder"
                        )
                    )
                )
            }
        )
    }
}

typealias PluginStorage = IsolatedPluginStore

/**
 * Isolated plugin storage strictly under app filesDir/cairn_plugins_v1.
 * Never touches Room (`AppDatabase`), host JSON vault (`STORAGE_VERSION=25`), AlarmManager, or DirectBoot.
 */
class IsolatedPluginStore(private val hostFilesDir: File) {
    private val rootDir: File = File(hostFilesDir, "cairn_plugins_v1")
    private val packagesDir: File = File(rootDir, "packages")
    private val stateDir: File = File(rootDir, "state")
    private val snapshotsDir: File = File(rootDir, "snapshots")
    private val retainedDir: File = File(rootDir, "retained")
    private val draftsDir: File = File(rootDir, "drafts")
    private val registryFile: File = File(rootDir, "registry.json")
    private val appearanceSelectionFile: File = File(rootDir, "appearance_selection.json")
    private val storeLock = Any()

    @Volatile
    private var dirsInitialized = false

    internal fun ensureDirectoriesInitialized() {
        if (dirsInitialized) return
        synchronized(storeLock) {
            if (dirsInitialized) return
            rootDir.mkdirs()
            packagesDir.mkdirs()
            stateDir.mkdirs()
            snapshotsDir.mkdirs()
            retainedDir.mkdirs()
            draftsDir.mkdirs()
            dirsInitialized = true
        }
    }

    fun loadAppearanceSelection(): HostAppearanceSelection = synchronized(storeLock) {
        ensureDirectoriesInitialized()
        if (!appearanceSelectionFile.exists()) return@synchronized HostAppearanceSelection()
        runCatching {
            PluginPlatformJson.tolerantJson.decodeFromString<HostAppearanceSelection>(
                appearanceSelectionFile.readText(Charsets.UTF_8)
            )
        }.getOrElse { HostAppearanceSelection() }
    }

    private fun writeTextAtomically(target: File, content: String) {
        val parent = target.parentFile ?: File(".")
        parent.mkdirs()
        val tmp = File(parent, "${target.name}.${UUID.randomUUID()}.tmp")
        try {
            FileOutputStream(tmp).use { fos ->
                fos.write(content.toByteArray(Charsets.UTF_8))
                fos.flush()
                fos.fd.sync()
            }
            if (!tmp.renameTo(target)) {
                if (target.exists()) target.delete()
                if (!tmp.renameTo(target)) {
                    throw java.io.IOException("Atomic rename failed for ${target.name}")
                }
            }
        } finally {
            if (tmp.exists()) runCatching { tmp.delete() }
        }
    }

    fun saveAppearanceSelection(selection: HostAppearanceSelection) = synchronized(storeLock) {
        ensureDirectoriesInitialized()
        writeTextAtomically(
            appearanceSelectionFile,
            PluginPlatformJson.json.encodeToString(HostAppearanceSelection.serializer(), selection)
        )
    }

    private fun pluginPackageSlotDir(pluginId: String, version: String, versionCode: Int): File {
        require(PluginCryptoAndPath.isValidPluginId(pluginId)) { "Invalid pluginId for isolated slot: $pluginId" }
        val safeId = PluginCryptoAndPath.safeStorageSegment(pluginId)
        val safeVer = PluginCryptoAndPath.safeStorageSegment("${version}_$versionCode")
        val target = File(File(packagesDir, safeId), safeVer)
        require(target.canonicalPath.startsWith(packagesDir.canonicalPath + File.separator)) {
            "Canonical storage boundary escape blocked"
        }
        return target
    }

    private fun instanceStateFile(pluginId: String, installationId: String): File {
        require(PluginCryptoAndPath.isValidPluginId(pluginId)) { "Invalid pluginId for state storage: $pluginId" }
        val safeId = PluginCryptoAndPath.safeStorageSegment(pluginId)
        val safeInst = PluginCryptoAndPath.safeStorageSegment(installationId)
        val target = File(stateDir, "${safeId}__${safeInst}.json")
        require(target.canonicalPath.startsWith(stateDir.canonicalPath + File.separator)) {
            "Canonical state boundary escape blocked"
        }
        return target
    }

    fun loadRegistrySafe(): PluginRegistryEnvelope = synchronized(storeLock) {
        ensureDirectoriesInitialized()
        if (!registryFile.exists()) return@synchronized PluginRegistryEnvelope()
        runCatching {
            PluginPlatformJson.tolerantJson.decodeFromString<PluginRegistryEnvelope>(registryFile.readText(Charsets.UTF_8))
        }.getOrElse { PluginRegistryEnvelope() }
    }

    private fun saveRegistry(envelope: PluginRegistryEnvelope) = synchronized(storeLock) {
        ensureDirectoriesInitialized()
        writeTextAtomically(registryFile, PluginPlatformJson.json.encodeToString(envelope))
    }

    fun stageAndValidatePackage(
        entries: Map<String, ByteArray>,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile(),
        nowEpochMs: Long = System.currentTimeMillis()
    ): Pair<InstalledPluginRecord?, PluginValidationReport> = synchronized(storeLock) {
        ensureDirectoriesInitialized()
        val report = PluginPackageValidator.validateEntries(entries, hostProfile)
        if (!report.valid || report.manifest == null || report.document == null) {
            return@synchronized null to report
        }
        val manifest = report.manifest
        val slotDir = pluginPackageSlotDir(manifest.pluginId, manifest.version, manifest.versionCode)
        slotDir.deleteRecursively()
        slotDir.mkdirs()

        val slotCanonical = slotDir.canonicalPath + File.separator
        entries.toSortedMap().forEach { (rel, bytes) ->
            val cleanRel = PluginCryptoAndPath.normalizeRelativePath(rel) ?: return@forEach
            val dest = File(slotDir, cleanRel)
            if (!dest.canonicalPath.startsWith(slotCanonical)) {
                throw SecurityException("Canonical path escape blocked: $cleanRel")
            }
            dest.parentFile?.mkdirs()
            dest.writeBytes(bytes)
        }

        val currentRegistry = loadRegistrySafe()
        val existing = currentRegistry.plugins.firstOrNull { it.pluginId == manifest.pluginId }
        val stagedRecord = InstalledPluginRecord(
            pluginId = manifest.pluginId,
            installationId = existing?.installationId ?: "inst_${manifest.pluginId}_${nowEpochMs}",
            displayName = manifest.displayName,
            description = manifest.description,
            activeVersion = manifest.version,
            activeVersionCode = manifest.versionCode,
            previousVersion = existing?.takeIf { it.activeVersion != manifest.version || it.activeVersionCode != manifest.versionCode }?.activeVersion
                ?: existing?.previousVersion,
            previousVersionCode = existing?.takeIf { it.activeVersion != manifest.version || it.activeVersionCode != manifest.versionCode }?.activeVersionCode
                ?: existing?.previousVersionCode,
            lifecycleState = existing?.lifecycleState ?: PluginLifecycleState.VALIDATED.id,
            provenance = manifest.provenance,
            signatureStatus = manifest.signatureStatus,
            targetSlots = manifest.targetSlots,
            approvedCapabilities = existing?.approvedCapabilities ?: emptyList(),
            manifestSha256 = report.manifestSha256,
            dataSchemaVersion = manifest.dataSchemaVersion,
            tier = manifest.tier,
            installedAtEpochMs = existing?.installedAtEpochMs ?: nowEpochMs,
            updatedAtEpochMs = nowEpochMs,
            lastError = null
        )
        stagedRecord to report
    }

    internal fun getPackageSlotDirForLifecycle(pluginId: String, version: String, versionCode: Int): File =
        pluginPackageSlotDir(pluginId, version, versionCode)

    internal fun commitActivatedRecord(record: InstalledPluginRecord) = synchronized(storeLock) {
        val reg = loadRegistrySafe()
        val nextList = reg.plugins.filterNot { it.pluginId == record.pluginId } + record
        saveRegistry(reg.copy(plugins = nextList))
    }

    internal fun saveRollbackSnapshot(snapshot: PluginRollbackSnapshot) = synchronized(storeLock) {
        ensureDirectoriesInitialized()
        val safeId = PluginCryptoAndPath.safeStorageSegment(snapshot.pluginId)
        val file = File(snapshotsDir, "${safeId}__rollback.json")
        file.parentFile?.mkdirs()
        val encoded = PluginPlatformJson.json.encodeToString(snapshot)
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(encoded, Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            file.writeText(encoded, Charsets.UTF_8)
            tmp.delete()
        }
    }

    fun loadRollbackSnapshot(pluginId: String): PluginRollbackSnapshot? = synchronized(storeLock) {
        ensureDirectoriesInitialized()
        if (!PluginCryptoAndPath.isValidPluginId(pluginId)) return@synchronized null
        val safeId = PluginCryptoAndPath.safeStorageSegment(pluginId)
        val file = File(snapshotsDir, "${safeId}__rollback.json")
        if (!file.exists()) return@synchronized null
        runCatching {
            PluginPlatformJson.tolerantJson.decodeFromString<PluginRollbackSnapshot>(file.readText(Charsets.UTF_8))
        }.getOrNull()
    }

    internal fun retainNewerDataSeparately(
        pluginId: String,
        installationId: String,
        state: PluginInstanceState,
        nowEpochMs: Long = System.currentTimeMillis()
    ) = synchronized(storeLock) {
        ensureDirectoriesInitialized()
        val safeId = PluginCryptoAndPath.safeStorageSegment(pluginId)
        val safeInst = PluginCryptoAndPath.safeStorageSegment(installationId)
        val file = File(retainedDir, "${safeId}__${safeInst}__v${state.dataSchemaVersion}.json")
        file.parentFile?.mkdirs()
        val encoded = PluginPlatformJson.json.encodeToString(state.copy(updatedAtEpochMs = nowEpochMs))
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(encoded, Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            file.writeText(encoded, Charsets.UTF_8)
            tmp.delete()
        }
    }

    fun listRetainedNewerData(pluginId: String? = null): List<PluginInstanceState> = synchronized(storeLock) {
        ensureDirectoriesInitialized()
        retainedDir.listFiles()
            ?.filter { it.isFile && it.extension == "json" }
            ?.mapNotNull { file ->
                runCatching {
                    PluginPlatformJson.tolerantJson.decodeFromString<PluginInstanceState>(file.readText(Charsets.UTF_8))
                }.getOrNull()
            }
            ?.filter { pluginId == null || it.pluginId == pluginId }
            .orEmpty()
    }

    fun activateStagedPlugin(
        pluginId: String,
        stagedVersion: String,
        stagedVersionCode: Int,
        approvedCapabilities: List<String>,
        enableImmediately: Boolean = true,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Result<InstalledPluginRecord> = synchronized(storeLock) {
        val res = PluginLifecycleManager.activateTransactionally(
            store = this,
            pluginId = pluginId,
            stagedVersion = stagedVersion,
            stagedVersionCode = stagedVersionCode,
            approvedCapabilities = approvedCapabilities,
            enableImmediately = enableImmediately,
            hostProfile = HostCompatibilityProfile(),
            nowEpochMs = nowEpochMs
        )
        if (res.record != null && (res.outcome == PluginActivationOutcome.ENABLED || res.outcome == PluginActivationOutcome.DISABLED)) {
            Result.success(res.record)
        } else {
            Result.failure(IllegalStateException(res.message))
        }
    }

    fun loadActivePackage(
        pluginId: String,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile(),
        nowEpochMs: Long = System.currentTimeMillis()
    ): Result<PluginPackageBundle> = synchronized(storeLock) {
        val reg = loadRegistrySafe()
        val rec = reg.plugins.firstOrNull { it.pluginId == pluginId }
            ?: return@synchronized Result.failure(IllegalStateException("Plugin not found: $pluginId"))

        val slotDir = pluginPackageSlotDir(rec.pluginId, rec.activeVersion, rec.activeVersionCode)
        if (!slotDir.exists()) {
            quarantinePlugin(pluginId, "Missing package directory on disk", nowEpochMs)
            return@synchronized Result.failure(SecurityException("Plugin quarantined: package files missing"))
        }
        val entries = PluginImporter.readFolderEntriesSafe(slotDir, hostProfile).getOrElse { err ->
            quarantinePlugin(pluginId, err.message ?: "Unsafe file detected on disk", nowEpochMs)
            return@synchronized Result.failure(SecurityException("Plugin quarantined: ${err.message}"))
        }
        val report = PluginPackageValidator.validateEntries(entries, hostProfile)
        if (!report.valid || report.manifest == null || report.document == null || report.manifestSha256 != rec.manifestSha256) {
            quarantinePlugin(
                pluginId,
                report.issues.firstOrNull { it.severity == "error" }?.message ?: "Manifest SHA-256 verification failed",
                nowEpochMs
            )
            return@synchronized Result.failure(SecurityException("Plugin quarantined: integrity or validation check failed"))
        }
        Result.success(
            PluginPackageBundle(
                manifest = report.manifest,
                document = report.document,
                sha256Sums = entries.mapValues { PluginCryptoAndPath.sha256Hex(it.value) },
                manifestSha256 = report.manifestSha256
            )
        )
    }

    fun quarantinePlugin(pluginId: String, reason: String, nowEpochMs: Long = System.currentTimeMillis()) = synchronized(storeLock) {
        val reg = loadRegistrySafe()
        val target = reg.plugins.firstOrNull { it.pluginId == pluginId } ?: return@synchronized
        val next = target.copy(
            lifecycleState = PluginLifecycleState.QUARANTINED.id,
            lastError = reason,
            failureCount = target.failureCount + 1,
            updatedAtEpochMs = nowEpochMs
        )
        saveRegistry(reg.copy(plugins = reg.plugins.filterNot { it.pluginId == pluginId } + next))
    }

    fun setPluginEnabled(pluginId: String, enabled: Boolean, nowEpochMs: Long = System.currentTimeMillis()): Result<InstalledPluginRecord> = synchronized(storeLock) {
        val reg = loadRegistrySafe()
        val target = reg.plugins.firstOrNull { it.pluginId == pluginId }
            ?: return@synchronized Result.failure(IllegalStateException("Plugin not found"))
        val currentState = PluginLifecycleManager.parseLifecycleState(target.lifecycleState) ?: PluginLifecycleState.DISABLED
        val desiredState = if (enabled) PluginLifecycleState.ENABLED else PluginLifecycleState.DISABLED
        if (!PluginLifecycleManager.canTransition(currentState, desiredState)) {
            return@synchronized Result.failure(SecurityException("Quarantined or removed plugin cannot be transitioned directly to '${desiredState.id}'."))
        }
        val next = target.copy(
            lifecycleState = desiredState.id,
            updatedAtEpochMs = nowEpochMs
        )
        saveRegistry(reg.copy(plugins = reg.plugins.filterNot { it.pluginId == pluginId } + next))
        Result.success(next)
    }

    fun rollbackPlugin(pluginId: String, nowEpochMs: Long = System.currentTimeMillis()): Result<InstalledPluginRecord> = synchronized(storeLock) {
        val reg = loadRegistrySafe()
        val target = reg.plugins.firstOrNull { it.pluginId == pluginId }
            ?: return@synchronized Result.failure(IllegalStateException("Plugin not found"))
        val snapshot = loadRollbackSnapshot(pluginId)
        val prevVer = target.previousVersion ?: snapshot?.previousVersion
        val prevCode = target.previousVersionCode ?: snapshot?.previousVersionCode
        if (prevVer.isNullOrBlank() || prevCode == null) {
            return@synchronized Result.failure(IllegalStateException("No previous version snapshot available to roll back."))
        }
        val prevDir = pluginPackageSlotDir(pluginId, prevVer, prevCode)
        if (!prevDir.exists()) {
            return@synchronized Result.failure(IllegalStateException("Previous version files missing on disk."))
        }
        val entries = PluginImporter.readFolderEntriesSafe(prevDir).getOrElse { return@synchronized Result.failure(it) }
        val report = PluginPackageValidator.validateEntries(entries)
        if (!report.valid || report.manifest == null || report.document == null) {
            return@synchronized Result.failure(SecurityException("Previous snapshot failed validation."))
        }
        if (snapshot != null) {
            saveInstanceState(snapshot.previousInstanceState.copy(updatedAtEpochMs = nowEpochMs)).getOrElse {
                return@synchronized Result.failure(it)
            }
        }
        val restored = target.copy(
            displayName = report.manifest.displayName,
            description = report.manifest.description,
            activeVersion = report.manifest.version,
            activeVersionCode = report.manifest.versionCode,
            previousVersion = null,
            previousVersionCode = null,
            manifestSha256 = report.manifestSha256,
            dataSchemaVersion = report.manifest.dataSchemaVersion,
            approvedCapabilities = snapshot?.previousApprovedCapabilities ?: target.approvedCapabilities,
            lifecycleState = PluginLifecycleState.DISABLED.id,
            failureCount = 0,
            lastError = "Rolled back safely to v${report.manifest.version} (disabled pending review)",
            updatedAtEpochMs = nowEpochMs
        )
        saveRegistry(reg.copy(plugins = reg.plugins.filterNot { it.pluginId == pluginId } + restored))
        Result.success(restored)
    }

    fun uninstallPlugin(pluginId: String, policy: UninstallDataPolicy, nowEpochMs: Long = System.currentTimeMillis()): Boolean = synchronized(storeLock) {
        val reg = loadRegistrySafe()
        val target = reg.plugins.firstOrNull { it.pluginId == pluginId } ?: return@synchronized false
        val safeId = PluginCryptoAndPath.safeStorageSegment(pluginId)
        File(packagesDir, safeId).deleteRecursively()
        val stFile = instanceStateFile(pluginId, target.installationId)
        if (policy == UninstallDataPolicy.DELETE_DATA) {
            stFile.delete()
            File(snapshotsDir, "${safeId}__rollback.json").delete()
        } else if (stFile.exists()) {
            // Preserve provenance & display metadata inside orphaned state JSON per S4
            val cur = loadInstanceState(pluginId, target.installationId)
            saveInstanceState(
                cur.copy(
                    displayName = cur.displayName.ifBlank { target.displayName },
                    packageFingerprint = cur.packageFingerprint.ifBlank { target.manifestSha256 },
                    dataSchemaVersion = maxOf(cur.dataSchemaVersion, target.dataSchemaVersion),
                    updatedAtEpochMs = nowEpochMs
                ),
                tierOverride = target.tier
            )
        }
        saveRegistry(reg.copy(plugins = reg.plugins.filterNot { it.pluginId == pluginId }))
        true
    }

    fun scanOrphanedData(): List<OrphanedPluginDataSummary> = synchronized(storeLock) {
        val activeKeys = loadRegistrySafe().plugins.map { "${it.pluginId}::${it.installationId}" }.toSet()
        stateDir.listFiles()
            ?.filter { it.isFile && it.extension == "json" }
            ?.mapNotNull { file ->
                val state = runCatching {
                    PluginPlatformJson.tolerantJson.decodeFromString<PluginInstanceState>(file.readText(Charsets.UTF_8))
                }.getOrNull() ?: return@mapNotNull null
                val key = "${state.pluginId}::${state.installationId}"
                if (key in activeKeys) return@mapNotNull null
                OrphanedPluginDataSummary(
                    pluginId = state.pluginId,
                    displayName = state.displayName.ifBlank { state.pluginId },
                    installationId = state.installationId,
                    packageFingerprint = state.packageFingerprint,
                    dataSchemaVersion = state.dataSchemaVersion,
                    migrationVersion = state.migrationVersion,
                    recordCount = state.records.values.sumOf { it.size },
                    byteSize = file.length(),
                    updatedAtEpochMs = state.updatedAtEpochMs,
                    stateFileName = file.name
                )
            }
            ?.sortedByDescending { it.updatedAtEpochMs }
            .orEmpty()
    }

    fun deleteOrphanedData(pluginId: String, installationId: String, confirmed: Boolean): Result<Boolean> = synchronized(storeLock) {
        if (!confirmed) {
            return@synchronized Result.failure(IllegalStateException("Explicit confirmation is required before deleting orphaned plugin data."))
        }
        if (!PluginCryptoAndPath.isValidPluginId(pluginId)) {
            return@synchronized Result.failure(IllegalArgumentException("Invalid pluginId: $pluginId"))
        }
        val active = loadRegistrySafe().plugins.any { it.pluginId == pluginId && it.installationId == installationId }
        if (active) {
            return@synchronized Result.failure(IllegalStateException("Data belongs to an active installed plugin; uninstall first."))
        }
        val deleted = instanceStateFile(pluginId, installationId).delete()
        Result.success(deleted)
    }

    fun previewRelinkOrphanedData(
        pluginId: String,
        oldInstallationId: String,
        candidateManifest: PluginManifest,
        candidateSha256: String,
        previousApprovedCapabilities: List<String> = emptyList()
    ): Result<RelinkValidationReport> = synchronized(storeLock) {
        val orphan = scanOrphanedData().firstOrNull {
            it.pluginId == pluginId && it.installationId == oldInstallationId
        } ?: return@synchronized Result.failure(IllegalStateException("Orphaned state not found for $pluginId ($oldInstallationId)."))
        Result.success(
            PluginDataTransferManager.validateRelinkCandidate(
                orphan = orphan,
                candidateManifest = candidateManifest,
                candidateManifestSha256 = candidateSha256,
                previousApprovedCapabilities = previousApprovedCapabilities
            )
        )
    }

    fun confirmAndRelinkOrphanedData(
        pluginId: String,
        oldInstallationId: String,
        targetInstallationId: String,
        candidateManifest: PluginManifest,
        candidateSha256: String,
        previousApprovedCapabilities: List<String> = emptyList(),
        userConfirmed: Boolean,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Result<RelinkValidationReport> = synchronized(storeLock) {
        if (!userConfirmed) {
            return@synchronized Result.failure(IllegalStateException("Explicit user confirmation required to re-link orphaned data."))
        }
        val relink = previewRelinkOrphanedData(
            pluginId = pluginId,
            oldInstallationId = oldInstallationId,
            candidateManifest = candidateManifest,
            candidateSha256 = candidateSha256,
            previousApprovedCapabilities = previousApprovedCapabilities
        ).getOrElse { return@synchronized Result.failure(it) }
        if (!relink.allowed) {
            return@synchronized Result.failure(SecurityException(relink.blockReason ?: "Re-link blocked by validation policy."))
        }
        val oldState = loadInstanceState(pluginId, oldInstallationId)
        val migratedRecords = if (candidateManifest.dataSchemaVersion > oldState.dataSchemaVersion) {
            oldState.records.mapValues { (_, list) ->
                list.map { item -> item.copy(schemaVersion = candidateManifest.dataSchemaVersion) }
            }
        } else {
            oldState.records
        }
        val migratedState = oldState.copy(
            installationId = targetInstallationId,
            dataSchemaVersion = candidateManifest.dataSchemaVersion,
            migrationVersion = candidateManifest.dataSchemaVersion,
            packageFingerprint = candidateSha256,
            displayName = candidateManifest.displayName,
            records = migratedRecords,
            updatedAtEpochMs = nowEpochMs
        )
        saveInstanceState(migratedState).getOrElse { return@synchronized Result.failure(it) }
        if (oldInstallationId != targetInstallationId) {
            instanceStateFile(pluginId, oldInstallationId).delete()
        }
        Result.success(relink)
    }

    fun loadInstanceState(pluginId: String, installationId: String): PluginInstanceState = synchronized(storeLock) {
        ensureDirectoriesInitialized()
        val file = instanceStateFile(pluginId, installationId)
        if (!file.exists()) {
            return@synchronized PluginInstanceState(pluginId = pluginId, installationId = installationId)
        }
        runCatching {
            PluginPlatformJson.tolerantJson.decodeFromString<PluginInstanceState>(file.readText(Charsets.UTF_8))
        }.getOrElse {
            PluginInstanceState(pluginId = pluginId, installationId = installationId)
        }
    }

    fun saveInstanceState(
        state: PluginInstanceState,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile(),
        tierOverride: Int? = null
    ): Result<Unit> = synchronized(storeLock) {
        ensureDirectoriesInitialized()
        val effectiveTier = tierOverride
            ?: loadRegistrySafe().plugins.firstOrNull { it.pluginId == state.pluginId }?.tier
            ?: 1
        val quotas = hostProfile.quotasForTier(effectiveTier)
        val totalRecords = state.records.values.sumOf { it.size }
        if (totalRecords > quotas.maxRecordsPerCollection) {
            return@synchronized Result.failure(SecurityException("Plugin record limit exceeded ($totalRecords > ${quotas.maxRecordsPerCollection})."))
        }
        val encoded = PluginPlatformJson.json.encodeToString(state)
        val bytes = encoded.toByteArray(Charsets.UTF_8)
        if (bytes.size > quotas.maxInstanceStateBytes) {
            return@synchronized Result.failure(SecurityException("Plugin isolated storage quota exceeded (${bytes.size} > ${quotas.maxInstanceStateBytes} bytes)."))
        }
        val file = instanceStateFile(state.pluginId, state.installationId)
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeBytes(bytes)
        if (!tmp.renameTo(file)) {
            file.writeBytes(bytes)
            tmp.delete()
        }
        Result.success(Unit)
    }

    fun exportPluginDataOnly(
        pluginId: String,
        nowEpochMs: Long = System.currentTimeMillis(),
        installationIdOverride: String? = null
    ): Result<String> = synchronized(storeLock) {
        val reg = loadRegistrySafe()
        val rec = reg.plugins.firstOrNull { it.pluginId == pluginId }
        if (rec != null && (installationIdOverride == null || installationIdOverride == rec.installationId)) {
            val state = loadInstanceState(pluginId, rec.installationId)
            val env = PluginDataBackupEnvelope(
                format = "cairn_plugin_data_v1",
                pluginId = rec.pluginId,
                displayName = rec.displayName,
                installationId = rec.installationId,
                activeVersion = rec.activeVersion,
                packageFingerprint = rec.manifestSha256,
                dataSchemaVersion = rec.dataSchemaVersion,
                migrationVersion = state.migrationVersion,
                exportedAtEpochMs = nowEpochMs,
                instanceState = state
            )
            return@synchronized Result.success(PluginPlatformJson.json.encodeToString(PluginDataBackupEnvelope.serializer(), env))
        }
        val orphan = scanOrphanedData().firstOrNull {
            it.pluginId == pluginId && (installationIdOverride == null || it.installationId == installationIdOverride)
        } ?: return@synchronized Result.failure(IllegalStateException("Plugin data not found for: $pluginId"))
        val state = loadInstanceState(pluginId, orphan.installationId)
        val env = PluginDataBackupEnvelope(
            format = "cairn_plugin_data_v1",
            pluginId = orphan.pluginId,
            displayName = orphan.displayName,
            installationId = orphan.installationId,
            activeVersion = "uninstalled",
            packageFingerprint = orphan.packageFingerprint,
            dataSchemaVersion = orphan.dataSchemaVersion,
            migrationVersion = orphan.migrationVersion,
            exportedAtEpochMs = nowEpochMs,
            instanceState = state
        )
        Result.success(PluginPlatformJson.json.encodeToString(PluginDataBackupEnvelope.serializer(), env))
    }

    fun stageDataImportPreview(
        rawJson: String,
        targetPluginId: String? = null,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): StagedDataImportPreview =
        PluginDataTransferManager.validateAndStageDataImport(rawJson, targetPluginId, hostProfile)

    fun commitStagedDataImport(
        preview: StagedDataImportPreview,
        userConfirmed: Boolean,
        nowEpochMs: Long = System.currentTimeMillis(),
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): Result<Unit> = synchronized(storeLock) {
        if (!userConfirmed) {
            return@synchronized Result.failure(IllegalStateException("User confirmation is required before committing staged data import."))
        }
        val parsedState = preview.parsedState
        if (!preview.valid || parsedState == null) {
            return@synchronized Result.failure(IllegalArgumentException(preview.issues.firstOrNull { it.severity == "error" }?.message ?: "Invalid staged plugin import."))
        }
        val rec = loadRegistrySafe().plugins.firstOrNull { it.pluginId == preview.pluginId }
            ?: return@synchronized Result.failure(IllegalStateException("Install '${preview.pluginId}' first before restoring its plugin-only data."))
        if (preview.schemaVersion > rec.dataSchemaVersion) {
            return@synchronized Result.failure(SecurityException("Backup schema v${preview.schemaVersion} is newer than installed plugin schema v${rec.dataSchemaVersion}."))
        }
        val priorState = loadInstanceState(rec.pluginId, rec.installationId)
        val boundState = parsedState.copy(
            installationId = rec.installationId,
            packageFingerprint = rec.manifestSha256,
            displayName = rec.displayName,
            updatedAtEpochMs = nowEpochMs
        )
        val saveRes = saveInstanceState(boundState, hostProfile, tierOverride = rec.tier)
        if (saveRes.isFailure) {
            saveInstanceState(priorState, hostProfile, tierOverride = rec.tier)
        }
        saveRes
    }

    fun importPluginDataOnly(
        rawJson: String,
        targetPluginId: String? = null,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Result<Unit> = synchronized(storeLock) {
        val staged = stageDataImportPreview(rawJson, targetPluginId)
        commitStagedDataImport(staged, userConfirmed = true, nowEpochMs = nowEpochMs)
    }

    fun saveEditorDraft(draft: EditorDraftDocument, nowEpochMs: Long = System.currentTimeMillis()) = synchronized(storeLock) {
        ensureDirectoriesInitialized()
        val safeId = draft.draftId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(draftsDir, "$safeId.json")
        file.parentFile?.mkdirs()
        val stamped = PluginVisualBuilderEngine.syncAuthoritativeDraftModel(draft.copy(updatedAtEpochMs = nowEpochMs))
        val encoded = PluginPlatformJson.json.encodeToString(stamped)
        val tmp = File(draftsDir, "$safeId.json.tmp")
        tmp.writeText(encoded, Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            file.writeText(encoded, Charsets.UTF_8)
            tmp.delete()
        }
    }

    fun listEditorDrafts(): List<EditorDraftDocument> = synchronized(storeLock) {
        ensureDirectoriesInitialized()
        draftsDir.listFiles()
            ?.filter { it.isFile && it.extension == "json" && it.name != "__active_recovery_draft.json" }
            ?.mapNotNull { file ->
                runCatching {
                    PluginPlatformJson.tolerantJson.decodeFromString<EditorDraftDocument>(file.readText(Charsets.UTF_8))
                }.getOrNull()
            }
            ?.sortedByDescending { it.updatedAtEpochMs }
            .orEmpty()
    }

    fun saveRecoveryEditorSession(
        session: PluginEditorSession,
        nowEpochMs: Long = System.currentTimeMillis()
    ) = synchronized(storeLock) {
        ensureDirectoriesInitialized()
        val file = File(draftsDir, "__active_recovery_draft.json")
        file.parentFile?.mkdirs()
        val snap = EditorRecoverySnapshot(
            draft = session.draft.copy(
                editorMetadata = session.draft.editorMetadata.copy(
                    selectedNodeId = session.selectedNodeId
                )
            ),
            selectedNodeId = session.selectedNodeId,
            mode = session.mode.name,
            savedAtEpochMs = nowEpochMs
        )
        val encoded = PluginPlatformJson.json.encodeToString(EditorRecoverySnapshot.serializer(), snap)
        val tmp = File(draftsDir, "__active_recovery_draft.json.tmp")
        tmp.writeText(encoded, Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            file.writeText(encoded, Charsets.UTF_8)
            tmp.delete()
        }
    }

    fun loadRecoveryEditorSession(): EditorRecoverySnapshot? = synchronized(storeLock) {
        ensureDirectoriesInitialized()
        val file = File(draftsDir, "__active_recovery_draft.json")
        if (!file.exists()) return@synchronized null
        runCatching {
            PluginPlatformJson.tolerantJson.decodeFromString<EditorRecoverySnapshot>(file.readText(Charsets.UTF_8))
        }.getOrNull()
    }

    fun clearRecoveryEditorSession() = synchronized(storeLock) {
        ensureDirectoriesInitialized()
        val file = File(draftsDir, "__active_recovery_draft.json")
        if (file.exists()) {
            file.delete()
        }
        val tmp = File(draftsDir, "__active_recovery_draft.json.tmp")
        if (tmp.exists()) {
            tmp.delete()
        }
    }

    private fun draftHistoryFile(draftId: String): File {
        ensureDirectoriesInitialized()
        val safeId = draftId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val historyDir = File(draftsDir, "history")
        historyDir.mkdirs()
        return File(historyDir, "$safeId.history.json")
    }

    fun listDraftCheckpoints(draftId: String): List<DraftHistoryCheckpoint> = synchronized(storeLock) {
        val file = draftHistoryFile(draftId)
        if (!file.exists()) return@synchronized emptyList()
        runCatching {
            PluginPlatformJson.tolerantJson.decodeFromString<List<DraftHistoryCheckpoint>>(file.readText(Charsets.UTF_8))
                .sortedByDescending { it.savedAtEpochMs }
        }.getOrDefault(emptyList())
    }

    fun saveDraftCheckpoint(
        draft: EditorDraftDocument,
        reason: String = "Manual Snapshot",
        nowEpochMs: Long = System.currentTimeMillis(),
        maxEntries: Int = 15
    ): List<DraftHistoryCheckpoint> = synchronized(storeLock) {
        val existing = listDraftCheckpoints(draft.draftId)
        val snapshotDraft = PluginVisualBuilderEngine.syncAuthoritativeDraftModel(draft)
        val latest = existing.firstOrNull()
        if (latest != null) {
            val latestDoc = PluginPlatformJson.json.encodeToString(latest.draft.document)
            val currentDoc = PluginPlatformJson.json.encodeToString(snapshotDraft.document)
            if (
                latest.draft.displayName == snapshotDraft.displayName &&
                latest.draft.description == snapshotDraft.description &&
                latest.draft.requestedCapabilities == snapshotDraft.requestedCapabilities &&
                latestDoc == currentDoc
            ) {
                return@synchronized existing
            }
        }
        val summary = "${snapshotDraft.document.nodes.size} block(s) · ${snapshotDraft.displayName.ifBlank { snapshotDraft.pluginId }}"
        val checkpoint = DraftHistoryCheckpoint(
            checkpointId = "cp_${nowEpochMs}_${(snapshotDraft.document.nodes.size + existing.size)}",
            draftId = snapshotDraft.draftId,
            pluginId = snapshotDraft.pluginId,
            reason = reason,
            summary = summary,
            savedAtEpochMs = nowEpochMs,
            draft = snapshotDraft
        )
        val nextList = (listOf(checkpoint) + existing).take(maxEntries.coerceAtLeast(1))
        val file = draftHistoryFile(snapshotDraft.draftId)
        val encoded = PluginPlatformJson.json.encodeToString(nextList)
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(encoded, Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            file.writeText(encoded, Charsets.UTF_8)
            tmp.delete()
        }
        nextList
    }

    fun deleteDraftCheckpoints(draftId: String) = synchronized(storeLock) {
        val file = draftHistoryFile(draftId)
        if (file.exists()) {
            file.delete()
        }
        val tmp = File(file.parentFile, "${file.name}.tmp")
        if (tmp.exists()) {
            tmp.delete()
        }
    }
}

/**
 * Pure bounded deterministic declarative interpreter:
 * - Zero dynamic code, zero reflection, zero threads/network/IO.
 * - Zero host reads, zero host writes, zero host navigation.
 * - Deterministic timestamps supplied explicitly via context.
 */
object PluginInterpreter {
    private val templatePlaceholderRegex = Regex("\\{\\{\\s*([a-zA-Z0-9_.]+)\\s*\\}\\}")

    fun render(
        manifest: PluginManifest,
        document: PluginDocument,
        instanceState: PluginInstanceState,
        approvedCapabilities: Set<String>,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile(),
        isCancelled: () -> Boolean = { false }
    ): PluginRenderResult {
        val startNs = System.nanoTime()
        val quotas = hostProfile.quotasForTier(manifest.tier)
        if (isCancelled()) {
            return PluginRenderResult(ok = false, errorMessage = "Render cancelled before starting.")
        }
        if (document.nodes.size > quotas.maxNodeCount) {
            return PluginRenderResult(ok = false, errorMessage = "Graph exceeds max node budget (${quotas.maxNodeCount}).")
        }

        val resolvedVars = linkedMapOf<String, String>()
        document.variables.take(quotas.maxVariableCount).forEach { v ->
            resolvedVars[v.key] = instanceState.values[v.key] ?: v.defaultValue
        }
        listOf(
            "distill_output",
            "distill_notice",
            "last_timer_minutes",
            "last_timer_completed_at",
            "search_query"
        ).forEach { runtimeKey ->
            val v = instanceState.values[runtimeKey]
            if (v != null && !resolvedVars.containsKey(runtimeKey)) {
                resolvedVars[runtimeKey] = v
            }
        }
        instanceState.values.forEach { (k, v) ->
            if (resolvedVars.size < quotas.maxVariableCount && !resolvedVars.containsKey(k)) {
                resolvedVars[k] = v
            }
        }

        val routeIds = document.routes.map { it.routeId }.toSet()
        val activeRouteId = if (routeIds.isNotEmpty()) {
            instanceState.activeRouteId.takeIf { it in routeIds } ?: document.routes.first().routeId
        } else {
            "main"
        }

        val metadataAllowed = PluginCapabilityBroker.authorize(
            manifest,
            approvedCapabilities,
            PluginCapability.PLUGIN_METADATA.id
        ).allowed

        val ordered = document.nodes.sortedBy { it.orderIndex }
        val visible = mutableListOf<PluginRenderedNode>()

        var steps = 0
        for (node in ordered) {
            if (isCancelled()) {
                return PluginRenderResult(ok = false, errorMessage = "Render cancelled cleanly.")
            }
            steps++
            if (steps > quotas.maxLoopIterations) {
                return PluginRenderResult(ok = false, errorMessage = "Interpreter loop budget exceeded.")
            }
            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
            if (elapsedMs > quotas.maxExecutionMs) {
                return PluginRenderResult(ok = false, errorMessage = "Interpreter execution budget exceeded (${quotas.maxExecutionMs}ms).")
            }
            val nodeType = PluginNodeType.fromId(node.type)
                ?: return PluginRenderResult(ok = false, errorMessage = "Unknown node type rejected cleanly: ${node.type}")

            if (routeIds.isNotEmpty() && node.routeId != activeRouteId) {
                continue
            }

            val visCond = node.visibilityCondition
            val isVisible = if (visCond != null) evaluateCondition(visCond, resolvedVars) else true
            if (!isVisible) continue

            val reqCap = node.capabilityRequired ?: nodeType.requiredCapabilityDefault
            val auth = if (reqCap != null) {
                PluginCapabilityBroker.authorize(manifest, approvedCapabilities, reqCap)
            } else {
                BrokerAuthorizationResult(true, "", "No special capability")
            }

            val metaValues = linkedMapOf<String, String>().apply {
                putAll(resolvedVars)
                if (metadataAllowed) {
                    put("plugin.displayName", manifest.displayName)
                    put("plugin.version", manifest.version)
                    put("plugin.id", manifest.pluginId)
                }
            }

            val renderedTitle = PluginTextSanitizer.sanitizeUserText(
                resolveTemplate(node.title, metaValues),
                quotas.maxPayloadStringChars
            )
            val renderedBody = if (!auth.allowed) {
                "[Permission '${auth.capability}' not granted — tap Manage Plugins to approve]"
            } else {
                PluginTextSanitizer.sanitizeUserText(
                    resolveTemplate(node.body, metaValues),
                    quotas.maxPayloadStringChars
                )
            }
            visible += PluginRenderedNode(
                node = node,
                resolvedTitle = renderedTitle,
                resolvedBody = renderedBody
            )
        }

        val storageAllowed = PluginCapabilityBroker.authorize(manifest, approvedCapabilities, PluginCapability.PLUGIN_STORAGE.id).allowed
        val visibleCollections = if (storageAllowed) {
            instanceState.records
        } else {
            emptyMap()
        }

        val wikiCollection = document.nodes.firstNotNullOfOrNull { n ->
            if (n.type == PluginNodeType.WIKILINK_INDEX.id || !n.linkTargetCollection.isNullOrBlank()) {
                n.linkTargetCollection ?: n.recordCollection
            } else null
        } ?: if ("notes" in visibleCollections) "notes" else null

        val wikiReport = if (storageAllowed && wikiCollection != null) {
            PluginWikiLinkEngine.buildIndex(visibleCollections[wikiCollection].orEmpty())
        } else {
            null
        }

        return PluginRenderResult(
            ok = true,
            visibleNodes = visible,
            resolvedVariables = resolvedVars,
            recordCollections = visibleCollections,
            activeRouteId = activeRouteId,
            availableRoutes = document.routes,
            routeStack = instanceState.routeStack,
            wikiLinkIndex = wikiReport
        )
    }

    fun navigateBack(
        currentState: PluginInstanceState,
        document: PluginDocument,
        nowEpochMs: Long = System.currentTimeMillis()
    ): PluginExecutionResult {
        val validRoutes = document.routes.map { it.routeId }.toSet()
        val prevRoute = currentState.routeStack.lastOrNull()?.takeIf { validRoutes.isEmpty() || it in validRoutes }
            ?: document.routes.firstOrNull()?.routeId
            ?: "main"
        val nextStack = if (currentState.routeStack.isNotEmpty()) currentState.routeStack.dropLast(1) else emptyList()
        return PluginExecutionResult(
            status = "applied",
            reason = "Navigated back inside isolated plugin routes.",
            nextState = currentState.copy(
                activeRouteId = prevRoute,
                routeStack = nextStack,
                routeArgs = emptyMap(),
                updatedAtEpochMs = nowEpochMs
            )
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
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile(),
        isCancelled: () -> Boolean = { false }
    ): PluginExecutionResult {
        if (context.cancelled || isCancelled()) {
            return PluginExecutionResult(
                status = "cancelled",
                reason = "Action cancelled by user before committing.",
                nextState = currentState
            )
        }
        if (context.pluginId != manifest.pluginId || currentState.pluginId != manifest.pluginId) {
            return PluginExecutionResult("rejected", "Plugin namespace isolation mismatch.", currentState)
        }
        if (context.correlationId.isNotBlank() && context.correlationId in currentState.processedCorrelationIds) {
            return PluginExecutionResult("duplicate", "Duplicate submission prevented (idempotent key already committed).", currentState)
        }

        if (nodeId == "__nav_back__") {
            return navigateBack(currentState, document, context.nowEpochMs)
        }
        val quotas = hostProfile.quotasForTier(manifest.tier)
        val node = document.nodes.firstOrNull { it.nodeId == nodeId }
            ?: return PluginExecutionResult("rejected", "Target node '$nodeId' not found.", currentState)
        val nodeType = PluginNodeType.fromId(node.type)
            ?: return PluginExecutionResult("rejected", "Unknown node type '${node.type}'.", currentState)

        val reqCap = node.capabilityRequired ?: nodeType.requiredCapabilityDefault
        if (reqCap != null) {
            val auth = PluginCapabilityBroker.authorize(manifest, approvedCapabilities, reqCap)
            if (!auth.allowed) {
                return PluginExecutionResult("rejected", auth.reason, currentState)
            }
        }

        val varMap = document.variables.associateBy { it.key }
        val nextValues = currentState.values.toMutableMap()
        document.variables.forEach { v ->
            if (!nextValues.containsKey(v.key)) nextValues[v.key] = v.defaultValue
        }

        if (nodeType == PluginNodeType.FORM || nodeType == PluginNodeType.STATE_WRITE) {
            val computeAuth = PluginCapabilityBroker.authorize(
                manifest,
                approvedCapabilities,
                PluginCapability.PLUGIN_LOCAL_COMPUTATION.id
            )
            if (!computeAuth.allowed) {
                return PluginExecutionResult("rejected", computeAuth.reason, currentState)
            }
            for (field in node.fields) {
                if (isCancelled()) {
                    return PluginExecutionResult("cancelled", "Action cancelled during input validation.", currentState)
                }
                val rawTrimmed = formInputs[field.targetVariable].orEmpty().trim()
                if (field.required && rawTrimmed.isBlank()) {
                    return PluginExecutionResult("rejected", "${field.label} is required.", currentState)
                }
                val def = varMap[field.targetVariable]
                val maxCp = field.maxLength ?: def?.maxLength ?: quotas.maxPayloadStringChars
                val unicodeCount = rawTrimmed.codePointCount(0, rawTrimmed.length)
                if (unicodeCount > maxCp) {
                    return PluginExecutionResult(
                        "rejected",
                        "${field.label} exceeds maximum length ($unicodeCount/$maxCp characters).",
                        currentState
                    )
                }
                val raw = PluginTextSanitizer.sanitizeUserText(rawTrimmed, maxCp)
                if (raw.isNotEmpty() && field.valueType == PluginValueType.ENUM.id) {
                    val allowedOpts = field.enumOptions.ifEmpty { def?.enumOptions.orEmpty() }
                    if (raw !in allowedOpts) {
                        return PluginExecutionResult(
                            "rejected",
                            "${field.label} must be one of: ${allowedOpts.joinToString(", ")}.",
                            currentState
                        )
                    }
                }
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
                nextValues[field.targetVariable] = raw
            }
        }

        // Propagate downstream VariableSet / connected nodes in DAG order (bounded depth)
        val outgoing = document.connections.filter { it.fromNodeId == node.nodeId }.take(quotas.maxGraphDepth)
        outgoing.forEach { edge ->
            val dst = document.nodes.firstOrNull { it.nodeId == edge.toNodeId }
            val dstVar = dst?.targetVariable
            if (dstVar != null && nextValues.containsKey(dstVar)) {
                nextValues[dstVar] = nextValues[dstVar].orEmpty()
            }
        }

        val nextRecords = currentState.records.mapValues { it.value.toMutableList() }.toMutableMap()
        val nowIso = Instant.ofEpochMilli(context.nowEpochMs).toString()
        var nextRouteId = currentState.activeRouteId
        var nextRouteStack = currentState.routeStack
        var nextRouteArgs = currentState.routeArgs

        when (nodeType) {
            PluginNodeType.FORM, PluginNodeType.STATE_WRITE -> {
                val storageAuth = PluginCapabilityBroker.authorize(manifest, approvedCapabilities, PluginCapability.PLUGIN_STORAGE.id)
                if (!storageAuth.allowed) {
                    return PluginExecutionResult("rejected", storageAuth.reason, currentState)
                }
                val collection = node.recordCollection?.takeIf { it.isNotBlank() } ?: "records"
                val existingList = nextRecords.getOrPut(collection) { mutableListOf() }
                if (context.correlationId.isNotBlank() && existingList.any { it.idempotencyKey == context.correlationId }) {
                    return PluginExecutionResult("duplicate", "Record with this idempotency key already exists.", currentState)
                }
                val fieldMap = linkedMapOf<String, String>()
                val summaryParts = mutableListOf<String>()
                node.fields.forEach { f ->
                    val v = nextValues[f.targetVariable].orEmpty()
                    if (v.isNotEmpty()) {
                        fieldMap[f.targetVariable] = v
                        summaryParts += "${f.label}: $v"
                    }
                }
                val rawTags = formInputs["tags"].orEmpty().ifBlank { fieldMap["tags"].orEmpty() }
                val parsedTags = rawTags.split(',', ';')
                    .map { PluginTextSanitizer.sanitizeUserText(it.trim(), 40) }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .take(12)
                val fullTextForLinks = buildString {
                    append(fieldMap.values.joinToString(" "))
                }
                val extractedLinks = PluginWikiLinkEngine.extractTargetTitles(fullTextForLinks)
                val recId = "rec_${context.nowEpochMs}_${PluginCryptoAndPath.sha256Hex((context.correlationId + ":" + collection + ":" + existingList.size).toByteArray()).take(8)}"
                val item = PluginRecordItem(
                    id = recId,
                    pluginId = manifest.pluginId,
                    schemaVersion = manifest.dataSchemaVersion,
                    fields = fieldMap,
                    summary = summaryParts.joinToString(" • ").ifBlank { node.title },
                    createdAt = nowIso,
                    updatedAt = nowIso,
                    idempotencyKey = context.correlationId.ifBlank { recId },
                    tags = parsedTags,
                    isDraft = formInputs["is_draft"].equals("true", ignoreCase = true) ||
                        fieldMap["is_draft"].equals("true", ignoreCase = true),
                    isFavorite = formInputs["is_favorite"].equals("true", ignoreCase = true) ||
                        fieldMap["is_favorite"].equals("true", ignoreCase = true),
                    isArchived = formInputs["is_archived"].equals("true", ignoreCase = true) ||
                        fieldMap["is_archived"].equals("true", ignoreCase = true),
                    wikiLinks = extractedLinks,
                    editHistoryCount = 1
                )
                existingList.add(0, item)
                if (existingList.size > quotas.maxRecordsPerCollection) {
                    return PluginExecutionResult("rejected", "Collection quota reached (${quotas.maxRecordsPerCollection} records).", currentState)
                }
            }
            PluginNodeType.DELETE_RECORD -> {
                val storageAuth = PluginCapabilityBroker.authorize(manifest, approvedCapabilities, PluginCapability.PLUGIN_STORAGE.id)
                if (!storageAuth.allowed) {
                    return PluginExecutionResult("rejected", storageAuth.reason, currentState)
                }
                if (node.requiresConfirmation && !context.confirmed) {
                    return PluginExecutionResult("cancelled", "Deletion requires explicit confirmation.", currentState)
                }
                val collection = node.recordCollection?.takeIf { it.isNotBlank() } ?: "records"
                val targetId = context.targetRecordId.orEmpty()
                if (targetId.isBlank()) {
                    return PluginExecutionResult("rejected", "Missing record ID to delete.", currentState)
                }
                val list = nextRecords[collection]
                    ?: return PluginExecutionResult("rejected", "Record not found in this plugin's namespace.", currentState)
                val target = list.firstOrNull { it.id == targetId && it.pluginId == manifest.pluginId }
                    ?: return PluginExecutionResult("rejected", "Delete blocked: record '$targetId' does not belong to '${manifest.pluginId}'.", currentState)
                list.remove(target)
            }
            PluginNodeType.VARIABLE_SET -> {
                val tv = node.targetVariable
                if (!tv.isNullOrBlank()) {
                    nextValues[tv] = resolveTemplate(node.targetValue.orEmpty(), nextValues)
                }
            }
            PluginNodeType.CONFIRMATION -> {
                if (!context.confirmed) {
                    return PluginExecutionResult("cancelled", "Confirmation not provided.", currentState)
                }
                val tv = node.targetVariable
                if (!tv.isNullOrBlank()) {
                    nextValues[tv] = node.targetValue ?: "confirmed"
                }
            }
            PluginNodeType.NAVIGATE_ROUTE -> {
                val targetRoute = formInputs["targetRouteId"]?.takeIf { it.isNotBlank() }
                    ?: node.targetRouteId
                    ?: return PluginExecutionResult("rejected", "Missing target route.", currentState)
                val declaredIds = document.routes.map { it.routeId }.toSet()
                if (declaredIds.isNotEmpty() && targetRoute !in declaredIds) {
                    return PluginExecutionResult("rejected", "Undeclared plugin route '$targetRoute'.", currentState)
                }
                if (targetRoute != currentState.activeRouteId) {
                    nextRouteStack = (currentState.routeStack + currentState.activeRouteId).takeLast(16)
                    nextRouteId = targetRoute
                    nextRouteArgs = node.targetRouteArgs + formInputs.filterKeys { it != "targetRouteId" }
                }
            }
            PluginNodeType.TIMER_COUNTDOWN -> {
                val boundedMin = node.timerMinutes.coerceIn(1, 30)
                nextValues["last_timer_minutes"] = boundedMin.toString()
                nextValues["last_timer_completed_at"] = nowIso
            }
            PluginNodeType.SEARCH_BAR -> {
                val query = PluginTextSanitizer.sanitizeUserText(formInputs["query"].orEmpty(), 120)
                val tv = node.targetVariable ?: "search_query"
                nextValues[tv] = query
            }
            PluginNodeType.DISTILL_NOTE -> {
                val src = formInputs["source_text"]?.takeIf { it.isNotBlank() }
                    ?: formInputs["sourceText"]?.takeIf { it.isNotBlank() }
                    ?: node.sourceNodeId?.let { nextValues[it] }?.takeIf { it.isNotBlank() }
                    ?: nextValues["note"]?.takeIf { it.isNotBlank() }
                    ?: nextValues["source_text"].orEmpty()
                if (src.isBlank()) {
                    return PluginExecutionResult("rejected", "Enter note text before running deterministic rule distillation.", currentState)
                }
                val distilled = DeterministicRuleDistiller.distill(src)
                nextValues["distill_output"] = PluginTextSanitizer.sanitizeUserText(distilled.structuredMarkdown, quotas.maxPayloadStringChars)
                nextValues["distill_notice"] = DeterministicRuleDistiller.NON_AI_NOTICE
                val targetCollection = node.recordCollection?.takeIf { it.isNotBlank() }
                if (targetCollection != null &&
                    PluginCapabilityBroker.authorize(manifest, approvedCapabilities, PluginCapability.PLUGIN_STORAGE.id).allowed
                ) {
                    val existingList = nextRecords.getOrPut(targetCollection) { mutableListOf() }
                    val recId = "rec_${context.nowEpochMs}_${PluginCryptoAndPath.sha256Hex((context.correlationId + ":" + targetCollection + ":" + existingList.size).toByteArray()).take(8)}"
                    val item = PluginRecordItem(
                        id = recId,
                        pluginId = manifest.pluginId,
                        schemaVersion = manifest.dataSchemaVersion,
                        fields = linkedMapOf(
                            "title" to (formInputs["title"]?.takeIf { it.isNotBlank() } ?: "Distilled Note"),
                            "distilled_summary" to distilled.structuredMarkdown,
                            "method" to DeterministicRuleDistiller.NON_AI_NOTICE
                        ),
                        summary = "${distilled.bullets.size} bullets • ${distilled.nextActions.size} actions • ${distilled.openQuestions.size} questions",
                        createdAt = nowIso,
                        updatedAt = nowIso,
                        idempotencyKey = context.correlationId.ifBlank { recId },
                        tags = listOf("distilled", "rule-based"),
                        wikiLinks = distilled.wikiLinks
                    )
                    existingList.add(0, item)
                }
            }
            PluginNodeType.WIKILINK_INDEX -> {
                val targetTitle = PluginTextSanitizer.sanitizeUserText(formInputs["create_title"].orEmpty(), 120)
                if (targetTitle.isNotBlank()) {
                    val storageAuth = PluginCapabilityBroker.authorize(manifest, approvedCapabilities, PluginCapability.PLUGIN_STORAGE.id)
                    if (!storageAuth.allowed) {
                        return PluginExecutionResult("rejected", storageAuth.reason, currentState)
                    }
                    val targetCol = node.linkTargetCollection ?: node.recordCollection ?: "notes"
                    val existingList = nextRecords.getOrPut(targetCol) { mutableListOf() }
                    val normalizedKey = PluginWikiLinkEngine.normalizeTargetKey(targetTitle)
                    if (existingList.any { !it.isArchived && PluginWikiLinkEngine.normalizeTargetKey(PluginWikiLinkEngine.resolveNoteTitle(it)) == normalizedKey }) {
                        return PluginExecutionResult("duplicate", "Note '$targetTitle' already exists.", currentState)
                    }
                    val item = PluginWikiLinkEngine.createNoteRecordForDanglingTarget(
                        pluginId = manifest.pluginId,
                        schemaVersion = manifest.dataSchemaVersion,
                        targetTitle = targetTitle,
                        paraCategory = formInputs["para_category"]?.takeIf { it.isNotBlank() } ?: "Resource",
                        nowEpochMs = context.nowEpochMs,
                        correlationId = context.correlationId.ifBlank { "wikilink_${context.nowEpochMs}_${existingList.size}" }
                    )
                    existingList.add(0, item)
                    if (existingList.size > quotas.maxRecordsPerCollection) {
                        return PluginExecutionResult("rejected", "Collection quota reached (${quotas.maxRecordsPerCollection} records).", currentState)
                    }
                }
            }
            PluginNodeType.CARD, PluginNodeType.RECORD_LIST, PluginNodeType.CONTAINER -> Unit
        }

        val updatedCorr = (currentState.processedCorrelationIds + context.correlationId)
            .filter { it.isNotBlank() }
            .takeLast(128)

        val nextState = currentState.copy(
            values = nextValues,
            records = nextRecords,
            processedCorrelationIds = updatedCorr,
            updatedAtEpochMs = context.nowEpochMs,
            activeRouteId = nextRouteId,
            routeStack = nextRouteStack,
            routeArgs = nextRouteArgs
        )
        return PluginExecutionResult(
            status = "applied",
            reason = "Executed declaratively within plugin boundaries",
            nextState = nextState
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

    private fun resolveTemplate(raw: String, vars: Map<String, String>): String {
        if (!raw.contains("{{")) return raw
        return templatePlaceholderRegex.replace(raw) { match ->
            val key = match.groupValues[1]
            if (key.startsWith("host.")) match.value else vars[key] ?: ""
        }
    }
}

object PluginVisualEditorEngine {

    val paletteCategories: List<String> = listOf("All", "Display", "Forms & Storage", "Logic", "Tier-2 Hubs")

    val paletteItems: List<PluginPaletteItem> = listOf(
        PluginPaletteItem(
            id = "pal_card",
            category = "Display",
            title = "Summary Card",
            description = "Display read-only offline guidance using semantic theme tokens.",
            nodeType = PluginNodeType.CARD,
            defaultTitle = "Offline Note Card",
            defaultBody = "Plugin-owned offline display.",
            capabilityRequired = PluginCapability.PLUGIN_METADATA.id
        ),
        PluginPaletteItem(
            id = "pal_container",
            category = "Display",
            title = "Section Container",
            description = "Visual group container accepting nested child blocks cleanly.",
            nodeType = PluginNodeType.CONTAINER,
            defaultTitle = "Section Group",
            defaultBody = "Grouped offline blocks.",
            capabilityRequired = null
        ),
        PluginPaletteItem(
            id = "pal_form",
            category = "Forms & Storage",
            title = "Check-In Form",
            description = "Structured form writing to isolated plugin storage only.",
            nodeType = PluginNodeType.FORM,
            defaultTitle = "Daily Check-In",
            defaultBody = "Saved locally in plugin storage only.",
            defaultActionLabel = "Save Check-In",
            capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
            defaultCollection = "checkins"
        ),
        PluginPaletteItem(
            id = "pal_list",
            category = "Forms & Storage",
            title = "Recent Records List",
            description = "Display plugin-owned records with confirmed deletion.",
            nodeType = PluginNodeType.RECORD_LIST,
            defaultTitle = "Recent Check-Ins",
            defaultBody = "Plugin-owned records only.",
            capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
            defaultCollection = "checkins"
        ),
        PluginPaletteItem(
            id = "pal_delete",
            category = "Forms & Storage",
            title = "Confirmed Delete Action",
            description = "Delete a selected record strictly inside this plugin's storage.",
            nodeType = PluginNodeType.DELETE_RECORD,
            defaultTitle = "Delete Selected Entry",
            defaultBody = "Requires explicit confirmation.",
            defaultActionLabel = "Delete Entry",
            capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
            defaultCollection = "checkins"
        ),
        PluginPaletteItem(
            id = "pal_var_set",
            category = "Logic",
            title = "Set Local Variable",
            description = "Update a declared typed variable offline.",
            nodeType = PluginNodeType.VARIABLE_SET,
            defaultTitle = "Update Variable",
            defaultBody = "Updates local variable deterministically.",
            defaultActionLabel = "Apply",
            capabilityRequired = PluginCapability.PLUGIN_LOCAL_COMPUTATION.id
        ),
        PluginPaletteItem(
            id = "pal_confirm",
            category = "Logic",
            title = "Confirmation Step",
            description = "Explicit user confirmation or cancellation branch.",
            nodeType = PluginNodeType.CONFIRMATION,
            defaultTitle = "Confirm Choice",
            defaultBody = "Proceed only on explicit tap.",
            defaultActionLabel = "Confirm",
            capabilityRequired = PluginCapability.PLUGIN_LOCAL_COMPUTATION.id
        ),
        PluginPaletteItem(
            id = "pal_nav_route",
            category = "Tier-2 Hubs",
            title = "Navigate Route",
            description = "Switch between plugin-owned sub-screens inside approved.plugin.detail.",
            nodeType = PluginNodeType.NAVIGATE_ROUTE,
            defaultTitle = "Open Sub-Screen",
            defaultBody = "Stays strictly inside host plugin slot.",
            defaultActionLabel = "Open Screen",
            capabilityRequired = PluginCapability.PLUGIN_LOCAL_COMPUTATION.id
        ),
        PluginPaletteItem(
            id = "pal_search",
            category = "Tier-2 Hubs",
            title = "Search & Filter Bar",
            description = "Offline keyword, tag, PARA, draft, favorite, and archive search.",
            nodeType = PluginNodeType.SEARCH_BAR,
            defaultTitle = "Search Records",
            defaultBody = "Searches isolated plugin records offline.",
            defaultActionLabel = "Search",
            capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
            defaultCollection = "notes"
        ),
        PluginPaletteItem(
            id = "pal_timer",
            category = "Tier-2 Hubs",
            title = "Bounded UI Countdown",
            description = "In-memory 1-30 min UI countdown timer (zero alarms/FGS/notifications).",
            nodeType = PluginNodeType.TIMER_COUNTDOWN,
            defaultTitle = "Focus Countdown",
            defaultBody = "Bounded in-memory UI timer only.",
            defaultActionLabel = "Start 5-Min Timer",
            capabilityRequired = PluginCapability.PLUGIN_LOCAL_COMPUTATION.id
        ),
        PluginPaletteItem(
            id = "pal_distill",
            category = "Tier-2 Hubs",
            title = "Rule-Based Distiller",
            description = "9-step deterministic offline rule extraction (no AI used).",
            nodeType = PluginNodeType.DISTILL_NOTE,
            defaultTitle = "Distill Note (Rule-Based)",
            defaultBody = DeterministicRuleDistiller.NON_AI_NOTICE,
            defaultActionLabel = "Distill Note",
            capabilityRequired = PluginCapability.PLUGIN_LOCAL_COMPUTATION.id,
            defaultCollection = "distillations"
        ),
        PluginPaletteItem(
            id = "pal_wikilinks",
            category = "Tier-2 Hubs",
            title = "WikiLink & Backlinks Index",
            description = "Offline [[WikiLink]] graph, backlinks, and safe dangling note creation.",
            nodeType = PluginNodeType.WIKILINK_INDEX,
            defaultTitle = "WikiLinks & Backlinks",
            defaultBody = "Indexed deterministically from isolated plugin notes.",
            defaultActionLabel = "Create Linked Note",
            capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
            defaultCollection = "notes"
        )
    )

    val starterTemplates: List<PluginStarterTemplate> = listOf(
        PluginStarterTemplate(
            id = "tpl_daily_calm_checkin",
            title = "Daily Calm Check-in",
            summary = "Offline calm / mixed / strained check-in + optional 280-char note + recent list.",
            draft = createDefaultDraft(
                draftId = "tpl_daily_calm_checkin",
                pluginId = "org.cairn.daily-calm-checkin",
                displayName = "Daily Calm Check-in"
            )
        ),
        PluginStarterTemplate(
            id = "tpl_quiet_notes",
            title = "Quiet Offline Note Pad",
            summary = "Isolated plugin-owned note capture and record list.",
            draft = EditorDraftDocument(
                draftId = "tpl_quiet_notes",
                pluginId = "org.cairn.custom.quiet-notes",
                displayName = "Quiet Offline Notes",
                description = "Offline plugin-owned reflection note list.",
                document = PluginDocument(
                    schemaVersion = 1,
                    variables = listOf(
                        PluginVariableDef("note", "Short Note", PluginValueType.TEXT.id, "", required = true, maxLength = 280)
                    ),
                    nodes = listOf(
                        PluginNodeDef(
                            nodeId = "card_intro",
                            type = PluginNodeType.CARD.id,
                            title = "Quiet Notes",
                            body = "Offline plugin-owned scratchpad.",
                            orderIndex = 0,
                            themeToken = "primary",
                            capabilityRequired = PluginCapability.PLUGIN_METADATA.id
                        ),
                        PluginNodeDef(
                            nodeId = "form_note",
                            type = PluginNodeType.FORM.id,
                            title = "Capture Note",
                            body = "Saved inside plugin storage only.",
                            orderIndex = 1,
                            themeToken = "surface",
                            actionLabel = "Save Note",
                            capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
                            recordCollection = "notes",
                            fields = listOf(
                                PluginFieldDef("f_note", "Short Note", "note", PluginValueType.TEXT.id, required = true, maxLength = 280, placeholder = "One quiet thought")
                            )
                        ),
                        PluginNodeDef(
                            nodeId = "list_notes",
                            type = PluginNodeType.RECORD_LIST.id,
                            title = "Saved Notes",
                            body = "Plugin-owned records only.",
                            orderIndex = 2,
                            themeToken = "surfaceVariant",
                            capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
                            recordCollection = "notes"
                        )
                    )
                )
            )
        )
    ) + Tier2ReferencePluginFactory.starterTemplatesForTier2() + listOf(
        PluginStarterTemplate(
            id = "tpl_today_pulse_card",
            title = "Today Focus Pulse Card (Tier 3)",
            summary = "Safe Home Card slot contribution showing redacted practice completion counts and next focus window.",
            draft = EditorDraftDocument(
                draftId = "tpl_today_pulse_card",
                pluginId = "org.cairn.custom.today-pulse",
                displayName = "Today Focus Pulse",
                description = "Redacted daily rhythm summary card contributed cleanly into the Home slot.",
                version = "1.0.0",
                tier = 3,
                targetSlots = listOf(PluginSlotId.HOME_CARD.id, PluginSlotId.APPROVED_PLUGIN_DETAIL.id),
                requestedCapabilities = listOf(
                    PluginCapability.PLUGIN_METADATA.id,
                    PluginCapability.PLUGIN_THEME_TOKENS.id,
                    PluginCapability.PLUGIN_LOCAL_COMPUTATION.id,
                    PluginCapability.PLUGIN_SLOT_CONTRIBUTE.id,
                    PluginCapability.PLUGIN_PROJECTION_TODAY_SUMMARY.id,
                    PluginCapability.PLUGIN_PROJECTION_TIME_BLOCK_SUMMARY.id
                ),
                document = PluginDocument(
                    schemaVersion = 1,
                    nodes = listOf(
                        PluginNodeDef(
                            nodeId = "pulse_card",
                            type = PluginNodeType.CARD.id,
                            title = "Rhythm Pulse: {{host.today.completedCount}}/{{host.today.totalCount}} done",
                            body = "Energy mode: {{host.today.energyMode}} · Next block: {{host.timeblock.nextWindow}} · Planned: {{host.timeblock.plannedMinutes}} min.",
                            orderIndex = 0,
                            themeToken = "secondary",
                            capabilityRequired = PluginCapability.PLUGIN_METADATA.id,
                            accessibilityLabel = "Today Focus Pulse Summary Card"
                        )
                    )
                )
            )
        ),
        PluginStarterTemplate(
            id = "tpl_cedar_appearance_pack",
            title = "Cedar & Chimes Appearance Pack (Tier 4)",
            summary = "WCAG AA verified Cedar Paper palette, editorial serif font pack, calm motion, mindfulness chimes & dial catalog.",
            draft = EditorDraftDocument(
                draftId = "tpl_cedar_appearance_pack",
                pluginId = "org.cairn.custom.cedar-appearance",
                displayName = "Cedar & Chimes Appearance Pack",
                description = "Offline accessible palette, typography, bounded motion, non-alarm bells, and watch dial preview.",
                version = "1.0.0",
                tier = 4,
                targetSlots = listOf(PluginSlotId.SETTINGS_SECTION.id, PluginSlotId.APPROVED_PLUGIN_DETAIL.id),
                requestedCapabilities = listOf(
                    PluginCapability.PLUGIN_METADATA.id,
                    PluginCapability.PLUGIN_THEME_TOKENS.id,
                    PluginCapability.PLUGIN_SLOT_CONTRIBUTE.id,
                    PluginCapability.PLUGIN_APPEARANCE_THEME_PACK.id,
                    PluginCapability.PLUGIN_APPEARANCE_FONT_PACK.id,
                    PluginCapability.PLUGIN_APPEARANCE_MOTION_PACK.id,
                    PluginCapability.PLUGIN_MEDIA_AUDIO_PACK.id,
                    PluginCapability.PLUGIN_MEDIA_RINGTONE_CATALOG.id,
                    PluginCapability.PLUGIN_APPEARANCE_WATCH_CATALOG.id
                ),
                document = PluginDocument(
                    schemaVersion = 1,
                    nodes = listOf(
                        PluginNodeDef(
                            nodeId = "cedar_summary",
                            type = PluginNodeType.CARD.id,
                            title = "Cedar & Stone Paper Pack",
                            body = "Includes WCAG AA light & dark palettes, Editorial Serif font preset, 120ms reduced-motion-safe motion curve, and 3 non-alarm chimes.",
                            orderIndex = 0,
                            themeToken = "primary",
                            capabilityRequired = PluginCapability.PLUGIN_METADATA.id,
                            accessibilityLabel = "Cedar and Stone Paper Appearance Pack Summary"
                        )
                    ),
                    appearancePack = PluginAppearancePackBundle(
                        themePack = PluginAppearanceAndMediaEngine.BUILTIN_THEME_PACKS[1],
                        fontPack = PluginAppearanceAndMediaEngine.BUILTIN_FONT_PACKS[1],
                        motionPack = PluginAppearanceAndMediaEngine.BUILTIN_MOTION_PACKS[1],
                        audioPack = PluginAppearanceAndMediaEngine.BUILTIN_AUDIO_PACK,
                        watchCatalog = PluginAppearanceAndMediaEngine.BUILTIN_WATCH_DIAL_CATALOG
                    )
                )
            )
        )
    )

    fun createDefaultDraft(
        draftId: String = "draft_calm",
        pluginId: String = "org.cairn.daily-calm-checkin",
        displayName: String = "Daily Calm Check-in"
    ): EditorDraftDocument {
        return EditorDraftDocument(
            draftId = draftId,
            pluginId = pluginId,
            displayName = displayName,
            description = "An optional short offline check-in stored in plugin-owned data.",
            document = PluginDocument(
                schemaVersion = 1,
                variables = listOf(
                    PluginVariableDef(
                        key = "state",
                        label = "How things feel",
                        type = PluginValueType.ENUM.id,
                        defaultValue = "",
                        required = true,
                        enumOptions = listOf("calm", "mixed", "strained")
                    ),
                    PluginVariableDef(
                        key = "note",
                        label = "Optional note (max 280 characters)",
                        type = PluginValueType.TEXT.id,
                        defaultValue = "",
                        required = false,
                        maxLength = 280
                    )
                ),
                nodes = listOf(
                    PluginNodeDef(
                        nodeId = "card_header",
                        type = PluginNodeType.CARD.id,
                        title = "Daily Calm Check-in",
                        body = "Select calm, mixed, or strained and optionally add a brief offline note. Stored only inside this plugin's private namespace.",
                        orderIndex = 0,
                        themeToken = "primary",
                        capabilityRequired = PluginCapability.PLUGIN_METADATA.id,
                        accessibilityLabel = "Daily Calm Check-in overview card"
                    ),
                    PluginNodeDef(
                        nodeId = "form_checkin",
                        type = PluginNodeType.FORM.id,
                        title = "New Check-in",
                        body = "Saved locally in plugin storage.",
                        orderIndex = 1,
                        themeToken = "surface",
                        actionLabel = "Save Check-in",
                        capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
                        recordCollection = "checkins",
                        fields = listOf(
                            PluginFieldDef(
                                fieldId = "field_state",
                                label = "Current state",
                                targetVariable = "state",
                                valueType = PluginValueType.ENUM.id,
                                required = true,
                                enumOptions = listOf("calm", "mixed", "strained"),
                                accessibilityHint = "Choose calm, mixed, or strained"
                            ),
                            PluginFieldDef(
                                fieldId = "field_note",
                                label = "Optional note",
                                targetVariable = "note",
                                valueType = PluginValueType.TEXT.id,
                                required = false,
                                maxLength = 280,
                                placeholder = "Optional note (up to 280 characters)",
                                accessibilityHint = "Optional short note of up to 280 Unicode characters"
                            )
                        ),
                        accessibilityLabel = "Daily Calm Check-in input form"
                    ),
                    PluginNodeDef(
                        nodeId = "list_recent",
                        type = PluginNodeType.RECORD_LIST.id,
                        title = "Recent Check-ins",
                        body = "Stored only inside org.cairn.daily-calm-checkin.",
                        orderIndex = 2,
                        themeToken = "surfaceVariant",
                        capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
                        recordCollection = "checkins",
                        emptyStateMessage = "No check-ins recorded yet. Choose calm, mixed, or strained above to add one.",
                        accessibilityLabel = "Recent plugin-owned check-ins"
                    ),
                    PluginNodeDef(
                        nodeId = "delete_checkin",
                        type = PluginNodeType.DELETE_RECORD.id,
                        title = "Delete Check-in",
                        body = "Remove one selected plugin check-in record after confirmation.",
                        orderIndex = 3,
                        themeToken = "error",
                        actionLabel = "Delete Record",
                        capabilityRequired = PluginCapability.PLUGIN_STORAGE.id,
                        recordCollection = "checkins",
                        requiresConfirmation = true,
                        confirmationPrompt = "Delete this check-in from plugin storage? This cannot be undone.",
                        accessibilityLabel = "Delete plugin-owned check-in record"
                    )
                ),
                connections = listOf(
                    PluginConnectionDef(
                        edgeId = "edge_header_to_form",
                        fromNodeId = "card_header",
                        fromPort = "out",
                        toNodeId = "form_checkin",
                        toPort = "in",
                        dataType = PluginValueType.TEXT.id
                    )
                )
            )
        )
    }

    fun startSession(draft: EditorDraftDocument = createDefaultDraft()): PluginEditorSession {
        val synced = PluginVisualBuilderEngine.syncAuthoritativeDraftModel(draft)
        val issues = validateDraft(synced)
        return PluginEditorSession(
            draft = synced,
            selectedNodeId = synced.editorMetadata.selectedNodeId
                ?.takeIf { sid -> synced.document.nodes.any { it.nodeId == sid } }
                ?: synced.document.nodes.minByOrNull { it.orderIndex }?.nodeId,
            issues = issues
        )
    }

    fun applyDraftChange(session: PluginEditorSession, nextDraft: EditorDraftDocument): PluginEditorSession {
        val normalized = PluginVisualBuilderEngine.syncAuthoritativeDraftModel(syncRequestedCapabilities(nextDraft))
        if (normalized == session.draft) return session
        val nextUndo = (session.undoStack + session.draft).takeLast(32)
        return session.copy(
            draft = normalized,
            undoStack = nextUndo,
            redoStack = emptyList(),
            issues = validateDraft(normalized)
        )
    }

    fun addNodeFromPalette(session: PluginEditorSession, item: PluginPaletteItem): PluginEditorSession =
        PluginVisualBuilderEngine.insertNodeFromPaletteRelative(session, item).let { res ->
            res.session.copy(lastActionNotice = res.rejectionReason ?: res.noticeMessage)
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

    fun duplicateNode(session: PluginEditorSession, nodeId: String): PluginEditorSession =
        PluginVisualBuilderEngine.duplicateNodeWithUniqueIds(session, nodeId).let { res ->
            res.session.copy(lastActionNotice = res.rejectionReason ?: res.noticeMessage)
        }

    fun deleteNode(session: PluginEditorSession, nodeId: String): PluginEditorSession =
        PluginVisualBuilderEngine.deleteNodeSafely(session, nodeId).let { res ->
            res.session.copy(lastActionNotice = res.rejectionReason ?: res.noticeMessage)
        }

    fun updateNode(session: PluginEditorSession, updated: PluginNodeDef): PluginEditorSession {
        val nextNodes = session.draft.document.nodes.map { if (it.nodeId == updated.nodeId) updated else it }
        return applyDraftChange(session, session.draft.copy(document = session.draft.document.copy(nodes = reindexNodes(nextNodes))))
    }

    fun addVariable(session: PluginEditorSession, variable: PluginVariableDef): PluginEditorSession {
        val existing = session.draft.document.variables.filterNot { it.key == variable.key }
        return applyDraftChange(session, session.draft.copy(document = session.draft.document.copy(variables = existing + variable)))
    }

    fun connectNodes(session: PluginEditorSession, fromNodeId: String, toNodeId: String, dataType: String): PluginEditorSession =
        PluginVisualBuilderEngine.connectNodesValidated(session, fromNodeId, toNodeId, dataType).let { res ->
            res.session.copy(lastActionNotice = res.rejectionReason ?: res.noticeMessage)
        }

    fun disconnectEdge(session: PluginEditorSession, edgeId: String): PluginEditorSession {
        val nextEdges = session.draft.document.connections.filterNot { it.edgeId == edgeId }
        return applyDraftChange(session, session.draft.copy(document = session.draft.document.copy(connections = nextEdges)))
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
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile(),
        fixedEpochMs: Long = 1_765_000_000_000L
    ): PluginSimulationReport {
        val compiled = compileDraftToManifestAndDoc(draft)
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
            hostProfile = hostProfile
        )
        val actionNode = compiled.second.nodes.firstOrNull {
            it.type in setOf(PluginNodeType.FORM.id, PluginNodeType.STATE_WRITE.id, PluginNodeType.VARIABLE_SET.id)
        }
        val exec = if (actionNode != null) {
            val sampleInputs = compiled.second.variables.associate { v ->
                v.key to when (v.type) {
                    PluginValueType.ENUM.id -> v.enumOptions.firstOrNull() ?: "calm"
                    PluginValueType.NUMBER.id -> (v.minNumber ?: 1.0).toString()
                    PluginValueType.BOOLEAN.id -> "true"
                    else -> if (preset == PluginSimulationPreset.BOUNDARY_QUOTA) "a".repeat(320) else "Quiet five-minute pause"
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
                    capabilityName = actionNode.capabilityRequired ?: PluginCapability.PLUGIN_STORAGE.id,
                    correlationId = "sim_${preset.name}",
                    nowEpochMs = fixedEpochMs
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

    fun toggleDraftTargetSlot(session: PluginEditorSession, slotId: String): PluginEditorSession {
        if (PluginSlotId.fromId(slotId) == null) return session
        val current = session.draft.targetSlots.toMutableSet()
        if (slotId in current) {
            if (current.size <= 1) {
                return session.copy(lastActionNotice = "At least one target slot must stay selected.")
            }
            current.remove(slotId)
        } else {
            current.add(slotId)
        }
        val nextSlots = current.toList()
        val hasTier3 = nextSlots.any { PluginSlotId.fromId(it)?.isTier3Contribution == true }
        val nextDraft = session.draft.copy(
            targetSlots = nextSlots,
            tier = maxOf(session.draft.tier, if (hasTier3) 3 else 1)
        )
        return applyDraftChange(session, nextDraft).copy(
            lastActionNotice = "Updated target slots: ${nextSlots.joinToString()}"
        )
    }

    fun compileDraftToManifestAndDoc(draft: EditorDraftDocument): Pair<PluginManifest, PluginDocument> {
        val synced = syncRequestedCapabilities(draft)
        val cleanId = synced.pluginId.trim()
        val tier3Caps = setOf(
            PluginCapability.PLUGIN_SLOT_CONTRIBUTE.id,
            PluginCapability.PLUGIN_PROJECTION_TODAY_SUMMARY.id,
            PluginCapability.PLUGIN_PROJECTION_TIME_BLOCK_SUMMARY.id,
            PluginCapability.PLUGIN_COMMAND_QUEUE_SUGGESTION.id,
            PluginCapability.PLUGIN_COMMAND_OPEN_HOST_ROUTE.id
        )
        val tier4Caps = setOf(
            PluginCapability.PLUGIN_APPEARANCE_THEME_PACK.id,
            PluginCapability.PLUGIN_APPEARANCE_FONT_PACK.id,
            PluginCapability.PLUGIN_APPEARANCE_MOTION_PACK.id,
            PluginCapability.PLUGIN_MEDIA_AUDIO_PACK.id,
            PluginCapability.PLUGIN_MEDIA_RINGTONE_CATALOG.id,
            PluginCapability.PLUGIN_APPEARANCE_WATCH_CATALOG.id
        )
        val hasTier4 = (synced.document.appearancePack != null) ||
            synced.requestedCapabilities.any { it in tier4Caps } ||
            synced.tier >= 4
        val hasTier3 = synced.targetSlots.any { PluginSlotId.fromId(it)?.isTier3Contribution == true } ||
            synced.requestedCapabilities.any { it in tier3Caps } ||
            synced.tier == 3
        val effectiveTier = when {
            hasTier4 -> 4
            hasTier3 -> 3
            synced.tier >= 2 || synced.document.routes.size > 1 -> 2
            else -> 1
        }
        val baseDoc = if (effectiveTier >= 2 && synced.document.routes.isEmpty() && synced.routes.isNotEmpty()) {
            synced.document.copy(
                routes = synced.routes.map { r ->
                    val screenTitle = synced.screens.firstOrNull { it.screenId == r.screenId }?.title
                        ?: r.routeId.replaceFirstChar { it.uppercase() }
                    PluginScreenRouteDef(routeId = r.routeId, title = screenTitle)
                }
            )
        } else {
            synced.document
        }
        val compiledDoc = baseDoc.copy(
            nodes = baseDoc.nodes.map { n ->
                n.copy(accessibilityLabel = n.accessibilityLabel.trim().ifBlank { n.title.trim().ifBlank { n.nodeId } })
            }
        )
        val storageQuota = if (effectiveTier >= 2) 2_097_152 else 65_536
        val manifest = PluginManifest(
            schemaVersion = 1,
            pluginApiVersion = 1,
            pluginId = cleanId,
            version = synced.version.trim().ifBlank { "1.0.0" },
            versionCode = 1,
            tier = effectiveTier,
            displayName = synced.displayName.trim(),
            description = synced.description.trim(),
            author = "Cairn Visual Studio",
            license = "MIT",
            provenance = "local_unsigned_dev",
            signatureStatus = "UNSIGNED_DEVELOPMENT_HUMAN_REVIEW_REQUIRED",
            minHostVersionCode = 36,
            maxHostVersionCode = 999,
            targetSlots = synced.targetSlots,
            requestedCapabilities = synced.requestedCapabilities,
            networkAllowed = false,
            alarmsAllowed = false,
            notificationsAllowed = false,
            backgroundWorkAllowed = false,
            storage = PluginStorageSpec(namespace = cleanId, schemaVersion = 1, quotaBytes = storageQuota, retention = "user-controlled")
        )
        return manifest to compiledDoc
    }

    private fun syncRequestedCapabilities(draft: EditorDraftDocument): EditorDraftDocument {
        val derived = linkedSetOf<String>()
        val validSlots = draft.targetSlots.filter { PluginSlotId.fromId(it) != null }.distinct()
        val effectiveSlots = validSlots.ifEmpty { listOf(PluginSlotId.APPROVED_PLUGIN_DETAIL.id) }
        if (effectiveSlots.any { PluginSlotId.fromId(it)?.isTier3Contribution == true }) {
            derived += PluginCapability.PLUGIN_SLOT_CONTRIBUTE.id
        }
        draft.document.nodes.forEach { n ->
            val joined = "${n.title} ${n.body} ${n.hostCommand?.label.orEmpty()} ${n.hostCommand?.title.orEmpty()} ${n.hostCommand?.summary.orEmpty()}"
            if (joined.contains("{{host.today.")) {
                derived += PluginCapability.PLUGIN_PROJECTION_TODAY_SUMMARY.id
            }
            if (joined.contains("{{host.timeblock.")) {
                derived += PluginCapability.PLUGIN_PROJECTION_TIME_BLOCK_SUMMARY.id
            }
            n.hostCommand?.let { cmd ->
                if (cmd.commandType == "queue_suggestion") {
                    derived += PluginCapability.PLUGIN_COMMAND_QUEUE_SUGGESTION.id
                } else if (cmd.commandType == "open_host_route") {
                    derived += PluginCapability.PLUGIN_COMMAND_OPEN_HOST_ROUTE.id
                }
            }
            n.capabilityRequired?.takeIf { it.isNotBlank() && it in CapabilityRegistry.allowedIds }?.let { derived += it }
            if (n.themeToken != "surface") derived += PluginCapability.PLUGIN_THEME_TOKENS.id
            if (n.type in setOf(
                    PluginNodeType.FORM.id,
                    PluginNodeType.RECORD_LIST.id,
                    PluginNodeType.STATE_WRITE.id,
                    PluginNodeType.DELETE_RECORD.id,
                    PluginNodeType.SEARCH_BAR.id,
                    PluginNodeType.WIKILINK_INDEX.id
                )
            ) {
                derived += PluginCapability.PLUGIN_STORAGE.id
            }
            if (n.type in setOf(
                    PluginNodeType.FORM.id,
                    PluginNodeType.VARIABLE_SET.id,
                    PluginNodeType.CONFIRMATION.id,
                    PluginNodeType.NAVIGATE_ROUTE.id,
                    PluginNodeType.TIMER_COUNTDOWN.id,
                    PluginNodeType.DISTILL_NOTE.id
                )
            ) {
                derived += PluginCapability.PLUGIN_LOCAL_COMPUTATION.id
            }
        }
        draft.document.appearancePack?.let { pack ->
            if (pack.themePack != null) derived += PluginCapability.PLUGIN_APPEARANCE_THEME_PACK.id
            if (pack.fontPack != null) derived += PluginCapability.PLUGIN_APPEARANCE_FONT_PACK.id
            if (pack.motionPack != null) derived += PluginCapability.PLUGIN_APPEARANCE_MOTION_PACK.id
            if (pack.audioPack != null) derived += PluginCapability.PLUGIN_MEDIA_AUDIO_PACK.id
            if (!pack.watchCatalog.isNullOrEmpty()) derived += PluginCapability.PLUGIN_APPEARANCE_WATCH_CATALOG.id
        }
        val filtered = (draft.requestedCapabilities + draft.manifestExtraCapabilities + derived)
            .filter { it in CapabilityRegistry.allowedIds }
            .distinct()
        return draft.copy(
            targetSlots = effectiveSlots,
            requestedCapabilities = filtered
        )
    }

    private fun reindexNodes(nodes: List<PluginNodeDef>): List<PluginNodeDef> =
        nodes.mapIndexed { i, n -> n.copy(orderIndex = i) }
}

/**
 * Generates the authoritative machine-readable context pack & docs directly from native Kotlin source definitions.
 */
object PluginContextPackGenerator {

    fun generateFilesMap(profile: HostCompatibilityProfile = HostCompatibilityProfile()): Map<String, String> {
        val j = PluginPlatformJson.json
        val hostProfileJson = j.encodeToString(HostCompatibilityProfile.serializer(), profile)

        val contextManifestJson = j.encodeToString(
            JsonObject.serializer(),
            buildJsonObject {
                put("productId", profile.productId)
                put("namespace", profile.namespace)
                put("hostVersionName", profile.hostVersionName)
                put("hostVersionCode", profile.hostVersionCode)
                put("sourceRevision", profile.sourceRevision)
                put("pluginApiVersion", profile.pluginApiVersion)
                put("pluginApiSemverRange", profile.pluginApiSemverRange)
                put("packageFormatVersion", profile.packageFormatVersion)
                put("verificationState", profile.verificationState)
                put("sourceOfTruth", "native/app/src/main/java/com/selfcarehero/nativeapp/plugins/PluginSchemaAndProfile.kt")
                put("generatedFiles", buildJsonArray {
                    listOf(
                        "CONTEXT_MANIFEST.json",
                        "HOST_COMPATIBILITY_PROFILE.json",
                        "PLUGIN_API_SCHEMA.json",
                        "GRAPH_NODE_CATALOG.json",
                        "CAPABILITY_CATALOG.json",
                        "UI_SLOT_CATALOG.json",
                        "THEME_TOKEN_CATALOG.json",
                        "ACCESSIBILITY_RULES.md",
                        "STORAGE_CONTRACT.md",
                        "PACKAGE_FORMAT.md",
                        "VALIDATION_RULES.md",
                        "TEST_FIXTURE_FORMAT.md",
                        "PROTECTED_BOUNDARIES.md",
                        "KNOWN_LIMITATIONS.md",
                        "CHANGELOG.md"
                    ).forEach { add(JsonPrimitive(it)) }
                })
            }
        )

        val apiSchemaJson = j.encodeToString(
            JsonObject.serializer(),
            buildJsonObject {
                put("packageFormatVersion", profile.packageFormatVersion)
                put("pluginApiVersion", profile.pluginApiVersion)
                put("manifestFields", buildJsonArray {
                    profile.acceptedManifestFields.forEach { add(JsonPrimitive(it)) }
                })
                put("supportedValueTypes", buildJsonArray {
                    profile.supportedValueTypes.forEach { add(JsonPrimitive(it)) }
                })
                put("quotas", j.encodeToJsonElement(PluginQuotas.serializer(), profile.quotas))
            }
        )

        val nodeCatalogJson = j.encodeToString(
            JsonObject.serializer(),
            buildJsonObject {
                put("nodes", buildJsonArray {
                    PluginNodeType.entries.forEach { nt ->
                        add(buildJsonObject {
                            put("id", nt.id)
                            put("label", nt.label)
                            put("defaultCapability", nt.requiredCapabilityDefault ?: "")
                        })
                    }
                })
            }
        )

        val capCatalogJson = j.encodeToString(
            JsonObject.serializer(),
            buildJsonObject {
                put("allowOnly", buildJsonArray {
                    CapabilityRegistry.allowedCapabilities.forEach { cap ->
                        add(buildJsonObject {
                            put("id", cap.id)
                            put("title", cap.title)
                            put("description", cap.description)
                            put("tier", cap.tier)
                        })
                    }
                })
                put("explicitlyDenied", buildJsonArray {
                    CapabilityRegistry.explicitlyDeniedCapabilities.forEach { add(JsonPrimitive(it)) }
                })
            }
        )

        val slotCatalogJson = j.encodeToString(
            JsonObject.serializer(),
            buildJsonObject {
                put("slots", buildJsonArray {
                    PluginSlotId.entries.forEach { slot ->
                        add(buildJsonObject {
                            put("id", slot.id)
                            put("label", slot.label)
                            put("description", slot.description)
                        })
                    }
                })
            }
        )

        val themeCatalogJson = j.encodeToString(
            JsonObject.serializer(),
            buildJsonObject {
                put("tokens", buildJsonArray {
                    PluginThemeTokenRegistry.tokenDescriptions.forEach { (id, desc) ->
                        add(buildJsonObject {
                            put("id", id)
                            put("binding", desc)
                        })
                    }
                })
            }
        )

        val accessibilityMd = buildString {
            appendLine("# Accessibility Rules (Cairn Native Host)")
            appendLine()
            profile.accessibilityRequirements.forEach { appendLine("- $it") }
            appendLine("- Required visual states: loading, empty, validation error, offline, storage quota reached, disabled, and quarantined.")
            appendLine("- Non-diagnostic copy rule: reflective/self-care tools never present clinical diagnosis, medical claims, or false telemetry.")
        }

        val validationMd = buildString {
            appendLine("# Validation Rules (Authoritative Native Validator)")
            appendLine()
            appendLine("- **Plugin ID Syntax**: Canonical `^[a-z][a-z0-9]*(\\.[a-z0-9]+(-[a-z0-9]+)*)+\$` with NFC Unicode normalization and control/whitespace/format char rejection.")
            appendLine("- **JSON Strictness**: `ignoreUnknownKeys = false`, `isLenient = false`, strict UTF-8 decoding, duplicate JSON keys rejected (`DUPLICATE_JSON_KEY`) across all `.json` package files.")
            appendLine("- **Archive & Folder Safety (`PluginArchiveValidator`)**: Rejects `..`, leading `/`, `\\`, NUL, `:`, hidden dotfiles (`.`), non-NFC Unicode paths, symlinks (`SYMLINK_PROHIBITED`), special files (`SPECIAL_FILE_PROHIBITED` via ZIP central directory `S_IFIFO`/`S_IFCHR`/`S_IFBLK`/`S_IFSOCK` and `LinkOption.NOFOLLOW_LINKS`), duplicate/case-colliding paths, zip bombs (compression ratio > `${profile.quotas.maxZipCompressionRatio}`), Tier-1 > `${profile.quotas.maxPackageBytes}` B / `${profile.quotas.maxFileCount}` files, Tier-2 > `${profile.quotas.maxTier2PackageBytes}` B / `${profile.quotas.maxTier2FileCount}` files, assets > `${profile.quotas.maxAssetBytes}` bytes, forbidden extensions (`${ProtectedBoundaryRegistry.forbiddenExtensions.joinToString(", ")}`), ELF/DEX/PK headers, network URLs, and unsafe SVG tags/handlers.")
            appendLine("- **Manifest & Capability Broker**: Only `${profile.availableCapabilities.joinToString(", ")}` are permitted. `tier` must be in `${profile.supportedTiers}`. `networkAllowed`, `alarmsAllowed`, `notificationsAllowed`, `backgroundWorkAllowed`, `hostDataRead`, `hostDataWrite`, `hostSelectors`, and `hostCommands` must all be disabled/empty.")
            appendLine("- **Graph Bounds**: Tier-1 max `${profile.quotas.maxNodeCount}` nodes, `${profile.quotas.maxEdgeCount}` edges, `${profile.quotas.maxVariableCount}` variables; Tier-2 max `${profile.quotas.maxTier2NodeCount}` nodes, `${profile.quotas.maxTier2EdgeCount}` edges, `${profile.quotas.maxTier2VariableCount}` variables. DAG depth <= `${profile.quotas.maxGraphDepth}`, zero cycles (`GRAPH_CYCLE_PROHIBITED`), zero self-loops (`SELF_LOOP`), `allowRecursion = false`, min touch target >= 48dp, bounded countdown timer (1..30 min), strict port & field type matching.")
            appendLine("- **Checksums**: Supports both Native v1 `SHA256SUMS.json` and S2 `checksums.sha256`; every package entry except the integrity file must match its 64-char SHA-256 hex digest.")
        }

        val storageMd = buildString {
            appendLine("# Storage Contract")
            appendLine()
            appendLine("- Root directory: `context.filesDir/cairn_plugins_v1/` (`packages/`, `state/`, `snapshots/`, `retained/`, `drafts/`, `registry.json`).")
            appendLine("- Per-plugin state file: `state/<pluginId>__<installationId>.json`.")
            appendLine("- Tier-1 quota ceiling: `${profile.quotas.maxInstanceStateBytes}` bytes, max `${profile.quotas.maxRecordsPerCollection}` records per collection.")
            appendLine("- Tier-2 quota ceiling: `${profile.quotas.maxTier2InstanceStateBytes}` bytes, max `${profile.quotas.maxTier2RecordsPerCollection}` records per collection (`[D-004]` payload char cap `${profile.quotas.maxTier2PayloadStringChars}`).")
            appendLine("- Uninstall & orphan policy: `PRESERVE_DATA` keeps state JSON in orphaned state with `Export JSON`, validated `Re-link Plugin` (exact ID, compatible schemaVersion, forward migration, zero broadened capabilities, explicit confirmation), and confirmed `Delete Plugin Data`. `DELETE_DATA` wipes state and rollback snapshots cleanly.")
            appendLine("- Export/import security: Strict JSON schema parsing (`ignoreUnknownKeys = false`), duplicate-key rejection, sanitized control/formula handling, quota validation, and staged user-confirmed transactional restore.")
            appendLine("- Host boundaries: Plugins NEVER touch `AppDatabase` (host Room DB), `StateVaultEntity` (`STORAGE_VERSION=25`), DataStore, or Direct Boot CE/DE storage.")
        }

        val packageFormatMd = buildString {
            appendLine("# Package Format v1 (Dual Normalized Support)")
            appendLine()
            appendLine("- Archive extension: `.bloomplugin` (standard deterministic ZIP) or unpacked folder containing identical paths; both normalize to `PluginPackageBundle`.")
            appendLine("- Supported layouts:")
            appendLine("  1. **S2 Declarative Package Layout**: `manifest.json` (`formatVersion: 1`), `graph/{screens,workflows,selectors,commands}.json`, `SIGNATURE_STATUS.txt`, `checksums.sha256`, plus optional/validated `assets/*.svg`, `migrations/README.md`, `docs/*.md`, `tests/*.json`.")
            appendLine("  2. **Native v1 Builder Layout**: `manifest.json` (`schemaVersion: 1`, `tier: 1|2`), `document.json`, `SHA256SUMS.json`, plus optional/validated `assets/*.svg` and `docs/*.md`.")
        }

        val testFixtureMd = buildString {
            appendLine("# Test Fixture Format (v1 Contract)")
            appendLine()
            appendLine("- Status: `PluginTestRunner` implemented for offline deterministic S2 & Tier-2 fixture execution (`tests/valid-submit.json`, `tests/invalid-submit.json`, `tests/offline-reopen.json`, `tests/expected-results.json`); JVM/Gradle execution remains `NOT_RUN` in container without JDK 17 + SDK 36.")
            appendLine("- Required fixture files for target package conformance: `tests/valid-submit.json`, `tests/invalid-submit.json`, `tests/offline-reopen.json`, `tests/expected-results.json`.")
            appendLine("- Simulation presets currently runnable in `PluginVisualEditorEngine.simulate(...)`: `EMPTY_OFFLINE`, `SAVED_RECORD`, `MISSING_PERMISSIONS`, `BOUNDARY_QUOTA`.")
            appendLine("- Determinism rule: tests supply explicit epoch timestamps and correlation IDs; ambient wall-clock randomness is forbidden.")
        }

        val protectedMd = buildString {
            appendLine("# Protected Host Boundaries")
            appendLine()
            profile.protectedBoundaries.forEach { appendLine("- $it") }
        }

        val limitationsMd = buildString {
            appendLine("# Known Limitations (Phase 7 Tier-4 Appearance & Media On Disk)")
            appendLine()
            profile.unsupportedFeatures.forEach { appendLine("- $it") }
            appendLine("- `plugin.localAiAssist` status: `${profile.localAiAssistStatus}`.")
            appendLine("- Rule-based note distillation uses 9 deterministic local steps (ZERO AI/LLM calls) and displays an explicit banner stating no AI is used.")
            appendLine("- Third-party package cryptographic signature verification is not yet enabled; packages and AI drafts carry explicit local/unsigned warnings pending signing infrastructure.")
        }

        val changelogMd = buildString {
            appendLine("# Plugin Platform Changelog")
            appendLine()
            appendLine("## v1.9.0-phase7-tier4-appearance-media (Phase 7 — Host v3.5.0 / versionCode 36)")
            appendLine("- Added Tier-4 Declarative Appearance & Media Extensions (`PluginAppearanceAndMediaEngine`): WCAG AA contrast auditor with automatic Ink & Ember rollback (`APPEARANCE_PACK_INVALID`), allowlisted local Font Packs + `0.9x..2.0x` scale, bounded `<=350ms` & reduced-motion animation engine, offline non-alarm procedural chimes, guarded Ringtone Catalog API, and preview-only Watch/Dial catalog.")
            appendLine()
            appendLine("## v1.8.0-phase6-tier3-host-contributions (Phase 6 — Host v3.5.0 / versionCode 36)")
            appendLine("- Added Tier-3 Safe Host Contributions (`PluginHostContributionsEngine`): 8 opt-in host UI slots (`home.card`, `quick.action`, `growth.hub`, `systems.specialist_hub`, `insights.tool`, `time_block.companion`, `settings.section`, `search.provider`), redacted `TodaySummaryProjection` & `TimeBlockSummaryProjection`, local Federated Search, and user-confirmed 3/60s rate-limited `HostCommandBroker`.")
            appendLine()
            appendLine("## v1.7.0-phase4-tier2-big-hubs (Phase 4a-4d — Host v3.5.0 / versionCode 36)")
            appendLine("- Added Tier-2 Multi-Screen Local-Domain runtime (`PluginTier2DomainEngine`): isolated `routeId`/`routeStack` navigation inside `approved.plugin.detail`, Tier-2 isolated storage quotas (2 MiB state / 5,000 records per collection), offline filtered search (`SEARCH_BAR`), deterministic `[[WikiLink]]` backlink indexing & dangling note creation (`WIKILINK_INDEX`), bounded 1-30 min in-memory countdown (`TIMER_COUNTDOWN`), and 9-step deterministic non-AI `DISTILL_NOTE`.")
            appendLine("- Added 3 bundled Tier-2 reference hubs (`org.cairn.psycho-cybernetics`, `org.cairn.second-brain`, `org.cairn.journal-hub`), Tier-2 Visual Builder templates & palette blocks, while keeping `plugin.localAiAssist = UNAVAILABLE_NEEDS_DECISION` and Phases 5-6 deferred.")
            appendLine()
            appendLine("## v1.6.0-phase3c-visual-builder-v1 (Phase 3c — Host v3.5.0 / versionCode 36)")
            appendLine("- Upgraded Visual Builder v1 (`PluginVisualBuilderContracts` + `PluginVisualEditorScreen`) with Section Container nesting (`container`), pre-commit drag/drop & connection validation, live compatibility checklist, schema-driven property forms, `.bloomdraft.json` bidirectional load/export, SavedStateHandle/disk process-death recovery, and 10-gate pre-export verification.")
            appendLine()
            appendLine("## v1.5.0-phase3b-import-ai-draft (Phase 3b — Host v3.5.0 / versionCode 36)")
            appendLine("- Added S9.6 `Import AI Draft` (`PluginDraftImporter` + `ImportAiDraftDialog`) accepting `.bloomdraft.json` files or pasted JSON, enforcing text-files-only & S2/v1 validation, flagging older export `contextVersion` stamps, computing SHA-256 checksums only after validation, marking packages local/unsigned, displaying pre-stage capability & data summaries, and providing `Copy errors` on rejection.")
            appendLine()
            appendLine("## v1.4.0-phase3a-export-context (Phase 3a — Host v3.5.0 / versionCode 36)")
            appendLine("- Added offline S9 `Export Context` generator (`PluginExportContextGenerator`) producing `cairn-ai-context_v<appVersion>_<YYYY-MM-DD>.md` with live registry specs, availability table, validation catalog, working Tier-1 example, S9.5 AI workflow, and redaction self-check.")
            appendLine("- Added `Export Context` button & preview/CreateDocument flow in `PluginsManagerScreen` and `PluginVisualEditorScreen`.")
            appendLine()
            appendLine("## v1.3.0-phase2-engine (Phase 2c-2f — Host v3.5.0 / versionCode 36)")
            appendLine("- Added S4 orphaned-data scanner, orphan JSON export, validated capability/schema Re-link gate, confirmed orphan deletion, and staged strict import preview (`PluginDataTransferManager`).")
            appendLine("- Added S12 `PluginSlotRenderer` shared screen state machine (`UNINITIALIZED`, `LOADING`, `READY`, `EMPTY`, `VALIDATION_ERROR`, `STORAGE_QUOTA_REACHED`, `DISABLED`, `QUARANTINED`, `REMOVED`), S3 text/formula sanitization, and cooperative interpreter cancellation.")
            appendLine("- Added S5 `PluginLifecycleManager` enforcing lifecycle transitions (including `DISCOVERED`/`REMOVED`), transactional activation with pre-enable install smoke test, forward-safe migration / downgrade `BLOCKED` retention, full package+storage rollback snapshots, and repeated-failure quarantine.")
            appendLine("- Added S10 `PluginTestRunner` executing `tests/*.json` conformance fixtures against the native interpreter and isolated store.")
            appendLine()
            appendLine("## v1.2.0-s2-validator (Phase 2b — Host v3.5.0 / versionCode 36)")
            appendLine("- Added explicit `PluginArchiveValidator` and `PluginPackageImporter` with ZIP central-directory & filesystem special-file (`FIFO`/`CHR`/`BLK`/`SOCK`) rejection, compression-ratio bomb checks, NFC Unicode ID/path validation, and per-asset byte limits.")
            appendLine("- Added strict S2 package layout validation & normalization (`graph/{screens,workflows,selectors,commands}.json`, `checksums.sha256`, `SIGNATURE_STATUS.txt`, >=48dp touch checks, `allowRecursion = false`) alongside Native v1 packages.")
            appendLine()
            appendLine("## v1.1.0-contract (Phase 2a — Host v3.5.0 / versionCode 36)")
            appendLine("- Aligned `HostCompatibilityProfile` with S1 contract fields, Tier 1 active vs Tiers 2-4 deferred boundaries, and `unsupportedFeatures` list.")
            appendLine("- Tightened canonical `pluginId` regex per S2 (`^[a-z][a-z0-9]*(\\.[a-z0-9]+(-[a-z0-9]+)*)+\$`) and updated default `maxNodeCount` to 100 / `maxEdgeCount` to 128.")
            appendLine("- Expanded S1 published context artifacts to 15 files (added `ACCESSIBILITY_RULES.md` and `TEST_FIXTURE_FORMAT.md`).")
            appendLine()
            appendLine("## v1.0.0 (Host v3.5.0 / versionCode 36)")
            appendLine("- Enforced strict 4-capability allowlist and deny-by-default `PluginCapabilityBroker`.")
            appendLine("- Added ZIP central-directory & filesystem symlink rejection, JSON duplicate-key scanner, and DAG depth limit enforcement.")
            appendLine("- Added structured plugin-owned `PluginRecordItem` storage with deterministic idempotency and confirmed isolated deletion.")
            appendLine("- Consolidated native plugin rendering into single host-owned slot `approved.plugin.detail`.")
        }

        return linkedMapOf(
            "CONTEXT_MANIFEST.json" to contextManifestJson,
            "HOST_COMPATIBILITY_PROFILE.json" to hostProfileJson,
            "PLUGIN_API_SCHEMA.json" to apiSchemaJson,
            "GRAPH_NODE_CATALOG.json" to nodeCatalogJson,
            "CAPABILITY_CATALOG.json" to capCatalogJson,
            "UI_SLOT_CATALOG.json" to slotCatalogJson,
            "THEME_TOKEN_CATALOG.json" to themeCatalogJson,
            "ACCESSIBILITY_RULES.md" to accessibilityMd,
            "STORAGE_CONTRACT.md" to storageMd,
            "PACKAGE_FORMAT.md" to packageFormatMd,
            "VALIDATION_RULES.md" to validationMd,
            "TEST_FIXTURE_FORMAT.md" to testFixtureMd,
            "PROTECTED_BOUNDARIES.md" to protectedMd,
            "KNOWN_LIMITATIONS.md" to limitationsMd,
            "CHANGELOG.md" to changelogMd
        )
    }

    fun buildDailyCalmCheckinPackageEntries(): Map<String, ByteArray> {
        val draft = PluginVisualEditorEngine.createDefaultDraft(
            draftId = "sample_daily_calm_checkin",
            pluginId = "org.cairn.daily-calm-checkin",
            displayName = "Daily Calm Check-in"
        )
        val (baseManifest, document) = PluginVisualEditorEngine.compileDraftToManifestAndDoc(draft)
        val manifest = baseManifest.copy(
            author = "Cairn Contributors",
            assets = listOf("assets/icon.svg")
        )
        val iconSvg = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64" width="64" height="64" role="img" aria-label="Daily Calm Check-in icon">
              <rect x="8" y="42" width="48" height="14" rx="7" fill="#3D7D62"/>
              <rect x="14" y="26" width="36" height="13" rx="6.5" fill="#5D9A80"/>
              <rect x="22" y="10" width="20" height="13" rx="6.5" fill="#E86A24"/>
            </svg>
        """.trimIndent() + "\n"
        val readmeMd = buildString {
            appendLine("# Daily Calm Check-in (v1.0.0)")
            appendLine()
            appendLine("- **Plugin ID**: `org.cairn.daily-calm-checkin`")
            appendLine("- **UI Slot**: `approved.plugin.detail`")
            appendLine("- **Capabilities**: `plugin.metadata`, `plugin.storage`, `plugin.themeTokens`, `plugin.localComputation`")
            appendLine("- **Offline & Private**: Stores `calm`, `mixed`, or `strained` state plus optional <=280 Unicode character note strictly inside `cairn_plugins_v1/state/`.")
            appendLine("- **Protected Boundaries**: Never creates alarms, notifications, network requests, or host Room/Vault writes.")
        }

        val manifestBytes = PluginPlatformJson.json.encodeToString(PluginManifest.serializer(), manifest).toByteArray(Charsets.UTF_8)
        val docBytes = PluginPlatformJson.json.encodeToString(PluginDocument.serializer(), document).toByteArray(Charsets.UTF_8)
        val iconBytes = iconSvg.toByteArray(Charsets.UTF_8)
        val readmeBytes = readmeMd.toByteArray(Charsets.UTF_8)

        val rawMap = linkedMapOf(
            "manifest.json" to manifestBytes,
            "document.json" to docBytes,
            "assets/icon.svg" to iconBytes,
            "docs/README.md" to readmeBytes
        )
        val sumsObj = buildJsonObject {
            rawMap.toSortedMap().forEach { (rel, bytes) ->
                put(rel, PluginCryptoAndPath.sha256Hex(bytes))
            }
        }
        val sumsBytes = PluginPlatformJson.json.encodeToString(JsonObject.serializer(), sumsObj).toByteArray(Charsets.UTF_8)
        return rawMap + ("SHA256SUMS.json" to sumsBytes)
    }

    fun exportAllArtifactsToWorkspace(contextPackDir: File, assetZipFile: File) {
        contextPackDir.mkdirs()
        generateFilesMap().forEach { (name, content) ->
            File(contextPackDir, name).writeText(content, Charsets.UTF_8)
        }
        val pkgDir = File(contextPackDir, "DAILY_CALM_CHECKIN_PACKAGE")
        pkgDir.deleteRecursively()
        pkgDir.mkdirs()
        val entries = buildDailyCalmCheckinPackageEntries()
        entries.forEach { (rel, bytes) ->
            val outFile = File(pkgDir, rel)
            outFile.parentFile?.mkdirs()
            outFile.writeBytes(bytes)
        }
        assetZipFile.parentFile?.mkdirs()
        assetZipFile.writeBytes(PluginImporter.writeDeterministicZip(entries))
    }
}

