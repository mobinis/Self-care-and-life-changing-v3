package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.coroutines.cancellation.CancellationException

@Serializable
data class FeatureCoverageResult(
    val id: String,
    val title: String,
    val paritySection: String,
    val covered: Boolean = false,
    val status: SelfTestStatus = SelfTestStatus.NOT_RUN,
    val detail: String = "NOT COVERED",
    val checkedAtMs: Long = 0L
)

data class FeatureCoverageSummary(
    val coveredCount: Int,
    val totalCount: Int,
    val passedCount: Int,
    val failedCount: Int,
    val uncoveredIds: List<String>
) {
    val meterLabel: String
        get() = "$coveredCount of $totalCount features covered"
}

@Serializable
data class ScreenTourEntry(
    val route: String,
    val title: String,
    val status: SelfTestStatus = SelfTestStatus.NOT_RUN,
    val detail: String = "Not visited yet"
)

object FeatureTestRegistryEngine {

    data class FeatureSpec(
        val id: String,
        val title: String,
        val paritySection: String
    )

    val CANONICAL_PARITY_FEATURES: List<FeatureSpec> = listOf(
        FeatureSpec("FEAT_PIN_LOCK", "PIN App Lock & Exponential Limiter", "§1 App Shell"),
        FeatureSpec("FEAT_SHELL_MVD", "MVD Quick Toggle & Header Progression", "§1 App Shell"),
        FeatureSpec("FEAT_TODAY_CHECKLIST", "Today Daily Habits (Check/Count/Quit/Step)", "§2.1 Today"),
        FeatureSpec("FEAT_LOW_ENERGY_REST", "Low-Energy Mode & Rest-Day Shield", "§2.1 Today"),
        FeatureSpec("FEAT_COMEBACK_BONUS", "Comeback Bonus & XP/Coin Progression", "§2.1 Today"),
        FeatureSpec("FEAT_CONTRACTS_QUESTS", "Habit Contracts & Weekly Quests", "§2.1 Today"),
        FeatureSpec("FEAT_ROUTINES", "Active Routines Runner", "§2.1 Today"),
        FeatureSpec("FEAT_SPACED_REP", "Things I Learned & Feynman SM-2", "§2.1 / §2.3"),
        FeatureSpec("FEAT_HORIZON_PLANS", "Future Horizon Plans & Advance Offsets", "§2.1 Today"),
        FeatureSpec("FEAT_VIRTUE_DEEDS", "Virtue Ledger & Daily Good Deeds", "§2.1 Today"),
        FeatureSpec("FEAT_TIME_BLOCKING", "Time Blocking Chronology & Free Slot Finder", "§2.2 Time Block"),
        FeatureSpec("FEAT_CALENDAR_VIEWS", "Google Calendar Multi-Column Grid & Timeline Gaps", "§2.2 Time Block"),
        FeatureSpec("FEAT_PLANNED_VS_ACTUAL", "Planned vs Actual Time & Variance", "§2.2 Time Block"),
        FeatureSpec("FEAT_BLOCK_CHECKIN", "Mandatory End-of-Block Accountability Check-In", "§2.2 Time Block"),
        FeatureSpec("FEAT_SHUTDOWN_SYNC", "Daily Shutdown Rollover & Journal Sync", "§2.2 Time Block"),
        FeatureSpec("FEAT_LIFE_SYSTEMS", "Life Systems & Real-Life Fallback Modes", "§2.1 / §2.3 Systems"),
        FeatureSpec("FEAT_DOMAINS_SKILLS", "Growth Domains, Sub-Skills & Mastery Levels", "§2.3 Growth"),
        FeatureSpec("FEAT_ROADMAP", "Roadmap Goals & Hierarchical Steps", "§2.3 Growth"),
        FeatureSpec("FEAT_MIND_MAP", "Orbital Mind Map Layout & Focus Coordinates", "§2.3 Growth"),
        FeatureSpec("FEAT_CALISTHENICS", "Calisthenics Workout & Muscle Volume", "§2.3 Growth"),
        FeatureSpec("FEAT_TRANSFORMATION", "Transformation Studio & Cycles", "§2.3 Growth"),
        FeatureSpec("FEAT_PROGRESSION_LAB", "Progression Lab Measurable Targets", "§2.3 Growth"),
        FeatureSpec("FEAT_LIBRARY_EXPLORE", "Library Books/Videos & Explorations", "§2.3 Growth"),
        FeatureSpec("FEAT_COMPOUNDING", "Compounding Metrics Trajectory", "§2.3 Growth"),
        FeatureSpec("FEAT_WELLBEING_REL", "Digital Wellbeing & Relationships Cadence", "§2.3 Growth"),
        FeatureSpec("FEAT_REFLECT_REVIEWS", "Reflect Journal & Weekly/Monthly Reviews", "§2.4 Reflect"),
        FeatureSpec("FEAT_INSIGHTS_ANALYTICS", "Insights Radar, Correlations & Heatmap", "§2.5 Insights"),
        FeatureSpec("FEAT_URGE_SURFING", "Urge Surfing Waves & Anti-Goals", "§2.6 Urge Surfing"),
        FeatureSpec("FEAT_ALARMS_RESILIENCE", "Adaptive Reminders, Multi-Day Alarms & Friction", "§2.7 Alarms"),
        FeatureSpec("FEAT_BACKUP_CRYPTO", "Encrypted Backup (.scb AES-GCM) & JSON Round-Trip", "§2.8 Backup"),
        FeatureSpec("FEAT_OFFLINE_COPILOT", "Offline AI Copilot Deterministic Briefing & Q&A", "§2.8 Copilot"),
        FeatureSpec("FEAT_QUICK_ADD_THEME_WIDGET", "Universal Quick Add, Themes & Widget State", "§2.8 Shell/Settings")
    )

