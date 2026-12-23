package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable

/**
 * Six-layer verification taxonomy for Cairn QA.
 * A pass in a lower layer never substitutes for evidence in a higher layer.
 */
@Serializable
enum class QaVerificationLayer(
    val id: String,
    val label: String,
    val description: String,
    val isRuntimeProof: Boolean
) {
    UNIT_DOMAIN(
        id = "unit_domain",
        label = "A. Unit / Domain",
        description = "Pure JVM/TS rules, reducers, validators, migrations, crypto, and time math.",
        isRuntimeProof = false
    ),
    COMPOSE_ROBOLECTRIC(
        id = "compose_robolectric",
        label = "B. Compose / Robolectric",
        description = "Component and state rendering in a controlled JVM host.",
        isRuntimeProof = false
    ),
    ANDROID_INSTRUMENTATION(
        id = "android_instrumentation",
        label = "C. Instrumentation / Emulator",
        description = "Real ART navigation, input, permissions, persistence, and am kill process death.",
        isRuntimeProof = true
    ),
    MODEL_EXPLORATION(
        id = "model_exploration",
        label = "D. Model Exploration",
        description = "State-aware UIAutomator hierarchy sweeps, adversarial deep links, and seeded Monkey.",
        isRuntimeProof = true
    ),
    VISUAL_VERIFICATION(
        id = "visual_verification",
        label = "E. Visual Verification",
        description = "Screenshots, clipping, overlap, font scale 2.0, dark mode, and mobile viewport checks.",
        isRuntimeProof = true
    ),
    ON_DEVICE_SELF_INSPECTION(
        id = "on_device_self_inspection",
        label = "F. On-Device Self-Inspection",
        description = "User-triggered safe diagnostics and guided hardware checks. Cannot automate full UI or OS permission revocation.",
        isRuntimeProof = true
    )
}

/**
 * Honest classification distinguishing real product bugs from harness/infra issues.
 */
@Serializable
enum class QaFindingClass(val id: String, val label: String) {
    APP_DEFECT("app_defect", "App Defect"),
    TEST_HARNESS_DEFECT("test_harness_defect", "Test Harness Defect"),
    INFRA_FAILURE("infra_failure", "Infra Failure"),
    INCONCLUSIVE("inconclusive", "Inconclusive")
}

/**
 * Explicit outcome buckets so skipped, blocked, not-run, and inconclusive checks
 * are never hidden inside pass/fail totals.
 */
@Serializable
data class QaLayerCounts(
    val passed: Int = 0,
    val failed: Int = 0,
    val skipped: Int = 0,
    val blocked: Int = 0,
    val notRun: Int = 0,
    val inconclusive: Int = 0
) {
    val executed: Int get() = passed + failed + inconclusive
    val total: Int get() = passed + failed + skipped + blocked + notRun + inconclusive

    val isClean: Boolean
        get() = executed > 0 && failed == 0 && blocked == 0 && notRun == 0 && inconclusive == 0

    operator fun plus(other: QaLayerCounts): QaLayerCounts = QaLayerCounts(
        passed = passed + other.passed,
        failed = failed + other.failed,
        skipped = skipped + other.skipped,
        blocked = blocked + other.blocked,
        notRun = notRun + other.notRun,
        inconclusive = inconclusive + other.inconclusive
    )
}

@Serializable
enum class QaContractKind {
    ROUTE,
    GROWTH_HUB
}

@Serializable
data class QaControlSpec(
    val label: String,
    val role: String,
    val semanticsHint: String = ""
)

/**
 * Authoritative runtime contract for a SanctuaryRoute (16) or GrowthHub (14).
 * Checked against the real enums in unit tests and instrumentation suites.
 */
@Serializable
data class QaScreenContract(
    val id: String,
    val kind: QaContractKind,
    val titleAnchor: String,
    val subtitleAnchor: String,
    val requiredControls: List<QaControlSpec>,
    val expectedNavDestinations: List<String>,
    val stateAndPersistenceExpectations: String,
    val edgeStateBehavior: String,
    val privacyAndDestructiveGuards: String,
    val owningLayers: List<QaVerificationLayer>,
    val owningTestSuite: String
)

