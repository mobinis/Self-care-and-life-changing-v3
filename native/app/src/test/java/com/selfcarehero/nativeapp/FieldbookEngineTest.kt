package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AdaptiveReminderSettings
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BecomingPathway
import com.selfcarehero.nativeapp.domain.BecomingReviewEntry
import com.selfcarehero.nativeapp.domain.ConnectedTimeBlock
import com.selfcarehero.nativeapp.domain.CrossHubSynergyEngine
import com.selfcarehero.nativeapp.domain.FieldbookDecisionBlock
import com.selfcarehero.nativeapp.domain.FieldbookDecisionBranch
import com.selfcarehero.nativeapp.domain.FieldbookEngine
import com.selfcarehero.nativeapp.domain.FieldbookGuide
import com.selfcarehero.nativeapp.domain.FieldbookIngredient
import com.selfcarehero.nativeapp.domain.FieldbookPreferences
import com.selfcarehero.nativeapp.domain.FieldbookProjectBlock
import com.selfcarehero.nativeapp.domain.FieldbookProjectPhase
import com.selfcarehero.nativeapp.domain.FieldbookPurposeIds
import com.selfcarehero.nativeapp.domain.FieldbookRecipeBlock
import com.selfcarehero.nativeapp.domain.FieldbookRememberBlock
import com.selfcarehero.nativeapp.domain.FieldbookReminderConfig
import com.selfcarehero.nativeapp.domain.FieldbookShapeIds
import com.selfcarehero.nativeapp.domain.FieldbookSituationBlock
import com.selfcarehero.nativeapp.domain.FieldbookSortModes
import com.selfcarehero.nativeapp.domain.FieldbookStep
import com.selfcarehero.nativeapp.domain.FieldbookTroubleshootBlock
import com.selfcarehero.nativeapp.domain.FieldbookTroubleshootCause
import com.selfcarehero.nativeapp.domain.FieldbookUseLog
import com.selfcarehero.nativeapp.domain.JournalEntityLink
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.JournalHubEngine
import com.selfcarehero.nativeapp.domain.JournalHubMetadata
import com.selfcarehero.nativeapp.domain.JournalHubRecord
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.RecallAttempt
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FieldbookEngineTest {

    @Test
    fun starterCatalogAndUnsureClassifierCoverEveryKnowledgeDomain() {
        assertEquals(5, FieldbookEngine.PURPOSE_CATALOG.size)
        assertEquals(10, FieldbookEngine.SHAPE_CATALOG.size)
        assertEquals(7, FieldbookEngine.INTENT_OPTIONS.size)

        val cols = FieldbookEngine.initialCollections(1_000L)
        val starters = FieldbookEngine.initialStarterGuides("2026-12-18", 1_000L)
        assertTrue(cols.size >= 3)
        assertTrue(starters.size >= 4)
        assertTrue(starters.all { it.title.isNotBlank() && it.isSampleStarter })
        assertEquals(starters.size, starters.map { it.id }.toSet().size)
        assertTrue(starters.any { it.shape == FieldbookShapeIds.REMEMBER_CARD && it.rememberCard != null })

        assertEquals(
            FieldbookShapeIds.RECIPE,
            FieldbookEngine.recommendShapeForUnsureAnswers("act", "strict_order", "kitchen").id
        )
        assertEquals(
            FieldbookShapeIds.SITUATION_GUIDE,
            FieldbookEngine.recommendShapeForUnsureAnswers("respond", "flexible_list", "social").id
        )
        assertEquals(
            FieldbookShapeIds.TROUBLESHOOTING_GUIDE,
            FieldbookEngine.recommendShapeForUnsureAnswers("solve", "strict_order", "repair").id
        )
        assertEquals(
            FieldbookShapeIds.DECISION_GUIDE,
            FieldbookEngine.recommendShapeForUnsureAnswers("act", "if_then", "general").id
        )
        assertEquals(
            FieldbookShapeIds.REMEMBER_CARD,
            FieldbookEngine.recommendShapeForUnsureAnswers("understand", "single_card", "general").id
        )
        assertEquals(
            FieldbookShapeIds.CHECKLIST,
            FieldbookEngine.recommendShapeForUnsureAnswers("act", "flexible_list", "general").id
        )
        assertEquals(
            FieldbookShapeIds.PROJECT_GUIDE,
            FieldbookEngine.recommendShapeForUnsureAnswers("act", "strict_order", "project").id
        )
        assertEquals(
            FieldbookShapeIds.SKILL_PATH,
            FieldbookEngine.recommendShapeForUnsureAnswers("practise", "strict_order", "general").id
        )
    }

    @Test
    fun universalSearchMatchesDeepRecipeSituationTroubleshootAndSourceContent() {
        val recipeGuide = FieldbookGuide(
            id = "fb_r1",
            title = "Weeknight Lentil Dal",
            purpose = FieldbookPurposeIds.MAKE_DO,
            shape = FieldbookShapeIds.RECIPE,
            recipe = FieldbookRecipeBlock(
                ingredients = listOf(FieldbookIngredient(name = "Red lentils", amount = "1 cup", optional = false)),
                substitutions = listOf("Use cumin seeds if nigella is missing"),
                sensoryCues = listOf("Simmer until glossy and thick"),
                storageNotes = "Keeps 4 days refrigerated"
            ),
            sourceAttribution = "Grandmother notebook"
        )
        val situationGuide = FieldbookGuide(
            id = "fb_s1",
            title = "Resetting Scope Kindly",
            purpose = FieldbookPurposeIds.DECIDE,
            shape = FieldbookShapeIds.SITUATION_GUIDE,
            situation = FieldbookSituationBlock(
                sayAloudPhrases = listOf("What matters most if we ship Friday?")
            )
        )
        val fixGuide = FieldbookGuide(
            id = "fb_f1",
            title = "Sink Trap Clearing",
            purpose = FieldbookPurposeIds.FIX,
            shape = FieldbookShapeIds.TROUBLESHOOTING_GUIDE,
            troubleshoot = FieldbookTroubleshootBlock(
                stopConditions = listOf("Stop immediately if chemical cleaner was poured"),
                causes = listOf(FieldbookTroubleshootCause(symptom = "Slow gurgle", likelyCause = "Hair clog"))
            )
        )

        assertTrue(FieldbookEngine.matchesSearch(recipeGuide, "nigella"))
        assertTrue(FieldbookEngine.matchesSearch(recipeGuide, "Grandmother gloss"))
        assertFalse(FieldbookEngine.matchesSearch(recipeGuide, "nigella sourdough"))

        assertTrue(FieldbookEngine.matchesSearch(situationGuide, "ship Friday"))
        assertTrue(FieldbookEngine.matchesSearch(fixGuide, "chemical cleaner"))
    }

    @Test
    fun reusableSubGuidesAndProjectPhasesPreventCyclesAndUnfoldWithoutCopyingContent() {
        val sub = FieldbookGuide(
            id = "fb_sub",
            title = "Turn Off Power Safely",
            shape = FieldbookShapeIds.CHECKLIST,
            checklistItems = listOf("Verify outlet dead with tester", "Label breaker switch")
        )
        val mid = FieldbookGuide(
            id = "fb_mid",
            title = "Wall Outlet Check",
            shape = FieldbookShapeIds.STEP_GUIDE,
            steps = listOf(
                FieldbookStep(id = "s1", title = "Shut power", subGuideId = "fb_sub"),
                FieldbookStep(id = "s2", title = "Inspect faceplate")
            )
        )
        val root = FieldbookGuide(
            id = "fb_root",
            title = "Desk Lighting Setup",
            shape = FieldbookShapeIds.PROJECT_GUIDE,
            projectGuide = FieldbookProjectBlock(
                outcome = "Safe desk lamp circuit",
                phases = listOf(
                    FieldbookProjectPhase(
                        id = "ph1",
                        title = "Prep electrical safety",
                        linkedGuideIds = listOf("fb_mid")
                    )
                )
            )
        )
        val guides = listOf(sub, mid, root)

        // Direct self-link and ancestor cycle via step or project phase are blocked
        assertFalse(FieldbookEngine.canLinkChildGuide(guides, "fb_sub", "fb_sub"))
        assertFalse(FieldbookEngine.canLinkChildGuide(guides, "fb_sub", "fb_root"))
        assertFalse(FieldbookEngine.canLinkChildGuide(guides, "fb_mid", "fb_root"))

        // Parent still stores only reference ID, not duplicated checklist text
        assertTrue(mid.steps.first().detail.isEmpty())

        // Step sequence expands project phases + sub-guide steps live by reference
        val sequence = FieldbookEngine.buildStepSequence(guides, root)
        assertTrue(sequence.size >= 4)
        assertTrue(sequence.any { it.isFromSubGuide && it.ownerGuideId == "fb_sub" && it.step.title.contains("tester") })
        assertEquals(sequence.size, sequence.first().totalSteps)
    }

    @Test
    fun homeProjectionMultiFacetFiltersSortingAndRevisionsWorkCleanly() {
        val guides = listOf(
            FieldbookGuide(
                id = "g1",
                title = "Beta Card",
                shape = FieldbookShapeIds.REMEMBER_CARD,
                collectionId = "c1",
                tags = listOf("kitchen"),
                contextTags = listOf("Places"),
                pinned = false,
                lastUsedAtMs = 500L,
                createdAtMs = 200L,
                rememberCard = FieldbookRememberBlock(whatToRemember = "Ratio 1:2")
            ),
            FieldbookGuide(
                id = "g2",
                title = "Alpha Active",
                shape = FieldbookShapeIds.CHECKLIST,
                collectionId = null,
                tags = listOf("travel"),
                contextTags = listOf("Places"),
                inProgressStepMode = true,
                updatedAtMs = 900L,
                createdAtMs = 300L
            ),
            FieldbookGuide(id = "g3", title = "Archived Old", collectionId = "c1", archived = true)
        )
        val cols = FieldbookEngine.initialCollections(1L).take(1).map { it.copy(id = "c1", name = "Work") }
        val proj = FieldbookEngine.buildHomeProjection(
            guides = guides,
            collections = cols,
            preferences = FieldbookPreferences(recentGuideIds = listOf("g1")),
            query = "",
            purposeFilter = FieldbookPurposeIds.ALL,
            collectionFilter = "unsorted",
            includeArchived = false
        )
        assertEquals(2, proj.totalActiveCount)
        assertEquals(1, proj.unsortedCount)
        assertEquals(listOf("g2"), proj.filteredGuides.map { it.id })
        assertEquals("g2", proj.pickupGuides.first().id)

        val sortedByTitle = FieldbookEngine.buildHomeProjection(
            guides = guides,
            collections = cols,
            preferences = FieldbookPreferences(),
            query = "",
            contextFilter = "Places",
            sortBy = FieldbookSortModes.TITLE
        )
        assertEquals(listOf("g2", "g1"), sortedByTitle.filteredGuides.map { it.id })

        val shapeFiltered = FieldbookEngine.buildHomeProjection(
            guides = guides,
            collections = cols,
            preferences = FieldbookPreferences(),
            query = "",
            shapeFilter = FieldbookShapeIds.REMEMBER_CARD,
            tagFilter = "kitchen"
        )
        assertEquals(listOf("g1"), shapeFiltered.filteredGuides.map { it.id })

        val g1WithRev = guides.first().copy(
            title = "Edited Title",
            rememberCard = FieldbookRememberBlock(whatToRemember = "Changed"),
            revisions = FieldbookEngine.recordRevision(guides.first(), "Before edit", 2_000L)
        )
        val restored = FieldbookEngine.restoreRevision(g1WithRev, g1WithRev.revisions.first().id, 3_000L)
        assertNotNull(restored)
        assertEquals("Beta Card", restored!!.title)
        assertEquals("Ratio 1:2", restored.rememberCard?.whatToRemember)
    }

    @Test
    fun reminderSchedulesGradeRememberCardScalingExportAndDigestWorkAccurately() {
        val dueInterval = FieldbookGuide(
            id = "fb_due",
            title = "Hydration Ratio",
            shape = FieldbookShapeIds.REMEMBER_CARD,
            rememberCard = FieldbookRememberBlock(whatToRemember = "65% water to flour"),
            reminder = FieldbookReminderConfig(
                mode = "interval_days",
                intervalDays = 7,
                nextDueDate = "2026-12-18",
                times = listOf("09:00"),
                quietHoursAware = true,
                reviewBehavior = "calm_refresh"
            )
        )
        val disabled = FieldbookGuide(
            id = "fb_none",
            title = "Sourdough Notes",
            reminder = FieldbookReminderConfig(mode = "none")
        )
        val oneOff = FieldbookGuide(
            id = "fb_oneoff",
            title = "Check Passport Renewal",
            shape = FieldbookShapeIds.REFERENCE_GUIDE,
            reminder = FieldbookReminderConfig(
                mode = "one_off_date",
                oneOffDate = "2026-12-18",
                reviewBehavior = "check_source"
            )
        )

        val state = AppState(
            fieldbookGuides = listOf(dueInterval, disabled, oneOff),
            adaptiveReminderSettings = AdaptiveReminderSettings(
                quietHoursStart = "23:00",
                quietHoursEnd = "07:00"
            )
        )

        // During midday (10:00 = 600 min), due guides surface gently
        val daytime = FieldbookEngine.evaluateFieldbookAdaptiveReminders(
            state = state,
            todayStr = "2026-12-18",
            nowMinutes = 600,
            nowEpochMs = 10_000L
        )
        assertEquals(2, daytime.size)
        assertTrue(daytime.all { it.actionType == "open_fieldbook" && it.urgency == "gentle" })

        // During quiet hours (23:30 = 1410 min), quiet-hours-aware cues stay silent
        val quiet = FieldbookEngine.evaluateFieldbookAdaptiveReminders(
            state = state,
            todayStr = "2026-12-18",
            nowMinutes = 1410,
            nowEpochMs = 10_000L
        )
        assertTrue(quiet.isEmpty())

        assertEquals("2026-12-25", FieldbookEngine.computeNextDueDate(dueInterval.reminder, "2026-12-18"))

        // Remember card SM-2 style grading
        val gradedGood = FieldbookEngine.gradeRememberCard(dueInterval, "good", "2026-12-18", 20_000L)
        assertEquals(1, gradedGood.useCount)
        assertEquals(1, gradedGood.rememberCard?.reviewCount)
        assertTrue((gradedGood.rememberCard?.reviewIntervalDays ?: 0) >= 7)

        val gradedAgain = FieldbookEngine.gradeRememberCard(gradedGood, "again", "2026-12-19", 30_000L)
        assertEquals(1, gradedAgain.rememberCard?.reviewIntervalDays)

        // Ingredient fraction scaling
        assertEquals("1", FieldbookEngine.computeIngredientScaledAmount("1/2", 2.0))
        assertEquals("0.75", FieldbookEngine.computeIngredientScaledAmount("1.5", 0.5))
        assertEquals("3", FieldbookEngine.computeIngredientScaledAmount("1 1/2", 2.0))

        // Situation markdown export keeps privatePrepNotes private by default
        val sit = FieldbookGuide(
            id = "fb_sit",
            title = "Hard Check-in",
            shape = FieldbookShapeIds.SITUATION_GUIDE,
            situation = FieldbookSituationBlock(
                sayAloudPhrases = listOf("Let's pause for a moment."),
                privatePrepNotes = "SECRET_PRIVATE_PREP_NOTE"
            )
        )
        val publicExport = FieldbookEngine.formatGuideMarkdownExport(sit, listOf(sit), includePrivatePrep = false)
        assertFalse(publicExport.contains("SECRET_PRIVATE_PREP_NOTE"))
        assertTrue(publicExport.contains("Let's pause for a moment."))
        val privateExport = FieldbookEngine.formatGuideMarkdownExport(sit, listOf(sit), includePrivatePrep = true)
        assertTrue(privateExport.contains("SECRET_PRIVATE_PREP_NOTE"))

        // Learning digest grounds counts across Fieldbook logs, Becoming logs, Learned, and Recall
        val digestState = state.copy(
            nodes = listOf(NodeItem(id = "sk1", p = "0", n = "Baking")),
            fieldbookGuides = listOf(dueInterval.copy(linkedSkillIds = listOf("sk1"), linkedBecomingPathwayIds = listOf("bp1"))),
            fieldbookUseLogs = listOf(
                FieldbookUseLog(
                    id = "log_d1",
                    guideId = "fb_due",
                    guideTitleSnapshot = "Hydration Ratio",
                    dateStr = "2026-12-18",
                    outcome = "worked_for_me",
                    whatWorked = "Crumb was airy"
                )
            ),
            becomingPathways = listOf(BecomingPathway(id = "bp1", domainName = "Bread Craft")),
            becomingLogs = listOf(BecomingReviewEntry(id = "bl1", pathwayId = "bp1", dateStr = "2026-12-18", outcome = "done")),
            learnedItems = listOf(LearnedItem(id = "li1", title = "Autolyse", lastReviewedDate = "2026-12-17")),
            recallAttempts = listOf(RecallAttempt(id = "ra1", createdAt = "2026-12-18T10:00:00Z"))
        )
        val digest = FieldbookEngine.buildLearningDigest(digestState, daysWindow = 7, todayStr = "2026-12-18")
        assertEquals(1, digest.guidesUsedCount)
        assertEquals(1, digest.sessionsLogged)
        assertEquals(listOf("Baking"), digest.skillsPractisedNames)
        assertEquals(listOf("Bread Craft"), digest.pathwaysPractisedNames)
        assertEquals(1, digest.learnedReviewsCount)
        assertEquals(1, digest.recallAttemptsCount)
        assertTrue(digest.highlightedTakeaways.first().contains("Crumb was airy"))
    }

    @Test
    fun timeBlockBackCascadeAndEvidenceLogsLinkCleanlyAcrossCairn() {
        val guide = FieldbookGuide(
            id = "fb_skillet",
            title = "Cast-Iron Pan Seasoning",
            linkedSkillIds = listOf("sk_cooking"),
            linkedBecomingPathwayIds = listOf("bp_craft"),
            reminder = FieldbookReminderConfig(mode = "interval_days", intervalDays = 14, nextDueDate = "2026-12-18")
        )
        val block = TimeBlockTask(
            id = "tb_fb_1",
            title = "Practice Cast-Iron Pan Seasoning",
            date = "2026-12-18",
            estimatedDurationMinutes = 25,
            actualDurationMinutes = 22,
            completed = true,
            linkedEntityType = "fieldbook",
            linkedEntityId = "fb_skillet"
        )
        val baseState = AppState(
            nodes = listOf(NodeItem(id = "sk_cooking", p = "0", n = "Cooking")),
            becomingPathways = listOf(BecomingPathway(id = "bp_craft", domainName = "Home Craft")),
            fieldbookGuides = listOf(guide),
            timeBlocks = listOf(block)
        )

        val cascade = CrossHubSynergyEngine.applyTimeBlockCompletedBackCascade(
            state = baseState,
            block = block,
            todayStr = "2026-12-18",
            nowMs = 50_000L
        )
        val updatedGuide = cascade.nextState.fieldbookGuides.orEmpty().first()
        assertEquals(1, updatedGuide.useCount)
        assertEquals("2027-01-01", updatedGuide.reminder.nextDueDate)
        assertEquals(1, cascade.nextState.fieldbookUseLogs.orEmpty().size)

        val stateWithWorked = cascade.nextState.copy(
            fieldbookUseLogs = cascade.nextState.fieldbookUseLogs.orEmpty() + FieldbookUseLog(
                id = "log2",
                guideId = "fb_skillet",
                guideTitleSnapshot = guide.title,
                dateStr = "2026-12-19",
                timestampMs = 90_000L,
                outcome = "worked_for_me",
                whatWorked = "Smoked clean at 450F"
            )
        )
        val skillSummary = FieldbookEngine.summarizeEvidenceForSkill(stateWithWorked, "sk_cooking")
        val pathwaySummary = FieldbookEngine.summarizeEvidenceForPathway(stateWithWorked, "bp_craft")
        assertEquals(2, skillSummary.totalUses)
        assertEquals(1, skillSummary.workedCount)
        assertEquals("Smoked clean at 450F", pathwaySummary.recentTakeaway)
        assertEquals(listOf("fb_skillet"), FieldbookEngine.findGuidesForSkill(stateWithWorked, "sk_cooking").map { it.id })
        assertEquals(listOf("fb_skillet"), FieldbookEngine.findGuidesForPathway(stateWithWorked, "bp_craft").map { it.id })
    }

    @Test
    fun deleteCascadeReferentialIntegrityJournalResolutionAndJsonRoundTripAreClean() {
        val child = FieldbookGuide(id = "fb_child", title = "Step Block", reminder = FieldbookReminderConfig(mode = "interval_days", intervalDays = 7))
        val parent = FieldbookGuide(
            id = "fb_parent",
            title = "Parent Guide",
            linkedGuideIds = listOf("fb_child", "missing_guide"),
            steps = listOf(FieldbookStep(id = "s1", title = "Do child", subGuideId = "fb_child")),
            decision = FieldbookDecisionBlock(
                question = "Which path?",
                branches = listOf(
                    FieldbookDecisionBranch(id = "b1", conditionLabel = "Missing", subGuideId = "missing_sub"),
                    FieldbookDecisionBranch(id = "b2", conditionLabel = "Child", subGuideId = "fb_child")
                )
            ),
            troubleshoot = FieldbookTroubleshootBlock(
                causes = listOf(
                    FieldbookTroubleshootCause(id = "c1", symptom = "Stuck", subGuideId = "missing_sub"),
                    FieldbookTroubleshootCause(id = "c2", symptom = "Needs child", subGuideId = "fb_child")
                )
            ),
            linkedSkillIds = listOf("missing_skill")
        )
        val state = AppState(
            fieldbookGuides = listOf(child, parent),
            fieldbookCollections = FieldbookEngine.initialCollections(1L),
            fieldbookUseLogs = listOf(FieldbookUseLog(id = "l1", guideId = "fb_child")),
            timeBlocks = listOf(TimeBlockTask(id = "tb1", title = "Step Block", linkedEntityType = "fieldbook", linkedEntityId = "fb_child")),
            connectedTimeBlocks = listOf(
                ConnectedTimeBlock(id = "tb1", title = "Step Block", linkedEntityType = "fieldbook", linkedEntityId = "fb_child"),
                ConnectedTimeBlock(id = "cb2", title = "Evening Practice", linkedEntityType = "fieldbook", linkedEntityId = "fb_child")
            )
        )
        val journalRec = JournalHubRecord(
            entry = JournalEntry(id = "j1", d = "2026-12-18", t = "Checked step block"),
            metadata = JournalHubMetadata(
                entryId = "j1",
                links = listOf(JournalEntityLink("fieldbook", "fb_child", "Old snapshot"))
            )
        )

        val resolved = JournalHubEngine.resolveLinkLabel(JournalEntityLink("fieldbook", "fb_child", "Old"), state)
        assertTrue(resolved.exists)
        assertEquals("Step Block", resolved.resolvedLabel)

        val impact = FieldbookEngine.analyzeDeleteImpact(state, "fb_child", listOf(journalRec))
        assertEquals(listOf("Parent Guide"), impact.referencedByGuideTitles)
        assertEquals(2, impact.linkedTimeBlockCount)
        assertTrue(impact.hasActiveReminder)
        assertEquals(1, impact.useLogCount)
        assertEquals(1, impact.linkedJournalCount)

        val afterDelete = FieldbookEngine.deleteGuideAndCascade(state, "fb_child")
        assertEquals(listOf("fb_parent"), afterDelete.fieldbookGuides.orEmpty().map { it.id })
        assertTrue(afterDelete.fieldbookGuides!!.first().linkedGuideIds.none { it == "fb_child" })
        assertNull(afterDelete.fieldbookGuides!!.first().steps.first().subGuideId)
        assertNull(afterDelete.fieldbookGuides!!.first().decision!!.branches[1].subGuideId)
        assertNull(afterDelete.fieldbookGuides!!.first().troubleshoot!!.causes[1].subGuideId)
        assertEquals("standalone", afterDelete.timeBlocks!!.first().linkedEntityType)
        assertNull(afterDelete.timeBlocks!!.first().linkedEntityId)
        assertTrue(afterDelete.connectedTimeBlocks!!.all { it.linkedEntityType == "standalone" && it.linkedEntityId == null })
        assertTrue(afterDelete.fieldbookUseLogs.orEmpty().isEmpty())

        val repaired = FieldbookEngine.repairReferentialIntegrity(afterDelete)
        assertTrue(repaired.fieldbookGuides!!.first().linkedGuideIds.isEmpty())
        assertTrue(repaired.fieldbookGuides!!.first().linkedSkillIds.isEmpty())
        assertNull(repaired.fieldbookGuides!!.first().decision!!.branches[0].subGuideId)
        assertNull(repaired.fieldbookGuides!!.first().troubleshoot!!.causes[0].subGuideId)

        val encoded = SanctuaryJson.encodeToString(repaired)
        val decoded = SanctuaryJson.decodeFromString(AppState.serializer(), encoded)
        assertEquals(repaired.fieldbookGuides, decoded.fieldbookGuides)
        assertEquals(repaired.fieldbookCollections, decoded.fieldbookCollections)
    }
}
