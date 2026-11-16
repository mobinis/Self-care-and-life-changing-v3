package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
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
    val iterations: Int = 100_000,
    val saltHex: String,
    val ivHex: String,
    val ciphertextHex: String,
    val timestamp: Long,
    val label: String? = null,
    val checksum: String,
    val entityCount: EncryptedEntityCount = EncryptedEntityCount()
)

/**
 * Zero-knowledge client-side backup encryption matching src/utils/cloudCryptoBackup.ts:
 * PBKDF2WithHmacSHA256 (100,000 iterations) + AES-256-GCM (96-bit IV, 128-bit auth tag).
 */
object EncryptedBackupCodec {
    private const val PBKDF2_ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256
    private const val GCM_TAG_BITS = 128

    fun encryptAppState(
        state: AppState,
        passphrase: String,
        label: String = "Encrypted Snapshot",
        nowMs: Long = System.currentTimeMillis()
    ): EncryptedCloudPayload {
        require(passphrase.length >= 4) { "Encryption passphrase must be at least 4 characters" }

        val rawJson = SanctuaryJson.encodeToString(state)
        val plaintextBytes = rawJson.toByteArray(StandardCharsets.UTF_8)

        val rng = SecureRandom()
        val salt = ByteArray(16).also { rng.nextBytes(it) }
        val iv = ByteArray(12).also { rng.nextBytes(it) }

        val key = deriveAesKey(passphrase, salt, PBKDF2_ITERATIONS)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintextBytes)

        val shaHex16 = MessageDigest.getInstance("SHA-256")
            .digest(plaintextBytes)
            .joinToString("") { "%02x".format(it) }
            .take(16)

        return EncryptedCloudPayload(
            version = 1,
            algorithm = "AES-GCM-256",
            kdf = "PBKDF2-SHA256",
            iterations = PBKDF2_ITERATIONS,
            saltHex = bytesToHex(salt),
            ivHex = bytesToHex(iv),
            ciphertextHex = bytesToHex(ciphertext),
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

        val key = deriveAesKey(passphrase, salt, payload.iterations.coerceAtLeast(1000))
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val plaintextBytes = try {
            cipher.doFinal(ciphertext)
        } catch (err: Exception) {
            throw IllegalArgumentException("Decryption failed. Incorrect passphrase or corrupted backup data.", err)
        }
        val plaintext = String(plaintextBytes, StandardCharsets.UTF_8)
        return BackupEngine.migrateToLatest(SanctuaryJson.decodeFromString(AppState.serializer(), plaintext))
    }

    fun exportSyncToken(payload: EncryptedCloudPayload): String {
        val raw = SanctuaryJson.encodeToString(payload).toByteArray(StandardCharsets.UTF_8)
        return Base64.getEncoder().encodeToString(raw)
    }

    fun importSyncToken(token: String): EncryptedCloudPayload {
        val cleaned = token.trim()
        val jsonText = runCatching {
            String(Base64.getDecoder().decode(cleaned), StandardCharsets.UTF_8)
        }.getOrElse { cleaned }
        return SanctuaryJson.decodeFromString(EncryptedCloudPayload.serializer(), jsonText)
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val bytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }

    private fun bytesToHex(bytes: ByteArray): String =
        bytes.joinToString("") { "%02x".format(it) }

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

        return when {
            recentHighUrges > 0 -> CopilotRecommendation(
                headline = "Protect Your Momentum",
                summary = "You logged a high-intensity urge today. Use the 4-4-4-4 breath pacer to reset your nervous system.",
                suggestedActionLabel = "Open Breath Pacer",
                suggestedActionType = "urge_surf"
            )
            pendingMvd.isNotEmpty() -> CopilotRecommendation(
                headline = "Daily Three Focus (${pendingMvd.size} left)",
                summary = "Next essential habit: ${pendingMvd.first().e} ${pendingMvd.first().n}. Completing 3 habits locks in your streak.",
                suggestedActionLabel = "Log ${pendingMvd.first().n}",
                suggestedActionType = "log_habit"
            )
            dueItems.isNotEmpty() -> CopilotRecommendation(
                headline = "${dueItems.size} Feynman Cards Due",
                summary = "Quick active recall keeps memory retention high. First card due: ${dueItems.first().title}.",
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
                headline = "Sanctuary Balanced",
                summary = "Level ${XpAndStreakEngine.computeProgression(state.ev).level} • Streak ${state.dailyThreeStreak.cur}d. Reflect or review today's wins.",
                suggestedActionLabel = "Plan Tomorrow",
                suggestedActionType = "create_time_block"
            )
        }
    }

    fun answerOfflinePrompt(prompt: String, state: AppState, todayStr: String = DateTimeUtils.todayStr()): String {
        val q = prompt.trim().lowercase()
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
            id = "rs_$nowMs",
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