@Serializable
data class QaContractCompletenessReport(
    val routeContracts: Int,
    val expectedRoutes: Int,
    val hubContracts: Int,
    val expectedHubs: Int,
    val missingRoutes: List<String>,
    val extraRoutes: List<String>,
    val missingHubs: List<String>,
    val extraHubs: List<String>,
    val invalidContracts: List<String>
) {
    val isComplete: Boolean
        get() = missingRoutes.isEmpty() &&
            extraRoutes.isEmpty() &&
            missingHubs.isEmpty() &&
            extraHubs.isEmpty() &&
            invalidContracts.isEmpty()
}

@Serializable
data class QaFindingRecord(
    val id: String,
    val title: String,
    val findingClass: QaFindingClass,
    val layer: QaVerificationLayer,
    val routeOrArea: String,
    val evidence: String,
    val reproCommand: String
)

object QaContractRegistry {

    const val ON_DEVICE_LIMITATION_DISCLOSURE: String =
        "In-process self-tests cannot automate full UI navigation, process death (am kill), or OS-level permission revocation. Run external Android instrumentation and emulator exploration for runtime proof."

    val ROUTE_CONTRACTS: List<QaScreenContract> = listOf(
        QaScreenContract(
            id = "today",
            kind = QaContractKind.ROUTE,
            titleAnchor = "Cairn",
            subtitleAnchor = "Small stones, steady days.",
            requiredControls = listOf(
                QaControlSpec("More Options", "Button", "ContentDescription"),
                QaControlSpec("Quick Add", "Button", "ContentDescription"),
                QaControlSpec("Plan", "Tab", "Bottom nav destination"),
                QaControlSpec("Now", "Tab", "Today sub-tab")
            ),
            expectedNavDestinations = listOf("plan", "learn", "vault", "you", "timeblocking", "ai_hub", "settings"),
            stateAndPersistenceExpectations = "Displays live daily habits/priorities/energy mode and persists toggles across recreate() and cold relaunch.",
            edgeStateBehavior = "Empty day shows gentle prompt; locked app shows PIN gate with no Home chrome leaked; low-energy mode reduces load safely.",
            privacyAndDestructiveGuards = "Zero personal journal text leaked in diagnostics; delete/archive actions require explicit confirmation.",
            owningLayers = listOf(QaVerificationLayer.ANDROID_INSTRUMENTATION, QaVerificationLayer.MODEL_EXPLORATION, QaVerificationLayer.VISUAL_VERIFICATION),
            owningTestSuite = "CairnEndToEndJourneysInstrumentationTest"
        ),
        QaScreenContract(
            id = "plan",
            kind = QaContractKind.ROUTE,
            titleAnchor = "Plan",
            subtitleAnchor = "Goals, tasks, routines & reviews",
            requiredControls = listOf(
                QaControlSpec("Today", "Tab", "Primary bottom nav"),
                QaControlSpec("Plan", "Tab", "Primary bottom nav"),
                QaControlSpec("More Options", "Button", "ContentDescription")
            ),
            expectedNavDestinations = listOf("timeblocking", "growth", "today"),
            stateAndPersistenceExpectations = "Goals, routines, systems, and roadmap edits survive recreate() and cold relaunch via Room vault.",
            edgeStateBehavior = "Empty sections render constructive add CTAs; corrupt vault surfaces fail-closed recovery banner instead of blank screen.",
            privacyAndDestructiveGuards = "Removing systems or goals never silently deletes linked journal history.",
            owningLayers = listOf(QaVerificationLayer.ANDROID_INSTRUMENTATION, QaVerificationLayer.MODEL_EXPLORATION, QaVerificationLayer.COMPOSE_ROBOLECTRIC),
            owningTestSuite = "CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest"
        ),
        QaScreenContract(
            id = "timeblocking",
            kind = QaContractKind.ROUTE,
            titleAnchor = "Time Blocking",
            subtitleAnchor = "Timeline, focus timer & day scheduling",
            requiredControls = listOf(
                QaControlSpec("Today", "Tab", "Almanac tab"),
                QaControlSpec("Week", "Tab", "Almanac tab"),
                QaControlSpec("Month", "Tab", "Almanac tab"),
                QaControlSpec("Review", "Tab", "Almanac tab"),
                QaControlSpec("24h Grid", "Tab", "Square 24h day grid"),
                QaControlSpec("Next date", "Button", "ContentDescription"),
                QaControlSpec("Previous date", "Button", "ContentDescription")
            ),
            expectedNavDestinations = listOf("plan", "today", "reminders"),
            stateAndPersistenceExpectations = "Created/edited time blocks and date navigation persist cleanly across rotation, recreate(), and cold launch.",
            edgeStateBehavior = "Empty day renders open hour tiles; invalid block times rejected cleanly without crash.",
            privacyAndDestructiveGuards = "Deleting a recurring/scheduled block cancels only its own linked instance.",
            owningLayers = listOf(QaVerificationLayer.ANDROID_INSTRUMENTATION, QaVerificationLayer.MODEL_EXPLORATION, QaVerificationLayer.VISUAL_VERIFICATION),
            owningTestSuite = "CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest"
        ),
        QaScreenContract(
            id = "learn",
            kind = QaContractKind.ROUTE,
            titleAnchor = "Learn",
            subtitleAnchor = "Personal development, languages & study",
            requiredControls = listOf(
                QaControlSpec("Learn", "Tab", "Primary bottom nav"),
                QaControlSpec("More Options", "Button", "ContentDescription")
            ),
            expectedNavDestinations = listOf("growth", "vault", "today"),
            stateAndPersistenceExpectations = "Learning progress, study logs, research packs, and language sessions persist across cold relaunch.",
            edgeStateBehavior = "Offline/no-provider states keep local curated curriculum usable without blocking errors.",
            privacyAndDestructiveGuards = "External URLs validated strictly before opening; zero silent network calls.",
            owningLayers = listOf(QaVerificationLayer.ANDROID_INSTRUMENTATION, QaVerificationLayer.MODEL_EXPLORATION, QaVerificationLayer.COMPOSE_ROBOLECTRIC),
            owningTestSuite = "CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest"
        ),
        QaScreenContract(
            id = "vault",
            kind = QaContractKind.ROUTE,
            titleAnchor = "Vault",
            subtitleAnchor = "Journal, knowledge & saved resources",
            requiredControls = listOf(
                QaControlSpec("Vault", "Tab", "Primary bottom nav"),
                QaControlSpec("More Options", "Button", "ContentDescription")
            ),
            expectedNavDestinations = listOf("reflect", "growth", "today"),
            stateAndPersistenceExpectations = "Journal entries, saved resources, and notes persist encrypted at rest via Room + Keystore cipher.",
            edgeStateBehavior = "Locked/corrupt Keystore state fails closed with recovery guidance rather than overwriting stored entries.",
            privacyAndDestructiveGuards = "Encrypted at rest; zero raw journal text exported in self-test diagnostics.",
            owningLayers = listOf(QaVerificationLayer.ANDROID_INSTRUMENTATION, QaVerificationLayer.MODEL_EXPLORATION, QaVerificationLayer.UNIT_DOMAIN),
            owningTestSuite = "CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest"
        ),
        QaScreenContract(
            id = "you",
            kind = QaContractKind.ROUTE,
            titleAnchor = "You",
            subtitleAnchor = "Profile, insights, body & settings",
            requiredControls = listOf(
                QaControlSpec("You", "Tab", "Primary bottom nav"),
                QaControlSpec("More Options", "Button", "ContentDescription")
            ),
            expectedNavDestinations = listOf("insights", "settings", "reminders", "ai_hub", "plugins"),
            stateAndPersistenceExpectations = "Profile metrics, money pillar, body records, and settings links reflect live persisted AppState.",
            edgeStateBehavior = "Empty logs display baseline prompts with no NaN or divide-by-zero metrics.",
            privacyAndDestructiveGuards = "No sensitive financial or health text emitted in logs or QA exports.",
            owningLayers = listOf(QaVerificationLayer.ANDROID_INSTRUMENTATION, QaVerificationLayer.MODEL_EXPLORATION, QaVerificationLayer.VISUAL_VERIFICATION),
            owningTestSuite = "CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest"
        ),
        QaScreenContract(
            id = "growth",
            kind = QaContractKind.ROUTE,
            titleAnchor = "Growth",
            subtitleAnchor = "Domains, systems & life hubs",
            requiredControls = listOf(
                QaControlSpec("Atlas & Systems", "Tab", "Growth pillar"),
                QaControlSpec("Goals & Studio", "Tab", "Growth pillar"),
                QaControlSpec("Learn & Library", "Tab", "Growth pillar"),
                QaControlSpec("Body & Care", "Tab", "Growth pillar"),
                QaControlSpec("Back to ", "Button", "ContentDescription prefix")
            ),
            expectedNavDestinations = listOf("plan", "learn", "vault", "you"),
            stateAndPersistenceExpectations = "All 14 GrowthHubs preserve active hub selection across recreate() and save edits to Room.",
            edgeStateBehavior = "Unknown extra_open_hub falls back cleanly to Domains without crash.",
            privacyAndDestructiveGuards = "Offline-first curated packs never overwrite user-created records.",
            owningLayers = listOf(QaVerificationLayer.ANDROID_INSTRUMENTATION, QaVerificationLayer.MODEL_EXPLORATION),
            owningTestSuite = "CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest"
        ),
        QaScreenContract(
            id = "insights",
            kind = QaContractKind.ROUTE,
            titleAnchor = "Insights",
            subtitleAnchor = "Progression, balance & adherence",
            requiredControls = listOf(
                QaControlSpec("Radar Balance", "Tab", "Insights tab"),
                QaControlSpec("28-Day Matrix", "Tab", "Insights tab"),
                QaControlSpec("Deep Analytics", "Tab", "Insights tab"),
                QaControlSpec("Backups", "Tab", "Insights tab")
            ),
            expectedNavDestinations = listOf("you", "settings", "today"),
            stateAndPersistenceExpectations = "Horizon filters (7D/14D/30D/90D) recompute deterministically from persisted history.",
            edgeStateBehavior = "Sparse history renders flat zero/baseline charts with honest copy.",
            privacyAndDestructiveGuards = "Exports require explicit user selection via SAF document picker.",
            owningLayers = listOf(QaVerificationLayer.ANDROID_INSTRUMENTATION, QaVerificationLayer.VISUAL_VERIFICATION, QaVerificationLayer.UNIT_DOMAIN),
            owningTestSuite = "CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest"
        ),
        QaScreenContract(
            id = "reflect",
            kind = QaContractKind.ROUTE,
            titleAnchor = "Reflect & Journal",
            subtitleAnchor = "Daily notes, reviews & mood",
            requiredControls = listOf(
                QaControlSpec("Journal", "Tab", "Reflect domain tab"),
                QaControlSpec("Reviews", "Tab", "Reflect domain tab"),
                QaControlSpec("Virtues", "Tab", "Reflect domain tab"),
                QaControlSpec("Recall Deck", "Tab", "Reflect domain tab"),
                QaControlSpec("Kindness", "Tab", "Reflect domain tab")
            ),
            expectedNavDestinations = listOf("vault", "today"),
            stateAndPersistenceExpectations = "Journal entries and reviews persist encrypted at rest across cold relaunch.",
            edgeStateBehavior = "Empty journal shows guided prompt; locked app blocks all entry previews.",
            privacyAndDestructiveGuards = "Zero raw reflection text in logs, analytics, or clipboard reports.",
            owningLayers = listOf(QaVerificationLayer.ANDROID_INSTRUMENTATION, QaVerificationLayer.UNIT_DOMAIN),
            owningTestSuite = "CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest"
        ),
        QaScreenContract(
            id = "urge",
            kind = QaContractKind.ROUTE,
            titleAnchor = "Urge Surfing",
            subtitleAnchor = "Wave timer & calm recovery",
            requiredControls = listOf(
                QaControlSpec("Wave & Breathe", "Tab", "Urge tab"),
                QaControlSpec("Mindful Log", "Tab", "Urge tab"),
                QaControlSpec("Anti-Goals & Stats", "Tab", "Urge tab")
            ),
            expectedNavDestinations = listOf("today", "reflect"),
            stateAndPersistenceExpectations = "Logged triggers, completed wave timers, and anti-goal updates survive cold relaunch.",
            edgeStateBehavior = "Timer cleanup safe on configuration change/back navigation without leaked coroutines.",
            privacyAndDestructiveGuards = "Sensitive urge logs encrypted with app vault; never emitted to diagnostics.",
            owningLayers = listOf(QaVerificationLayer.ANDROID_INSTRUMENTATION, QaVerificationLayer.COMPOSE_ROBOLECTRIC),
            owningTestSuite = "CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest"
        ),
        QaScreenContract(
            id = "settings",
            kind = QaContractKind.ROUTE,
            titleAnchor = "Settings",
            subtitleAnchor = "Themes, security & backups",
            requiredControls = listOf(
                QaControlSpec("Profile", "Tab", "Settings tab"),
                QaControlSpec("Resilience", "Tab", "Settings tab"),
                QaControlSpec("Appearance", "Tab", "Settings tab"),
                QaControlSpec("Alarms", "Tab", "Settings tab"),
                QaControlSpec("Data & Privacy", "Tab", "Settings tab"),
                QaControlSpec("Self-Test", "Tab", "Settings tab"),
                QaControlSpec("About", "Tab", "Settings tab")
            ),
            expectedNavDestinations = listOf("you", "today", "reminders"),
            stateAndPersistenceExpectations = "Theme, PIN lock, font scale, and backup settings persist across DataStore/Room and recreate().",
            edgeStateBehavior = "Missing gallery/document picker handled gracefully without ActivityNotFoundException.",
            privacyAndDestructiveGuards = "Backup export encrypts with passphrase; destructive reset requires explicit confirmation.",
            owningLayers = listOf(QaVerificationLayer.ANDROID_INSTRUMENTATION, QaVerificationLayer.ON_DEVICE_SELF_INSPECTION, QaVerificationLayer.UNIT_DOMAIN),
            owningTestSuite = "CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest"
        ),
        QaScreenContract(
            id = "reminders",
            kind = QaContractKind.ROUTE,
            titleAnchor = "Alarms & Reminders",
            subtitleAnchor = "Schedules & alarm reliability",
            requiredControls = listOf(
                QaControlSpec("Adaptive", "Tab", "Reminders tab"),
                QaControlSpec("Alarms", "Tab", "Reminders tab"),
                QaControlSpec("Health Check", "Tab", "Reminders tab"),
                QaControlSpec("Future Plans", "Tab", "Reminders tab")
            ),
            expectedNavDestinations = listOf("settings", "timeblocking", "today"),
            stateAndPersistenceExpectations = "Alarm definitions mirror to Room alarm_instances and Direct Boot snapshot.",
            edgeStateBehavior = "Denied POST_NOTIFICATIONS or exact-alarm permission surfaces honest remediation CTA without fake pass.",
            privacyAndDestructiveGuards = "Hard-alarm invariants preserved; zero silent cancellation of active alarms.",
            owningLayers = listOf(QaVerificationLayer.ANDROID_INSTRUMENTATION, QaVerificationLayer.ON_DEVICE_SELF_INSPECTION, QaVerificationLayer.UNIT_DOMAIN),
            owningTestSuite = "CairnPinAlarmsAndWorkersInstrumentationTest"
        ),
        QaScreenContract(
            id = "ai_hub",
            kind = QaContractKind.ROUTE,
            titleAnchor = "AI Co-Pilot",
            subtitleAnchor = "BYOK agent harness & local tools",
            requiredControls = listOf(
                QaControlSpec("Agent", "Tab", "AI Hub tab"),
                QaControlSpec("Squads", "Tab", "AI Hub tab"),
                QaControlSpec("Connect", "Tab", "AI Hub tab"),
                QaControlSpec("MCP Tools", "Tab", "AI Hub tab"),
                QaControlSpec("Queue", "Tab", "AI Hub tab")
            ),
            expectedNavDestinations = listOf("you", "plugins", "today"),
            stateAndPersistenceExpectations = "Provider selection and autonomy mode persist securely; provider model lists never leak across providers.",
            edgeStateBehavior = "Offline/no-API-key mode remains usable with clear setup notice and zero crashes.",
            privacyAndDestructiveGuards = "API keys stored in encrypted vault only; never printed in UI logs or QA reports.",
            owningLayers = listOf(QaVerificationLayer.ANDROID_INSTRUMENTATION, QaVerificationLayer.UNIT_DOMAIN, QaVerificationLayer.MODEL_EXPLORATION),
            owningTestSuite = "CairnAggressiveEmulatorChaosInstrumentationTest"
        ),
        QaScreenContract(
            id = "plugins",
            kind = QaContractKind.ROUTE,
            titleAnchor = "Plugins & Add-ons",
            subtitleAnchor = "Offline declarative bundles",
            requiredControls = listOf(
                QaControlSpec("Installed", "Tab", "Plugins tab"),
                QaControlSpec("Discover", "Tab", "Plugins tab"),
                QaControlSpec("Permissions", "Tab", "Plugins tab"),
                QaControlSpec("MCP Bridges", "Tab", "Plugins tab")
            ),
            expectedNavDestinations = listOf("plugin_editor", "plugin_detail", "ai_hub", "you"),
            stateAndPersistenceExpectations = "Installed declarative plugin state persists across cold relaunch.",
            edgeStateBehavior = "Malformed bundle imports rejected safely with bounded ZIP/JSON validation.",
            privacyAndDestructiveGuards = "Plugins run isolated offline without arbitrary script execution.",
            owningLayers = listOf(QaVerificationLayer.ANDROID_INSTRUMENTATION, QaVerificationLayer.UNIT_DOMAIN),
            owningTestSuite = "CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest"
        ),
        QaScreenContract(
            id = "plugin_editor",
            kind = QaContractKind.ROUTE,
            titleAnchor = "Visual Plugin Builder",
            subtitleAnchor = "Drag-and-drop declarative studio",
            requiredControls = listOf(
                QaControlSpec("Canvas", "Tab", "Studio pane"),
                QaControlSpec("Palette", "Tab", "Studio pane"),
                QaControlSpec("Inspect", "Tab", "Studio pane"),
                QaControlSpec("Preview", "Tab", "Studio pane"),
                QaControlSpec("Code", "Tab", "Studio pane"),
                QaControlSpec("Templates", "Button", "Opens studio template dialog")
            ),
            expectedNavDestinations = listOf("plugins", "plugin_detail"),
            stateAndPersistenceExpectations = "Blueprint edits and schema validation state survive pane switching without losing draft.",
            edgeStateBehavior = "Invalid JSON schema surfaces inline error without crashing Preview pane.",
            privacyAndDestructiveGuards = "Declarative AST only; no arbitrary code evaluation.",
            owningLayers = listOf(QaVerificationLayer.ANDROID_INSTRUMENTATION, QaVerificationLayer.COMPOSE_ROBOLECTRIC),
            owningTestSuite = "CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest"
        ),
        QaScreenContract(
            id = "plugin_detail",
            kind = QaContractKind.ROUTE,
            titleAnchor = "Plugin Runner",
            subtitleAnchor = "Isolated offline execution",
            requiredControls = listOf(
                QaControlSpec("Back to ", "Button", "ContentDescription prefix")
            ),
            expectedNavDestinations = listOf("plugins", "plugin_editor"),
            stateAndPersistenceExpectations = "Plugin execution state persists only inside scoped plugin storage.",
            edgeStateBehavior = "Missing/deleted plugin ID renders honest empty/fallback card without crash.",
            privacyAndDestructiveGuards = "Strict capability permission gating; never accesses private journal keys.",
            owningLayers = listOf(QaVerificationLayer.ANDROID_INSTRUMENTATION, QaVerificationLayer.MODEL_EXPLORATION),
            owningTestSuite = "CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest"
        )
    )

