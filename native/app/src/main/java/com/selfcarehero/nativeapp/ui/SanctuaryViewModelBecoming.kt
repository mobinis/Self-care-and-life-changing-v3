package com.selfcarehero.nativeapp.ui

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.selfcarehero.nativeapp.domain.AlertItem
import com.selfcarehero.nativeapp.domain.BecomingEngine
import com.selfcarehero.nativeapp.domain.BecomingPractice
import com.selfcarehero.nativeapp.domain.BecomingPreferences
import com.selfcarehero.nativeapp.domain.BecomingRehearsalScript
import com.selfcarehero.nativeapp.domain.CircadianConfig
import com.selfcarehero.nativeapp.domain.ConnectedTask
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.EcosystemCascadeAndUndoEngine
import com.selfcarehero.nativeapp.domain.FutureChecklistItem
import com.selfcarehero.nativeapp.domain.FutureHorizonPlan
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.TransformationDomain

fun SanctuaryViewModel.createBecomingPathway(
    domainKey: String,
    domainName: String,
    icon: String,
    meaningFocus: String,
    valuesWhy: String,
    directionStatement: String,
    boundaryNote: String,
    futureSelfNote: String = "",
    initialPractice: BecomingPractice? = null
) {
    val validation = BecomingEngine.validatePathwayDraft(
        domainName = domainName,
        directionStatement = directionStatement,
        valuesWhy = valuesWhy,
        boundaryNote = boundaryNote
    )
    if (!validation.ok) {
        showToast(validation.error ?: "Check pathway fields")
        return
    }
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    updateState(toast = "Created Becoming pathway for ${domainName.trim()}") { s ->
        BecomingEngine.createPathway(
            state = s,
            domainKey = domainKey,
            domainName = domainName,
            icon = icon,
            meaningFocus = meaningFocus,
            valuesWhy = valuesWhy,
            directionStatement = directionStatement,
            boundaryNote = boundaryNote,
            futureSelfNote = futureSelfNote,
            initialPractice = initialPractice,
            todayStr = today,
            nowMs = now
        )
    }
}

fun SanctuaryViewModel.updateBecomingPathway(
    pathwayId: String,
    domainKey: String,
    domainName: String,
    icon: String,
    meaningFocus: String,
    valuesWhy: String,
    directionStatement: String,
    boundaryNote: String,
    futureSelfNote: String,
    revisionNote: String = "Updated direction"
) {
    val validation = BecomingEngine.validatePathwayDraft(
        domainName = domainName,
        directionStatement = directionStatement,
        valuesWhy = valuesWhy,
        boundaryNote = boundaryNote
    )
    if (!validation.ok) {
        showToast(validation.error ?: "Check pathway fields")
        return
    }
    val now = System.currentTimeMillis()
    updateState(toast = "Saved pathway revision") { s ->
        BecomingEngine.updatePathway(
            state = s,
            pathwayId = pathwayId,
            domainKey = domainKey,
            domainName = domainName,
            icon = icon,
            meaningFocus = meaningFocus,
            valuesWhy = valuesWhy,
            directionStatement = directionStatement,
            boundaryNote = boundaryNote,
            futureSelfNote = futureSelfNote,
            revisionNote = revisionNote,
            nowMs = now
        )
    }
}

