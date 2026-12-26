package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Clock
import java.time.Instant
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

@Serializable
data class ExportInventorySummary(
    val tasksCount: Int = 0,
    val goalsCount: Int = 0,
    val habitsCount: Int = 0,
    val timeBlocksCount: Int = 0,
    val alarmsCount: Int = 0,
    val workoutsCount: Int = 0,
    val readingSessionsCount: Int = 0,
    val journalEntriesCount: Int = 0,
    val reviewsCount: Int = 0,
    val learnedItemsCount: Int = 0,
    val horizonPlansCount: Int = 0,
    val explorationsCount: Int = 0,
    val compoundingCount: Int = 0,
    val systemsCount: Int = 0,
    val becomingPathwaysCount: Int = 0,
    val fieldbookGuidesCount: Int = 0,
    val coursesCount: Int = 0,
    val lifeAtlasItemsCount: Int = 0,
    val level: Int = 1,
    val xp: Int = 0,
    val coins: Int = 0,
    val estimatedSizeBytes: Long = 0L
)

@Serializable
data class ExportPayload(
    val version: Int = 2,
    val schemaVersion: Int = BackupEngine.STORAGE_VERSION,
    val appVariant: String = "native",
    val exportTimestamp: Long = 0L,
    val exportDate: String = "",
    val checksum: String = "",
    val inventory: ExportInventorySummary = ExportInventorySummary(),
    val state: AppState
)

data class InventoryDiffItem(
    val key: String,
    val label: String,
    val current: Int,
    val incoming: Int
)

data class BackupValidationResult(
    val valid: Boolean,
    val error: String? = null,
    val sourceFormat: String = "unknown", // 'export_payload_v2' | 'storage_backup' | 'raw_state'
    val checksumVerified: Boolean? = null, // true=verified, false=mismatch/stripped, null=not present
    val integritySource: String = "none", // 'checksum_v2' | 'checksum_legacy' | 'aead_gcm' | 'unverified' | 'failed' | 'none'
    val payload: ExportPayload? = null,
    val parsedState: AppState? = null,
    val incomingInventory: ExportInventorySummary? = null,
    val inventoryDiff: List<InventoryDiffItem> = emptyList()
)

data class PinLockoutState(
    val failedAttempts: Int = 0,
    val lockedUntilEpochMs: Long = 0L
)

/**
 * Exponential cooldown rate limiter for failed PIN attempts (OWASP MASVS Auth):
 * 4 free attempts -> 5th fail locks 30s -> 6th 60s -> 7th 120s -> 8th+ 300s (5 minutes).
 */
object PinAttemptLimiter {
    const val FREE_ATTEMPTS_BEFORE_LOCKOUT = 4
    private const val BASE_LOCKOUT_MS = 30_000L
    const val MAX_LOCKOUT_MS = 300_000L

    fun remainingCooldownMs(state: PinLockoutState, nowMs: Long = System.currentTimeMillis()): Long {
        if (state.lockedUntilEpochMs <= nowMs) return 0L
        return min(MAX_LOCKOUT_MS, max(0L, state.lockedUntilEpochMs - nowMs))
    }

    fun remainingCooldownSeconds(state: PinLockoutState, nowMs: Long = System.currentTimeMillis()): Int {
        val rem = remainingCooldownMs(state, nowMs)
        return if (rem <= 0L) 0 else ((rem + 999L) / 1000L).toInt()
    }

    fun isLockedOut(state: PinLockoutState, nowMs: Long = System.currentTimeMillis()): Boolean {
        return remainingCooldownMs(state, nowMs) > 0L
    }

    fun recordFailure(state: PinLockoutState, nowMs: Long = System.currentTimeMillis()): PinLockoutState {
        val nextCount = state.failedAttempts + 1
        if (nextCount <= FREE_ATTEMPTS_BEFORE_LOCKOUT) {
            return state.copy(failedAttempts = nextCount, lockedUntilEpochMs = 0L)
        }
        val exponent = (nextCount - FREE_ATTEMPTS_BEFORE_LOCKOUT - 1).coerceIn(0, 4)
        val cooldownMs = if (exponent >= 3) MAX_LOCKOUT_MS else min(MAX_LOCKOUT_MS, BASE_LOCKOUT_MS shl exponent)
        return PinLockoutState(
            failedAttempts = nextCount,
            lockedUntilEpochMs = nowMs + cooldownMs
        )
    }

    fun recordSuccess(): PinLockoutState = PinLockoutState(failedAttempts = 0, lockedUntilEpochMs = 0L)
}

object PinSecurity {
    private const val LEGACY_SALT = "bloomquest_salt_v1"
    private const val FORMAT_V2_PREFIX = "v2"
    const val PBKDF2_PIN_ITERATIONS = 210_000
    private const val SALT_BYTES = 16
    private const val HASH_BITS = 256

    fun hashPin(pin: String): String {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        return hashPinWithSalt(pin, salt, PBKDF2_PIN_ITERATIONS)
    }

    fun hashPinWithSalt(
        pin: String,
        salt: ByteArray,
        iterations: Int = PBKDF2_PIN_ITERATIONS
    ): String {
        require(salt.size >= 8) { "Salt must be at least 8 bytes" }
        require(iterations in 1_000..2_000_000) { "PBKDF2 iterations out of allowed range" }
        val chars = pin.toCharArray()
        val spec = PBEKeySpec(chars, salt, iterations, HASH_BITS)
        return try {
            val derived = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            "$FORMAT_V2_PREFIX$$iterations$${bytesToHex(salt)}$${bytesToHex(derived)}"
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }

    fun isLegacyHash(storedHash: String): Boolean {
        return storedHash.isNotBlank() && !storedHash.startsWith("$FORMAT_V2_PREFIX$")
    }

    fun isValidStoredHashFormat(storedHash: String): Boolean {
        if (storedHash.isBlank()) return false
        if (storedHash.startsWith("$FORMAT_V2_PREFIX$")) {
            val parts = storedHash.split('$')
            if (parts.size != 4) return false
            val iterations = parts[1].toIntOrNull() ?: return false
            if (iterations !in 1_000..2_000_000) return false
            val salt = hexToBytesOrNull(parts[2]) ?: return false
            val expected = hexToBytesOrNull(parts[3]) ?: return false
            return salt.size >= 8 && expected.size >= 32
        }
        val legacyExpected = hexToBytesOrNull(storedHash) ?: return false
        return legacyExpected.size == 32
    }

    fun verifyPin(inputPin: String, storedHash: String): Boolean {
        if (inputPin.isEmpty() || storedHash.isBlank()) return false
        if (storedHash.startsWith("$FORMAT_V2_PREFIX$")) {
            val parts = storedHash.split('$')
            if (parts.size != 4) return false
            val iterations = parts[1].toIntOrNull() ?: return false
            if (iterations !in 1_000..2_000_000) return false
            val salt = hexToBytesOrNull(parts[2]) ?: return false
            val expected = hexToBytesOrNull(parts[3]) ?: return false
            if (salt.size < 8 || expected.size < 32) return false
            val chars = inputPin.toCharArray()
            val spec = PBEKeySpec(chars, salt, iterations, expected.size * 8)
            return try {
                val actual = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
                MessageDigest.isEqual(expected, actual)
            } finally {
                spec.clearPassword()
                chars.fill('\u0000')
            }
        }
        // Backward-compatible verification for legacy v1 unsalted static SHA-256 PINs
        val legacyExpected = hexToBytesOrNull(storedHash) ?: return false
        if (legacyExpected.size != 32) return false
        val legacyActual = MessageDigest.getInstance("SHA-256")
            .digest((LEGACY_SALT + inputPin).toByteArray(StandardCharsets.UTF_8))
        return MessageDigest.isEqual(legacyExpected, legacyActual)
    }

    internal fun bytesToHex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(Locale.ROOT, it) }