    val GROWTH_HUB_CONTRACTS: List<QaScreenContract> = listOf(
        hubContract("domains", "Domains & Skills", "16 life domains & skill tracks", "Learn & Library"),
        hubContract("systems", "Life Systems", "Recurring systems & anchors", "Atlas & Systems"),
        hubContract("things_learned", "Things I Learned", "Structured learning archive", "Learn & Library"),
        hubContract("roadmap", "Roadmap", "Long-range goals & milestones", "Goals & Studio"),
        hubContract("mindmap", "Mind Map", "Connected concept hierarchy", "Atlas & Systems"),
        hubContract("body", "Calisthenics & Body", "Training splits, routines & fuel", "Body & Care"),
        hubContract("studio", "Transformation Studio", "Seasonal cycles & commitments", "Goals & Studio"),
        hubContract("lab", "Progression Lab", "Experiments & target tuning", "Goals & Studio"),
        hubContract("recall", "Feynman Recall", "Active recall & explanation cards", "Learn & Library"),
        hubContract("library", "Library", "Courses, books, videos & notes", "Learn & Library"),
        hubContract("exploration", "Explorations", "Curiosity pilots & research questions", "Learn & Library"),
        hubContract("compounding", "Compounding", "Multi-week momentum curves", "Atlas & Systems"),
        hubContract("virtues", "Franklin Virtues", "Character reflection tracker", "Body & Care"),
        hubContract("life_atlas", "Life Atlas", "Visual life workspace & links", "Atlas & Systems")
    )

