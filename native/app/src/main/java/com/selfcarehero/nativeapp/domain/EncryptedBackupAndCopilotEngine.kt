package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.max
import kotlin.math.roundToInt

@Serializable
data class EncryptedEntityCount(
    val tasks: Int = 0,
    val goals: Int = 0,
    val skills: Int = 0,
    val journal: Int = 0,
    val timeBlocks: Int = 0
)

@Serializable
data class EncryptedCloudPayload(
    val version: Int = 1,
    val algorithm: String = "AES-GCM-256",
    val kdf: String = "PBKDF2-SHA256",
    val iterations: Int = EncryptedBackupCodec.PBKDF2_ITERATIONS,
    val saltHex: String,
    val ivHex: String,
    val ciphertextHex: String,
    val timestamp: Long,
    val label: String? = null,
    val checksum: String,
    val entityCount: EncryptedEntityCount = EncryptedEntityCount()
)

/**
 * Zero-knowledge client-side backup encryption (Playbook Step 3.1):
 * PBKDF2WithHmacSHA256 (600,000 iterations per OWASP guidance) + AES-256-GCM (96-bit IV, 128-bit auth tag).
 * Supports both ZIP-compressed binary `.scb` backup archives and Base64 sync tokens (with legacy 100k decrypt).
 */
object EncryptedBackupCodec {
    const val PBKDF2_ITERATIONS = 600_000
    const val MAX_BACKUP_BYTES = 25 * 1024 * 1024 // 25 MiB cap against memory exhaustion / zip bombs
    private const val ARCHIVE_MAGIC = "SCHB1"
    private const val ARCHIVE_VERSION = 1
    private const val KEY_LENGTH_BITS = 256
    private const val GCM_TAG_BITS = 128
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val ZIP_ENTRY_NAME = "backup.json"
    private const val MAX_ZIP_ENTRIES = 64

    fun encryptAppState(
        state: AppState,
        passphrase: String,
        label: String = "Encrypted Snapshot",
        nowMs: Long = System.currentTimeMillis()
    ): EncryptedCloudPayload {
        require(passphrase.length >= 4) { "Encryption passphrase must be at least 4 characters" }

        val portable = BackupEngine.sanitizePortableState(state)
        val rawJson = SanctuaryJson.encodeToString(portable)
        val plaintextBytes = rawJson.toByteArray(StandardCharsets.UTF_8)

        val rng = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { rng.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { rng.nextBytes(it) }

        val key = deriveAesKey(passphrase, salt, PBKDF2_ITERATIONS)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintextBytes)

        val shaHex16 = MessageDigest.getInstance("SHA-256")
            .digest(plaintextBytes)
            .joinToString("") { "%02x".format(Locale.ROOT, it) }
            .take(16)

        return EncryptedCloudPayload(
            version = 1,
            algorithm = "AES-GCM-256",
            kdf = "PBKDF2-SHA256",
            iterations = PBKDF2_ITERATIONS,
            saltHex = PinSecurity.bytesToHex(salt),
            ivHex = PinSecurity.bytesToHex(iv),
            ciphertextHex = PinSecurity.bytesToHex(ciphertext),
            timestamp = nowMs,
            label = label,
            checksum = shaHex16,
            entityCount = EncryptedEntityCount(
                tasks = state.connectedTasks.orEmpty().size,
                goals = state.connectedGoals.orEmpty().size,
                skills = state.nodes.size,
                journal = state.jr.size,
                timeBlocks = state.connectedTimeBlocks.orEmpty().size
            )
        )
    }

