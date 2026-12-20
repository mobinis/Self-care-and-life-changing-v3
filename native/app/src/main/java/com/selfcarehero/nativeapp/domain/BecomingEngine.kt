package com.selfcarehero.nativeapp.domain

import java.util.concurrent.atomic.AtomicLong
import kotlin.math.max

data class BecomingValidationResult(
    val ok: Boolean,
    val error: String? = null
)

data class BecomingSafetyCheckResult(
    val triggered: Boolean,
    val noticeTitle: String = "",
    val noticeBody: String = "",
    val pauseEscalationPrompts: Boolean = false
)

data class BecomingMeaningOption(
    val key: String,
    val label: String,
    val plainTranslation: String,
    val starterHint: String
)

data class BecomingResolvedLinkItem(
    val linkType: String, // "goal" | "habit" | "task" | "roadmap" | "timeblock" | "reminder" | "learned" | "course" | "book" | "video"
    val entityId: String,
    val label: String,
    val subtitle: String,
    val exists: Boolean
)

data class BecomingResolvedLinksSummary(
    val items: List<BecomingResolvedLinkItem>,
    val activeCount: Int,
    val staleCount: Int
)

data class BecomingTodayCandidate(
    val pathway: BecomingPathway,
    val practice: BecomingPractice,
    val recommendedSize: String, // "minimum" | "standard" | "stretch" | "plan_b"
    val recommendedActionText: String,
    val isLowEnergyAdjusted: Boolean,
    val loggedTodayOutcome: String?,
    val alternativeCount: Int = 0
)

data class BecomingPostUrgeCandidate(
    val urgeId: String,
    val dateStr: String,
    val triggerText: String,
    val outcomeStatus: String,
    val replacementChoice: String,
    val suggestedPathway: BecomingPathway?
)

data class BecomingTodayCapacity(
    val scheduledMinutesToday: Int,
    val openTasksCount: Int,
    val activePathwaysCount: Int,
    val remainingWakingMinutes: Int,
    val overloadWarning: String?,
    val capacitySummary: String
)

data class BecomingRepeatStats(
    val completedThisWeek: Int,
    val adaptedThisWeek: Int,
    val totalThisWeek: Int,
    val weeklyTarget: Int,
    val returnsAfterMissCount: Int,
    val activeRunCountSinceReset: Int
)

data class BecomingBarrierAdvice(
    val barrierKey: String,
    val adjustmentArea: String,
    val headline: String,
    val concreteOptions: List<String>,
    val envPrepTaskTitle: String? = null
)

data class BecomingDomainLoadItem(
    val domainName: String,
    val pathwayCount: Int,
    val practiceCount: Int,
    val recentCompletedOrAdapted: Int
)

data class BecomingContextBucket(
    val label: String,
    val completedOrAdaptedCount: Int,
    val notTodayCount: Int
)

data class BecomingInsightsSummary(
    val activePathwaysCount: Int,
    val pausedPathwaysCount: Int,
    val archivedPathwaysCount: Int,
    val totalPracticesCount: Int,
    val completionsInWindow: Int,
    val adaptationsInWindow: Int,
    val notTodayInWindow: Int,
    val returnsAfterMissInWindow: Int,
    val scheduledBlocksInWindow: Int,
    val completedBlocksInWindow: Int,
    val fitUsefulCount: Int,
    val fitNeutralCount: Int,
    val fitUnhelpfulCount: Int,
    val fitUnsureCount: Int,
    val topFrictionTags: List<Pair<String, Int>>,
    val contextBreakdown: List<BecomingContextBucket>,
    val sizeBreakdown: List<Pair<String, Int>>,
    val domainLoadList: List<BecomingDomainLoadItem>,
    val overloadNotice: String?,
    val recentRevisionsCount: Int
)

data class BecomingEvidenceSourceCard(
    val id: String,
    val title: String,
    val sourceType: String,
    val evidenceStrength: String,
    val topic: String,
    val summary: String,
    val claimBoundary: String,
    val accessNote: String
)

data class BecomingGlossaryEntry(
    val term: String,
    val plainMeaning: String,
    val boundaryNote: String
)

data class BecomingCommunicationPrompt(
    val id: String,
    val title: String,
    val minimumAction: String,
    val standardAction: String,
    val stretchAction: String,
    val cueText: String
)

data class BecomingActionOutcome(
    val nextState: AppState,
    val logEntry: BecomingReviewEntry,
    val xpAwarded: Int,
    val coinsAwarded: Int,
    val safetyTriggered: Boolean,
    val toastSummary: String
)

data class BecomingDirectionTemplate(
    val domainKey: String,
    val domainName: String,
    val icon: String,
    val directionStatement: String,
    val valuesWhy: String,
    val boundaryNote: String,
    val practiceTitle: String,
    val minimumAction: String,
    val standardAction: String,
    val stretchAction: String,
    val cueText: String,
    val planBAction: String = "",
    val isRelationship: Boolean = false
)

data class BecomingRehearsalStep(
    val id: String,
    val title: String,
    val prompt: String,
    val textContent: String,
    val isOptional: Boolean = false
)

object BecomingEngine {

    private val idSequence = AtomicLong(0L)

    fun generateId(prefix: String, nowMs: Long = System.currentTimeMillis()): String =
        "${prefix}_${nowMs}_${idSequence.incrementAndGet()}"

    val IDENTITY_TEMPLATE_STARTERS: List<String> = listOf(
        "I'm practising being someone who ",
        "I want to get better at ",
        "A quality I want to express is ",
        "I'm not sure yet — exploring gently: "
    )

    val PATTERN_PAUSE_FEELING_LABELS: List<String> = listOf(
        "Tense",
        "Tired",
        "Restless",
        "Stuck",
        "Overwhelmed",
        "Not sure"
    )

    val MEANING_CHOOSER_OPTIONS: List<BecomingMeaningOption> = listOf(
        BecomingMeaningOption(
            key = "habits",
            label = "Daily repeatable habits",
            plainTranslation = "Building small actions anchored to existing routines so consistency does not rely on hype.",
            starterHint = "Great match for attaching a 2-minute minimum action onto coffee, meals, or bedtime."
        ),
        BecomingMeaningOption(
            key = "goals",
            label = "Concrete life goals",
            plainTranslation = "Connecting what matters to measurable milestones, roadmaps, and real schedule blocks.",
            starterHint = "Links naturally with Cairn Roadmap goals, Connected Tasks, and Time Blocking."
        ),
        BecomingMeaningOption(
            key = "roles",
            label = "How I show up in roles",
            plainTranslation = "Practicing patience, reliability, or clear boundaries across family, friendships, or craft.",
            starterHint = "Highlights role contexts (Home, Work, Friends) and self-controlled behaviors."
        ),
        BecomingMeaningOption(
            key = "actions",
            label = "Self-talk & daily choices",
            plainTranslation = "Replacing harsh all-or-nothing self-talk with observable actions and calm returning.",
            starterHint = "Pairs well with COM-B barrier checks and nonjudgmental Reflect check-ins."
        ),
        BecomingMeaningOption(
            key = "relationships",
            label = "Care & honest connection",
            plainTranslation = "Practicing listening, clear requests, and personal boundaries without controlling others.",
            starterHint = "Includes communication menus and private conversation preparation."
        ),
        BecomingMeaningOption(
            key = "future_self",
            label = "Future-self reflection",
            plainTranslation = "Using optional future-self snapshots or letters to explore what feels worth practicing now.",
            starterHint = "Always optional, grounded in daily actions, and escapable anytime."
        )
    )

    val MEANING_FOCUSES: List<Pair<String, String>> = listOf(
        "habits" to "Daily repeatable habits",
        "goals" to "Concrete goals & milestones",
        "actions" to "Visible small actions & self-talk",
        "roles" to "How I show up in roles",
        "values" to "Actions aligned with values",
        "relationships" to "Care, listening & boundaries",
        "future_self" to "Optional future-self check-in"
    )

    val ROLE_CONTEXT_OPTIONS: List<String> = listOf(
        "Home",
        "Work / Craft",
        "Study",
        "Friendships",
        "Family / Partner",
        "Quiet / Alone",
        "Transit / Travel"
    )

    val FRICTION_TAG_OPTIONS: List<String> = listOf(
        "Low energy",
        "Time squeezed",
        "Cue missed",
        "Space friction",
        "Unclear step",
        "Emotional load",
        "Scope too large",
        "Schedule shift"
    )

    val COM_B_OPTIONS: List<Pair<String, String>> = listOf(
        "none" to "Steady · No major barrier",
        "capability" to "Skill or energy feels missing",
        "opportunity" to "Time, space, or setup gets in the way",
        "motivation" to "Urge, stress, or meaning pulls away"
    )

    val FIT_RATING_OPTIONS: List<Pair<String, String>> = listOf(
        "useful" to "Helped this week",
        "neutral" to "Felt neutral",
        "unhelpful" to "Felt off or heavy",
        "unsure" to "I don't know yet"
    )

    val DIFFICULTY_MEANING_OPTIONS: List<Pair<String, String>> = listOf(
        "too_hard" to "Task was too big — shrink scope",
        "wrong_cue" to "Wrong time or cue — move anchor",
        "low_energy" to "Depleted today — protect recovery",
        "meaningful_stretch" to "Meaningful effort — keep steady"
    )

    val UNCERTAINTY_CHECK_OPTIONS: List<Pair<String, String>> = listOf(
        "yes" to "Yes, still matters to me",
        "needs_shrink" to "Keep it, but make it smaller",
        "unsure" to "Unsure — revisit next week",
        "no" to "No — ready to pause or let go"
    )

    val RELATIONSHIP_VALUES: List<String> = listOf(
        "Honesty",
        "Respect",
        "Care",
        "Autonomy",
        "Safety",
        "Patience"
    )

    val COMMUNICATION_PRACTICE_MENU: List<BecomingCommunicationPrompt> = listOf(
        BecomingCommunicationPrompt(
            id = "comm_listen",
            title = "Listen without fixing first",
            minimumAction = "Pause 3 seconds after they finish before replying",
            standardAction = "10-minute phone-down conversation summarizing what they shared before sharing my view",
            stretchAction = "Ask one open follow-up question in a tense conversation and stay curious",
            cueText = "When a friend or partner brings up something heavy"
        ),
        BecomingCommunicationPrompt(
            id = "comm_checkin",
            title = "Warm, low-pressure check-in",
            minimumAction = "Send one brief message letting them know I'm thinking of them (no expectation of instant reply)",
            standardAction = "Schedule or enjoy a 15-minute unhurried voice note or coffee catch-up",
            stretchAction = "Share appreciation clearly in person or on a call",
            cueText = "During Friday afternoon or Sunday walk"
        ),
        BecomingCommunicationPrompt(
            id = "comm_boundary",
            title = "Clear, respectful boundary statement",
            minimumAction = "Write down my limit privately using 'I' language before replying",
            standardAction = "State one honest time or energy boundary calmly without over-explaining",
            stretchAction = "Hold a calm limit even when someone feels disappointed, without rescuing or snapping",
            cueText = "When feeling resentful or overcommitted"
        ),
        BecomingCommunicationPrompt(
            id = "comm_repair",
            title = "Own my part & repair cleanly",
            minimumAction = "Notice where my tone escalated and pause before texting further",
            standardAction = "Name my specific part honestly ('I snapped earlier when tired; I'm sorry') without excusing harm",
            stretchAction = "Have a calm repair conversation focused on future agreements",
            cueText = "After tempers cool down to baseline"
        )
    )

