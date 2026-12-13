package com.selfcarehero.nativeapp.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class VirtueIconKey {
    UTENSILS,
    VOLUME_X,
    LAYOUT_GRID,
    TARGET,
    COINS,
    HAMMER,
    SHIELD_CHECK,
    SCALE,
    GAUGE,
    SPARKLES,
    WAVES,
    HEART_HANDSHAKE,
    COMPASS
}

data class FranklinVirtueSpec(
    val key: String,
    val order: Int,
    val name: String,
    val motto: String,
    val iconKey: VirtueIconKey,
    val goldenMean: String,
    val psychologicalMechanism: String,
    val implementationCue: String
)

data class WeeklyFocusVirtue(
    val virtue: FranklinVirtueSpec,
    val cycleWeek: Int,
    val quarterCycle: Int
)

data class VirtueWeeklyRow(
    val virtue: FranklinVirtueSpec,
    val isFocusVirtue: Boolean,
    val dayMarks: List<Boolean>,
    val daysUpheld: Int,
    val slips: Int,
    val adherencePct: Int
)

data class FranklinWeeklyMatrix(
    val weekDates: List<String>,
    val focusVirtue: WeeklyFocusVirtue,
    val rows: List<VirtueWeeklyRow>,
    val totalMarks: Int,
    val possibleMarks: Int,
    val adherencePct: Int,
    val strongestVirtueKey: String?,
    val growthEdgeVirtueKey: String?
)

data class VirtueToggleOutcome(
    val nextRecords: List<VirtueRecord>,
    val newlyUpheld: Boolean
)

object VirtueEngine {

