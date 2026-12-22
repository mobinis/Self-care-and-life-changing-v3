package com.selfcarehero.nativeapp.plugins

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.Instant
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Cairn Declarative Plugin Platform v2 — Validator, Permission Broker, Workflow/Calculation Runtime,
 * Scoped Cairn Data Bridge, Multi-Screen Templates & Isolated Persistent Store.
 */
object PluginWorkspaceV2Json {
    val strict: Json = Json {
        ignoreUnknownKeys = false
        encodeDefaults = true
        prettyPrint = true
        isLenient = false
    }

    val tolerant: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
        isLenient = false
    }

    val json: Json = strict
}

object PluginWorkspacePermissionBroker {
    val hardDeniedCapabilityPrefixes: List<String> = listOf(
        "journal_private",
        "cairn.read.journal",
        "cairn.write.journal",
        "pin_security",
        "cairn.security",
        "credentials",
        "alarm_internals",
        "cairn.alarm",
        "direct_boot",
        "room_raw",
        "network",
        "shell",
        "code_exec",
        "webview",
        "dex",
        "jar",
        "native_lib",
        "host."
    )

    fun isHardDenied(capabilityId: String): Boolean {
        val clean = capabilityId.trim().lowercase()
        if (clean.isBlank()) return true
        if (PluginWorkspaceCapability.fromId(clean) != null) return false
        return hardDeniedCapabilityPrefixes.any { prefix ->
            clean == prefix || clean.startsWith(prefix) || clean.contains(prefix)
        } || PluginWorkspaceCapability.fromId(clean) == null
    }

    fun filterSafeGrants(
        pkg: PluginWorkspaceV2Package,
        userApproved: Collection<String>
    ): List<String> {
        val declared = pkg.requestedCapabilities.toSet()
        return userApproved
            .map { it.trim() }
            .filter { cap ->
                PluginWorkspaceCapability.fromId(cap) != null &&
                    !isHardDenied(cap) &&
                    cap in declared
            }
            .distinct()
    }

    fun isAuthorized(
        pkg: PluginWorkspaceV2Package?,
        grantedCapabilities: Set<String>,
        requiredCapability: String
    ): Boolean {
        if (isHardDenied(requiredCapability)) return false
        if (pkg != null && requiredCapability !in pkg.requestedCapabilities) return false
        return requiredCapability in grantedCapabilities
    }

    fun isAuthorized(
        grantedCapabilities: Set<String>,
        requiredCapability: String
    ): Pair<Boolean, String> {
        if (isHardDenied(requiredCapability)) {
            return false to "Permission '$requiredCapability' is blocked by Cairn safety policy."
        }
        return if (requiredCapability in grantedCapabilities) {
            true to "Authorized"
        } else {
            false to "Plugin does not have '$requiredCapability' permission granted."
        }
    }

    fun computePermissionDiff(
        existing: InstalledPluginWorkspaceV2?,
        incoming: PluginWorkspaceV2Package
    ): PluginPermissionDiff {
        val prevSet = existing?.grantedCapabilities?.toSet().orEmpty()
        val incomingClean = incoming.requestedCapabilities.distinct()
        val hardDenied = incomingClean.filter { isHardDenied(it) }
        val allowedIncoming = incomingClean.filterNot { isHardDenied(it) }
        val added = allowedIncoming.filter { it !in prevSet }
        val unchanged = allowedIncoming.filter { it in prevSet }
        val removed = prevSet.filter { it !in allowedIncoming }
        return PluginPermissionDiff(
            pluginId = incoming.pluginId,
            isUpdate = existing != null,
            previousVersion = existing?.version,
            incomingVersion = incoming.version,
            addedCapabilities = added,
            unchangedCapabilities = unchanged,
            removedCapabilities = removed,
            hardDeniedCapabilities = hardDenied
        )
    }

    /**
     * Scoped, deny-by-default projection of Cairn areas for a plugin.
     * Private journal text, PIN hashes, credentials, and phone alarm internals are NEVER exposed here.
     */
    fun buildScopedCairnSnapshot(
        appState: AppState,
        pkg: PluginWorkspaceV2Package? = null,
        grantedCapabilities: Set<String>
    ): ScopedCairnSnapshotForPlugin {
        val goals = if (isAuthorized(pkg, grantedCapabilities, PluginWorkspaceCapability.CAIRN_READ_GOALS.id)) {
            appState.connectedGoals.orEmpty().take(50).map { g ->
                ScopedCairnEntityOption(
                    area = "goals",
                    entityId = g.id,
                    title = g.title,
                    subtitle = "${g.priority} · ${g.status}"
                )
            }
        } else emptyList()

        val timeBlocks = if (isAuthorized(pkg, grantedCapabilities, PluginWorkspaceCapability.CAIRN_READ_TASKS_TIMEBLOCKS.id)) {
            appState.timeBlocks.orEmpty().filter { it.status != "retired" && it.status != "cancelled" }.take(60).map { b ->
                ScopedCairnEntityOption(
                    area = "tasks_timeblocks",
                    entityId = b.id,
                    title = b.title,
                    subtitle = "${b.date} ${b.scheduledTime} · ${b.estimatedDurationMinutes}m"
                )
            }
        } else emptyList()

        val habits = if (isAuthorized(pkg, grantedCapabilities, PluginWorkspaceCapability.CAIRN_READ_HABITS_ROUTINES.id)) {
            val habitNodes = appState.nodes.filter { it.p != "0" && it.isArchived != true }.take(50).map { h ->
                ScopedCairnEntityOption(
                    area = "habits_routines",
                    entityId = h.id,
                    title = h.n,
                    subtitle = "Habit · target ${h.g}/day"
                )
            }
            val systems = appState.systems.orEmpty().filter { it.status == "active" }.take(20).map { sys ->
                ScopedCairnEntityOption(
                    area = "habits_routines",
                    entityId = sys.id,
                    title = sys.name,
                    subtitle = "Life System · ${sys.preferredTime} · ${sys.practiceIds.size} practices"
                )
            }
            habitNodes + systems
        } else emptyList()

        val learning = if (isAuthorized(pkg, grantedCapabilities, PluginWorkspaceCapability.CAIRN_READ_LEARNING.id)) {
            val topics = appState.st.take(30).map { t ->
                ScopedCairnEntityOption(
                    area = "learning",
                    entityId = t.id,
                    title = t.n,
                    subtitle = "Study Topic · stage ${t.ph}"
                )
            }
            val learned = appState.learnedItems.orEmpty().take(30).map { l ->
                ScopedCairnEntityOption(
                    area = "learning",
                    entityId = l.id,
                    title = l.title,
                    subtitle = "Learned · ${l.masteryLevel}${if (l.nextReviewDate.isNotBlank()) " · due ${l.nextReviewDate}" else ""}"
                )
            }
            val stack = appState.learnStack.take(20).map { s ->
                ScopedCairnEntityOption(
                    area = "learning",
                    entityId = s.id,
                    title = s.title,
                    subtitle = "Learn Stack · ${s.learnedDate.ifBlank { s.category }}"
                )
            }
            (topics + learned + stack).distinctBy { it.entityId }
        } else emptyList()

        val reminders = if (isAuthorized(pkg, grantedCapabilities, PluginWorkspaceCapability.CAIRN_READ_REMINDERS_SUMMARY.id)) {
            appState.rm.filter { it.active != false }.take(30).map { a ->
                ScopedCairnEntityOption(
                    area = "reminders",
                    entityId = a.id,
                    title = a.n,
                    subtitle = "${a.tm} · reminder"
                )
            }
        } else emptyList()

        val insights = if (isAuthorized(pkg, grantedCapabilities, PluginWorkspaceCapability.CAIRN_READ_INSIGHTS_SUMMARY.id)) {
            val prog = XpAndStreakEngine.computeProgression(appState.ev)
            mapOf(
                "cairn.insights.level" to prog.level.toString(),
                "cairn.insights.totalXp" to prog.totalXp.toString(),
                "cairn.insights.streakDays" to appState.dailyThreeStreak.cur.toString(),
                "cairn.insights.goalsCount" to appState.connectedGoals.orEmpty().size.toString(),
                "cairn.insights.activeSystemsCount" to appState.systems.orEmpty().count { it.status == "active" }.toString()
            )
        } else emptyMap()

        return ScopedCairnSnapshotForPlugin(
            goals = goals,
            tasksAndTimeBlocks = timeBlocks,
            habitsAndRoutines = habits,
            learningRecords = learning,
            remindersSummary = reminders,
            insightsMetrics = insights
        )
    }
}

object PluginWorkspaceV2Validator {
    const val MAX_PACKAGE_BYTES = 512 * 1024
    const val MAX_SCREENS = 12
    const val MAX_BLOCKS_PER_SCREEN = 32
    const val MAX_COLLECTIONS = 12
    const val MAX_WORKFLOWS = 24
    const val MAX_WORKFLOW_STEPS = 64
    const val MAX_BRANCH_DEPTH = 8
    const val MAX_RECORDS_PER_COLLECTION = 2000

    private val pluginIdRegex = Regex("^[a-z0-9][a-z0-9._-]{2,63}$")
    private val keyRegex = Regex("^[a-zA-Z][a-zA-Z0-9_]{0,47}$")
    private val extraCodePatterns = listOf(
        Regex("\\bDexClassLoader\\b"),
        Regex("\\bPathClassLoader\\b"),
        Regex("\\beval\\s*\\("),
        Regex("\\bFunction\\s*\\("),
        Regex("\\.(apk|dex|jar|so|sh|exe)\\b", RegexOption.IGNORE_CASE),
        Regex("\\bimport\\s+(kotlin|java|android)\\."),
        Regex("\\bfun\\s+main\\s*\\(")
    )