    val EVIDENCE_GLOSSARY: List<BecomingGlossaryEntry> = listOf(
        BecomingGlossaryEntry(
            term = "Identity-Based Motivation (Oyserman)",
            plainMeaning = "Actions feel more doable when connected to values active in that moment — and experiencing difficulty can feel meaningful OR impossible depending on context.",
            boundaryNote = "Research framework, not a guarantee that adopting a label automatically changes behavior."
        ),
        BecomingGlossaryEntry(
            term = "COM-B (Michie et al.)",
            plainMeaning = "Behavior happens when Capability (skill/energy), Opportunity (time/space/support), and Motivation align.",
            boundaryNote = "Used in Cairn to adjust practical obstacles instead of blaming willpower."
        ),
        BecomingGlossaryEntry(
            term = "WOOP / Mental Contrasting + If-Then Plans",
            plainMeaning = "Naming a Wish and Outcome, noticing the real internal Obstacle, and writing an If-Then Plan.",
            boundaryNote = "Modest average gains across meta-analyses; works best paired with realistic action sizes."
        ),
        BecomingGlossaryEntry(
            term = "Possible Selves & Future-Self Continuity",
            plainMeaning = "Reflection exercises exploring realistic desired futures so present choices feel personally relevant.",
            boundaryNote = "Mixed evidence across studies; always optional and escapable if comparison feels heavy."
        ),
        BecomingGlossaryEntry(
            term = "Self-Determination Theory (Autonomy-Supportive)",
            plainMeaning = "People sustain practices more reliably when choices are self-chosen, competence-scaled, and supportive.",
            boundaryNote = "Modest heterogeneous gains; Cairn avoids coercive countdowns or forced streaks."
        )
    )

    val SKEPTIC_QUESTIONS: List<String> = listOf(
        "Who was studied (students, patients, general adults) and how big was the sample?",
        "What concrete behavior actually changed — and was it self-reported or observed?",
        "How long was follow-up? Did effects hold after reminders or coaching ended?",
        "What else changed at the same time (sleep, support, time off, life stress)?"
    )

    val DIRECTION_TEMPLATES: List<BecomingDirectionTemplate> = listOf(
        BecomingDirectionTemplate(
            domainKey = "fitness_movement",
            domainName = "Fitness & Movement",
            icon = "dumbbell",
            directionStatement = "I want to practice being someone who moves gently most days without all-or-nothing rules.",
            valuesWhy = "Steady mobility keeps my mood and energy resilient through busy weeks.",
            boundaryNote = "I will not train through sharp pain or punish myself for resting.",
            practiceTitle = "Daily movement reset",
            minimumAction = "2 minutes of shoulder/hip mobility or a 5-minute walk outside",
            standardAction = "20 minutes of planned calisthenics, mobility, or brisk walking",
            stretchAction = "40-minute full session plus post-session cooldown",
            cueText = "Right after putting on morning shoes or wrapping mid-afternoon work",
            planBAction = "60-second gentle neck & calf stretch indoors if traveling or exhausted"
        ),
        BecomingDirectionTemplate(
            domainKey = "social_confidence",
            domainName = "Social Confidence & Relationships",
            icon = "heart",
            directionStatement = "I want to practice being someone who listens carefully, speaks honestly, and respects both my limits and others' autonomy.",
            valuesWhy = "Trust grows through honest presence and dependable small follow-throughs.",
            boundaryNote = "I focus only on my own communication, boundaries, and care — never trying to control someone else's feelings.",
            practiceTitle = "Reflective listening & clear check-in",
            minimumAction = "Send one brief warm check-in message or pause 3 seconds before replying",
            standardAction = "10-minute distraction-free conversation where I summarize what they shared before sharing my view",
            stretchAction = "Practice naming a clear request or boundary calmly in a real conversation",
            cueText = "During dinner or evening wind-down with phone face-down",
            planBAction = "Write down one honest thank-you or boundary note privately if too drained to talk live",
            isRelationship = true
        ),
        BecomingDirectionTemplate(
            domainKey = "deep_work",
            domainName = "Focus & Craft",
            icon = "compass",
            directionStatement = "I want to practice being someone who begins real craft calmly with one honest start instead of waiting to feel ready.",
            valuesWhy = "Unhurried focus creates work I care about without late-night scrambling.",
            boundaryNote = "I will not sacrifice sleep to chase an unrealistic late-night burst.",
            practiceTitle = "Calm craft starter",
            minimumAction = "Open the single file or notebook and outline the next 1 concrete step (3 minutes)",
            standardAction = "One 25-minute single-tab work interval with phone in another room",
            stretchAction = "Two 25-minute intervals with a 5-minute standing break between them",
            cueText = "After setting down morning tea at my workspace",
            planBAction = "Jot down tomorrow's 1-line starting point before closing up"
        ),
        BecomingDirectionTemplate(
            domainKey = "emotional_wellbeing",
            domainName = "Emotional Steadiness",
            icon = "waves",
            directionStatement = "I want to practice being someone who notices tension early and chooses grounding before reacting.",
            valuesWhy = "Giving myself a pause protects relationships and clearer judgment.",
            boundaryNote = "I will not treat hard feelings as personal failure or demand instant calm.",
            practiceTitle = "90-second downshift pause",
            minimumAction = "Three slow exhales and name one feeling in neutral words",
            standardAction = "5 minutes of quiet breathing or writing two honest sentences in Reflect",
            stretchAction = "15-minute phone-free walk to decompress after a demanding block",
            cueText = "When shoulders tighten or after finishing a hard call",
            planBAction = "Splash cold water on wrists and take 2 quiet breaths"
        ),
        BecomingDirectionTemplate(
            domainKey = "sleep_recovery",
            domainName = "Sleep & Recovery",
            icon = "moon",
            directionStatement = "I want to practice being someone who winds down gently so tomorrow starts rested.",
            valuesWhy = "Protected rest makes every other practice feel steadier and kinder.",
            boundaryNote = "I will not turn bedtime into a rigid score that adds anxiety.",
            practiceTitle = "Low-friction wind-down",
            minimumAction = "Dim bedroom lamp and set charger across the room",
            standardAction = "20-minute screen-free wind-down: light tidy, water, and quiet reading",
            stretchAction = "Full 45-minute evening off-ramp starting at the scheduled cue",
            cueText = "When the evening gentle reminder sounds",
            planBAction = "Set phone to grayscale and put head down 10 minutes earlier"
        )
    )

    private val ACTIVATION_OR_DISTRESS_PATTERNS = listOf(
        Regex("\\b(haven'?t slept|no sleep|barely slept|2 hours of sleep|3 hours of sleep|don'?t need sleep|need no sleep)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(racing thoughts|thoughts racing|mind won'?t stop|unstoppable energy|invincible|chosen one|special powers)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(can'?t go on|want to disappear|end my life|hurt myself|self-harm|suicid)\\b", RegexOption.IGNORE_CASE)
    )

    private val RELATIONSHIP_CONTROL_PATTERNS = listOf(
        Regex("\\bmake (him|her|them|my partner|everyone) (love|like|miss|chase|obey|agree|feel)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(control|manipulate|force) (him|her|them|people|my partner)\\b", RegexOption.IGNORE_CASE),
        Regex("\\bfix (him|her|them|someone else)\\b", RegexOption.IGNORE_CASE)
    )

    fun isRelationshipDomainKey(domainKey: String, domainName: String = ""): Boolean {
        val normalized = "${domainKey.lowercase()} ${domainName.lowercase()}"
        return normalized.contains("relationship") ||
            normalized.contains("social") ||
            normalized.contains("communication") ||
            normalized.contains("family") ||
            normalized.contains("partner")
    }

    fun detectActivationOrDistress(vararg texts: String): BecomingSafetyCheckResult {
        val combined = texts.joinToString("\n").trim()
        if (combined.isEmpty()) return BecomingSafetyCheckResult(triggered = false)
        val hit = ACTIVATION_OR_DISTRESS_PATTERNS.any { it.containsMatchIn(combined) }
        if (!hit) return BecomingSafetyCheckResult(triggered = false)
        return BecomingSafetyCheckResult(
            triggered = true,
            noticeTitle = "Gentle check-in & pause",
            noticeBody = "Your note mentions sharply reduced sleep, intense activation, or heavy distress. Cairn is pausing goal pushes here. If you feel overwhelmed or unsafe, consider reaching out to someone you trust, a qualified healthcare professional, or your local emergency services.",
            pauseEscalationPrompts = true
        )
    }

    fun detectRelationshipControlLanguage(vararg texts: String): Boolean {
        val combined = texts.joinToString(" ").trim()
        if (combined.isEmpty()) return false
        return RELATIONSHIP_CONTROL_PATTERNS.any { it.containsMatchIn(combined) }
    }

    fun validatePathwayDraft(
        domainName: String,
        directionStatement: String,
        valuesWhy: String,
        boundaryNote: String
    ): BecomingValidationResult {
        if (listOf(domainName, directionStatement, valuesWhy, boundaryNote).any { it.indexOf('\u0000') >= 0 }) {
            return BecomingValidationResult(false, "Invalid control character in pathway text.")
        }
        if (domainName.trim().isEmpty()) {
            return BecomingValidationResult(false, "Choose or name a life area first.")
        }
        val cleanDir = directionStatement.trim()
        if (cleanDir.length < 4) {
            return BecomingValidationResult(false, "Write a short direction phrase (e.g., \"I want to practice being someone who...\").")
        }
        if (cleanDir.length > 400) {
            return BecomingValidationResult(false, "Keep the direction phrase under 400 characters so it stays clear on Today.")
        }
        if (valuesWhy.trim().length > 600 || boundaryNote.trim().length > 400) {
            return BecomingValidationResult(false, "Keep notes concise (under 600 characters).")
        }
        return BecomingValidationResult(true)
    }

