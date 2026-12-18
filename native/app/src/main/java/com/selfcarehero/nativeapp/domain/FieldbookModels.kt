package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable

object FieldbookPurposeIds {
    const val ALL = "all"
    const val MAKE_DO = "make_do"
    const val REMEMBER = "remember"
    const val DECIDE = "decide"
    const val PRACTISE = "practise"
    const val FIX = "fix"
}

object FieldbookShapeIds {
    const val REMEMBER_CARD = "remember_card"
    const val STEP_GUIDE = "step_guide"
    const val RECIPE = "recipe"
    const val SITUATION_GUIDE = "situation_guide"
    const val DECISION_GUIDE = "decision_guide"
    const val SKILL_PATH = "skill_path"
    const val TROUBLESHOOTING_GUIDE = "troubleshooting_guide"
    const val CHECKLIST = "checklist"
    const val REFERENCE_GUIDE = "reference_guide"
    const val PROJECT_GUIDE = "project_guide"
}

object FieldbookLayoutModes {
    const val LIST = "list"
    const val COMPACT_GRID = "compact_grid"
    const val VISUAL_SHELF = "visual_shelf"
}

object FieldbookSortModes {
    const val EDITED = "edited"
    const val USED = "used"
    const val CREATED = "created"
    const val TITLE = "title"
}

@Serializable
data class FieldbookStep(
    val id: String = "",
    val title: String = "",
    val detail: String = "",
    val orderRequired: Boolean = true,
    val estimatedSeconds: Int? = null,
    val sensoryCue: String = "",
    val warningNote: String = "",
    val subGuideId: String? = null
)

@Serializable
data class FieldbookRememberBlock(
    val whatToRemember: String = "",
    val whyItMatters: String = "",
    val recallCue: String = "",
    val personalExample: String = "",
    val reviewEase: Double = 2.5,
    val reviewIntervalDays: Int = 3,
    val nextReviewDate: String? = null,
    val lastReviewedDate: String? = null,
    val reviewCount: Int = 0
)

@Serializable
data class FieldbookIngredient(
    val id: String = "",
    val name: String = "",
    val amount: String = "",
    val unit: String = "",
    val prepFirstNote: String = "",
    val substitution: String = "",
    val optional: Boolean = false
)

@Serializable
data class FieldbookRecipeBlock(
    val servings: String = "",
    val prepMinutes: Int = 10,
    val cookMinutes: Int = 15,
    val equipment: List<String> = emptyList(),
    val ingredients: List<FieldbookIngredient> = emptyList(),
    val prepFirstSteps: List<String> = emptyList(),
    val heatAndTiming: String = "",
    val sensoryCues: List<String> = emptyList(),
    val substitutions: List<String> = emptyList(),
    val storageNotes: String = ""
)

@Serializable
data class FieldbookSituationBlock(
    val intention: String = "",
    val whatToNotice: List<String> = emptyList(),
    val beforeSteps: List<String> = emptyList(),
    val duringSteps: List<String> = emptyList(),
    val afterSteps: List<String> = emptyList(),
    val sayAloudPhrases: List<String> = emptyList(),
    val privatePrepNotes: String = "",
    val questionsToAsk: List<String> = emptyList(),
    val avoidList: List<String> = emptyList(),
    val boundaryOrExit: String = "",
    val unsureBranch: String = ""
)

@Serializable
data class FieldbookDecisionBranch(
    val id: String = "",
    val conditionLabel: String = "",
    val chosenPath: String = "",
    val consequences: String = "",
    val subGuideId: String? = null,
    val isOtherOrUnsure: Boolean = false
)

@Serializable
data class FieldbookDecisionBlock(
    val question: String = "",
    val signsToPause: List<String> = emptyList(),
    val branches: List<FieldbookDecisionBranch> = emptyList(),
    val otherPathNote: String = "",
    val unsurePathNote: String = "",
    val chosenOutcome: String = "",
    val chosenBranchId: String? = null
)

