package com.selfcarehero.nativeapp.domain

import java.util.Locale
import kotlinx.serialization.json.JsonPrimitive
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class DaySeason(
    val id: String,
    val title: String,
    val greeting: String,
    val poeticCue: String,
    val suggestedRitualLabel: String,
    val categoryKey: String
) {
    FIRST_LIGHT(
        id = "first_light",
        title = "First Light",
        greeting = "Gentle morning",
        poeticCue = "Lay one quiet cornerstone before the noise of the world wakes up.",
        suggestedRitualLabel = "Morning Intention",
        categoryKey = "joy"
    ),
    GOLDEN_HOUR(
        id = "golden_hour",
        title = "Golden Hour",
        greeting = "Warm midday",
        poeticCue = "Pause your shoulders, drink water, and honor what you already moved.",
        suggestedRitualLabel = "State Reset",
        categoryKey = "health"
    ),
    STEADY_TIDE(
        id = "steady_tide",
        title = "Steady Tide",
        greeting = "Easy afternoon",
        poeticCue = "Depth beats speed. One unhurried block carries more weight than five frantic tabs.",
        suggestedRitualLabel = "Thought Reframe",
        categoryKey = "deep-work"
    ),
    LANTERN_DUSK(
        id = "lantern_dusk",
        title = "Lantern Dusk",
        greeting = "Soft evening",
        poeticCue = "Set down unfinished loops gently—tomorrow is allowed to hold what remains.",
        suggestedRitualLabel = "Evening Shutdown",
        categoryKey = "rest"
    ),
    QUIET_HEARTH(
        id = "quiet_hearth",
        title = "Quiet Hearth",
        greeting = "Peaceful night",
        poeticCue = "Nothing left to prove tonight. You did enough to earn deep rest.",
        suggestedRitualLabel = "Evening Shutdown",
        categoryKey = "relationships"
    )
}

data class CairnStone(
    val id: String,
    val label: String,
    val subtitle: String,
    val categoryKey: String,
    val widthRatio: Float, // 0.36f..0.92f bottom stones wider
    val heightFactor: Float, // 0.85f..1.20f organic variety
    val tiltDeg: Float, // subtle organic river-stone tilt (-3.5..3.5)
    val glow: Boolean = false,
    val sourceKind: String = "foundation", // "habit" | "timeblock" | "kindness" | "reflect" | "relationship" | "foundation"
    val entityId: String = ""
)

data class TodayCairnStack(
    val stones: List<CairnStone>,
    val totalRealActs: Int,
    val hasWarmthGlow: Boolean,
    val caption: String
)

data class SdtNeedGauge(
    val id: String, // "autonomy" | "competence" | "relatedness"
    val label: String,
    val subtitle: String,
    val score: Int, // 0..100
    val categoryKey: String,
    val evidenceSummary: String,
    val refillPrompt: String
)

data class SdtNourishmentPulse(
    val gauges: List<SdtNeedGauge>,
    val lowestNeed: SdtNeedGauge,
    val whisper: String
)

data class StrengthProofItem(
    val id: String,
    val label: String,
    val count: Int,
    val categoryKey: String,
    val proofLine: String
)

data class CareCorrelationInsight(
    val id: String,
    val headline: String,
    val detail: String,
    val moodDelta: Double,
    val categoryKey: String
)