fun SanctuaryViewModel.saveBecomingExtendedDetails(
    pathwayId: String,
    roleContexts: List<String>? = null,
    contextCues: List<String>? = null,
    strengthsNote: String? = null,
    personalExamples: String? = null,
    notThisDistinction: String? = null,
    identityTensionNote: String? = null,
    socialSupportNote: String? = null,
    futureSelfSnapshot: String? = null,
    futureSelfLetter: String? = null,
    futureSelfLetterReviewDate: String? = null,
    relationshipValues: List<String>? = null,
    rehearsalDraft: String? = null,
    userOutcomeLabel: String? = null,
    userOutcomeTargetPerWeek: Int? = null,
    reviewCadenceDays: Int? = null,
    experimentHypothesis: String? = null,
    experimentObservation: String? = null
) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    updateState(toast = "Saved pathway details") { s ->
        BecomingEngine.updatePathwayDetails(
            state = s,
            pathwayId = pathwayId,
            nowMs = now,
            transform = { p ->
                val cadence = reviewCadenceDays?.coerceIn(3, 60) ?: p.reviewCadenceDays
                val expStart = if (experimentHypothesis != null && experimentHypothesis.isNotBlank() && p.experimentStartDate.isNullOrBlank()) {
                    today
                } else p.experimentStartDate
                p.copy(
                    roleContexts = roleContexts ?: p.roleContexts,
                    contextCues = contextCues ?: p.contextCues,
                    strengthsNote = strengthsNote?.trim() ?: p.strengthsNote,
                    personalExamples = personalExamples?.trim() ?: p.personalExamples,
                    notThisDistinction = notThisDistinction?.trim() ?: p.notThisDistinction,
                    identityTensionNote = identityTensionNote?.trim() ?: p.identityTensionNote,
                    socialSupportNote = socialSupportNote?.trim() ?: p.socialSupportNote,
                    futureSelfSnapshot = futureSelfSnapshot?.trim() ?: p.futureSelfSnapshot,
                    futureSelfLetter = futureSelfLetter?.trim() ?: p.futureSelfLetter,
                    futureSelfLetterReviewDate = futureSelfLetterReviewDate ?: p.futureSelfLetterReviewDate,
                    relationshipValues = relationshipValues ?: p.relationshipValues,
                    rehearsalDraft = rehearsalDraft?.trim() ?: p.rehearsalDraft,
                    userOutcomeLabel = userOutcomeLabel?.trim() ?: p.userOutcomeLabel,
                    userOutcomeTargetPerWeek = userOutcomeTargetPerWeek?.coerceIn(1, 7) ?: p.userOutcomeTargetPerWeek,
                    reviewCadenceDays = cadence,
                    nextReviewDate = if (reviewCadenceDays != null) DateTimeUtils.addDays(today, cadence) else p.nextReviewDate,
                    experimentHypothesis = experimentHypothesis?.trim() ?: p.experimentHypothesis,
                    experimentStartDate = expStart,
                    experimentObservation = experimentObservation?.trim() ?: p.experimentObservation
                )
            }
        )
    }
}

fun SanctuaryViewModel.addBecomingTurningPoint(
    pathwayId: String,
    title: String,
    note: String,
    kind: String = "learning"
) {
    if (title.isBlank()) {
        showToast("Give this turning point a short title")
        return
    }
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    updateState(toast = "Added turning point to pathway story") { s ->
        BecomingEngine.addTurningPoint(
            state = s,
            pathwayId = pathwayId,
            title = title,
            note = note,
            kind = kind,
            dateStr = today,
            nowMs = now
        )
    }
}

fun SanctuaryViewModel.deleteBecomingTurningPoint(pathwayId: String, turningPointId: String) {
    val now = System.currentTimeMillis()
    updateState(toast = "Removed turning point") { s ->
        BecomingEngine.deleteTurningPoint(s, pathwayId, turningPointId, nowMs = now)
    }
}

fun SanctuaryViewModel.compassionateResetBecomingPathway(pathwayId: String) {
    val now = System.currentTimeMillis()
    updateState(toast = "Fresh start begun — past evidence kept safely") { s ->
        BecomingEngine.compassionateResetPathway(s, pathwayId, nowMs = now)
    }
}

fun SanctuaryViewModel.closeBecomingPathwayNotWorking(pathwayId: String, reasonNote: String) {
    val now = System.currentTimeMillis()
    updateState(toast = "Archived with notes — no wasted effort") { s ->
        BecomingEngine.setPathwayStatus(
            state = s,
            pathwayId = pathwayId,
            status = "archived",
            nowMs = now,
            stopReasonNote = reasonNote.ifBlank { "Closed consciously because fit felt off" }
        )
    }
}

fun SanctuaryViewModel.setBecomingPathwayStatus(pathwayId: String, status: String) {
    val now = System.currentTimeMillis()
    val toastLabel = when (status.lowercase()) {
        "paused" -> "Pathway paused — history kept safely"
        "archived" -> "Pathway archived — history preserved"
        else -> "Pathway resumed"
    }
    updateState(toast = toastLabel) { s ->
        BecomingEngine.setPathwayStatus(s, pathwayId, status, nowMs = now)
    }
}

fun SanctuaryViewModel.deleteBecomingPathway(pathwayId: String) {
    val now = System.currentTimeMillis()
    if (selectedBecomingPathwayId.value == pathwayId) {
        selectBecomingPathway(null)
    }
    updateState(rescheduleAlarms = true, toast = "Removed Becoming pathway") { s ->
        BecomingEngine.deletePathwayAndCleanLinks(s, pathwayId, nowMs = now)
    }
}