@Serializable
data class FieldbookTroubleshootCause(
    val id: String = "",
    val symptom: String = "",
    val likelyCause: String = "",
    val fixSteps: List<String> = emptyList(),
    val subGuideId: String? = null
)

@Serializable
data class FieldbookTroubleshootBlock(
    val firstSafeChecks: List<String> = emptyList(),
    val causes: List<FieldbookTroubleshootCause> = emptyList(),
    val stopConditions: List<String> = emptyList(),
    val whenToAskHelp: String = ""
)

@Serializable
data class FieldbookSkillPathBlock(
    val whyItMatters: String = "",
    val currentComfort: String = "",
    val milestones: List<String> = emptyList(),
    val completedMilestoneIndices: List<Int> = emptyList(),
    val practiceRepsHint: String = "",
    val selfCheckQuestion: String = "",
    val examples: List<String> = emptyList(),
    val progressEvidenceNotes: List<String> = emptyList()
)

@Serializable
data class FieldbookChecklistGroup(
    val id: String = "",
    val groupTitle: String = "",
    val items: List<String> = emptyList()
)

@Serializable
data class FieldbookReferenceBlock(
    val coreInfo: String = "",
    val definitions: List<String> = emptyList(),
    val examples: List<String> = emptyList(),
    val exceptions: List<String> = emptyList()
)

@Serializable
data class FieldbookProjectPhase(
    val id: String = "",
    val title: String = "",
    val linkedGuideIds: List<String> = emptyList(),
    val dependencyNote: String = "",
    val checkpoint: String = "",
    val done: Boolean = false
)

@Serializable
data class FieldbookProjectBlock(
    val outcome: String = "",
    val phases: List<FieldbookProjectPhase> = emptyList(),
    val dependencies: List<String> = emptyList(),
    val checkpoints: List<String> = emptyList(),
    val completedCheckpoints: List<Int> = emptyList(),
    val reviewDate: String? = null
)

@Serializable
data class FieldbookReminderConfig(
    val mode: String = "none", // "none" | "weekdays_times" | "interval_days" | "one_off_date"
    val weekdays: List<Int> = emptyList(), // 0=Sun..6=Sat
    val times: List<String> = listOf("09:00"),
    val intervalDays: Int = 7,
    val oneOffDate: String? = null,
    val reviewBehavior: String = "none", // "none" | "calm_refresh" | "check_source" | "teach_back" | "rehearse"
    val nextDueDate: String? = null,
    val lastRemindedDate: String? = null,
    val quietHoursAware: Boolean = true
)

@Serializable
data class FieldbookRevision(
    val id: String = "",
    val editedAtMs: Long = 0L,
    val note: String = "",
    val title: String = "",
    val summary: String = "",
    val whenToUse: String = "",
    val shape: String = FieldbookShapeIds.STEP_GUIDE,
    val steps: List<FieldbookStep> = emptyList(),
    val referenceNotes: String = "",
    val checklistItems: List<String> = emptyList(),
    val checklistGroups: List<FieldbookChecklistGroup> = emptyList(),
    val rememberCard: FieldbookRememberBlock? = null,
    val recipe: FieldbookRecipeBlock? = null,
    val situation: FieldbookSituationBlock? = null,
    val decision: FieldbookDecisionBlock? = null,
    val troubleshoot: FieldbookTroubleshootBlock? = null,
    val skillPath: FieldbookSkillPathBlock? = null,
    val referenceGuide: FieldbookReferenceBlock? = null,
    val projectGuide: FieldbookProjectBlock? = null,
    val linkedGuideIds: List<String> = emptyList()
)