    fun computePackageSha256(pkg: PluginWorkspaceV2Package): String {
        val canonical = PluginWorkspaceV2Json.strict.encodeToString(pkg.copy(packageSha256 = ""))
        val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(Locale.ROOT, it) }
    }

    fun validate(pkg: PluginWorkspaceV2Package): PluginWorkspaceValidationReport {
        val issues = mutableListOf<PlainLanguageValidationIssue>()

        val serialized = runCatching {
            PluginWorkspaceV2Json.strict.encodeToString(pkg.copy(packageSha256 = ""))
        }.getOrElse {
            issues += PlainLanguageValidationIssue(
                severity = "error",
                location = "Package",
                headline = "Plugin data could not be serialized cleanly.",
                fixHint = "Check for corrupted fields or re-export the plugin."
            )
            return PluginWorkspaceValidationReport(false, issues, "")
        }

        if (serialized.toByteArray(Charsets.UTF_8).size > MAX_PACKAGE_BYTES) {
            issues += PlainLanguageValidationIssue(
                severity = "error",
                location = "Package Size",
                headline = "This plugin is larger than the 512 KB safety limit.",
                fixHint = "Reduce extra text or split very large content into separate collections."
            )
        }

        // Security scan: block scripts, executable code, WebView, network URLs, shell/reflection
        val allBlockedPatterns = ProtectedBoundaryRegistry.forbiddenContentPatterns + extraCodePatterns
        allBlockedPatterns.firstOrNull { it.containsMatchIn(serialized) }?.let { matched ->
            issues += PlainLanguageValidationIssue(
                severity = "error",
                location = "Security Check",
                headline = "Blocked unsafe executable, script, or external URL content.",
                fixHint = "Cairn plugins are purely declarative and offline. Remove scripts, URLs, or code patterns (${matched.pattern})."
            )
        }

        if (!pluginIdRegex.matches(pkg.pluginId.trim())) {
            issues += PlainLanguageValidationIssue(
                severity = "error",
                location = "Identity",
                headline = "Plugin ID '${pkg.pluginId}' is invalid.",
                fixHint = "Use 3–64 lowercase letters, numbers, dots, underscores, or hyphens (for example: my.study.workspace)."
            )
        }
        if (pkg.name.trim().length < 2) {
            issues += PlainLanguageValidationIssue(
                severity = "error",
                location = "Identity",
                headline = "Give your plugin a clear name.",
                fixHint = "Enter a workspace name of at least 2 characters."
            )
        }
        if (pkg.versionCode < 1) {
            issues += PlainLanguageValidationIssue(
                severity = "error",
                location = "Version",
                headline = "Version number must be 1 or higher.",
                fixHint = "Set versionCode to 1 for a new plugin, or increment it on updates."
            )
        }

        // Capability check
        pkg.requestedCapabilities.forEach { cap ->
            if (PluginWorkspacePermissionBroker.isHardDenied(cap)) {
                issues += PlainLanguageValidationIssue(
                    severity = "error",
                    location = "Permissions",
                    headline = "Permission '$cap' is not allowed.",
                    fixHint = "Remove unsupported or restricted permissions. Private journals, PIN security, phone alarms, network, and code execution are always blocked."
                )
            }
        }

        // Placements check
        if (pkg.placements.isEmpty()) {
            issues += PlainLanguageValidationIssue(
                severity = "warning",
                location = "Placement",
                headline = "No placement chosen yet.",
                fixHint = "Enable at least 'Own Full Screen' so you can easily open this workspace."
            )
        } else {
            pkg.placements.forEach { p ->
                if (PluginPlacementOption.fromId(p) == null) {
                    issues += PlainLanguageValidationIssue(
                        severity = "error",
                        location = "Placement",
                        headline = "Unknown placement '$p'.",
                        fixHint = "Choose from Own Full Screen, Today Card, Navigation Pin, Quick Action, or Deep Link."
                    )
                }
            }
        }

        // Collections check
        if (pkg.collections.size > MAX_COLLECTIONS) {
            issues += PlainLanguageValidationIssue(
                severity = "error",
                location = "Data Collections",
                headline = "Too many data collections (max $MAX_COLLECTIONS).",
                fixHint = "Combine related collections so your workspace stays fast and easy to manage."
            )
        }
        val collectionIds = mutableSetOf<String>()
        pkg.collections.forEach { col ->
            if (!keyRegex.matches(col.id)) {
                issues += PlainLanguageValidationIssue(
                    severity = "error",
                    location = "Collection '${col.name.ifBlank { col.id }}'",
                    headline = "Collection ID '${col.id}' must start with a letter and use letters, numbers, or underscores.",
                    fixHint = "Rename the collection key to something simple like study_sessions."
                )
            } else if (!collectionIds.add(col.id)) {
                issues += PlainLanguageValidationIssue(
                    severity = "error",
                    location = "Collection '${col.id}'",
                    headline = "Duplicate collection ID '${col.id}'.",
                    fixHint = "Give each data collection a unique ID."
                )
            }
            val fieldKeys = mutableSetOf<String>()
            col.fields.forEach { f ->
                if (!keyRegex.matches(f.key)) {
                    issues += PlainLanguageValidationIssue(
                        severity = "error",
                        location = "Collection '${col.name}' · Field '${f.label}'",
                        headline = "Field key '${f.key}' has invalid characters.",
                        fixHint = "Use letters, numbers, and underscores only (for example: duration_minutes)."
                    )
                } else if (!fieldKeys.add(f.key)) {
                    issues += PlainLanguageValidationIssue(
                        severity = "error",
                        location = "Collection '${col.name}'",
                        headline = "Duplicate field '${f.key}'.",
                        fixHint = "Give every field in a collection a unique key."
                    )
                }
                if (WorkspaceFieldType.fromId(f.type) == null) {
                    issues += PlainLanguageValidationIssue(
                        severity = "error",
                        location = "Collection '${col.name}' · Field '${f.label}'",
                        headline = "Unsupported field type '${f.type}'.",
                        fixHint = "Pick one of Cairn's supported field types (Text, Number, Choice, Date, Duration, Rating, or Link)."
                    )
                }
                if (f.type == WorkspaceFieldType.CHOICE.id && f.options.isEmpty()) {
                    issues += PlainLanguageValidationIssue(
                        severity = "error",
                        location = "Collection '${col.name}' · Field '${f.label}'",
                        headline = "Choice field '${f.label}' has no options.",
                        fixHint = "Add at least one choice option."
                    )
                }
            }
        }

        // Cross-check relation targets
        pkg.collections.forEach { col ->
            col.fields.forEach { f ->
                if (f.type == WorkspaceFieldType.RELATION_COLLECTION.id) {
                    val target = f.targetCollectionId.orEmpty()
                    if (target !in collectionIds) {
                        issues += PlainLanguageValidationIssue(
                            severity = "error",
                            location = "Collection '${col.name}' · Field '${f.label}'",
                            headline = "Link target collection '$target' does not exist.",
                            fixHint = "Select an existing collection inside this plugin."
                        )
                    }
                }
                if (f.type == WorkspaceFieldType.RELATION_CAIRN.id) {
                    val neededCap = requiredReadCapForArea(f.targetCairnArea.orEmpty())
                    if (neededCap == null) {
                        issues += PlainLanguageValidationIssue(
                            severity = "error",
                            location = "Collection '${col.name}' · Field '${f.label}'",
                            headline = "Unsupported Cairn area '${f.targetCairnArea}'.",
                            fixHint = "Link to Goals, Tasks & Time Blocks, Habits & Routines, Learning, or Reminders."
                        )
                    } else if (neededCap !in pkg.requestedCapabilities) {
                        issues += PlainLanguageValidationIssue(
                            severity = "warning",
                            location = "Collection '${col.name}' · Field '${f.label}'",
                            headline = "Field '${f.label}' links to Cairn ${f.targetCairnArea}, which needs permission '$neededCap'.",
                            fixHint = "Add '$neededCap' under Placement & Access so the picker can load your items."
                        )
                    }
                }
            }
        }

        // Screens check
        if (pkg.screens.isEmpty()) {
            issues += PlainLanguageValidationIssue(
                severity = "error",
                location = "Screens",
                headline = "Your plugin needs at least one screen.",
                fixHint = "Add a Dashboard or Form screen on the Screens tab."
            )
        } else if (pkg.screens.size > MAX_SCREENS) {
            issues += PlainLanguageValidationIssue(
                severity = "error",
                location = "Screens",
                headline = "Too many screens (max $MAX_SCREENS).",
                fixHint = "Keep your workspace focused to 12 or fewer screens."
            )
        }
        val screenIds = pkg.screens.map { it.id }.toSet()
        val workflowIds = pkg.workflows.map { it.id }.toSet()

        pkg.screens.forEach { scr ->
            if (scr.blocks.size > MAX_BLOCKS_PER_SCREEN) {
                issues += PlainLanguageValidationIssue(
                    severity = "error",
                    location = "Screen '${scr.title}'",
                    headline = "Too many blocks on '${scr.title}' (max $MAX_BLOCKS_PER_SCREEN).",
                    fixHint = "Split extra blocks onto a second screen.",
                    screenId = scr.id
                )
            }
            scr.blocks.forEach { blk ->
                if (WorkspaceBlockType.fromId(blk.type) == null) {
                    issues += PlainLanguageValidationIssue(
                        severity = "error",
                        location = "Screen '${scr.title}' · Block '${blk.title}'",
                        headline = "Unsupported block type '${blk.type}'.",
                        fixHint = "Replace this block with a supported Cairn visual block.",
                        screenId = scr.id
                    )
                }
                if (blk.type == WorkspaceBlockType.NAV_LINK.id && blk.targetScreenId.isNotBlank() && blk.targetScreenId !in screenIds) {
                    issues += PlainLanguageValidationIssue(
                        severity = "error",
                        location = "Screen '${scr.title}' · Button '${blk.title}'",
                        headline = "Screen link points to missing screen '${blk.targetScreenId}'.",
                        fixHint = "Choose an existing screen as the destination.",
                        screenId = scr.id
                    )
                }
                if (blk.type in setOf(WorkspaceBlockType.FORM.id, WorkspaceBlockType.RECORD_LIST.id) &&
                    blk.collectionId.isNotBlank() &&
                    blk.collectionId !in collectionIds
                ) {
                    issues += PlainLanguageValidationIssue(
                        severity = "error",
                        location = "Screen '${scr.title}' · Block '${blk.title}'",
                        headline = "Block uses missing collection '${blk.collectionId}'.",
                        fixHint = "Pick an existing collection on the Data & Links tab.",
                        screenId = scr.id
                    )
                }
                if (blk.workflowId.isNotBlank() && blk.workflowId !in workflowIds) {
                    issues += PlainLanguageValidationIssue(
                        severity = "error",
                        location = "Screen '${scr.title}' · Block '${blk.title}'",
                        headline = "Block triggers missing workflow '${blk.workflowId}'.",
                        fixHint = "Connect an existing workflow or clear the workflow field.",
                        screenId = scr.id
                    )
                }
            }
        }

        // Workflows check
        if (pkg.workflows.size > MAX_WORKFLOWS) {
            issues += PlainLanguageValidationIssue(
                severity = "error",
                location = "Workflows",
                headline = "Too many workflows (max $MAX_WORKFLOWS).",
                fixHint = "Consolidate similar workflows."
            )
        }
        pkg.workflows.forEach { wf ->
            val stepCount = countSteps(wf.steps, depth = 1, issues = issues, wfName = wf.name, screenIds = screenIds, pkg = pkg)
            if (stepCount > MAX_WORKFLOW_STEPS) {
                issues += PlainLanguageValidationIssue(
                    severity = "error",
                    location = "Workflow '${wf.name}'",
                    headline = "Workflow has $stepCount steps (max $MAX_WORKFLOW_STEPS).",
                    fixHint = "Simplify or split this workflow so it stays fast and deterministic."
                )
            }
        }

        val hasErrors = issues.any { it.severity == "error" }
        val sha = if (!hasErrors) computePackageSha256(pkg) else ""
        return PluginWorkspaceValidationReport(
            valid = !hasErrors,
            issues = issues,
            packageSha256 = sha
        )
    }

    private fun countSteps(
        steps: List<WorkspaceWorkflowStep>,
        depth: Int,
        issues: MutableList<PlainLanguageValidationIssue>,
        wfName: String,
        screenIds: Set<String>,
        pkg: PluginWorkspaceV2Package
    ): Int {
        if (depth > MAX_BRANCH_DEPTH) {
            issues += PlainLanguageValidationIssue(
                severity = "error",
                location = "Workflow '$wfName'",
                headline = "Branches are nested more than $MAX_BRANCH_DEPTH levels deep.",
                fixHint = "Flatten nested if/else branches to keep workflows readable and fast."
            )
            return 0
        }
        var total = 0
        val allowedStepTypes = setOf(
            "condition_branch", "calculate", "aggregate", "set_variable",
            "save_record", "update_record", "delete_record",
            "navigate_screen", "cairn_action", "show_message"
        )
        steps.forEach { step ->
            total++
            if (step.type !in allowedStepTypes) {
                issues += PlainLanguageValidationIssue(
                    severity = "error",
                    location = "Workflow '$wfName'",
                    headline = "Unsupported workflow step '${step.type}'.",
                    fixHint = "Use a supported declarative step (Condition, Calculate, Aggregate, Save Record, Navigate, or Cairn Action)."
                )
            }
            if (step.type == "navigate_screen" && step.targetScreenId.isNotBlank() && step.targetScreenId !in screenIds) {
                issues += PlainLanguageValidationIssue(
                    severity = "error",
                    location = "Workflow '$wfName'",
                    headline = "Navigate step targets missing screen '${step.targetScreenId}'.",
                    fixHint = "Pick an existing screen in this workspace."
                )
            }
            if (step.type == "cairn_action") {
                val cap = step.cairnCapabilityRequired
                if (PluginWorkspacePermissionBroker.isHardDenied(cap)) {
                    issues += PlainLanguageValidationIssue(
                        severity = "error",
                        location = "Workflow '$wfName'",
                        headline = "Cairn action requires forbidden capability '$cap'.",
                        fixHint = "Only approved Cairn workspace capabilities are allowed."
                    )
                } else if (cap !in pkg.requestedCapabilities) {
                    issues += PlainLanguageValidationIssue(
                        severity = "warning",
                        location = "Workflow '$wfName'",
                        headline = "Cairn action uses '$cap', which is not yet requested by this plugin.",
                        fixHint = "Add '$cap' under Placement & Access so you can approve it at install time."
                    )
                }
            }
            if (step.thenSteps.isNotEmpty()) {
                total += countSteps(step.thenSteps, depth + 1, issues, wfName, screenIds, pkg)
            }
            if (step.elseSteps.isNotEmpty()) {
                total += countSteps(step.elseSteps, depth + 1, issues, wfName, screenIds, pkg)
            }
        }
        return total
    }

    fun requiredReadCapForArea(area: String): String? = when (area) {
        "goals" -> PluginWorkspaceCapability.CAIRN_READ_GOALS.id
        "tasks_timeblocks" -> PluginWorkspaceCapability.CAIRN_READ_TASKS_TIMEBLOCKS.id
        "habits_routines" -> PluginWorkspaceCapability.CAIRN_READ_HABITS_ROUTINES.id
        "learning" -> PluginWorkspaceCapability.CAIRN_READ_LEARNING.id
        "reminders" -> PluginWorkspaceCapability.CAIRN_READ_REMINDERS_SUMMARY.id
        else -> null
    }
}