enum class CognitiveTrap(
    val id: String,
    val label: String,
    val gentleExplanation: String,
    val reframeHint: String,
    val categoryKey: String
) {
    ALL_OR_NOTHING(
        id = "all_or_nothing",
        label = "All-or-nothing",
        gentleExplanation = "Treating a partial effort as a total failure.",
        reframeHint = "What small 10% version still genuinely counted today?",
        categoryKey = "deep-work"
    ),
    SHOULD_RULE(
        id = "should_rule",
        label = "Harsh 'should'",
        gentleExplanation = "Holding yourself to an invisible, exhausting rulebook.",
        reframeHint = "If you traded 'I should' for 'I choose' or 'It helps to', what shifts?",
        categoryKey = "systems"
    ),
    CATASTROPHIZING(
        id = "catastrophizing",
        label = "Worst-case spiral",
        gentleExplanation = "Letting tired anxiety jump straight to the scariest outcome.",
        reframeHint = "What is the calmest, most likely next outcome this week?",
        categoryKey = "rest"
    ),
    DISCOUNTING_GOOD(
        id = "discounting_good",
        label = "Shrinking wins",
        gentleExplanation = "Brushing past your real care and quiet consistency.",
        reframeHint = "What proof from this week would a loyal friend point out?",
        categoryKey = "joy"
    ),
    MIND_READING(
        id = "mind_reading",
        label = "Assuming judgment",
        gentleExplanation = "Guessing someone is upset with you without clear evidence.",
        reframeHint = "What is a kinder, equally plausible explanation for their silence?",
        categoryKey = "relationships"
    ),
    EMOTIONAL_PROOF(
        id = "emotional_proof",
        label = "Feeling = fact",
        gentleExplanation = "Believing 'I feel behind' means 'I am failing as a person.'",
        reframeHint = "Feelings are weather passing through—what is actually true right now?",
        categoryKey = "health"
    )
}

data class ThoughtReframeDraft(
    val harshThought: String = "",
    val trap: CognitiveTrap = CognitiveTrap.ALL_OR_NOTHING,
    val groundedReframe: String = "",
    val beliefAfterPercent: Int = 70
)

data class ConversationStarter(
    val id: String,
    val tone: String,
    val message: String,
    val channelHint: String,
    val categoryKey: String
)

data class BreathingPhaseSpec(
    val label: String,
    val guidance: String,
    val targetScale: Float,
    val phaseIndex: Int // 0..3
)

/**
 * Deep pure-Kotlin psychological, relational, somatic, and living-cairn engine.
 * Zero Android dependencies; uses exact AppState / Models.kt fields verbatim.
 */
object SanctuaryDepthEngine {

    const val USER_SETTING_WEATHER_ID = "emotionalWeatherId"
    const val USER_SETTING_WEATHER_DATE = "emotionalWeatherDate"

    /**
     * Reads the single-source-of-truth Emotional Weather persisted inside AppState.userSettings.
     * Falls back cleanly to BREEZY when unset or from an earlier day.
     */
    fun readPersistedWeather(
        state: AppState,
        todayIso: String = DateTimeUtils.todayStr()
    ): EmotionalWeather {
        val rawDate = (state.userSettings?.get(USER_SETTING_WEATHER_DATE) as? JsonPrimitive)?.content
            ?: state.userSettings?.get(USER_SETTING_WEATHER_DATE)?.toString()?.removeSurrounding("\"")
        if (rawDate != null && rawDate.isNotBlank() && rawDate != todayIso) {
            return EmotionalWeather.BREEZY
        }
        val rawId = (state.userSettings?.get(USER_SETTING_WEATHER_ID) as? JsonPrimitive)?.content
            ?: state.userSettings?.get(USER_SETTING_WEATHER_ID)?.toString()?.removeSurrounding("\"")
        return SelfCarePsychologyEngine.resolveWeather(rawId)
    }

    fun hasWeatherCheckInToday(
        state: AppState,
        todayIso: String = DateTimeUtils.todayStr()
    ): Boolean {
        val rawDate = (state.userSettings?.get(USER_SETTING_WEATHER_DATE) as? JsonPrimitive)?.content
            ?: state.userSettings?.get(USER_SETTING_WEATHER_DATE)?.toString()?.removeSurrounding("\"")
        return rawDate == todayIso
    }

    fun buildEcosystemPulseSummary(
        state: AppState,
        todayIso: String = DateTimeUtils.todayStr(),
        hourOfDay: Int = 12
    ): String {
        val season = resolveDaySeason(hourOfDay)
        val weather = readPersistedWeather(state, todayIso)
        val stack = computeTodayCairnStack(state, todayIso)
        val sdt = computeSdtNourishmentPulse(state, todayIso)
        val graph = SelfCarePsychologyEngine.computeLifeEcosystemGraph(state, todayIso)
        val gaugeLine = sdt.gauges.joinToString(", ") { "${it.label}=${it.score}%" }
        return "DaySeason=${season.title}, InnerWeather=${weather.label}${if (hasWeatherCheckInToday(state, todayIso)) " (logged today)" else " (default)"}, CairnStones=${stack.totalRealActs}${if (stack.hasWarmthGlow) " (warmth glow)" else ""}, Needs=[$gaugeLine], QuietestNeed=${sdt.lowestNeed.label}, DueConnections=${graph.duePeopleCount}"
    }