    private fun hubContract(
        id: String,
        titleAnchor: String,
        subtitleAnchor: String,
        pillarTab: String
    ): QaScreenContract = QaScreenContract(
        id = id,
        kind = QaContractKind.GROWTH_HUB,
        titleAnchor = titleAnchor,
        subtitleAnchor = subtitleAnchor,
        requiredControls = listOf(
            QaControlSpec("Back to ", "Button", "ContentDescription prefix"),
            QaControlSpec(pillarTab, "Tab", "Parent Growth pillar tab")
        ),
        expectedNavDestinations = listOf("growth", "plan", "learn", "vault", "you"),
        stateAndPersistenceExpectations = "Hub edits commit to Room vault and restore active hub '$id' across recreate().",
        edgeStateBehavior = "Empty hub items display guided starter prompt with zero layout collapse or NaN values.",
        privacyAndDestructiveGuards = "No destructive wipe without confirmation; offline-first curated items preserved.",
        owningLayers = listOf(
            QaVerificationLayer.ANDROID_INSTRUMENTATION,
            QaVerificationLayer.MODEL_EXPLORATION,
            QaVerificationLayer.COMPOSE_ROBOLECTRIC
        ),
        owningTestSuite = "CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest"
    )

    val ALL_CONTRACTS: List<QaScreenContract>
        get() = ROUTE_CONTRACTS + GROWTH_HUB_CONTRACTS