object PluginWorkspaceV2Runtime {
    private const val MAX_EXEC_STEPS = 64
    private const val MAX_EXEC_MS = 200L
    private val templateRegex = Regex("\\{\\{\\s*([a-zA-Z0-9_.]+)\\s*\\}\\}")

    fun parseDeepLink(uri: String): Pair<String, String?>? {
        val clean = uri.trim()
        if (!clean.startsWith("plugin://")) return null
        val rest = clean.removePrefix("plugin://").trim('/')
        if (rest.isBlank()) return null
        val parts = rest.split('/', limit = 2)
        val pluginId = parts[0].trim()
        if (pluginId.isBlank()) return null
        val screenId = parts.getOrNull(1)?.trim()?.ifBlank { null }
        return pluginId to screenId
    }

    fun createInitialState(pkg: PluginWorkspaceV2Package, nowMs: Long = System.currentTimeMillis()): PluginWorkspaceRuntimeState {
        return PluginWorkspaceRuntimeState(
            pluginId = pkg.pluginId,
            activeScreenId = pkg.screens.firstOrNull()?.id ?: "dashboard",
            variables = pkg.variables.associate { it.key to it.defaultValue },
            recordsByCollection = pkg.collections.associate { it.id to emptyList() },
            updatedAtEpochMs = nowMs
        )
    }

    fun buildInitialState(
        pkg: PluginWorkspaceV2Package,
        nowMs: Long = System.currentTimeMillis()
    ): PluginWorkspaceRuntimeState = createInitialState(pkg, nowMs)

    /**
     * Clearly marked synthetic sample state for the Visual Builder's Live Preview.
     */
    fun buildSamplePreviewState(
        pkg: PluginWorkspaceV2Package,
        preset: String = "populated", // "populated" | "empty" | "denied"
        nowMs: Long = System.currentTimeMillis()
    ): PluginWorkspaceRuntimeState {
        val base = createInitialState(pkg, nowMs)
        if (preset == "empty") return base

        val today = DateTimeUtils.todayStr()
        val yesterday = runCatching { LocalDate.parse(today).minusDays(1).toString() }.getOrDefault(today)
        val sampleRecords = linkedMapOf<String, List<WorkspaceRecord>>()
        pkg.collections.forEach { col ->
            val rec1Fields = linkedMapOf<String, String>()
            val rec2Fields = linkedMapOf<String, String>()
            col.fields.forEach { f ->
                when (f.type) {
                    WorkspaceFieldType.CHOICE.id -> {
                        rec1Fields[f.key] = f.options.firstOrNull() ?: "General"
                        rec2Fields[f.key] = f.options.lastOrNull() ?: "General"
                    }
                    WorkspaceFieldType.DURATION_MINUTES.id -> {
                        rec1Fields[f.key] = "50"
                        rec2Fields[f.key] = "35"
                    }
                    WorkspaceFieldType.NUMBER.id -> {
                        rec1Fields[f.key] = "4"
                        rec2Fields[f.key] = "3"
                    }
                    WorkspaceFieldType.RATING.id -> {
                        rec1Fields[f.key] = "5"
                        rec2Fields[f.key] = "4"
                    }
                    WorkspaceFieldType.BOOLEAN.id -> {
                        rec1Fields[f.key] = "true"
                        rec2Fields[f.key] = "false"
                    }
                    WorkspaceFieldType.DATE.id -> {
                        rec1Fields[f.key] = today
                        rec2Fields[f.key] = yesterday
                    }
                    WorkspaceFieldType.RELATION_CAIRN.id -> {
                        rec1Fields[f.key] = "[Sample] Linked Cairn Item"
                        rec2Fields[f.key] = "[Sample] Linked Cairn Item"
                    }
                    else -> {
                        rec1Fields[f.key] = if (f.key == col.primaryDisplayField) "Sample ${col.name} #1" else "Sample note for preview"
                        rec2Fields[f.key] = if (f.key == col.primaryDisplayField) "Sample ${col.name} #2" else "Earlier sample entry"
                    }
                }
            }
            sampleRecords[col.id] = listOf(
                WorkspaceRecord("sample_${col.id}_1", col.id, rec1Fields, nowMs - 86_400_000L, nowMs - 86_400_000L),
                WorkspaceRecord("sample_${col.id}_2", col.id, rec2Fields, nowMs - 3_600_000L, nowMs - 3_600_000L)
            )
        }

        val populated = base.copy(recordsByCollection = sampleRecords)
        val granted = if (preset == "denied") emptySet() else pkg.requestedCapabilities.toSet()
        // Run screen_open workflows so KPI summaries and aggregations populate in live preview
        var state = populated
        pkg.workflows.filter { it.triggerType == "screen_open" }.forEach { wf ->
            state = executeWorkflow(pkg, wf.id, state, granted, emptyMap(), nowMs = nowMs).nextState
        }
        return state
    }

    fun resolveTemplate(
        template: String,
        variables: Map<String, String>,
        inputs: Map<String, String> = emptyMap(),
        cairnMetrics: Map<String, String> = emptyMap()
    ): String {
        if (!template.contains("{{")) return template
        return templateRegex.replace(template) { match ->
            val key = match.groupValues[1]
            when {
                key.startsWith("input.") -> inputs[key.removePrefix("input.")].orEmpty()
                cairnMetrics.containsKey(key) -> cairnMetrics[key].orEmpty()
                else -> variables[key].orEmpty()
            }
        }
    }

    fun interpolateTemplate(
        template: String,
        variables: Map<String, String>,
        inputs: Map<String, String> = emptyMap(),
        cairnMetrics: Map<String, String> = emptyMap()
    ): String = resolveTemplate(template, variables, inputs, cairnMetrics)

    fun evaluateCondition(
        expr: WorkspaceConditionExpr,
        variables: Map<String, String>,
        inputs: Map<String, String> = emptyMap()
    ): Boolean {
        val left = resolveOperand(expr.leftOperand, variables, inputs)
        val right = resolveOperand(expr.rightOperand, variables, inputs)
        return when (expr.operator.lowercase()) {
            "equals", "==" -> left.equals(right, ignoreCase = true)
            "not_equals", "!=" -> !left.equals(right, ignoreCase = true)
            "contains" -> left.contains(right, ignoreCase = true)
            "not_contains" -> !left.contains(right, ignoreCase = true)
            "is_empty" -> left.isBlank()
            "is_not_empty" -> left.isNotBlank()
            "gt", ">" -> (left.toDoubleOrNull() ?: Double.NEGATIVE_INFINITY) > (right.toDoubleOrNull() ?: Double.POSITIVE_INFINITY)
            "gte", ">=" -> (left.toDoubleOrNull() ?: Double.NEGATIVE_INFINITY) >= (right.toDoubleOrNull() ?: Double.POSITIVE_INFINITY)
            "lt", "<" -> (left.toDoubleOrNull() ?: Double.POSITIVE_INFINITY) < (right.toDoubleOrNull() ?: Double.NEGATIVE_INFINITY)
            "lte", "<=" -> (left.toDoubleOrNull() ?: Double.POSITIVE_INFINITY) <= (right.toDoubleOrNull() ?: Double.NEGATIVE_INFINITY)
            else -> false
        }
    }

    fun evaluateConditionGroup(
        group: WorkspaceConditionGroup?,
        variables: Map<String, String>,
        inputs: Map<String, String> = emptyMap()
    ): Boolean {
        if (group == null || group.conditions.isEmpty()) return true
        return if (group.combinator.equals("OR", ignoreCase = true)) {
            group.conditions.any { evaluateCondition(it, variables, inputs) }
        } else {
            group.conditions.all { evaluateCondition(it, variables, inputs) }
        }
    }

    private fun resolveOperand(
        raw: String,
        variables: Map<String, String>,
        inputs: Map<String, String>
    ): String {
        val trimmed = raw.trim()
        if (trimmed.contains("{{")) return resolveTemplate(trimmed, variables, inputs)
        if (trimmed.startsWith("input.")) return inputs[trimmed.removePrefix("input.")].orEmpty()
        if (variables.containsKey(trimmed)) return variables[trimmed].orEmpty()
        return trimmed
    }

    fun validateFormInput(
        schema: WorkspaceCollectionSchema,
        rawInput: Map<String, String>
    ): Pair<Boolean, List<String>> {
        val errors = mutableListOf<String>()
        schema.fields.forEach { field ->
            val raw = PluginTextSanitizer.sanitizeUserText(rawInput[field.key].orEmpty(), field.maxLength)
            if (field.required && raw.isBlank()) {
                errors += "${field.label} is required."
                return@forEach
            }
            if (raw.isBlank()) return@forEach
            when (field.type) {
                WorkspaceFieldType.NUMBER.id, WorkspaceFieldType.DURATION_MINUTES.id, WorkspaceFieldType.RATING.id -> {
                    val num = raw.toDoubleOrNull()
                    if (num == null) {
                        errors += "${field.label} must be a valid number."
                    } else {
                        val min = field.minNumber ?: if (field.type == WorkspaceFieldType.RATING.id) 1.0 else null
                        val max = field.maxNumber ?: if (field.type == WorkspaceFieldType.RATING.id) 5.0 else null
                        if (min != null && num < min) errors += "${field.label} must be at least ${formatNum(min)}."
                        if (max != null && num > max) errors += "${field.label} must be at most ${formatNum(max)}."
                    }
                }
                WorkspaceFieldType.CHOICE.id -> {
                    if (field.options.isNotEmpty() && raw !in field.options) {
                        errors += "${field.label} must be one of: ${field.options.joinToString(", ")}."
                    }
                }
            }
        }
        return errors.isEmpty() to errors
    }

    fun validateRecordInputs(
        schema: WorkspaceCollectionSchema,
        rawInput: Map<String, String>
    ): List<String> = validateFormInput(schema, rawInput).second

