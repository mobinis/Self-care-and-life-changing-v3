package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.util.Locale

@Serializable
enum class AgentFlightMode(
    val id: String,
    val label: String,
    val shortSummary: String,
    val maxLoops: Int
) {
    FREEFALL(
        id = "freefall",
        label = "Freefall",
        shortSummary = "Autonomous reads & low-risk edits with instant Undo",
        maxLoops = 4
    ),
    OPENSKY(
        id = "opensky",
        label = "OpenSky",
        shortSummary = "Inspects freely, stages every change for 1-tap approval",
        maxLoops = 3
    ),
    SPACEDIVE(
        id = "spacedive",
        label = "Spacedive",
        shortSummary = "Multi-hub deep research synthesis up to 6 hops",
        maxLoops = 6
    );

    companion object {
        fun fromId(raw: String?): AgentFlightMode =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: OPENSKY
    }
}

@Serializable
enum class DirectAiProviderKind(
    val id: String,
    val label: String,
    val defaultBaseUrl: String,
    val defaultModelId: String,
    val requiresApiKey: Boolean
) {
    GOOGLE_GEMINI(
        id = "google_gemini",
        label = "Google Gemini",
        defaultBaseUrl = "https://generativelanguage.googleapis.com",
        defaultModelId = "gemini-4-hydrogen",
        requiresApiKey = true
    ),
    OPENROUTER(
        id = "openrouter",
        label = "OpenRouter (OAuth)",
        defaultBaseUrl = "https://openrouter.ai/api",
        defaultModelId = "meta-llama/llama-3.3-70b-instruct:free",
        requiresApiKey = true
    ),
    OPENAI_COMPATIBLE(
        id = "openai_compatible",
        label = "OpenAI / Compatible",
        defaultBaseUrl = "https://api.openai.com",
        defaultModelId = "gpt-4o-mini",
        requiresApiKey = true
    ),
    ANTHROPIC_MESSAGES(
        id = "anthropic_messages",
        label = "Anthropic Claude",
        defaultBaseUrl = "https://api.anthropic.com",
        defaultModelId = "claude-3-7-sonnet-latest",
        requiresApiKey = true
    ),
    OPENCODE_SERVER(
        id = "opencode_server",
        label = "OpenCode CLI Server",
        defaultBaseUrl = "http://127.0.0.1:4096",
        defaultModelId = "opencode-default",
        requiresApiKey = false
    ),
    LOCAL_OLLAMA(
        id = "local_ollama",
        label = "Local Endpoint",
        defaultBaseUrl = "http://10.0.2.2:11434",
        defaultModelId = "llama3.2",
        requiresApiKey = false
    ),
    CAIRN_GATEWAY(
        id = "cairn_gateway",
        label = "Cairn Gateway",
        defaultBaseUrl = "",
        defaultModelId = "gemini-4-hydrogen",
        requiresApiKey = false
    ),
    OFFLINE_PLANNER(
        id = "offline_planner",
        label = "On-Device Planner",
        defaultBaseUrl = "",
        defaultModelId = "cairn-offline-v2",
        requiresApiKey = false
    );

    companion object {
        fun fromId(raw: String?): DirectAiProviderKind =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: GOOGLE_GEMINI
    }
}

@Serializable
data class AiContextScope(
    val includeTodayTimeline: Boolean = true,
    val includeGoalsAndRoadmap: Boolean = true,
    val includeLifeSystems: Boolean = true,
    val includeHabitsAndSkills: Boolean = true,
    val includeRecallAndLearning: Boolean = true,
    val includeLifeAtlasAndBody: Boolean = false,
    val includeUrgesAndMood: Boolean = false,
    val includeBecoming: Boolean = false,
    val selectedJournalEntryIds: List<String> = emptyList(),
    val customRedactions: List<String> = emptyList(),
    val excludedSectionIds: List<String> = emptyList(),
    val maxCharBudget: Int = 9000
)

