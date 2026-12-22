package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.net.URI

@Serializable
data class ClxMediaSlot(
    val id: String,
    val label: String,
    val kind: String = "external_video",
    val externalUrl: String? = null,
    val localRef: String? = null,
    val durationSec: Int? = null,
    val requiresInternet: Boolean = true
)

@Serializable
data class ClxExerciseSpec(
    val id: String,
    val kind: String = "RECALL_CARD",
    val prompt: String,
    val options: List<String> = emptyList(),
    val correctIndex: Int? = null,
    val explanation: String = "Verify with your own concrete example.",
    val rubricLevels: List<String> = listOf("Emerging", "Practicing", "Proficient", "Teachable")
)

@Serializable
data class ClxLearningUnit(
    val id: String,
    val title: String,
    val summaryMarkdown: String,
    val keyTakeaways: List<String> = emptyList(),
    val durationMinutes: Int = 10,
    val mediaSlots: List<ClxMediaSlot> = emptyList(),
    val exercise: ClxExerciseSpec,
    val recommendedPrerequisites: List<String> = emptyList()
)

@Serializable
data class ClxModuleSpec(
    val id: String,
    val title: String,
    val description: String = "",
    val units: List<ClxLearningUnit> = emptyList()
)

@Serializable
data class ClxManifest(
    val packageId: String,
    val schemaVersion: Int = 1,
    val contentVersion: String = "1.0.0",
    val title: String,
    val subtitle: String = "",
    val domainTags: List<String> = emptyList(),
    val license: String = "CC-BY-4.0",
    val attribution: String = "Cairn Starter Pack",
    val difficultyRange: String = "All levels",
    val prerequisites: List<String> = emptyList(),
    val offlineCapabilities: String = "HYBRID_ONLINE_VIDEO",
    val nonAdvisoryNote: String? = null
)

@Serializable
data class ClxPackage(
    val manifest: ClxManifest,
    val modules: List<ClxModuleSpec> = emptyList()
)

@Serializable
data class ClxTimestampNote(
    val id: String,
    val packageId: String,
    val unitId: String,
    val seconds: Int,
    val text: String,
    val promotedToRecallId: String? = null,
    val createdAtMs: Long = 0L
)

@Serializable
data class ClxExerciseResult(
    val passed: Boolean,
    val chosenIndex: Int? = null,
    val rubricLevel: Int? = null,
    val updatedAtMs: Long = 0L
)

@Serializable
data class ClxPackageProgress(
    val completedUnitIds: List<String> = emptyList(),
    val exerciseResults: Map<String, ClxExerciseResult> = emptyMap(),
    val bookmarks: List<String> = emptyList(),
    val timestampNotes: List<ClxTimestampNote> = emptyList(),
    val prereqOverrides: List<String> = emptyList(),
    val lastUnitId: String? = null,
    val updatedAtMs: Long = 0L
)

@Serializable
data class ClxLibraryState(
    val activePackageId: String = "clx.boundaries.defense",
    val packages: Map<String, ClxPackage> = emptyMap(),
    val progressByPackage: Map<String, ClxPackageProgress> = emptyMap(),
    val updatedAtMs: Long = 0L
)

data class ClxImportDiff(
    val packageId: String,
    val previousVersion: String?,
    val incomingVersion: String,
    val addedUnitIds: List<String>,
    val updatedUnitIds: List<String>,
    val unchangedUnitIds: List<String>,
    val preservedProgressCount: Int,
    val preservedNotesCount: Int
)

sealed class ClxValidationResult {
    data class Valid(val pkg: ClxPackage) : ClxValidationResult()
    data class Invalid(val error: String) : ClxValidationResult()
}

