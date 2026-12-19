package com.selfcarehero.nativeapp.domain

import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

enum class EmotionalWeather(
    val id: String,
    val label: String,
    val shortNote: String,
    val affirmation: String,
    val gentleAction: String,
    val suggestedTab: ToolkitTab,
    val suggestLowEnergy: Boolean,
    val categoryKey: String
) {
    SUNNY(
        id = "sunny",
        label = "Sunny",
        shortNote = "Clear & energized",
        affirmation = "Use today's brightness on what genuinely lights you up—and save a warm slice for rest.",
        gentleAction = "Pick one meaningful craft block and share a kind note with someone you appreciate.",
        suggestedTab = ToolkitTab.MATRIX,
        suggestLowEnergy = false,
        categoryKey = "joy"
    ),
    BREEZY(
        id = "breezy",
        label = "Breezy",
        shortNote = "Steady & curious",
        affirmation = "Small, consistent stones build taller towers than rushed leaps. You are right on pace.",
        gentleAction = "Move one steady step forward, then step outside for five minutes of sky.",
        suggestedTab = ToolkitTab.DECIDE,
        suggestLowEnergy = false,
        categoryKey = "systems"
    ),
    CLOUDY(
        id = "cloudy",
        label = "Cloudy",
        shortNote = "Scattered or foggy",
        affirmation = "Fog is weather, not who you are. Clearing one tiny open loop brings the sunlight back.",
        gentleAction = "Empty your thoughts into a calm brain dump and protect just one 20-minute focus block.",
        suggestedTab = ToolkitTab.DUMP,
        suggestLowEnergy = false,
        categoryKey = "learning"
    ),
    RAINY(
        id = "rainy",
        label = "Rainy",
        shortNote = "Low battery or heavy",
        affirmation = "Even forests need rainy days to grow. Shrinking today's list is wisdom, never failure.",
        gentleAction = "Try Low-Energy Mode, sip something warm, and take a 2-minute state reset.",
        suggestedTab = ToolkitTab.RESET,
        suggestLowEnergy = true,
        categoryKey = "health"
    ),
    TENDER(
        id = "tender",
        label = "Tender",
        shortNote = "Sensitive or stretched",
        affirmation = "You deserve the exact same patience, softness, and fierce kindness you offer a dear friend.",
        gentleAction = "Take a 3-step self-compassion pause or pull a real win from your Pocket Jar.",
        suggestedTab = ToolkitTab.COMPASSION,
        suggestLowEnergy = true,
        categoryKey = "relationships"
    )
}

data class SelfCompassionDraft(
    val moment: String = "",
    val humanTruth: String = "",
    val kindWords: String = ""
)

data class BoundaryScript(
    val id: String,
    val title: String,
    val situation: String,
    val script: String,
    val gentleTip: String,
    val categoryKey: String
)

data class PocketWinItem(
    val id: String,
    val source: String, // "journal" | "deed" | "block" | "learning" | "affirmation"
    val label: String,
    val detail: String,
    val date: String = "",
    val categoryKey: String = "joy"
)

enum class EcosystemNodeKind {
    SELF,
    PERSON,
    SYSTEM,
    DOMAIN,
    HABIT,
    WISDOM
}

data class EcosystemGraphNode(
    val id: String,
    val entityId: String,
    val kind: EcosystemNodeKind,
    val label: String,
    val subtitle: String,
    val categoryKey: String,
    val nx: Float, // normalized 0..1 coordinates inside canvas
    val ny: Float,
    val statusNote: String,
    val isDue: Boolean = false
)

data class EcosystemGraphEdge(
    val id: String,
    val fromId: String,
    val toId: String,
    val relation: String,
    val strength: Float = 1f
)

data class LifeEcosystemGraph(
    val nodes: List<EcosystemGraphNode>,
    val edges: List<EcosystemGraphEdge>,
    val duePeopleCount: Int,
    val primaryDuePerson: RelationshipContact?
)

