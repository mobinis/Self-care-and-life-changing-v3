package com.selfcarehero.nativeapp.domain

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

enum class ToolkitTab(val id: String, val label: String) {
    DUMP("dump", "Brain Dump"),
    MATRIX("matrix", "2×2 Sort"),
    RESET("reset", "State Reset"),
    DECIDE("decide", "Decide"),
    COMPASSION("compassion", "Kindness"),
    BOUNDARIES("boundaries", "Boundaries")
}

enum class MatrixQuadrant(
    val id: String,
    val title: String,
    val hint: String,
    val categoryKey: String,
    val actionLabel: String
) {
    DO("do", "Do now", "Urgent & meaningful", "deep-work", "Slot"),
    SCHEDULE("schedule", "Schedule", "Important, protect time", "health", "Inbox"),
    BATCH("batch", "Batch later", "Low-energy admin", "systems", "Inbox"),
    DROP("drop", "Let go", "Release the noise", "rest", "Clear")
}

data class MatrixItem(
    val id: String,
    val text: String,
    val quadrant: MatrixQuadrant
)

data class ResetPreset(
    val id: String,
    val mood: String,
    val subtitle: String,
    val minutes: Int,
    val category: String,
    val steps: List<String>
)

data class DecisionCriterion(
    val id: String,
    val label: String,
    val weight: Double
)

data class InferredBlockMeta(
    val category: String,
    val energy: String,
    val durationMinutes: Int
)

data class DecisionResult(
    val totalA: Double,
    val totalB: Double,
    val pctA: Int,
    val isNearTie: Boolean,
    val winnerLabel: String
)

/**
 * Pure offline Life Toolkit engine ported verbatim from the Cairn web studio RealLifeToolkit.
 * Zero Android dependencies so every helper is deterministically unit-testable on the JVM.
 */
object LifeToolkitEngine {

    private val LEADING_BULLET_REGEX = Regex("^[-*•\\d.)\\s]+")
    private val HEALTH_REGEX = Regex("walk|gym|run|stretch|water|meal|workout|yoga|mobility")
    private val LEARNING_REGEX = Regex("read|study|learn|course|review|notes|feynman|book")
    private val RELATIONSHIPS_REGEX = Regex("call|text|email|friend|mom|dad|family|thank|gift|check.?in")
    private val REST_REGEX = Regex("nap|rest|journal|reflect|wind|sleep|meditat|breath")
    private val SYSTEMS_REGEX = Regex("plan|budget|clean|organize|tidy|admin|pay|taxes|invoice")

    val RESET_PRESETS: List<ResetPreset> = listOf(
        ResetPreset(
            id = "scattered",
            mood = "Scattered",
            subtitle = "Too many open loops",
            minutes = 3,
            category = "systems",
            steps = listOf(
                "Close every tab except one single scratch note.",
                "Write the 3 loudest thoughts pulling at your attention.",
                "Pick ONE 15-minute next physical action and hide the other two."
            )
        ),
        ResetPreset(
            id = "foggy",
            mood = "Foggy",
            subtitle = "Low mental clarity",
            minutes = 4,
            category = "health",
            steps = listOf(
                "Stand up, drink a full glass of cool water.",
                "Look toward the furthest horizon or window for 30 seconds.",
                "Roll shoulders slowly and take 10 crisp nasal breaths."
            )
        ),
        ResetPreset(
            id = "wired",
            mood = "Wired",
            subtitle = "Tense or rushing",
            minutes = 3,
            category = "rest",
            steps = listOf(
                "Drop your jaw and soften the space between your brows.",
                "Do 5 physiological sighs (double inhale nose, long slow exhale).",
                "Lower your work pace by 20% for the next block."
            )
        ),
        ResetPreset(
            id = "heavy",
            mood = "Heavy",
            subtitle = "Stuck or resisting",
            minutes = 2,
            category = "relationships",
            steps = listOf(
                "Name the feeling neutrally: \"Starting feels heavy right now.\"",
                "Shrink the target to an embarrassingly easy 5-minute version.",
                "Promise yourself permission to stop after the timer chimes."
            )
        ),
        ResetPreset(
            id = "steady",
            mood = "Steady",
            subtitle = "Ready to deepen",
            minutes = 2,
            category = "deep-work",
            steps = listOf(
                "Silence notifications for the next focus sprint.",
                "State the exact finished artifact you want to hold in 45 minutes.",
                "Place one hand on desk, exhale, and begin immediately."
            )
        )
    )

    val DECISION_CRITERIA: List<DecisionCriterion> = listOf(
        DecisionCriterion("energy", "Energy & joy", 1.0),
        DecisionCriterion("growth", "Long-term growth", 1.3),
        DecisionCriterion("values", "Fits my values", 1.2),
        DecisionCriterion("reversible", "Easy to adjust later", 0.9)
    )

    fun defaultMatrixItems(): List<MatrixItem> = listOf(
        MatrixItem("mx-1", "Finish today's single highest-leverage deliverable", MatrixQuadrant.DO),
        MatrixItem("mx-2", "Block 45m for strategic weekly planning", MatrixQuadrant.SCHEDULE),
        MatrixItem("mx-3", "Batch quick messages after lunch dip", MatrixQuadrant.BATCH)
    )