fun SanctuaryViewModel.pinBecomingPathwayOnToday(pathwayId: String) {
    val now = System.currentTimeMillis()
    updateState(toast = "Selected for Today's Becoming card") { s ->
        val nextPathways = s.becomingPathways.orEmpty().map { p ->
            if (p.id == pathwayId) p.copy(pinnedOnToday = true, updatedAtMs = now)
            else if (p.pinnedOnToday) p.copy(pinnedOnToday = false)
            else p
        }
        val nextPrefs = (s.becomingPreferences ?: BecomingPreferences()).copy(
            preferredTodayPathwayId = pathwayId,
            preferredTodayPracticeId = null,
            hideTodaySurface = false,
            todaySnoozedDate = null
        )
        s.copy(
            becomingPathways = nextPathways,
            becomingPreferences = nextPrefs
        )
    }
}

fun SanctuaryViewModel.selectTodayBecomingPractice(pathwayId: String, practiceId: String) {
    updateState(toast = "Switched Today's Becoming suggestion") { s ->
        val cur = s.becomingPreferences ?: BecomingPreferences()
        s.copy(
            becomingPreferences = cur.copy(
                preferredTodayPathwayId = pathwayId,
                preferredTodayPracticeId = practiceId,
                hideTodaySurface = false,
                todaySnoozedDate = null
            )
        )
    }
}

fun SanctuaryViewModel.swapTodayBecomingPractice() {
    updateState(toast = "Swapped to another active practice") { s ->
        val nextPrefs = BecomingEngine.cycleTodayCandidatePreference(s)
        s.copy(becomingPreferences = nextPrefs)
    }
}

fun SanctuaryViewModel.toggleAllBecomingPromptsPaused(paused: Boolean) {
    updateState(
        toast = if (paused) "All Becoming prompts paused cleanly" else "Becoming prompts resumed"
    ) { s ->
        val cur = s.becomingPreferences ?: BecomingPreferences()
        s.copy(becomingPreferences = cur.copy(allPromptsPaused = paused))
    }
}

fun SanctuaryViewModel.setBecomingMeaningChooser(meaningKey: String) {
    updateState(toast = "Saved identity framing preference") { s ->
        val cur = s.becomingPreferences ?: BecomingPreferences()
        s.copy(becomingPreferences = cur.copy(meaningChooserSelection = meaningKey))
    }
}

fun SanctuaryViewModel.dismissPostUrgeBecomingPrompt() {
    val today = DateTimeUtils.todayStr()
    updateState { s ->
        val cur = s.becomingPreferences ?: BecomingPreferences()
        s.copy(becomingPreferences = cur.copy(lastPostUrgePromptDismissedDate = today))
    }
}

fun SanctuaryViewModel.upsertBecomingPractice(pathwayId: String, practice: BecomingPractice) {
    val validation = BecomingEngine.validatePracticeDraft(
        title = practice.title,
        minimumAction = practice.minimumAction,
        standardAction = practice.standardAction,
        durationMinutes = practice.durationMinutes
    )
    if (!validation.ok) {
        showToast(validation.error ?: "Check practice details")
        return
    }
    val now = System.currentTimeMillis()
    updateState(toast = "Saved practice '${practice.title.trim()}'") { s ->
        BecomingEngine.upsertPractice(s, pathwayId, practice, nowMs = now)
    }
}

fun SanctuaryViewModel.deleteBecomingPractice(pathwayId: String, practiceId: String) {
    val now = System.currentTimeMillis()
    updateState(toast = "Removed practice") { s ->
        BecomingEngine.deletePractice(s, pathwayId, practiceId, nowMs = now)
    }
}

fun SanctuaryViewModel.toggleBecomingEntityLink(pathwayId: String, linkType: String, entityId: String) {
    val now = System.currentTimeMillis()
    updateState(toast = "Updated pathway connection") { s ->
        BecomingEngine.toggleEntityLink(s, pathwayId, linkType, entityId, nowMs = now)
    }
}