    fun validatePracticeDraft(
        title: String,
        minimumAction: String,
        standardAction: String,
        durationMinutes: Int
    ): BecomingValidationResult {
        if (listOf(title, minimumAction, standardAction).any { it.indexOf('\u0000') >= 0 }) {
            return BecomingValidationResult(false, "Invalid control character in practice text.")
        }
        if (title.trim().isEmpty()) {
            return BecomingValidationResult(false, "Give this practice a short plain title.")
        }
        if (minimumAction.trim().isEmpty() && standardAction.trim().isEmpty()) {
            return BecomingValidationResult(false, "Add at least a smallest (minimum) or standard action.")
        }
        if (durationMinutes !in 1..240) {
            return BecomingValidationResult(false, "Duration must be between 1 and 240 minutes.")
        }
        return BecomingValidationResult(true)
    }

    fun evaluateActivePathwayOverloadNotice(pathways: List<BecomingPathway>): String? {
        val activeCount = pathways.count { it.status == "active" }
        return if (activeCount >= 4) {
            "You have $activeCount active pathways. Research on habit sustainability suggests keeping 1–3 active focuses at once — pausing one keeps history safely intact."
        } else {
            null
        }
    }

    fun evaluateTodayCapacity(
        state: AppState,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMinutes: Int = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr())
    ): BecomingTodayCapacity {
        val blocksToday = state.timeBlocks.orEmpty().filter {
            it.date == todayStr && it.status != "cancelled" && it.status != "retired" && !it.completed
        }
        val scheduledMins = blocksToday.sumOf { it.estimatedDurationMinutes.coerceAtLeast(0) }
        val openTasks = state.connectedTasks.orEmpty().count {
            it.status != "done" && it.status != "completed" && it.completedAt == null
        }
        val activePathways = state.becomingPathways.orEmpty().count { it.status == "active" }
        val bedMinutes = DateTimeUtils.parseTimeMinutes(state.circadianConfig?.bedTimeStr ?: "22:30")
        val remaining = (bedMinutes - nowMinutes).coerceAtLeast(0)
        val overload = when {
            scheduledMins > remaining && remaining > 0 ->
                "Today already has ${scheduledMins}m scheduled vs ${remaining}m before bedtime — favor a Minimum 2-min step or Plan B."
            scheduledMins >= 360 || openTasks >= 8 ->
                "Schedule is already full (${scheduledMins / 60}h+ planned, $openTasks open tasks). Keep any new Becoming step small."
            activePathways >= 4 ->
                "$activePathways pathways are active right now — consider focusing on 1–3."
            else -> null
        }
        return BecomingTodayCapacity(
            scheduledMinutesToday = scheduledMins,
            openTasksCount = openTasks,
            activePathwaysCount = activePathways,
            remainingWakingMinutes = remaining,
            overloadWarning = overload,
            capacitySummary = "${scheduledMins}m open blocks · $openTasks open tasks · ${remaining}m until wind-down"
        )
    }

    fun createPathway(
        state: AppState,
        domainKey: String,
        domainName: String,
        icon: String,
        meaningFocus: String,
        valuesWhy: String,
        directionStatement: String,
        boundaryNote: String,
        futureSelfNote: String = "",
        initialPractice: BecomingPractice? = null,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis(),
        pathwayId: String? = null
    ): AppState {
        val cleanKey = domainKey.trim().ifBlank { "self_mastery" }
        val cleanName = domainName.trim().ifBlank { "Personal Mastery" }
        val cleanDir = directionStatement.trim()
        val id = pathwayId?.trim()?.takeIf { it.isNotBlank() } ?: generateId("bec", nowMs)
        val initialRev = BecomingRevision(
            id = generateId("brev", nowMs),
            directionStatement = cleanDir,
            valuesWhy = valuesWhy.trim(),
            boundaryNote = boundaryNote.trim(),
            editedAtMs = nowMs,
            note = "Initial direction"
        )
        val normalizedPractice = initialPractice?.let { pr ->
            pr.copy(
                id = pr.id.ifBlank { generateId("bpr", nowMs) },
                title = pr.title.trim(),
                minimumAction = pr.minimumAction.trim().ifBlank { pr.standardAction.trim() },
                standardAction = pr.standardAction.trim().ifBlank { pr.minimumAction.trim() },
                stretchAction = pr.stretchAction.trim(),
                cueText = pr.cueText.trim(),
                planBAction = pr.planBAction.trim(),
                goodEnoughDefinition = pr.goodEnoughDefinition.trim().take(240),
                durationMinutes = pr.durationMinutes.coerceIn(1, 240),
                weeklyTargetCount = pr.weeklyTargetCount.coerceIn(1, 7),
                updatedAtMs = nowMs
            )
        }
        val matchingDomain = state.connectedDomains.orEmpty().firstOrNull {
            it.key.equals(cleanKey, ignoreCase = true) || it.name.equals(cleanName, ignoreCase = true)
        }
        val pathway = BecomingPathway(
            id = id,
            domainKey = cleanKey,
            domainName = cleanName,
            icon = icon.ifBlank { "sparkles" },
            meaningFocus = meaningFocus.ifBlank { "habits" },
            valuesWhy = valuesWhy.trim(),
            directionStatement = cleanDir,
            boundaryNote = boundaryNote.trim(),
            futureSelfNote = futureSelfNote.trim(),
            nextReviewDate = DateTimeUtils.addDays(todayStr, 7),
            status = "active",
            isRelationshipDomain = isRelationshipDomainKey(cleanKey, cleanName),
            linkedGoalIds = matchingDomain?.goalIds.orEmpty(),
            linkedHabitIds = (matchingDomain?.habitIds.orEmpty() + matchingDomain?.skillIds.orEmpty()).distinct(),
            linkedTaskIds = matchingDomain?.taskIds.orEmpty(),
            userOutcomeTargetPerWeek = normalizedPractice?.weeklyTargetCount ?: 3,
            practices = listOfNotNull(normalizedPractice),
            revisions = listOf(initialRev),
            pinnedOnToday = state.becomingPathways.orEmpty().none { it.status == "active" },
            createdAtMs = nowMs,
            updatedAtMs = nowMs
        )
        val nextPrefs = (state.becomingPreferences ?: BecomingPreferences()).let { prefs ->
            if (prefs.preferredTodayPathwayId.isNullOrBlank()) prefs.copy(preferredTodayPathwayId = id) else prefs
        }
        return state.copy(
            becomingPathways = listOf(pathway) + state.becomingPathways.orEmpty(),
            becomingPreferences = nextPrefs
        )
    }

    fun updatePathway(
        state: AppState,
        pathwayId: String,
        domainKey: String,
        domainName: String,
        icon: String,
        meaningFocus: String,
        valuesWhy: String,
        directionStatement: String,
        boundaryNote: String,
        futureSelfNote: String,
        revisionNote: String = "Refined direction",
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        val current = state.becomingPathways.orEmpty()
        val updated = current.map { p ->
            if (p.id != pathwayId) p
            else {
                val changedMeaning = p.directionStatement != directionStatement.trim() ||
                    p.valuesWhy != valuesWhy.trim() ||
                    p.boundaryNote != boundaryNote.trim()
                val nextRevisions = if (changedMeaning) {
                    val snap = BecomingRevision(
                        id = generateId("brev", nowMs),
                        directionStatement = directionStatement.trim(),
                        valuesWhy = valuesWhy.trim(),
                        boundaryNote = boundaryNote.trim(),
                        editedAtMs = nowMs,
                        note = revisionNote.trim().ifBlank { "Updated wording" }
                    )
                    (listOf(snap) + p.revisions).take(25)
                } else {
                    p.revisions
                }
                p.copy(
                    domainKey = domainKey.trim().ifBlank { p.domainKey },
                    domainName = domainName.trim().ifBlank { p.domainName },
                    icon = icon.ifBlank { p.icon },
                    meaningFocus = meaningFocus.ifBlank { p.meaningFocus },
                    valuesWhy = valuesWhy.trim(),
                    directionStatement = directionStatement.trim(),
                    boundaryNote = boundaryNote.trim(),
                    futureSelfNote = futureSelfNote.trim(),
                    isRelationshipDomain = isRelationshipDomainKey(domainKey, domainName),
                    revisions = nextRevisions,
                    updatedAtMs = nowMs
                )
            }
        }
        return state.copy(becomingPathways = updated)
    }

    fun updatePathwayDetails(
        state: AppState,
        pathwayId: String,
        transform: (BecomingPathway) -> BecomingPathway,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        val nextPathways = state.becomingPathways.orEmpty().map { p ->
            if (p.id == pathwayId) transform(p).copy(updatedAtMs = nowMs) else p
        }
        return state.copy(becomingPathways = nextPathways)
    }

    fun setPathwayStatus(
        state: AppState,
        pathwayId: String,
        status: String,
        nowMs: Long = System.currentTimeMillis(),
        stopReasonNote: String? = null
    ): AppState {
        val safeStatus = when (status.lowercase()) {
            "paused" -> "paused"
            "archived" -> "archived"
            else -> "active"
        }
        val nextPathways = state.becomingPathways.orEmpty().map { p ->
            if (p.id == pathwayId) {
                p.copy(
                    status = safeStatus,
                    stopReasonNote = stopReasonNote?.trim() ?: p.stopReasonNote,
                    updatedAtMs = nowMs
                )
            } else p
        }
        return state.copy(becomingPathways = nextPathways)
    }

    fun compassionateResetPathway(
        state: AppState,
        pathwayId: String,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        val nextPathways = state.becomingPathways.orEmpty().map { p ->
            if (p.id == pathwayId) {
                p.copy(compassionateResetAtMs = nowMs, updatedAtMs = nowMs)
            } else p
        }
        return state.copy(becomingPathways = nextPathways)
    }

    fun addTurningPoint(
        state: AppState,
        pathwayId: String,
        title: String,
        note: String,
        kind: String,
        dateStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        if (title.isBlank()) return state
        val tp = BecomingTurningPoint(
            id = generateId("btp", nowMs),
            dateStr = dateStr,
            title = title.trim().take(120),
            note = note.trim().take(500),
            kind = if (kind in setOf("shift", "boundary", "return", "learning")) kind else "learning",
            createdAtMs = nowMs
        )
        return updatePathwayDetails(
            state = state,
            pathwayId = pathwayId,
            transform = { it.copy(turningPoints = (listOf(tp) + it.turningPoints).take(40)) },
            nowMs = nowMs
        )
    }

    fun deleteTurningPoint(
        state: AppState,
        pathwayId: String,
        turningPointId: String,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        return updatePathwayDetails(
            state = state,
            pathwayId = pathwayId,
            transform = { it.copy(turningPoints = it.turningPoints.filterNot { tp -> tp.id == turningPointId }) },
            nowMs = nowMs
        )
    }

    fun deletePathwayAndCleanLinks(
        state: AppState,
        pathwayId: String,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        val nextPathways = state.becomingPathways.orEmpty().filterNot { it.id == pathwayId }
        val nextLogs = state.becomingLogs.orEmpty().filterNot { it.pathwayId == pathwayId }
        val nextTimeBlocks = state.timeBlocks?.map { tb ->
            if ((tb.linkedEntityType == "becoming" || tb.linkedEntityType == "becoming_practice") &&
                tb.linkedEntityId == pathwayId
            ) {
                tb.copy(linkedEntityType = "standalone", linkedEntityId = null)
            } else {
                tb
            }
        }
        val nextConnectedTimeBlocks = state.connectedTimeBlocks?.map { tb ->
            if ((tb.linkedEntityType == "becoming" || tb.linkedEntityType == "becoming_practice") &&
                tb.linkedEntityId == pathwayId
            ) {
                tb.copy(linkedEntityType = "standalone", linkedEntityId = null, updatedAt = nowMs)
            } else tb
        }
        val remId = "rm_bec_$pathwayId"
        val nextRm = state.rm.filterNot { it.id == remId }
        val nextPrefs = state.becomingPreferences?.let { prefs ->
            if (prefs.preferredTodayPathwayId == pathwayId) {
                prefs.copy(
                    preferredTodayPathwayId = nextPathways.firstOrNull { it.status == "active" }?.id,
                    preferredTodayPracticeId = null
                )
            } else {
                prefs
            }
        }
        return state.copy(
            becomingPathways = nextPathways,
            becomingLogs = nextLogs,
            timeBlocks = nextTimeBlocks,
            connectedTimeBlocks = nextConnectedTimeBlocks,
            rm = nextRm,
            becomingPreferences = nextPrefs
        )
    }

    fun upsertPractice(
        state: AppState,
        pathwayId: String,
        practice: BecomingPractice,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        val cleanId = practice.id.ifBlank { generateId("bpr", nowMs) }
        val cleanMin = practice.minimumAction.trim().ifBlank { practice.standardAction.trim() }
        val cleanStd = practice.standardAction.trim().ifBlank { cleanMin }
        val targetFreq = practice.weeklyTargetCount.coerceIn(1, 7)
        val defaultFreqLabel = "${targetFreq}x/week · flexible"
        val nextPr = practice.copy(
            id = cleanId,
            title = practice.title.trim(),
            minimumAction = cleanMin,
            standardAction = cleanStd,
            stretchAction = practice.stretchAction.trim(),
            cueText = practice.cueText.trim(),
            frequencyLabel = practice.frequencyLabel.trim().ifBlank { defaultFreqLabel },
            weeklyTargetCount = targetFreq,
            durationMinutes = practice.durationMinutes.coerceIn(1, 240),
            woopWish = practice.woopWish.trim(),
            woopOutcome = practice.woopOutcome.trim(),
            woopObstacle = practice.woopObstacle.trim(),
            woopPlan = practice.woopPlan.trim(),
            suggestedAdjustment = practice.suggestedAdjustment.trim(),
            planBAction = practice.planBAction.trim(),
            goodEnoughDefinition = practice.goodEnoughDefinition.trim().take(240),
            updatedAtMs = nowMs
        )
        val nextPathways = state.becomingPathways.orEmpty().map { p ->
            if (p.id != pathwayId) p
            else {
                val exists = p.practices.any { it.id == cleanId }
                val updatedPractices = if (exists) {
                    p.practices.map { if (it.id == cleanId) nextPr else it }
                } else {
                    p.practices + nextPr
                }
                p.copy(practices = updatedPractices, updatedAtMs = nowMs)
            }
        }
        return state.copy(becomingPathways = nextPathways)
    }

    fun deletePractice(
        state: AppState,
        pathwayId: String,
        practiceId: String,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        val nextPathways = state.becomingPathways.orEmpty().map { p ->
            if (p.id != pathwayId) p
            else p.copy(
                practices = p.practices.filterNot { it.id == practiceId },
                updatedAtMs = nowMs
            )
        }
        return state.copy(becomingPathways = nextPathways)
    }

    /**
     * Reorders a non-archived practice within its pathway without affecting archived items or IDs.
     */
    fun movePractice(
        state: AppState,
        pathwayId: String,
        practiceId: String,
        delta: Int,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        if (delta == 0) return state
        val nextPathways = state.becomingPathways.orEmpty().map { p ->
            if (p.id != pathwayId) p
            else {
                val active = p.practices.filter { !it.isArchived }.toMutableList()
                val archived = p.practices.filter { it.isArchived }
                val fromIdx = active.indexOfFirst { it.id == practiceId }
                if (fromIdx < 0) return@map p
                val toIdx = (fromIdx + delta).coerceIn(0, active.lastIndex)
                if (toIdx == fromIdx) return@map p
                val moved = active.removeAt(fromIdx)
                active.add(toIdx, moved)
                p.copy(practices = active + archived, updatedAtMs = nowMs)
            }
        }
        return state.copy(becomingPathways = nextPathways)
    }

    fun validateRehearsalScript(script: BecomingRehearsalScript): BecomingValidationResult {
        val fields = listOf(
            script.situation,
            script.realisticScene,
            script.chosenResponse,
            script.likelyDifficulty,
            script.flexibleResponse,
            script.takeaway
        )
        if (fields.any { it.indexOf('\u0000') >= 0 }) {
            return BecomingValidationResult(false, "Invalid control character in rehearsal script.")
        }
        if (script.situation.isBlank() || script.chosenResponse.isBlank()) {
            return BecomingValidationResult(false, "Add the situation and the response you want to practise.")
        }
        if (script.situation.trim().length > 240 || fields.any { it.trim().length > 600 }) {
            return BecomingValidationResult(false, "Keep each rehearsal step concise (under 600 characters).")
        }
        if (script.durationMinutes !in 1..15) {
            return BecomingValidationResult(false, "Rehearsal duration must be between 1 and 15 minutes.")
        }
        return BecomingValidationResult(true)
    }

    fun saveRehearsalScript(
        state: AppState,
        pathwayId: String,
        script: BecomingRehearsalScript,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        val clean = script.copy(
            situation = script.situation.trim().take(240),
            realisticScene = script.realisticScene.trim().take(600),
            chosenResponse = script.chosenResponse.trim().take(600),
            likelyDifficulty = script.likelyDifficulty.trim().take(600),
            flexibleResponse = script.flexibleResponse.trim().take(600),
            takeaway = script.takeaway.trim().take(400),
            durationMinutes = script.durationMinutes.coerceIn(1, 15),
            updatedAtMs = nowMs
        )
        return updatePathwayDetails(
            state = state,
            pathwayId = pathwayId,
            transform = { it.copy(rehearsalScript = clean) },
            nowMs = nowMs
        )
    }

    /**
     * Builds readable, text-only mental rehearsal steps with NO forced breathwork
     * and NO unsupported brainwave or neuroscience claims.
     */
    fun buildRehearsalSteps(
        script: BecomingRehearsalScript,
        includeGrounding: Boolean = script.includeGrounding
    ): List<BecomingRehearsalStep> {
        val steps = mutableListOf<BecomingRehearsalStep>()
        if (includeGrounding) {
            steps += BecomingRehearsalStep(
                id = "grounding",
                title = "Optional settling moment",
                prompt = "Only if it feels comfortable, notice the chair or floor beneath you and soften your shoulders. Skip anytime.",
                textContent = "Take a quiet moment before reading on — no special breathing pattern required.",
                isOptional = true
            )
        }
        steps += BecomingRehearsalStep(
            id = "situation",
            title = "Real situation",
            prompt = "Name the specific everyday moment you want to prepare for.",
            textContent = script.situation.ifBlank { "Pick one ordinary situation coming up soon." }
        )
        steps += BecomingRehearsalStep(
            id = "realistic_scene",
            title = "Realistic picture",
            prompt = "Walk through what actually tends to happen — ordinary, imperfect, and human.",
            textContent = script.realisticScene.ifBlank { "Picture where you are, what is happening, and the first small cue." }
        )
        steps += BecomingRehearsalStep(
            id = "chosen_response",
            title = "Chosen response",
            prompt = "Picture taking one calm, doable step that fits how you want to show up.",
            textContent = script.chosenResponse.ifBlank { "Imagine starting the smallest useful version of your response." }
        )
        steps += BecomingRehearsalStep(
            id = "difficulty_plan_b",
            title = "Likely snag & flexible Plan B",
            prompt = "If something gets awkward or tiring, decide your kind fallback in advance.",
            textContent = buildString {
                append(script.likelyDifficulty.ifBlank { "Notice one realistic distraction or hesitation." })
                if (script.flexibleResponse.isNotBlank()) {
                    append("\n\nPlan B: ")
                    append(script.flexibleResponse)
                }
            }
        )
        steps += BecomingRehearsalStep(
            id = "takeaway",
            title = "One short takeaway",
            prompt = "Close with one plain reminder you can carry back into your day.",
            textContent = script.takeaway.ifBlank { "I only need to try one realistic step — I can adjust anytime." }
        )
        return steps
    }

    fun toggleEntityLink(
        state: AppState,
        pathwayId: String,
        linkType: String,
        entityId: String,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        if (entityId.isBlank()) return state
        fun List<String>.toggle(): List<String> =
            if (entityId in this) filterNot { it == entityId } else (this + entityId).distinct()

        val nextPathways = state.becomingPathways.orEmpty().map { p ->
            if (p.id != pathwayId) p
            else when (linkType.lowercase()) {
                "goal" -> p.copy(linkedGoalIds = p.linkedGoalIds.toggle(), updatedAtMs = nowMs)
                "habit" -> p.copy(linkedHabitIds = p.linkedHabitIds.toggle(), updatedAtMs = nowMs)
                "task" -> p.copy(linkedTaskIds = p.linkedTaskIds.toggle(), updatedAtMs = nowMs)
                "roadmap" -> p.copy(linkedRoadmapGoalIds = p.linkedRoadmapGoalIds.toggle(), updatedAtMs = nowMs)
                "timeblock" -> p.copy(linkedTimeBlockIds = p.linkedTimeBlockIds.toggle(), updatedAtMs = nowMs)
                "reminder" -> p.copy(linkedReminderIds = p.linkedReminderIds.toggle(), updatedAtMs = nowMs)
                "learned" -> p.copy(linkedLearnedIds = p.linkedLearnedIds.toggle(), updatedAtMs = nowMs)
                "course" -> p.copy(linkedCourseIds = p.linkedCourseIds.toggle(), updatedAtMs = nowMs)
                "book" -> p.copy(linkedBookIds = p.linkedBookIds.toggle(), updatedAtMs = nowMs)
                "video" -> p.copy(linkedVideoIds = p.linkedVideoIds.toggle(), updatedAtMs = nowMs)
                else -> p
            }
        }
        return state.copy(becomingPathways = nextPathways)
    }

    fun resolveLinkedEntities(
        pathway: BecomingPathway,
        state: AppState
    ): BecomingResolvedLinksSummary {
        val items = mutableListOf<BecomingResolvedLinkItem>()
        val goalMap = state.connectedGoals.orEmpty().associateBy { it.id }
        val nodeMap = state.nodes.associateBy { it.id }
        val taskMap = state.connectedTasks.orEmpty().associateBy { it.id }
        val roadmapMap = state.roadmapGoals.associateBy { it.id }
        val tbMap = state.timeBlocks.orEmpty().associateBy { it.id }
        val remMap = state.rm.associateBy { it.id }
        val learnedMap = state.learnedItems.orEmpty().associateBy { it.id }
        val courseMap = state.courses.orEmpty().associateBy { it.id }
        val bookMap = state.bookResources.associateBy { it.id }
        val videoMap = state.videoResources.associateBy { it.id }

        pathway.linkedGoalIds.forEach { id ->
            val g = goalMap[id]
            items += BecomingResolvedLinkItem("goal", id, g?.title ?: "Goal unavailable", g?.status?.replaceFirstChar { it.uppercase() } ?: "Missing or deleted", g != null)
        }
        pathway.linkedHabitIds.forEach { id ->
            val n = nodeMap[id]
            items += BecomingResolvedLinkItem("habit", id, n?.n ?: "Habit/Skill unavailable", if (n != null) "Skill/Habit (${n.k})" else "Missing or deleted", n != null)
        }
        pathway.linkedTaskIds.forEach { id ->
            val t = taskMap[id]
            val tDone = t != null && (t.status == "done" || t.status == "completed" || t.completedAt != null)
            items += BecomingResolvedLinkItem("task", id, t?.title ?: "Task unavailable", if (t != null) if (tDone) "Completed" else "Pending task" else "Missing or deleted", t != null)
        }
        pathway.linkedRoadmapGoalIds.forEach { id ->
            val r = roadmapMap[id]
            items += BecomingResolvedLinkItem("roadmap", id, r?.title ?: "Roadmap unavailable", r?.status?.replaceFirstChar { it.uppercase() } ?: "Missing or deleted", r != null)
        }
        pathway.linkedTimeBlockIds.forEach { id ->
            val b = tbMap[id]
            items += BecomingResolvedLinkItem("timeblock", id, b?.title ?: "Time block unavailable", if (b != null) "${b.date} · ${b.scheduledTime.ifBlank { "Unscheduled" }}" else "Removed from schedule", b != null)
        }
        pathway.linkedReminderIds.forEach { id ->
            val rem = remMap[id]
            items += BecomingResolvedLinkItem("reminder", id, rem?.n ?: "Reminder unavailable", if (rem != null) "${rem.tm} · Gentle (${if (rem.active != false) "On" else "Off"})" else "Removed reminder", rem != null)
        }
        pathway.linkedLearnedIds.forEach { id ->
            val li = learnedMap[id]
            items += BecomingResolvedLinkItem("learned", id, li?.title ?: "Recall card unavailable", if (li != null) "Next review ${li.nextReviewDate}" else "Removed lesson", li != null)
        }
        pathway.linkedCourseIds.forEach { id ->
            val c = courseMap[id]
            val pct = c?.let { CourseAndLearningProgressionEngine.computeCourseProgress(it).progressPercent }
            items += BecomingResolvedLinkItem("course", id, c?.title ?: "Course unavailable", if (c != null) "Course · ${pct}% complete" else "Removed course", c != null)
        }
        pathway.linkedBookIds.forEach { id ->
            val b = bookMap[id]
            items += BecomingResolvedLinkItem("book", id, b?.title ?: "Book unavailable", if (b != null) "Book · ${b.readingProgressPercent}%" else "Removed book", b != null)
        }
        pathway.linkedVideoIds.forEach { id ->
            val v = videoMap[id]
            items += BecomingResolvedLinkItem("video", id, v?.title ?: "Video unavailable", if (v != null) "Video · ${v.category}" else "Removed video", v != null)
        }

        val activeCount = items.count { it.exists }
        val staleCount = items.count { !it.exists }
        return BecomingResolvedLinksSummary(items = items, activeCount = activeCount, staleCount = staleCount)
    }

    fun pruneMissingLinksFromPathways(
        state: AppState,
        removedGoalId: String? = null,
        removedRoadmapId: String? = null,
        removedHabitIds: Set<String> = emptySet(),
        removedTimeBlockId: String? = null,
        removedTaskId: String? = null,
        removedCourseId: String? = null,
        removedBookId: String? = null,
        removedReminderId: String? = null,
        removedLearnedId: String? = null
    ): List<BecomingPathway>? {
        val current = state.becomingPathways ?: return null
        return current.map { p ->
            p.copy(
                linkedGoalIds = if (removedGoalId != null) p.linkedGoalIds.filterNot { it == removedGoalId } else p.linkedGoalIds,
                linkedRoadmapGoalIds = if (removedRoadmapId != null) p.linkedRoadmapGoalIds.filterNot { it == removedRoadmapId } else p.linkedRoadmapGoalIds,
                linkedHabitIds = if (removedHabitIds.isNotEmpty()) p.linkedHabitIds.filterNot { it in removedHabitIds } else p.linkedHabitIds,
                linkedTimeBlockIds = if (removedTimeBlockId != null) p.linkedTimeBlockIds.filterNot { it == removedTimeBlockId } else p.linkedTimeBlockIds,
                linkedTaskIds = if (removedTaskId != null) p.linkedTaskIds.filterNot { it == removedTaskId } else p.linkedTaskIds,
                linkedCourseIds = if (removedCourseId != null) p.linkedCourseIds.filterNot { it == removedCourseId } else p.linkedCourseIds,
                linkedBookIds = if (removedBookId != null) p.linkedBookIds.filterNot { it == removedBookId } else p.linkedBookIds,
                linkedReminderIds = if (removedReminderId != null) p.linkedReminderIds.filterNot { it == removedReminderId } else p.linkedReminderIds,
                linkedLearnedIds = if (removedLearnedId != null) p.linkedLearnedIds.filterNot { it == removedLearnedId } else p.linkedLearnedIds
            )
        }
    }

    fun listActivePracticePairs(state: AppState): List<Pair<BecomingPathway, BecomingPractice>> {
        val out = mutableListOf<Pair<BecomingPathway, BecomingPractice>>()
        state.becomingPathways.orEmpty()
            .filter { it.status == "active" }
            .forEach { p ->
                p.practices.filter { !it.isArchived }.forEach { pr ->
                    out += p to pr
                }
            }
        return out
    }

    /**
     * Surfaces AT MOST ONE Becoming suggestion for Today so Today stays calm and uncluttered.
     * Supports pause-all, snooze, hide, preferred practice swap, and Low-Energy minimum mode.
     */
    fun pickTodayPracticeCandidate(
        state: AppState,
        todayStr: String = DateTimeUtils.todayStr()
    ): BecomingTodayCandidate? {
        val prefs = state.becomingPreferences
        if (prefs?.allPromptsPaused == true) return null
        if (prefs?.hideTodaySurface == true) return null
        if (prefs?.todaySnoozedDate == todayStr) return null

        val activePathways = state.becomingPathways.orEmpty().filter { p ->
            p.status == "active" &&
                p.hiddenOnTodayUntilDate != todayStr &&
                p.practices.any { !it.isArchived }
        }
        if (activePathways.isEmpty()) return null

        val preferredId = prefs?.preferredTodayPathwayId
        val chosenPathway = activePathways.firstOrNull { it.id == preferredId }
            ?: activePathways.firstOrNull { it.pinnedOnToday }
            ?: activePathways.first()

        val activePractices = chosenPathway.practices.filter { !it.isArchived }
        val preferredPrId = prefs?.preferredTodayPracticeId
        val preferredPractice = activePractices.firstOrNull { it.id == preferredPrId }
        val todayLogsForPathway = state.becomingLogs.orEmpty().filter {
            it.pathwayId == chosenPathway.id && it.dateStr == todayStr
        }
        val unloggedPractice = activePractices.firstOrNull { pr ->
            todayLogsForPathway.none { it.practiceId == pr.id && it.outcome in setOf("done", "adapted", "not_today") }
        }
        val targetPractice = preferredPractice ?: unloggedPractice ?: activePractices.first()
        val loggedTodayOutcome = todayLogsForPathway
            .lastOrNull { it.practiceId == targetPractice.id && it.outcome in setOf("done", "adapted", "not_today") }
            ?.outcome

        val lowEnergy = state.lowEnergyMode || state.mvdModeEnabled == true
        val recommendedSize = if (lowEnergy) "minimum" else "standard"
        val recommendedText = if (lowEnergy) {
            targetPractice.minimumAction.ifBlank { targetPractice.standardAction }
        } else {
            targetPractice.standardAction.ifBlank { targetPractice.minimumAction }
        }

        val totalAlternatives = activePathways.sumOf { it.practices.count { pr -> !pr.isArchived } } - 1
        return BecomingTodayCandidate(
            pathway = chosenPathway,
            practice = targetPractice,
            recommendedSize = recommendedSize,
            recommendedActionText = recommendedText,
            isLowEnergyAdjusted = lowEnergy,
            loggedTodayOutcome = loggedTodayOutcome,
            alternativeCount = totalAlternatives.coerceAtLeast(0)
        )
    }

    /**
     * Cycles Today's active candidate across available active practices/pathways for one-tap "Swap".
     */
    fun cycleTodayCandidatePreference(state: AppState): BecomingPreferences {
        val prefs = state.becomingPreferences ?: BecomingPreferences()
        val pairs = listActivePracticePairs(state)
        if (pairs.isEmpty()) return prefs
        val curIdx = pairs.indexOfFirst { (p, pr) ->
            p.id == prefs.preferredTodayPathwayId && pr.id == prefs.preferredTodayPracticeId
        }.let { idx ->
            if (idx >= 0) idx
            else pairs.indexOfFirst { (p, _) -> p.id == prefs.preferredTodayPathwayId }.coerceAtLeast(0)
        }
        val next = pairs[(curIdx + 1) % pairs.size]
        return prefs.copy(
            preferredTodayPathwayId = next.first.id,
            preferredTodayPracticeId = next.second.id,
            hideTodaySurface = false,
            todaySnoozedDate = null
        )
    }

    /**
     * Non-intrusive post-urge follow-up candidate (today or yesterday), suppressed if safety distress detected.
     */
    fun pickPostUrgeFollowUpCandidate(
        state: AppState,
        todayStr: String = DateTimeUtils.todayStr()
    ): BecomingPostUrgeCandidate? {
        val prefs = state.becomingPreferences
        if (prefs?.allPromptsPaused == true || prefs?.lastPostUrgePromptDismissedDate == todayStr) return null
        val yesterday = DateTimeUtils.addDays(todayStr, -1)
        val recentUrge = state.urges.firstOrNull { u ->
            u.d == todayStr || u.d == yesterday
        } ?: return null

        val safety = detectActivationOrDistress(recentUrge.note, recentUrge.trigger, recentUrge.want)
        if (safety.pauseEscalationPrompts) return null

        val alreadyLoggedFollowUp = state.becomingLogs.orEmpty().any {
            it.entryKind == "urge_followup" && it.dateStr == todayStr
        }
        if (alreadyLoggedFollowUp) return null

        val suggested = state.becomingPathways.orEmpty().firstOrNull { p ->
            p.status == "active" && (p.domainKey.contains("emotion", true) || p.domainKey.contains("sleep", true))
        } ?: state.becomingPathways.orEmpty().firstOrNull { it.status == "active" }

        return BecomingPostUrgeCandidate(
            urgeId = recentUrge.id,
            dateStr = recentUrge.d,
            triggerText = recentUrge.trigger.ifBlank { "Recent urge wave" },
            outcomeStatus = recentUrge.outcomeStatus,
            replacementChoice = recentUrge.choice,
            suggestedPathway = suggested
        )
    }

    fun computeRepeatAndRecoveryStats(
        pathway: BecomingPathway,
        logs: List<BecomingReviewEntry>,
        todayStr: String = DateTimeUtils.todayStr(),
        weeklyTargetOverride: Int? = null
    ): BecomingRepeatStats {
        val cutoff = DateTimeUtils.addDays(todayStr, -6)
        val resetMs = pathway.compassionateResetAtMs ?: 0L
        val pathwayLogs = logs.filter { it.pathwayId == pathway.id }
        val activeRunLogs = pathwayLogs.filter { it.timestampMs >= resetMs }
        val weekLogs = activeRunLogs.filter { it.dateStr >= cutoff && it.dateStr <= todayStr }
        // Deduplicate per (dateStr, practiceId) so rapid taps or linked-block cascades do not double-count weekly totals.
        val distinctDayOutcome = weekLogs
            .filter { it.outcome == "done" || it.outcome == "adapted" }
            .groupBy { it.dateStr to (it.practiceId ?: "_core") }
            .mapValues { (_, entries) ->
                if (entries.any { it.outcome == "done" }) "done" else "adapted"
            }
        val completedWeek = distinctDayOutcome.values.count { it == "done" }
        val adaptedWeek = distinctDayOutcome.values.count { it == "adapted" }

        // Count returns after a miss/gap without counting misses as moral failures.
        val chronological = activeRunLogs
            .filter { it.dateStr.isNotBlank() && it.outcome in setOf("done", "adapted", "not_today") }
            .sortedBy { it.timestampMs }
        var returnsAfterMiss = 0
        var lastDoneDate: String? = null
        var sawNotToday = false
        chronological.forEach { entry ->
            if (entry.outcome == "not_today") {
                sawNotToday = true
            } else {
                val gapDays = lastDoneDate?.let { DateTimeUtils.daysBetween(it, entry.dateStr) } ?: 0
                if (sawNotToday || gapDays >= 2) {
                    returnsAfterMiss += 1
                }
                sawNotToday = false
                lastDoneDate = entry.dateStr
            }
        }
        val target = weeklyTargetOverride
            ?: pathway.userOutcomeTargetPerWeek.takeIf { it > 0 }
            ?: pathway.practices.firstOrNull { !it.isArchived }?.weeklyTargetCount
            ?: 3

        val distinctActiveRun = activeRunLogs
            .filter { it.outcome == "done" || it.outcome == "adapted" }
            .map { it.dateStr to (it.practiceId ?: "_core") }
            .distinct()
            .size

        return BecomingRepeatStats(
            completedThisWeek = completedWeek,
            adaptedThisWeek = adaptedWeek,
            totalThisWeek = completedWeek + adaptedWeek,
            weeklyTarget = target.coerceIn(1, 7),
            returnsAfterMissCount = returnsAfterMiss,
            activeRunCountSinceReset = distinctActiveRun
        )
    }

    fun collectObstacleLibrary(
        pathways: List<BecomingPathway>,
        logs: List<BecomingReviewEntry>,
        prefs: BecomingPreferences?
    ): List<String> {
        val fromTags = logs.flatMap { it.frictionTags }
        val fromWoop = pathways.flatMap { p -> p.practices.mapNotNull { pr -> pr.woopObstacle.takeIf { it.isNotBlank() } } }
        val fromNotes = logs.mapNotNull { it.whatGotInTheWay.takeIf { s -> s.isNotBlank() && s.length <= 60 } }
        val fromPrefs = prefs?.savedObstaclePatterns.orEmpty()
        return (fromTags + fromWoop + fromNotes + fromPrefs)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(16)
    }

    fun resolveTimeOfDayBucket(nowTimeStr: String = DateTimeUtils.nowTimeStr()): String {
        val mins = DateTimeUtils.parseTimeMinutes(nowTimeStr)
        return when {
            mins < 12 * 60 -> "morning"
            mins < 17 * 60 -> "afternoon"
            else -> "evening"
        }
    }

    fun resolveTimeOfDayBucketForEpoch(
        epochMs: Long,
        zoneId: java.time.ZoneId = java.time.ZoneId.systemDefault()
    ): String {
        val localTime = java.time.Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalTime()
        return when {
            localTime.hour < 12 -> "morning"
            localTime.hour < 17 -> "afternoon"
            else -> "evening"
        }
    }

    fun applyPracticeAction(
        state: AppState,
        pathwayId: String,
        practiceId: String?,
        actionType: String, // "done" | "adapted" | "adjusted" | "not_today"
        sizeUsed: String = if (actionType == "adapted") "minimum" else "standard",
        frictionTags: List<String> = emptyList(),
        note: String = "",
        contextLabel: String = "",
        entryKind: String = "practice_log",
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis(),
        dedupeSameDayPractice: Boolean = false
    ): BecomingActionOutcome? {
        val pathway = state.becomingPathways.orEmpty().firstOrNull { it.id == pathwayId } ?: return null
        val practice = practiceId?.let { id -> pathway.practices.firstOrNull { it.id == id } }
            ?: pathway.practices.firstOrNull { !it.isArchived }
        val rawType = actionType.lowercase()
        val normalizedOutcome = when (rawType) {
            "adapted", "adjusted" -> "adapted"
            "not_today", "skip", "skipped" -> "not_today"
            else -> "done"
        }
        val normalizedSize = when (sizeUsed.lowercase()) {
            "minimum", "min" -> "minimum"
            "plan_b", "planb" -> "plan_b"
            "adjusted" -> "adjusted"
            "stretch" -> "stretch"
            else -> when (rawType) {
                "adjusted" -> "adjusted"
                "adapted" -> "minimum"
                else -> "standard"
            }
        }
        val boundedNote = note.trim().take(600)
        if (dedupeSameDayPractice && (normalizedOutcome == "done" || normalizedOutcome == "adapted")) {
            val existingToday = state.becomingLogs.orEmpty().firstOrNull {
                it.pathwayId == pathwayId &&
                    it.practiceId == practice?.id &&
                    it.dateStr == todayStr &&
                    (it.outcome == "done" || it.outcome == "adapted")
            }
            if (existingToday != null) {
                val label = practice?.title?.ifBlank { pathway.domainName } ?: pathway.domainName
                return BecomingActionOutcome(
                    nextState = state,
                    logEntry = existingToday,
                    xpAwarded = 0,
                    coinsAwarded = 0,
                    safetyTriggered = false,
                    toastSummary = "Already logged '$label' today — no duplicate added"
                )
            }
        }
        val safety = detectActivationOrDistress(boundedNote)
        val entry = BecomingReviewEntry(
            id = generateId("blog", nowMs),
            pathwayId = pathwayId,
            practiceId = practice?.id,
            dateStr = todayStr,
            timestampMs = nowMs,
            entryKind = entryKind,
            outcome = normalizedOutcome,
            sizeUsed = normalizedSize,
            timeOfDayBucket = resolveTimeOfDayBucketForEpoch(nowMs),
            contextLabel = contextLabel.trim().take(60),
            frictionTags = frictionTags.distinct(),
            whatMadeEasier = if (normalizedOutcome == "done" || normalizedOutcome == "adapted") boundedNote else "",
            whatGotInTheWay = if (normalizedOutcome == "not_today") boundedNote else "",
            fitRating = "unsure",
            safetyFlagTriggered = safety.triggered
        )

        var working = state.copy(
            becomingLogs = (listOf(entry) + state.becomingLogs.orEmpty()).take(400)
        )

        var xpAwarded = 0
        var coinsAwarded = 0
        if (normalizedOutcome == "done" || normalizedOutcome == "adapted") {
            val idKey = "becoming_${pathwayId}_${practice?.id ?: "core"}_$todayStr"
            val sizeMultiplier = if (normalizedSize == "stretch") 2 else 1
            val baseRawXp = if (normalizedOutcome == "done") 15 else 10
            val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
                state = working,
                kind = RewardActionKind.LIFE_SYSTEM_ACTION,
                rawXp = baseRawXp * sizeMultiplier,
                rawCoins = sizeMultiplier,
                eventNodeId = practice?.id ?: pathwayId,
                idempotencyKey = idKey,
                todayStr = todayStr,
                nowMs = nowMs,
                emitEventRecord = false
            )
            working = GamificationAndRewardEngine.recordQuestProgress(
                state = reward.nextState,
                questTypes = setOf("consistency", "mind"),
                amount = 1,
                todayStr = todayStr
            )
            xpAwarded = reward.xpAwarded
            coinsAwarded = reward.coinsAwarded

            // Sync matching today time block if linked to this pathway or practice
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(working)
            val matchingBlock = tbState.tasks.firstOrNull { tb ->
                tb.date == todayStr && !tb.completed &&
                    (tb.linkedEntityType == "becoming" || tb.linkedEntityType == "becoming_practice") &&
                    (tb.linkedEntityId == pathwayId || tb.linkedEntityId == practice?.id)
            }
            if (matchingBlock != null) {
                val updatedTasks = tbState.tasks.map { tb ->
                    if (tb.id == matchingBlock.id) {
                        tb.copy(
                            completed = true,
                            completedAt = java.time.Instant.ofEpochMilli(nowMs).toString(),
                            outcome = "completed",
                            status = "completed"
                        )
                    } else tb
                }
                working = TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = updatedTasks), working, nowMs)
            }
        }

        val label = practice?.title?.ifBlank { pathway.domainName } ?: pathway.domainName
        val toast = when {
            normalizedOutcome == "not_today" -> "Not today for '$label' — zero penalty"
            normalizedSize == "adjusted" || normalizedSize == "plan_b" -> "Adjusted '$label'${if (xpAwarded > 0) " (+${xpAwarded} XP)" else ""}"
            normalizedOutcome == "adapted" -> "Tried a smaller version of '$label'${if (xpAwarded > 0) " (+${xpAwarded} XP)" else ""}"
            else -> "Practised '$label'${if (xpAwarded > 0) " (+${xpAwarded} XP)" else ""}"
        }
        return BecomingActionOutcome(
            nextState = working,
            logEntry = entry,
            xpAwarded = xpAwarded,
            coinsAwarded = coinsAwarded,
            safetyTriggered = safety.triggered,
            toastSummary = toast
        )
    }

    fun submitReviewEntry(
        state: AppState,
        pathwayId: String,
        practiceId: String? = null,
        entryKind: String = "review",
        outcome: String = "done",
        sizeUsed: String = "standard",
        contextLabel: String = "",
        difficultyInterpretation: String = "",
        stillWantedCheck: String = "",
        frictionTags: List<String> = emptyList(),
        whatMadeEasier: String = "",
        whatGotInTheWay: String = "",
        whatLearned: String = "",
        whatToChange: String = "",
        gratitudeNote: String = "",
        fitRating: String = "unsure",
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): Pair<AppState, BecomingSafetyCheckResult> {
        val safety = detectActivationOrDistress(whatMadeEasier, whatGotInTheWay, whatLearned, whatToChange, gratitudeNote)
        val safeFit = if (fitRating in setOf("useful", "neutral", "unhelpful", "unsure")) fitRating else "unsure"
        val safeOutcome = if (outcome in setOf("done", "adapted", "not_today", "skipped_review")) outcome else "done"
        val entry = BecomingReviewEntry(
            id = generateId("brev_log", nowMs),
            pathwayId = pathwayId,
            practiceId = practiceId,
            dateStr = todayStr,
            timestampMs = nowMs,
            entryKind = entryKind,
            outcome = safeOutcome,
            sizeUsed = sizeUsed,
            timeOfDayBucket = resolveTimeOfDayBucketForEpoch(nowMs),
            contextLabel = contextLabel.trim().take(60),
            difficultyInterpretation = difficultyInterpretation,
            stillWantedCheck = stillWantedCheck,
            frictionTags = frictionTags.distinct(),
            whatMadeEasier = whatMadeEasier.trim().take(600),
            whatGotInTheWay = whatGotInTheWay.trim().take(600),
            whatLearned = whatLearned.trim().take(600),
            whatToChange = whatToChange.trim().take(600),
            gratitudeNote = gratitudeNote.trim().take(400),
            fitRating = safeFit,
            safetyFlagTriggered = safety.triggered
        )
        val updatedPathways = state.becomingPathways.orEmpty().map { p ->
            if (p.id == pathwayId) {
                p.copy(
                    nextReviewDate = DateTimeUtils.addDays(todayStr, p.reviewCadenceDays.coerceIn(3, 60)),
                    updatedAtMs = nowMs
                )
            } else p
        }
        val nextPrefs = if (frictionTags.isNotEmpty()) {
            val cur = state.becomingPreferences ?: BecomingPreferences()
            cur.copy(savedObstaclePatterns = (cur.savedObstaclePatterns + frictionTags).distinct().take(20))
        } else {
            state.becomingPreferences
        }
        val nextState = state.copy(
            becomingPathways = updatedPathways,
            becomingLogs = (listOf(entry) + state.becomingLogs.orEmpty()).take(400),
            becomingPreferences = nextPrefs
        )
        return nextState to safety
    }

    fun computeBarrierAdjustment(barrier: String, isRelationship: Boolean): BecomingBarrierAdvice {
        return when (barrier.lowercase()) {
            "capability" -> BecomingBarrierAdvice(
                barrierKey = "capability",
                adjustmentArea = "Action Size & Skill Support",
                headline = "Make the step smaller or clarify how to begin",
                concreteOptions = listOf(
                    "Shrink today's step to the 2–5 minute Minimum version",
                    if (isRelationship) "Draft 1 calm opening sentence privately before talking"
                    else "Split the unclear part into a single small sub-step",
                    "Link a Learning Recall card or Skill Ladder step if you want guidance"
                ),
                envPrepTaskTitle = if (isRelationship) "Draft 1 calm opening sentence" else "Write down first 2-min micro-step"
            )
            "opportunity" -> BecomingBarrierAdvice(
                barrierKey = "opportunity",
                adjustmentArea = "Environment, Time & Cue",
                headline = "Change setup, visibility, or timing instead of pushing harder",
                concreteOptions = listOf(
                    "Place tools/shoes/notebook where your eyes land first",
                    "Move the practice to a quieter morning or afternoon window",
                    "Add a 2-minute setup prep task or flexible Time Block"
                ),
                envPrepTaskTitle = "Set up space/tools tonight for tomorrow's practice"
            )
            "motivation" -> BecomingBarrierAdvice(
                barrierKey = "motivation",
                adjustmentArea = "Energy, Urges & Meaning",
                headline = "Reconnect to why it matters gently — or protect recovery first",
                concreteOptions = listOf(
                    "Re-read your 'Why it matters' and 'Will not sacrifice' boundary",
                    "Choose 'Not today' cleanly when depleted without guilt",
                    "Anchor onto an easy daily cue (after coffee, lunch, or commute)"
                ),
                envPrepTaskTitle = null
            )
            else -> BecomingBarrierAdvice(
                barrierKey = "none",
                adjustmentArea = "Steady Rhythm",
                headline = "Current setup feels workable",
                concreteOptions = listOf(
                    "Use Standard on steady days, Minimum on tight days, and Plan B during disruption",
                    "Adjust your cue whenever weekly schedules shift"
                )
            )
        }
    }

    fun computeInsightsSummary(
        state: AppState,
        windowDays: Int = 30,
        todayStr: String = DateTimeUtils.todayStr(),
        sinceMs: Long? = state.becomingPreferences?.progressSummaryResetAtMs,
        nowMs: Long = System.currentTimeMillis()
    ): BecomingInsightsSummary {
        val pathways = state.becomingPathways.orEmpty()
        val cutoff = DateTimeUtils.addDays(todayStr, -max(1, windowDays))
        val minTs = sinceMs ?: 0L
        val windowLogs = state.becomingLogs.orEmpty().filter {
            (it.dateStr.isBlank() || (it.dateStr >= cutoff && it.dateStr <= todayStr)) && it.timestampMs >= minTs
        }

        val frictionCounts = mutableMapOf<String, Int>()
        windowLogs.forEach { log ->
            log.frictionTags.forEach { tag ->
                if (tag.isNotBlank()) frictionCounts[tag] = (frictionCounts[tag] ?: 0) + 1
            }
        }
        val topFriction = frictionCounts.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { it.key to it.value }

        val logsByPathway = windowLogs.groupBy { it.pathwayId }
        val domainLoad = pathways
            .filter { it.status != "archived" }
            .groupBy { it.domainName.ifBlank { "General" } }
            .map { (domainName, items) ->
                val doneCount = items.sumOf { p ->
                    logsByPathway[p.id].orEmpty().count { it.outcome == "done" || it.outcome == "adapted" }
                }
                BecomingDomainLoadItem(
                    domainName = domainName,
                    pathwayCount = items.size,
                    practiceCount = items.sumOf { p -> p.practices.count { !it.isArchived } },
                    recentCompletedOrAdapted = doneCount
                )
            }
            .sortedByDescending { it.recentCompletedOrAdapted + it.practiceCount }

        val becomingBlocks = state.timeBlocks.orEmpty().filter { tb ->
            (tb.linkedEntityType == "becoming" || tb.linkedEntityType == "becoming_practice") &&
                (tb.date.isBlank() || tb.date >= cutoff)
        }

        val returnsTotal = pathways.sumOf { p ->
            computeRepeatAndRecoveryStats(p, windowLogs, todayStr).returnsAfterMissCount
        }

        val buckets = listOf("morning" to "Morning", "afternoon" to "Afternoon", "evening" to "Evening").map { (key, label) ->
            val subset = windowLogs.filter { it.timeOfDayBucket == key }
            BecomingContextBucket(
                label = label,
                completedOrAdaptedCount = subset.count { it.outcome == "done" || it.outcome == "adapted" },
                notTodayCount = subset.count { it.outcome == "not_today" }
            )
        }
        val sizeBreakdown = listOf("minimum", "standard", "stretch", "plan_b", "adjusted").map { sz ->
            sz to windowLogs.count { (it.outcome == "done" || it.outcome == "adapted") && it.sizeUsed == sz }
        }.filter { it.second > 0 }

        val cutoffMs = nowMs - max(1, windowDays).toLong() * 86_400_000L
        val recentRevs = pathways.sumOf { p -> p.revisions.count { it.editedAtMs >= cutoffMs } }

        return BecomingInsightsSummary(
            activePathwaysCount = pathways.count { it.status == "active" },
            pausedPathwaysCount = pathways.count { it.status == "paused" },
            archivedPathwaysCount = pathways.count { it.status == "archived" },
            totalPracticesCount = pathways.sumOf { p -> p.practices.count { !it.isArchived } },
            completionsInWindow = windowLogs.count { it.outcome == "done" },
            adaptationsInWindow = windowLogs.count { it.outcome == "adapted" },
            notTodayInWindow = windowLogs.count { it.outcome == "not_today" },
            returnsAfterMissInWindow = returnsTotal,
            scheduledBlocksInWindow = becomingBlocks.size,
            completedBlocksInWindow = becomingBlocks.count { it.completed },
            fitUsefulCount = windowLogs.count { it.fitRating == "useful" },
            fitNeutralCount = windowLogs.count { it.fitRating == "neutral" },
            fitUnhelpfulCount = windowLogs.count { it.fitRating == "unhelpful" },
            fitUnsureCount = windowLogs.count { it.fitRating == "unsure" },
            topFrictionTags = topFriction,
            contextBreakdown = buckets,
            sizeBreakdown = sizeBreakdown,
            domainLoadList = domainLoad,
            overloadNotice = evaluateActivePathwayOverloadNotice(pathways),
            recentRevisionsCount = recentRevs
        )
    }

    fun buildAiHandoffSummary(
        state: AppState,
        includePrivateJournals: Boolean = false
    ): String {
        val active = state.becomingPathways.orEmpty().filter { it.status == "active" }
        return buildString {
            appendLine("Active Becoming Pathways (${active.size}):")
            if (active.isEmpty()) {
                appendLine("- None currently active.")
            } else {
                active.take(5).forEach { p ->
                    appendLine("- ${p.domainName}: \"${p.directionStatement}\"")
                    p.practices.filter { !it.isArchived }.take(3).forEach { pr ->
                        appendLine("  * Practice: ${pr.title} (Min: ${pr.minimumAction}; Std: ${pr.standardAction}; Cue: ${pr.cueText.ifBlank { "unassigned" }})")
                    }
                    if (p.boundaryNote.isNotBlank()) {
                        appendLine("  * Boundary (preserve): ${p.boundaryNote}")
                    }
                }
            }
            if (!includePrivateJournals) {
                appendLine("Privacy guard: Private Reflect journal entries are excluded.")
            }
        }.trim()
    }

    fun buildEvidenceSourcesCatalog(): List<BecomingEvidenceSourceCard> = listOf(
        BecomingEvidenceSourceCard(
            id = "src_lally_habits",
            title = "Habit formation varies widely (no fixed 66-day law)",
            sourceType = "Peer-Reviewed Cohort & Review",
            evidenceStrength = "Cohort & Systematic Review",
            topic = "Habits & Adaptation",
            summary = "Lally et al. (2010) and a 2024 habit-formation meta-analysis show automaticity takes widely varying timeframes across behaviors, and missing a day does not reset progress.",
            claimBoundary = "Cairn never uses a fixed 21-day or 66-day countdown to judge progress.",
            accessNote = "Empirical cohort & 2024 review summary"
        ),
        BecomingEvidenceSourceCard(
            id = "src_woop_mc",
            title = "WOOP (Mental Contrasting + Implementation Intentions)",
            sourceType = "Meta-Analysis & Lab Method",
            evidenceStrength = "Meta-Analysis (g ≈ 0.24–0.34)",
            topic = "Practical Planning",
            summary = "Pairing a wished outcome with an honest look at inner obstacles and an If-Then plan (Oettingen / Gollwitzer; 2021 meta-analysis across 15,907 participants) shows modest-to-moderate gains in goal follow-through.",
            claimBoundary = "Helpful when steps are realistic and self-chosen; never replaces rest or clinical care.",
            accessNote = "Public research framework (woopmylife.org)"
        ),
        BecomingEvidenceSourceCard(
            id = "src_comb",
            title = "COM-B Behavior Change Wheel",
            sourceType = "Behavior Framework",
            evidenceStrength = "Applied Consensus Model",
            topic = "Barrier Adjustment",
            summary = "Michie et al. frame action as Capability, Opportunity, and Motivation interacting — pointing to smaller skills, environment setup, or gentler timing rather than willpower blame.",
            claimBoundary = "Diagnostic lens for adjusting practical friction, not a guarantee.",
            accessNote = "Open behavior science model (PMC3096582)"
        ),
        BecomingEvidenceSourceCard(
            id = "src_identity_review",
            title = "Identity-based motivation & scoped activity evidence",
            sourceType = "Rapid Review & Meta-Analysis",
            evidenceStrength = "Mixed / Domain-Scoped",
            topic = "Direction & Limits",
            summary = "Rapid identity-change assessments (22 retained of 400 studies) find weak evidence for rapid whole-identity rewrites, while physical-activity identity meta-analyses (2024) show modest activity-specific links.",
            claimBoundary = "Neuroplasticity explains why adult learning is possible, not a metric Cairn can measure or a guarantee for love, wealth, or health.",
            accessNote = "Evidence-scoped summary"
        ),
        BecomingEvidenceSourceCard(
            id = "src_sdt",
            title = "Autonomy-Supportive Change (Self-Determination Theory)",
            sourceType = "Meta-Analysis (73 Studies)",
            evidenceStrength = "Modest Heterogeneous Gains",
            topic = "User Choice & Non-Shaming",
            summary = "Interventions supporting autonomy, competence, and connection show modest positive health-behavior engagement compared to controlling pressure.",
            claimBoundary = "Supports pausing, revising, or dropping practices freely without guilt.",
            accessNote = "Peer-reviewed meta-analysis summary"
        ),
        BecomingEvidenceSourceCard(
            id = "src_bps",
            title = "Best Possible Self & Future-Self Continuity",
            sourceType = "Systematic Review & Meta-Analysis",
            evidenceStrength = "Small-to-Moderate / Mixed",
            topic = "Future-Self Reflection",
            summary = "Structured possible-future reflection shows small well-being effects in some trials, though results vary and vivid visualization alone does not change behavior.",
            claimBoundary = "Always optional in Cairn with a grounded step and an immediate Leave Exercise exit.",
            accessNote = "2019 & 2025 review summaries"
        ),
        BecomingEvidenceSourceCard(
            id = "src_relationships",
            title = "Relationship Education & Communication Skills",
            sourceType = "Meta-Analytic Review",
            evidenceStrength = "Modest Skill Outcomes",
            topic = "Relationships & Boundaries",
            summary = "Structured relationship education finds modest gains in communication skills under controlled settings.",
            claimBoundary = "Applies only to your own listening, honesty, and boundaries — never controls another person's feelings or guarantees romantic outcomes.",
            accessNote = "Separate from therapy or crisis support"
        ),
        BecomingEvidenceSourceCard(
            id = "src_yale_course",
            title = "The Science of Well-Being (Yale / Laurie Santos)",
            sourceType = "University Course",
            evidenceStrength = "Educational Course",
            topic = "Savoring, Sleep & Connection",
            summary = "A ~6-week (~10h) course covering misconceptions about happiness alongside practical savoring, gratitude, sleep, and social-connection habits.",
            claimBoundary = "Educational material; individual outcomes vary and Cairn does not track course grading.",
            accessNote = "Course videos and readings are free to audit on Coursera/YouTube; paid fee applies only if you choose graded certificate access."
        ),
        BecomingEvidenceSourceCard(
            id = "src_practitioner_books",
            title = "Tiny Habits (BJ Fogg) · Atomic Habits (James Clear) · How to Change (Katy Milkman)",
            sourceType = "Practitioner Books & Models",
            evidenceStrength = "Practitioner Playbooks (Non-Trial)",
            topic = "Micro-Steps & Environment",
            summary = "Practical playbooks for shrinking starting steps, anchoring cues onto existing routines, and adjusting environment friction.",
            claimBoundary = "Distinguished from clinical trials; treat suggestions as personal experiments to test in your real week. Testimonials are personal accounts, not clinical validation.",
            accessNote = "Practitioner frameworks & public summaries"
        )
    )

    fun exportPathwaySummaryMarkdown(
        pathway: BecomingPathway,
        logs: List<BecomingReviewEntry>
    ): String {
        val pathwayLogs = logs.filter { it.pathwayId == pathway.id }.take(25)
        return buildString {
            appendLine("# Becoming Pathway — ${pathway.domainName}")
            appendLine("Status: ${pathway.status}")
            appendLine()
            appendLine("## Chosen Direction")
            appendLine(pathway.directionStatement.ifBlank { "(Not written yet)" })
            if (pathway.valuesWhy.isNotBlank()) {
                appendLine()
                appendLine("**Why it matters:** ${pathway.valuesWhy}")
            }
            if (pathway.boundaryNote.isNotBlank()) {
                appendLine()
                appendLine("**Will not sacrifice:** ${pathway.boundaryNote}")
            }
            if (pathway.strengthsNote.isNotBlank()) {
                appendLine("**Current strengths:** ${pathway.strengthsNote}")
            }
            if (pathway.roleContexts.isNotEmpty()) {
                appendLine("**Role contexts:** ${pathway.roleContexts.joinToString(", ")}")
            }
            if (pathway.notThisDistinction.isNotBlank()) {
                appendLine("**Not this:** ${pathway.notThisDistinction}")
            }
            if (pathway.userOutcomeLabel.isNotBlank()) {
                appendLine("**User-defined outcome:** ${pathway.userOutcomeLabel} (${pathway.userOutcomeTargetPerWeek}/week)")
            }
            appendLine()
            appendLine("## Observable Practices")
            if (pathway.practices.isEmpty()) {
                appendLine("- No practices added yet.")
            } else {
                pathway.practices.filter { !it.isArchived }.forEach { pr ->
                    appendLine("- **${pr.title}** (${pr.frequencyLabel})")
                    if (pr.minimumAction.isNotBlank()) appendLine("  - Minimum: ${pr.minimumAction}")
                    if (pr.standardAction.isNotBlank()) appendLine("  - Standard: ${pr.standardAction}")
                    if (pr.goodEnoughDefinition.isNotBlank()) appendLine("  - Good enough: ${pr.goodEnoughDefinition}")
                    if (pr.planBAction.isNotBlank()) appendLine("  - Plan B: ${pr.planBAction}")
                    if (pr.cueText.isNotBlank()) appendLine("  - Cue: ${pr.cueText}")
                    if (pr.woopObstacle.isNotBlank() || pr.woopPlan.isNotBlank()) {
                        appendLine("  - WOOP: Obstacle='${pr.woopObstacle}' -> If-Then='${pr.woopPlan}'")
                    }
                }
            }
            pathway.rehearsalScript?.takeIf { it.situation.isNotBlank() || it.takeaway.isNotBlank() }?.let { rs ->
                appendLine()
                appendLine("## Mental Rehearsal Note")
                if (rs.situation.isNotBlank()) appendLine("- Situation: ${rs.situation}")
                if (rs.chosenResponse.isNotBlank()) appendLine("- Chosen response: ${rs.chosenResponse}")
                if (rs.flexibleResponse.isNotBlank()) appendLine("- Plan B: ${rs.flexibleResponse}")
                if (rs.takeaway.isNotBlank()) appendLine("- Takeaway: ${rs.takeaway}")
            }
            if (pathway.turningPoints.isNotEmpty()) {
                appendLine()
                appendLine("## User-Selected Turning Points")
                pathway.turningPoints.take(10).forEach { tp ->
                    appendLine("- ${tp.dateStr} (${tp.kind}): **${tp.title}** — ${tp.note}")
                }
            }
            if (pathway.experimentHypothesis.isNotBlank()) {
                appendLine()
                appendLine("## Personal Experiment")
                appendLine("- Trying: ${pathway.experimentHypothesis}")
                if (pathway.experimentObservation.isNotBlank()) {
                    appendLine("- Observation: ${pathway.experimentObservation}")
                }
            }
            appendLine()
            appendLine("## Recent Practice & Review Notes (${pathwayLogs.size})")
            if (pathwayLogs.isEmpty()) {
                appendLine("- No logs yet.")
            } else {
                pathwayLogs.forEach { entry ->
                    appendLine("- ${entry.dateStr} [${entry.entryKind}] · ${entry.outcome} (${entry.sizeUsed}) · Fit: ${entry.fitRating}")
                    if (entry.whatToChange.isNotBlank()) appendLine("  - Adjustment: ${entry.whatToChange}")
                    if (entry.whatLearned.isNotBlank()) appendLine("  - Learned: ${entry.whatLearned}")
                }
            }
            appendLine()
            appendLine("_Exported from Cairn Becoming. Private Reflect journal entries are excluded._")
        }.trim()
    }
}