/**
 * Pure Kotlin psychology, self-compassion, interpersonal boundary, pocket wins,
 * and living ecosystem constellation engine. Zero Android dependencies.
 * Matches AppState / Models.kt field names verbatim.
 */
object SelfCarePsychologyEngine {

    val COMMON_HUMANITY_REMINDERS: List<String> = listOf(
        "Anyone carrying this much would feel tired or stretched right now.",
        "Imperfection and slow seasons are part of every human life.",
        "Struggling with this step does not erase how far I have already come.",
        "Rest and care are allowed before everything is finished."
    )

    val BOUNDARY_SCRIPTS: List<BoundaryScript> = listOf(
        BoundaryScript(
            id = "no-kindly",
            title = "Say no kindly",
            situation = "When your plate is already full",
            script = "Thank you for thinking of me—I really appreciate it. My energy is spoken for this week, so I need to pass so I can show up well for what I already promised.",
            gentleTip = "A warm no protects a wholehearted yes later.",
            categoryKey = "deep-work"
        ),
        BoundaryScript(
            id = "ask-space",
            title = "Ask for quiet space",
            situation = "When you feel overstimulated or stretched",
            script = "I care about staying connected with you, and right now my mind is a bit noisy. I am going to take 30 quiet minutes to reset, and then I will be glad to talk.",
            gentleTip = "Naming a return time helps both people feel safe.",
            categoryKey = "rest"
        ),
        BoundaryScript(
            id = "reach-after-silence",
            title = "Reconnect after distance",
            situation = "When you have been quiet for a while",
            script = "Hey—you crossed my mind today and I realized it has been a little while. No pressure to reply fast, just wanted to send a warm hello and hope your week feels kind.",
            gentleTip = "Warmth beats guilt. Most friends are simply glad to hear from you.",
            categoryKey = "relationships"
        ),
        BoundaryScript(
            id = "receive-praise",
            title = "Receive appreciation",
            situation = "When someone compliments your effort",
            script = "Thank you, that means a lot to hear. I put genuine care into it, so I am glad it came through.",
            gentleTip = "Let a good word land for two full breaths before changing the subject.",
            categoryKey = "joy"
        )
    )

    private val COZY_FALLBACK_WINS: List<PocketWinItem> = listOf(
        PocketWinItem(
            id = "aff-1",
            source = "affirmation",
            label = "Quiet reminder",
            detail = "You have quietly survived every hard day that once felt impossible.",
            categoryKey = "joy"
        ),
        PocketWinItem(
            id = "aff-2",
            source = "affirmation",
            label = "Self-worth note",
            detail = "You do not have to earn rest through exhaustion. Care belongs in the middle of the journey.",
            categoryKey = "relationships"
        ),
        PocketWinItem(
            id = "aff-3",
            source = "affirmation",
            label = "Steady truth",
            detail = "Showing up gently for five minutes counts more than waiting endlessly for a perfect hour.",
            categoryKey = "health"
        )
    )

    fun resolveWeather(id: String?): EmotionalWeather {
        val clean = id?.trim()?.lowercase(Locale.ROOT).orEmpty()
        return EmotionalWeather.entries.firstOrNull { it.id == clean } ?: EmotionalWeather.BREEZY
    }

    fun buildSelfCompassionLetter(draft: SelfCompassionDraft): String {
        val moment = draft.moment.trim().ifBlank { "things feel a little heavier than I expected today" }
        val human = draft.humanTruth.trim().ifBlank { COMMON_HUMANITY_REMINDERS.first() }
        val kind = draft.kindWords.trim().ifBlank {
            "May I move gently, keep what is enough, and remember I am worthy of warmth even on imperfect days."
        }
        return listOf(
            "Self-Compassion Pause",
            "What I notice: $moment",
            "Shared humanity: $human",
            "Kindness to myself: $kind"
        ).joinToString("\n")
    }