    fun resolveDaySeason(hourOfDay: Int): DaySeason = when (hourOfDay) {
        in 5..10 -> DaySeason.FIRST_LIGHT
        in 11..13 -> DaySeason.GOLDEN_HOUR
        in 14..17 -> DaySeason.STEADY_TIDE
        in 18..21 -> DaySeason.LANTERN_DUSK
        else -> DaySeason.QUIET_HEARTH
    }

    /**
     * Converts REAL today activity across all hubs into a balanced organic stack of river stones.
     * Returns an honest foundation stone when the day is just starting.
     */
    fun computeTodayCairnStack(
        state: AppState,
        todayIso: String = DateTimeUtils.todayStr()
    ): TodayCairnStack {
        val raw = mutableListOf<CairnStone>()

        val todayEvents = state.ev.filter { it.d == todayIso }
        val nodesById = state.nodes.associateBy { it.id }

        // Group completed habits / practices by node id
        todayEvents.take(4).forEachIndexed { idx, ev ->
            val node = nodesById[ev.n]
            val title = node?.n?.takeIf { it.isNotBlank() } ?: "Daily practice"
            val cat = LifeToolkitEngine.inferHabitCategoryKey(node?.p ?: "", title)
            raw += CairnStone(
                id = "ev-${ev.n}-$idx",
                label = shortLabel(title, 18),
                subtitle = if (ev.x > 0) "Practice completed · +${ev.x} XP" else "Practice completed",
                categoryKey = cat,
                widthRatio = 0.78f,
                heightFactor = 1.0f,
                tiltDeg = 0f,
                sourceKind = "habit",
                entityId = ev.n
            )
        }

        // Completed time blocks today
        state.timeBlocks.orEmpty()
            .filter { it.date == todayIso && it.completed && it.title.isNotBlank() }
            .take(3)
            .forEach { blk ->
                raw += CairnStone(
                    id = "blk-${blk.id}",
                    label = shortLabel(blk.title, 18),
                    subtitle = "${max(5, blk.estimatedDurationMinutes)}m focus block finished",
                    categoryKey = blk.category.ifBlank { "deep-work" },
                    widthRatio = 0.72f,
                    heightFactor = 1.05f,
                    tiltDeg = 0f,
                    sourceKind = "timeblock",
                    entityId = blk.id
                )
            }

        // Kindness / good deeds today (adds golden warmth glow!)
        val todayDeeds = state.goodDeeds.filter { it.d == todayIso }
        val todayImpact = state.impactDeeds.filter { it.date == todayIso }
        val hasWarmth = todayDeeds.isNotEmpty() || todayImpact.isNotEmpty() ||
            state.jr.any { it.d == todayIso && it.g.any { t -> t.contains("compassion", true) || t.contains("kind", true) } }

        todayDeeds.take(2).forEach { deed ->
            raw += CairnStone(
                id = "deed-${deed.id}",
                label = shortLabel(deed.text.ifBlank { "Kind act" }, 18),
                subtitle = "Kindness · ${deed.target.ifBlank { "warmth" }}",
                categoryKey = "joy",
                widthRatio = 0.56f,
                heightFactor = 0.96f,
                tiltDeg = 0f,
                glow = true,
                sourceKind = "kindness",
                entityId = deed.id
            )
        }

        // Reflections saved today
        val todayJournals = state.jr.filter { it.d == todayIso }
        if (todayJournals.isNotEmpty()) {
            val isCompassion = todayJournals.any { it.g.any { t -> t.contains("compassion", true) || t.contains("reframe", true) } }
            raw += CairnStone(
                id = "jr-$todayIso",
                label = if (isCompassion) "Gentle reflection" else "Journal check-in",
                subtitle = "${todayJournals.size} saved reflection${if (todayJournals.size == 1) "" else "s"} today",
                categoryKey = "rest",
                widthRatio = 0.62f,
                heightFactor = 0.92f,
                tiltDeg = 0f,
                glow = isCompassion,
                sourceKind = "reflect",
                entityId = todayJournals.first().id
            )
        }

        // People checked in with today
        val checkedInToday = state.relationshipContacts.filter { it.lastCheckInDate == todayIso }
        checkedInToday.take(2).forEach { c ->
            raw += CairnStone(
                id = "rel-${c.id}",
                label = "Warmth · ${shortLabel(c.name, 12)}",
                subtitle = "Checked in today",
                categoryKey = "relationships",
                widthRatio = 0.58f,
                heightFactor = 0.95f,
                tiltDeg = 0f,
                glow = true,
                sourceKind = "relationship",
                entityId = c.id
            )
        }

        val capped = raw.take(8)
        if (capped.isEmpty()) {
            val seed = CairnStone(
                id = "foundation",
                label = "Fresh foundation",
                subtitle = "Your first stone is waiting whenever you are ready.",
                categoryKey = "systems",
                widthRatio = 0.80f,
                heightFactor = 1.0f,
                tiltDeg = 0f
            )
            return TodayCairnStack(
                stones = listOf(seed),
                totalRealActs = 0,
                hasWarmthGlow = false,
                caption = "Quiet ground. One tiny act—even a breath or kind thought—places your first stone."
            )
        }

        // Arrange bottom-up so widest stones anchor the base and top stones feel light & organic
        val sortedByCategoryAnchor = capped.sortedBy { s ->
            when (s.categoryKey) {
                "health", "systems" -> 0
                "deep-work", "learning" -> 1
                "rest" -> 2
                "relationships" -> 3
                "joy" -> 4
                else -> 2
            }
        }
        val n = sortedByCategoryAnchor.size
        val balanced = sortedByCategoryAnchor.mapIndexed { idx, stone ->
            val progress = if (n == 1) 0.25f else idx.toFloat() / (n - 1).toFloat()
            val width = (0.86f - progress * 0.42f).coerceIn(0.40f, 0.88f)
            val tilt = when (idx % 4) {
                0 -> -1.4f
                1 -> 1.8f
                2 -> -2.1f
                else -> 1.2f
            }
            val hFactor = if (idx == n - 1) 0.92f else 0.96f + (idx % 3) * 0.08f
            stone.copy(widthRatio = width, tiltDeg = tilt, heightFactor = hFactor)
        }

        val totalActs = todayEvents.size +
            state.timeBlocks.orEmpty().count { it.date == todayIso && it.completed } +
            todayDeeds.size + todayImpact.size + todayJournals.size + checkedInToday.size

        val caption = when {
            hasWarmthGlow && totalActs >= 4 -> "Balanced & glowing—you paired steady craft with real kindness today."
            hasWarmthGlow -> "Your stack carries golden warmth from caring for yourself or someone else."
            totalActs >= 4 -> "Steady balance today. Add one small pause or kind word to crown the stack."
            else -> "Every quiet stone counts. No rushing required."
        }

        return TodayCairnStack(
            stones = balanced,
            totalRealActs = totalActs,
            hasWarmthGlow = hasWarmthGlow,
            caption = caption
        )
    }