    private fun hexToBytesOrNull(hex: String): ByteArray? {
        if (hex.isEmpty() || hex.length % 2 != 0) return null
        return runCatching {
            ByteArray(hex.length / 2) { i ->
                hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
        }.getOrNull()
    }
}

object BackupEngine {
    const val STORAGE_VERSION = 25
    const val MAX_IMPORT_JSON_BYTES = 25 * 1024 * 1024

    /**
     * Exact 32-bit FNV-1a unsigned hash matching backupRestore.ts:computeDeterministicChecksum.
     */
    fun computeDeterministicChecksum(str: String): String {
        var hash: UInt = 0x811c9dc5u
        for (i in str.indices) {
            hash = hash xor str[i].code.toUInt()
            hash = hash + (hash shl 1) + (hash shl 4) + (hash shl 7) + (hash shl 8) + (hash shl 24)
        }
        return "chk_" + hash.toString(16)
    }

    /**
     * Legacy storagePersistence.exportBackup integrity checksum matcher.
     */
    fun computeLegacySnapshotChecksum(state: AppState): String {
        val sample = "${state.v}_${state.nodes.size}_${state.ev.size}_${state.urges.size}_${state.jr.size}_${state.connectedDomains.orEmpty().size}_${state.connectedTasks.orEmpty().size}"
        var hash = 0
        for (ch in sample) {
            hash = ((hash shl 5) - hash) + ch.code
        }
        return kotlin.math.abs(hash.toLong()).let { absVal ->
            if (hash == Int.MIN_VALUE) "80000000" else absVal.toString(16)
        }
    }

    fun getAppStateInventory(state: AppState): ExportInventorySummary {
        val habitsCount = state.nodes.count { it.nature == "habit" || it.p != "0" }
        val tasksCount = state.connectedTasks.orEmpty().size
        val goalsCount = state.connectedGoals.orEmpty().size
        val timeBlocksCount = max(state.timeBlocks.orEmpty().size, state.connectedTimeBlocks.orEmpty().size)
        val alarmsCount = state.multiDayAlarms.orEmpty().size + state.rm.size + state.advancedReminders.orEmpty().size
        val workoutsCount = state.workoutSessions.size
        val readingSessionsCount = state.readingSessions.size
        val journalEntriesCount = state.jr.size
        val reviewsCount = state.weeklyReviews.size
        val learnedItemsCount = state.learnedItems.orEmpty().size
        val horizonPlansCount = state.futureHorizonPlans.orEmpty().size
        val explorationsCount = (state.explorationItems ?: state.explorations).orEmpty().size
        val compoundingCount = state.compoundingMetrics.orEmpty().size
        val systemsCount = state.systems.orEmpty().size

        val rawString = SanctuaryJson.encodeToString(state)
        val estimatedSizeBytes = rawString.toByteArray(StandardCharsets.UTF_8).size.toLong()
        val totalXpLong = max(0L, state.ev.sumOf { it.x.toLong() })
        val totalXp = totalXpLong.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

        return ExportInventorySummary(
            tasksCount = tasksCount,
            goalsCount = goalsCount,
            habitsCount = habitsCount,
            timeBlocksCount = timeBlocksCount,
            alarmsCount = alarmsCount,
            workoutsCount = workoutsCount,
            readingSessionsCount = readingSessionsCount,
            journalEntriesCount = journalEntriesCount,
            reviewsCount = reviewsCount,
            learnedItemsCount = learnedItemsCount,
            horizonPlansCount = horizonPlansCount,
            explorationsCount = explorationsCount,
            compoundingCount = compoundingCount,
            systemsCount = systemsCount,
            becomingPathwaysCount = state.becomingPathways.orEmpty().size,
            fieldbookGuidesCount = state.fieldbookGuides.orEmpty().size,
            coursesCount = state.courses.orEmpty().size,
            lifeAtlasItemsCount = state.lifeAtlasItems.orEmpty().size,
            level = max(1, floor(sqrt(totalXpLong.toDouble() / 50.0)).toInt()),
            xp = totalXp,
            coins = state.coins,
            estimatedSizeBytes = estimatedSizeBytes
        )
    }

    fun createExportPayload(
        state: AppState,
        variantId: String = "native",
        nowMs: Long = System.currentTimeMillis()
    ): ExportPayload {
        val portableState = sanitizePortableState(state)
        val inventory = getAppStateInventory(portableState)
        val stateStr = SanctuaryJson.encodeToString(portableState)
        val checksum = computeDeterministicChecksum(stateStr)
        return ExportPayload(
            version = 2,
            schemaVersion = if (portableState.v > 0) portableState.v else STORAGE_VERSION,
            appVariant = variantId.ifBlank { "native" },
            exportTimestamp = nowMs,
            exportDate = Instant.ofEpochMilli(nowMs).toString(),
            checksum = checksum,
            inventory = inventory,
            state = portableState
        )
    }

    /**
     * Removes device-local authentication material and lock preferences before a backup leaves
     * the device. PIN hashes are device-bound secrets and must never be present in exported JSON,
     * encrypted sync tokens, or cloud/file backups.
     */
    fun sanitizePortableState(state: AppState): AppState = state.copy(
        pinLockEnabled = false,
        pinHash = "",
        lockAppLaunch = false,
        lockJournal = false,
        lockUrges = false,
        lockReviews = false,
        biometricUnlockEnabled = false
    )

    /**
     * Applies only the device-local PIN/lock configuration from [template] onto a portable
     * imported state, so restoring a backup can never change or lock the user's device PIN.
     */
    fun withDeviceSecurity(state: AppState, template: AppState): AppState {
        val hasValidPin = template.pinLockEnabled &&
            template.pinHash.isNotBlank() &&
            PinSecurity.isValidStoredHashFormat(template.pinHash)
        return state.copy(
            pinLockEnabled = hasValidPin,
            pinHash = if (hasValidPin) template.pinHash else "",
            lockAppLaunch = hasValidPin && template.lockAppLaunch,
            lockJournal = hasValidPin && template.lockJournal,
            lockUrges = hasValidPin && template.lockUrges,
            lockReviews = hasValidPin && template.lockReviews == true,
            biometricUnlockEnabled = hasValidPin && template.biometricUnlockEnabled == true
        )
    }