    fun defaultScoresA(): Map<String, Int> = mapOf(
        "energy" to 4,
        "growth" to 4,
        "values" to 4,
        "reversible" to 3
    )

    fun defaultScoresB(): Map<String, Int> = mapOf(
        "energy" to 3,
        "growth" to 3,
        "values" to 4,
        "reversible" to 5
    )

    fun parseBrainDumpLines(rawText: String, maxLines: Int = 12): List<String> =
        rawText
            .split('\n')
            .map { it.replace(LEADING_BULLET_REGEX, "").trim() }
            .filter { it.isNotEmpty() }
            .take(max(1, maxLines))

    fun inferQuickBlockMeta(line: String): InferredBlockMeta {
        val lower = line.lowercase(Locale.ROOT)
        return when {
            HEALTH_REGEX.containsMatchIn(lower) -> InferredBlockMeta("health", "calm", 30)
            LEARNING_REGEX.containsMatchIn(lower) -> InferredBlockMeta("learning", "steady", 30)
            RELATIONSHIPS_REGEX.containsMatchIn(lower) -> InferredBlockMeta("relationships", "calm", 20)
            REST_REGEX.containsMatchIn(lower) -> InferredBlockMeta("rest", "calm", 20)
            SYSTEMS_REGEX.containsMatchIn(lower) -> InferredBlockMeta("systems", "steady", 25)
            else -> InferredBlockMeta("deep-work", "deep", 45)
        }
    }

    fun inferHabitCategoryKey(pillar: String?, name: String?): String {
        val hay = "${pillar.orEmpty()} ${name.orEmpty()}".lowercase(Locale.ROOT)
        return when {
            Regex("body|health|walk|mobility|daylight|hydration|workout|sleep|gym").containsMatchIn(hay) -> "health"
            Regex("learn|feynman|study|read|book|recall|mindmap").containsMatchIn(hay) -> "learning"
            Regex("people|relationship|check-in|warm|social|family|care").containsMatchIn(hay) -> "relationships"
            Regex("rest|evening|shutdown|journal|wind|calm|breath").containsMatchIn(hay) -> "rest"
            Regex("work|craft|deep|focus|sprint|project").containsMatchIn(hay) -> "deep-work"
            else -> "systems"
        }
    }

    fun computeDecisionResult(
        optA: String,
        optB: String,
        scoresA: Map<String, Int>,
        scoresB: Map<String, Int>
    ): DecisionResult {
        val totalA = DECISION_CRITERIA.sumOf { c -> (scoresA[c.id] ?: 3).coerceIn(1, 5) * c.weight }
        val totalB = DECISION_CRITERIA.sumOf { c -> (scoresB[c.id] ?: 3).coerceIn(1, 5) * c.weight }
        val denom = max(1.0, totalA + totalB)
        val pctA = ((totalA / denom) * 100.0).roundToInt().coerceIn(0, 100)
        val isNearTie = abs(totalA - totalB) < 0.5
        val cleanA = optA.trim().ifBlank { "Option A" }
        val cleanB = optB.trim().ifBlank { "Option B" }
        val winnerLabel = when {
            isNearTie -> "Near tie — run a small 48h test"
            totalA > totalB -> cleanA
            else -> cleanB
        }
        return DecisionResult(
            totalA = totalA,
            totalB = totalB,
            pctA = pctA,
            isNearTie = isNearTie,
            winnerLabel = winnerLabel
        )
    }

    fun formatDecisionJournalText(
        question: String,
        optA: String,
        optB: String,
        result: DecisionResult
    ): String {
        val cleanA = optA.trim().ifBlank { "Option A" }
        val cleanB = optB.trim().ifBlank { "Option B" }
        val cleanQuestion = question.trim().ifBlank { "$cleanA vs $cleanB" }
        val aFmt = String.format(Locale.US, "%.1f", result.totalA)
        val bFmt = String.format(Locale.US, "%.1f", result.totalB)
        return "Decision check: \"$cleanQuestion\" — $cleanA ($aFmt) vs $cleanB ($bFmt). Leaning: ${result.winnerLabel}."
    }

    fun planBrainDumpCaptures(
        lines: List<String>,
        existingTasks: List<TimeBlockTask>,
        autoSlot: Boolean,
        todayStr: String,
        nowMinutes: Int,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<List<TimeBlockTask>, Int> {
        var runningTasks = existingTasks
        var scheduledCount = 0
        lines.forEachIndexed { idx, line ->
            val meta = inferQuickBlockMeta(line)
            val input = QuickCreateBlockInput(
                title = line,
                date = todayStr,
                durationMinutes = meta.durationMinutes,
                placement = if (autoSlot) QuickPlacement.NEXT_FREE else QuickPlacement.UNSCHEDULED,
                category = meta.category,
                energy = meta.energy,
                reminderEnabled = autoSlot
            )
            val createdRes = TimeBlockLifecycleEngine.createTimeBlockTask(
                existingTasks = runningTasks,
                input = input,
                todayStr = todayStr,
                nowMinutes = nowMinutes,
                nowMs = nowMs + idx
            )
            runningTasks = createdRes.tasks
            if (createdRes.created.inTimeline) {
                scheduledCount++
            }
        }
        return runningTasks to scheduledCount
    }
}