    fun queryRecords(
        records: List<WorkspaceRecord>,
        schema: WorkspaceCollectionSchema?,
        searchQuery: String,
        filters: Map<String, String> = emptyMap()
    ): List<WorkspaceRecord> {
        val cleanQuery = searchQuery.trim().lowercase()
        val activeFilters = filters.filterValues { it.isNotBlank() && !it.equals("All", ignoreCase = true) }
        return records.filter { rec ->
            val filterOk = activeFilters.all { (fieldKey, expected) ->
                rec.fields[fieldKey]?.equals(expected, ignoreCase = true) == true
            }
            if (!filterOk) return@filter false
            if (cleanQuery.isBlank()) return@filter true
            val fieldsToSearch = schema?.searchableFields?.takeIf { it.isNotEmpty() } ?: rec.fields.keys.toList()
            fieldsToSearch.any { key -> rec.fields[key]?.lowercase()?.contains(cleanQuery) == true }
        }.sortedByDescending { it.updatedAtEpochMs }
    }

    fun queryRecords(
        state: PluginWorkspaceRuntimeState,
        schema: WorkspaceCollectionSchema,
        searchQuery: String = "",
        filters: Map<String, String> = emptyMap()
    ): List<WorkspaceRecord> = queryRecords(
        records = state.recordsByCollection[schema.id].orEmpty(),
        schema = schema,
        searchQuery = searchQuery,
        filters = filters
    )

    fun executeWorkflow(
        pkg: PluginWorkspaceV2Package,
        workflow: WorkspaceWorkflowDef,
        state: PluginWorkspaceRuntimeState,
        grantedCapabilities: Set<String>,
        inputs: Map<String, String> = emptyMap(),
        cairnMetrics: Map<String, String> = emptyMap(),
        nowEpochMs: Long = System.currentTimeMillis()
    ): WorkflowExecutionResult = executeWorkflow(
        pkg = pkg,
        workflowId = workflow.id,
        state = state,
        grantedCapabilities = grantedCapabilities,
        formInputs = inputs,
        cairnMetrics = cairnMetrics,
        nowMs = nowEpochMs
    )

    fun executeWorkflow(
        pkg: PluginWorkspaceV2Package,
        workflowId: String,
        state: PluginWorkspaceRuntimeState,
        grantedCapabilities: Set<String>,
        formInputs: Map<String, String> = emptyMap(),
        cairnMetrics: Map<String, String> = emptyMap(),
        nowMs: Long = System.currentTimeMillis()
    ): WorkflowExecutionResult {
        val workflow = pkg.workflows.firstOrNull { it.id == workflowId }
            ?: return WorkflowExecutionResult(
                ok = false,
                nextState = state,
                errorMessage = "Workflow '$workflowId' was not found in this plugin."
            )

        val startNs = System.nanoTime()
        val vars = state.variables.toMutableMap()
        val collections = state.recordsByCollection.mapValues { it.value.toMutableList() }.toMutableMap()
        var activeScreenId = state.activeScreenId
        val messages = mutableListOf<String>()
        val pendingHostActions = mutableListOf<PendingPluginCairnAction>()
        val blockedNotices = mutableListOf<String>()
        var stepsExecuted = 0

        fun runSteps(steps: List<WorkspaceWorkflowStep>, depth: Int): String? {
            if (depth > PluginWorkspaceV2Validator.MAX_BRANCH_DEPTH) {
                return "Workflow exceeded maximum branch nesting depth."
            }
            for (step in steps) {
                stepsExecuted++
                if (stepsExecuted > MAX_EXEC_STEPS) {
                    return "Workflow stopped safely after reaching the $MAX_EXEC_STEPS-step execution limit."
                }
                val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
                if (elapsedMs > MAX_EXEC_MS) {
                    return "Workflow timed out safely after ${MAX_EXEC_MS}ms."
                }

                when (step.type) {
                    "condition_branch" -> {
                        val passed = evaluateConditionGroup(step.conditionGroup, vars, formInputs)
                        val branch = if (passed) step.thenSteps else step.elseSteps
                        val err = runSteps(branch, depth + 1)
                        if (err != null) return err
                    }
                    "calculate" -> {
                        val l = resolveOperand(step.leftExpr, vars, formInputs).toDoubleOrNull() ?: 0.0
                        val r = resolveOperand(step.rightExpr, vars, formInputs).toDoubleOrNull() ?: 0.0
                        val rawResult = when (step.calcOp.lowercase()) {
                            "add" -> l + r
                            "sub" -> l - r
                            "mul" -> l * r
                            "div" -> if (abs(r) < 1e-9) 0.0 else l / r
                            "round" -> l.roundToInt().toDouble()
                            "percent" -> if (abs(r) < 1e-9) 0.0 else (l / r) * 100.0
                            "clamp" -> {
                                val lo = step.clampMin ?: 0.0
                                val hi = step.clampMax ?: 100.0
                                l.coerceIn(lo, hi)
                            }
                            else -> l
                        }
                        if (step.targetVariable.isNotBlank()) {
                            vars[step.targetVariable] = formatNum(rawResult)
                        }
                    }
                    "aggregate" -> {
                        val storageAllowed = PluginWorkspacePermissionBroker.isAuthorized(
                            pkg, grantedCapabilities, PluginWorkspaceCapability.PLUGIN_STORAGE.id
                        )
                        if (!storageAllowed) {
                            blockedNotices += "Permission '${PluginWorkspaceCapability.PLUGIN_STORAGE.label}' is not granted to compute collection totals."
                        } else {
                            val list = collections[step.collectionId].orEmpty().let { recs ->
                                if (step.filterField.isNotBlank()) {
                                    val expected = resolveTemplate(step.filterEquals, vars, formInputs, cairnMetrics)
                                    recs.filter { it.fields[step.filterField]?.equals(expected, ignoreCase = true) == true }
                                } else recs
                            }
                            val resultVal = when (step.aggregateOp.lowercase()) {
                                "count" -> list.size.toString()
                                "sum" -> formatNum(list.sumOf { it.fields[step.aggregateField]?.toDoubleOrNull() ?: 0.0 })
                                "avg" -> {
                                    val nums = list.mapNotNull { it.fields[step.aggregateField]?.toDoubleOrNull() }
                                    if (nums.isEmpty()) "0" else formatNum(nums.average())
                                }
                                "min" -> {
                                    val nums = list.mapNotNull { it.fields[step.aggregateField]?.toDoubleOrNull() }
                                    if (nums.isEmpty()) "0" else formatNum(nums.min())
                                }
                                "max" -> {
                                    val nums = list.mapNotNull { it.fields[step.aggregateField]?.toDoubleOrNull() }
                                    if (nums.isEmpty()) "0" else formatNum(nums.max())
                                }
                                "streak_days" -> computeRecordStreakDays(list, step.aggregateField, nowMs).toString()
                                else -> "0"
                            }
                            if (step.targetVariable.isNotBlank()) {
                                vars[step.targetVariable] = resultVal
                            }
                        }
                    }
                    "set_variable" -> {
                        if (step.targetVariable.isNotBlank()) {
                            val resolved = PluginTextSanitizer.sanitizeUserText(
                                resolveTemplate(step.valueTemplate, vars, formInputs, cairnMetrics),
                                500
                            )
                            vars[step.targetVariable] = resolved
                        }
                    }
                    "save_record" -> {
                        val storageAllowed = PluginWorkspacePermissionBroker.isAuthorized(
                            pkg, grantedCapabilities, PluginWorkspaceCapability.PLUGIN_STORAGE.id
                        )
                        if (!storageAllowed) {
                            blockedNotices += "Permission '${PluginWorkspaceCapability.PLUGIN_STORAGE.label}' is required to save records."
                        } else {
                            val schema = pkg.collections.firstOrNull { it.id == step.collectionId }
                            val mappedFields = linkedMapOf<String, String>()
                            if (step.fieldMapping.isEmpty()) {
                                formInputs.forEach { (k, v) ->
                                    mappedFields[k] = PluginTextSanitizer.sanitizeUserText(v, 500)
                                }
                            } else {
                                step.fieldMapping.forEach { (k, tmpl) ->
                                    mappedFields[k] = PluginTextSanitizer.sanitizeUserText(
                                        resolveTemplate(tmpl, vars, formInputs, cairnMetrics),
                                        500
                                    )
                                }
                            }
                            if (schema != null) {
                                val (ok, errs) = validateFormInput(schema, mappedFields)
                                if (!ok) return errs.joinToString(" ")
                            }
                            val targetList = collections.getOrPut(step.collectionId) { mutableListOf() }
                            if (targetList.size >= PluginWorkspaceV2Validator.MAX_RECORDS_PER_COLLECTION) {
                                return "Collection '${step.collectionId}' reached the ${PluginWorkspaceV2Validator.MAX_RECORDS_PER_COLLECTION}-record safety quota."
                            }
                            val newId = "rec_${step.collectionId}_${nowMs}_${targetList.size + 1}"
                            targetList.add(0, WorkspaceRecord(newId, step.collectionId, mappedFields, nowMs, nowMs))
                            vars["last_saved_record_id"] = newId
                        }
                    }
                    "update_record" -> {
                        val storageAllowed = PluginWorkspacePermissionBroker.isAuthorized(
                            pkg, grantedCapabilities, PluginWorkspaceCapability.PLUGIN_STORAGE.id
                        )
                        if (!storageAllowed) {
                            blockedNotices += "Permission '${PluginWorkspaceCapability.PLUGIN_STORAGE.label}' is required to update records."
                        } else {
                            val targetId = resolveOperand(step.recordIdExpr, vars, formInputs)
                            val targetList = collections[step.collectionId]
                            val idx = targetList?.indexOfFirst { it.id == targetId } ?: -1
                            if (targetList != null && idx >= 0) {
                                val existing = targetList[idx]
                                val merged = existing.fields.toMutableMap()
                                step.fieldMapping.forEach { (k, tmpl) ->
                                    merged[k] = PluginTextSanitizer.sanitizeUserText(
                                        resolveTemplate(tmpl, vars, formInputs, cairnMetrics),
                                        500
                                    )
                                }
                                targetList[idx] = existing.copy(fields = merged, updatedAtEpochMs = nowMs)
                            }
                        }
                    }
                    "delete_record" -> {
                        val storageAllowed = PluginWorkspacePermissionBroker.isAuthorized(
                            pkg, grantedCapabilities, PluginWorkspaceCapability.PLUGIN_STORAGE.id
                        )
                        if (!storageAllowed) {
                            blockedNotices += "Permission '${PluginWorkspaceCapability.PLUGIN_STORAGE.label}' is required to delete records."
                        } else {
                            val targetId = resolveOperand(step.recordIdExpr, vars, formInputs)
                            collections[step.collectionId]?.removeAll { it.id == targetId }
                        }
                    }
                    "navigate_screen" -> {
                        if (pkg.screens.any { it.id == step.targetScreenId }) {
                            activeScreenId = step.targetScreenId
                        }
                    }
                    "show_message" -> {
                        val msg = PluginTextSanitizer.sanitizeUserText(
                            resolveTemplate(step.valueTemplate, vars, formInputs, cairnMetrics),
                            240
                        )
                        if (msg.isNotBlank()) messages += msg
                    }
                    "cairn_action" -> {
                        val reqCap = step.cairnCapabilityRequired
                        if (!PluginWorkspacePermissionBroker.isAuthorized(pkg, grantedCapabilities, reqCap)) {
                            val capLabel = PluginWorkspaceCapability.fromId(reqCap)?.label ?: reqCap
                            blockedNotices += "Skipped Cairn action '${step.label.ifBlank { step.cairnActionType }}': permission '$capLabel' is not granted."
                        } else {
                            val resolvedParams = step.cairnActionParams.mapValues { (_, tmpl) ->
                                PluginTextSanitizer.sanitizeUserText(
                                    resolveTemplate(tmpl, vars, formInputs, cairnMetrics),
                                    280
                                )
                            }
                            val capSpec = PluginWorkspaceCapability.fromId(reqCap)
                            val mustConfirm = step.requiresConfirmation || capSpec?.riskLevel == "consequential"
                            pendingHostActions += PendingPluginCairnAction(
                                actionId = "pact_${nowMs}_${pendingHostActions.size + 1}",
                                pluginId = pkg.pluginId,
                                pluginName = pkg.name,
                                actionType = step.cairnActionType,
                                capabilityId = reqCap,
                                summary = step.label.ifBlank { "Run ${step.cairnActionType} from ${pkg.name}" },
                                params = resolvedParams,
                                requiresConfirmation = mustConfirm
                            )
                        }
                    }
                }
            }
            return null
        }

        val err = runSteps(workflow.steps, depth = 1)
        if (err != null) {
            return WorkflowExecutionResult(
                ok = false,
                nextState = state,
                errorMessage = err,
                stepsExecuted = stepsExecuted
            )
        }

        val nextState = state.copy(
            activeScreenId = activeScreenId,
            variables = vars,
            recordsByCollection = collections.mapValues { it.value.toList() },
            updatedAtEpochMs = nowMs
        )
        return WorkflowExecutionResult(
            ok = true,
            nextState = nextState,
            messages = messages,
            pendingHostActions = pendingHostActions,
            blockedPermissionNotices = blockedNotices,
            stepsExecuted = stepsExecuted
        )
    }