    /**
     * Self-Determination Theory (Deci & Ryan) 3-need fulfillment check mined from the last 7 days
     * of real AppState: Autonomy (rest/reflection/boundaries), Competence (craft/learning/systems),
     * and Relatedness (people/kindness).
     */
    fun computeSdtNourishmentPulse(
        state: AppState,
        todayIso: String = DateTimeUtils.todayStr()
    ): SdtNourishmentPulse {
        val recentDates = (0 until 7).map { offset ->
            runCatching { DateTimeUtils.addDays(todayIso, -offset) }.getOrDefault(todayIso)
        }.toSet()

        val recentJournals = state.jr.count { it.d in recentDates }
        val restBlocks = state.timeBlocks.orEmpty().count {
            it.completed && it.date in recentDates &&
                (it.category == "rest" || it.category == "health")
        }
        val activeSystems = state.systems.orEmpty().count { it.status == "active" }
        val autonomyScore = min(100, 18 + recentJournals * 15 + restBlocks * 18 + activeSystems * 8)

        val recentEvents = state.ev.count { it.d in recentDates }
        val craftBlocks = state.timeBlocks.orEmpty().count {
            it.completed && it.date in recentDates &&
                (it.category == "deep-work" || it.category == "learning" || it.category == "systems")
        }
        val learnedCount = state.learnedItems.orEmpty().size
        val competenceScore = min(100, 16 + recentEvents * 8 + craftBlocks * 16 + min(20, learnedCount * 5))

        val recentDeeds = state.goodDeeds.count { it.d in recentDates } +
            state.impactDeeds.count { it.date in recentDates }
        val recentCheckIns = state.relationshipContacts.count { it.lastCheckInDate in recentDates }
        val relatednessScore = min(100, 14 + recentDeeds * 22 + recentCheckIns * 24)

        val gauges = listOf(
            SdtNeedGauge(
                id = "autonomy",
                label = "Autonomy & Rest",
                subtitle = "Freedom to pause & breathe",
                score = autonomyScore,
                categoryKey = "rest",
                evidenceSummary = "$recentJournals reflections · $restBlocks rest/health blocks (7d)",
                refillPrompt = "Take a 3-minute State Reset or write one honest line in Reflect."
            ),
            SdtNeedGauge(
                id = "competence",
                label = "Competence & Craft",
                subtitle = "Keeping gentle promises",
                score = competenceScore,
                categoryKey = "deep-work",
                evidenceSummary = "$recentEvents practices · $craftBlocks focus blocks (7d)",
                refillPrompt = "Complete one tiny 15-minute focus stone—small finishes build trust."
            ),
            SdtNeedGauge(
                id = "relatedness",
                label = "Relatedness & Warmth",
                subtitle = "Feeling seen & connected",
                score = relatednessScore,
                categoryKey = "relationships",
                evidenceSummary = "$recentCheckIns check-ins · $recentDeeds kind acts (7d)",
                refillPrompt = "Send a low-pressure hello to one person who crosses your mind."
            )
        )

        val lowest = gauges.minByOrNull { it.score } ?: gauges.first()
        val whisper = when {
            gauges.all { it.score >= 70 } -> "All three core human needs are warmly nourished this week."
            lowest.id == "autonomy" -> "Autonomy & Rest looks quietest—protect a slice of unhurried space today."
            lowest.id == "competence" -> "Competence wants a small win—choose one gentle, finishable stone."
            else -> "Relatedness looks soft—even one short warm message refills belonging."
        }
        return SdtNourishmentPulse(gauges = gauges, lowestNeed = lowest, whisper = whisper)
    }