    val FRANKLIN_VIRTUES: List<FranklinVirtueSpec> = listOf(
        FranklinVirtueSpec(
            key = "temperance",
            order = 1,
            name = "Temperance",
            motto = "Eat not to dullness; drink not to elevation.",
            iconKey = VirtueIconKey.UTENSILS,
            goldenMean = "Indulgence <-> Embodied Moderation <-> Ascetic Deprivation",
            psychologicalMechanism = "Preserves prefrontal executive clarity and interoceptive satiety awareness by preventing post-consumption sluggishness.",
            implementationCue = "If I reach 80% fullness at a meal or pour a late-day drink, then I pause 5 minutes with water first."
        ),
        FranklinVirtueSpec(
            key = "silence",
            order = 2,
            name = "Silence",
            motto = "Speak not but what may benefit others or yourself; avoid trifling conversation.",
            iconKey = VirtueIconKey.VOLUME_X,
            goldenMean = "Compulsive chatter <-> Deliberate Speech <-> Cold withdrawal",
            psychologicalMechanism = "Reduces verbal impulsivity and reactive gossip through a brief affect-to-speech latency buffer (active listening).",
            implementationCue = "If I feel urged to interrupt or vent idly, then I take one slow exhale and ask one clarifying question instead."
        ),
        FranklinVirtueSpec(
            key = "order",
            order = 3,
            name = "Order",
            motto = "Let all your things have their places; let each part of your business have its time.",
            iconKey = VirtueIconKey.LAYOUT_GRID,
            goldenMean = "Chaotic sprawl <-> Structured Flow <-> Rigid perfectionism",
            psychologicalMechanism = "Lowers extraneous cognitive load and decision fatigue by pairing spatial reset cues with dedicated time blocks.",
            implementationCue = "If I finish a focused block, then I return tools to their home spot in 60 seconds before switching context."
        ),
        FranklinVirtueSpec(
            key = "resolution",
            order = 4,
            name = "Resolution",
            motto = "Resolve to perform what you ought; perform without fail what you resolve.",
            iconKey = VirtueIconKey.TARGET,
            goldenMean = "Vacillation <-> Steadfast Follow-Through <-> Blind obstinacy",
            psychologicalMechanism = "Bridges the intention-behavior gap (Gollwitzer) by closing open loops and honoring commitments sized for real capacity.",
            implementationCue = "If friction rises on a scheduled commitment, then I execute at least its 2-minute minimum without renegotiating."
        ),
        FranklinVirtueSpec(
            key = "frugality",
            order = 5,
            name = "Frugality",
            motto = "Make no expense but to do good to others or yourself; i.e., waste nothing.",
            iconKey = VirtueIconKey.COINS,
            goldenMean = "Wasteful impulse <-> Intentional Stewardship <-> Joyless hoarding",
            psychologicalMechanism = "Counters hedonic adaptation and temporal discounting by auditing whether time, attention, or money serves core values.",
            implementationCue = "If an unplanned purchase or distraction tempts me, then I log it and wait 24 hours before acting."
        ),
        FranklinVirtueSpec(
            key = "industry",
            order = 6,
            name = "Industry",
            motto = "Lose no time; be always employed in something useful; cut off all unnecessary actions.",
            iconKey = VirtueIconKey.HAMMER,
            goldenMean = "Drifting apathy <-> Absorbed Craft <-> Exhausted overwork",
            psychologicalMechanism = "Supports self-efficacious flow (Csikszentmihalyi) through purposeful engagement and elimination of low-value busywork.",
            implementationCue = "If I enter a drift window between tasks, then I open my next priority stone or intentionally rest."
        ),
        FranklinVirtueSpec(
            key = "sincerity",
            order = 7,
            name = "Sincerity",
            motto = "Use no hurtful deceit; think innocently and justly, and, if you speak, speak accordingly.",
            iconKey = VirtueIconKey.SHIELD_CHECK,
            goldenMean = "People-pleasing spin <-> Candor with Care <-> Blunt cruelty",
            psychologicalMechanism = "Eliminates cognitive dissonance and defensive impression management by aligning private intent with spoken truth.",
            implementationCue = "If I catch myself softening truth out of fear, then I state the honest observation calmly and kindly."
        ),
        FranklinVirtueSpec(
            key = "justice",
            order = 8,
            name = "Justice",
            motto = "Wrong none by doing injuries, or omitting the benefits that are your duty.",
            iconKey = VirtueIconKey.SCALE,
            goldenMean = "Self-serving bias <-> Fair Reciprocity <-> Martyrdom",
            psychologicalMechanism = "Activates perspective-taking and prosocial responsibility, guarding against neglect of obligations owed to others.",
            implementationCue = "If a choice affects someone else today, then I verify both what I owe and whether I kept my word."
        ),
        FranklinVirtueSpec(
            key = "moderation",
            order = 9,
            name = "Moderation",
            motto = "Avoid extremes; forbear resenting injuries so much as you think they deserve.",
            iconKey = VirtueIconKey.GAUGE,
            goldenMean = "Volatile swings <-> Emotional Equanimity <-> Flat suppression",
            psychologicalMechanism = "Strengthens Stoic cognitive reappraisal and vagal recovery instead of ruminating or escalating proportional retaliation.",
            implementationCue = "If frustration spikes above 6/10, then I delay responding until heart rate and tone settle to baseline."
        ),
        FranklinVirtueSpec(
            key = "cleanliness",
            order = 10,
            name = "Cleanliness",
            motto = "Tolerate no uncleanliness in body, clothes, or habitation.",
            iconKey = VirtueIconKey.SPARKLES,
            goldenMean = "Neglect <-> Clear Sanctuary <-> Compulsive sanitizing",
            psychologicalMechanism = "Clean visual surroundings reduce amygdala background stress and anchor self-respect through embodied hygiene.",
            implementationCue = "If I wake up or conclude work, then I clear surfaces, hydrate, and reset my immediate space."
        ),
        FranklinVirtueSpec(
            key = "tranquility",
            order = 11,
            name = "Tranquility",
            motto = "Be not disturbed at trifles, or at accidents common or unavoidable.",
            iconKey = VirtueIconKey.WAVES,
            goldenMean = "Catastrophizing <-> Non-Reactive Calm <-> Passive indifference",
            psychologicalMechanism = "Applies Marcus Aurelius & Epictetus dichotomy of control alongside ACT cognitive defusion for minor disruptions.",
            implementationCue = "If an unavoidable delay occurs, then I label it 'common accident' and ask what helpful step remains in my control."
        ),
        FranklinVirtueSpec(
            key = "chastity",
            order = 12,
            name = "Chastity",
            motto = "Honor bodily integrity, focused vitality, and self-restraint over impulse.",
            iconKey = VirtueIconKey.HEART_HANDSHAKE,
            goldenMean = "Compulsive craving <-> Directed Vitality <-> Repressive shame",
            psychologicalMechanism = "Channels dopaminergic drive toward deeply valued intimacy, health, and creative vitality via urge-surfing.",
            implementationCue = "If a compulsive craving rises, then I surf the 90-second somatic wave without judging or feeding the loop."
        ),
        FranklinVirtueSpec(
            key = "humility",
            order = 13,
            name = "Humility",
            motto = "Imitate Socrates; keep the ego quiet and stay fiercely teachable.",
            iconKey = VirtueIconKey.COMPASS,
            goldenMean = "Grandiose defensiveness <-> Intellectual Humility <-> Self-erasure",
            psychologicalMechanism = "Replaces ego-protection with growth mindset (Dweck), welcoming error correction and curiosity over status defense.",
            implementationCue = "If someone challenges my view or I make an error, then I ask 'What might I be missing?' before defending."
        )
    )

    fun findVirtue(key: String): FranklinVirtueSpec {
        return FRANKLIN_VIRTUES.firstOrNull { it.key == key } ?: FRANKLIN_VIRTUES.first()
    }