    private fun computeRecordStreakDays(
        records: List<WorkspaceRecord>,
        dateField: String,
        nowMs: Long
    ): Int {
        if (records.isEmpty()) return 0
        val dates = records.mapNotNull { rec ->
            val explicit = if (dateField.isNotBlank()) rec.fields[dateField] else null
            runCatching {
                if (!explicit.isNullOrBlank()) LocalDate.parse(explicit.take(10))
                else Instant.ofEpochMilli(rec.createdAtEpochMs).atZone(ZoneOffset.UTC).toLocalDate()
            }.getOrNull()
        }.toSet()
        if (dates.isEmpty()) return 0
        var cursor = Instant.ofEpochMilli(nowMs).atZone(ZoneOffset.UTC).toLocalDate()
        if (cursor !in dates) cursor = cursor.minusDays(1)
        var streak = 0
        while (cursor in dates && streak < 3650) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    private fun formatNum(v: Double): String {
        val rounded = (v * 10.0).roundToInt() / 10.0
        return if (abs(rounded - rounded.toLong().toDouble()) < 1e-6) {
            rounded.toLong().toString()
        } else {
            rounded.toString()
        }
    }
}

/**
 * Full-featured, multi-screen starter workspaces (never limited to tiny single-button tools).
 */
object PluginWorkspaceV2Templates {
    data class TemplateDescriptor(
        val id: String,
        val title: String,
        val summary: String,
        val build: () -> PluginWorkspaceV2Package
    )

    val allTemplates: List<TemplateDescriptor> = listOf(
        TemplateDescriptor(
            id = "connected_study_workspace",
            title = "Connected Study Workspace",
            summary = "4 screens: Study Dashboard with live weekly totals & streaks, Session Logger linked to Cairn Goals/Learning with deep-work branching, Searchable Library, and Targets Settings.",
            build = { connectedStudyWorkspace() }
        ),
        TemplateDescriptor(
            id = "personal_life_system",
            title = "Personal Life System",
            summary = "3 screens: Weekly Command KPI board, Daily Energy & Alignment check-in with low-energy conditional fallback linked to Cairn Habits/Time Blocks, and System Review.",
            build = { personalLifeSystem() }
        ),
        TemplateDescriptor(
            id = "recovery_companion",
            title = "Recovery & Routine Companion",
            summary = "3 screens: Grounding Hub with timer, Trigger & Reframe logger with automatic high-intensity branch, and Patterns & Settings.",
            build = { recoveryCompanion() }
        ),
        TemplateDescriptor(
            id = "blank_workspace",
            title = "Blank Multi-Screen Workspace",
            summary = "Clean 2-screen canvas (Dashboard + Log) ready to customize with your own fields, links, and workflows.",
            build = { blankWorkspace() }
        )
    )

    fun connectedStudyWorkspace(): PluginWorkspaceV2Package {
        val raw = PluginWorkspaceV2Package(
            formatVersion = 2,
            pluginId = "cairn.study.workspace",
            name = "Connected Study Workspace",
            description = "Multi-screen study tracker with linked Cairn goals, weekly progress calculations, deep-work branching, and searchable session notes.",
            author = "Cairn Template",
            version = "1.0.0",
            versionCode = 1,
            placements = listOf(
                PluginPlacementOption.DEDICATED_SCREEN.id,
                PluginPlacementOption.TODAY_CARD.id,
                PluginPlacementOption.NAV_PIN.id,
                PluginPlacementOption.DEEP_LINK.id
            ),
            requestedCapabilities = listOf(
                PluginWorkspaceCapability.PLUGIN_STORAGE.id,
                PluginWorkspaceCapability.CAIRN_READ_GOALS.id,
                PluginWorkspaceCapability.CAIRN_READ_LEARNING.id,
                PluginWorkspaceCapability.CAIRN_WRITE_LEARNING.id
            ),
            variables = listOf(
                WorkspaceVariableDef("weekly_target_min", "Weekly Study Target (min)", "number", "300"),
                WorkspaceVariableDef("total_study_min", "Total Studied Minutes", "number", "0"),
                WorkspaceVariableDef("study_percent", "Weekly Progress (%)", "number", "0"),
                WorkspaceVariableDef("session_count", "Total Sessions", "number", "0"),
                WorkspaceVariableDef("study_streak", "Study Streak (days)", "number", "0"),
                WorkspaceVariableDef("last_tier_badge", "Last Session Tier", "text", "Ready")
            ),
            collections = listOf(
                WorkspaceCollectionSchema(
                    id = "study_sessions",
                    name = "Study Sessions",
                    description = "Logged focus sessions with subject, duration, recall rating, and optional Cairn goal link.",
                    primaryDisplayField = "topic",
                    secondaryDisplayField = "takeaway",
                    searchableFields = listOf("topic", "subject", "takeaway"),
                    fields = listOf(
                        WorkspaceFieldSchema("topic", "Topic Studied", WorkspaceFieldType.TEXT.id, required = true, placeholder = "e.g. Memory Consolidation"),
                        WorkspaceFieldSchema("subject", "Subject", WorkspaceFieldType.CHOICE.id, required = true, options = listOf("Core Skill", "Reading", "Language", "Systems", "Other"), defaultValue = "Core Skill"),
                        WorkspaceFieldSchema("minutes", "Duration (Minutes)", WorkspaceFieldType.DURATION_MINUTES.id, required = true, defaultValue = "45", minNumber = 5.0, maxNumber = 360.0),
                        WorkspaceFieldSchema("confidence", "Recall Confidence (1-5)", WorkspaceFieldType.RATING.id, required = true, defaultValue = "4", minNumber = 1.0, maxNumber = 5.0),
                        WorkspaceFieldSchema("linked_goal", "Linked Cairn Goal", WorkspaceFieldType.RELATION_CAIRN.id, required = false, targetCairnArea = "goals"),
                        WorkspaceFieldSchema("takeaway", "Key Takeaway", WorkspaceFieldType.MULTILINE.id, required = false, placeholder = "What clicked or still feels fuzzy?")
                    )
                )
            ),
            screens = listOf(
                WorkspaceScreenDef(
                    id = "dashboard",
                    title = "Study Dashboard",
                    subtitle = "Weekly momentum & active focus",
                    blocks = listOf(
                        WorkspaceBlockDef(
                            id = "kpi_minutes",
                            type = WorkspaceBlockType.METRIC_SUMMARY.id,
                            title = "Studied This Cycle",
                            variableKey = "total_study_min",
                            unitLabel = "min · {{session_count}} sessions · {{study_streak}}d streak"
                        ),
                        WorkspaceBlockDef(
                            id = "prog_weekly",
                            type = WorkspaceBlockType.PROGRESS_BAR.id,
                            title = "Weekly Target Progress ({{study_percent}}%)",
                            variableKey = "total_study_min",
                            targetMaxVariable = "weekly_target_min",
                            unitLabel = "min"
                        ),
                        WorkspaceBlockDef(
                            id = "card_tier",
                            type = WorkspaceBlockType.CARD.id,
                            title = "Latest Focus Quality: {{last_tier_badge}}",
                            body = "Sessions of 45+ minutes automatically qualify as Deep Focus and can propose a linked Cairn Learning record."
                        ),
                        WorkspaceBlockDef(
                            id = "timer_focus",
                            type = WorkspaceBlockType.TIMER.id,
                            title = "Study Sprint Timer",
                            timerMinutes = 45
                        ),
                        WorkspaceBlockDef(
                            id = "nav_log",
                            type = WorkspaceBlockType.NAV_LINK.id,
                            title = "Log Study Session",
                            targetScreenId = "log_session"
                        ),
                        WorkspaceBlockDef(
                            id = "nav_library",
                            type = WorkspaceBlockType.NAV_LINK.id,
                            title = "Browse & Search Sessions",
                            targetScreenId = "library"
                        )
                    )
                ),
                WorkspaceScreenDef(
                    id = "log_session",
                    title = "Log Session",
                    subtitle = "Capture what you studied and link it to your goals",
                    blocks = listOf(
                        WorkspaceBlockDef(
                            id = "form_study",
                            type = WorkspaceBlockType.FORM.id,
                            title = "New Study Session",
                            collectionId = "study_sessions",
                            workflowId = "wf_save_study_session",
                            actionLabel = "Save Study Session"
                        )
                    )
                ),
                WorkspaceScreenDef(
                    id = "library",
                    title = "Sessions & Search",
                    subtitle = "Filter by subject or search takeaways",
                    blocks = listOf(
                        WorkspaceBlockDef(
                            id = "search_study",
                            type = WorkspaceBlockType.SEARCH_FILTER_BAR.id,
                            title = "Search Study Notes",
                            collectionId = "study_sessions",
                            filterField = "subject",
                            filterOptions = listOf("All", "Core Skill", "Reading", "Language", "Systems", "Other")
                        ),
                        WorkspaceBlockDef(
                            id = "list_study",
                            type = WorkspaceBlockType.RECORD_LIST.id,
                            title = "Saved Study Sessions",
                            collectionId = "study_sessions"
                        )
                    )
                ),
                WorkspaceScreenDef(
                    id = "settings",
                    title = "Workspace Settings",
                    subtitle = "Customize your weekly study target",
                    blocks = listOf(
                        WorkspaceBlockDef(
                            id = "settings_study",
                            type = WorkspaceBlockType.SETTINGS_GROUP.id,
                            title = "Study Targets",
                            settingKeys = listOf("weekly_target_min"),
                            workflowId = "wf_recalc_dashboard",
                            actionLabel = "Save & Recalculate"
                        )
                    )
                )
            ),
            workflows = listOf(
                WorkspaceWorkflowDef(
                    id = "wf_recalc_dashboard",
                    name = "Recalculate Study Dashboard",
                    description = "Sums study minutes, session count, streak days, and weekly target percentage.",
                    triggerType = "screen_open",
                    triggerSourceId = "dashboard",
                    steps = listOf(
                        WorkspaceWorkflowStep("s1", "aggregate", "Sum minutes", targetVariable = "total_study_min", collectionId = "study_sessions", aggregateOp = "sum", aggregateField = "minutes"),
                        WorkspaceWorkflowStep("s2", "aggregate", "Count sessions", targetVariable = "session_count", collectionId = "study_sessions", aggregateOp = "count"),
                        WorkspaceWorkflowStep("s3", "aggregate", "Compute streak", targetVariable = "study_streak", collectionId = "study_sessions", aggregateOp = "streak_days"),
                        WorkspaceWorkflowStep("s4", "calculate", "Compute percent", targetVariable = "study_percent", calcOp = "percent", leftExpr = "total_study_min", rightExpr = "weekly_target_min"),
                        WorkspaceWorkflowStep("s5", "calculate", "Clamp percent", targetVariable = "study_percent", calcOp = "clamp", leftExpr = "study_percent", clampMin = 0.0, clampMax = 100.0)
                    )
                ),
                WorkspaceWorkflowDef(
                    id = "wf_save_study_session",
                    name = "Save Session + Deep Focus Branch",
                    description = "Validates and saves the session, recalculates dashboard totals, classifies Deep Focus (>=45m), and optionally proposes a Cairn learning note.",
                    triggerType = "form_submit",
                    triggerSourceId = "form_study",
                    steps = listOf(
                        WorkspaceWorkflowStep("w1", "save_record", "Save session", collectionId = "study_sessions"),
                        WorkspaceWorkflowStep("w2", "aggregate", "Sum minutes", targetVariable = "total_study_min", collectionId = "study_sessions", aggregateOp = "sum", aggregateField = "minutes"),
                        WorkspaceWorkflowStep("w3", "aggregate", "Count sessions", targetVariable = "session_count", collectionId = "study_sessions", aggregateOp = "count"),
                        WorkspaceWorkflowStep("w4", "aggregate", "Compute streak", targetVariable = "study_streak", collectionId = "study_sessions", aggregateOp = "streak_days"),
                        WorkspaceWorkflowStep("w5", "calculate", "Compute percent", targetVariable = "study_percent", calcOp = "percent", leftExpr = "total_study_min", rightExpr = "weekly_target_min"),
                        WorkspaceWorkflowStep(
                            stepId = "w6",
                            type = "condition_branch",
                            label = "Check Deep Focus threshold (>= 45m)",
                            conditionGroup = WorkspaceConditionGroup(
                                combinator = "AND",
                                conditions = listOf(WorkspaceConditionExpr("input.minutes", "gte", "45"))
                            ),
                            thenSteps = listOf(
                                WorkspaceWorkflowStep("w6a", "set_variable", "Mark Deep Focus", targetVariable = "last_tier_badge", valueTemplate = "Deep Focus ({{input.minutes}}m)"),
                                WorkspaceWorkflowStep(
                                    stepId = "w6b",
                                    type = "cairn_action",
                                    label = "Save '{{input.topic}}' to Cairn Learning",
                                    cairnActionType = "add_learning",
                                    cairnCapabilityRequired = PluginWorkspaceCapability.CAIRN_WRITE_LEARNING.id,
                                    cairnActionParams = mapOf(
                                        "title" to "{{input.topic}}",
                                        "summary" to "{{input.takeaway}}",
                                        "category" to "{{input.subject}}"
                                    ),
                                    requiresConfirmation = true
                                ),
                                WorkspaceWorkflowStep("w6c", "show_message", valueTemplate = "Deep Focus session saved ({{input.minutes}}m)!")
                            ),
                            elseSteps = listOf(
                                WorkspaceWorkflowStep("w6d", "set_variable", "Mark Steady Sprint", targetVariable = "last_tier_badge", valueTemplate = "Steady Sprint ({{input.minutes}}m)"),
                                WorkspaceWorkflowStep("w6e", "show_message", valueTemplate = "Study session saved ({{input.minutes}}m).")
                            )
                        ),
                        WorkspaceWorkflowStep("w7", "navigate_screen", "Return to dashboard", targetScreenId = "dashboard")
                    )
                )
            )
        )
        return raw.copy(packageSha256 = PluginWorkspaceV2Validator.computePackageSha256(raw))
    }