    /**
     * Behavioral Self-Worth & Strength Mirror mined from real AppState history.
     * Gives concrete, non-cheesy evidence against impostor syndrome and self-doubt.
     */
    fun computeStrengthMirror(state: AppState): List<StrengthProofItem> {
        val totalCheckIns = state.ev.size
        val streakDays = state.dailyThreeStreak.cur
        val totalKind = state.goodDeeds.size + state.impactDeeds.size +
            state.relationshipContacts.sumOf { it.totalCheckIns }
        val totalLearning = state.learnedItems.orEmpty().size +
            state.courses.orEmpty().sumOf { c -> c.modules.sumOf { m -> m.lessons.count { it.completed } } }
        val totalReflections = state.jr.size
        val reframes = state.jr.count { it.g.any { t -> t.contains("reframe", true) || t.contains("compassion", true) } }
        val completedBlocks = state.timeBlocks.orEmpty().count { it.completed }

        return listOf(
            StrengthProofItem(
                id = "consistency",
                label = "Consistency",
                count = totalCheckIns + completedBlocks,
                categoryKey = "systems",
                proofLine = if (streakDays > 0) {
                    "$streakDays-day rhythm · $totalCheckIns practices & $completedBlocks blocks kept"
                } else {
                    "$totalCheckIns recorded practices & $completedBlocks completed blocks"
                }
            ),
            StrengthProofItem(
                id = "kindness",
                label = "Warmth & Kindness",
                count = totalKind,
                categoryKey = "relationships",
                proofLine = "$totalKind moments of care, check-ins, and good deeds saved"
            ),
            StrengthProofItem(
                id = "curiosity",
                label = "Curiosity",
                count = totalLearning,
                categoryKey = "learning",
                proofLine = "$totalLearning insights and course lessons actively absorbed"
            ),
            StrengthProofItem(
                id = "presence",
                label = "Self-Awareness",
                count = totalReflections,
                categoryKey = "rest",
                proofLine = "$totalReflections honest reflections & check-ins kept private"
            ),
            StrengthProofItem(
                id = "courage",
                label = "Emotional Courage",
                count = reframes,
                categoryKey = "joy",
                proofLine = if (reframes > 0) {
                    "$reframes times you met hard moments with compassion & reframing"
                } else {
                    "Ready whenever you pause to reframe a tough thought kindly"
                }
            )
        )
    }