fun SanctuaryViewModel.convertTransformationDomainToBecoming(domain: TransformationDomain): String? {
    val existing = appState.value.becomingPathways.orEmpty().firstOrNull { p ->
        p.domainKey.equals(domain.key, ignoreCase = true) ||
            p.domainName.equals(domain.name, ignoreCase = true)
    }
    if (existing != null) {
        openBecomingPathway(existing.id)
        return existing.id
    }
    val now = System.currentTimeMillis()
    val today = DateTimeUtils.todayStr()
    val dirStatement = when {
        domain.vision.isNotBlank() -> domain.vision.trim()
        domain.desiredOutcome.isNotBlank() -> "I want to practice becoming steadier in ${domain.name}: ${domain.desiredOutcome.trim()}"
        else -> "I want to practice being someone who takes calm, repeatable steps in ${domain.name}."
    }
    val starterPractice = if (domain.desiredOutcome.isNotBlank() || domain.baseline.ifThenCue != null) {
        BecomingPractice(
            id = BecomingEngine.generateId("bpr_dom", now),
            title = "${domain.name} small practice",
            minimumAction = "2-minute check-in on ${domain.name}",
            standardAction = domain.desiredOutcome.ifBlank { "10-minute intentional step toward ${domain.name}" },
            cueText = domain.baseline.ifThenCue.orEmpty(),
            woopObstacle = domain.baseline.woopObstacle.orEmpty(),
            durationMinutes = 10,
            updatedAtMs = now
        )
    } else null

    val targetPathwayId = BecomingEngine.generateId("bec_dom", now)
    updateState(toast = "Started Becoming pathway from ${domain.name}") { s ->
        BecomingEngine.createPathway(
            state = s,
            domainKey = domain.key.ifBlank { domain.id },
            domainName = domain.name,
            icon = domain.icon,
            meaningFocus = if (BecomingEngine.isRelationshipDomainKey(domain.key, domain.name)) "relationships" else "habits",
            valuesWhy = domain.whyItMatters,
            directionStatement = dirStatement,
            boundaryNote = "No all-or-nothing expectations.",
            initialPractice = starterPractice,
            todayStr = today,
            nowMs = now,
            pathwayId = targetPathwayId
        )
    }
    selectBecomingPathway(targetPathwayId)
    selectGrowthHub(GrowthHub.STUDIO)
    return targetPathwayId
}

fun SanctuaryViewModel.linkLearningResourceToBecoming(
    pathwayId: String,
    resourceType: String, // "course" | "book" | "video" | "learned"
    resourceId: String,
    resourceTitle: String,
    suggestedPracticeTitle: String = ""
) {
    val now = System.currentTimeMillis()
    updateState(toast = "Linked '$resourceTitle' to Becoming pathway") { s ->
        val linkedState = s.becomingPathways.orEmpty().firstOrNull { it.id == pathwayId }?.let { pathway ->
            val alreadyLinked = when (resourceType.lowercase()) {
                "course" -> resourceId in pathway.linkedCourseIds
                "book" -> resourceId in pathway.linkedBookIds
                "video" -> resourceId in pathway.linkedVideoIds
                else -> resourceId in pathway.linkedLearnedIds
            }
            val toggled = if (alreadyLinked) s else BecomingEngine.toggleEntityLink(s, pathwayId, resourceType, resourceId, now)
            if (suggestedPracticeTitle.isNotBlank()) {
                val practice = BecomingPractice(
                    id = BecomingEngine.generateId("bpr_res", now),
                    title = suggestedPracticeTitle.trim().take(80),
                    minimumAction = "Spend 2 minutes applying 1 idea from '$resourceTitle'",
                    standardAction = "Practice 10 minutes using insights from '$resourceTitle'",
                    cueText = "Right after reviewing '$resourceTitle'",
                    durationMinutes = 10,
                    linkedResourceType = resourceType.lowercase(),
                    linkedResourceId = resourceId,
                    linkedResourceTitle = resourceTitle,
                    updatedAtMs = now
                )
                BecomingEngine.upsertPractice(toggled, pathwayId, practice, nowMs = now)
            } else {
                toggled
            }
        } ?: s
        linkedState
    }
}