    fun collectPocketWins(state: AppState): List<PocketWinItem> {
        val wins = mutableListOf<PocketWinItem>()

        state.jr
            .filter { it.m >= 4 && it.t.isNotBlank() }
            .take(6)
            .forEachIndexed { idx, j ->
                val clean = j.t.replace(Regex("\\s+"), " ").trim()
                val isGratitude = j.g.any { it.contains("gratitude", ignoreCase = true) }
                wins += PocketWinItem(
                    id = "win-jr-${j.id.ifBlank { idx.toString() }}",
                    source = "journal",
                    label = if (isGratitude) "Saved gratitude" else "Bright reflection",
                    detail = if (clean.length > 150) "${clean.take(147)}…" else clean,
                    date = j.d,
                    categoryKey = "joy"
                )
            }

        state.goodDeeds.take(5).forEachIndexed { idx, deed ->
            if (deed.text.isNotBlank()) {
                val targetLabel = deed.target.ifBlank { "someone dear" }.replaceFirstChar { it.uppercase(Locale.ROOT) }
                wins += PocketWinItem(
                    id = "win-deed-${deed.id.ifBlank { idx.toString() }}",
                    source = "deed",
                    label = "Kindness · $targetLabel",
                    detail = deed.text.trim(),
                    date = deed.d,
                    categoryKey = "relationships"
                )
            }
        }

        state.timeBlocks.orEmpty()
            .filter { it.completed && it.title.isNotBlank() }
            .take(5)
            .forEachIndexed { idx, blk ->
                wins += PocketWinItem(
                    id = "win-blk-${blk.id.ifBlank { idx.toString() }}",
                    source = "block",
                    label = "Completed focus block",
                    detail = "${blk.title} (${max(5, blk.estimatedDurationMinutes)}m of care & craft)",
                    date = blk.date,
                    categoryKey = blk.category.ifBlank { "deep-work" }
                )
            }

        state.learnedItems.orEmpty()
            .filter { it.title.isNotBlank() }
            .take(3)
            .forEachIndexed { idx, lrn ->
                wins += PocketWinItem(
                    id = "win-lrn-${lrn.id.ifBlank { idx.toString() }}",
                    source = "learning",
                    label = "Wisdom kept",
                    detail = lrn.title.trim(),
                    categoryKey = "learning"
                )
            }

        if (wins.size < 3) {
            wins += COZY_FALLBACK_WINS
        }
        return wins
    }

    private fun shortLabel(raw: String, maxLen: Int = 14): String {
        val clean = raw.trim()
        return if (clean.length <= maxLen) clean else "${clean.take(maxLen - 1).trim()}…"
    }

    fun daysSinceSafe(dateIso: String, todayIso: String): Int {
        if (dateIso.isBlank()) return 999
        return runCatching {
            val a = DateTimeUtils.parseDateISO(dateIso)
            val b = DateTimeUtils.parseDateISO(todayIso)
            max(0, ChronoUnit.DAYS.between(a, b).toInt())
        }.getOrDefault(0)
    }

