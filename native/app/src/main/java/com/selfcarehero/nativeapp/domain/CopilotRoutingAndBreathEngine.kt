package com.selfcarehero.nativeapp.domain

/**
 * Pure domain helpers for:
 * 1) Deterministic Offline Copilot briefing action routing (covering all action types).
 * 2) Persisted Breath Pacer session XP logging (replacing UI-only fake toasts).
 * 3) Companion hub SharedPreferences keys & factory-reset key hygiene.
 */
enum class CopilotBriefingTarget {
    BREATH_PACER,
    TODAY,
    GROWTH_RECALL,
    TIME_BLOCK,
    REFLECT
}

data class CopilotBriefingActionPlan(
    val target: CopilotBriefingTarget,
    val routeId: String,
    val growthHubId: String? = null
)

object CopilotRoutingEngine {
    fun resolveBriefingDestination(rec: CopilotRecommendation): CopilotBriefingActionPlan {
        val actionType = rec.suggestedActionType.trim().lowercase()
        val label = rec.suggestedActionLabel.trim().lowercase()
        return when (actionType) {
            "urge_surf" -> CopilotBriefingActionPlan(
                target = CopilotBriefingTarget.BREATH_PACER,
                routeId = "urge"
            )
            "log_habit" -> CopilotBriefingActionPlan(
                target = CopilotBriefingTarget.TODAY,
                routeId = "today"
            )
            "review_sm2" -> CopilotBriefingActionPlan(
                target = CopilotBriefingTarget.GROWTH_RECALL,
                routeId = "growth",
                growthHubId = "recall"
            )
            "create_time_block" -> CopilotBriefingActionPlan(
                target = CopilotBriefingTarget.TIME_BLOCK,
                routeId = "timeblocking"
            )
            else -> when {
                label.contains("breath") || label.contains("urge") -> CopilotBriefingActionPlan(
                    target = CopilotBriefingTarget.BREATH_PACER,
                    routeId = "urge"
                )
                label.contains("review") || label.contains("recall") -> CopilotBriefingActionPlan(
                    target = CopilotBriefingTarget.GROWTH_RECALL,
                    routeId = "growth",
                    growthHubId = "recall"
                )
                label.contains("log ") -> CopilotBriefingActionPlan(
                    target = CopilotBriefingTarget.TODAY,
                    routeId = "today"
                )
                label.contains("schedule") || label.contains("time") || label.contains("plan") -> CopilotBriefingActionPlan(
                    target = CopilotBriefingTarget.TIME_BLOCK,
                    routeId = "timeblocking"
                )
                else -> CopilotBriefingActionPlan(
                    target = CopilotBriefingTarget.REFLECT,
                    routeId = "reflect"
                )
            }
        }
    }
}

object BreathSessionEngine {
    const val BREATH_EVENT_ID: String = "breath_pacer"
    const val DEFAULT_BREATH_XP: Int = 10

    fun recordCompletedCycle(
        state: AppState,
        xpReward: Int = DEFAULT_BREATH_XP,
        nowMs: Long = System.currentTimeMillis(),
        todayStr: String = DateTimeUtils.todayStr()
    ): AppState {
        val safeXp = xpReward.coerceIn(1, 50)
        val record = EventRecord(
            t = nowMs,
            d = todayStr,
            n = BREATH_EVENT_ID,
            c = 1,
            x = safeXp
        )
        return state.copy(ev = state.ev + record)
    }
}

object CompanionStorageContract {
    const val PREFS_NAME: String = "cairn_companion_hub_v1"
    const val KEY_JOURNAL_HUB: String = "journal_hub_json"
    const val KEY_VIDEO_PROGRESS: String = "video_progress_json"
    const val KEY_CLOUD_AI_HUB: String = "cloud_ai_hub_json"

    val ALL_COMPANION_KEYS: List<String> = listOf(
        KEY_JOURNAL_HUB,
        KEY_VIDEO_PROGRESS,
        KEY_CLOUD_AI_HUB
    )
}

data class ExtractedCompanionStores(
    val journalStore: JournalCompanionStoreSnapshot?,
    val videoProgressMap: Map<String, VideoPlaybackProgress>?,
    val cloudAiSession: CloudAiHubSessionState?
)

object CompanionStateBackupBridge {
    fun attachCompanionStores(
        state: AppState,
        journalStore: JournalCompanionStoreSnapshot,
        videoProgressMap: Map<String, VideoPlaybackProgress>,
        cloudAiSession: CloudAiHubSessionState
    ): AppState {
        val cleanJournal = if (journalStore.metadataById.isEmpty() && journalStore.activeDraft == null) {
            null
        } else {
            journalStore
        }
        val cleanVideos = if (videoProgressMap.isEmpty()) {
            null
        } else {
            VideoProgressStoreSnapshot(items = videoProgressMap)
        }
        val defaultCloud = CloudAiHubSessionState()
        val hasCloudData = cloudAiSession != defaultCloud
        return state.copy(
            journalCompanionStore = cleanJournal,
            videoProgressStore = cleanVideos,
            cloudAiSessionBackup = if (hasCloudData) cloudAiSession else null
        )
    }

    fun extractCompanionStores(state: AppState): ExtractedCompanionStores = ExtractedCompanionStores(
        journalStore = state.journalCompanionStore,
        videoProgressMap = state.videoProgressStore?.items,
        cloudAiSession = state.cloudAiSessionBackup
    )
}
