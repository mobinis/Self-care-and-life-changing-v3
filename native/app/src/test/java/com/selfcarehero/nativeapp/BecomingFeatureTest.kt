package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AiContextGraphBuilder
import com.selfcarehero.nativeapp.domain.AiContextScope
import com.selfcarehero.nativeapp.domain.AlertItem
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.BecomingEngine
import com.selfcarehero.nativeapp.domain.BecomingPathway
import com.selfcarehero.nativeapp.domain.BecomingPractice
import com.selfcarehero.nativeapp.domain.BecomingPreferences
import com.selfcarehero.nativeapp.domain.BecomingReviewEntry
import com.selfcarehero.nativeapp.domain.BookResourceItem
import com.selfcarehero.nativeapp.domain.ConnectedGoal
import com.selfcarehero.nativeapp.domain.ConnectedTask
import com.selfcarehero.nativeapp.domain.CourseItem
import com.selfcarehero.nativeapp.domain.CourseLesson
import com.selfcarehero.nativeapp.domain.CourseModule
import com.selfcarehero.nativeapp.domain.CrossHubSynergyEngine
import com.selfcarehero.nativeapp.domain.EncryptedBackupCodec
import com.selfcarehero.nativeapp.domain.EntityRelationEngine
import com.selfcarehero.nativeapp.domain.ExportPayload
import com.selfcarehero.nativeapp.domain.JournalEntityLink
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.JournalHubEngine
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.ManualAiContextSelection
import com.selfcarehero.nativeapp.domain.ManualAiHandoffEngine
import com.selfcarehero.nativeapp.domain.ManualAiHandoffSessionState
import com.selfcarehero.nativeapp.domain.ManualAiIntent
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.RoadmapGoal
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingAnalytics
import com.selfcarehero.nativeapp.domain.UrgeItem
import com.selfcarehero.nativeapp.domain.VideoResourceItem
import com.selfcarehero.nativeapp.domain.WholeAppControlRegistry
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BecomingFeatureTest {

    private val today = "2026-12-18"
    private val nowMs = 1_797_600_000_000L

    @Test
    fun pathwayLifecycleExtendedDetailsTurningPointsAndBackupRoundTripPreserveHistory() {
        val base = SeedDataFactory.createInitialState()
        val p1 = BecomingEngine.createPathway(
            state = base,
            domainKey = "fitness_movement",
            domainName = "Fitness & Movement",
            icon = "dumbbell",
            meaningFocus = "habits",
            valuesWhy = "Keep joints steady for daily work.",
            directionStatement = "I want to practice being someone who moves calmly most mornings.",
            boundaryNote = "No training through pain.",
            initialPractice = BecomingPractice(
                title = "Morning mobility",
                minimumAction = "2-minute shoulder roll",
                standardAction = "15-minute mobility flow",
                stretchAction = "30-minute full circuit",
                planBAction = "60-second seated neck stretch",
                cueText = "After brushing teeth",
                durationMinutes = 15,
                weeklyTargetCount = 4
            ),
            nowMs = nowMs
        )
        val created = p1.becomingPathways.orEmpty().first()
        assertEquals("active", created.status)
        assertEquals(1, created.revisions.size)
        assertEquals(1, created.practices.size)

        val edited = BecomingEngine.updatePathway(
            state = p1,
            pathwayId = created.id,
            domainKey = created.domainKey,
            domainName = created.domainName,
            icon = created.icon,
            meaningFocus = "actions",
            valuesWhy = "Energy and mood stability.",
            directionStatement = "I want to practice being someone who protects morning movement.",
            boundaryNote = "No guilt on rest days.",
            futureSelfNote = "",
            revisionNote = "Clarified wording",
            nowMs = nowMs + 1000L
        )
        val withDetails = BecomingEngine.updatePathwayDetails(
            state = edited,
            pathwayId = created.id,
            transform = {
                it.copy(
                    roleContexts = listOf("Home", "Work / Craft"),
                    strengthsNote = "Already consistent with brushing teeth.",
                    notThisDistinction = "Calm care, not marathon intensity.",
                    futureSelfSnapshot = "Six months out: moving gently before opening email.",
                    userOutcomeLabel = "Steady energetic mornings",
                    userOutcomeTargetPerWeek = 4,
                    experimentHypothesis = "Keep mat visible beside desk for 7 days."
                )
            },
            nowMs = nowMs + 1500L
        )
        val withTurningPoint = BecomingEngine.addTurningPoint(
            state = withDetails,
            pathwayId = created.id,
            title = "Returned calmly after travel week",
            note = "Used 2-minute minimum without guilt.",
            kind = "return",
            dateStr = today,
            nowMs = nowMs + 1800L
        )
        assertEquals(1, withTurningPoint.becomingPathways!!.first().turningPoints.size)

        val afterEdit = withTurningPoint.becomingPathways.orEmpty().first { it.id == created.id }
        assertEquals(2, afterEdit.revisions.size)

        val practiced = BecomingEngine.applyPracticeAction(
            state = withTurningPoint,
            pathwayId = created.id,
            practiceId = created.practices.first().id,
            actionType = "done",
            todayStr = today,
            nowMs = nowMs + 2000L
        )!!
        val paused = BecomingEngine.setPathwayStatus(practiced.nextState, created.id, "paused", nowMs + 3000L)
        assertEquals("paused", paused.becomingPathways.orEmpty().first().status)
        assertEquals(1, paused.becomingLogs.orEmpty().size)

        val archived = BecomingEngine.setPathwayStatus(paused, created.id, "archived", nowMs + 4000L)
        val resumed = BecomingEngine.setPathwayStatus(archived, created.id, "active", nowMs + 5000L)
        assertEquals("active", resumed.becomingPathways.orEmpty().first().status)
        assertEquals(1, resumed.becomingLogs.orEmpty().size)
        assertEquals(2, resumed.becomingPathways.orEmpty().first().revisions.size)

        // Turning point delete preserves everything else
        val tpId = resumed.becomingPathways!!.first().turningPoints.first().id
        val tpAddedAndKept = resumed
        val tpDeleted = BecomingEngine.deleteTurningPoint(tpAddedAndKept, created.id, tpId, nowMs + 5500L)
        assertEquals(0, tpDeleted.becomingPathways!!.first().turningPoints.size)

        // JSON Export / Import backup round-trip via real BackupEngine
        val payload = BackupEngine.createExportPayload(tpAddedAndKept, variantId = "native")
        val jsonText = SanctuaryJson.encodeToString(ExportPayload.serializer(), payload)
        val imported = BackupEngine.validateAndPrepareImport(jsonText, base)
        assertTrue(imported.valid)
        val restored = requireNotNull(imported.parsedState)
        assertEquals(1, restored.becomingPathways.orEmpty().size)
        assertEquals(1, restored.becomingLogs.orEmpty().size)
        assertEquals(listOf("Home", "Work / Craft"), restored.becomingPathways!!.first().roleContexts)
        assertEquals(1, restored.becomingPathways!!.first().turningPoints.size)

        // Encrypted .scb backup round-trip via EncryptedBackupCodec
        val encBytes = EncryptedBackupCodec.encryptBackupArchive(tpAddedAndKept, "becoming-test-pass")
        val scbImported = EncryptedBackupCodec.decryptBackupArchive(encBytes, "becoming-test-pass", base)
        assertTrue(scbImported.valid)
        assertEquals(
            afterEdit.directionStatement,
            requireNotNull(scbImported.parsedState).becomingPathways.orEmpty().first().directionStatement
        )
    }

    @Test
    fun legacyAppStateWithoutBecomingFieldsDeserializesSafely() {
        val minimalJson = SanctuaryJson.encodeToString(AppState.serializer(), AppState())
        val decoded = SanctuaryJson.decodeFromString(AppState.serializer(), minimalJson)
        assertNull(decoded.becomingPathways)
        assertNull(decoded.becomingLogs)
        assertNull(decoded.becomingPreferences)
        assertNull(BecomingEngine.pickTodayPracticeCandidate(decoded, today))
    }

    @Test
    fun todayCandidateSwapOverloadNoticeAndCapacityWorkTogetherWithoutShame() {
        var state = AppState(
            lowEnergyMode = true,
            connectedTasks = listOf(
                ConnectedTask(id = "t_open", title = "Call dentist", status = "todo"),
                ConnectedTask(id = "t_done", title = "Morning tea", status = "done")
            )
        )
        listOf(
            "deep_work" to "Focus & Craft",
            "sleep_recovery" to "Sleep & Recovery",
            "fitness_movement" to "Movement",
            "reading_study" to "Learning"
        ).forEachIndexed { idx, (key, name) ->
            state = BecomingEngine.createPathway(
                state = state,
                domainKey = key,
                domainName = name,
                icon = "compass",
                meaningFocus = "actions",
                valuesWhy = "Clarity",
                directionStatement = "I want to practice showing up steadily in $name.",
                boundaryNote = "Rest when tired",
                initialPractice = BecomingPractice(
                    id = "pr_$idx",
                    title = "Practice $name",
                    minimumAction = "2-minute minimum $name",
                    standardAction = "20-minute standard $name",
                    cueText = "Morning",
                    durationMinutes = 20
                ),
                nowMs = nowMs + idx * 1000L
            )
        }

        // >= 4 active pathways emits gentle overload notice (non-blocking)
        val overload = BecomingEngine.evaluateActivePathwayOverloadNotice(state.becomingPathways.orEmpty())
        assertNotNull(overload)
        assertTrue(overload!!.contains("4"))

        // Capacity check counts only open tasks (1 open, ignores t_done)
        val cap = BecomingEngine.evaluateTodayCapacity(state, todayStr = today, nowMinutes = 9 * 60)
        assertEquals(1, cap.openTasksCount)
        assertEquals(4, cap.activePathwaysCount)

        // Low-energy candidate selects minimum
        val candidate = BecomingEngine.pickTodayPracticeCandidate(state, today)!!
        assertTrue(candidate.isLowEnergyAdjusted)
        assertEquals("minimum", candidate.recommendedSize)
        assertTrue(candidate.alternativeCount >= 3)

        // Swap cycles to a different active pathway/practice
        val swappedPrefs = BecomingEngine.cycleTodayCandidatePreference(state)
        assertNotEquals(candidate.pathway.id, swappedPrefs.preferredTodayPathwayId)
        val swappedCandidate = BecomingEngine.pickTodayPracticeCandidate(state.copy(becomingPreferences = swappedPrefs), today)!!
        assertEquals(swappedPrefs.preferredTodayPathwayId, swappedCandidate.pathway.id)

        // Pause all prompts suppresses Today candidate without deleting pathways
        val pausedAll = state.copy(becomingPreferences = BecomingPreferences(allPromptsPaused = true))
        assertNull(BecomingEngine.pickTodayPracticeCandidate(pausedAll, today))
        assertEquals(4, pausedAll.becomingPathways.orEmpty().size)

        // Hiding hides Today candidate without modifying pathways
        val hidden = state.copy(becomingPreferences = BecomingPreferences(hideTodaySurface = true))
        assertNull(BecomingEngine.pickTodayPracticeCandidate(hidden, today))

        // Logging "not_today" stays non-punitive and does not award or subtract negative XP
        val beforeCoins = hidden.coins
        val notTodayRes = BecomingEngine.applyPracticeAction(
            state = hidden,
            pathwayId = candidate.pathway.id,
            practiceId = candidate.practice.id,
            actionType = "not_today",
            todayStr = today,
            nowMs = nowMs + 6000L
        )!!
        assertEquals("not_today", notTodayRes.logEntry.outcome)
        assertEquals(0, notTodayRes.xpAwarded)
        assertEquals(beforeCoins, notTodayRes.nextState.coins)
    }

    @Test
    fun postUrgeCandidateSuppressesUnderDistressAndRepeatStatsCountReturnsAfterMiss() {
        var state = BecomingEngine.createPathway(
            state = AppState(
                urges = listOf(
                    UrgeItem(
                        id = "u_calm",
                        d = today,
                        tm = "14:00",
                        trigger = "Afternoon fatigue scroll",
                        choice = "2-minute water & breath",
                        outcomeStatus = "SURFED"
                    )
                )
            ),
            domainKey = "emotion_calm",
            domainName = "Calm & Regulation",
            icon = "heart",
            meaningFocus = "actions",
            valuesWhy = "Stay grounded",
            directionStatement = "I want to practice pausing before reacting.",
            boundaryNote = "No pushing through burnout",
            initialPractice = BecomingPractice(
                id = "pr_calm",
                title = "Gentle pause",
                minimumAction = "3 slow breaths",
                standardAction = "5-minute walk",
                weeklyTargetCount = 4
            ),
            nowMs = nowMs
        )
        val pw = state.becomingPathways!!.first()

        // Calm post-urge candidate surfaces
        val calmPost = BecomingEngine.pickPostUrgeFollowUpCandidate(state, today)
        assertNotNull(calmPost)
        assertEquals(pw.id, calmPost!!.suggestedPathway?.id)

        // Dismissing hides it for today
        val dismissed = state.copy(becomingPreferences = BecomingPreferences(lastPostUrgePromptDismissedDate = today))
        assertNull(BecomingEngine.pickPostUrgeFollowUpCandidate(dismissed, today))

        // Distress signal suppresses post-urge candidate cleanly
        val distressedState = state.copy(
            urges = listOf(
                UrgeItem(
                    id = "u_distress",
                    d = today,
                    tm = "03:00",
                    trigger = "Haven't slept and thoughts racing",
                    note = "Panicking",
                    outcomeStatus = "SURFED"
                )
            )
        )
        assertNull(BecomingEngine.pickPostUrgeFollowUpCandidate(distressedState, today))

        // Repeat stats count returns after pause/gap cleanly
        val logs = listOf(
            BecomingReviewEntry(id = "l1", pathwayId = pw.id, practiceId = "pr_calm", dateStr = "2026-12-12", timestampMs = nowMs - 6 * 86_400_000L, outcome = "done", sizeUsed = "standard", timeOfDayBucket = "morning"),
            BecomingReviewEntry(id = "l2", pathwayId = pw.id, practiceId = "pr_calm", dateStr = "2026-12-14", timestampMs = nowMs - 4 * 86_400_000L, outcome = "not_today", sizeUsed = "minimum", timeOfDayBucket = "afternoon"),
            BecomingReviewEntry(id = "l3", pathwayId = pw.id, practiceId = "pr_calm", dateStr = "2026-12-16", timestampMs = nowMs - 2 * 86_400_000L, outcome = "adapted", sizeUsed = "minimum", timeOfDayBucket = "morning", fitRating = "useful"),
            BecomingReviewEntry(id = "l4", pathwayId = pw.id, practiceId = "pr_calm", dateStr = today, timestampMs = nowMs, outcome = "done", sizeUsed = "plan_b", timeOfDayBucket = "evening", fitRating = "unhelpful")
        )
        val stats = BecomingEngine.computeRepeatAndRecoveryStats(pw, logs, todayStr = today)
        assertEquals(1, stats.returnsAfterMissCount)
        assertEquals(3, stats.totalThisWeek)
        assertEquals(4, stats.weeklyTarget)

        // Compassionate reset begins fresh active run without deleting history logs
        val resetState = BecomingEngine.compassionateResetPathway(state.copy(becomingLogs = logs), pw.id, nowMs = nowMs + 5000L)
        val resetStats = BecomingEngine.computeRepeatAndRecoveryStats(resetState.becomingPathways!!.first(), logs, todayStr = today)
        assertEquals(0, resetStats.activeRunCountSinceReset)
        assertEquals(4, resetState.becomingLogs!!.size)
    }

    @Test
    fun crossHubLinksCoursesBooksCascadeAndTimeBlockingIdeasResolveCleanly() {
        val goal = ConnectedGoal(id = "g_1", title = "Steady Strength", status = "active")
        val habit = NodeItem(id = "n_1", p = "body", n = "Mobility Flow", k = "check")
        val task = ConnectedTask(id = "t_1", title = "Prepare workout space")
        val roadmap = RoadmapGoal(id = "rm_g1", title = "Quarterly Foundation")
        val learned = LearnedItem(id = "li_1", title = "Greasing the groove", nextReviewDate = today)
        val course = CourseItem(
            id = "crs_1",
            title = "Foundational Mobility",
            status = "active",
            modules = listOf(
                CourseModule(id = "m1", title = "Warmup", lessons = listOf(CourseLesson(id = "l1", title = "Joint Prep")))
            )
        )
        val book = BookResourceItem(id = "bk_1", title = "Tiny Habits", author = "BJ Fogg", readingProgressPercent = 40)
        val video = VideoResourceItem(id = "vid_1", title = "Breath Reset", category = "Calm")
        val reminder = AlertItem(id = "rem_1", n = "Morning cue", tm = "08:00", deliveryMode = "normal")
        val block = TimeBlockTask(
            id = "tb_bec_1",
            title = "Calm mobility session",
            date = today,
            scheduledTime = "09:00",
            estimatedDurationMinutes = 15,
            inTimeline = true,
            linkedEntityType = "becoming",
            linkedEntityId = ""
        )

        var state = AppState(
            connectedGoals = listOf(goal),
            nodes = listOf(habit),
            connectedTasks = listOf(task),
            roadmapGoals = listOf(roadmap),
            learnedItems = listOf(learned),
            courses = listOf(course),
            bookResources = listOf(book),
            videoResources = listOf(video),
            rm = listOf(reminder)
        )
        state = BecomingEngine.createPathway(
            state = state,
            domainKey = "fitness_movement",
            domainName = "Fitness",
            icon = "dumbbell",
            meaningFocus = "habits",
            valuesWhy = "Resilience",
            directionStatement = "I want to practice showing up steadily.",
            boundaryNote = "",
            initialPractice = BecomingPractice(id = "pr_mob", title = "Mobility", minimumAction = "2m", standardAction = "15m"),
            nowMs = nowMs
        )
        val pathway = state.becomingPathways!!.first()
        val linkedBlock = block.copy(linkedEntityId = pathway.id)
        state = state.copy(timeBlocks = listOf(linkedBlock))

        listOf(
            "goal" to goal.id,
            "habit" to habit.id,
            "task" to task.id,
            "roadmap" to roadmap.id,
            "learned" to learned.id,
            "course" to course.id,
            "book" to book.id,
            "video" to video.id,
            "reminder" to reminder.id,
            "timeblock" to linkedBlock.id,
            "goal" to "deleted_missing_goal_id"
        ).forEach { (type, id) ->
            state = BecomingEngine.toggleEntityLink(state, pathway.id, type, id, nowMs)
        }

        val resolved = BecomingEngine.resolveLinkedEntities(state.becomingPathways!!.first(), state)
        assertEquals(10, resolved.activeCount)
        assertEquals(1, resolved.staleCount)

        // Cross-app Time Blocking ideas emit Becoming suggestion
        val ideas = TimeBlockingAnalytics.collectCrossAppBlockIdeas(state)
        assertTrue(ideas.any { it.source == "becoming" && it.linkedEntityType == "becoming" && it.linkedEntityId == pathway.id })

        // Workspace search includes Becoming pathways without adding tools
        val searchRes = WholeAppControlRegistry.executeTool(
            state = state,
            toolName = "search_workspace",
            args = buildJsonObject { put("query", "Fitness") },
            todayStr = today,
            nowMs = nowMs
        )
        assertTrue(searchRes.ok)
        assertTrue(searchRes.outputJson.toString().contains("becoming[${pathway.id}]"))

        // Cascade when time block completes syncs a Done Becoming entry
        val backCascade = CrossHubSynergyEngine.applyTimeBlockCompletedBackCascade(state, linkedBlock, today, nowMs + 1000L)
        assertTrue(backCascade.nextState.becomingLogs.orEmpty().any { it.pathwayId == pathway.id && it.outcome == "done" })

        // Deleting goal, course, book cleanly prunes dangling Becoming IDs
        var afterDelete = EntityRelationEngine.deleteConnectedGoalAndCascade(backCascade.nextState, goal.id, nowMs + 2000L)
        assertFalse(goal.id in afterDelete.becomingPathways.orEmpty().first().linkedGoalIds)
        afterDelete = EntityRelationEngine.deleteCourseAndCascade(afterDelete, course.id, nowMs + 3000L)
        assertFalse(course.id in afterDelete.becomingPathways.orEmpty().first().linkedCourseIds)
        afterDelete = EntityRelationEngine.deleteBookResourceAndCascade(afterDelete, book.id, nowMs + 4000L)
        assertFalse(book.id in afterDelete.becomingPathways.orEmpty().first().linkedBookIds)
    }

    @Test
    fun safetyPrivacyAiHandoffBarrierInsightsAndEvidenceSourcesHold() {
        // 1. Relationship control framing flagged gently
        assertTrue(BecomingEngine.detectRelationshipControlLanguage("Make him love me again"))
        assertFalse(BecomingEngine.detectRelationshipControlLanguage("Listen calmly before replying and state my boundary"))

        // 2. Reduced-sleep / intense-activation safety trigger
        val safeNormal = BecomingEngine.detectActivationOrDistress("Slept 7 hours, took a short walk.")
        assertFalse(safeNormal.triggered)
        val elevated = BecomingEngine.detectActivationOrDistress("Haven't slept in 2 days and my thoughts racing nonstop.")
        assertTrue(elevated.triggered)
        assertTrue(elevated.pauseEscalationPrompts)

        // 3. Review accepts empty / skipped / unsure cleanly & COM-B barrier returns actionable prep title
        val base = BecomingEngine.createPathway(
            state = AppState(
                jr = listOf(JournalEntry(id = "jr_secret", d = today, m = 3, t = "PRIVATE_DIARY_TEXT_DO_NOT_COPY"))
            ),
            domainKey = "relationships",
            domainName = "Relationships",
            icon = "heart",
            meaningFocus = "roles",
            valuesWhy = "Care",
            directionStatement = "I want to practice listening cleanly.",
            boundaryNote = "No controlling others",
            initialPractice = BecomingPractice(
                id = "pr_listen",
                title = "Full-attention check-in",
                minimumAction = "Put phone face down for 2m",
                standardAction = "10m distraction-free listening",
                woopObstacle = "Evening screen habit"
            ),
            nowMs = nowMs
        )
        val pathway = base.becomingPathways!!.first()
        val (reviewed, _) = BecomingEngine.submitReviewEntry(
            state = base,
            pathwayId = pathway.id,
            outcome = "skipped_review",
            fitRating = "unsure",
            frictionTags = listOf("Time squeezed"),
            todayStr = today,
            nowMs = nowMs + 1000L
        )
        assertEquals("skipped_review", reviewed.becomingLogs!!.first().outcome)
        assertEquals("unsure", reviewed.becomingLogs!!.first().fitRating)

        val obstacles = BecomingEngine.collectObstacleLibrary(reviewed.becomingPathways.orEmpty(), reviewed.becomingLogs.orEmpty(), reviewed.becomingPreferences)
        assertTrue("Evening screen habit" in obstacles)
        assertTrue("Time squeezed" in obstacles)

        val oppAdvice = BecomingEngine.computeBarrierAdjustment("opportunity", isRelationship = true)
        assertNotNull(oppAdvice.envPrepTaskTitle)

        // 4. Privacy: markdown export, AI Context Graph, and Manual AI Handoff NEVER copy private journal body text
        val exportedMd = BecomingEngine.exportPathwaySummaryMarkdown(pathway, reviewed.becomingLogs.orEmpty())
        assertFalse(exportedMd.contains("PRIVATE_DIARY_TEXT_DO_NOT_COPY"))

        val aiBundle = AiContextGraphBuilder.buildContextBundle(
            state = reviewed,
            scope = AiContextScope(includeBecoming = true),
            todayStr = today
        )
        assertTrue(aiBundle.promptPrefix.contains("Becoming Pathways"))
        assertFalse(aiBundle.promptPrefix.contains("PRIVATE_DIARY_TEXT_DO_NOT_COPY"))

        val manualBrief = ManualAiHandoffEngine.buildPrivacyFilteredBrief(
            state = reviewed,
            intent = ManualAiIntent.FREEFORM,
            userGoal = "Suggest a tiny practice",
            selection = ManualAiContextSelection(includeBecoming = true),
            todayIso = today
        )
        assertTrue(manualBrief.fullBriefText.contains("Becoming Pathways"))
        assertFalse(manualBrief.fullBriefText.contains("PRIVATE_DIARY_TEXT_DO_NOT_COPY"))

        // Manual AI create_becoming_practice_draft + undo works cleanly
        val replyJson = """
            ```json
            {
              "cairn_action_plan": {
                "schemaVersion": 2,
                "summary": "Add one gentle practice",
                "actions": [
                  {
                    "type": "create_becoming_practice_draft",
                    "title": "Add Calm Greeting",
                    "params": {
                      "pathwayQuery": "Relationships",
                      "title": "Calm Greeting",
                      "minimumAction": "Smile and pause 1 breath",
                      "standardAction": "2-minute present hello"
                    }
                  }
                ]
              }
            }
            ```
        """.trimIndent()
        val parsed = ManualAiHandoffEngine.parseAndValidateAiReply(replyJson, reviewed, todayIso = today, nowMs = nowMs)
        assertTrue("Expected valid Becoming practice draft plan: ${parsed.errors}", parsed.ok)
        val exec = ManualAiHandoffEngine.executeApprovedAction(
            parsed.proposals.first().id,
            reviewed,
            ManualAiHandoffSessionState(proposals = parsed.proposals),
            todayIso = today,
            nowMs = nowMs + 2000L
        )
        assertTrue(exec.ok)
        assertEquals(2, exec.nextAppState.becomingPathways!!.first().practices.size)
        val undone = ManualAiHandoffEngine.undoActionEntry(exec.nextSession.actionHistory.first().id, exec.nextAppState, exec.nextSession, nowMs + 3000L)
        assertTrue(undone.ok)
        assertEquals(1, undone.nextAppState.becomingPathways!!.first().practices.size)

        // Journal link resolution remains intact
        val resolvedLink = JournalHubEngine.resolveLinkLabel(
            JournalEntityLink("becoming", pathway.id, "Becoming"),
            reviewed
        )
        assertTrue(resolvedLink.exists)
        assertTrue(resolvedLink.resolvedLabel.contains("Relationships"))

        // 5. Validation rejects null chars & empty titles
        assertFalse(BecomingEngine.validatePathwayDraft("Health", "abc", "", "").ok)
        assertFalse(BecomingEngine.validatePathwayDraft("Health\u0000", "Valid direction", "", "").ok)
        assertFalse(BecomingEngine.validatePracticeDraft("", "2m", "10m", 10).ok)

        // 6. Evidence catalog transparency, zero brain-rewiring claims & insights summary
        val sources = BecomingEngine.buildEvidenceSourcesCatalog()
        assertTrue(sources.any { it.accessNote.contains("free to audit", ignoreCase = true) })
        assertTrue(sources.any { it.claimBoundary.contains("66-day", ignoreCase = true) })
        assertTrue(sources.none {
            it.summary.contains("rewiring", ignoreCase = true) ||
                it.claimBoundary.contains("rewiring", ignoreCase = true) ||
                it.summary.contains("rewire", ignoreCase = true)
        })
        val insights = BecomingEngine.computeInsightsSummary(reviewed, windowDays = 30, todayStr = today)
        assertEquals(1, insights.activePathwaysCount)
        assertEquals(3, insights.contextBreakdown.size)
    }
}
