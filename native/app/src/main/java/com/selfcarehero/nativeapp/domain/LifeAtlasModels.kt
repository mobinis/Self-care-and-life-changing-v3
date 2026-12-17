package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable

/**
 * 12 broad real-life realms covering everything from IRL essentials & maintenance
 * to finances, health, relationships, skills, knowledge, gear, and culture.
 */
@Serializable
enum class LifeRealm(
    val id: String,
    val label: String,
    val shortLabel: String,
    val subtitle: String
) {
    BODY_VITALS("body_vitals", "Body & Vitals", "Body", "Biometrics, sleep, meds, appointments & longevity"),
    MONEY_ASSETS("money_assets", "Money & Assets", "Money", "Savings, bills, net worth, taxes & warranties"),
    HOME_MAINTENANCE("home_maintenance", "Home & Upkeep", "Home", "Chores, car service, filters, plants & repairs"),
    DOCS_ADMIN("docs_admin", "Docs & Admin", "Admin", "IDs, renewals, passwords, insurance & filings"),
    PEOPLE_FAMILY("people_family", "People & Family", "People", "Loved ones, birthdays, outreach, pets & community"),
    WORK_CRAFT("work_craft", "Work & Craft", "Craft", "Deep work, output, career milestones & portfolio"),
    SKILLS_MASTERY("skills_mastery", "Skills & Mastery", "Skills", "Languages, music, sports, cooking & deliberate reps"),
    KNOWLEDGE_IDEAS("knowledge_ideas", "Knowledge & Ideas", "Knowledge", "Mental models, notes, courses, quotes & research"),
    GEAR_INVENTORY("gear_inventory", "Gear & Inventory", "Gear", "EDC, mileage, packing kits, restocks & loaned items"),
    FOOD_NUTRITION("food_nutrition", "Food & Fuel", "Food", "Protein, hydration, recipes, groceries & limits"),
    MEDIA_CULTURE("media_culture", "Media & Culture", "Culture", "Films, music, trails, travel & creative intake"),
    MIND_SANCTUARY("mind_sanctuary", "Mind & Sanctuary", "Mind", "Rest, boundaries, sunlight, nature & declutter")
}

@Serializable
enum class LifeTrackerType(val id: String, val label: String, val hint: String) {
    COUNTER("counter", "Counter", "Tap +1 or +step for daily/periodic counts"),
    METRIC("metric", "Metric", "Track numbers with units, targets & trend sparkline"),
    CHECKLIST("checklist", "Ritual", "Done or not done per cadence with streak"),
    CADENCE_DUE("cadence_due", "Renewal / Due", "Countdown timer for maintenance, bills & renewals"),
    MASTERY("mastery", "Mastery", "0-100% progress, stage & practice minutes"),
    COLLECTION("collection", "Vault / Log", "Timestamped entries, notes, ratings & inventory"),
    BUDGET_CAP("budget_cap", "Cap / Limit", "Stay under a daily, weekly, or monthly limit")
}

@Serializable
enum class LifeCadence(val id: String, val label: String, val defaultDays: Int) {
    DAILY("daily", "Daily", 1),
    WEEKLY("weekly", "Weekly", 7),
    BIWEEKLY("biweekly", "Every 2 wks", 14),
    MONTHLY("monthly", "Monthly", 30),
    QUARTERLY("quarterly", "Quarterly", 90),
    YEARLY("yearly", "Yearly", 365),
    CUSTOM_DAYS("custom_days", "Custom days", 30),
    ANYTIME("anytime", "Anytime", 0)
}

@Serializable
enum class LifeDirection(val id: String, val label: String) {
    HIGHER_BETTER("higher", "Higher is better"),
    LOWER_BETTER("lower", "Lower is better"),
    TARGET_RANGE("target", "Aim for target")
}

@Serializable
enum class LifePriority(val id: String, val label: String) {
    ESSENTIAL("essential", "Essential"),
    ACTIVE("active", "Active"),
    SOMEDAY("someday", "Someday")
}

@Serializable
data class LifeAtlasItem(
    val id: String = "",
    val title: String = "",
    val realm: String = LifeRealm.DOCS_ADMIN.id,
    val trackerType: String = LifeTrackerType.CHECKLIST.id,
    val cadence: String = LifeCadence.WEEKLY.id,
    val cadenceDays: Int = 7,
    val unit: String = "",
    val step: Double = 1.0,
    val targetValue: Double? = null,
    val direction: String = LifeDirection.HIGHER_BETTER.id,
    val priority: String = LifePriority.ACTIVE.id,
    val currentValue: Double = 0.0,
    val masteryPercent: Int = 0,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val tags: List<String> = emptyList(),
    val note: String = "",
    val blueprintId: String? = null,
    val linkedNodeId: String? = null,
    val linkedGoalId: String? = null,
    val linkedResourceId: String? = null,
    val lastLoggedDate: String? = null,
    val lastLoggedAtMs: Long? = null,
    val nextDueDate: String? = null,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
)

@Serializable
data class LifeAtlasEntry(
    val id: String = "",
    val itemId: String = "",
    val dateStr: String = "",
    val timestampMs: Long = 0L,
    val value: Double? = null,
    val delta: Double? = null,
    val rating: Int? = null,
    val note: String = ""
)

data class LifeAtlasBlueprint(
    val id: String,
    val title: String,
    val realm: LifeRealm,
    val trackerType: LifeTrackerType,
    val cadence: LifeCadence,
    val cadenceDays: Int = cadence.defaultDays,
    val unit: String = "",
    val step: Double = 1.0,
    val targetValue: Double? = null,
    val direction: LifeDirection = LifeDirection.HIGHER_BETTER,
    val priority: LifePriority = LifePriority.ACTIVE,
    val tags: List<String> = emptyList(),
    val note: String = ""
)

data class LifeAtlasStarterPack(
    val id: String,
    val title: String,
    val subtitle: String,
    val blueprintIds: List<String>
)

enum class LifeAtlasDueState(val label: String) {
    OVERDUE("Overdue"),
    DUE_TODAY("Due"),
    UPCOMING("Soon"),
    ON_TRACK("On track"),
    CAP_EXCEEDED("Over cap"),
    ANYTIME("Log anytime")
}

enum class LifeAtlasViewFilter(val id: String, val label: String) {
    ALL("all", "All"),
    DUE("due", "Attention"),
    PINNED("pinned", "Pinned"),
    ESSENTIAL("essential", "Essential"),
    RECENT("recent", "Logged Today"),
    ARCHIVED("archived", "Archived")
}

data class LifeAtlasItemSnapshot(
    val item: LifeAtlasItem,
    val realm: LifeRealm,
    val trackerType: LifeTrackerType,
    val cadence: LifeCadence,
    val dueState: LifeAtlasDueState,
    val dueBadgeText: String,
    val primaryDisplayValue: String,
    val progressRatio: Float,
    val todayTotal: Double,
    val periodTotal: Double,
    val streakCount: Int,
    val totalEntries: Int,
    val recentSparkline: List<Double>,
    val trendDeltaLabel: String?,
    val masteryStageLabel: String?,
    val linkedSummary: String?
)

data class LifeAtlasSummary(
    val totalActive: Int,
    val totalArchived: Int,
    val dueOrOverdueCount: Int,
    val loggedTodayCount: Int,
    val pinnedCount: Int,
    val essentialCount: Int,
    val realmsCoveredCount: Int,
    val totalCatalogBlueprints: Int,
    val realmCounts: Map<LifeRealm, Int>,
    val snapshots: List<LifeAtlasItemSnapshot>,
    val attentionSnapshots: List<LifeAtlasItemSnapshot>
)