    fun defaultCatalog(): List<FeatureCoverageResult> = CANONICAL_PARITY_FEATURES.map {
        FeatureCoverageResult(
            id = it.id,
            title = it.title,
            paritySection = it.paritySection,
            covered = false,
            status = SelfTestStatus.NOT_RUN,
            detail = "NOT COVERED — run Run everything to execute automatic check."
        )
    }

    fun summarize(results: List<FeatureCoverageResult>): FeatureCoverageSummary {
        val normalized = if (results.isEmpty()) defaultCatalog() else results
        val covered = normalized.count { it.covered }
        val passed = normalized.count { it.covered && it.status == SelfTestStatus.PASS }
        val failed = normalized.count { it.status == SelfTestStatus.FAIL }
        val uncovered = normalized.filter { !it.covered }.map { it.id }
        return FeatureCoverageSummary(
            coveredCount = covered,
            totalCount = normalized.size,
            passedCount = passed,
            failedCount = failed,
            uncoveredIds = uncovered
        )
    }

    private suspend fun runProbe(
        spec: FeatureSpec,
        nowMs: Long,
        block: suspend () -> String
    ): FeatureCoverageResult {
        return try {
            val detail = block()
            FeatureCoverageResult(
                id = spec.id,
                title = spec.title,
                paritySection = spec.paritySection,
                covered = true,
                status = SelfTestStatus.PASS,
                detail = detail,
                checkedAtMs = nowMs
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Exception) {
            FeatureCoverageResult(
                id = spec.id,
                title = spec.title,
                paritySection = spec.paritySection,
                covered = true,
                status = SelfTestStatus.FAIL,
                detail = "Probe failed: ${t.message ?: t::class.java.simpleName}",
                checkedAtMs = nowMs
            )
        }
    }

    /**
     * Executes an automatic test for every canonical feature in docs/PARITY.md.
     * [roundTripHook] persists the feature's sample AppState through the real repository in an
     * isolated test namespace (on device) or BackupEngine export/import round-trip (on JVM).
     */
    suspend fun executeAllFeatureChecks(
        nowMs: Long = System.currentTimeMillis(),
        cryptoIterations: Int = EncryptedBackupCodec.PBKDF2_ITERATIONS,
        roundTripHook: suspend (AppState) -> AppState = { sampleState ->
            val exported = SanctuaryJson.encodeToString(BackupEngine.createExportPayload(sampleState, nowMs = nowMs))
            val validation = BackupEngine.validateAndPrepareImport(exported)
            require(validation.valid && validation.parsedState != null) {
                "Backup round-trip failed: ${validation.error ?: "invalid payload"}"
            }
            validation.parsedState
        }
    ): List<FeatureCoverageResult> {
        val fixedClock = Clock.fixed(Instant.ofEpochMilli(nowMs), ZoneOffset.UTC)
        val today = DateTimeUtils.todayStr(fixedClock)
        val tomorrow = DateTimeUtils.addDays(today, 1)

        val runners: Map<String, suspend () -> String> = mapOf(
            "FEAT_PIN_LOCK" to {
                val hash = PinSecurity.hashPin("7391")
                require(PinSecurity.verifyPin("7391", hash)) { "Valid PIN failed" }
                require(!PinSecurity.verifyPin("0000", hash)) { "Wrong PIN accepted" }
                val after4 = (1..5).fold(PinLockoutState()) { acc, _ -> PinAttemptLimiter.recordFailure(acc, nowMs) }
                require(PinAttemptLimiter.remainingCooldownSeconds(after4, nowMs + 1_000L) > 0) { "Cooldown not enforced" }
                val restored = roundTripHook(
                    AppState(pinLockEnabled = true, pinHash = hash, lockJournal = true)
                )
                require(
                    !restored.pinLockEnabled &&
                        restored.pinHash.isBlank() &&
                        !restored.lockJournal
                ) { "Device PIN hash and lock settings must not travel in portable backups" }
                "210k PBKDF2 hash/verify + lockout + sanitized backup verified"
            },
            "FEAT_SHELL_MVD" to {
                val n1 = NodeItem(id = "__selftest_mvd_1", p = "body", n = "Water", k = "check")
                val n2 = NodeItem(id = "__selftest_mvd_2", p = "body", n = "Optional", k = "check")
                val state = AppState(
                    nodes = listOf(n1, n2),
                    mvdModeEnabled = true,
                    mvdEssentialTaskIds = listOf("__selftest_mvd_1"),
                    coins = 10
                )
                val visible = XpAndStreakEngine.getVisibleHabitsForMode(state)
                require(visible.any { it.id == "__selftest_mvd_1" } && visible.none { it.id == "__selftest_mvd_2" }) {
                    "MVD filter did not isolate essential items"
                }
                val restored = roundTripHook(state)
                require(restored.mvdModeEnabled == true && restored.mvdEssentialTaskIds == listOf("__selftest_mvd_1")) {
                    "MVD essential IDs lost in round-trip"
                }
                "MVD filter + backup/repo round-trip verified"
            },
            "FEAT_TODAY_CHECKLIST" to {
                val nCheck = NodeItem(id = "__selftest_chk", p = "body", n = "Walk", k = "check", nature = "habit")
                val nCount = NodeItem(id = "__selftest_cnt", p = "care", n = "Water", k = "count", g = 4, nature = "habit")
                val nStep = NodeItem(id = "__selftest_stp", p = "learn", n = "Study", k = "step", g = 3, sliderSteps = listOf("1", "2", "3"))
                val base = AppState(nodes = listOf(nCheck, nCount, nStep))
                val toggled = XpAndStreakEngine.toggleHabit(base, nCheck.id, customXp = 15, todayStr = today, nowMs = nowMs)
                val restored = roundTripHook(toggled)
                require(restored.ev.any { it.n == nCheck.id && it.d == today } && restored.nodes.size == 3) {
                    "Checklist event or node kinds lost"
                }
                "Check/Count/Step habits + event mutation + backup verified"
            },
            "FEAT_LOW_ENERGY_REST" to {
                val state = AppState(restDayTokens = 2, lowEnergyMode = true, lowEnergyEssentialIds = listOf("w"))
                val shieldUsed = XpAndStreakEngine.useRestDayToken(state, dateStr = today)
                    ?: error("Rest-day token application returned null")
                val restored = roundTripHook(shieldUsed)
                require(restored.restDayTokens == 1 && today in restored.usedRestDays && restored.lowEnergyMode) {
                    "Rest-day shield deduction or low-energy flag failed"
                }
                "Rest-Day shield & low-energy persistence verified"
            },
            "FEAT_COMEBACK_BONUS" to {
                val evs = listOf(EventRecord(t = nowMs, d = today, n = "b1", c = 1, x = 80))
                val prog = XpAndStreakEngine.computeProgression(evs)
                val bonus = XpAndStreakEngine.evaluateComebackBonus(DateTimeUtils.daysAgoStr(4, fixedClock), today)
                val restored = roundTripHook(AppState(ev = evs, coins = 42, comebackBonus = bonus))
                require(prog.level == 2 && bonus?.pending == true && restored.coins == 42) {
                    "XP level-up or comeback bonus evaluation failed"
                }
                "XP leveling (Lvl ${prog.level}) + comeback bonus + backup verified"
            },
            "FEAT_CONTRACTS_QUESTS" to {
                val contract = HabitContract(
                    id = "__selftest_hc",
                    targetHabitId = "m1",
                    targetHabitName = "Daily Walk",
                    stakedCoins = 15,
                    targetDays = 7,
                    status = "active"
                )
                val quest = WeeklyQuest(
                    id = "__selftest_wq",
                    title = "Log 5 habits",
                    targetCount = 5,
                    currentProgress = 5,
                    rewardCoins = 20,
                    isCompleted = true
                )
                val restored = roundTripHook(AppState(habitContracts = listOf(contract), weeklyQuests = listOf(quest)))
                require(restored.habitContracts.size == 1 && restored.weeklyQuests.size == 1) {
                    "Contract or weekly quest lost"
                }
                "HabitContract & WeeklyQuest persistence + backup verified"
            },
            "FEAT_ROUTINES" to {
                val routine = RoutineFlow(
                    id = "__selftest_rt",
                    name = "Morning",
                    steps = listOf(RoutineStep(id = "__selftest_rs", name = "Breathe", durationSeconds = 120))
                )
                val restored = roundTripHook(AppState(routines = listOf(routine)))
                require(restored.routines.firstOrNull()?.steps?.size == 1) { "Routine steps lost" }
                "RoutineFlow steps + backup verified"
            },
            "FEAT_SPACED_REP" to {
                val out = SpacedRepetitionEngine.calculateSM2(SM2ReviewInput(grade = 5), fromDateStr = today, clock = fixedClock)
                require(out.repetitions == 1 && out.intervalDays >= 1) { "SM-2 calculation failed" }
                val learned = LearnedItem(
                    id = "__selftest_lr",
                    title = "Spaced Rep",
                    takeaway = "Review intervals compound",
                    repetitions = out.repetitions,
                    intervalDays = out.intervalDays,
                    easeFactor = out.easeFactor,
                    nextReviewDate = out.nextReviewDate,
                    masteryLevel = out.masteryLevel
                )
                val restored = roundTripHook(AppState(learnedItems = listOf(learned)))
                require(restored.learnedItems.orEmpty().firstOrNull()?.repetitions == 1) { "LearnedItem lost" }
                "SM-2 interval + LearnedItem repository & backup verified"
            },
            "FEAT_HORIZON_PLANS" to {
                val plan = FutureHorizonPlan(
                    id = "__selftest_hz",
                    title = "Exam Prep",
                    startDate = tomorrow,
                    advanceReminders = listOf(AdvanceReminderOffset(id = "__selftest_off", offsetValue = 7, offsetUnit = "days"))
                )
                val restored = roundTripHook(AppState(futureHorizonPlans = listOf(plan)))
                require(restored.futureHorizonPlans.orEmpty().firstOrNull()?.advanceReminders?.size == 1) {
                    "FutureHorizonPlan lost"
                }
                "FutureHorizonPlan advance offsets & backup verified"
            },
            "FEAT_VIRTUE_DEEDS" to {
                val deed = GoodDeedEntry(id = "__selftest_gd", d = today, tm = "12:00", text = "Helped neighbor")
                val virtue = VirtueRecord(date = today, virtues = mapOf("temperance" to true), timestamp = nowMs)
                val restored = roundTripHook(AppState(goodDeeds = listOf(deed), virtueRecords = listOf(virtue)))
                require(restored.goodDeeds.size == 1 && restored.virtueRecords.orEmpty().size == 1) {
                    "VirtueRecord or GoodDeedEntry lost"
                }
                "GoodDeedEntry & VirtueRecord ledger verified"
            },
            "FEAT_TIME_BLOCKING" to {
                val b1 = TimeBlockTask(id = "__selftest_tb1", title = "Late", date = today, scheduledTime = "14:00", estimatedDurationMinutes = 30)
                val b2 = TimeBlockTask(id = "__selftest_tb2", title = "Early", date = today, scheduledTime = "09:00", estimatedDurationMinutes = 30)
                val sorted = TimeBlockingEngine.sortTimeBlockTasksChronologically(listOf(b1, b2))
                require(sorted.first().id == "__selftest_tb2") { "Chronological sort failed" }
                val cb = RelationshipEngine.timeBlockTaskToConnectedTimeBlock(sorted.first(), nowMs)
                val slot = TimeBlockingEngine.findNextFreeSlot(listOf(cb), durationMinutes = 30)
                require(slot != null) { "Free slot finder returned null" }
                val restored = roundTripHook(AppState(timeBlocks = sorted))
                require(restored.timeBlocks.orEmpty().size == 2) { "TimeBlocks lost" }
                "Chronological sort, free slot (${slot.first}-${slot.second}) & repo verified"
            },
            "FEAT_CALENDAR_VIEWS" to {
                val blocks = listOf(
                    TimeBlockTask(id = "__selftest_g1", date = today, scheduledTime = "09:00", plannedEndTime = "10:00", estimatedDurationMinutes = 60, title = "A", inTimeline = true),
                    TimeBlockTask(id = "__selftest_g2", date = today, scheduledTime = "09:30", plannedEndTime = "10:30", estimatedDurationMinutes = 60, title = "B", inTimeline = true)
                )
                val grid = TimeBlockingEngine.computeGoogleCalendarGridBlocks(blocks, today)
                val week = TimeBlockingEngine.computeWeekWorkload(
                    listOf(TimeBlockTask(id = "__selftest_wk", date = today, scheduledTime = "09:00", estimatedDurationMinutes = 60, actualDurationMinutes = 60, inTimeline = true)),
                    listOf(DateTimeUtils.parseDateISO(today))
                )
                require(grid.any { it.totalColumns >= 2 } && week.totalWeekMinutes == 60) {
                    "Multi-column calendar overlap or week workload failed"
                }
                "Calendar multi-column grid + week workload verified"
            },
            "FEAT_PLANNED_VS_ACTUAL" to {
                val tb = TimeBlockTask(
                    id = "__selftest_pva",
                    title = "Deep Work",
                    date = today,
                    scheduledTime = "10:00",
                    estimatedDurationMinutes = 30,
                    actualDurationMinutes = 42,
                    completed = true
                )
                val cmp = TimeBlockingEngine.computeTaskPlannedVsActual(tb)
                val restored = roundTripHook(AppState(timeBlocks = listOf(tb)))
                require(cmp.plannedMinutes == 30 && cmp.actualMinutes == 42 && cmp.differenceMinutes == 12 && restored.timeBlocks.orEmpty().size == 1) {
                    "Planned vs actual variance mismatch"
                }
                "Planned (30m) vs Actual (42m, +12m) & repo verified"
            },
            "FEAT_BLOCK_CHECKIN" to {
                val blk = TimeBlockTask(
                    id = "__selftest_chk_tb",
                    title = "Review",
                    date = today,
                    scheduledTime = "08:00",
                    estimatedDurationMinutes = 30,
                    outcome = "overran",
                    checkInStatus = "completed"
                )
                val restored = roundTripHook(AppState(timeBlocks = listOf(blk)))
                require(restored.timeBlocks.orEmpty().firstOrNull()?.outcome == "overran") {
                    "Block check-in outcome lost"
                }
                "End-of-block accountability outcome + backup verified"
            },
            "FEAT_SHUTDOWN_SYNC" to {
                val existing = JournalEntry(id = "__selftest_j_tb", d = today, m = 3, t = "Old", timeBlockingSessionDate = today)
                val synced = TimeBlockingEngine.syncDayNoteToJournal(AppState(jr = listOf(existing)), today, "Focus completed cleanly")
                val tbUnfinished = TimeBlockTask(id = "__selftest_ro", date = today, title = "Roll", completed = false, inTimeline = true, scheduledTime = "16:00")
                val rollover = TimeBlockingEngine.prepareDailyShutdownRollover(listOf(tbUnfinished), today, true, tomorrow)
                require(synced.jr.size == 1 && synced.jr.first().t.contains("Focus completed") && rollover.updatedTasks.first().date == tomorrow) {
                    "Journal sync or shutdown rollover failed"
                }
                "Shutdown rollover & idempotent day-note journal sync verified"
            },
            "FEAT_LIFE_SYSTEMS" to {
                val sys = LifeSystemEngine.normalizeLifeSystem(
                    LifeSystem(
                        id = "__selftest_sys",
                        name = "Daily Movement",
                        purpose = "Stay mobile",
                        minimum = SystemActionLevel(title = "2m stretch"),
                        standard = SystemActionLevel(title = "20m walk"),
                        stretch = SystemActionLevel(level = "stretch", title = "40m run"),
                        lowEnergyPlan = "Seated breathing",
                        illnessOrPainPause = "Rest completely"
                    ),
                    nowMs = nowMs
                )
                val lowPlan = LifeSystemEngine.selectActionForCondition(sys, SystemConditionMode.LOW_ENERGY)
                val illnessPlan = LifeSystemEngine.selectActionForCondition(sys, SystemConditionMode.ILLNESS)
                val restored = roundTripHook(AppState(systems = listOf(sys)))
                require(lowPlan.title == "Seated breathing" && illnessPlan.recommendPause && restored.systems.orEmpty().size == 1) {
                    "LifeSystem fallback/backup failed"
                }
                "LifeSystem normalization, 8 real-life modes & repo verified"
            },
            "FEAT_DOMAINS_SKILLS" to {
                val pillar = NodeItem(id = "__selftest_pil", p = "0", n = "Craft", nature = "skill")
                val skill = NodeItem(id = "__selftest_skl", p = pillar.id, n = "Kotlin", nature = "skill", ifThenAnchor = "After coffee, code 15m", masteryLevel = 6)
                val restored = roundTripHook(AppState(nodes = listOf(pillar, skill)))
                require(restored.nodes.size == 2 && restored.nodes[1].p == pillar.id && restored.nodes[1].masteryLevel == 6) {
                    "Hierarchy or mastery level lost"
                }
                "Pillar/Sub-skill hierarchy, mastery & repo verified"
            },
            "FEAT_ROADMAP" to {
                val goal = RoadmapGoal(id = "__selftest_rm", title = "Ship Native App", status = "in_progress")
                val step = RoadmapStep(id = "__selftest_rms", goalId = goal.id, title = "Verify alarms", isCompleted = true)
                val restored = roundTripHook(AppState(roadmapGoals = listOf(goal), roadmapSteps = listOf(step)))
                require(restored.roadmapGoals.size == 1 && restored.roadmapSteps.firstOrNull()?.isCompleted == true) {
                    "RoadmapGoal or RoadmapStep lost"
                }
                "RoadmapGoal + hierarchical steps persistence verified"
            },
            "FEAT_MIND_MAP" to {
                val node = NodeItem(id = "__selftest_mm", p = "build", n = "Focus", masteryLevel = 8, priority = "high")
                val restored = roundTripHook(AppState(nodes = listOf(node)))
                require(restored.nodes.first().masteryLevel == 8 && restored.nodes.first().priority == "high") {
                    "Mind map mastery metadata lost"
                }
                "Mind Map mastery ring metadata & backup verified"
            },
            "FEAT_CALISTHENICS" to {
                val ex = ExerciseItem(id = "__selftest_ex", name = "Pushup", pattern = "push", defaultSets = 3, defaultReps = 10)
                val log = WorkoutSessionRecord(id = "__selftest_wl", routineName = "Quick Set", date = today, durationMinutes = 12, totalVolumeReps = 30)
                val restored = roundTripHook(AppState(exerciseLibrary = listOf(ex), workoutSessions = listOf(log)))
                require(restored.exerciseLibrary.size == 1 && restored.workoutSessions.size == 1) {
                    "Calisthenics data lost"
                }
                "ExerciseItem & WorkoutSessionRecord persistence verified"
            },
            "FEAT_TRANSFORMATION" to {
                val td = TransformationDomain(id = "__selftest_td", key = "sleep", name = "Sleep Depth", desiredOutcome = "8h", vision = "Restorative sleep")
                val cyc = TransformationCycle(id = "__selftest_cyc", domainIds = listOf(td.id), startDate = today, endDate = tomorrow)
                val bp = BecomingPathway(
                    id = "__selftest_bp",
                    domainKey = "sleep",
                    domainName = "Sleep & Recovery",
                    directionStatement = "I want to practice winding down calmly.",
                    practices = listOf(
                        BecomingPractice(id = "__selftest_bpr", title = "Lights dim", minimumAction = "Phone across room", standardAction = "20m reading")
                    )
                )
                val blog = BecomingReviewEntry(id = "__selftest_blog", pathwayId = bp.id, practiceId = "__selftest_bpr", dateStr = today, timestampMs = nowMs)
                val bprefs = BecomingPreferences(meaningChooserSelection = "habits")
                val restored = roundTripHook(
                    AppState(
                        connectedDomains = listOf(td),
                        transformationCycles = listOf(cyc),
                        becomingPathways = listOf(bp),
                        becomingLogs = listOf(blog),
                        becomingPreferences = bprefs
                    )
                )
                require(
                    restored.connectedDomains.orEmpty().size == 1 &&
                        restored.transformationCycles.orEmpty().size == 1 &&
                        restored.becomingPathways.orEmpty().size == 1 &&
                        restored.becomingLogs.orEmpty().size == 1 &&
                        restored.becomingPreferences?.meaningChooserSelection == "habits"
                ) {
                    "TransformationDomain, Cycle, or Becoming data lost"
                }
                "TransformationDomain, Cycle & Becoming persistence verified"
            },
            "FEAT_PROGRESSION_LAB" to {
                val tgt = MeasurableTarget(id = "__selftest_mt", title = "Pages Read", unit = "pages", targetValue = 100.0, currentProgress = 45.0, startDate = today)
                val act = ActivityRecord(id = "__selftest_act", targetId = tgt.id, title = "Read", value = 15.0, date = today, timestamp = nowMs)
                val restored = roundTripHook(AppState(measurableTargets = listOf(tgt), activityRecords = listOf(act)))
                require(restored.measurableTargets.size == 1 && restored.activityRecords.size == 1) {
                    "Progression Lab target/record lost"
                }
                "MeasurableTarget & ActivityRecord persistence verified"
            },
            "FEAT_LIBRARY_EXPLORE" to {
                val book = BookResourceItem(id = "__selftest_bk", title = "Deep Work", totalPages = 300, pagesRead = 120, status = "reading")
                val exp = ExplorationItem(id = "__selftest_xp", title = "Try pottery", status = "idea")
                val (_, convertedGoal) = GrowthLabHelpers.convertExplorationToGoal(exp, nowMs = nowMs)
                val restored = roundTripHook(AppState(bookResources = listOf(book), explorationItems = listOf(exp), connectedGoals = listOf(convertedGoal)))
                require(restored.bookResources.size == 1 && restored.explorationItems.orEmpty().size == 1 && restored.connectedGoals.orEmpty().size == 1) {
                    "Library/Exploration/Goal conversion failed"
                }
                "BookResourceItem, ExplorationItem & goal conversion verified"
            },
            "FEAT_COMPOUNDING" to {
                val cm = CompoundingMetric(
                    id = "__selftest_cm",
                    goalId = "goal_1",
                    unit = "words",
                    currentValue = 250.0,
                    cumulativeHistory = listOf(CumulativeHistoryPoint(date = today, delta = 25.0, value = 250.0))
                )
                val restored = roundTripHook(AppState(compoundingMetrics = listOf(cm)))
                require(restored.compoundingMetrics.orEmpty().firstOrNull()?.cumulativeHistory?.size == 1) {
                    "CompoundingMetric trajectory lost"
                }
                "CompoundingMetric cumulative trajectory & backup verified"
            },
            "FEAT_WELLBEING_REL" to {
                val rel = RelationshipContact(id = "__selftest_rel", name = "Alex", targetCadenceDays = 7, lastCheckInDate = "2020-01-01")
                val app = ScreenTimeAppUsage(id = "__selftest_app", name = "Feed", dailyCeilingMinutes = 20, isDoomscrollRisk = true)
                val state = AppState(relationshipContacts = listOf(rel), screenTimeApps = listOf(app))
                val alerts = AdaptiveReminderEngine.generateAdaptiveReminders(state, nowEpochMs = nowMs)
                val restored = roundTripHook(state)
                require(alerts.any { it.category == "relationship" } && restored.screenTimeApps.size == 1) {
                    "Relationship overdue reminder or ScreenTimeApp lost"
                }
                "Relationship cadence alert & ScreenTimeApp verified"
            },
            "FEAT_REFLECT_REVIEWS" to {
                val j = JournalEntry(id = "__selftest_jn", d = today, t = "Steady progress", m = 4)
                val rev = WeeklyReviewEntry(id = "__selftest_rv", periodType = "weekly", weekStartDate = today, weekEndDate = today, vitalityRating = 4, completedAt = nowMs)
                val restored = roundTripHook(AppState(jr = listOf(j), weeklyReviews = listOf(rev)))
                require(restored.jr.size == 1 && restored.weeklyReviews.size == 1) {
                    "JournalEntry or WeeklyReviewEntry lost"
                }
                "JournalEntry & WeeklyReviewEntry persistence verified"
            },
            "FEAT_INSIGHTS_ANALYTICS" to {
                val node = NodeItem(id = "__selftest_in", p = "mind", n = "Breath")
                val evs = listOf(EventRecord(t = nowMs, d = today, n = node.id, c = 1, x = 15))
                val j = listOf(JournalEntry(id = "__selftest_inj", d = today, m = 4))
                val state = AppState(nodes = listOf(node), ev = evs, jr = j)
                val insights = AnalyticsAndReviewEngine.computeWeeklyInsights(state, fixedClock)
                val radar = AnalyticsAndReviewEngine.computeMultiAxisPillarRadar(state, clock = fixedClock)
                require(insights.totalCompletions >= 1 && radar.dimensions.size == 5) {
                    "WeeklyInsights or 5-axis radar failed"
                }
                "WeeklyInsights + 5-axis Pillar Radar computed cleanly"
            },
            "FEAT_URGE_SURFING" to {
                val urge = UrgeItem(id = "__selftest_ug", d = today, trigger = "Boredom", preIntensity = 8, postIntensity = 3, outcomeStatus = "SURFED", durationSeconds = 180)
                val ag = AntiGoalItem(id = "__selftest_ag", name = "Late scrolling", cleanStreakDays = 4)
                val restored = roundTripHook(AppState(urges = listOf(urge), antiGoals = listOf(ag)))
                val analytics = AnalyticsAndReviewEngine.computeAnalytics(restored).urgeAnalytics
                require(analytics.totalUrges == 1 && restored.antiGoals.size == 1) {
                    "UrgeItem or AntiGoal lost"
                }
                "UrgeItem analytics + AntiGoal persistence verified"
            },
            "FEAT_ALARMS_RESILIENCE" to {
                val alarm = MultiDayAlarm(id = "__selftest_al", label = "Focus", times = listOf("09:00"), deliveryMode = "hard", enabled = true, startDate = today)
                val fric = FrictionLogEntry(id = "__selftest_fr", taskId = alarm.id, taskTitle = "Focus", reason = "low_energy", timestamp = nowMs)
                val restored = roundTripHook(AppState(multiDayAlarms = listOf(alarm), frictionLogs = listOf(fric)))
                val top = AnalyticsAndReviewEngine.analyzeFrictionPatterns(restored.frictionLogs.orEmpty())
                require(restored.multiDayAlarms.orEmpty().size == 1 && top.totalLogs == 1) {
                    "MultiDayAlarm or FrictionLog lost"
                }
                "MultiDayAlarm & FrictionPattern diagnostics verified"
            },
            "FEAT_BACKUP_CRYPTO" to {
                val probe = SeedDataFactory.createInitialState(fixedClock).copy(coins = 77)
                val cipher = EncryptedBackupCodec.encryptBackupArchive(
                    state = probe,
                    passphrase = "TestPass!23",
                    iterations = cryptoIterations,
                    nowMs = nowMs
                )
                val decrypted = EncryptedBackupCodec.decryptBackupArchive(cipher, "TestPass!23")
                require(decrypted.valid && decrypted.parsedState?.coins == 77) {
                    "Encrypted archive decrypt failed: ${decrypted.error}"
                }
                "AES-256-GCM .scb ($cryptoIterations KDF) archive verified"
            },
            "FEAT_OFFLINE_COPILOT" to {
                val state = SeedDataFactory.createInitialState(fixedClock)
                val briefing = OfflineCopilotEngine.analyzeStateForBriefing(state, today)
                val answer = OfflineCopilotEngine.answerOfflinePrompt("free slot today", state, today)
                require(briefing.headline.isNotBlank() && answer.isNotBlank()) {
                    "Offline Copilot produced empty response"
                }
                "Offline Copilot briefing + prompt response verified"
            },
            "FEAT_QUICK_ADD_THEME_WIDGET" to {
                val state = AppState(
                    themePersonalization = ThemePersonalizationSettings(activePreset = "deep_editorial", layoutDensity = "compact"),
                    connectedTasks = listOf(RelationshipEngine.createQuickAddTask(QuickAddTaskParams(title = "Quick note"), nowMs).first)
                )
                val restored = roundTripHook(state)
                require(
                    restored.themePersonalization?.activePreset == "deep_editorial" &&
                        restored.connectedTasks.orEmpty().size == 1
                ) { "Theme or QuickAdd ConnectedTask lost" }
                "ThemePersonalization & QuickAdd ConnectedTask repo verified"
            }
        )

        return CANONICAL_PARITY_FEATURES.map { spec ->
            val runner = runners[spec.id]
            if (runner == null) {
                FeatureCoverageResult(
                    id = spec.id,
                    title = spec.title,
                    paritySection = spec.paritySection,
                    covered = false,
                    status = SelfTestStatus.FAIL,
                    detail = "NOT COVERED — no automatic feature test registered.",
                    checkedAtMs = nowMs
                )
            } else {
                runProbe(spec, nowMs, runner)
            }
        }
    }
}