    fun decryptAppState(payload: EncryptedCloudPayload, passphrase: String): AppState {
        require(passphrase.isNotEmpty()) { "Passphrase is required to decrypt backup" }
        val salt = hexToBytes(payload.saltHex)
        val iv = hexToBytes(payload.ivHex)
        val ciphertext = hexToBytes(payload.ciphertextHex)

        require(salt.size >= 8) { "Corrupted salt length in backup payload." }
        require(iv.size in 12..16) { "Corrupted IV length in backup payload." }
        require(ciphertext.size > 16) { "Corrupted or truncated ciphertext in backup payload." }
        require(payload.iterations in 1_000..2_000_000) { "Corrupted KDF iteration count in backup payload." }
        val key = deriveAesKey(passphrase, salt, payload.iterations)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val plaintextBytes = try {
            cipher.doFinal(ciphertext)
        } catch (err: Exception) {
            throw IllegalArgumentException("Decryption failed. Incorrect passphrase or corrupted backup data.", err)
        }
        if (payload.checksum.isNotBlank()) {
            val expectedChecksum = MessageDigest.getInstance("SHA-256")
                .digest(plaintextBytes)
                .joinToString("") { "%02x".format(Locale.ROOT, it) }
                .take(16)
                .toByteArray(StandardCharsets.US_ASCII)
            val providedChecksum = payload.checksum.trim().lowercase(Locale.ROOT)
                .toByteArray(StandardCharsets.US_ASCII)
            require(MessageDigest.isEqual(expectedChecksum, providedChecksum)) {
                "Backup checksum mismatch — payload metadata may be tampered or corrupted."
            }
        }
        val plaintext = String(plaintextBytes, StandardCharsets.UTF_8)
        return BackupEngine.sanitizePortableState(
            BackupEngine.migrateToLatest(SanctuaryJson.decodeFromString(AppState.serializer(), plaintext))
        )
    }

    fun exportSyncToken(payload: EncryptedCloudPayload): String {
        val raw = SanctuaryJson.encodeToString(payload).toByteArray(StandardCharsets.UTF_8)
        return Base64.getEncoder().encodeToString(raw)
    }

    fun importSyncToken(token: String): EncryptedCloudPayload {
        val cleaned = token.trim()
        require(cleaned.isNotEmpty()) { "Sync token is empty." }
        require(cleaned.length.toLong() <= ((MAX_BACKUP_BYTES.toLong() * 4L) / 3L) + 16L) {
            "Sync token exceeds maximum allowed size."
        }
        val jsonText = runCatching {
            val decoded = Base64.getDecoder().decode(cleaned)
            require(decoded.size <= MAX_BACKUP_BYTES) { "Decoded sync token exceeds maximum allowed size." }
            String(decoded, StandardCharsets.UTF_8)
        }.getOrElse { err ->
            if (err is IllegalArgumentException && err.message?.contains("exceeds maximum") == true) {
                throw err
            }
            require(cleaned.toByteArray(StandardCharsets.UTF_8).size <= MAX_BACKUP_BYTES) {
                "Sync token exceeds maximum allowed size."
            }
            cleaned
        }
        return SanctuaryJson.decodeFromString(EncryptedCloudPayload.serializer(), jsonText)
    }

