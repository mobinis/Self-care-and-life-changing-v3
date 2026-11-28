package com.selfcarehero.nativeapp.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class AutomaticityPhase(val label: String) {
    UNSTARTED("Unstarted"),
    INITIATION("Initiation (1-18d)"),
    CONSOLIDATION("Consolidation (19-65d)"),
    ASYMPTOTIC("Asymptotic (66d+)")
}

data class HabitAutomaticityReport(
    val nodeId: String,
    val activeDays66: Int,
    val targetDays: Int = 66,
    val automaticityPct: Int,
    val adherence7dPct: Int,
    val adherence28dPct: Int,
    val currentStreakDays: Int,
    val phase: AutomaticityPhase,
    val singleMissResilient: Boolean,
    val scienceNote: String
)

data class AffectLabelOption(
    val id: String,
    val label: String,
    val regulationNote: String
)

data class CognitiveDistortionPattern(
    val id: String,
    val name: String,
    val regex: Regex,
    val explanation: String,
    val socraticQuestion: String,
    val reframeTemplate: String
)

data class ThoughtPatternMatch(
    val id: String,
    val name: String,
    val matchedPhrase: String,
    val explanation: String,
    val socraticQuestion: String,
    val suggestedReframeSnippet: String
)

data class RestorativeBreakRecommendation(
    val breakMinutes: Int,
    val urgency: String, // "light" | "moderate" | "essential"
    val title: String,
    val guidance: String,
    val citation: String
)

object HabitAutomaticityAndCbtEngine {

    /**
     * Lieberman et al. (2007, Psychological Science): Affect Labeling
     * Putting feelings into precise words dampens amygdala reactivity and activates
     * right ventrolateral prefrontal regulation within seconds.
     */
    val AFFECT_LABELS: List<AffectLabelOption> = listOf(
        AffectLabelOption("overwhelmed", "Overwhelmed", "Too many inputs competing for working memory right now."),
        AffectLabelOption("anxious", "Anxious", "Threat-prediction system scanning for uncertainty."),
        AffectLabelOption("frustrated", "Frustrated", "Goal progress hit unexpected friction or delay."),
        AffectLabelOption("discouraged", "Discouraged", "Energy feels low after a gap between effort and outcome."),
        AffectLabelOption("restless", "Restless", "Nervous system seeking stimulation or movement."),
        AffectLabelOption("uncertain", "Uncertain", "Next step is ambiguous; shrinking scope can help."),
        AffectLabelOption("steady", "Steady", "Grounded attention with manageable arousal."),
        AffectLabelOption("relieved", "Relieved", "Tension eased after releasing pressure or finishing a step.")
    )

    /**
     * Beck (1976) & Burns (1980) 8 Cognitive Distortion Pattern Classifiers.
     */
    val COGNITIVE_DISTORTION_PATTERNS: List<CognitiveDistortionPattern> = listOf(
        CognitiveDistortionPattern(
            id = "all-or-nothing",
            name = "All-or-Nothing Thinking",
            regex = Regex("\\b(completely ruined|total failure|totally ruined|always fail|never works|ruined everything|either perfect or|all or nothing|zero progress)\\b", RegexOption.IGNORE_CASE),
            explanation = "Treats partial progress or a single rough day as total failure.",
            socraticQuestion = "What part of today still held up cleanly, even at 30% capacity?",
            reframeTemplate = "Reframe: One imperfect session does not erase prior momentum; partial effort still counts."
        ),
        CognitiveDistortionPattern(
            id = "catastrophizing",
            name = "Catastrophizing",
            regex = Regex("\\b(disaster|catastrophe|end of the world|everything will collapse|never recover|worst case|unfixable|irreversible)\\b", RegexOption.IGNORE_CASE),
            explanation = "Magnifies a setback into an irreversible disaster.",
            socraticQuestion = "What is the most realistic, ordinary outcome 7 days from today?",
            reframeTemplate = "Reframe: This feels heavy right now, and most setbacks are temporary and solvable one step at a time."
        ),
        CognitiveDistortionPattern(
            id = "overgeneralization",
            name = "Overgeneralization",
            regex = Regex("\\b(always happens|every single time|never get it right|nothing ever goes|i always mess up|never change)\\b", RegexOption.IGNORE_CASE),
            explanation = "Turns one isolated event into a permanent rule about yourself.",
            socraticQuestion = "Can you recall one specific time this week or month when this did not happen?",
            reframeTemplate = "Reframe: This happened in one context today — it is a data point, not a permanent pattern."
        ),
        CognitiveDistortionPattern(
            id = "should-statements",
            name = "Should / Must Rigidity",
            regex = Regex("\\b(i should have|i must be|i ought to|should never feel|must always|have to be perfect)\\b", RegexOption.IGNORE_CASE),
            explanation = "Rigid demands generate shame instead of practical next adjustments.",
            socraticQuestion = "What would sound like a helpful preference rather than a harsh command?",
            reframeTemplate = "Reframe: Instead of rigid \"shoulds\", what small realistic adjustment fits my current energy?"
        ),
        CognitiveDistortionPattern(
            id = "mind-reading-fortune",
            name = "Mind Reading / Fortune Telling",
            regex = Regex("\\b(everyone thinks|they probably hate|people think i am|going to fail anyway|bound to fail|know it will go badly)\\b", RegexOption.IGNORE_CASE),
            explanation = "Assumes what others judge or predicts negative outcomes without direct evidence.",
            socraticQuestion = "What observable facts support this guess vs. what remains unverified?",
            reframeTemplate = "Reframe: I cannot verify others’ thoughts or future outcomes yet; I will test one grounded next step."
        ),
        CognitiveDistortionPattern(
            id = "mental-filtering",
            name = "Mental Filtering",
            regex = Regex("\\b(only notice what went wrong|doesn'?t count|only the mistake|can'?t see anything good|ignoring the rest)\\b", RegexOption.IGNORE_CASE),
            explanation = "Zooms exclusively onto a single flaw while filtering out completed wins.",
            socraticQuestion = "If a friend had your exact day, what positive effort would you point out to them?",
            reframeTemplate = "Reframe: One friction point sits alongside real effort I already put in today."
        ),
        CognitiveDistortionPattern(
            id = "emotional-reasoning",
            name = "Emotional Reasoning",
            regex = Regex("\\b(feel like a failure|feel useless therefore|because i feel anxious|feel behind so i am|since i feel exhausted)\\b", RegexOption.IGNORE_CASE),
            explanation = "Mistakes temporary mood signals (tiredness/anxiety) for objective facts.",
            socraticQuestion = "My nervous system feels strained — what objective facts remain true separately from that feeling?",
            reframeTemplate = "Reframe: Feeling drained or discouraged is an energy signal to recover, not proof about my capability."
        ),
        CognitiveDistortionPattern(
            id = "personalization",
            name = "Personalization / Self-Blame",
            regex = Regex("\\b(all my fault|blame myself entirely|i ruined it for everyone|my fault alone)\\b", RegexOption.IGNORE_CASE),
            explanation = "Takes 100% personal blame for outcomes influenced by external constraints or low energy.",
            socraticQuestion = "Which external factors or constraints were also present outside my direct control?",
            reframeTemplate = "Reframe: I own my next constructive step without carrying blame for every external variable."
        )
    )