    fun contractForRoute(routeId: String): QaScreenContract? =
        ROUTE_CONTRACTS.firstOrNull { it.id == routeId }

    fun contractForHub(hubId: String): QaScreenContract? =
        GROWTH_HUB_CONTRACTS.firstOrNull { it.id == hubId }

    /**
     * Checks contract registry parity against actual SanctuaryRoute and GrowthHub enum IDs.
     * Fails loudly if any route or hub lacks a contract or has blank required fields.
     */
    fun validateCompleteness(
        expectedRouteIds: Collection<String>,
        expectedHubIds: Collection<String>
    ): QaContractCompletenessReport {
        val expectedRoutes = expectedRouteIds.toSet()
        val expectedHubs = expectedHubIds.toSet()
        val actualRoutes = ROUTE_CONTRACTS.map { it.id }.toSet()
        val actualHubs = GROWTH_HUB_CONTRACTS.map { it.id }.toSet()

        val invalid = mutableListOf<String>()
        ALL_CONTRACTS.forEach { c ->
            if (c.id.isBlank()) invalid += "blank_id"
            if (c.titleAnchor.isBlank()) invalid += "${c.id}:blank_titleAnchor"
            if (c.requiredControls.isEmpty()) invalid += "${c.id}:empty_requiredControls"
            if (c.requiredControls.any { it.label.isBlank() || it.role.isBlank() }) {
                invalid += "${c.id}:blank_control_spec"
            }
            if (c.stateAndPersistenceExpectations.isBlank()) invalid += "${c.id}:blank_persistence"
            if (c.edgeStateBehavior.isBlank()) invalid += "${c.id}:blank_edgeState"
            if (c.privacyAndDestructiveGuards.isBlank()) invalid += "${c.id}:blank_privacy"
            if (c.owningLayers.isEmpty()) invalid += "${c.id}:empty_layers"
            if (c.owningTestSuite.isBlank()) invalid += "${c.id}:blank_suite"
        }

        return QaContractCompletenessReport(
            routeContracts = ROUTE_CONTRACTS.size,
            expectedRoutes = expectedRoutes.size,
            hubContracts = GROWTH_HUB_CONTRACTS.size,
            expectedHubs = expectedHubs.size,
            missingRoutes = (expectedRoutes - actualRoutes).sorted(),
            extraRoutes = (actualRoutes - expectedRoutes).sorted(),
            missingHubs = (expectedHubs - actualHubs).sorted(),
            extraHubs = (actualHubs - expectedHubs).sorted(),
            invalidContracts = invalid.sorted()
        )
    }

    /**
     * Never returns CLEAN when zero checks were executed or when any check is failed,
     * blocked, not-run, or inconclusive.
     */
    fun classifyRunVerdict(counts: QaLayerCounts): String = when {
        counts.executed == 0 -> "NOT_EXECUTED"
        counts.failed > 0 -> "FAIL"
        counts.blocked > 0 || counts.notRun > 0 -> "INCOMPLETE_BLOCKED"
        counts.inconclusive > 0 -> "INCONCLUSIVE"
        else -> "PASS"
    }
}