@Serializable
data class AiContextGraphSection(
    val id: String,
    val title: String,
    val priority: Int,
    val status: String, // "included" | "redacted" | "excluded_by_user" | "trimmed_budget"
    val rawByteSize: Int,
    val redactedMatches: Int,
    val text: String
)

data class AiContextGraphBundle(
    val routeId: String,
    val growthHubId: String?,
    val routeFocusSummary: String,
    val promptPrefix: String,
    val sections: List<AiContextGraphSection>,
    val byteSize: Int,
    val totalRedactedMatches: Int,
    val secretExcludedNotice: String = "PIN hash, keystore secrets, backup passphrases & hard wake/medicine alarms are always excluded."
)

object AiContextGraphBuilder {

    val GEMINI_RECOMMENDED_MODELS: List<Pair<String, String>> = listOf(
        "gemini-4-hydrogen" to "Gemini 4 Hydrogen (Free Tier · Default)",
        "gemini-helium" to "Gemini Helium (Free Tier · Fast)",
        "gemini-3.5-flash-lite" to "Gemini 3.5 Flash Lite (Free Tier · Low Latency)",
        "gemini-4-neon" to "Gemini 4 Neon (Paid Key · Deep Planning)",
        "gemini-4-carbon" to "Gemini 4 Carbon (Paid Key · Max Reasoning)"
    )

    fun describeActiveDestination(routeId: String, growthHubId: String?): String {
        val cleanRoute = routeId.ifBlank { "today" }
        val meta = TodayNavigationEngine.resolveRouteMeta(cleanRoute, growthHubId)
        val hubSuffix = if (cleanRoute == "growth" && !growthHubId.isNullOrBlank()) " [$growthHubId]" else ""
        return "${meta.title}$hubSuffix — ${meta.subtitle}"
    }

    fun suggestContextualPrompts(routeId: String, growthHubId: String?): List<String> {
        return when (routeId) {
            "timeblocking" -> listOf(
                "Find my next free 45m focus window and schedule a block",
                "Audit today's timeline for overload and recovery gaps",
                "Convert overdue flexible tasks into a gentle afternoon plan"
            )
            "growth" -> when (growthHubId) {
                "life_atlas" -> listOf(
                    "Which Life Atlas items are overdue today?",
                    "Log progress on my highest priority Life Atlas item",
                    "Design a weekly cadence across Life Atlas, habits & blocks"
                )
                "recall", "things_learned", "library" -> listOf(
                    "Quiz me on my due Feynman recall cards",
                    "Summarize what I should review next for highest retention",
                    "Turn my top takeaway into a 20m study block"
                )
                "systems" -> listOf(
                    "Review my active Life Systems for low-energy resilience",
                    "Create a new repeatable Life System with a 2-min minimum",
                    "Which system habits are drifting this week?"
                )
                else -> listOf(
                    "Synthesize my active goals, roadmap steps & Life Systems",
                    "Break my top goal into 3 concrete roadmap steps",
                    "Schedule a 30m practice block for my priority skill"
                )
            }
            "reflect", "urge" -> listOf(
                "Spot my recent urge triggers & suggest a calm counter-anchor",
                "Open a 4-4-4-4 breath reset or calm wave check-in",
                "Save a grounded evening reflection note for today"
            )
            "insights" -> listOf(
                "Analyze my 7-day focus adherence and habit correlations",
                "Identify what predicts my highest-mood days",
                "Recommend one tiny structural fix for next week"
            )
            else -> listOf(
                "Plan my next open time block around active habits & systems",
                "What is the highest-leverage next step I can finish today?",
                "Run a full cross-hub check across habits, goals & overdue items"
            )
        }
    }