    fun personalLifeSystemWorkspace(): PluginWorkspaceV2Package = personalLifeSystem()

    fun recoveryRoutineCompanion(): PluginWorkspaceV2Package = recoveryCompanion()

    fun personalLifeSystem(): PluginWorkspaceV2Package {
        val raw = PluginWorkspaceV2Package(
            formatVersion = 2,
            pluginId = "cairn.personal.lifesystem",
            name = "Personal Life System",
            description = "Connect daily energy, anchor habits, and focus blocks with automatic low-energy minimum fallbacks.",
            author = "Cairn Template",
            version = "1.0.0",
            versionCode = 1,
            placements = listOf(
                PluginPlacementOption.DEDICATED_SCREEN.id,
                PluginPlacementOption.TODAY_CARD.id,
                PluginPlacementOption.QUICK_ACTION.id
            ),
            requestedCapabilities = listOf(
                PluginWorkspaceCapability.PLUGIN_STORAGE.id,
                PluginWorkspaceCapability.CAIRN_READ_HABITS_ROUTINES.id,
                PluginWorkspaceCapability.CAIRN_READ_TASKS_TIMEBLOCKS.id,
                PluginWorkspaceCapability.CAIRN_WRITE_HABITS_ROUTINES.id
            ),
            variables = listOf(
                WorkspaceVariableDef("avg_energy", "Average Energy (1-5)", "number", "3"),
                WorkspaceVariableDef("checkins_count", "Check-Ins Logged", "number", "0"),
                WorkspaceVariableDef("recommended_mode", "Active Day Mode", "text", "Standard Rhythm")
            ),
            collections = listOf(
                WorkspaceCollectionSchema(
                    id = "daily_checkins",
                    name = "Daily Rhythm Check-Ins",
                    primaryDisplayField = "focus_intention",
                    secondaryDisplayField = "mode_note",
                    searchableFields = listOf("focus_intention", "mode_note"),
                    fields = listOf(
                        WorkspaceFieldSchema("focus_intention", "One Meaningful Focus", WorkspaceFieldType.TEXT.id, required = true, placeholder = "What matters most today?"),
                        WorkspaceFieldSchema("energy", "Energy Level (1-5)", WorkspaceFieldType.RATING.id, required = true, defaultValue = "3", minNumber = 1.0, maxNumber = 5.0),
                        WorkspaceFieldSchema("linked_habit", "Linked Cairn Habit/System", WorkspaceFieldType.RELATION_CAIRN.id, required = false, targetCairnArea = "habits_routines"),
                        WorkspaceFieldSchema("mode_note", "Adjustment Note", WorkspaceFieldType.MULTILINE.id, required = false)
                    )
                )
            ),
            screens = listOf(
                WorkspaceScreenDef(
                    id = "command",
                    title = "Weekly Command",
                    subtitle = "Energy-aware rhythm",
                    blocks = listOf(
                        WorkspaceBlockDef("kpi_energy", WorkspaceBlockType.METRIC_SUMMARY.id, "Avg Energy", variableKey = "avg_energy", unitLabel = "/ 5 · {{checkins_count}} check-ins"),
                        WorkspaceBlockDef("card_mode", WorkspaceBlockType.CARD.id, "Recommended Pace: {{recommended_mode}}", body = "When energy is 2 or lower, your workflow automatically switches to Minimum Care Mode."),
                        WorkspaceBlockDef("nav_checkin", WorkspaceBlockType.NAV_LINK.id, "Log Daily Check-In", targetScreenId = "checkin"),
                        WorkspaceBlockDef("nav_history", WorkspaceBlockType.NAV_LINK.id, "Review History", targetScreenId = "history")
                    )
                ),
                WorkspaceScreenDef(
                    id = "checkin",
                    title = "Daily Check-In",
                    blocks = listOf(
                        WorkspaceBlockDef("form_checkin", WorkspaceBlockType.FORM.id, "Energy & Anchor Check-In", collectionId = "daily_checkins", workflowId = "wf_checkin", actionLabel = "Save Check-In")
                    )
                ),
                WorkspaceScreenDef(
                    id = "history",
                    title = "Rhythm History",
                    blocks = listOf(
                        WorkspaceBlockDef("search_hist", WorkspaceBlockType.SEARCH_FILTER_BAR.id, "Search Check-Ins", collectionId = "daily_checkins"),
                        WorkspaceBlockDef("list_hist", WorkspaceBlockType.RECORD_LIST.id, "Recent Check-Ins", collectionId = "daily_checkins")
                    )
                )
            ),
            workflows = listOf(
                WorkspaceWorkflowDef(
                    id = "wf_open_cmd",
                    name = "Refresh Command Metrics",
                    triggerType = "screen_open",
                    triggerSourceId = "command",
                    steps = listOf(
                        WorkspaceWorkflowStep("c1", "aggregate", targetVariable = "avg_energy", collectionId = "daily_checkins", aggregateOp = "avg", aggregateField = "energy"),
                        WorkspaceWorkflowStep("c2", "aggregate", targetVariable = "checkins_count", collectionId = "daily_checkins", aggregateOp = "count")
                    )
                ),
                WorkspaceWorkflowDef(
                    id = "wf_checkin",
                    name = "Energy Branch Check-In",
                    triggerType = "form_submit",
                    triggerSourceId = "form_checkin",
                    steps = listOf(
                        WorkspaceWorkflowStep("l1", "save_record", collectionId = "daily_checkins"),
                        WorkspaceWorkflowStep("l2", "aggregate", targetVariable = "avg_energy", collectionId = "daily_checkins", aggregateOp = "avg", aggregateField = "energy"),
                        WorkspaceWorkflowStep("l3", "aggregate", targetVariable = "checkins_count", collectionId = "daily_checkins", aggregateOp = "count"),
                        WorkspaceWorkflowStep(
                            stepId = "l4",
                            type = "condition_branch",
                            label = "Low energy fallback (<= 2)",
                            conditionGroup = WorkspaceConditionGroup("AND", listOf(WorkspaceConditionExpr("input.energy", "lte", "2"))),
                            thenSteps = listOf(
                                WorkspaceWorkflowStep("l4a", "set_variable", targetVariable = "recommended_mode", valueTemplate = "Minimum Care Mode"),
                                WorkspaceWorkflowStep("l4b", "show_message", valueTemplate = "Low energy noted — switched to Minimum Care Mode.")
                            ),
                            elseSteps = listOf(
                                WorkspaceWorkflowStep("l4c", "set_variable", targetVariable = "recommended_mode", valueTemplate = "Standard Rhythm"),
                                WorkspaceWorkflowStep("l4d", "show_message", valueTemplate = "Daily rhythm check-in saved.")
                            )
                        ),
                        WorkspaceWorkflowStep("l5", "navigate_screen", targetScreenId = "command")
                    )
                )
            )
        )
        return raw.copy(packageSha256 = PluginWorkspaceV2Validator.computePackageSha256(raw))
    }