object ClxLearningEngine {
    private const val MAX_BYTES = 2 * 1024 * 1024
    private val SAFE_ID_RE = Regex("^[a-zA-Z0-9._-]{2,80}$")
    private val SEMVER_RE = Regex("^\\d+\\.\\d+\\.\\d+(?:-[0-9A-Za-z.-]+)?$")
    private val LOCAL_REF_RE = Regex("^[a-zA-Z0-9._/-]+$")
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    val STARTER_PACKAGES: List<ClxPackage> = listOf(
        ClxPackage(
            manifest = ClxManifest(
                packageId = "clx.boundaries.defense",
                contentVersion = "1.0.0",
                title = "Ethical Boundaries & Manipulation Defense",
                subtitle = "Recognize pressure tactics, hold calm boundaries, and verify intent.",
                domainTags = listOf("psychology", "communication", "boundaries"),
                attribution = "Cairn Starter Pack (Non-Clinical)",
                difficultyRange = "Beginner -> Intermediate",
                offlineCapabilities = "HYBRID_ONLINE_VIDEO",
                nonAdvisoryNote = "Educational communication framework only — not clinical therapy, legal counsel, or diagnosis."
            ),
            modules = listOf(
                ClxModuleSpec(
                    id = "mod_bound_1",
                    title = "Spotting Pressure & Guilt Hooks",
                    description = "Pause before reacting when urgency or guilt enters a request.",
                    units = listOf(
                        ClxLearningUnit(
                            id = "unit_bound_101",
                            title = "The Delay-and-Name Technique",
                            summaryMarkdown = "High-pressure requests collapse your thinking window. Name the deadline neutrally instead of defending your entire calendar.",
                            keyTakeaways = listOf(
                                "Artificial urgency is a signal to slow down, not speed up.",
                                "Short, boring refusals give less surface area for counter-pressure."
                            ),
                            durationMinutes = 10,
                            mediaSlots = listOf(
                                ClxMediaSlot(
                                    id = "media_bound_1",
                                    label = "Assertive Boundary Roleplay (External Video)",
                                    kind = "external_video",
                                    externalUrl = "https://www.youtube.com/results?search_query=assertive+boundary+communication+skills",
                                    durationSec = 480,
                                    requiresInternet = true
                                )
                            ),
                            exercise = ClxExerciseSpec(
                                id = "ex_bound_101",
                                kind = "SCENARIO_DECISION",
                                prompt = "A colleague uses guilt to demand you redo their deck tonight. Which reply protects the boundary cleanly?",
                                options = listOf(
                                    "Stay up late to prove commitment.",
                                    "Write a 4-paragraph excuse.",
                                    "I cannot take that on tonight. I can review the outline for 15 minutes tomorrow.",
                                    "Ignore messages for a week."
                                ),
                                correctIndex = 2,
                                explanation = "A calm refusal paired with a bounded alternative resists guilt-framing without escalation."
                            )
                        ),
                        ClxLearningUnit(
                            id = "unit_bound_102",
                            title = "Separating Intent From Impact",
                            summaryMarkdown = "Track behavior across 3+ cycles and summarize verbal agreements in a concise written recap.",
                            keyTakeaways = listOf("Shared written records turn memory debates into objective facts."),
                            durationMinutes = 12,
                            mediaSlots = listOf(
                                ClxMediaSlot(
                                    id = "media_bound_2",
                                    label = "Offline Boundary Checklist Card",
                                    kind = "local_image",
                                    localRef = "packs/boundaries/written_recap_card.svg",
                                    requiresInternet = false
                                )
                            ),
                            exercise = ClxExerciseSpec(
                                id = "ex_bound_102",
                                kind = "FEYNMAN_EXPLAIN",
                                prompt = "Explain why written recaps reduce miscommunication risk.",
                                explanation = "Written agreements provide objective clarity for both sides."
                            ),
                            recommendedPrerequisites = listOf("unit_bound_101")
                        )
                    )
                )
            )
        ),
        ClxPackage(
            manifest = ClxManifest(
                packageId = "clx.rust.ownership",
                contentVersion = "1.0.0",
                title = "Rust Ownership & Lifetimes",
                subtitle = "Zero-cost memory safety through move semantics, borrowing, and scopes.",
                domainTags = listOf("computer-science", "programming", "rust"),
                difficultyRange = "Intermediate",
                prerequisites = listOf("Basic programming variables & functions"),
                offlineCapabilities = "FULL_OFFLINE"
            ),
            modules = listOf(
                ClxModuleSpec(
                    id = "mod_rust_1",
                    title = "Ownership & Borrowing Rules",
                    units = listOf(
                        ClxLearningUnit(
                            id = "unit_rust_101",
                            title = "Moves vs. Immutable Borrows",
                            summaryMarkdown = "Every heap value has one owner at a time. Passing &str borrows read-only access without moving ownership.",
                            keyTakeaways = listOf(
                                "Multiple &T immutable borrows OR one &mut T exclusive borrow.",
                                "Prefer &str when ownership is not needed."
                            ),
                            durationMinutes = 15,
                            exercise = ClxExerciseSpec(
                                id = "ex_rust_101",
                                kind = "SCENARIO_DECISION",
                                prompt = "You only need to inspect a String's length inside a helper function. Which parameter type should it accept?",
                                options = listOf("s: String", "s: &str", "s: &mut String", "s: Box<String>"),
                                correctIndex = 1,
                                explanation = "Borrowing as &str avoids moving ownership or cloning heap memory."
                            )
                        )
                    )
                )
            )
        ),
        ClxPackage(
            manifest = ClxManifest(
                packageId = "clx.photo.lighting",
                contentVersion = "1.0.0",
                title = "Natural Portrait Lighting & Composition",
                subtitle = "Read window light, shape contrast, and frame subjects cleanly.",
                domainTags = listOf("photography", "visual-craft"),
                difficultyRange = "Beginner",
                offlineCapabilities = "HYBRID_ONLINE_VIDEO"
            ),
            modules = listOf(
                ClxModuleSpec(
                    id = "mod_photo_1",
                    title = "Window Light & Shadow Falloff",
                    units = listOf(
                        ClxLearningUnit(
                            id = "unit_photo_101",
                            title = "45-Degree Side Light & Softness",
                            summaryMarkdown = "Move closer to a shaded window to enlarge the relative light source and soften shadow transitions.",
                            keyTakeaways = listOf("Turn off mixed overhead ceiling bulbs for neutral skin tones."),
                            durationMinutes = 12,
                            mediaSlots = listOf(
                                ClxMediaSlot(
                                    id = "media_photo_1",
                                    label = "Window Portrait Walkthrough (External Video)",
                                    kind = "external_video",
                                    externalUrl = "https://www.youtube.com/results?search_query=natural+window+light+portrait+photography",
                                    durationSec = 600,
                                    requiresInternet = true
                                )
                            ),
                            exercise = ClxExerciseSpec(
                                id = "ex_photo_101",
                                kind = "REAL_WORLD_CHALLENGE",
                                prompt = "Capture 3 portraits near one window: straight-on, 45-degree side-lit, and 90-degree split-lit.",
                                explanation = "Side-by-side angles build faster intuition than memorizing lighting jargon."
                            )
                        )
                    )
                )
            )
        )
    )