    /**
     * Computes real, honest mood-vs-care correlations from AppState.
     * Never invents correlations when sample size is too small.
     */
    fun computeCareCorrelations(state: AppState): List<CareCorrelationInsight> {
        val moodByDate = state.jr.groupBy { it.d }
            .mapValues { (_, list) -> list.map { it.m.toDouble() }.average() }
        if (moodByDate.size < 2) return emptyList()

        val insights = mutableListOf<CareCorrelationInsight>()
        val allDates = moodByDate.keys

        fun compareCondition(
            id: String,
            label: String,
            catKey: String,
            positiveDates: Set<String>
        ) {
            val pos = allDates.filter { it in positiveDates }.mapNotNull { moodByDate[it] }
            val neg = allDates.filter { it !in positiveDates }.mapNotNull { moodByDate[it] }
            if (pos.isEmpty() || neg.isEmpty()) return
            val delta = pos.average() - neg.average()
            if (kotlin.math.abs(delta) < 0.15) return
            val sign = if (delta >= 0) "+" else ""
            val rounded = ((delta * 10.0).roundToInt()) / 10.0
            insights += CareCorrelationInsight(
                id = id,
                headline = "$label · ${sign}${rounded} mood",
                detail = "Avg ${((pos.average() * 10).roundToInt()) / 10.0}/5 on days with $label (${pos.size}d) vs ${((neg.average() * 10).roundToInt()) / 10.0}/5 otherwise (${neg.size}d).",
                moodDelta = rounded,
                categoryKey = catKey
            )
        }

        val kindDates = (state.goodDeeds.map { it.d } + state.impactDeeds.map { it.date }).toSet()
        compareCondition("kindness", "Kindness days", "joy", kindDates)

        val focusDates = state.timeBlocks.orEmpty().filter { it.completed }.map { it.date }.toSet()
        compareCondition("focus", "Completed focus block", "deep-work", focusDates)

        val connDates = state.relationshipContacts.map { it.lastCheckInDate }.filter { it.isNotBlank() }.toSet()
        compareCondition("connection", "Connection days", "relationships", connDates)

        val practiceDates = state.ev.map { it.d }.toSet()
        compareCondition("practice", "Daily practice days", "health", practiceDates)

        return insights.sortedByDescending { it.moodDelta }
    }

    fun buildThoughtReframeEntry(draft: ThoughtReframeDraft): String {
        val harsh = draft.harshThought.trim().ifBlank { "I noticed my inner critic getting loud today." }
        val reframe = draft.groundedReframe.trim().ifBlank { draft.trap.reframeHint }
        return listOf(
            "Thought Reframe (${draft.trap.label})",
            "Heavy thought: \"$harsh\"",
            "Pattern noticed: ${draft.trap.gentleExplanation}",
            "Grounded view: $reframe",
            "How true the kinder thought feels: ${draft.beliefAfterPercent.coerceIn(0, 100)}%"
        ).joinToString("\n")
    }