    private fun isoToDayIndex(dateStr: String): Long? {
        return try {
            val clean = dateStr.take(10)
            LocalDate.parse(clean).toEpochDay()
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Computes Lally et al. (2010, European Journal of Social Psychology) 66-day habit automaticity metrics.
     * Parity with TypeScript computeHabitAutomaticity().
     */
    fun computeHabitAutomaticity(
        events: List<EventRecord>,
        nodeId: String,
        referenceDateStr: String = "2026-11-26"
    ): HabitAutomaticityReport {
        val refDay = isoToDayIndex(referenceDateStr) ?: (System.currentTimeMillis() / 86_400_000L)

        val uniqueDayIndices = mutableSetOf<Long>()
        for (ev in events) {
            if (ev.n != nodeId || ev.c <= 0) continue
            val dIdx = isoToDayIndex(ev.d)
            if (dIdx != null && dIdx <= refDay) {
                uniqueDayIndices.add(dIdx)
            }
        }

        var activeDays66 = 0
        var activeDays28 = 0
        var activeDays7 = 0

        for (offset in 0 until 66) {
            val day = refDay - offset
            if (uniqueDayIndices.contains(day)) {
                activeDays66++
                if (offset < 28) activeDays28++
                if (offset < 7) activeDays7++
            }
        }

        var currentStreakDays = 0
        val startOffset = when {
            uniqueDayIndices.contains(refDay) -> 0
            uniqueDayIndices.contains(refDay - 1) -> 1
            else -> -1
        }
        if (startOffset >= 0) {
            for (offset in startOffset until 365) {
                if (uniqueDayIndices.contains(refDay - offset)) {
                    currentStreakDays++
                } else {
                    break
                }
            }
        }

        val missedToday = !uniqueDayIndices.contains(refDay)
        val doneYesterday = uniqueDayIndices.contains(refDay - 1)
        val doneTwoDaysAgo = uniqueDayIndices.contains(refDay - 2)
        val missedOnlyYesterday = missedToday && !doneYesterday && doneTwoDaysAgo
        val singleMissResilient = (missedToday && doneYesterday) || missedOnlyYesterday

        val rawAsymptote = if (activeDays66 == 0) 0 else (100.0 * (1.0 - exp(-activeDays66 / 22.0))).roundToInt()
        val automaticityPct = rawAsymptote.coerceIn(0, 100)

        val phase = when {
            activeDays66 >= 66 -> AutomaticityPhase.ASYMPTOTIC
            activeDays66 >= 19 -> AutomaticityPhase.CONSOLIDATION
            activeDays66 >= 1 -> AutomaticityPhase.INITIATION
            else -> AutomaticityPhase.UNSTARTED
        }

        val scienceNote = when {
            missedOnlyYesterday -> "Missing 1 day does not reset habit automaticity (Lally et al., 2010). Resume gently today."
            phase == AutomaticityPhase.INITIATION -> "$activeDays66/66 repetitions logged. Early initiation focuses on lowering friction at the trigger cue."
            phase == AutomaticityPhase.CONSOLIDATION -> "$activeDays66/66 repetitions logged. Context-cue automaticity is steadily consolidating."
            phase == AutomaticityPhase.ASYMPTOTIC -> "66+ repetitions reached — behavior operates near automatic asymptotic efficiency."
            else -> "Start with one small cue-linked repetition to begin neural pathway formation."
        }

        return HabitAutomaticityReport(
            nodeId = nodeId,
            activeDays66 = activeDays66,
            targetDays = 66,
            automaticityPct = automaticityPct,
            adherence7dPct = ((activeDays7 / 7.0) * 100.0).roundToInt(),
            adherence28dPct = ((activeDays28 / 28.0) * 100.0).roundToInt(),
            currentStreakDays = currentStreakDays,
            phase = phase,
            singleMissResilient = singleMissResilient,
            scienceNote = scienceNote
        )
    }

    /**
     * Formats Gollwitzer & Sheeran (2006) Implementation Intention string.
     */
    fun formatImplementationIntention(
        cue: String,
        action: String,
        locationOrTime: String? = null
    ): String {
        val cleanCue = cue.trim().replace(Regex("^(if|when)\\s+", RegexOption.IGNORE_CASE), "").trim()
        val cleanAction = action.trim().replace(Regex("^then\\s+", RegexOption.IGNORE_CASE), "").trim()
        val cleanWhere = (locationOrTime ?: "").trim()

        if (cleanCue.isEmpty() && cleanWhere.isEmpty()) return ""
        val triggerPart = if (cleanWhere.isNotEmpty() && cleanCue.isNotEmpty()) "$cleanCue ($cleanWhere)" else cleanCue.ifEmpty { cleanWhere }
        if (cleanAction.isEmpty()) return "When $triggerPart"
        return "If $triggerPart -> Then $cleanAction"
    }

    /**
     * Analyzes private journal text locally against 8 CBT distortion patterns.
     */
    fun analyzeJournalThoughtPatterns(text: String?): List<ThoughtPatternMatch> {
        val clean = text?.trim().orEmpty()
        if (clean.length < 6) return emptyList()

        val matches = mutableListOf<ThoughtPatternMatch>()
        for (pattern in COGNITIVE_DISTORTION_PATTERNS) {
            val match = pattern.regex.find(clean)
            if (match != null) {
                matches.add(
                    ThoughtPatternMatch(
                        id = pattern.id,
                        name = pattern.name,
                        matchedPhrase = match.value,
                        explanation = pattern.explanation,
                        socraticQuestion = pattern.socraticQuestion,
                        suggestedReframeSnippet = pattern.reframeTemplate
                    )
                )
            }
        }
        return matches
    }

    /**
     * Formats Affect Labeling line (Lieberman et al. 2007) into journal text.
     */
    fun appendAffectLabelPrefix(currentText: String?, option: AffectLabelOption): String {
        val prefix = "Affect label: ${option.label} — "
        val trimmed = (currentText ?: "").trimStart()
        if (trimmed.startsWith("Affect label:")) {
            return trimmed.replace(Regex("^Affect label:\\s*[^—\\n]+—\\s*"), prefix)
        }
        return if (trimmed.isNotEmpty()) "$prefix$trimmed" else prefix
    }

    /**
     * Recommends restorative break proportional to focus session minutes (Kleitman 1963 / Ariga & Lleras 2011).
     */
    fun getRestorativeBreakRecommendation(minutesCompleted: Int): RestorativeBreakRecommendation {
        val mins = max(0, minutesCompleted)
        return when {
            mins >= 90 -> RestorativeBreakRecommendation(
                breakMinutes = 20,
                urgency = "essential",
                title = "20m Non-Screen Ultradian Recovery",
                guidance = "You exceeded a 90m ultradian crest. Step away from screens, hydrate, and walk or rest your eyes before the next cognitive sprint.",
                citation = "Kleitman (1963) Basic Rest-Activity Cycle"
            )
            mins >= 50 -> RestorativeBreakRecommendation(
                breakMinutes = 15,
                urgency = "moderate",
                title = "15m Physical & Visual Reset",
                guidance = "Stand up, look 20+ feet away to relax ocular accommodation, and stretch shoulders for 10–15 minutes.",
                citation = "Ariga & Lleras (2011) Vigilance Decrement Reset"
            )
            mins >= 20 -> RestorativeBreakRecommendation(
                breakMinutes = 5,
                urgency = "light",
                title = "5m Micro-Break & Posture Check",
                guidance = "Take two physiological sighs, roll your neck gently, and sip water before starting the next block.",
                citation = "Ariga & Lleras (2011) Brief Task-Switch Reset"
            )
            else -> RestorativeBreakRecommendation(
                breakMinutes = 2,
                urgency = "light",
                title = "2m Breath Reset",
                guidance = "Brief exhale-emphasized breathing clears residual task-switching friction.",
                citation = "Balban et al. (2023) Physiological Sigh"
            )
        }
    }
}