    fun recoveryCompanion(): PluginWorkspaceV2Package {
        val raw = PluginWorkspaceV2Package(
            formatVersion = 2,
            pluginId = "cairn.recovery.companion",
            name = "Recovery & Routine Companion",
            description = "Track triggers, ground through waves with a timer, and build calm alternative routines.",
            author = "Cairn Template",
            version = "1.0.0",
            versionCode = 1,
            placements = listOf(PluginPlacementOption.DEDICATED_SCREEN.id, PluginPlacementOption.QUICK_ACTION.id),
            requestedCapabilities = listOf(PluginWorkspaceCapability.PLUGIN_STORAGE.id),
            variables = listOf(
                WorkspaceVariableDef("logged_waves", "Waves Logged", "number", "0"),
                WorkspaceVariableDef("grounding_tip", "Current Grounding Step", "text", "Take 3 slow exhales before acting.")
            ),
            collections = listOf(
                WorkspaceCollectionSchema(
                    id = "reframes",
                    name = "Trigger Reframes",
                    primaryDisplayField = "trigger",
                    secondaryDisplayField = "alternative",
                    searchableFields = listOf("trigger", "alternative"),
                    fields = listOf(
                        WorkspaceFieldSchema("trigger", "Trigger Cue", WorkspaceFieldType.TEXT.id, required = true),
                        WorkspaceFieldSchema("intensity", "Intensity (1-5)", WorkspaceFieldType.RATING.id, required = true, defaultValue = "3", minNumber = 1.0, maxNumber = 5.0),
                        WorkspaceFieldSchema("alternative", "Calm Alternative Chosen", WorkspaceFieldType.TEXT.id, required = true)
                    )
                )
            ),
            screens = listOf(
                WorkspaceScreenDef(
                    id = "hub",
                    title = "Grounding Hub",
                    blocks = listOf(
                        WorkspaceBlockDef("kpi_waves", WorkspaceBlockType.METRIC_SUMMARY.id, "Waves Surfed", variableKey = "logged_waves", unitLabel = "logged"),
                        WorkspaceBlockDef("card_tip", WorkspaceBlockType.CARD.id, "Grounding Reminder", body = "{{grounding_tip}}"),
                        WorkspaceBlockDef("timer_pause", WorkspaceBlockType.TIMER.id, "10-Minute Pause Timer", timerMinutes = 10),
                        WorkspaceBlockDef("nav_log", WorkspaceBlockType.NAV_LINK.id, "Log Trigger & Reframe", targetScreenId = "log")
                    )
                ),
                WorkspaceScreenDef(
                    id = "log",
                    title = "Trigger & Reframe",
                    blocks = listOf(
                        WorkspaceBlockDef("form_reframe", WorkspaceBlockType.FORM.id, "Capture Reframe", collectionId = "reframes", workflowId = "wf_reframe", actionLabel = "Save Reframe")
                    )
                ),
                WorkspaceScreenDef(
                    id = "patterns",
                    title = "Patterns",
                    blocks = listOf(
                        WorkspaceBlockDef("search_pat", WorkspaceBlockType.SEARCH_FILTER_BAR.id, "Search Triggers", collectionId = "reframes"),
                        WorkspaceBlockDef("list_pat", WorkspaceBlockType.RECORD_LIST.id, "Saved Reframes", collectionId = "reframes")
                    )
                )
            ),
            workflows = listOf(
                WorkspaceWorkflowDef(
                    id = "wf_reframe",
                    name = "Save Reframe + High Intensity Support",
                    triggerType = "form_submit",
                    triggerSourceId = "form_reframe",
                    steps = listOf(
                        WorkspaceWorkflowStep("r1", "save_record", collectionId = "reframes"),
                        WorkspaceWorkflowStep("r2", "aggregate", targetVariable = "logged_waves", collectionId = "reframes", aggregateOp = "count"),
                        WorkspaceWorkflowStep(
                            stepId = "r3",
                            type = "condition_branch",
                            conditionGroup = WorkspaceConditionGroup("AND", listOf(WorkspaceConditionExpr("input.intensity", "gte", "4"))),
                            thenSteps = listOf(
                                WorkspaceWorkflowStep("r3a", "set_variable", targetVariable = "grounding_tip", valueTemplate = "High wave noted. Step away from screens and run the 10-minute pause timer."),
                                WorkspaceWorkflowStep("r3b", "show_message", valueTemplate = "High-intensity wave logged — grounding step updated.")
                            ),
                            elseSteps = listOf(
                                WorkspaceWorkflowStep("r3c", "show_message", valueTemplate = "Reframe saved.")
                            )
                        ),
                        WorkspaceWorkflowStep("r4", "navigate_screen", targetScreenId = "hub")
                    )
                )
            )
        )
        return raw.copy(packageSha256 = PluginWorkspaceV2Validator.computePackageSha256(raw))
    }

    fun blankWorkspace(pluginId: String = "custom.workspace.one", name: String = "My Custom Workspace"): PluginWorkspaceV2Package {
        val raw = PluginWorkspaceV2Package(
            formatVersion = 2,
            pluginId = pluginId,
            name = name,
            description = "Custom multi-screen Cairn workspace.",
            version = "1.0.0",
            versionCode = 1,
            placements = listOf(PluginPlacementOption.DEDICATED_SCREEN.id),
            requestedCapabilities = listOf(PluginWorkspaceCapability.PLUGIN_STORAGE.id),
            variables = listOf(
                WorkspaceVariableDef("entry_count", "Saved Entries", "number", "0")
            ),
            collections = listOf(
                WorkspaceCollectionSchema(
                    id = "entries",
                    name = "Entries",
                    primaryDisplayField = "title",
                    secondaryDisplayField = "notes",
                    searchableFields = listOf("title", "notes"),
                    fields = listOf(
                        WorkspaceFieldSchema("title", "Title", WorkspaceFieldType.TEXT.id, required = true),
                        WorkspaceFieldSchema("notes", "Notes", WorkspaceFieldType.MULTILINE.id, required = false)
                    )
                )
            ),
            screens = listOf(
                WorkspaceScreenDef(
                    id = "dashboard",
                    title = "Overview",
                    blocks = listOf(
                        WorkspaceBlockDef("kpi_entries", WorkspaceBlockType.METRIC_SUMMARY.id, "Total Entries", variableKey = "entry_count", unitLabel = "saved"),
                        WorkspaceBlockDef("nav_add", WorkspaceBlockType.NAV_LINK.id, "Add Entry", targetScreenId = "add_entry"),
                        WorkspaceBlockDef("list_entries", WorkspaceBlockType.RECORD_LIST.id, "Recent Entries", collectionId = "entries")
                    )
                ),
                WorkspaceScreenDef(
                    id = "add_entry",
                    title = "Add Entry",
                    blocks = listOf(
                        WorkspaceBlockDef("form_entry", WorkspaceBlockType.FORM.id, "New Entry", collectionId = "entries", workflowId = "wf_add_entry", actionLabel = "Save Entry")
                    )
                )
            ),
            workflows = listOf(
                WorkspaceWorkflowDef(
                    id = "wf_add_entry",
                    name = "Save Entry & Update Total",
                    triggerType = "form_submit",
                    triggerSourceId = "form_entry",
                    steps = listOf(
                        WorkspaceWorkflowStep("b1", "save_record", collectionId = "entries"),
                        WorkspaceWorkflowStep("b2", "aggregate", targetVariable = "entry_count", collectionId = "entries", aggregateOp = "count"),
                        WorkspaceWorkflowStep("b3", "show_message", valueTemplate = "Entry saved."),
                        WorkspaceWorkflowStep("b4", "navigate_screen", targetScreenId = "dashboard")
                    )
                )
            )
        )
        return raw.copy(packageSha256 = PluginWorkspaceV2Validator.computePackageSha256(raw))
    }
}

/**
 * Isolated disk persistence for Plugin Platform v2 workspaces, runtime states, rollback snapshots,
 * and orphaned preserved data on uninstall.
 */
class PluginWorkspaceV2Store(private val baseDir: File) {
    private val rootDir = File(baseDir, "cairn_plugins_v2")
    private val packagesDir = File(rootDir, "packages")
    private val statesDir = File(rootDir, "states")
    private val rollbacksDir = File(rootDir, "rollbacks")
    private val draftsDir = File(rootDir, "drafts")
    private val registryFile = File(rootDir, "registry_v2.json")
    private val storeLock = Any()

    @Volatile
    private var dirsInitialized = false

    internal fun ensureDirectoriesInitialized() {
        if (dirsInitialized) return
        synchronized(storeLock) {
            if (dirsInitialized) return
            rootDir.mkdirs()
            packagesDir.mkdirs()
            statesDir.mkdirs()
            rollbacksDir.mkdirs()
            draftsDir.mkdirs()
            dirsInitialized = true
        }
    }

    private fun safeFileName(id: String): String =
        id.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").take(80).ifBlank { "plugin" }

    private fun writeAtomic(file: File, content: String) {
        ensureDirectoriesInitialized()
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(content, Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            file.writeText(content, Charsets.UTF_8)
            tmp.delete()
        }
    }

    fun loadRegistrySafe(): PluginWorkspaceV2Registry = loadRegistry()

    fun loadRegistry(): PluginWorkspaceV2Registry {
        ensureDirectoriesInitialized()
        if (!registryFile.exists()) return PluginWorkspaceV2Registry()
        return runCatching {
            PluginWorkspaceV2Json.tolerant.decodeFromString(
                PluginWorkspaceV2Registry.serializer(),
                registryFile.readText(Charsets.UTF_8)
            )
        }.getOrDefault(PluginWorkspaceV2Registry())
    }

    private fun saveRegistry(registry: PluginWorkspaceV2Registry) {
        writeAtomic(
            registryFile,
            PluginWorkspaceV2Json.strict.encodeToString(PluginWorkspaceV2Registry.serializer(), registry)
        )
    }

    fun loadInstalledPackage(pluginId: String): PluginWorkspaceV2Package? = loadPackage(pluginId)

    fun loadPackage(pluginId: String): PluginWorkspaceV2Package? {
        ensureDirectoriesInitialized()
        val f = File(packagesDir, "${safeFileName(pluginId)}.json")
        if (!f.exists()) return null
        return runCatching {
            PluginWorkspaceV2Json.tolerant.decodeFromString(
                PluginWorkspaceV2Package.serializer(),
                f.readText(Charsets.UTF_8)
            )
        }.getOrNull()
    }

    fun loadState(pluginId: String, pkg: PluginWorkspaceV2Package? = null): PluginWorkspaceRuntimeState =
        loadRuntimeState(pluginId, pkg)

    fun loadRuntimeState(pluginId: String, pkg: PluginWorkspaceV2Package? = null): PluginWorkspaceRuntimeState {
        ensureDirectoriesInitialized()
        val f = File(statesDir, "${safeFileName(pluginId)}.json")
        if (f.exists()) {
            val loaded = runCatching {
                PluginWorkspaceV2Json.tolerant.decodeFromString(
                    PluginWorkspaceRuntimeState.serializer(),
                    f.readText(Charsets.UTF_8)
                )
            }.getOrNull()
            if (loaded != null) return loaded
        }
        return if (pkg != null) PluginWorkspaceV2Runtime.createInitialState(pkg)
        else PluginWorkspaceRuntimeState(pluginId = pluginId)
    }

    fun saveState(state: PluginWorkspaceRuntimeState) = saveRuntimeState(state)

    fun saveRuntimeState(state: PluginWorkspaceRuntimeState) {
        val f = File(statesDir, "${safeFileName(state.pluginId)}.json")
        writeAtomic(
            f,
            PluginWorkspaceV2Json.strict.encodeToString(PluginWorkspaceRuntimeState.serializer(), state)
        )
    }

    fun saveDraft(pkg: PluginWorkspaceV2Package) {
        val f = File(draftsDir, "${safeFileName(pkg.pluginId)}.json")
        writeAtomic(
            f,
            PluginWorkspaceV2Json.strict.encodeToString(PluginWorkspaceV2Package.serializer(), pkg)
        )
    }

    fun listDrafts(): List<PluginWorkspaceV2Package> {
        ensureDirectoriesInitialized()
        return draftsDir.listFiles()?.mapNotNull { f ->
            if (!f.name.endsWith(".json")) return@mapNotNull null
            runCatching {
                PluginWorkspaceV2Json.tolerant.decodeFromString(
                    PluginWorkspaceV2Package.serializer(),
                    f.readText(Charsets.UTF_8)
                )
            }.getOrNull()
        }.orEmpty().sortedBy { it.name.lowercase() }
    }