    fun buildConversationStarters(contact: RelationshipContact): List<ConversationStarter> {
        val name = contact.name.trim().ifBlank { "friend" }
        val type = contact.relationshipType.trim().lowercase(Locale.ROOT)
        val ch = contact.preferredChannel.ifBlank { "message" }

        val checkInMsg = when (type) {
            "family" -> "Thinking of you today, $name. No rush to reply—just wanted to send love and hear one small thing that made you smile this week."
            "partner" -> "Hey $name, just pausing to say I appreciate you. How is your energy feeling today—want quiet company or a cozy walk later?"
            "mentor" -> "Hi $name, I was reflecting on something you shared earlier and wanted to say thank you again. Hope your week is going smoothly."
            "colleague", "work" -> "Hi $name—hope your week is treating you kindly. Just checking in briefly with no agenda beyond saying hello."
            else -> "Hey $name, you crossed my mind today! No pressure to reply fast—just wanted to send a warm hello and hope life feels gentle this week."
        }

        return listOf(
            ConversationStarter(
                id = "warm-hello",
                tone = "Warm hello",
                message = checkInMsg,
                channelHint = ch,
                categoryKey = "relationships"
            ),
            ConversationStarter(
                id = "gratitude",
                tone = "Share gratitude",
                message = "Random note of appreciation, $name: I am really glad to have you in my corner. Thank you for being you.",
                channelHint = "text",
                categoryKey = "joy"
            ),
            ConversationStarter(
                id = "low-pressure",
                tone = "Low-pressure reconnect",
                message = "Hi $name! Zero guilt about how long it's been—sending a little wave and an open door whenever you feel like catching up.",
                channelHint = "text",
                categoryKey = "rest"
            ),
            ConversationStarter(
                id = "quick-invite",
                tone = "Tiny hangout",
                message = "Hey $name, want to grab a 20-minute coffee or voice catch-up sometime soon? Totally flexible whenever works best for you.",
                channelHint = "call",
                categoryKey = "health"
            )
        )
    }

    fun collectOpenTodayBlocks(
        state: AppState,
        todayIso: String = DateTimeUtils.todayStr()
    ): List<TimeBlockTask> = state.timeBlocks.orEmpty()
        .filter { it.date == todayIso && !it.completed && it.title.isNotBlank() }

    fun buildEveningShutdownEntry(
        gratitudes: List<String>,
        carriedTitles: List<String>,
        releasedTitles: List<String>,
        closingIntention: String
    ): String {
        val cleanGrat = gratitudes.map { it.trim() }.filter { it.isNotEmpty() }
        val lines = mutableListOf("Evening Shutdown & Permission to Rest")
        if (cleanGrat.isNotEmpty()) {
            lines += "Small moments I am keeping:"
            cleanGrat.forEach { lines += "• $it" }
        }
        if (carriedTitles.isNotEmpty()) {
            lines += "Gently carried to tomorrow: ${carriedTitles.joinToString(", ")}"
        }
        if (releasedTitles.isNotEmpty()) {
            lines += "Released with grace: ${releasedTitles.joinToString(", ")}"
        }
        val note = closingIntention.trim().ifBlank { "I did enough for today. Rest is part of the work." }
        lines += "Closing note: $note"
        return lines.joinToString("\n")
    }

    /**
     * 4-4-4-4 box breathing phase spec keyed by elapsed seconds (0..∞).
     */
    fun breathingPhaseAtSecond(elapsedSeconds: Int): BreathingPhaseSpec {
        val sec = max(0, elapsedSeconds) % 16
        return when (sec) {
            in 0..3 -> BreathingPhaseSpec("Inhale gently", "Soft belly breath in (${4 - sec}s)", 1.0f, 0)
            in 4..7 -> BreathingPhaseSpec("Hold softly", "Rest at the top, unclench jaw (${8 - sec}s)", 1.0f, 1)
            in 8..11 -> BreathingPhaseSpec("Exhale slowly", "Let shoulders drop (${12 - sec}s)", 0.56f, 2)
            else -> BreathingPhaseSpec("Quiet pause", "Feel grounded & safe (${16 - sec}s)", 0.56f, 3)
        }
    }

    private fun shortLabel(raw: String, maxLen: Int): String {
        val clean = raw.trim()
        return if (clean.length <= maxLen) clean else "${clean.take(maxLen - 1).trim()}…"
    }
}