    /**
     * Parses, verifies, migrates, and diffs any exported JSON from the React app or Native app.
     * Supports:
     * 1) backupRestore.createExportPayload() v2 JSON ({ version: 2, checksum, inventory, state })
     * 2) storagePersistence.exportBackup() JSON ({ app: "SelfCare Hero", integrityChecksum, state })
     * 3) Raw AppState JSON ({ v, nodes, ev, ... })
     */
    fun validateAndPrepareImport(
        rawJson: String,
        currentState: AppState? = null,
        clock: Clock = Clock.systemDefaultZone()
    ): BackupValidationResult {
        if (rawJson.isBlank()) {
            return BackupValidationResult(valid = false, error = "Backup payload is empty or blank.")
        }
        if (rawJson.toByteArray(StandardCharsets.UTF_8).size > MAX_IMPORT_JSON_BYTES) {
            return BackupValidationResult(
                valid = false,
                error = "Backup payload exceeds the maximum allowed size (${MAX_IMPORT_JSON_BYTES / (1024 * 1024)} MiB)."
            )
        }

        val rootElement = try {
            SanctuaryJson.parseToJsonElement(rawJson)
        } catch (err: Exception) {
            return BackupValidationResult(valid = false, error = "Invalid JSON format: ${err.message ?: "Syntax error"}")
        }

        val rootObj = (rootElement as? JsonObject)
            ?: return BackupValidationResult(valid = false, error = "Backup file must be a JSON object.")

        val stateEl = rootObj["state"] as? JsonObject
        val (candidateObj, sourceFormat) = when {
            stateEl != null && (stateEl.containsKey("nodes") || stateEl.containsKey("v") || stateEl.containsKey("jr")) -> {
                val isV2Envelope = (rootObj.containsKey("inventory") && rootObj.containsKey("schemaVersion")) ||
                    (rootObj.containsKey("checksum") && rootObj.containsKey("inventory"))
                val fmt = if (isV2Envelope) {
                    "export_payload_v2"
                } else {
                    "storage_backup"
                }
                stateEl to fmt
            }
            rootObj.containsKey("nodes") || rootObj.containsKey("v") || rootObj.containsKey("jr") -> {
                rootObj to "raw_state"
            }
            else -> return BackupValidationResult(
                valid = false,
                error = "Unrecognized schema: Missing essential nodes, version, or journal collections."
            )
        }

        val nodesEl = candidateObj["nodes"]
        if (nodesEl != null) {
            if (nodesEl !is JsonArray) {
                return BackupValidationResult(valid = false, error = "Schema corruption: nodes must be an array.")
            }
        } else {
            return BackupValidationResult(valid = false, error = "Schema corruption: nodes collection missing.")
        }

        val decodedState = try {
            SanctuaryJson.decodeFromJsonElement(AppState.serializer(), candidateObj)
        } catch (err: Exception) {
            return BackupValidationResult(valid = false, error = "Failed to decode AppState: ${err.message}")
        }
        if (decodedState.v !in 1..STORAGE_VERSION) {
            return BackupValidationResult(
                valid = false,
                error = "Unsupported backup state schema version: v${decodedState.v} (supported: 1..$STORAGE_VERSION)."
            )
        }

        val wrappedPayload = if (stateEl != null) {
            try {
                SanctuaryJson.decodeFromJsonElement(ExportPayload.serializer(), rootObj)
            } catch (_: Exception) {
                null
            }
        } else null
        if (wrappedPayload != null && wrappedPayload.schemaVersion !in 1..STORAGE_VERSION) {
            return BackupValidationResult(
                valid = false,
                error = "Unsupported backup envelope schema version: v${wrappedPayload.schemaVersion} (supported: 1..$STORAGE_VERSION)."
            )
        }

        val (checksumVerified, integritySource) = when {
            rootObj["checksum"] != null -> {
                val expected = (rootObj["checksum"] as? JsonPrimitive)?.contentOrNull
                val rawStateStr = stateEl?.let { SanctuaryJson.encodeToString(JsonObject.serializer(), it) }
                val canonicalStateStr = SanctuaryJson.encodeToString(AppState.serializer(), decodedState)
                val rawMatch = rawStateStr != null && computeDeterministicChecksum(rawStateStr) == expected
                val canonicalMatch = computeDeterministicChecksum(canonicalStateStr) == expected
                val ok = !expected.isNullOrBlank() && (rawMatch || canonicalMatch)
                ok to if (ok) "checksum_v2" else "failed"
            }
            rootObj["integrityChecksum"] != null -> {
                val expected = (rootObj["integrityChecksum"] as? JsonPrimitive)?.contentOrNull
                val ok = !expected.isNullOrBlank() && computeLegacySnapshotChecksum(decodedState) == expected
                ok to if (ok) "checksum_legacy" else "failed"
            }
            sourceFormat == "export_payload_v2" -> {
                // Export v2 envelope with stripped checksum field must fail closed rather than downgrade.
                false to "failed"
            }
            else -> null to "unverified"
        }

        val portableMigrated = sanitizePortableState(migrateToLatest(decodedState, clock))
        val migrated = currentState?.let { withDeviceSecurity(portableMigrated, it) } ?: portableMigrated
        val incomingInv = getAppStateInventory(migrated)

        val diff = if (currentState != null) {
            val curInv = getAppStateInventory(currentState)
            listOf(
                InventoryDiffItem("habits", "Habits & Skills", curInv.habitsCount, incomingInv.habitsCount),
                InventoryDiffItem("tasks", "Tasks", curInv.tasksCount, incomingInv.tasksCount),
                InventoryDiffItem("goals", "Goals", curInv.goalsCount, incomingInv.goalsCount),
                InventoryDiffItem("timeBlocks", "Time Blocks", curInv.timeBlocksCount, incomingInv.timeBlocksCount),
                InventoryDiffItem("alarms", "Alarms & Reminders", curInv.alarmsCount, incomingInv.alarmsCount),
                InventoryDiffItem("journal", "Journal Entries", curInv.journalEntriesCount, incomingInv.journalEntriesCount),
                InventoryDiffItem("workouts", "Workouts", curInv.workoutsCount, incomingInv.workoutsCount),
                InventoryDiffItem("learnedItems", "Knowledge Cards", curInv.learnedItemsCount, incomingInv.learnedItemsCount),
                InventoryDiffItem("horizonPlans", "Future Horizon Plans", curInv.horizonPlansCount, incomingInv.horizonPlansCount),
                InventoryDiffItem("systems", "Life Systems", curInv.systemsCount, incomingInv.systemsCount),
                InventoryDiffItem("becomingPathways", "Becoming Directions", curInv.becomingPathwaysCount, incomingInv.becomingPathwaysCount),
                InventoryDiffItem("fieldbookGuides", "Fieldguide Guides", curInv.fieldbookGuidesCount, incomingInv.fieldbookGuidesCount),
                InventoryDiffItem("courses", "Courses", curInv.coursesCount, incomingInv.coursesCount),
                InventoryDiffItem("lifeAtlasItems", "Life Atlas Items", curInv.lifeAtlasItemsCount, incomingInv.lifeAtlasItemsCount),
                InventoryDiffItem("reviews", "Period Reviews", curInv.reviewsCount, incomingInv.reviewsCount)
            )
        } else {
            emptyList()
        }

        return BackupValidationResult(
            valid = true,
            sourceFormat = sourceFormat,
            checksumVerified = checksumVerified,
            integritySource = integritySource,
            payload = wrappedPayload?.copy(state = migrated),
            parsedState = migrated,
            incomingInventory = incomingInv,
            inventoryDiff = diff
        )
    }

    // === Non-Destructive Schema Migrations (v20 -> v21 -> v22 -> v23 -> v24) ===

    fun migrateToV20(state: AppState, nowMs: Long = System.currentTimeMillis()): AppState {
        if (state.v >= 20) return state
        return state.copy(
            v = 20,
            connectedDomains = state.connectedDomains?.takeIf { it.isNotEmpty() }
                ?: RelationshipEngine.createInitialTransformationDomains(nowMs),
            connectedGoals = state.connectedGoals ?: emptyList(),
            connectedTasks = state.connectedTasks ?: emptyList(),
            connectedTimeBlocks = state.connectedTimeBlocks ?: emptyList(),
            transformationCycles = state.transformationCycles ?: emptyList(),
            progressEvents = state.progressEvents ?: emptyList()
        )
    }