    fun defaultLibraryState(nowMs: Long = System.currentTimeMillis()): ClxLibraryState {
        val pkgMap = STARTER_PACKAGES.associateBy { it.manifest.packageId }
        val progMap = STARTER_PACKAGES.associate { pkg ->
            pkg.manifest.packageId to ClxPackageProgress(
                lastUnitId = pkg.modules.firstOrNull()?.units?.firstOrNull()?.id,
                updatedAtMs = nowMs
            )
        }
        return ClxLibraryState(
            activePackageId = STARTER_PACKAGES.firstOrNull()?.manifest?.packageId ?: "clx.boundaries.defense",
            packages = pkgMap,
            progressByPackage = progMap,
            updatedAtMs = nowMs
        )
    }

    fun isSafeHttpsUrl(raw: String): Boolean {
        return try {
            val uri = URI(raw.trim())
            uri.scheme?.equals("https", ignoreCase = true) == true && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    fun isSafeLocalRef(ref: String): Boolean {
        val t = ref.trim()
        if (t.isEmpty() || t.length > 240) return false
        if (t.contains("..") || t.startsWith("/") || t.contains("\\") || t.contains(":")) return false
        return LOCAL_REF_RE.matches(t)
    }

    fun formatMmSs(seconds: Int): String {
        val s = seconds.coerceAtLeast(0)
        return "%02d:%02d".format(s / 60, s % 60)
    }

    fun parseTimestampSeconds(input: String): Int {
        val trimmed = input.trim()
        trimmed.toIntOrNull()?.let { return it.coerceIn(0, 86_400) }
        val parts = trimmed.split(":").map { it.trim().toIntOrNull() }
        if (parts.size == 2 && parts[0] != null && parts[1] != null) {
            return ((parts[0] ?: 0) * 60 + (parts[1] ?: 0)).coerceIn(0, 86_400)
        }
        return 0
    }

    fun listUnits(pkg: ClxPackage): List<ClxLearningUnit> = pkg.modules.flatMap { it.units }

    fun validatePackageJson(rawJson: String): ClxValidationResult {
        if (rawJson.isBlank()) return ClxValidationResult.Invalid("Package JSON is empty.")
        if (rawJson.toByteArray(Charsets.UTF_8).size > MAX_BYTES) {
            return ClxValidationResult.Invalid("Package exceeds 2 MB safe limit.")
        }
        val rootObj = try {
            json.parseToJsonElement(rawJson) as? JsonObject
        } catch (e: Exception) {
            return ClxValidationResult.Invalid("Malformed JSON: ${e.message ?: "parse error"}")
        } ?: return ClxValidationResult.Invalid("Package root must be a JSON object.")

        val manifestObj = rootObj["manifest"] as? JsonObject
            ?: return ClxValidationResult.Invalid("Missing manifest object.")
        val modulesArr = rootObj["modules"] as? JsonArray
            ?: return ClxValidationResult.Invalid("Missing modules array.")

        val pkgId = manifestObj["packageId"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val version = manifestObj["contentVersion"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val title = manifestObj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (!SAFE_ID_RE.matches(pkgId)) return ClxValidationResult.Invalid("Invalid manifest.packageId.")
        if (!SEMVER_RE.matches(version)) return ClxValidationResult.Invalid("manifest.contentVersion must be SemVer.")
        if (title.isBlank()) return ClxValidationResult.Invalid("manifest.title is required.")

        val seenUnits = mutableSetOf<String>()
        val modules = mutableListOf<ClxModuleSpec>()
        for (modEl in modulesArr) {
            val modObj = modEl as? JsonObject ?: continue
            val modId = modObj["id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val modTitle = modObj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (!SAFE_ID_RE.matches(modId) || modTitle.isBlank()) {
                return ClxValidationResult.Invalid("Every module needs a safe id and title.")
            }
            val unitsArr = modObj["units"] as? JsonArray ?: continue
            val units = mutableListOf<ClxLearningUnit>()
            for (uEl in unitsArr) {
                val uObj = uEl as? JsonObject ?: continue
                val uId = uObj["id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val uTitle = uObj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (!SAFE_ID_RE.matches(uId) || uTitle.isBlank()) {
                    return ClxValidationResult.Invalid("Every unit needs a safe id and title.")
                }
                if (!seenUnits.add(uId)) {
                    return ClxValidationResult.Invalid("Duplicate unit id: $uId")
                }
                val slots = mutableListOf<ClxMediaSlot>()
                (uObj["mediaSlots"] as? JsonArray)?.forEach { sEl ->
                    val sObj = sEl as? JsonObject ?: return@forEach
                    val extUrl = sObj["externalUrl"]?.jsonPrimitive?.contentOrNull?.trim()
                    if (!extUrl.isNullOrBlank() && !isSafeHttpsUrl(extUrl)) {
                        return ClxValidationResult.Invalid("Unsafe URL rejected in unit $uId (https:// only).")
                    }
                    val localRef = sObj["localRef"]?.jsonPrimitive?.contentOrNull?.trim()
                    if (!localRef.isNullOrBlank() && !isSafeLocalRef(localRef)) {
                        return ClxValidationResult.Invalid("Unsafe localRef rejected in unit $uId.")
                    }
                    val kind = sObj["kind"]?.jsonPrimitive?.contentOrNull ?: "external_video"
                    slots += ClxMediaSlot(
                        id = sObj["id"]?.jsonPrimitive?.contentOrNull ?: DateTimeUtils.nextUniqueId("clx_m"),
                        label = sObj["label"]?.jsonPrimitive?.contentOrNull ?: "Reference media",
                        kind = kind,
                        externalUrl = extUrl,
                        localRef = localRef,
                        requiresInternet = kind == "external_video"
                    )
                }
                val exObj = uObj["exercise"] as? JsonObject
                units += ClxLearningUnit(
                    id = uId,
                    title = uTitle.take(160),
                    summaryMarkdown = uObj["summaryMarkdown"]?.jsonPrimitive?.contentOrNull?.take(8000).orEmpty(),
                    keyTakeaways = (uObj["keyTakeaways"] as? JsonArray)
                        ?.mapNotNull { it.jsonPrimitive.contentOrNull }?.take(12).orEmpty(),
                    durationMinutes = (uObj["durationMinutes"]?.jsonPrimitive?.intOrNull ?: 10).coerceIn(1, 240),
                    mediaSlots = slots,
                    exercise = ClxExerciseSpec(
                        id = exObj?.get("id")?.jsonPrimitive?.contentOrNull ?: "ex_$uId",
                        kind = exObj?.get("kind")?.jsonPrimitive?.contentOrNull ?: "RECALL_CARD",
                        prompt = exObj?.get("prompt")?.jsonPrimitive?.contentOrNull ?: "Explain $uTitle.",
                        options = (exObj?.get("options") as? JsonArray)
                            ?.mapNotNull { it.jsonPrimitive.contentOrNull }?.take(6).orEmpty(),
                        correctIndex = exObj?.get("correctIndex")?.jsonPrimitive?.intOrNull,
                        explanation = exObj?.get("explanation")?.jsonPrimitive?.contentOrNull ?: "Review your core takeaway."
                    ),
                    recommendedPrerequisites = (uObj["recommendedPrerequisites"] as? JsonArray)
                        ?.mapNotNull { it.jsonPrimitive.contentOrNull?.takeIf { p -> SAFE_ID_RE.matches(p) } }.orEmpty()
                )
            }
            modules += ClxModuleSpec(
                id = modId,
                title = modTitle.take(140),
                description = modObj["description"]?.jsonPrimitive?.contentOrNull?.take(500).orEmpty(),
                units = units
            )
        }
        if (modules.isEmpty() || seenUnits.isEmpty()) {
            return ClxValidationResult.Invalid("Package must contain at least one module with a unit.")
        }
        return ClxValidationResult.Valid(
            ClxPackage(
                manifest = ClxManifest(
                    packageId = pkgId,
                    contentVersion = version,
                    title = title.take(140),
                    subtitle = manifestObj["subtitle"]?.jsonPrimitive?.contentOrNull?.take(280).orEmpty(),
                    domainTags = (manifestObj["domainTags"] as? JsonArray)
                        ?.mapNotNull { it.jsonPrimitive.contentOrNull }?.take(8).orEmpty(),
                    license = manifestObj["license"]?.jsonPrimitive?.contentOrNull ?: "Custom",
                    attribution = manifestObj["attribution"]?.jsonPrimitive?.contentOrNull ?: "Imported pack",
                    offlineCapabilities = manifestObj["offlineCapabilities"]?.jsonPrimitive?.contentOrNull ?: "HYBRID_ONLINE_VIDEO",
                    nonAdvisoryNote = manifestObj["nonAdvisoryNote"]?.jsonPrimitive?.contentOrNull
                ),
                modules = modules
            )
        )
    }

    fun applyNonDestructiveImport(
        library: ClxLibraryState,
        incoming: ClxPackage,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<ClxLibraryState, ClxImportDiff> {
        val pkgId = incoming.manifest.packageId
        val prevPkg = library.packages[pkgId]
        val prevProg = library.progressByPackage[pkgId] ?: ClxPackageProgress(updatedAtMs = nowMs)
        val prevUnits = prevPkg?.let { listUnits(it).associateBy { u -> u.id } }.orEmpty()

        val added = mutableListOf<String>()
        val updated = mutableListOf<String>()
        val unchanged = mutableListOf<String>()
        for (unit in listUnits(incoming)) {
            val prev = prevUnits[unit.id]
            when {
                prev == null -> added += unit.id
                prev != unit -> updated += unit.id
                else -> unchanged += unit.id
            }
        }
        val diff = ClxImportDiff(
            packageId = pkgId,
            previousVersion = prevPkg?.manifest?.contentVersion,
            incomingVersion = incoming.manifest.contentVersion,
            addedUnitIds = added,
            updatedUnitIds = updated,
            unchangedUnitIds = unchanged,
            preservedProgressCount = prevProg.completedUnitIds.size,
            preservedNotesCount = prevProg.timestampNotes.size
        )
        val next = library.copy(
            activePackageId = pkgId,
            packages = library.packages + (pkgId to incoming),
            progressByPackage = library.progressByPackage + (
                pkgId to prevProg.copy(
                    lastUnitId = prevProg.lastUnitId ?: incoming.modules.firstOrNull()?.units?.firstOrNull()?.id,
                    updatedAtMs = nowMs
                )
            ),
            updatedAtMs = nowMs
        )
        return next to diff
    }

    fun exportPackageJson(
        pkg: ClxPackage,
        progress: ClxPackageProgress?,
        includePersonalArchive: Boolean
    ): String {
        if (!includePersonalArchive) {
            return json.encodeToString(pkg)
        }
        val baseObj = json.parseToJsonElement(json.encodeToString(pkg)).jsonObject
        val archiveObj = buildJsonObject {
            put("completedUnitIds", JsonArray((progress?.completedUnitIds.orEmpty()).map { JsonPrimitive(it) }))
            put("timestampNotesCount", progress?.timestampNotes?.size ?: 0)
            put("timestampNotes", json.parseToJsonElement(json.encodeToString(progress?.timestampNotes.orEmpty())))
        }
        val merged = JsonObject(baseObj + ("personalArchive" to archiveObj))
        return json.encodeToString(JsonElement.serializer(), merged)
    }

    fun sanitizeLibrary(state: ClxLibraryState?): ClxLibraryState {
        if (state == null || state.packages.isEmpty()) return defaultLibraryState()
        val mergedPackages = defaultLibraryState().packages + state.packages
        val active = if (mergedPackages.containsKey(state.activePackageId)) {
            state.activePackageId
        } else {
            mergedPackages.keys.firstOrNull() ?: "clx.boundaries.defense"
        }
        return state.copy(activePackageId = active, packages = mergedPackages)
    }
}