@Serializable
data class FieldbookGuide(
    val id: String = "",
    val title: String = "",
    val purpose: String = FieldbookPurposeIds.MAKE_DO,
    val shape: String = FieldbookShapeIds.STEP_GUIDE,
    val summary: String = "",
    val whenToUse: String = "",
    val collectionId: String? = null,
    val tags: List<String> = emptyList(),
    val contextTags: List<String> = emptyList(),
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val estimatedMinutes: Int = 10,
    val steps: List<FieldbookStep> = emptyList(),
    val rememberCard: FieldbookRememberBlock? = null,
    val recipe: FieldbookRecipeBlock? = null,
    val situation: FieldbookSituationBlock? = null,
    val decision: FieldbookDecisionBlock? = null,
    val troubleshoot: FieldbookTroubleshootBlock? = null,
    val skillPath: FieldbookSkillPathBlock? = null,
    val checklistItems: List<String> = emptyList(),
    val checklistGroups: List<FieldbookChecklistGroup> = emptyList(),
    val checkedChecklistKeys: List<String> = emptyList(),
    val referenceGuide: FieldbookReferenceBlock? = null,
    val projectGuide: FieldbookProjectBlock? = null,
    val customSections: List<String> = emptyList(),
    val referenceNotes: String = "",
    val linkedGuideIds: List<String> = emptyList(),
    val linkedSkillIds: List<String> = emptyList(),
    val linkedBecomingPathwayIds: List<String> = emptyList(),
    val linkedLearnedItemIds: List<String> = emptyList(),
    val linkedFeynmanTopicIds: List<String> = emptyList(),
    val linkedSystemIds: List<String> = emptyList(),
    val linkedBookIds: List<String> = emptyList(),
    val sourceAttribution: String = "",
    val lastCheckedDate: String? = null,
    val safetyCritical: Boolean = false,
    val reminder: FieldbookReminderConfig = FieldbookReminderConfig(),
    val useCount: Int = 0,
    val lastUsedAtMs: Long? = null,
    val lastUsedDate: String? = null,
    val lastStepIndex: Int = 0,
    val inProgressStepMode: Boolean = false,
    val isSampleStarter: Boolean = false,
    val revisions: List<FieldbookRevision> = emptyList(),
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
)

@Serializable
data class FieldbookCollection(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val purposeHint: String = FieldbookPurposeIds.ALL,
    val sortOrder: Int = 0,
    val createdAtMs: Long = 0L
)

@Serializable
data class FieldbookUseLog(
    val id: String = "",
    val guideId: String = "",
    val guideTitleSnapshot: String = "",
    val dateStr: String = "",
    val timestampMs: Long = 0L,
    val outcome: String = "tried_it", // "tried_it" | "changed_it" | "worked_for_me" | "paused"
    val whatWorked: String = "",
    val whatToChangeNextTime: String = "",
    val whatNoticed: String = "",
    val linkedTimeBlockId: String? = null,
    val linkedJournalEntryId: String? = null,
    val durationMinutes: Int = 0
)

@Serializable
data class FieldbookCreationDraft(
    val id: String? = null,
    val intentKey: String = "",
    val shape: String = FieldbookShapeIds.STEP_GUIDE,
    val purpose: String = FieldbookPurposeIds.MAKE_DO,
    val title: String = "",
    val whenToUse: String = "",
    val summary: String = "",
    val collectionId: String? = null,
    val contextTags: List<String> = emptyList(),
    val customSections: List<String> = emptyList(),
    val reminderMode: String = "none",
    val updatedAtMs: Long = 0L
)

@Serializable
data class FieldbookPreferences(
    val layoutMode: String = FieldbookLayoutModes.LIST, // "list" | "compact_grid" | "visual_shelf"
    val sortBy: String = FieldbookSortModes.EDITED, // "edited" | "used" | "created" | "title"
    val showRecentShelf: Boolean = true,
    val showLearningDigest: Boolean = false,
    val recentGuideIds: List<String> = emptyList(),
    val purposeOrder: List<String> = listOf(
        FieldbookPurposeIds.MAKE_DO,
        FieldbookPurposeIds.REMEMBER,
        FieldbookPurposeIds.DECIDE,
        FieldbookPurposeIds.PRACTISE,
        FieldbookPurposeIds.FIX
    ),
    val creationDraft: FieldbookCreationDraft? = null,
    val starterDismissed: Boolean = false
)