    fun migrateToV21(state: AppState, nowMs: Long = System.currentTimeMillis()): AppState {
        if (state.v >= 21) return state
        val s20 = migrateToV20(state, nowMs)
        val quietSchedules = s20.quietHourSchedules?.takeIf { it.isNotEmpty() } ?: listOf(
            QuietHourSchedule(
                id = "quiet_overnight",
                name = "Overnight Sleep",
                daysOfWeek = listOf(0, 1, 2, 3, 4, 5, 6),
                startTime = "23:00",
                endTime = "07:00",
                enabled = true,
                allowedAlertLevels = listOf("high_priority"),
                allowedCategories = listOf("emergency")
            ),
            QuietHourSchedule(
                id = "quiet_afternoon_rest",
                name = "Afternoon Recharge",
                daysOfWeek = listOf(1, 2, 3, 4, 5),
                startTime = "14:00",
                endTime = "15:00",
                enabled = false,
                allowedAlertLevels = listOf("strong", "persistent", "high_priority"),
                allowedCategories = listOf("workout", "emergency")
            )
        )
        val normalizedReminders = s20.advancedReminders.orEmpty().map { r ->
            r.copy(
                deliveryMode = r.deliveryMode ?: "normal",
                snoozeDurationMinutes = r.snoozeDurationMinutes ?: 10
            )
        }
        val explorations = (s20.explorationItems ?: s20.explorations)?.takeIf { it.isNotEmpty() } ?: listOf(
            ExplorationItem(
                id = "expl_1",
                title = "Hike Pacific Crest Trail Section",
                description = "Backpack a 3-day scenic section with lightweight gear.",
                type = "activity",
                motivation = "Build outdoor resilience, disconnect from screens, and test trail endurance.",
                notes = "Research permit requirements and water sources along the trail.",
                estimatedCost = 180.0,
                budgetCurrency = "USD",
                timeEstimateMinutes = 4320,
                priority = "high",
                status = "researching",
                createdAt = nowMs,
                updatedAt = nowMs
            )
        )
        return s20.copy(
            v = 21,
            quietHourSchedules = quietSchedules,
            advancedReminders = normalizedReminders,
            explorationItems = explorations,
            themePersonalization = s20.themePersonalization ?: ThemePersonalizationSettings(),
            workoutTimerConfig = s20.workoutTimerConfig ?: WorkoutTimerConfig(
                preparationSeconds = 15,
                warmupSeconds = 180,
                workSeconds = 45,
                restSeconds = 60,
                setsCount = 3,
                roundsCount = 3,
                cooldownSeconds = 120,
                audioCues = WorkoutAudioCues()
            ),
            compoundingMetrics = s20.compoundingMetrics ?: emptyList(),
            hierarchicalMilestones = s20.hierarchicalMilestones ?: emptyList()
        )
    }

    fun migrateToV22(
        state: AppState,
        clock: Clock = Clock.systemDefaultZone(),
        nowMs: Long = clock.millis()
    ): AppState {
        if (state.v >= 22) return state
        val s21 = migrateToV21(state, nowMs)
        val existingBlocks = s21.timeBlocks.orEmpty().toMutableList()
        val seenIds = existingBlocks.mapTo(mutableSetOf()) { it.id }

        s21.connectedTimeBlocks.orEmpty().forEach { cb ->
            if (seenIds.add(cb.id)) {
                existingBlocks.add(RelationshipEngine.connectedTimeBlockToTimeBlockTask(cb))
            }
        }
        s21.connectedTasks.orEmpty().forEach { ct ->
            if (ct.isBacklog && seenIds.add(ct.id)) {
                existingBlocks.add(RelationshipEngine.connectedTaskToTimeBlockTask(ct, clock = clock))
            }
        }

        val normalizedAlarms = s21.multiDayAlarms.orEmpty().map { a ->
            a.copy(
                deliveryMode = a.deliveryMode ?: "normal",
                snoozeDurationMinutes = a.snoozeDurationMinutes ?: 10
            )
        }
        val settings = (s21.adaptiveReminderSettings ?: AdaptiveReminderEngine.DEFAULT_SETTINGS).let { s ->
            s.copy(
                defaultDeliveryMode = s.defaultDeliveryMode ?: "normal",
                allowHardAlarms = s.allowHardAlarms ?: true
            )
        }
        val essentials = s21.mvdEssentialTaskIds?.takeIf { it.isNotEmpty() }
            ?: s21.lowEnergyEssentialIds.takeIf { it.isNotEmpty() }
            ?: listOf("w", "m1", "j")

        return s21.copy(
            v = 22,
            timeBlocks = existingBlocks,
            frictionLogs = s21.frictionLogs ?: emptyList(),
            mvdModeEnabled = s21.mvdModeEnabled ?: s21.lowEnergyMode,
            mvdEssentialTaskIds = essentials,
            userSettings = s21.userSettings ?: buildJsonObject { put("name", JsonPrimitive("Cairn Explorer")) },
            identityCompass = s21.identityCompass ?: buildJsonObject {
                put("coreStatement", JsonPrimitive("I build disciplined, mindful momentum one small win at a time."))
            },
            sprintGoal = s21.sprintGoal ?: buildJsonObject {
                put("title", JsonPrimitive(s21.activeSprint?.title ?: "90-Day Mindful Health & Consistency Sprint"))
            },
            adaptiveReminderSettings = settings,
            multiDayAlarms = normalizedAlarms
        )
    }

    fun migrateToV23(
        state: AppState,
        clock: Clock = Clock.systemDefaultZone(),
        nowMs: Long = clock.millis()
    ): AppState {
        if (state.v >= 23) return state
        val s22 = migrateToV22(state, clock, nowMs)
        val learned = s22.learnedItems?.takeIf { it.isNotEmpty() } ?: SeedDataFactory.initialLearnedItems(clock)
        return s22.copy(v = 23, learnedItems = learned)
    }

    fun migrateToV24(
        state: AppState,
        clock: Clock = Clock.systemDefaultZone(),
        nowMs: Long = clock.millis()
    ): AppState {
        if (state.v >= 24) return state
        val s23 = migrateToV23(state, clock, nowMs)
        return s23.copy(
            v = 24,
            futureHorizonPlans = s23.futureHorizonPlans ?: emptyList()
        )
    }

    fun migrateToV25(
        state: AppState,
        clock: Clock = Clock.systemDefaultZone(),
        nowMs: Long = clock.millis()
    ): AppState {
        val s24 = migrateToV24(state, clock, nowMs)
        val today = DateTimeUtils.todayStr(clock)
        val normalizedPastLogs = TimeBlockLifecycleEngine.normalizePastTimeLogs(
            logs = s24.unplannedTimeLogs.orEmpty(),
            todayStr = today
        )
        return s24.copy(
            v = max(s24.v, STORAGE_VERSION),
            unplannedTimeLogs = normalizedPastLogs
        )
    }