    fun getWeeklyFocusVirtue(dateStr: String, weekOffset: Int = 0): WeeklyFocusVirtue {
        val parsed = runCatching { LocalDate.parse(dateStr) }.getOrElse { LocalDate.now() }
        val yearStart = LocalDate.of(parsed.year, 1, 1)
        val diffDays = ChronoUnit.DAYS.between(yearStart, parsed).toInt().coerceAtLeast(0)
        val rawWeekIdx = (diffDays / 7) + weekOffset
        val wrapped = ((rawWeekIdx % 13) + 13) % 13
        val quarterCycle = (((diffDays / 7) / 13) + 1).coerceAtMost(4)
        return WeeklyFocusVirtue(
            virtue = FRANKLIN_VIRTUES[wrapped],
            cycleWeek = wrapped + 1,
            quarterCycle = quarterCycle
        )
    }

    fun buildTrailingWeekDates(todayStr: String): List<String> {
        return (-6..0).map { offset -> DateTimeUtils.addDays(todayStr, offset) }
    }

    fun buildFranklinWeeklyMatrix(
        records: List<VirtueRecord>?,
        todayStr: String = DateTimeUtils.todayStr()
    ): FranklinWeeklyMatrix {
        val weekDates = buildTrailingWeekDates(todayStr)
        val focus = getWeeklyFocusVirtue(todayStr)
        val byDate = records.orEmpty().associateBy { it.date }

        var totalMarks = 0
        val rows = FRANKLIN_VIRTUES.map { virtue ->
            val marks = weekDates.map { d -> byDate[d]?.virtues?.get(virtue.key) == true }
            val daysUpheld = marks.count { it }
            totalMarks += daysUpheld
            VirtueWeeklyRow(
                virtue = virtue,
                isFocusVirtue = virtue.key == focus.virtue.key,
                dayMarks = marks,
                daysUpheld = daysUpheld,
                slips = 7 - daysUpheld,
                adherencePct = kotlin.math.round((daysUpheld / 7.0) * 100.0).toInt()
            )
        }

        val possibleMarks = FRANKLIN_VIRTUES.size * 7
        val adherencePct = kotlin.math.round((totalMarks.toDouble() / possibleMarks) * 100.0).toInt()
        val strongest = rows
            .sortedWith(compareByDescending<VirtueWeeklyRow> { it.daysUpheld }.thenBy { it.virtue.order })
            .firstOrNull()
            ?.takeIf { it.daysUpheld > 0 }
            ?.virtue?.key

        val growthEdge = rows
            .sortedWith(
                compareBy<VirtueWeeklyRow> { it.daysUpheld }
                    .thenByDescending { it.isFocusVirtue }
                    .thenBy { it.virtue.order }
            )
            .firstOrNull()
            ?.virtue?.key ?: focus.virtue.key

        return FranklinWeeklyMatrix(
            weekDates = weekDates,
            focusVirtue = focus,
            rows = rows,
            totalMarks = totalMarks,
            possibleMarks = possibleMarks,
            adherencePct = adherencePct,
            strongestVirtueKey = strongest,
            growthEdgeVirtueKey = growthEdge
        )
    }

    fun toggleVirtueInRecords(
        records: List<VirtueRecord>?,
        todayStr: String,
        virtueKey: String,
        nowMs: Long = System.currentTimeMillis()
    ): VirtueToggleOutcome {
        val current = records.orEmpty()
        val existing = current.firstOrNull { it.date == todayStr }
        val nextMap = existing?.virtues.orEmpty().toMutableMap()
        val nextVal = !(nextMap[virtueKey] ?: false)
        nextMap[virtueKey] = nextVal
        val updated = (existing ?: VirtueRecord(date = todayStr)).copy(
            virtues = nextMap,
            timestamp = nowMs
        )
        val nextList = if (existing != null) {
            current.map { if (it.date == todayStr) updated else it }
        } else {
            current + updated
        }
        return VirtueToggleOutcome(nextRecords = nextList, newlyUpheld = nextVal)
    }

    fun saveVirtueReflectionInRecords(
        records: List<VirtueRecord>?,
        todayStr: String,
        eveningReflection: String,
        nowMs: Long = System.currentTimeMillis()
    ): List<VirtueRecord> {
        val trimmed = eveningReflection.trim()
        val current = records.orEmpty()
        val existing = current.firstOrNull { it.date == todayStr }
        val updated = (existing ?: VirtueRecord(date = todayStr)).copy(
            eveningReflection = trimmed,
            timestamp = nowMs
        )
        return if (existing != null) {
            current.map { if (it.date == todayStr) updated else it }
        } else {
            current + updated
        }
    }
}