    /**
     * Packs an ExportPayload into a ZIP stream ("backup.json"), then encrypts with AES-256-GCM
     * using PBKDF2-HMAC-SHA256 (600k iterations) and header-bound AAD.
     */
    fun encryptBackupArchive(
        state: AppState,
        passphrase: String,
        iterations: Int = PBKDF2_ITERATIONS,
        nowMs: Long = System.currentTimeMillis()
    ): ByteArray {
        require(passphrase.length >= 6) { "Archive backup passphrase must be at least 6 characters" }
        require(iterations in 1_000..2_000_000) { "Invalid PBKDF2 iteration count" }

        val payload = BackupEngine.createExportPayload(state, variantId = "native_scb", nowMs = nowMs)
        val payloadJson = SanctuaryJson.encodeToString(payload).toByteArray(StandardCharsets.UTF_8)
        require(payloadJson.size <= MAX_BACKUP_BYTES) { "Export exceeds maximum backup limit (${MAX_BACKUP_BYTES / (1024 * 1024)} MiB)." }

        val zipBytes = ByteArrayOutputStream().use { rawOut ->
            ZipOutputStream(rawOut).use { zos ->
                val entry = ZipEntry(ZIP_ENTRY_NAME).apply { time = nowMs }
                zos.putNextEntry(entry)
                zos.write(payloadJson)
                zos.closeEntry()
            }
            rawOut.toByteArray()
        }

        val rng = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { rng.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { rng.nextBytes(it) }
        val header = buildArchiveHeader(ARCHIVE_VERSION, iterations, salt, iv)

        val key = deriveAesKey(passphrase, salt, iterations)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(header)
        val ciphertext = cipher.doFinal(zipBytes)

        return ByteArrayOutputStream(header.size + ciphertext.size).use { out ->
            out.write(header)
            out.write(ciphertext)
            out.toByteArray()
        }
    }

    /**
     * Authenticates header + decrypts AES-256-GCM archive, safely extracts "backup.json"
     * with zip-slip and zip-bomb caps, and runs full BackupEngine validation.
     */
    fun decryptBackupArchive(
        archiveBytes: ByteArray,
        passphrase: String,
        currentState: AppState? = null,
        maxBytes: Int = MAX_BACKUP_BYTES
    ): BackupValidationResult {
        if (passphrase.isEmpty()) {
            return BackupValidationResult(valid = false, error = "Passphrase is required to open encrypted backup.")
        }
        val minSize = 5 + 4 + 4 + SALT_BYTES + IV_BYTES + 16 + 1
        if (archiveBytes.size < minSize) {
            return BackupValidationResult(valid = false, error = "Encrypted backup file is truncated or too small.")
        }
        if (archiveBytes.size > maxBytes) {
            return BackupValidationResult(
                valid = false,
                error = "Encrypted backup exceeds maximum safe size (${maxBytes / (1024 * 1024)} MiB)."
            )
        }

        val input = DataInputStream(ByteArrayInputStream(archiveBytes))
        val magicBytes = ByteArray(5)
        input.readFully(magicBytes)
        val magic = String(magicBytes, StandardCharsets.US_ASCII)
        if (magic != ARCHIVE_MAGIC) {
            return BackupValidationResult(valid = false, error = "Unrecognized encrypted backup header (expected .scb archive).")
        }
        val version = input.readInt()
        if (version != ARCHIVE_VERSION) {
            return BackupValidationResult(valid = false, error = "Unsupported encrypted backup format version: v$version.")
        }
        val iterations = input.readInt()
        if (iterations !in 1_000..2_000_000) {
            return BackupValidationResult(valid = false, error = "Corrupted KDF iteration count in backup header.")
        }
        val salt = ByteArray(SALT_BYTES).also { input.readFully(it) }
        val iv = ByteArray(IV_BYTES).also { input.readFully(it) }

        val headerLen = 5 + 4 + 4 + SALT_BYTES + IV_BYTES
        val header = archiveBytes.copyOfRange(0, headerLen)
        val ciphertext = archiveBytes.copyOfRange(headerLen, archiveBytes.size)

        val zipBytes = try {
            val key = deriveAesKey(passphrase, salt, iterations)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(header)
            cipher.doFinal(ciphertext)
        } catch (_: Exception) {
            return BackupValidationResult(
                valid = false,
                error = "Decryption failed: wrong passphrase, tampered header, or damaged file."
            )
        }

        val jsonText = try {
            extractJsonFromZipBounded(zipBytes, maxBytes)
        } catch (err: Exception) {
            return BackupValidationResult(
                valid = false,
                error = err.message ?: "Encrypted archive contained unreadable zip content."
            )
        }

        val validated = BackupEngine.validateAndPrepareImport(jsonText, currentState)
        if (!validated.valid) return validated
        if (validated.checksumVerified == false) {
            return validated.copy(
                valid = false,
                error = "Encrypted archive inner backup checksum mismatch.",
                integritySource = "failed"
            )
        }
        return validated.copy(
            checksumVerified = true,
            integritySource = "aead_gcm"
        )
    }

    private fun buildArchiveHeader(
        version: Int,
        iterations: Int,
        salt: ByteArray,
        iv: ByteArray
    ): ByteArray {
        return ByteArrayOutputStream(5 + 4 + 4 + salt.size + iv.size).use { raw ->
            DataOutputStream(raw).use { dos ->
                dos.write(ARCHIVE_MAGIC.toByteArray(StandardCharsets.US_ASCII))
                dos.writeInt(version)
                dos.writeInt(iterations)
                dos.write(salt)
                dos.write(iv)
            }
            raw.toByteArray()
        }
    }

    private fun extractJsonFromZipBounded(zipBytes: ByteArray, maxBytes: Int): String {
        var fallbackJson: String? = null
        var entryCount = 0
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entryCount++
                if (entryCount > MAX_ZIP_ENTRIES) {
                    throw IllegalArgumentException("Encrypted archive contains too many entries.")
                }
                if (!entry.isDirectory) {
                    val name = entry.name
                    if (name.contains("..") || name.startsWith("/") || name.startsWith("\\") || name.contains('\\') ||
                        name.any { it.code < 0x20 || it.code == 0x7F }
                    ) {
                        throw IllegalArgumentException("Unsafe zip path rejected.")
                    }
                    if (name == ZIP_ENTRY_NAME || (fallbackJson == null && name.endsWith(".json"))) {
                        val out = ByteArrayOutputStream()
                        val buf = ByteArray(8192)
                        var total = 0
                        val compSize = entry.compressedSize
                        while (true) {
                            val read = zis.read(buf)
                            if (read <= 0) break
                            total += read
                            if (total > maxBytes) {
                                throw IllegalArgumentException("Decompressed backup exceeds safe size limit.")
                            }
                            if (compSize > 0L && total.toLong() > compSize * 100L && total > 1024 * 1024) {
                                throw IllegalArgumentException("Suspicious backup compression ratio rejected.")
                            }
                            out.write(buf, 0, read)
                        }
                        val decoded = String(out.toByteArray(), StandardCharsets.UTF_8)
                        if (name == ZIP_ENTRY_NAME) {
                            return decoded
                        }
                        fallbackJson = decoded
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return fallbackJson ?: throw IllegalArgumentException("Missing backup.json inside encrypted archive.")
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val chars = passphrase.toCharArray()
        return try {
            val spec = PBEKeySpec(chars, salt, iterations, KEY_LENGTH_BITS)
            try {
                val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                val bytes = factory.generateSecret(spec).encoded
                SecretKeySpec(bytes, "AES")
            } finally {
                spec.clearPassword()
            }
        } finally {
            chars.fill('\u0000')
        }
    }

    private fun hexToBytes(hex: String): ByteArray {
        val len = hex.length
        require(len % 2 == 0) { "Invalid hex string length" }
        return ByteArray(len / 2) { i ->
            hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }
}

data class CopilotRecommendation(
    val headline: String,
    val summary: String,
    val suggestedActionLabel: String,
    val suggestedActionType: String, // 'create_time_block' | 'log_habit' | 'urge_surf' | 'review_sm2'
    val suggestedStartTime: String? = null,
    val suggestedEndTime: String? = null
)

/**
 * 100% offline deterministic coach & planning assistant matching src/utils/copilotEngine.ts.
 */
object OfflineCopilotEngine {
    fun analyzeStateForBriefing(
        state: AppState,
        todayStr: String = DateTimeUtils.todayStr()
    ): CopilotRecommendation {
        val dueItems = SpacedRepetitionEngine.getDueLearnedItems(state.learnedItems.orEmpty(), todayStr)
        val pendingMvd = XpAndStreakEngine.getVisibleHabitsForMode(state).filter { h ->
            state.ev.none { it.n == h.id && it.d == todayStr }
        }
        val todayBlocks = state.connectedTimeBlocks.orEmpty().filter { it.date == todayStr }
        val freeSlot = TimeBlockingEngine.findNextFreeSlot(todayBlocks, durationMinutes = 45)
        val recentHighUrges = state.urges.orEmpty().count { it.d == todayStr && it.preIntensity >= 7 }

        val nextHabit = pendingMvd.firstOrNull()
        val firstDue = dueItems.firstOrNull()

        return when {
            recentHighUrges > 0 -> CopilotRecommendation(
                headline = "Protect Your Momentum",
                summary = "You logged a high-intensity urge today. Use the 4-4-4-4 breath pacer to reset your nervous system.",
                suggestedActionLabel = "Open Breath Pacer",
                suggestedActionType = "urge_surf"
            )
            nextHabit != null -> CopilotRecommendation(
                headline = "Daily Three Focus (${pendingMvd.size} left)",
                summary = "Next essential habit: ${nextHabit.e} ${nextHabit.n}. Completing 3 habits locks in your streak.",
                suggestedActionLabel = "Log ${nextHabit.n}",
                suggestedActionType = "log_habit"
            )
            firstDue != null -> CopilotRecommendation(
                headline = "${dueItems.size} Feynman Cards Due",
                summary = "Quick active recall keeps memory retention high. First card due: ${firstDue.title}.",
                suggestedActionLabel = "Review Now",
                suggestedActionType = "review_sm2"
            )
            freeSlot != null -> CopilotRecommendation(
                headline = "Open Focus Window Found",
                summary = "Next 45m open slot today is ${freeSlot.first} – ${freeSlot.second}. Block your highest-impact task there.",
                suggestedActionLabel = "Schedule ${freeSlot.first}",
                suggestedActionType = "create_time_block",
                suggestedStartTime = freeSlot.first,
                suggestedEndTime = freeSlot.second
            )
            else -> CopilotRecommendation(
                headline = "Steady Balance",
                summary = "Level ${XpAndStreakEngine.computeProgression(state.ev).level} • Streak ${state.dailyThreeStreak.cur}d. Reflect or review today's wins.",
                suggestedActionLabel = "Plan Tomorrow",
                suggestedActionType = "create_time_block"
            )
        }
    }

    fun answerOfflinePrompt(prompt: String, state: AppState, todayStr: String = DateTimeUtils.todayStr()): String {
        val q = prompt.trim().lowercase(Locale.ROOT)
        val prog = XpAndStreakEngine.computeProgression(state.ev)
        val todayBlocks = state.timeBlocks.orEmpty().filter { it.date == todayStr && it.inTimeline }
        val freeSlot = TimeBlockingEngine.findNextFreeSlot(
            state.connectedTimeBlocks.orEmpty().filter { it.date == todayStr },
            durationMinutes = 30
        )

        return when {
            q.contains("free") || q.contains("slot") || q.contains("schedule") || q.contains("time") -> {
                if (freeSlot != null) {
                    "You have ${todayBlocks.size} timeline blocks today. Next 30m open window: ${freeSlot.first}–${freeSlot.second}."
                } else {
                    "Your 06:00–23:00 timeline is fully packed across ${todayBlocks.size} blocks."
                }
            }
            q.contains("streak") || q.contains("xp") || q.contains("level") -> {
                "Level ${prog.level} (${prog.rankTitle}) • ${prog.totalXp} XP (${prog.currentXp}/100 to next level) • ${state.dailyThreeStreak.cur}d streak • ${state.coins} coins."
            }
            q.contains("urge") || q.contains("stress") || q.contains("breath") -> {
                "Try 4 cycles of 4-4-4-4 box breathing (64 seconds) and log the wave in Urge Surfing (+15 XP)."
            }
            else -> {
                analyzeStateForBriefing(state, todayStr).let { "${it.headline}: ${it.summary}" }
            }
        }
    }
}

enum class CopilotBriefingTarget {
    BREATH_PACER,
    TODAY,
    GROWTH_RECALL,
    TIME_BLOCK,
    REFLECT
}

data class CopilotBriefingActionPlan(
    val target: CopilotBriefingTarget,
    val routeId: String,
    val growthHubId: String? = null
)

object CopilotRoutingEngine {
    fun resolveBriefingDestination(rec: CopilotRecommendation): CopilotBriefingActionPlan {
        val actionType = rec.suggestedActionType.trim().lowercase(Locale.ROOT)
        val label = rec.suggestedActionLabel.trim().lowercase(Locale.ROOT)
        return when (actionType) {
            "urge_surf" -> CopilotBriefingActionPlan(
                target = CopilotBriefingTarget.BREATH_PACER,
                routeId = "urge"
            )
            "log_habit" -> CopilotBriefingActionPlan(
                target = CopilotBriefingTarget.TODAY,
                routeId = "today"
            )
            "review_sm2" -> CopilotBriefingActionPlan(
                target = CopilotBriefingTarget.GROWTH_RECALL,
                routeId = "growth",
                growthHubId = "recall"
            )
            "create_time_block" -> CopilotBriefingActionPlan(
                target = CopilotBriefingTarget.TIME_BLOCK,
                routeId = "timeblocking"
            )
            else -> when {
                label.contains("breath") || label.contains("urge") -> CopilotBriefingActionPlan(
                    target = CopilotBriefingTarget.BREATH_PACER,
                    routeId = "urge"
                )
                label.contains("review") || label.contains("recall") -> CopilotBriefingActionPlan(
                    target = CopilotBriefingTarget.GROWTH_RECALL,
                    routeId = "growth",
                    growthHubId = "recall"
                )
                label.contains("log ") -> CopilotBriefingActionPlan(
                    target = CopilotBriefingTarget.TODAY,
                    routeId = "today"
                )
                label.contains("schedule") || label.contains("time") || label.contains("plan") -> CopilotBriefingActionPlan(
                    target = CopilotBriefingTarget.TIME_BLOCK,
                    routeId = "timeblocking"
                )
                else -> CopilotBriefingActionPlan(
                    target = CopilotBriefingTarget.REFLECT,
                    routeId = "reflect"
                )
            }
        }
    }
}

object GrowthLabHelpers {
    /**
     * Converts a bucket-list ExplorationItem into a ConnectedGoal without losing notes/checklists.
     */
    fun convertExplorationToGoal(
        item: ExplorationItem,
        domainId: String = "domain_knowledge",
        nowMs: Long = System.currentTimeMillis()
    ): Pair<ExplorationItem, ConnectedGoal> {
        val goalId = "goal_exp_${item.id}"
        val milestones = item.checklist.orEmpty().mapIndexed { idx, step ->
            GoalMilestone(
                id = "${goalId}_m_$idx",
                title = step.title,
                isCompleted = step.isCompleted
            )
        }
        val goal = ConnectedGoal(
            id = goalId,
            domainId = domainId,
            title = item.title,
            description = item.description.ifBlank { item.notes },
            priority = "medium",
            status = "active",
            milestones = milestones,
            tags = item.tagIds,
            createdAt = nowMs,
            updatedAt = nowMs
        )
        val updatedItem = item.copy(
            status = "converted_to_goal",
            linkedGoalId = goalId,
            updatedAt = nowMs
        )
        return updatedItem to goal
    }

    /**
     * Computes reading speed in pages per minute and updated book completion progress.
     */
    fun applyReadingSession(
        book: BookResourceItem,
        pagesRead: Int,
        durationMinutes: Int,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): Pair<BookResourceItem, ReadingSessionRecord> {
        val safePages = max(0, pagesRead)
        val safeMins = max(1, durationMinutes)
        val startPage = book.pagesRead
        val nextPage = (startPage + safePages).coerceAtMost(max(book.totalPages, startPage + safePages))
        val isDone = book.totalPages > 0 && nextPage >= book.totalPages
        val pct = if (book.totalPages > 0) ((nextPage * 100.0) / book.totalPages).roundToInt().coerceIn(0, 100) else book.readingProgressPercent
        val ppm = (safePages.toDouble() / safeMins * 10.0).roundToInt() / 10.0
        val updatedBook = book.copy(
            pagesRead = nextPage,
            readingProgressPercent = pct,
            status = if (isDone) "completed" else if (nextPage > 0) "reading" else book.status,
            startDate = book.startDate ?: todayStr,
            completedDate = if (isDone) todayStr else book.completedDate,
            lastReadTimestamp = nowMs
        )
        val session = ReadingSessionRecord(
            id = DateTimeUtils.nextUniqueId("rs", nowMs),
            bookId = book.id,
            bookTitle = book.title,
            author = book.author,
            date = todayStr,
            timestamp = nowMs,
            startPage = startPage,
            endPage = nextPage,
            pagesRead = safePages,
            durationMinutes = safeMins,
            notes = "$ppm pages/min",
            readingSpeedPpm = ppm
        )
        return updatedBook to session
    }
}