    fun migrateToLatest(
        state: AppState,
        clock: Clock = Clock.systemDefaultZone(),
        nowMs: Long = clock.millis()
    ): AppState {
        val s25 = migrateToV25(state, clock, nowMs)
        return s25.copy(
            v = max(s25.v, STORAGE_VERSION),
            futureHorizonPlans = s25.futureHorizonPlans ?: emptyList(),
            learnedItems = s25.learnedItems?.takeIf { it.isNotEmpty() } ?: SeedDataFactory.initialLearnedItems(clock),
            connectedDomains = s25.connectedDomains?.takeIf { it.isNotEmpty() }
                ?: RelationshipEngine.createInitialTransformationDomains(nowMs),
            systems = s25.systems?.map { LifeSystemEngine.normalizeLifeSystem(it, nowMs) } ?: emptyList(),
            moneyPillar = s25.moneyPillar,
            wholeLifeProgress = s25.wholeLifeProgress
        )
    }
}

object SeedDataFactory {
    fun initialNodes(): List<NodeItem> = listOf(
        // Core Pillars
        NodeItem(id = "learn", p = "0", e = "🧠", n = "Learn", k = "check", g = 1, nature = "skill", importance = "high"),
        NodeItem(id = "build", p = "0", e = "🛠️", n = "Build", k = "check", g = 1, nature = "skill", importance = "high"),
        NodeItem(id = "body", p = "0", e = "💪", n = "Body", k = "check", g = 1, nature = "skill", importance = "critical"),
        NodeItem(id = "mind", p = "0", e = "🌙", n = "Mind", k = "check", g = 1, nature = "skill", importance = "medium"),
        NodeItem(id = "care", p = "0", e = "🪥", n = "Care", k = "check", g = 1, nature = "skill", importance = "medium"),
        // Learn Sub-skills
        NodeItem(id = "l1", p = "learn", e = "🔎", n = "Deep-dive a topic", k = "check", g = 1, nature = "concept", importance = "high", routineTime = "evening"),
        NodeItem(id = "l2", p = "learn", e = "📖", n = "Read pages", k = "count", g = 10, u = "pages", sliderSteps = listOf("Skim index", "Read 5 pages", "Take notes", "Review takeaways"), nature = "skill", importance = "medium", routineTime = "anytime"),
        NodeItem(id = "l3", p = "learn", e = "📝", n = "Lecture notes", k = "check", g = 1, nature = "technique", importance = "medium", routineTime = "afternoon"),
        // Build Sub-skills
        NodeItem(id = "b1", p = "build", e = "🎯", n = "Work on main goal", k = "check", g = 1, nature = "skill", importance = "high", routineTime = "morning"),
        NodeItem(id = "b2", p = "build", e = "🎨", n = "Creative sketching", k = "check", g = 1, nature = "skill", importance = "medium", routineTime = "evening"),
        NodeItem(id = "b3", p = "build", e = "🎤", n = "Vocal practice", k = "check", g = 1, nature = "technique", importance = "low", routineTime = "afternoon"),
        // Body Sub-skills
        NodeItem(id = "w", p = "body", e = "💧", n = "Drink water", k = "count", g = 8, u = "glasses", nature = "habit", importance = "critical", routineTime = "morning", ifThenAnchor = "Right after waking up"),
        NodeItem(id = "m1", p = "body", e = "🧘", n = "Gentle movement", k = "check", g = 1, nature = "habit", importance = "high", routineTime = "morning", note = "Stretching or walking"),
        NodeItem(id = "m2", p = "m1", e = "🥋", n = "Martial arts drills", k = "check", g = 1, nature = "skill", importance = "medium", routineTime = "evening"),
        // Mind Sub-skills
        NodeItem(id = "j", p = "mind", e = "✍️", n = "Nightly Journal", k = "check", g = 1, nature = "habit", importance = "medium", routineTime = "evening", ifThenAnchor = "Before sleep"),
        NodeItem(id = "th", p = "mind", e = "🧩", n = "Thought record", k = "check", g = 1, nature = "technique", importance = "medium", routineTime = "afternoon"),
        NodeItem(id = "q", p = "mind", e = "📵", n = "No doom-scrolling", k = "quit", g = 1, nature = "habit", importance = "high", routineTime = "evening"),
        // Care Sub-skills
        NodeItem(id = "c1", p = "care", e = "🦷", n = "Brush teeth", k = "count", g = 2, u = "times", nature = "habit", importance = "critical", routineTime = "morning"),
        NodeItem(id = "c2", p = "care", e = "🧼", n = "Gentle face wash", k = "check", g = 1, nature = "habit", importance = "medium", routineTime = "morning", ifThenAnchor = "After brushing teeth")
    )

    fun optionalFaithNodes(): List<NodeItem> = listOf(
        NodeItem(id = "faith", p = "0", e = "🕌", n = "Faith", k = "check", g = 1, nature = "skill", importance = "high"),
        NodeItem(id = "f1", p = "faith", e = "🤲", n = "Daily Prayer (Namaz)", k = "count", g = 5, u = "prayers", nature = "habit", importance = "critical", routineTime = "anytime"),
        NodeItem(id = "f2", p = "faith", e = "📿", n = "Quran recitation", k = "check", g = 1, nature = "habit", importance = "high", routineTime = "morning")
    )

    fun initialAlerts(): List<AlertItem> = listOf(
        AlertItem(id = "r_daily_learn", n = "Daily Learn Insight", icon = "💡", type = "custom", active = true, tm = "10:00"),
        AlertItem(id = "r_water_check", n = "Stay Hydrated", icon = "💧", type = "custom", active = true, tm = "14:00", skillId = "w", skillName = "Drink water")
    )

    fun optionalFaithAlerts(): List<AlertItem> = listOf(
        AlertItem(id = "r_prayer", n = "Daily Prayer Call", icon = "🕌", type = "prayer", active = true, tm = "13:00", skillId = "f1", skillName = "Daily Prayer (Namaz)")
    )

    fun optionalMedicationAlerts(): List<AlertItem> = listOf(
        AlertItem(id = "r_meds", n = "Morning Multivitamin", icon = "💊", type = "medicine", active = true, tm = "08:30", pillsCount = 28, pillsLowThreshold = 5)
    )

    fun initialLearnedItems(clock: Clock = Clock.systemDefaultZone()): List<LearnedItem> {
        val today = DateTimeUtils.todayStr(clock)
        val tomorrow = DateTimeUtils.addDays(today, 1)
        val now = clock.millis()
        return listOf(
            LearnedItem(
                id = "learn_seed_1",
                title = "The 2-Minute Habit Rule",
                pillarId = "build",
                category = "Productivity & Habits",
                takeaway = "Scale down the entry ritual until friction disappears, then optimize for starting over finishing.",
                sourceTitle = "Atomic Habits by James Clear",
                sourceType = "book",
                tags = listOf("habits", "friction", "momentum"),
                recallPrompt = "What is the core principle of the 2-Minute Habit Rule?",
                recallAnswer = "Scale any new ritual down so the entry barrier takes under 2 minutes.",
                repetitions = 2,
                easeFactor = 2.6,
                intervalDays = 6,
                nextReviewDate = tomorrow,
                lastReviewedAt = now - 86_400_000L * 2,
                masteryLevel = "retained",
                isFavorite = true,
                createdAt = now - 86_400_000L * 8,
                updatedAt = now - 86_400_000L * 2
            ),
            LearnedItem(
                id = "learn_seed_2",
                title = "Attention Residue in Deep Work",
                pillarId = "learn",
                category = "Cognitive Science",
                takeaway = "When you switch tasks, cognitive residue remains stuck thinking about the prior task.",
                sourceTitle = "Deep Work by Cal Newport",
                sourceType = "book",
                tags = listOf("focus", "cognition", "deep-work"),
                recallPrompt = "What is attention residue and how does it harm cognitive performance?",
                recallAnswer = "A cognitive lag where fragmented focus remains stuck on an interrupted prior task.",
                repetitions = 1,
                easeFactor = 2.5,
                intervalDays = 3,
                nextReviewDate = today,
                lastReviewedAt = now - 86_400_000L * 3,
                masteryLevel = "familiar",
                isFavorite = true,
                createdAt = now - 86_400_000L * 6,
                updatedAt = now - 86_400_000L * 3
            )
        )
    }