fun SanctuaryViewModel.promoteBecomingWoopToFutureHorizon(
    pathwayId: String,
    practice: BecomingPractice
) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    val pathway = appState.value.becomingPathways.orEmpty().firstOrNull { it.id == pathwayId } ?: return
    val plan = FutureHorizonPlan(
        id = BecomingEngine.generateId("fhp_bec", now),
        title = "${pathway.domainName}: ${practice.title}",
        description = pathway.directionStatement,
        category = if (pathway.isRelationshipDomain) "relationship" else "growth",
        startDate = DateTimeUtils.addDays(today, 3),
        status = "planned",
        checklistItems = listOfNotNull(
            practice.minimumAction.takeIf { it.isNotBlank() }?.let {
                FutureChecklistItem(id = "fchk_${now}_1", text = "Minimum start: $it")
            },
            practice.standardAction.takeIf { it.isNotBlank() }?.let {
                FutureChecklistItem(id = "fchk_${now}_2", text = "Standard session: $it")
            },
            practice.planBAction.takeIf { it.isNotBlank() }?.let {
                FutureChecklistItem(id = "fchk_${now}_3", text = "Plan B backup: $it")
            }
        ),
        notes = "Linked from Becoming pathway (${pathway.domainName})",
        woopOutcome = practice.woopOutcome.ifBlank { pathway.valuesWhy }.takeIf { it.isNotBlank() },
        woopObstacle = practice.woopObstacle.takeIf { it.isNotBlank() },
        woopPlan = practice.woopPlan.ifBlank { practice.cueText }.takeIf { it.isNotBlank() },
        createdAt = now,
        updatedAt = now
    )
    addFutureHorizonPlan(plan)
}

fun SanctuaryViewModel.createBecomingEnvPrepTask(
    pathwayId: String,
    taskTitle: String
) {
    if (taskTitle.isBlank()) return
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    updateState(toast = "Added setup task & linked to pathway") { s ->
        val taskId = BecomingEngine.generateId("ct_bec", now)
        val task = ConnectedTask(
            id = taskId,
            title = taskTitle.trim().take(120),
            description = "Environment/cue preparation for Becoming practice",
            pillar = "build",
            priority = "medium",
            status = "todo",
            estimatedDurationMinutes = 5,
            scheduledDate = today,
            isBacklog = false,
            createdAt = now,
            updatedAt = now
        )
        val nextPathways = s.becomingPathways.orEmpty().map { p ->
            if (p.id == pathwayId) {
                p.copy(linkedTaskIds = (listOf(taskId) + p.linkedTaskIds).distinct(), updatedAtMs = now)
            } else p
        }
        s.copy(
            connectedTasks = listOf(task) + s.connectedTasks.orEmpty(),
            becomingPathways = nextPathways
        )
    }
}

fun SanctuaryViewModel.recordBecomingPracticeAction(
    pathwayId: String,
    practiceId: String?,
    actionType: String, // "done" | "adapted" | "not_today"
    sizeUsed: String = if (actionType == "adapted") "minimum" else "standard",
    frictionTags: List<String> = emptyList(),
    note: String = "",
    contextLabel: String = "",
    entryKind: String = "practice_log"
) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    if (actionType.lowercase() == "not_today") {
        updateState(toast = "Not today — rested without penalty") { s ->
            BecomingEngine.applyPracticeAction(
                state = s,
                pathwayId = pathwayId,
                practiceId = practiceId,
                actionType = "not_today",
                sizeUsed = sizeUsed,
                frictionTags = frictionTags,
                note = note,
                contextLabel = contextLabel,
                entryKind = entryKind,
                todayStr = today,
                nowMs = now
            )?.nextState ?: s
        }
        return
    }

    viewModelScope.launch(Dispatchers.IO) {
        var alreadyPracticedToast: String? = null
        var pendingCascade: EcosystemCascadeAndUndoEngine.CascadeResult? = null
        val committed = updateStateLocked { s ->
            val outcome = BecomingEngine.applyPracticeAction(
                state = s,
                pathwayId = pathwayId,
                practiceId = practiceId,
                actionType = actionType,
                sizeUsed = sizeUsed,
                frictionTags = frictionTags,
                note = note,
                contextLabel = contextLabel,
                entryKind = entryKind,
                todayStr = today,
                nowMs = now,
                dedupeSameDayPractice = true
            ) ?: return@updateStateLocked null
            if (outcome.nextState == s) {
                alreadyPracticedToast = outcome.toastSummary
                return@updateStateLocked null
            }
            val cascade = EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
                state = s,
                sourceHub = "becoming",
                actionTitle = if (actionType == "adapted") "Adapted Practice" else "Practiced Becoming",
                summary = outcome.toastSummary,
                affectedHubs = listOf("becoming", "transformation", "insights"),
                xpDelta = outcome.xpAwarded,
                coinsDelta = outcome.coinsAwarded,
                nowMs = now,
                todayStr = today
            ) { outcome.nextState }
            pendingCascade = cascade
            cascade.nextState
        }
        val cascade = pendingCascade
        if (committed != null && committed.first != committed.second && cascade != null) {
            recordUndoSnapshot(
                EcosystemCascadeAndUndoEngine.capturePreRippleSnapshot(
                    state = committed.first,
                    rippleId = cascade.ripple.id,
                    nowMs = now
                )
            )
            showUndoableRippleToast(cascade.ripple.summary, cascade.ripple.id)
        } else if (alreadyPracticedToast != null) {
            alreadyPracticedToast?.let { showToast(it) }
        }
    }
}