    fun buildContextBundle(
        state: AppState,
        routeId: String = "today",
        growthHubId: String? = null,
        scope: AiContextScope = AiContextScope(),
        todayStr: String = DateTimeUtils.todayStr(),
        nowMinutes: Int = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr()),
        journalMetadataById: Map<String, JournalHubMetadata> = emptyMap()
    ): AiContextGraphBundle {
        val cleanRoute = routeId.ifBlank { "today" }
        val focusSummary = describeActiveDestination(cleanRoute, growthHubId)
        val candidates = mutableListOf<Triple<String, Pair<String, Int>, String>>()

        fun addCandidate(id: String, title: String, priority: Int, raw: String) {
            candidates += Triple(id, title to priority, raw)
        }

        // 1. Today Timeline & Habits Snapshot
        val todayCenter = TodayNavigationEngine.buildTodayCommandCenterState(
            state = state,
            todayStr = todayStr,
            nowMinutes = nowMinutes
        )
        val progression = XpAndStreakEngine.computeProgression(state.ev)
        val openSlots = computeFreeWindows(state, todayStr, nowMinutes)
        if (scope.includeTodayTimeline) {
            val todayText = buildString {
                appendLine("Date: $todayStr | Now: ${TimeBlockLifecycleEngine.formatMinutesToHHMM(nowMinutes)}")
                appendLine("Level ${progression.level} (${progression.rankTitle}) | Coins: ${state.coins} | Streak: ${state.dailyThreeStreak.cur}d | MVD/LowEnergy: ${todayCenter.lowEnergyMode}")
                appendLine("ScheduleStatus: ${todayCenter.scheduleStatus.name} | NextBest: ${todayCenter.nextBestStep.title} (${todayCenter.nextBestStep.badge})")
                todayCenter.nowBlock?.let { appendLine("ActiveBlock: [${it.block.id}] ${it.block.title} (${it.derived.timeRangeLabel})") }
                todayCenter.nextBlock?.let { appendLine("NextBlock: [${it.block.id}] ${it.block.title} (${it.block.scheduledTime}, ${it.derived.durationMinutes}m)") }
                val allDayBlocks = state.timeBlocks.orEmpty().filter { it.date == todayStr && it.status != "retired" && it.status != "cancelled" }
                if (allDayBlocks.isNotEmpty()) {
                    appendLine("TodayBlocks (${allDayBlocks.size}):")
                    allDayBlocks.take(12).forEach { b ->
                        appendLine("- [${b.id}] ${b.scheduledTime.ifBlank { "flex" }} ${b.title} (${b.estimatedDurationMinutes}m, ${b.category}, status=${b.status ?: if (b.completed) "completed" else "scheduled"})")
                    }
                }
                if (openSlots.isNotEmpty()) {
                    appendLine("OpenFreeWindowsToday: ${openSlots.joinToString(", ") { "${it.first}-${it.second} (${it.third}m)" }}")
                }
            }.trim()
            val prio = if (cleanRoute == "today" || cleanRoute == "timeblocking") 100 else 80
            addCandidate("today_timeline", "Today & Time Blocking", prio, todayText)
        }

        // 2. Habits & Skills
        if (scope.includeHabitsAndSkills) {
            val activeHabits = state.nodes.filter { it.p != "0" && it.isArchived != true }
            val doneIdsToday = state.ev.filter { it.d == todayStr && it.c > 0 }.map { it.n }.toSet()
            val habText = buildString {
                appendLine("ActiveHabitsAndSkills: ${activeHabits.size} (${doneIdsToday.size} checked today)")
                activeHabits.take(18).forEach { node ->
                    val checked = if (node.id in doneIdsToday) "DONE" else "open"
                    appendLine("- [${node.id}] ${node.n} (${node.nature}, $checked, goal=${node.g}${node.u?.let { " $it" } ?: ""}, practiceMins=${node.practiceMinutesTotal ?: 0})")
                }
            }.trim()
            val prio = if (cleanRoute == "today" || (cleanRoute == "growth" && growthHubId in setOf("domains", "mindmap"))) 92 else 70
            addCandidate("habits_skills", "Habits & Skills", prio, habText)
        }

        // 3. Goals & Roadmap
        if (scope.includeGoalsAndRoadmap) {
            val cGoals = state.connectedGoals.orEmpty().filter { it.status != "completed" && it.status != "archived" }
            val rGoals = state.roadmapGoals.filter { it.status != "completed" && it.status != "archived" }
            val openSteps = state.roadmapSteps.filter { !it.isCompleted && it.isArchived != true }
            val goalText = buildString {
                appendLine("ConnectedGoals (${cGoals.size}), RoadmapGoals (${rGoals.size}), OpenSteps (${openSteps.size})")
                cGoals.take(10).forEach { g ->
                    appendLine("- ConnectedGoal [${g.id}] ${g.title} (prio=${g.priority}, status=${g.status}, ${g.progressPercent}%)")
                }
                rGoals.take(10).forEach { g ->
                    appendLine("- RoadmapGoal [${g.id}] ${g.title} (prio=${g.priority}, due=${g.targetCompletionDate ?: "none"})")
                }
                openSteps.take(12).forEach { st ->
                    appendLine("- Step [${st.id}] (goal=${st.goalId}) ${st.title} (date=${st.plannedDate ?: "unscheduled"})")
                }
            }.trim()
            val prio = if (cleanRoute == "growth" && growthHubId in setOf("roadmap", "studio", "lab")) 95 else 72
            addCandidate("goals_roadmap", "Goals & Roadmap", prio, goalText)
        }

        // 4. Life Systems
        if (scope.includeLifeSystems) {
            val systems = state.systems.orEmpty().filter { it.status != "archived" }
            val sysText = buildString {
                appendLine("LifeSystems (${systems.size}):")
                systems.take(12).forEach { s ->
                    appendLine("- [${s.id}] ${s.name} (${s.status}, trigger=${s.trigger ?: "none"}, min='${s.minimum.title}', std='${s.standard.title}')")
                }
            }.trim()
            val prio = if (cleanRoute == "growth" && growthHubId == "systems") 96 else 65
            addCandidate("life_systems", "Life Systems", prio, sysText)
        }

        // 5. Recall & Learning
        if (scope.includeRecallAndLearning) {
            val dueLearned = SpacedRepetitionEngine.getDueLearnedItems(state.learnedItems.orEmpty(), todayStr)
            val allLearned = state.learnedItems.orEmpty()
            val courses = state.courses.orEmpty()
            val learnText = buildString {
                appendLine("LearnedItems (${allLearned.size}), DueForReviewToday (${dueLearned.size}), Courses (${courses.size}), Books (${state.bookResources.size}), Videos (${state.videoResources.size}), Explorations (${state.explorationItems.orEmpty().size})")
                courses.filter { it.status != "completed" }.take(4).forEach { crs ->
                    val snap = CourseAndLearningProgressionEngine.computeCourseProgress(crs)
                    appendLine("- Course [${crs.id}] ${crs.title} (${snap.progressPercent}%, ${snap.completedLessons}/${snap.totalLessons} lessons, next=${snap.nextLesson?.title ?: "none"})")
                }
                dueLearned.take(10).forEach { item ->
                    appendLine("- DUE [${item.id}] ${item.title} (${item.masteryLevel}, interval=${item.intervalDays}d): ${item.takeaway.take(120)}")
                }
                if (dueLearned.isEmpty()) {
                    allLearned.take(5).forEach { item ->
                        appendLine("- [${item.id}] ${item.title} (${item.masteryLevel}): ${item.takeaway.take(100)}")
                    }
                }
            }.trim()
            val prio = if (cleanRoute == "growth" && growthHubId in setOf("recall", "things_learned", "library")) 96 else 60
            addCandidate("recall_learning", "Recall & Learning", prio, learnText)
        }

        // 6. Life Atlas & Body
        if (scope.includeLifeAtlasAndBody || (cleanRoute == "growth" && growthHubId in setOf("life_atlas", "body"))) {
            val atlas = LifeAtlasEngine.buildSummary(state, todayStr = todayStr)
            val dueTodayCount = atlas.snapshots.count { it.dueState == LifeAtlasDueState.DUE_TODAY }
            val atlasText = buildString {
                appendLine("LifeAtlas active=${atlas.totalActive}, dueOrOverdue=${atlas.dueOrOverdueCount}, dueToday=$dueTodayCount, loggedToday=${atlas.loggedTodayCount}")
                atlas.attentionSnapshots.take(10).forEach { snap ->
                    appendLine("- [${snap.item.id}] ${snap.item.title} (${snap.dueState.label}, current=${snap.primaryDisplayValue})")
                }
                appendLine("WorkoutSessionsTotal=${state.workoutSessions.size}, Templates=${state.workoutTemplates.size}")
            }.trim()
            val prio = if (cleanRoute == "growth" && growthHubId in setOf("life_atlas", "body")) 95 else 50
            addCandidate("life_atlas_body", "Life Atlas & Body", prio, atlasText)
        }

        // 7. Urges, Mood & Insights
        if (scope.includeUrgesAndMood || cleanRoute in setOf("insights", "urge", "reflect")) {
            val recentUrges = state.urges.take(8)
            val surfed = state.urges.count { it.outcomeStatus == "SURFED" || it.outcomeStatus == "RESISTED" }
            val recentMoods = state.jr.take(7).map { it.m }
            val avgMood = if (recentMoods.isNotEmpty()) String.format(Locale.US, "%.1f", recentMoods.average()) else "n/a"
            val moodText = buildString {
                appendLine(SanctuaryDepthEngine.buildEcosystemPulseSummary(state, todayStr))
                appendLine("RecentMoodAvg=$avgMood/5 (${recentMoods.size} recent entries), UrgesTotal=${state.urges.size} (Resisted/Surfed=$surfed)")
                recentUrges.take(5).forEach { u ->
                    appendLine("- Urge [${u.d} ${u.tm}] trigger='${u.trigger.ifBlank { "unspecified" }}' outcome=${u.outcomeStatus} pre=${u.preIntensity}->post=${u.postIntensity ?: u.preIntensity}")
                }
            }.trim()
            val prio = if (cleanRoute in setOf("insights", "urge", "reflect")) 92 else 45
            addCandidate("urges_mood", "Insights, Mood & Urges", prio, moodText)
        }

        // 7b. Becoming Pathways (Opt-In, Private Journals Strictly Excluded)
        if (scope.includeBecoming) {
            val becText = BecomingEngine.buildAiHandoffSummary(state, includePrivateJournals = false)
            val prio = if (cleanRoute == "growth" && growthHubId == "studio") 95 else 62
            addCandidate("becoming_pathways", "Becoming Pathways (No Private Journals)", prio, becText)
        }

        // 8. Explicitly selected Journal excerpts (max 3)
        if (scope.selectedJournalEntryIds.isNotEmpty()) {
            val selected = state.jr.filter { it.id in scope.selectedJournalEntryIds }.take(3)
            if (selected.isNotEmpty()) {
                val jrText = buildString {
                    appendLine("OptInJournalExcerpts (${selected.size}):")
                    selected.forEach { j ->
                        val title = journalMetadataById[j.id]?.title?.takeIf { it.isNotBlank() } ?: j.d
                        appendLine("- [${j.id}] $title (mood=${j.m}/4): ${j.t.take(360)}")
                    }
                }.trim()
                addCandidate("selected_journal", "Selected Journal Entries", 85, jrText)
            }
        }

        // Sort highest priority first, redact & enforce character budget
        var remainingBudget = scope.maxCharBudget.coerceIn(1500, 24000)
        var totalRedacted = 0
        val processed = mutableListOf<AiContextGraphSection>()

        candidates.sortedByDescending { it.second.second }.forEach { (id, meta, rawText) ->
            val (title, priority) = meta
            if (id in scope.excludedSectionIds) {
                processed += AiContextGraphSection(
                    id = id,
                    title = title,
                    priority = priority,
                    status = "excluded_by_user",
                    rawByteSize = rawText.toByteArray().size,
                    redactedMatches = 0,
                    text = ""
                )
                return@forEach
            }
            val redaction = CloudAiHubEngine.redactSensitiveText(rawText, scope.customRedactions)
            totalRedacted += redaction.redactedCount
            val redactedText = redaction.redactedText
            if (remainingBudget <= 120) {
                processed += AiContextGraphSection(
                    id = id,
                    title = title,
                    priority = priority,
                    status = "trimmed_budget",
                    rawByteSize = rawText.toByteArray().size,
                    redactedMatches = redaction.redactedCount,
                    text = ""
                )
                return@forEach
            }
            val bounded = if (redactedText.length > remainingBudget) {
                redactedText.take(remainingBudget - 16) + "\n...(truncated)"
            } else {
                redactedText
            }
            remainingBudget -= bounded.length
            processed += AiContextGraphSection(
                id = id,
                title = title,
                priority = priority,
                status = if (redaction.redactedCount > 0) "redacted" else "included",
                rawByteSize = rawText.toByteArray().size,
                redactedMatches = redaction.redactedCount,
                text = bounded
            )
        }

        val includedBlocks = processed.filter { it.text.isNotBlank() }
        val promptPrefix = buildString {
            appendLine("=== CAIRN ACTIVE CONTEXT GRAPH ===")
            appendLine("CurrentScreen: $focusSummary (route=$cleanRoute${growthHubId?.let { ", hub=$it" } ?: ""})")
            includedBlocks.forEach { sec ->
                appendLine()
                appendLine("[${sec.title}]")
                appendLine(sec.text)
            }
        }.trim()

        return AiContextGraphBundle(
            routeId = cleanRoute,
            growthHubId = growthHubId,
            routeFocusSummary = focusSummary,
            promptPrefix = promptPrefix,
            sections = processed,
            byteSize = promptPrefix.toByteArray().size,
            totalRedactedMatches = totalRedacted
        )
    }

    fun computeFreeWindows(
        state: AppState,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMinutes: Int = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr()),
        minWindowMinutes: Int = 20
    ): List<Triple<String, String, Int>> {
        val wakeMin = DateTimeUtils.parseTimeMinutes(state.circadianConfig.wakeTimeStr).coerceIn(4 * 60, 12 * 60)
        var bedMin = DateTimeUtils.parseTimeMinutes(state.circadianConfig.bedTimeStr)
        if (bedMin <= wakeMin) bedMin += 24 * 60
        val dayStart = maxOf(wakeMin, nowMinutes)
        val dayEnd = minOf(bedMin, 23 * 60 + 50)
        if (dayEnd - dayStart < minWindowMinutes) return emptyList()

        val busy = state.timeBlocks.orEmpty()
            .filter {
                it.date == todayStr &&
                    it.inTimeline &&
                    !it.completed &&
                    it.status !in setOf("completed", "skipped", "cancelled", "retired") &&
                    it.scheduledTime.matches(Regex("^\\d{2}:\\d{2}$"))
            }
            .map { b ->
                val st = DateTimeUtils.parseTimeMinutes(b.scheduledTime)
                val end = (st + b.estimatedDurationMinutes.coerceIn(5, 480)).coerceAtMost(24 * 60)
                st to end
            }
            .sortedBy { it.first }

        val windows = mutableListOf<Triple<String, String, Int>>()
        var cursor = dayStart
        busy.forEach { (start, end) ->
            if (start - cursor >= minWindowMinutes) {
                windows += Triple(
                    TimeBlockLifecycleEngine.formatMinutesToHHMM(cursor),
                    TimeBlockLifecycleEngine.formatMinutesToHHMM(start),
                    start - cursor
                )
            }
            cursor = maxOf(cursor, end)
        }
        if (dayEnd - cursor >= minWindowMinutes) {
            windows += Triple(
                TimeBlockLifecycleEngine.formatMinutesToHHMM(cursor),
                TimeBlockLifecycleEngine.formatMinutesToHHMM(dayEnd),
                dayEnd - cursor
            )
        }
        return windows.take(6)
    }

    fun isSafeDateYmd(raw: String): Boolean {
        return runCatching { LocalDate.parse(raw.trim()) }.isSuccess
    }
}