    fun computeLifeEcosystemGraph(
        state: AppState,
        todayIso: String = DateTimeUtils.todayStr()
    ): LifeEcosystemGraph {
        val nodes = mutableListOf<EcosystemGraphNode>()
        val edges = mutableListOf<EcosystemGraphEdge>()
        val nodeIds = linkedSetOf<String>()

        fun addNode(node: EcosystemGraphNode) {
            if (nodeIds.add(node.id)) {
                nodes += node
            }
        }

        fun addEdge(fromId: String, toId: String, relation: String, strength: Float = 1f) {
            if (fromId !in nodeIds || toId !in nodeIds || fromId == toId) return
            val edgeId = "e:$fromId->$toId"
            if (edges.none { it.id == edgeId }) {
                edges += EcosystemGraphEdge(edgeId, fromId, toId, relation, strength)
            }
        }

        val totalKindActs = state.goodDeeds.size + state.impactDeeds.size
        addNode(
            EcosystemGraphNode(
                id = "self:center",
                entityId = "self",
                kind = EcosystemNodeKind.SELF,
                label = "You",
                subtitle = "${state.jr.size} reflections · $totalKindActs kind acts",
                categoryKey = "joy",
                nx = 0.50f,
                ny = 0.50f,
                statusNote = state.activeSprint?.title?.takeIf { it.isNotBlank() }
                    ?: "Small stones, steady days. You sit gently at the center of everything you care for."
            )
        )

        val people = state.relationshipContacts.take(4)
        val systems = state.systems.orEmpty().filter { it.status == "active" }.take(3)

        var dueCount = 0
        var primaryDue: RelationshipContact? = null

        val innerTotal = max(1, people.size + systems.size)
        var innerIdx = 0

        people.forEach { person ->
            val angle = (2.0 * PI * innerIdx / innerTotal) - (PI / 2.0)
            innerIdx++
            val elapsed = daysSinceSafe(person.lastCheckInDate, todayIso)
            val isDue = elapsed >= max(1, person.targetCadenceDays)
            if (isDue) {
                dueCount++
                if (primaryDue == null) primaryDue = person
            }
            val nid = "person:${person.id}"
            addNode(
                EcosystemGraphNode(
                    id = nid,
                    entityId = person.id,
                    kind = EcosystemNodeKind.PERSON,
                    label = shortLabel(person.name, 13),
                    subtitle = if (isDue) {
                        if (elapsed >= 999) "Ready for a hello" else "Due for warmth · ${elapsed}d"
                    } else {
                        "Connected · ${elapsed}d ago"
                    },
                    categoryKey = "relationships",
                    nx = (0.50f + 0.25f * cos(angle).toFloat()).coerceIn(0.12f, 0.88f),
                    ny = (0.50f + 0.25f * sin(angle).toFloat()).coerceIn(0.14f, 0.86f),
                    statusNote = person.notes?.takeIf { it.isNotBlank() }
                        ?: "${person.relationshipType.replaceFirstChar { it.uppercase(Locale.ROOT) }} · check in every ${person.targetCadenceDays}d",
                    isDue = isDue
                )
            )
            addEdge(
                "self:center",
                nid,
                if (isDue) "Worth a warm hello today" else "Nurtures belonging",
                if (isDue) 1.5f else 1f
            )
        }

        systems.forEach { sys ->
            val angle = (2.0 * PI * innerIdx / innerTotal) - (PI / 2.0)
            innerIdx++
            val nid = "system:${sys.id}"
            addNode(
                EcosystemGraphNode(
                    id = nid,
                    entityId = sys.id,
                    kind = EcosystemNodeKind.SYSTEM,
                    label = shortLabel(sys.name, 14),
                    subtitle = "System · ${sys.preferredTime.replaceFirstChar { it.uppercase(Locale.ROOT) }}",
                    categoryKey = "systems",
                    nx = (0.50f + 0.26f * cos(angle).toFloat()).coerceIn(0.12f, 0.88f),
                    ny = (0.50f + 0.25f * sin(angle).toFloat()).coerceIn(0.14f, 0.86f),
                    statusNote = sys.minimum.title.ifBlank { sys.purpose.ifBlank { "Steady daily anchor" } }
                )
            )
            addEdge("self:center", nid, "Anchors daily rhythm", 1f)
        }

        val domains = state.connectedDomains.orEmpty().take(4)
        val habits = state.nodes.filter {
            (it.nature == "habit" || it.p == "0") && it.isArchived != true && it.n.isNotBlank()
        }.take(4)
        val wisdom = state.learnedItems.orEmpty().take(2)
        val outerTotal = max(1, domains.size + habits.size + wisdom.size)
        var outerIdx = 0

        domains.forEach { d ->
            val angle = (2.0 * PI * outerIdx / outerTotal) - (PI / 3.1)
            outerIdx++
            val nid = "domain:${d.id}"
            val catKey = LifeToolkitEngine.inferHabitCategoryKey(d.key, d.name)
            addNode(
                EcosystemGraphNode(
                    id = nid,
                    entityId = d.id,
                    kind = EcosystemNodeKind.DOMAIN,
                    label = shortLabel(d.name, 13),
                    subtitle = "Area · ${d.baseline.currentScore}/${d.baseline.targetScore}",
                    categoryKey = catKey,
                    nx = (0.50f + 0.41f * cos(angle).toFloat()).coerceIn(0.09f, 0.91f),
                    ny = (0.50f + 0.39f * sin(angle).toFloat()).coerceIn(0.10f, 0.90f),
                    statusNote = d.whyItMatters.ifBlank { d.desiredOutcome.ifBlank { "Core life pillar" } }
                )
            )
            addEdge("self:center", nid, "Core value pillar", 0.8f)
        }

        habits.forEach { h ->
            val angle = (2.0 * PI * outerIdx / outerTotal) - (PI / 3.1)
            outerIdx++
            val nid = "habit:${h.id}"
            val doneToday = state.ev.any { it.d == todayIso && it.n == h.id }
            val catKey = LifeToolkitEngine.inferHabitCategoryKey(h.p, h.n)
            addNode(
                EcosystemGraphNode(
                    id = nid,
                    entityId = h.id,
                    kind = EcosystemNodeKind.HABIT,
                    label = shortLabel(h.n, 13),
                    subtitle = if (doneToday) "Practiced today" else "Daily practice",
                    categoryKey = catKey,
                    nx = (0.50f + 0.42f * cos(angle).toFloat()).coerceIn(0.09f, 0.91f),
                    ny = (0.50f + 0.39f * sin(angle).toFloat()).coerceIn(0.10f, 0.90f),
                    statusNote = h.ifThenAnchor?.takeIf { it.isNotBlank() }
                        ?: h.note?.takeIf { it.isNotBlank() }
                        ?: "Tiny daily stone"
                )
            )
            val matchDom = domains.firstOrNull { d -> h.id in d.habitIds }
            val matchSys = systems.firstOrNull { s -> h.id in s.practiceIds }
            if (matchDom != null) addEdge(nid, "domain:${matchDom.id}", "Grows this life area", 1.2f)
            if (matchSys != null) addEdge(nid, "system:${matchSys.id}", "Powers this system", 1.2f)
            if (matchDom == null && matchSys == null) addEdge("self:center", nid, "Daily ritual", 0.7f)
        }

        wisdom.forEach { l ->
            val angle = (2.0 * PI * outerIdx / outerTotal) - (PI / 3.1)
            outerIdx++
            val nid = "wisdom:${l.id}"
            val due = l.nextReviewDate.isNotBlank() && l.nextReviewDate <= todayIso
            addNode(
                EcosystemGraphNode(
                    id = nid,
                    entityId = l.id,
                    kind = EcosystemNodeKind.WISDOM,
                    label = shortLabel(l.title, 13),
                    subtitle = if (due) "Due for recall" else "Stored insight",
                    categoryKey = "learning",
                    nx = (0.50f + 0.41f * cos(angle).toFloat()).coerceIn(0.09f, 0.91f),
                    ny = (0.50f + 0.39f * sin(angle).toFloat()).coerceIn(0.10f, 0.90f),
                    statusNote = l.takeaway.ifBlank { l.category.orEmpty().ifBlank { "Saved learning" } },
                    isDue = due
                )
            )
            addEdge("self:center", nid, "Sharpens perspective", 0.75f)
        }

        // Cross-link systems to matching domains via domainId
        systems.forEach { s ->
            val dom = domains.firstOrNull { d ->
                !s.domainId.isNullOrBlank() && (d.id == s.domainId || d.key.equals(s.domainId, ignoreCase = true))
            }
            if (dom != null) {
                addEdge("system:${s.id}", "domain:${dom.id}", "Supports this domain", 1.1f)
            }
        }

        return LifeEcosystemGraph(
            nodes = nodes,
            edges = edges,
            duePeopleCount = dueCount,
            primaryDuePerson = primaryDue
        )
    }
}