    fun exportPackageJson(pkg: PluginWorkspaceV2Package): String {
        val stamped = pkg.copy(packageSha256 = PluginWorkspaceV2Validator.computePackageSha256(pkg))
        return PluginWorkspaceV2Json.strict.encodeToString(PluginWorkspaceV2Package.serializer(), stamped)
    }

    fun exportPackageJson(pluginId: String): Result<String> {
        val pkg = loadPackage(pluginId)
            ?: return Result.failure(IllegalArgumentException("Plugin '$pluginId' was not found."))
        return Result.success(exportPackageJson(pkg))
    }

    fun parseAndValidateImportJson(rawJson: String): Result<Pair<PluginWorkspaceV2Package, PluginWorkspaceValidationReport>> {
        val parsed = runCatching {
            PluginWorkspaceV2Json.strict.decodeFromString(PluginWorkspaceV2Package.serializer(), rawJson.trim())
        }.getOrElse { err ->
            return Result.failure(
                IllegalArgumentException(
                    "This file is not a valid Cairn Plugin v2 package (${err.message?.take(120) ?: "invalid format"})."
                )
            )
        }
        val report = PluginWorkspaceV2Validator.validate(parsed)
        if (!report.valid) {
            val first = report.issues.firstOrNull { it.severity == "error" }
            return Result.failure(IllegalArgumentException(first?.headline ?: "Plugin package failed validation."))
        }
        if (parsed.packageSha256.isNotBlank() && parsed.packageSha256 != report.packageSha256) {
            return Result.failure(
                IllegalArgumentException("Package checksum does not match its contents. Re-export cleanly before importing.")
            )
        }
        return Result.success(parsed.copy(packageSha256 = report.packageSha256) to report)
    }

    fun installOrUpdate(
        pkg: PluginWorkspaceV2Package,
        approvedCapabilities: Collection<String>,
        selectedPlacements: List<String> = pkg.placements,
        nowMs: Long = System.currentTimeMillis()
    ): Result<InstalledPluginWorkspaceV2> {
        val validation = PluginWorkspaceV2Validator.validate(pkg)
        if (!validation.valid) {
            val first = validation.issues.firstOrNull { it.severity == "error" }
            return Result.failure(IllegalArgumentException(first?.headline ?: "Plugin failed validation."))
        }
        val stamped = pkg.copy(packageSha256 = validation.packageSha256)
        val reg = loadRegistry()
        val existing = reg.plugins.firstOrNull { it.pluginId == stamped.pluginId }
        val existingPkg = if (existing != null) loadPackage(stamped.pluginId) else null

        if (existing != null && existingPkg != null) {
            // Capture rollback snapshot before updating!
            val prevState = loadRuntimeState(stamped.pluginId, existingPkg)
            val snap = PluginWorkspaceRollbackSnapshot(
                previousPackage = existingPkg,
                previousGrantedCapabilities = existing.grantedCapabilities,
                previousState = prevState,
                capturedAtEpochMs = nowMs
            )
            writeAtomic(
                File(rollbacksDir, "${safeFileName(stamped.pluginId)}.json"),
                PluginWorkspaceV2Json.strict.encodeToString(PluginWorkspaceRollbackSnapshot.serializer(), snap)
            )
        }

        val safeGrants = PluginWorkspacePermissionBroker.filterSafeGrants(stamped, approvedCapabilities)
        val safePlacements = selectedPlacements
            .filter { PluginPlacementOption.fromId(it) != null }
            .distinct()
            .ifEmpty { listOf(PluginPlacementOption.DEDICATED_SCREEN.id) }

        writeAtomic(
            File(packagesDir, "${safeFileName(stamped.pluginId)}.json"),
            PluginWorkspaceV2Json.strict.encodeToString(PluginWorkspaceV2Package.serializer(), stamped)
        )

        // Preserve any existing/orphaned records when installing or updating
        val currentState = loadRuntimeState(stamped.pluginId, stamped)
        val mergedVars = stamped.variables.associate { it.key to it.defaultValue } + currentState.variables
        val mergedCols = stamped.collections.associate { it.id to emptyList<WorkspaceRecord>() } + currentState.recordsByCollection
        saveRuntimeState(
            currentState.copy(
                activeScreenId = currentState.activeScreenId.takeIf { id -> stamped.screens.any { it.id == id } }
                    ?: stamped.screens.firstOrNull()?.id ?: "main",
                variables = mergedVars,
                recordsByCollection = mergedCols,
                updatedAtEpochMs = nowMs
            )
        )

        val record = InstalledPluginWorkspaceV2(
            pluginId = stamped.pluginId,
            name = stamped.name,
            description = stamped.description,
            version = stamped.version,
            versionCode = stamped.versionCode,
            enabled = true,
            activePlacements = safePlacements,
            grantedCapabilities = safeGrants,
            packageSha256 = stamped.packageSha256,
            installedAtEpochMs = existing?.installedAtEpochMs ?: nowMs,
            updatedAtEpochMs = nowMs,
            hasRollbackSnapshot = File(rollbacksDir, "${safeFileName(stamped.pluginId)}.json").exists(),
            previousVersion = existing?.version
        )
        val nextList = reg.plugins.filterNot { it.pluginId == stamped.pluginId } + record
        saveRegistry(reg.copy(plugins = nextList))
        return Result.success(record)
    }

    fun rollbackToPrevious(
        pluginId: String,
        nowMs: Long = System.currentTimeMillis()
    ): Result<InstalledPluginWorkspaceV2> {
        val snapFile = File(rollbacksDir, "${safeFileName(pluginId)}.json")
        if (!snapFile.exists()) return Result.failure(IllegalStateException("No rollback snapshot exists for this plugin."))
        val snap = runCatching {
            PluginWorkspaceV2Json.tolerant.decodeFromString(
                PluginWorkspaceRollbackSnapshot.serializer(),
                snapFile.readText(Charsets.UTF_8)
            )
        }.getOrNull() ?: return Result.failure(IllegalStateException("Rollback snapshot could not be read."))

        writeAtomic(
            File(packagesDir, "${safeFileName(pluginId)}.json"),
            PluginWorkspaceV2Json.strict.encodeToString(PluginWorkspaceV2Package.serializer(), snap.previousPackage)
        )
        saveRuntimeState(snap.previousState.copy(updatedAtEpochMs = nowMs))
        val reg = loadRegistry()
        var restoredRecord: InstalledPluginWorkspaceV2? = null
        val updatedList = reg.plugins.map { rec ->
            if (rec.pluginId == pluginId) {
                rec.copy(
                    name = snap.previousPackage.name,
                    description = snap.previousPackage.description,
                    version = snap.previousPackage.version,
                    versionCode = snap.previousPackage.versionCode,
                    grantedCapabilities = snap.previousGrantedCapabilities,
                    packageSha256 = snap.previousPackage.packageSha256,
                    updatedAtEpochMs = nowMs,
                    hasRollbackSnapshot = false,
                    previousVersion = null
                ).also { restoredRecord = it }
            } else rec
        }
        saveRegistry(reg.copy(plugins = updatedList))
        snapFile.delete()
        return restoredRecord?.let { Result.success(it) }
            ?: Result.failure(IllegalStateException("Plugin '$pluginId' was not found in registry."))
    }

    fun rollback(pluginId: String, nowMs: Long = System.currentTimeMillis()): Pair<Boolean, String> {
        return rollbackToPrevious(pluginId, nowMs).fold(
            onSuccess = { rec -> true to "Rolled back ${rec.name} to v${rec.version}." },
            onFailure = { err -> false to (err.message ?: "Rollback failed.") }
        )
    }

    fun updateGrantedCapabilities(
        pluginId: String,
        nextCapabilities: Collection<String>,
        nowMs: Long = System.currentTimeMillis()
    ): Result<InstalledPluginWorkspaceV2> {
        val pkg = loadPackage(pluginId)
            ?: return Result.failure(IllegalArgumentException("Plugin '$pluginId' was not found."))
        val safe = PluginWorkspacePermissionBroker.filterSafeGrants(pkg, nextCapabilities)
        val reg = loadRegistry()
        var updated: InstalledPluginWorkspaceV2? = null
        saveRegistry(
            reg.copy(
                plugins = reg.plugins.map { rec ->
                    if (rec.pluginId == pluginId) {
                        rec.copy(grantedCapabilities = safe, updatedAtEpochMs = nowMs).also { updated = it }
                    } else rec
                }
            )
        )
        return updated?.let { Result.success(it) }
            ?: Result.failure(IllegalArgumentException("Plugin '$pluginId' was not found in registry."))
    }

    fun updatePlacements(
        pluginId: String,
        nextPlacements: List<String>,
        nowMs: Long = System.currentTimeMillis()
    ): Result<InstalledPluginWorkspaceV2> {
        val safe = nextPlacements.filter { PluginPlacementOption.fromId(it) != null }.distinct()
            .ifEmpty { listOf(PluginPlacementOption.DEDICATED_SCREEN.id) }
        val reg = loadRegistry()
        var updated: InstalledPluginWorkspaceV2? = null
        saveRegistry(
            reg.copy(
                plugins = reg.plugins.map { rec ->
                    if (rec.pluginId == pluginId) {
                        rec.copy(activePlacements = safe, updatedAtEpochMs = nowMs).also { updated = it }
                    } else rec
                }
            )
        )
        return updated?.let { Result.success(it) }
            ?: Result.failure(IllegalArgumentException("Plugin '$pluginId' was not found in registry."))
    }

    fun setEnabled(
        pluginId: String,
        enabled: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): Result<InstalledPluginWorkspaceV2> {
        val reg = loadRegistry()
        var updated: InstalledPluginWorkspaceV2? = null
        saveRegistry(
            reg.copy(
                plugins = reg.plugins.map { rec ->
                    if (rec.pluginId == pluginId) {
                        rec.copy(enabled = enabled, updatedAtEpochMs = nowMs).also { updated = it }
                    } else rec
                }
            )
        )
        return updated?.let { Result.success(it) }
            ?: Result.failure(IllegalArgumentException("Plugin '$pluginId' was not found in registry."))
    }

    fun uninstall(pluginId: String, keepData: Boolean): Boolean {
        val reg = loadRegistry()
        val existed = reg.plugins.any { it.pluginId == pluginId }
        saveRegistry(reg.copy(plugins = reg.plugins.filterNot { it.pluginId == pluginId }))
        File(packagesDir, "${safeFileName(pluginId)}.json").delete()
        File(rollbacksDir, "${safeFileName(pluginId)}.json").delete()
        if (!keepData) {
            File(statesDir, "${safeFileName(pluginId)}.json").delete()
        }
        return existed
    }

    fun listOrphanedData(): List<PluginWorkspaceOrphanedData> {
        val installedIds = loadRegistry().plugins.map { safeFileName(it.pluginId) }.toSet()
        return statesDir.listFiles()?.mapNotNull { f ->
            if (!f.name.endsWith(".json")) return@mapNotNull null
            val stem = f.name.removeSuffix(".json")
            if (stem in installedIds) return@mapNotNull null
            val st = runCatching {
                PluginWorkspaceV2Json.tolerant.decodeFromString(
                    PluginWorkspaceRuntimeState.serializer(),
                    f.readText(Charsets.UTF_8)
                )
            }.getOrNull() ?: return@mapNotNull null
            val totalRecs = st.recordsByCollection.values.sumOf { it.size }
            PluginWorkspaceOrphanedData(
                pluginId = st.pluginId,
                pluginName = st.pluginId,
                recordCount = totalRecs,
                updatedAtEpochMs = st.updatedAtEpochMs
            )
        }.orEmpty()
    }

    fun deleteOrphanedData(pluginId: String): Boolean {
        val file = File(statesDir, "${safeFileName(pluginId)}.json")
        return file.exists() && file.delete()
    }
}