fun SanctuaryViewModel.submitBecomingReview(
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
    fitRating: String = "unsure"
) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    val toastMsg = if (outcome == "skipped_review") "Review skipped cleanly" else "Saved Becoming entry"
    updateState(toast = toastMsg) { s ->
        BecomingEngine.submitReviewEntry(
            state = s,
            pathwayId = pathwayId,
            practiceId = practiceId,
            entryKind = entryKind,
            outcome = outcome,
            sizeUsed = sizeUsed,
            contextLabel = contextLabel,
            difficultyInterpretation = difficultyInterpretation,
            stillWantedCheck = stillWantedCheck,
            frictionTags = frictionTags,
            whatMadeEasier = whatMadeEasier,
            whatGotInTheWay = whatGotInTheWay,
            whatLearned = whatLearned,
            whatToChange = whatToChange,
            gratitudeNote = gratitudeNote,
            fitRating = fitRating,
            todayStr = today,
            nowMs = now
        ).first
    }
}

fun SanctuaryViewModel.hideBecomingOnToday(hideCompletely: Boolean = false) {
    val today = DateTimeUtils.todayStr()
    updateState(
        toast = if (hideCompletely) {
            "Becoming card hidden from Today (restore in Growth → Transformation)"
        } else {
            "Snoozed Becoming card for today"
        }
    ) { s ->
        val cur = s.becomingPreferences ?: BecomingPreferences()
        val next = if (hideCompletely) {
            cur.copy(hideTodaySurface = true)
        } else {
            cur.copy(todaySnoozedDate = today)
        }
        s.copy(becomingPreferences = next)
    }
}

fun SanctuaryViewModel.unhideBecomingOnToday() {
    updateState(toast = "Becoming card enabled on Today") { s ->
        val cur = s.becomingPreferences ?: BecomingPreferences()
        s.copy(becomingPreferences = cur.copy(hideTodaySurface = false, todaySnoozedDate = null, allPromptsPaused = false))
    }
}

fun SanctuaryViewModel.dismissBecomingIntro() {
    updateState { s ->
        val cur = s.becomingPreferences ?: BecomingPreferences()
        s.copy(becomingPreferences = cur.copy(introDismissed = true))
    }
}

fun SanctuaryViewModel.scheduleBecomingPracticeBlock(
    pathwayId: String,
    practice: BecomingPractice
) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    val duration = practice.durationMinutes.coerceIn(5, 90)
    updateState(rescheduleAlarms = true, toast = "Scheduled flexible Becoming block today") { s ->
        val pathway = s.becomingPathways.orEmpty().firstOrNull { it.id == pathwayId } ?: return@updateState s
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val (slotTime, _) = TimeBlockingEngine.autoSlotBestSkyWindow(
            tasks = tbState.tasks,
            dateStr = today,
            durationMinutes = duration,
            category = "learning",
            config = s.circadianConfig ?: CircadianConfig()
        )
        val blockId = BecomingEngine.generateId("tb_bec", now)
        val block = TimeBlockTask(
            id = blockId,
            title = practice.title.ifBlank { "${pathway.domainName} Practice" },
            category = "learning",
            estimatedDurationMinutes = duration,
            actualDurationMinutes = duration,
            scheduledTime = slotTime,
            plannedEndTime = DateTimeUtils.calculateEndTime(slotTime, duration),
            date = today,
            inTimeline = true,
            isFlexible = true,
            origin = "scheduled",
            linkedEntityType = "becoming",
            linkedEntityId = pathway.id,
            minimumTitle = practice.minimumAction.ifBlank { null },
            minimumDurationMinutes = 5,
            standardTitle = practice.standardAction.ifBlank { practice.title },
            standardDurationMinutes = duration,
            notes = practice.cueText.ifBlank { pathway.directionStatement }
        )
        val synced = TimeBlockingEngine.syncTimeBlockingToAppState(
            tbState.copy(tasks = tbState.tasks + block),
            s,
            now
        )
        val nextPathways = synced.becomingPathways.orEmpty().map { p ->
            if (p.id == pathwayId) {
                p.copy(linkedTimeBlockIds = (p.linkedTimeBlockIds + blockId).distinct(), updatedAtMs = now)
            } else p
        }
        synced.copy(becomingPathways = nextPathways)
    }
}