    fun initialMultiDayAlarms(clock: Clock = Clock.systemDefaultZone()): List<MultiDayAlarm> {
        val today = DateTimeUtils.todayStr(clock)
        return listOf(
            MultiDayAlarm(
                id = "mda_seed_hydration",
                label = "Mindful Hydration & Posture Reset",
                times = listOf("10:00", "15:00"),
                intervalDays = 1,
                startDate = today,
                enabled = true,
                customMessage = "Take 2 deep breaths, hydrate, and reset spinal alignment.",
                category = "health",
                presetType = "daily",
                deliveryMode = "normal",
                snoozeDurationMinutes = 10,
                vibrationPattern = "pulse"
            ),
            MultiDayAlarm(
                id = "mda_seed_deepwork",
                label = "Morning Deep Focus Anchor",
                times = listOf("08:30"),
                perDayTimes = mapOf(0 to listOf("10:00"), 6 to listOf("09:30")),
                intervalDays = 1,
                startDate = today,
                enabled = false,
                customMessage = "Lock in your top 1 priority block before checking notifications.",
                category = "focus",
                presetType = "custom",
                deliveryMode = "hard",
                snoozeDurationMinutes = 5,
                vibrationPattern = "continuous"
            )
        )
    }

    fun initialLifeSystems(clock: Clock = Clock.systemDefaultZone()): List<LifeSystem> {
        val now = clock.millis()
        return listOf(
            LifeSystem(
                id = "sys_seed_movement",
                name = "Daily Movement & Vitality",
                icon = "🏃",
                purpose = "Build a healthier, resilient, and energized body through consistent daily motion.",
                whyItMatters = "Physical vitality directly fuels mental clarity and emotional stamina.",
                domainId = "domain_health_vitality",
                pillarId = "body",
                practiceIds = listOf("m1"),
                linkedRoutineIds = listOf("routine_morning"),
                minimum = SystemActionLevel(
                    level = "minimum",
                    title = "2 minutes of gentle mobility",
                    description = "A few dynamic stretches or shoulder rolls before morning routine.",
                    kind = "check",
                    linkedPracticeIds = listOf("m1")
                ),
                standard = SystemActionLevel(
                    level = "standard",
                    title = "15-minute focused movement",
                    description = "Brisk walk, bodyweight circuit, or yoga flow.",
                    kind = "check",
                    linkedPracticeIds = listOf("m1")
                ),
                stretch = SystemActionLevel(
                    level = "stretch",
                    title = "30-minute workout or outdoor run",
                    description = "Sustained aerobic conditioning or resistance training.",
                    kind = "check",
                    linkedPracticeIds = listOf("m2")
                ),
                trigger = "Right after morning tea or coffee",
                preferredTime = "morning",
                activeWeekdays = listOf(0, 1, 2, 3, 4, 5, 6),
                recoveryAction = "Do 10 deep belly breaths and 1-minute ankle & neck mobility before bed.",
                recoveryWindowMinutes = 15,
                lowEnergyPlan = "2 minutes of gentle shoulder rolls and calf stretches beside your bed.",
                badMoodPlan = "Slow 3-minute walk with no fitness tracking or performance target.",
                timePressurePlan = "60 seconds of standing chest opener and neck release at your desk.",
                travelFallback = "Hotel-room or hallway 3-minute bodyweight mobility without equipment.",
                interruptionPlan = "Resume with 5 squats or 1-minute posture reset after the next transition.",
                emergencyPlan = "Pause system immediately; urgent real-world safety and care take full priority.",
                illnessOrPainPause = "Pause completely for fever, acute pain, or exhaustion — rest is active recovery.",
                weeklyReviewPrompt = "Was my 2-minute minimum actually effortless on my lowest-energy day?",
                reviewCadence = "weekly",
                priority = "essential",
                status = "active",
                isVisibleToday = true,
                createdAt = now,
                updatedAt = now
            ),
            LifeSystem(
                id = "sys_seed_learning",
                name = "Daily Deep Reading & Reflection",
                icon = "📖",
                purpose = "Cultivate compounding knowledge and focus in an age of fragmented attention.",
                whyItMatters = "Continuous reading broadens perspective and sharpens strategic decision-making.",
                domainId = "domain_deep_learning",
                pillarId = "learn",
                practiceIds = listOf("l2"),
                linkedReminderIds = listOf("r_daily_learn"),
                minimum = SystemActionLevel(
                    level = "minimum",
                    title = "Read 2 pages of a non-fiction book",
                    description = "Just two pages to keep the thread alive without friction.",
                    kind = "count",
                    targetValue = 2,
                    unit = "pages",
                    linkedPracticeIds = listOf("l2")
                ),
                standard = SystemActionLevel(
                    level = "standard",
                    title = "Read 10 pages and highlight one insight",
                    description = "Dedicated quiet reading session.",
                    kind = "count",
                    targetValue = 10,
                    unit = "pages",
                    linkedPracticeIds = listOf("l2")
                ),
                stretch = SystemActionLevel(
                    level = "stretch",
                    title = "Read 25 pages and write a teach-back summary",
                    description = "Deep immersion and synthesizing concepts.",
                    kind = "count",
                    targetValue = 25,
                    unit = "pages",
                    linkedPracticeIds = listOf("l2")
                ),
                trigger = "After dinner or before evening wind-down",
                preferredTime = "evening",
                activeWeekdays = listOf(0, 1, 2, 3, 4, 5, 6),
                recoveryAction = "Skim a single book summary or review a past highlight for 60 seconds.",
                recoveryWindowMinutes = 10,
                lowEnergyPlan = "Read just 1 paragraph or re-read one favorite highlight with zero note-taking.",
                badMoodPlan = "Switch to calm, uplifting reading or audio notes without forcing deep analysis.",
                timePressurePlan = "Read 1 single page while waiting or right before brushing teeth.",
                travelFallback = "Read offline ebook highlights or stored notes on your phone for 2 minutes.",
                interruptionPlan = "Place a bookmark and pick up for 2 minutes before sleep.",
                emergencyPlan = "Pause reading without catch-up guilt until the urgent situation settles.",
                illnessOrPainPause = "Pause during migraines, eye strain, or fatigue — rest first.",
                weeklyReviewPrompt = "Did evening reading feel restorative rather than like a chore?",
                reviewCadence = "weekly",
                priority = "high",
                status = "active",
                isVisibleToday = true,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    fun initialBooks(): List<BookResourceItem> = listOf(
        BookResourceItem(
            id = "book_carnegie",
            title = "How to Win Friends and Influence People",
            author = "Dale Carnegie",
            category = "Making Friends",
            coverEmoji = "🤝",
            subtitle = "The timeless classic on human rapport, genuine interest, and influence",
            description = "Teaches how to cultivate deep personal magnetism by genuinely caring about other people, remembering their names, and validating their core identity.",
            coreFramework = "Carnegie Rapport Triangle: Sincere Curiosity, Ego-Deflation, and Empathetic Validation",
            keyConcepts = listOf("Remember Names", "Talk in Their Interests", "Sincere Appreciation", "Avoid Futile Arguments", "Arouse an Eager Want"),
            externalUrl = "https://en.wikipedia.org/wiki/How_to_Win_Friends_and_Influence_People",
            readingProgressPercent = 45,
            status = "reading",
            pagesRead = 120,
            totalPages = 280,
            isFavorite = true,
            chapters = listOf(
                BookChapter("ch1", "Part 1: Fundamental Techniques in Handling People", "Never sting pride; criticism is a boomerang that always flies back.", listOf("Catch people doing something right", "Withhold knee-jerk blame"), "Spend 24 hours without uttering a single complaint or critical remark.", true),
                BookChapter("ch2", "Part 2: Six Ways to Make People Like You", "People don't care how much you know until they know how much you care.", listOf("Learn 3 new acquaintances' names today", "Ask open-ended curiosity questions"), "In your next conversation, ask 3 follow-up questions before sharing your own opinion.", true),
                BookChapter("ch3", "Part 3: How to Win People to Your Way of Thinking", "The only way to get the best of an argument is to avoid it entirely.", listOf("Show respect for others' opinions", "Begin in a friendly way"), "Practice agreeing with someone's feeling before discussing the facts.", false)
            )
        ),
        BookResourceItem(
            id = "book_boundaries",
            title = "Set Boundaries, Find Peace",
            author = "Nedra Glover Tawwab",
            category = "Healthy Boundaries",
            coverEmoji = "🛡️",
            subtitle = "A Guide to Reclaiming Yourself and Stopping People-Pleasing",
            description = "A clear, compassionate roadmap for identifying and expressing healthy physical, emotional, and time boundaries without guilt.",
            coreFramework = "The Boundary Spectrum: Porous -> Rigid -> Healthy (Clear, flexible, assertive)",
            keyConcepts = listOf("Clear is Kind", "No is a Complete Sentence", "Over-Explaining Weakens Limits", "Boundary Rupture Scripts"),
            externalUrl = "https://www.nedratawwab.com/set-boundaries-find-peace",
            readingProgressPercent = 60,
            status = "reading",
            pagesRead = 150,
            totalPages = 250,
            isFavorite = true,
            chapters = listOf(
                BookChapter("ch1", "Understanding What Boundaries Really Are", "Boundaries protect relationships and clarify expectations.", listOf("Boundaries protect relationships", "Resentment signals a crossed boundary"), "List 2 obligations that currently create resentment.", true),
                BookChapter("ch2", "Communicating Boundaries Clearly", "State what you need without lecturing or over-explaining.", listOf("State the boundary clearly", "Follow through consistently"), "Practice saying: 'I cannot attend, thank you for thinking of me.'", true)
            )
        ),
        BookResourceItem(
            id = "book_crucial_convos",
            title = "Crucial Conversations",
            author = "Kerry Patterson, Joseph Grenny",
            category = "Handling Conflict",
            coverEmoji = "⚖️",
            subtitle = "Tools for Talking When Stakes Are High",
            description = "Teaches how to transform charged emotional arguments into dialogue by building safety and mutual purpose.",
            coreFramework = "The Pool of Shared Meaning & The S.T.A.T.E. Communication Protocol",
            keyConcepts = listOf("Pool of Shared Meaning", "Silence vs Violence", "Start with Heart", "Create Mutual Purpose", "The STATE Model"),
            externalUrl = "https://cruciallearning.com/crucial-conversations-book/",
            readingProgressPercent = 30,
            status = "reading",
            pagesRead = 75,
            totalPages = 240,
            isFavorite = true,
            chapters = listOf(
                BookChapter("ch1", "What Is a Crucial Conversation?", "How high-stakes dialogues alter relationships and clarity.", listOf("Dialogue is free flow of meaning", "Avoid silence and violence"), "Reflect on one conversation you have been avoiding this week.", true),
                BookChapter("ch2", "Mastering Your Stories", "Notice the story created between observation and emotion.", listOf("Separate facts from stories", "Examine your own role"), "Ask: What story am I telling myself right now?", false)
            )
        ),
        BookResourceItem(
            id = "book_permission_feel",
            title = "Permission to Feel",
            author = "Dr. Marc Brackett (Yale)",
            category = "High EQ & Emotions",
            coverEmoji = "🧠",
            subtitle = "Unlocking the Power of Emotions to Help Yourself & Others Thrive",
            description = "Introduces the scientifically validated RULER framework and the Mood Meter.",
            coreFramework = "The Yale R.U.L.E.R. Framework (Recognizing, Understanding, Labeling, Expressing, Regulating)",
            keyConcepts = listOf("Emotional Granularity", "Mood Meter Grid", "Emotional Scientist vs Judge", "Meta-Moments"),
            externalUrl = "https://www.marcbrackett.com/permission-to-feel/",
            readingProgressPercent = 50,
            status = "reading",
            pagesRead = 140,
            totalPages = 280,
            isFavorite = true,
            chapters = listOf(
                BookChapter("ch1", "Emotion as Information", "Emotions act as data guiding attention and decisions.", listOf("Emotions are data, not enemies", "Suppression raises physiological load"), "Notice jaw, shoulders, and breath twice today.", true),
                BookChapter("ch2", "The Mood Meter", "Plot internal state across pleasantness and energy.", listOf("Use granular emotion labels", "Take deliberate meta-moments"), "Locate yourself on the Mood Meter 3 times today.", true)
            )
        )
    )

    fun initialVideos(): List<VideoResourceItem> = listOf(
        VideoResourceItem("vid_breathing", "Box Breathing & Somatic Reset", "https://www.youtube.com/watch?v=u8v7twudi7M", "Breathwork", "3 min", "Gentle visual pacer to balance autonomic nervous tone and soothe situational anxiety.", "🫁", listOf("Breathing", "Vagus Nerve", "Calm"), true),
        VideoResourceItem("vid_listening", "The Art of Active Listening (How to Truly Hear People)", "https://www.youtube.com/watch?v=R1vskiVDwl4", "Empathetic Listening", "10 min", "Mastering shift vs support responses, psychological safety, and listening for underlying feelings.", "💬", listOf("Listening", "Empathy", "Rapport"), true),
        VideoResourceItem("vid_boundaries", "How to Set Healthy Boundaries Without Guilt", "https://www.youtube.com/watch?v=4SCrXqbhmCY", "Healthy Boundaries", "11 min", "Framework for defining non-negotiables, communicating limits cleanly, and handling pushback calmly.", "🛡️", listOf("Boundaries", "Assertiveness", "Peace"), true),
        VideoResourceItem("vid_conflict", "Crucial Conversations: Navigating High-Stakes Conflict", "https://www.youtube.com/watch?v=nrfjYwY5SSE", "Handling Conflict", "12 min", "De-escalating heated disagreements and restoring mutual respect and safety.", "⚖️", listOf("Conflict", "Negotiation", "Deescalation"), true),
        VideoResourceItem("vid_confidence", "Speaking Confidently & Executive Presence", "https://www.youtube.com/watch?v=HAnw168huqA", "Confident Speaking", "8 min", "Techniques for comfortable pauses, posture alignment, and grounded vocal clarity.", "🔥", listOf("Confidence", "Presence", "Voice"), false),
        VideoResourceItem("vid_friends", "The Science of Adult Friendship & Overcoming The Liking Gap", "https://www.youtube.com/watch?v=I9hJ_Rux9y0", "Making Friends", "14 min", "Attachment theory in social circles and overcoming the liking gap.", "🤝", listOf("Friendship", "SocialSkills", "LikingGap"), true),
        VideoResourceItem("vid_eq_emotions", "Emotional Intelligence: The Yale RULER Method", "https://www.youtube.com/watch?v=t8UhRBwmvd4", "High EQ & Emotions", "10 min", "Developing emotional granularity on the Mood Meter grid and proactive regulation.", "🧠", listOf("HighEQ", "MoodMeter", "SelfRegulation"), true)
    )

    fun initialExplorations(clock: Clock = Clock.systemDefaultZone()): List<ExplorationItem> {
        val now = clock.millis()
        return listOf(
            ExplorationItem(
                id = "expl_1",
                title = "Hike Pacific Crest Trail Section",
                description = "Backpack a 3-day scenic section with lightweight gear.",
                type = "activity",
                tagIds = emptyList(),
                motivation = "Build outdoor resilience, disconnect from screens, and test trail endurance.",
                notes = "Research permit requirements and water sources along the trail.",
                researchQuestions = listOf(
                    ResearchQuestion("rq_1", "Which wilderness permits are required for the Northern section?", "Permit application opens in early spring via PCTA.", true),
                    ResearchQuestion("rq_2", "What is the ideal base pack weight for a 3-day window?", "Under 14 lbs base weight excluding food/water.", true)
                ),
                savedResources = listOf(SavedResource("PCTA Official Trail Guide", "https://www.pcta.org")),
                estimatedCost = 180.0,
                budgetCurrency = "USD",
                timeEstimateMinutes = 4320,
                priority = "high",
                status = "researching",
                subtasks = listOf(
                    ExplorationSubtask("st_1", "Pack ultralight shelter and sleeping quilt", false),
                    ExplorationSubtask("st_2", "Calculate daily caloric and hydration needs", false)
                ),
                createdAt = now,
                updatedAt = now
            )
        )
    }

    fun createInitialState(clock: Clock = Clock.systemDefaultZone()): AppState {
        val today = DateTimeUtils.todayStr(clock)
        val now = clock.millis()
        val tbSeed = TimeBlockingEngine.createInitialSeedState(clock)

        return AppState(
            v = BackupEngine.STORAGE_VERSION,
            nodes = initialNodes(),
            ev = emptyList(),
            // Honest first-run state: no seeded journal entries, streak, or currency.
            jr = emptyList(),
            rm = initialAlerts(),
            dailyThreeStreak = DailyThreeStreakInfo(),
            lastVisitDate = today,
            coins = 0,
            circadianConfig = CircadianConfig(),
            // Honest first-run state: no seeded demo library; users add their own books/videos.
            videoResources = emptyList(),
            bookResources = emptyList(),
            adaptiveReminderSettings = AdaptiveReminderEngine.DEFAULT_SETTINGS,
            multiDayAlarms = initialMultiDayAlarms(clock),
            connectedDomains = RelationshipEngine.createInitialTransformationDomains(now),
            connectedTimeBlocks = tbSeed.tasks.filter { it.inTimeline }.map { RelationshipEngine.timeBlockTaskToConnectedTimeBlock(it, now) },
            connectedTasks = tbSeed.tasks.map { RelationshipEngine.timeBlockTaskToConnectedTask(it, now) },
            timeBlocks = tbSeed.tasks,
            quietHourSchedules = listOf(
                QuietHourSchedule(
                    id = "quiet_overnight",
                    name = "Overnight Sleep",
                    daysOfWeek = listOf(0, 1, 2, 3, 4, 5, 6),
                    startTime = "23:00",
                    endTime = "07:00",
                    enabled = true,
                    allowedAlertLevels = listOf("high_priority"),
                    allowedCategories = listOf("emergency")
                )
            ),
            // Honest first-run state: no fabricated exploration or learned-card progress.
            explorationItems = emptyList(),
            mvdModeEnabled = false,
            mvdEssentialTaskIds = listOf("w", "m1", "j"),
            userSettings = buildJsonObject { put("name", JsonPrimitive("Cairn Explorer")) },
            identityCompass = buildJsonObject {
                put("coreStatement", JsonPrimitive("I build disciplined, mindful momentum one small win at a time."))
            },
            sprintGoal = buildJsonObject { put("title", JsonPrimitive("90-Day Mindful Health & Consistency Sprint")) },
            learnedItems = emptyList(),
            futureHorizonPlans = emptyList(),
            systems = initialLifeSystems(clock),
            rewardShop = GamificationAndRewardEngine.starterRewardsCatalog(),
            weeklyQuests = GamificationAndRewardEngine.generateWeeklyQuests(
                DateTimeUtils.currentWeekMondayStr(clock)
            ),
            starterRewardsInitialized = true,
            courses = CourseAndLearningProgressionEngine.starterCourses(now),
            fieldbookCollections = FieldbookEngine.initialCollections(now),
            fieldbookGuides = FieldbookEngine.initialStarterGuides(today, now)
        )
    }
}

object CompanionStorageContract {
    const val PREFS_NAME: String = "cairn_companion_hub_v1"
    const val KEY_JOURNAL_HUB: String = "journal_hub_json"
    const val KEY_VIDEO_PROGRESS: String = "video_progress_json"
    const val KEY_CLOUD_AI_HUB: String = "cloud_ai_hub_json"
    const val KEY_MANUAL_AI_HANDOFF: String = "manual_ai_handoff_json"

    val ALL_COMPANION_KEYS: List<String> = listOf(
        KEY_JOURNAL_HUB,
        KEY_VIDEO_PROGRESS,
        KEY_CLOUD_AI_HUB,
        KEY_MANUAL_AI_HANDOFF
    )
}

data class ExtractedCompanionStores(
    val journalStore: JournalCompanionStoreSnapshot?,
    val videoProgressMap: Map<String, VideoPlaybackProgress>?,
    val cloudAiSession: CloudAiHubSessionState?,
    val manualAiSession: ManualAiHandoffSessionState? = null
)

object CompanionStateBackupBridge {
    fun attachCompanionStores(
        state: AppState,
        journalStore: JournalCompanionStoreSnapshot,
        videoProgressMap: Map<String, VideoPlaybackProgress>,
        cloudAiSession: CloudAiHubSessionState,
        manualAiSession: ManualAiHandoffSessionState = ManualAiHandoffSessionState()
    ): AppState {
        val cleanJournal = if (journalStore.metadataById.isEmpty() && journalStore.activeDraft == null) {
            null
        } else {
            journalStore
        }
        val cleanVideos = if (videoProgressMap.isEmpty()) {
            null
        } else {
            VideoProgressStoreSnapshot(items = videoProgressMap)
        }
        val defaultCloud = CloudAiHubSessionState()
        val hasCloudData = cloudAiSession != defaultCloud
        val defaultManual = ManualAiHandoffSessionState()
        val hasManualData = manualAiSession != defaultManual
        return state.copy(
            journalCompanionStore = cleanJournal,
            videoProgressStore = cleanVideos,
            cloudAiSessionBackup = if (hasCloudData) cloudAiSession else null,
            manualAiSessionBackup = if (hasManualData) manualAiSession else null
        )
    }

    fun extractCompanionStores(state: AppState): ExtractedCompanionStores = ExtractedCompanionStores(
        journalStore = state.journalCompanionStore,
        videoProgressMap = state.videoProgressStore?.items,
        cloudAiSession = state.cloudAiSessionBackup,
        manualAiSession = state.manualAiSessionBackup
    )
}