fun SanctuaryViewModel.toggleBecomingGentleReminder(
    pathwayId: String,
    timeHHMM: String = "09:00",
    enabled: Boolean
) {
    val now = System.currentTimeMillis()
    val remId = "rm_bec_$pathwayId"
    val validTime = timeHHMM.trim().takeIf {
        Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(it)
    } ?: "09:00"
    updateState(
        rescheduleAlarms = true,
        toast = if (enabled) "Added gentle normal reminder at $validTime" else "Removed Becoming gentle reminder"
    ) { s ->
        val pathway = s.becomingPathways.orEmpty().firstOrNull { it.id == pathwayId } ?: return@updateState s
        val nextRm = if (enabled) {
            val alert = AlertItem(
                id = remId,
                n = "Becoming: ${pathway.practices.firstOrNull { !it.isArchived }?.title ?: pathway.domainName}",
                icon = pathway.icon,
                type = "routine",
                active = true,
                tm = validTime,
                deliveryMode = "normal" // Strictly gentle normal reminder, never hard alarm
            )
            if (s.rm.any { it.id == remId }) s.rm.map { if (it.id == remId) alert else it } else listOf(alert) + s.rm
        } else {
            s.rm.filterNot { it.id == remId }
        }
        val nextPathways = s.becomingPathways.orEmpty().map { p ->
            if (p.id == pathwayId) {
                val nextIds = if (enabled) (p.linkedReminderIds + remId).distinct() else p.linkedReminderIds.filterNot { it == remId }
                p.copy(linkedReminderIds = nextIds, updatedAtMs = now)
            } else p
        }
        s.copy(rm = nextRm, becomingPathways = nextPathways)
    }
}

fun SanctuaryViewModel.moveBecomingPractice(pathwayId: String, practiceId: String, delta: Int) {
    val now = System.currentTimeMillis()
    updateState(toast = "Updated practice order") { s ->
        BecomingEngine.movePractice(s, pathwayId, practiceId, delta, nowMs = now)
    }
}

fun SanctuaryViewModel.saveBecomingRehearsalScript(pathwayId: String, script: BecomingRehearsalScript) {
    val check = BecomingEngine.validateRehearsalScript(script)
    if (!check.ok) {
        showToast(check.error ?: "Could not save rehearsal script")
        return
    }
    val now = System.currentTimeMillis()
    updateState(toast = "Saved mental rehearsal script locally") { s ->
        BecomingEngine.saveRehearsalScript(s, pathwayId, script, nowMs = now)
    }
}

fun SanctuaryViewModel.setBecomingProgressSummaryHidden(hidden: Boolean) {
    updateState(toast = if (hidden) "Progress summary hidden" else "Progress summary visible") { s ->
        val prefs = s.becomingPreferences ?: BecomingPreferences()
        s.copy(becomingPreferences = prefs.copy(hideProgressSummaries = hidden))
    }
}

fun SanctuaryViewModel.resetBecomingProgressSummaryWindow() {
    val now = System.currentTimeMillis()
    updateState(toast = "Summary reset to start fresh — personal notes kept") { s ->
        val prefs = s.becomingPreferences ?: BecomingPreferences()
        s.copy(becomingPreferences = prefs.copy(progressSummaryResetAtMs = now, hideProgressSummaries = false))
    }
}

fun SanctuaryViewModel.restoreBecomingProgressSummaryWindow() {
    updateState(toast = "Showing full history window again") { s ->
        val prefs = s.becomingPreferences ?: BecomingPreferences()
        s.copy(becomingPreferences = prefs.copy(progressSummaryResetAtMs = null, hideProgressSummaries = false))
    }
}

