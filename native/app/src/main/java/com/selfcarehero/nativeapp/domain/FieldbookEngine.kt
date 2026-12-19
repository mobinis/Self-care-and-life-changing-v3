package com.selfcarehero.nativeapp.domain

import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

data class FieldbookPurposeMeta(
    val id: String,
    val label: String,
    val shortDescription: String
)

data class FieldbookShapeMeta(
    val id: String,
    val label: String,
    val defaultPurpose: String,
    val oneLineHint: String,
    val recommendedReviewBehavior: String
)

data class FieldbookIntentOption(
    val key: String,
    val promptText: String,
    val previewTitle: String,
    val previewSnippet: String,
    val targetShape: String,
    val targetPurpose: String
)

data class FieldbookResolvedStep(
    val stepIndex: Int,
    val totalSteps: Int,
    val step: FieldbookStep,
    val ownerGuideId: String,
    val ownerGuideTitle: String,
    val isFromSubGuide: Boolean
)

data class FieldbookDeleteImpact(
    val guideId: String,
    val guideTitle: String,
    val referencedByGuideTitles: List<String>,
    val linkedTimeBlockCount: Int,
    val hasActiveReminder: Boolean,
    val useLogCount: Int,
    val linkedJournalCount: Int
)

data class FieldbookTodayCue(
    val guide: FieldbookGuide,
    val reasonLabel: String,
    val scheduledTime: String? = null,
    val linkedTimeBlockId: String? = null,
    val isDueFreshness: Boolean = false
)

data class FieldbookEvidenceSummary(
    val totalUses: Int,
    val workedCount: Int,
    val changedCount: Int,
    val triedCount: Int,
    val lastUsedDate: String?,
    val recentTakeaway: String?,
    val headline: String
)

data class FieldbookHomeProjection(
    val pickupGuides: List<FieldbookGuide>,
    val recentGuides: List<FieldbookGuide>,
    val filteredGuides: List<FieldbookGuide>,
    val unsortedCount: Int,
    val totalActiveCount: Int,
    val availableTags: List<String>,
    val availableContexts: List<String>
)

data class FieldbookLearningDigest(
    val windowDays: Int,
    val windowLabel: String,
    val guidesUsedCount: Int,
    val sessionsLogged: Int,
    val skillsPractisedNames: List<String>,
    val pathwaysPractisedNames: List<String>,
    val learnedReviewsCount: Int,
    val recallAttemptsCount: Int,
    val highlightedTakeaways: List<String>,
    val headline: String
)

object FieldbookEngine {

    val CONTEXT_CATEGORY_SUGGESTIONS: List<Pair<String, String>> = listOf(
        "Situations" to "During a tough conversation or meeting",
        "People" to "With family, teammates, or clients",
        "Places" to "In the kitchen, workshop, or transit",
        "Projects" to "While setting up, fixing, or preparing"
    )

    val CUSTOM_SECTION_OPTIONS: List<Pair<String, String>> = listOf(
        "steps" to "Ordered steps",
        "checklist" to "Any-order checklist",
        "notes" to "Reference & details",
        "links" to "Linked reusable guides"
    )

    val PURPOSE_CATALOG: List<FieldbookPurposeMeta> = listOf(
        FieldbookPurposeMeta(FieldbookPurposeIds.MAKE_DO, "Make / Do", "Recipes, checklists, builds & step sequences"),
        FieldbookPurposeMeta(FieldbookPurposeIds.REMEMBER, "Remember", "Quick cards, ratios & trusted references"),
        FieldbookPurposeMeta(FieldbookPurposeIds.DECIDE, "Decide", "Branching choices & social situations"),
        FieldbookPurposeMeta(FieldbookPurposeIds.PRACTISE, "Practise", "Skill paths & repeatable drills"),
        FieldbookPurposeMeta(FieldbookPurposeIds.FIX, "Fix", "First safe checks & troubleshooting")
    )

    val SHAPE_CATALOG: List<FieldbookShapeMeta> = listOf(
        FieldbookShapeMeta(
            id = FieldbookShapeIds.REMEMBER_CARD,
            label = "Quick Memory",
            defaultPurpose = FieldbookPurposeIds.REMEMBER,
            oneLineHint = "A single fact, ratio, or card you want at hand fast",
            recommendedReviewBehavior = "calm_refresh"
        ),
        FieldbookShapeMeta(
            id = FieldbookShapeIds.STEP_GUIDE,
            label = "Step-by-Step Guide",
            defaultPurpose = FieldbookPurposeIds.MAKE_DO,
            oneLineHint = "Ordered instructions you can follow cleanly",
            recommendedReviewBehavior = "none"
        ),
        FieldbookShapeMeta(
            id = FieldbookShapeIds.RECIPE,
            label = "Recipe",
            defaultPurpose = FieldbookPurposeIds.MAKE_DO,
            oneLineHint = "Ingredients, prep first, timing, heat, cues & storage",
            recommendedReviewBehavior = "none"
        ),
        FieldbookShapeMeta(
            id = FieldbookShapeIds.SITUATION_GUIDE,
            label = "Situation Guide",
            defaultPurpose = FieldbookPurposeIds.DECIDE,
            oneLineHint = "What to notice, say aloud, keep private, ask or avoid",
            recommendedReviewBehavior = "rehearse"
        ),
        FieldbookShapeMeta(
            id = FieldbookShapeIds.DECISION_GUIDE,
            label = "Decision Guide",
            defaultPurpose = FieldbookPurposeIds.DECIDE,
            oneLineHint = "Conditions, clear paths, Other & Not Sure branches",
            recommendedReviewBehavior = "calm_refresh"
        ),
        FieldbookShapeMeta(
            id = FieldbookShapeIds.SKILL_PATH,
            label = "Skill Path",
            defaultPurpose = FieldbookPurposeIds.PRACTISE,
            oneLineHint = "Milestones, reps and real-world practice evidence",
            recommendedReviewBehavior = "rehearse"
        ),
        FieldbookShapeMeta(
            id = FieldbookShapeIds.TROUBLESHOOTING_GUIDE,
            label = "Troubleshooting Guide",
            defaultPurpose = FieldbookPurposeIds.FIX,
            oneLineHint = "First safe checks, causes, stop signs & when to ask help",
            recommendedReviewBehavior = "check_source"
        ),
        FieldbookShapeMeta(
            id = FieldbookShapeIds.CHECKLIST,
            label = "Checklist",
            defaultPurpose = FieldbookPurposeIds.MAKE_DO,
            oneLineHint = "Order-flexible items you never want to miss",
            recommendedReviewBehavior = "none"
        ),
        FieldbookShapeMeta(
            id = FieldbookShapeIds.REFERENCE_GUIDE,
            label = "Reference Guide",
            defaultPurpose = FieldbookPurposeIds.REMEMBER,
            oneLineHint = "Safety-critical or trusted notes with source & check date",
            recommendedReviewBehavior = "check_source"
        ),
        FieldbookShapeMeta(
            id = FieldbookShapeIds.PROJECT_GUIDE,
            label = "Project Guide",
            defaultPurpose = FieldbookPurposeIds.MAKE_DO,
            oneLineHint = "Master guide linking reusable sub-guides without copying",
            recommendedReviewBehavior = "none"
        )
    )

    val INTENT_OPTIONS: List<FieldbookIntentOption> = listOf(
        FieldbookIntentOption(
            key = "remember",
            promptText = "I want to remember something",
            previewTitle = "Quick Ratio Card",
            previewSnippet = "Takeaway · why it matters · recall cue · personal example",
            targetShape = FieldbookShapeIds.REMEMBER_CARD,
            targetPurpose = FieldbookPurposeIds.REMEMBER
        ),
        FieldbookIntentOption(
            key = "order",
            promptText = "I want to do something in order",
            previewTitle = "Step-by-Step Sequence",
            previewSnippet = "Step 1 -> Step 2 -> Sensory cue + optional timer",
            targetShape = FieldbookShapeIds.STEP_GUIDE,
            targetPurpose = FieldbookPurposeIds.MAKE_DO
        ),
        FieldbookIntentOption(
            key = "recipe",
            promptText = "I want to cook or prepare food",
            previewTitle = "Kitchen Recipe Layout",
            previewSnippet = "Prep first · Ingredients · Timing & heat · Storage",
            targetShape = FieldbookShapeIds.RECIPE,
            targetPurpose = FieldbookPurposeIds.MAKE_DO
        ),
        FieldbookIntentOption(
            key = "situation",
            promptText = "I need help in a situation",
            previewTitle = "Calm Situation Script",
            previewSnippet = "What to notice · Words to say · Private prep · Exit cue",
            targetShape = FieldbookShapeIds.SITUATION_GUIDE,
            targetPurpose = FieldbookPurposeIds.DECIDE
        ),
        FieldbookIntentOption(
            key = "decide",
            promptText = "I need to choose what to do",
            previewTitle = "Branching Decision Map",
            previewSnippet = "If condition A -> Path 1 · Signs to pause · Not sure",
            targetShape = FieldbookShapeIds.DECISION_GUIDE,
            targetPurpose = FieldbookPurposeIds.DECIDE
        ),
        FieldbookIntentOption(
            key = "practise",
            promptText = "I want to get better at something",
            previewTitle = "Skill Practice Path",
            previewSnippet = "Milestones · Rep hints · Real-session evidence",
            targetShape = FieldbookShapeIds.SKILL_PATH,
            targetPurpose = FieldbookPurposeIds.PRACTISE
        ),
        FieldbookIntentOption(
            key = "fix",
            promptText = "I need to figure out why something is not working",
            previewTitle = "Safe Troubleshooting Tree",
            previewSnippet = "First safe checks -> Likely causes -> When to stop",
            targetShape = FieldbookShapeIds.TROUBLESHOOTING_GUIDE,
            targetPurpose = FieldbookPurposeIds.FIX
        )
    )

    fun shapeMeta(shapeId: String): FieldbookShapeMeta =
        SHAPE_CATALOG.firstOrNull { it.id == shapeId } ?: SHAPE_CATALOG[1]

    fun purposeMeta(purposeId: String): FieldbookPurposeMeta =
        PURPOSE_CATALOG.firstOrNull { it.id == purposeId } ?: PURPOSE_CATALOG.first()

    fun orderedPurposes(prefs: FieldbookPreferences?): List<FieldbookPurposeMeta> {
        val byId = PURPOSE_CATALOG.associateBy { it.id }
        val customOrder = prefs?.purposeOrder.orEmpty()
        val picked = customOrder.mapNotNull { byId[it] }
        val missing = PURPOSE_CATALOG.filter { meta -> picked.none { it.id == meta.id } }
        return picked + missing
    }

    /**
     * 3-question "I'm not sure" helper that recommends the closest shape in plain language.
     * Supports "unsure" / "other" safely at any step.
     */
    fun recommendShapeForUnsureAnswers(
        goalKind: String,
        orderKind: String,
        domainKind: String
    ): FieldbookShapeMeta {
        return when {
            domainKind == "kitchen" -> shapeMeta(FieldbookShapeIds.RECIPE)
            domainKind == "social" || goalKind == "respond" -> shapeMeta(FieldbookShapeIds.SITUATION_GUIDE)
            domainKind == "repair" || goalKind == "solve" -> shapeMeta(FieldbookShapeIds.TROUBLESHOOTING_GUIDE)
            orderKind == "if_then" -> shapeMeta(FieldbookShapeIds.DECISION_GUIDE)
            orderKind == "single_card" || goalKind == "understand" -> shapeMeta(FieldbookShapeIds.REMEMBER_CARD)
            orderKind == "flexible_list" -> shapeMeta(FieldbookShapeIds.CHECKLIST)
            goalKind == "practise" -> shapeMeta(FieldbookShapeIds.SKILL_PATH)
            domainKind == "project" || goalKind == "project" -> shapeMeta(FieldbookShapeIds.PROJECT_GUIDE)
            goalKind == "act" && orderKind == "strict_order" -> shapeMeta(FieldbookShapeIds.STEP_GUIDE)
            else -> shapeMeta(FieldbookShapeIds.STEP_GUIDE)
        }
    }

    fun isGuideUsableReady(guide: FieldbookGuide): Boolean {
        if (guide.title.isBlank()) return false
        return when (guide.shape) {
            FieldbookShapeIds.REMEMBER_CARD -> {
                val card = guide.rememberCard
                (card?.whatToRemember?.isNotBlank() == true) || guide.summary.isNotBlank() || guide.referenceNotes.isNotBlank()
            }
            FieldbookShapeIds.RECIPE -> {
                val rec = guide.recipe
                rec != null && (rec.ingredients.isNotEmpty() || guide.steps.isNotEmpty() || rec.prepFirstSteps.isNotEmpty())
            }
            FieldbookShapeIds.SITUATION_GUIDE -> {
                val sit = guide.situation
                sit != null && (sit.sayAloudPhrases.isNotEmpty() || sit.whatToNotice.isNotEmpty() || sit.beforeSteps.isNotEmpty() || sit.duringSteps.isNotEmpty())
            }
            FieldbookShapeIds.DECISION_GUIDE -> {
                val dec = guide.decision
                dec != null && (dec.branches.isNotEmpty() || dec.question.isNotBlank())
            }
            FieldbookShapeIds.TROUBLESHOOTING_GUIDE -> {
                val ts = guide.troubleshoot
                ts != null && (ts.firstSafeChecks.isNotEmpty() || ts.causes.isNotEmpty() || ts.stopConditions.isNotEmpty())
            }
            FieldbookShapeIds.SKILL_PATH -> {
                val sp = guide.skillPath
                sp != null && (sp.milestones.isNotEmpty() || guide.steps.isNotEmpty())
            }
            FieldbookShapeIds.CHECKLIST -> {
                guide.checklistItems.isNotEmpty() || guide.checklistGroups.any { it.items.isNotEmpty() }
            }
            FieldbookShapeIds.REFERENCE_GUIDE -> {
                val ref = guide.referenceGuide
                (ref?.coreInfo?.isNotBlank() == true) || guide.referenceNotes.isNotBlank() || guide.summary.isNotBlank()
            }
            FieldbookShapeIds.PROJECT_GUIDE -> {
                val proj = guide.projectGuide
                (proj != null && (proj.phases.isNotEmpty() || proj.checkpoints.isNotEmpty())) || guide.linkedGuideIds.isNotEmpty() || guide.steps.isNotEmpty()
            }
            else -> guide.steps.isNotEmpty() || guide.summary.isNotBlank() || guide.referenceNotes.isNotBlank()
        }
    }

    fun initialCollections(nowMs: Long = System.currentTimeMillis()): List<FieldbookCollection> = listOf(
        FieldbookCollection(
            id = "fb_col_home",
            name = "Home & Kitchen",
            description = "Everyday cooking ratios, tools & care",
            purposeHint = FieldbookPurposeIds.MAKE_DO,
            sortOrder = 0,
            createdAtMs = nowMs
        ),
        FieldbookCollection(
            id = "fb_col_people",
            name = "Conversations & Decisions",
            description = "Steady phrases, boundaries & choices under pressure",
            purposeHint = FieldbookPurposeIds.DECIDE,
            sortOrder = 1,
            createdAtMs = nowMs
        ),
        FieldbookCollection(
            id = "fb_col_repair",
            name = "Safety & Quick Fixes",
            description = "Calm first checks before calling help or guessing",
            purposeHint = FieldbookPurposeIds.FIX,
            sortOrder = 2,
            createdAtMs = nowMs
        )
    )

    fun initialStarterGuides(
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): List<FieldbookGuide> = listOf(
        FieldbookGuide(
            id = "fb_seed_skillet",
            title = "5-Minute Pan Sauce & Deglaze",
            purpose = FieldbookPurposeIds.MAKE_DO,
            shape = FieldbookShapeIds.RECIPE,
            summary = "Turn fond left in a skillet into a glossy pan sauce right after searing.",
            whenToUse = "Right after cooking chicken, mushrooms, or tofu in stainless steel or cast iron.",
            collectionId = "fb_col_home",
            tags = listOf("cooking", "weeknight", "sauce"),
            contextTags = listOf("Places: Kitchen"),
            pinned = true,
            estimatedMinutes = 6,
            recipe = FieldbookRecipeBlock(
                servings = "2 servings",
                prepMinutes = 2,
                cookMinutes = 5,
                equipment = listOf("10-inch skillet", "Wooden spatula", "Small whisk"),
                ingredients = listOf(
                    FieldbookIngredient("ing_1", "Shallot or garlic, finely minced", "1", "tbsp", "Mince before turning up heat", "2 tbsp finely diced onion", optional = false),
                    FieldbookIngredient("ing_2", "Broth or stock (plus splash of vinegar/lemon)", "1/2", "cup", "Measure in a cup beside stove", "Water + 1/2 tsp miso paste", optional = false),
                    FieldbookIngredient("ing_3", "Cold unsalted butter, cubed", "1.5", "tbsp", "Keep chilled until flame is OFF", "1 tbsp olive oil", optional = false),
                    FieldbookIngredient("ing_4", "Fresh thyme or black pepper", "1", "pinch", "Chop ahead", "Dried thyme", optional = true)
                ),
                prepFirstSteps = listOf(
                    "Set measured liquid and cold butter beside the stove before resting the protein.",
                    "Pour off excess burnt oil if dark; keep golden-brown fond in the pan."
                ),
                heatAndTiming = "Medium heat to soften aromatics (~45s), medium-high to reduce stock (~2m), burner OFF before swirling butter.",
                sensoryCues = listOf(
                    "Aromatics smell sweet, not acrid (~30–45s)",
                    "Bubbles slow and thicken to coat the back of a spoon"
                ),
                substitutions = listOf("No shallots -> 1 scallion white", "Dairy-free -> swirl 1 tsp tahini off-heat"),
                storageNotes = "Best used immediately; leftover sauce reheats gently over low heat with 1 tsp water."
            ),
            steps = listOf(
                FieldbookStep("st_sk_1", "Remove main item & lower heat", "Transfer protein to a warm plate and drop pan to medium.", true, 20, "Pan sizzles gently instead of smoking"),
                FieldbookStep("st_sk_2", "Soften minced aromatics", "Stir shallot or garlic in residual fat with a pinch of salt.", true, 45, "Fragrant, translucent edges"),
                FieldbookStep("st_sk_3", "Deglaze & scrape fond", "Pour in broth while scraping browned bits loose with a flat wooden edge.", true, 120, "No sticking bits remain; liquid reduces by half"),
                FieldbookStep("st_sk_4", "Off-heat butter emulsion", "Turn burner completely OFF, then swirl in cold butter until glossy.", true, 30, "Velvety sheen that coats spoon", "Wait until boiling stops before adding butter so it stays emulsified")
            ),
            isSampleStarter = true,
            createdAtMs = nowMs - 86_400_000L * 4,
            updatedAtMs = nowMs - 86_400_000L * 2
        ),
        FieldbookGuide(
            id = "fb_seed_boundary",
            title = "Calm Pushback When Asked for Extra Scope",
            purpose = FieldbookPurposeIds.DECIDE,
            shape = FieldbookShapeIds.SITUATION_GUIDE,
            summary = "Acknowledge the request without over-apologizing or silently absorbing unscheduled work.",
            whenToUse = "When someone asks 'can you quickly add this too?' right before a deadline.",
            collectionId = "fb_col_people",
            tags = listOf("boundaries", "work", "communication"),
            contextTags = listOf("Situations: Scope change", "People: Teammates"),
            estimatedMinutes = 3,
            situation = FieldbookSituationBlock(
                intention = "Protect quality and existing commitments without sounding defensive.",
                whatToNotice = listOf(
                    "Tightness in shoulders or urge to say 'sure, no problem' automatically",
                    "Whether the request changes quality, timeline, or an existing promise"
                ),
                beforeSteps = listOf(
                    "List the 1–2 commitments already occupying today's open hours.",
                    "Decide the earliest realistic trade-off date before replying."
                ),
                duringSteps = listOf(
                    "Pause one breath instead of replying in the same second.",
                    "Show the real trade-off cleanly without defending your calendar."
                ),
                afterSteps = listOf(
                    "Confirm the agreed trade-off in 1 short written line so memory doesn't drift."
                ),
                sayAloudPhrases = listOf(
                    "I can take that on. Which existing piece should slide to Thursday so this lands cleanly?",
                    "Let me check my afternoon blocks and send you a realistic time within 20 minutes."
                ),
                privatePrepNotes = "Avoid explaining personal energy or listing every micro-task; keep the constraint factual and calm.",
                questionsToAsk = listOf(
                    "What is the smallest version needed for tomorrow?",
                    "If this moves first, which current deliverable waits?"
                ),
                avoidList = listOf(
                    "Instant 'yes' followed by quiet resentment",
                    "Long apologetic paragraphs"
                ),
                boundaryOrExit = "If pressed for both at full scope today: 'To keep both accurate, I need either until Friday or a narrower scope today.'",
                unsureBranch = "Buy thinking time with 'Let me verify my open blocks and reply by 2 PM' before committing."
            ),
            isSampleStarter = true,
            createdAtMs = nowMs - 86_400_000L * 3,
            updatedAtMs = nowMs - 86_400_000L
        ),
        FieldbookGuide(
            id = "fb_seed_breaker",
            title = "Home Power Tripped (Safe Reset Checks)",
            purpose = FieldbookPurposeIds.FIX,
            shape = FieldbookShapeIds.TROUBLESHOOTING_GUIDE,
            summary = "Step-by-step safe checks when one room or appliance suddenly loses power.",
            whenToUse = "Before flipping breakers repeatedly or guessing which outlet overloaded.",
            collectionId = "fb_col_repair",
            tags = listOf("home", "electrical", "safety"),
            contextTags = listOf("Places: Home"),
            estimatedMinutes = 5,
            safetyCritical = true,
            sourceAttribution = "Residential Electrical Safety Basics (Local Homeowner Manual)",
            lastCheckedDate = todayStr,
            troubleshoot = FieldbookTroubleshootBlock(
                firstSafeChecks = listOf(
                    "Keep hands dry and stand on a dry surface before opening the panel.",
                    "Unplug high-wattage heat appliances (kettle, space heater, iron) on that circuit first."
                ),
                causes = listOf(
                    FieldbookTroubleshootCause(
                        id = "cause_gfci",
                        symptom = "Breaker looks ON, only bathroom/kitchen outlets are dead",
                        likelyCause = "A GFCI outlet reset button tripped upstream",
                        fixSteps = listOf(
                            "Check nearby kitchen, bath, balcony or garage outlets for a small RESET button.",
                            "Press RESET firmly until it clicks."
                        )
                    ),
                    FieldbookTroubleshootCause(
                        id = "cause_overload",
                        symptom = "Single breaker handle sits in middle/OFF position",
                        likelyCause = "Circuit overload (too many heating devices on one loop)",
                        fixSteps = listOf(
                            "Unplug heavy appliances in that room.",
                            "Push breaker switch fully to OFF first, then firmly back to ON."
                        )
                    )
                ),
                stopConditions = listOf(
                    "Burning smell, scorch marks, buzzing sound, or warm panel cover",
                    "Breaker trips again immediately with everything unplugged"
                ),
                whenToAskHelp = "Stop immediately and call a licensed electrician if any stop condition appears."
            ),
            isSampleStarter = true,
            createdAtMs = nowMs - 86_400_000L * 2,
            updatedAtMs = nowMs - 86_400_000L
        ),
        FieldbookGuide(
            id = "fb_seed_rehydration",
            title = "Simple Oral Rehydration Ratio",
            purpose = FieldbookPurposeIds.REMEMBER,
            shape = FieldbookShapeIds.REFERENCE_GUIDE,
            summary = "1 liter clean water + 6 level tsp sugar + 1/2 level tsp salt.",
            whenToUse = "Hot weather fatigue, long travel, or stomach recovery when electrolyte packets aren't nearby.",
            collectionId = "fb_col_repair",
            tags = listOf("health", "ratio", "travel"),
            contextTags = listOf("Situations: Travel & recovery"),
            estimatedMinutes = 2,
            safetyCritical = true,
            sourceAttribution = "WHO Standard Homemade Rehydration Reference",
            lastCheckedDate = todayStr,
            referenceNotes = "Always use level spoons (never heaped). Taste should be no saltier than tears. For infants or persistent illness, seek medical care.",
            referenceGuide = FieldbookReferenceBlock(
                coreInfo = "1 liter (1000 ml) clean drinking water + 6 level teaspoons sugar + 1/2 level teaspoon salt.",
                definitions = listOf("Level spoon = scraped flat with the back of a knife, not heaped."),
                examples = listOf("500 ml bottle fallback: 3 level tsp sugar + 1/4 level tsp salt."),
                exceptions = listOf("Do not add extra salt; seek medical attention for persistent vomiting or infants.")
            ),
            reminder = FieldbookReminderConfig(
                mode = "interval_days",
                intervalDays = 90,
                reviewBehavior = "check_source",
                nextDueDate = DateTimeUtils.addDays(todayStr, 90)
            ),
            isSampleStarter = true,
            createdAtMs = nowMs - 86_400_000L,
            updatedAtMs = nowMs - 86_400_000L
        ),
        FieldbookGuide(
            id = "fb_seed_pan_hot",
            title = "Cast Iron Holds Heat After Off",
            purpose = FieldbookPurposeIds.REMEMBER,
            shape = FieldbookShapeIds.REMEMBER_CARD,
            summary = "Always grab the handle with a dry folded towel, even 10 minutes after turning off the burner.",
            whenToUse = "Anytime reaching for cast-iron or stainless skillet handles on the stove.",
            collectionId = "fb_col_home",
            tags = listOf("kitchen", "safety", "habit"),
            contextTags = listOf("Places: Kitchen"),
            estimatedMinutes = 1,
            rememberCard = FieldbookRememberBlock(
                whatToRemember = "The handle stays hot long after the flame is off — keep a dry cloth over it.",
                whyItMatters = "Wet towels flash-steam and burn immediately; heavy skillets hold thermal mass.",
                recallCue = "See iron handle -> reach for dry towel first.",
                personalExample = "Lay a dry cloth across the handle the moment the skillet leaves the oven or finishes searing."
            ),
            isSampleStarter = true,
            createdAtMs = nowMs - 86_400_000L,
            updatedAtMs = nowMs - 86_400_000L
        )
    )

    fun activeGuides(state: AppState): List<FieldbookGuide> =
        state.fieldbookGuides.orEmpty().filter { !it.archived }

    fun allGuides(state: AppState): List<FieldbookGuide> =
        state.fieldbookGuides.orEmpty()

    fun matchesSearch(
        guide: FieldbookGuide,
        query: String,
        collectionName: String? = null
    ): Boolean {
        val tokens = query.trim().lowercase(Locale.US).split(" ").filter { it.isNotBlank() }
        if (tokens.isEmpty()) return true
        val haystack = buildString {
            append(guide.title).append(' ')
            append(guide.summary).append(' ')
            append(guide.whenToUse).append(' ')
            append(guide.referenceNotes).append(' ')
            append(guide.sourceAttribution).append(' ')
            append(collectionName.orEmpty()).append(' ')
            append(guide.tags.joinToString(" ")).append(' ')
            append(guide.contextTags.joinToString(" ")).append(' ')
            append(guide.checklistItems.joinToString(" ")).append(' ')
            guide.checklistGroups.forEach { g ->
                append(g.groupTitle).append(' ').append(g.items.joinToString(" ")).append(' ')
            }
            guide.rememberCard?.let { rc ->
                append(rc.whatToRemember).append(' ').append(rc.whyItMatters).append(' ')
                append(rc.recallCue).append(' ').append(rc.personalExample).append(' ')
            }
            guide.steps.forEach { st ->
                append(st.title).append(' ').append(st.detail).append(' ').append(st.sensoryCue).append(' ').append(st.warningNote).append(' ')
            }
            guide.recipe?.let { r ->
                append(r.heatAndTiming).append(' ').append(r.storageNotes).append(' ')
                append(r.equipment.joinToString(" ")).append(' ')
                append(r.prepFirstSteps.joinToString(" ")).append(' ')
                append(r.sensoryCues.joinToString(" ")).append(' ')
                append(r.substitutions.joinToString(" ")).append(' ')
                r.ingredients.forEach { ing ->
                    append(ing.name).append(' ').append(ing.prepFirstNote).append(' ').append(ing.substitution).append(' ')
                }
            }
            guide.situation?.let { s ->
                append(s.intention).append(' ').append(s.privatePrepNotes).append(' ').append(s.boundaryOrExit).append(' ').append(s.unsureBranch).append(' ')
                append(s.whatToNotice.joinToString(" ")).append(' ')
                append(s.sayAloudPhrases.joinToString(" ")).append(' ')
                append(s.questionsToAsk.joinToString(" ")).append(' ')
                append(s.avoidList.joinToString(" ")).append(' ')
                append(s.beforeSteps.joinToString(" ")).append(' ').append(s.duringSteps.joinToString(" ")).append(' ').append(s.afterSteps.joinToString(" ")).append(' ')
            }
            guide.decision?.let { d ->
                append(d.question).append(' ').append(d.otherPathNote).append(' ').append(d.unsurePathNote).append(' ').append(d.chosenOutcome).append(' ')
                append(d.signsToPause.joinToString(" ")).append(' ')
                d.branches.forEach { b ->
                    append(b.conditionLabel).append(' ').append(b.chosenPath).append(' ').append(b.consequences).append(' ')
                }
            }
            guide.troubleshoot?.let { t ->
                append(t.whenToAskHelp).append(' ')
                append(t.firstSafeChecks.joinToString(" ")).append(' ').append(t.stopConditions.joinToString(" ")).append(' ')
                t.causes.forEach { c ->
                    append(c.symptom).append(' ').append(c.likelyCause).append(' ').append(c.fixSteps.joinToString(" ")).append(' ')
                }
            }
            guide.skillPath?.let { sp ->
                append(sp.whyItMatters).append(' ').append(sp.currentComfort).append(' ')
                append(sp.practiceRepsHint).append(' ').append(sp.selfCheckQuestion).append(' ')
                append(sp.milestones.joinToString(" ")).append(' ').append(sp.examples.joinToString(" ")).append(' ')
                append(sp.progressEvidenceNotes.joinToString(" ")).append(' ')
            }
            guide.referenceGuide?.let { rg ->
                append(rg.coreInfo).append(' ').append(rg.definitions.joinToString(" ")).append(' ')
                append(rg.examples.joinToString(" ")).append(' ').append(rg.exceptions.joinToString(" ")).append(' ')
            }
            guide.projectGuide?.let { pg ->
                append(pg.outcome).append(' ').append(pg.dependencies.joinToString(" ")).append(' ')
                append(pg.checkpoints.joinToString(" ")).append(' ')
                pg.phases.forEach { ph ->
                    append(ph.title).append(' ').append(ph.dependencyNote).append(' ').append(ph.checkpoint).append(' ')
                }
            }
        }.lowercase(Locale.US)
        return tokens.all { haystack.contains(it) }
    }

    fun buildHomeProjection(
        guides: List<FieldbookGuide>,
        collections: List<FieldbookCollection>,
        preferences: FieldbookPreferences?,
        query: String,
        purposeFilter: String = FieldbookPurposeIds.ALL,
        collectionFilter: String = "all", // "all" | "unsorted" | collectionId
        includeArchived: Boolean = false,
        shapeFilter: String = "all",
        tagFilter: String = "all",
        contextFilter: String = "all",
        statusFilter: String = "all", // "all" | "pinned" | "in_progress" | "recent" | "due"
        sortBy: String = preferences?.sortBy ?: FieldbookSortModes.EDITED,
        todayStr: String = DateTimeUtils.todayStr()
    ): FieldbookHomeProjection {
        val collectionMap = collections.associateBy { it.id }
        val pool = if (includeArchived) guides else guides.filter { !it.archived }

        val recentIdsSet = preferences?.recentGuideIds.orEmpty().toSet()

        val filtered = pool.filter { g ->
            val purposeOk = purposeFilter == FieldbookPurposeIds.ALL || g.purpose == purposeFilter
            val colOk = when (collectionFilter) {
                "all" -> true
                "unsorted" -> g.collectionId.isNullOrBlank() || collectionMap[g.collectionId] == null
                else -> g.collectionId == collectionFilter
            }
            val shapeOk = shapeFilter == "all" || g.shape == shapeFilter
            val tagOk = tagFilter == "all" || g.tags.any { it.equals(tagFilter, ignoreCase = true) }
            val ctxOk = contextFilter == "all" || g.contextTags.any { it.equals(contextFilter, ignoreCase = true) }
            val statusOk = when (statusFilter) {
                "pinned" -> g.pinned
                "in_progress" -> g.inProgressStepMode
                "recent" -> g.id in recentIdsSet || g.lastUsedAtMs != null
                "due" -> isGuideDueOnDate(g, todayStr)
                else -> true
            }
            purposeOk && colOk && shapeOk && tagOk && ctxOk && statusOk &&
                matchesSearch(g, query, g.collectionId?.let { collectionMap[it]?.name })
        }

        val comparator = when (sortBy) {
            FieldbookSortModes.TITLE -> compareByDescending<FieldbookGuide> { it.pinned }
                .thenBy { it.title.lowercase(Locale.US) }
            FieldbookSortModes.USED -> compareByDescending<FieldbookGuide> { it.pinned }
                .thenByDescending { it.lastUsedAtMs ?: 0L }
                .thenByDescending { it.useCount }
            FieldbookSortModes.CREATED -> compareByDescending<FieldbookGuide> { it.pinned }
                .thenByDescending { it.createdAtMs }
            else -> compareByDescending<FieldbookGuide> { it.pinned }
                .thenByDescending { it.inProgressStepMode }
                .thenByDescending { max(it.lastUsedAtMs ?: 0L, it.updatedAtMs) }
        }
        val sortedFiltered = filtered.sortedWith(comparator)

        val pickup = pool
            .filter { it.pinned || it.inProgressStepMode || (it.lastUsedAtMs != null) || isGuideDueOnDate(it, todayStr) }
            .sortedWith(
                compareByDescending<FieldbookGuide> { it.inProgressStepMode }
                    .thenByDescending { it.pinned }
                    .thenByDescending { isGuideDueOnDate(it, todayStr) }
                    .thenByDescending { it.lastUsedAtMs ?: it.updatedAtMs }
            )
            .take(6)

        val recentIds = preferences?.recentGuideIds.orEmpty()
        val byId = pool.associateBy { it.id }
        val recent = if (recentIds.isNotEmpty()) {
            recentIds.mapNotNull { byId[it] }.take(5)
        } else {
            pool.filter { it.lastUsedAtMs != null }.sortedByDescending { it.lastUsedAtMs ?: 0L }.take(5)
        }

        val unsortedCount = pool.count { it.collectionId.isNullOrBlank() || collectionMap[it.collectionId] == null }
        val allTags = pool.flatMap { it.tags }.map { it.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
        val allContexts = pool.flatMap { it.contextTags }.map { it.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
        return FieldbookHomeProjection(
            pickupGuides = pickup,
            recentGuides = recent,
            filteredGuides = sortedFiltered,
            unsortedCount = unsortedCount,
            totalActiveCount = pool.size,
            availableTags = allTags,
            availableContexts = allContexts
        )
    }

    fun pickupNextUseLabel(guide: FieldbookGuide, todayCues: List<FieldbookTodayCue> = emptyList()): String {
        val matchingCue = todayCues.firstOrNull { it.guide.id == guide.id }
        return when {
            guide.inProgressStepMode -> "Paused at step ${guide.lastStepIndex + 1}"
            matchingCue?.scheduledTime != null -> "${matchingCue.reasonLabel} · ${matchingCue.scheduledTime}"
            matchingCue != null -> matchingCue.reasonLabel
            guide.whenToUse.isNotBlank() -> guide.whenToUse
            else -> shapeMeta(guide.shape).label
        }
    }

    fun recentActivitySubtitle(guide: FieldbookGuide, useLogs: List<FieldbookUseLog>): String {
        val latest = useLogs.firstOrNull { it.guideId == guide.id }
        return when {
            latest != null && !latest.linkedJournalEntryId.isNullOrBlank() -> "Reflected in Journal · ${latest.dateStr}"
            latest != null && !latest.linkedTimeBlockId.isNullOrBlank() -> "Used in Time Block · ${latest.dateStr}"
            latest != null -> "${latest.outcome.replace('_', ' ').replaceFirstChar { it.uppercaseChar() }} · ${latest.dateStr}"
            guide.lastUsedDate != null -> "Used · ${guide.lastUsedDate}"
            else -> "Opened recently"
        }
    }

    /**
     * Prevents circular links between guides (direct linkedGuideIds, step subGuideIds, project phases, etc.).
     */
    fun canLinkChildGuide(
        guides: List<FieldbookGuide>,
        parentGuideId: String,
        candidateChildId: String
    ): Boolean {
        if (parentGuideId.isBlank() || candidateChildId.isBlank() || parentGuideId == candidateChildId) {
            return false
        }
        val byId = guides.associateBy { it.id }
        if (byId[candidateChildId] == null) return false

        val visited = hashSetOf<String>()
        val queue = ArrayDeque<String>()
        queue.add(candidateChildId)
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            if (cur == parentGuideId) return false
            if (!visited.add(cur)) continue
            val g = byId[cur] ?: continue
            collectChildGuideIds(g).forEach { nextId ->
                if (nextId !in visited) queue.add(nextId)
            }
        }
        return true
    }

    fun collectChildGuideIds(guide: FieldbookGuide): List<String> {
        val ids = linkedSetOf<String>()
        ids.addAll(guide.linkedGuideIds.filter { it.isNotBlank() && it != guide.id })
        guide.steps.mapNotNull { it.subGuideId?.takeIf { sid -> sid.isNotBlank() && sid != guide.id } }.forEach { ids.add(it) }
        guide.decision?.branches?.mapNotNull { it.subGuideId?.takeIf { sid -> sid.isNotBlank() && sid != guide.id } }?.forEach { ids.add(it) }
        guide.troubleshoot?.causes?.mapNotNull { it.subGuideId?.takeIf { sid -> sid.isNotBlank() && sid != guide.id } }?.forEach { ids.add(it) }
        guide.projectGuide?.phases?.forEach { phase ->
            phase.linkedGuideIds.filter { it.isNotBlank() && it != guide.id }.forEach { ids.add(it) }
        }
        return ids.toList()
    }

    fun resolveLinkedGuides(
        guides: List<FieldbookGuide>,
        parentGuide: FieldbookGuide
    ): List<FieldbookGuide> {
        val byId = guides.associateBy { it.id }
        return collectChildGuideIds(parentGuide).mapNotNull { byId[it] }
    }

    /**
     * Resolves a runnable Step-by-Step sequence, smoothly unfolding linked sub-guide steps
     * by reference without copying content into the parent guide, guarded against cycles.
     */
    fun buildStepSequence(
        guides: List<FieldbookGuide>,
        rootGuide: FieldbookGuide
    ): List<FieldbookResolvedStep> {
        val byId = guides.associateBy { it.id }
        val raw = mutableListOf<Triple<FieldbookStep, String, String>>()
        val visited = hashSetOf<String>()

        fun walk(g: FieldbookGuide, depth: Int) {
            if (depth > 3 || !visited.add(g.id)) return
            val effectiveSteps = when {
                g.steps.isNotEmpty() -> g.steps
                g.checklistGroups.isNotEmpty() -> g.checklistGroups.flatMapIndexed { gIdx, grp ->
                    grp.items.mapIndexed { iIdx, txt ->
                        FieldbookStep(
                            id = "${g.id}_grp_${gIdx}_$iIdx",
                            title = if (grp.groupTitle.isNotBlank()) "${grp.groupTitle}: $txt" else txt,
                            orderRequired = false
                        )
                    }
                }
                g.checklistItems.isNotEmpty() -> g.checklistItems.mapIndexed { idx, txt ->
                    FieldbookStep(id = "${g.id}_chk_$idx", title = txt, detail = "", orderRequired = false)
                }
                g.skillPath != null && g.skillPath.milestones.isNotEmpty() -> g.skillPath.milestones.mapIndexed { idx, m ->
                    FieldbookStep(id = "${g.id}_ms_$idx", title = m, detail = g.skillPath.practiceRepsHint, orderRequired = true)
                }
                g.troubleshoot != null -> {
                    val checks = g.troubleshoot.firstSafeChecks.mapIndexed { idx, chk ->
                        FieldbookStep(id = "${g.id}_safe_$idx", title = "Safe check: $chk", orderRequired = true)
                    }
                    val causeSteps = g.troubleshoot.causes.mapIndexed { idx, c ->
                        FieldbookStep(
                            id = "${g.id}_cause_$idx",
                            title = c.symptom.ifBlank { c.likelyCause },
                            detail = c.fixSteps.joinToString("\n• ", prefix = if (c.fixSteps.isNotEmpty()) "• " else ""),
                            orderRequired = false,
                            subGuideId = c.subGuideId
                        )
                    }
                    checks + causeSteps
                }
                g.situation != null -> {
                    val before = g.situation.beforeSteps.mapIndexed { i, t -> FieldbookStep("${g.id}_b_$i", "Before: $t", orderRequired = false) }
                    val during = g.situation.duringSteps.mapIndexed { i, t -> FieldbookStep("${g.id}_d_$i", "During: $t", g.situation.sayAloudPhrases.firstOrNull().orEmpty(), orderRequired = false) }
                    val after = g.situation.afterSteps.mapIndexed { i, t -> FieldbookStep("${g.id}_a_$i", "After: $t", orderRequired = false) }
                    before + during + after
                }
                g.decision != null -> {
                    val base = FieldbookStep(
                        id = "${g.id}_dec_q",
                        title = g.decision.question.ifBlank { g.title },
                        detail = g.decision.branches.joinToString("\n") { "• If ${it.conditionLabel}: ${it.chosenPath}" },
                        orderRequired = false
                    )
                    listOf(base)
                }
                g.projectGuide != null && g.projectGuide.phases.isNotEmpty() -> {
                    g.projectGuide.phases.mapIndexed { idx, ph ->
                        FieldbookStep(
                            id = "${g.id}_ph_$idx",
                            title = ph.title,
                            detail = listOf(ph.dependencyNote, ph.checkpoint).filter { it.isNotBlank() }.joinToString("\n"),
                            orderRequired = true,
                            subGuideId = ph.linkedGuideIds.firstOrNull()
                        )
                    }
                }
                else -> {
                    val cardDetail = listOfNotNull(
                        g.rememberCard?.whatToRemember?.takeIf { it.isNotBlank() },
                        g.rememberCard?.whyItMatters?.takeIf { it.isNotBlank() },
                        g.referenceGuide?.coreInfo?.takeIf { it.isNotBlank() },
                        g.summary.takeIf { it.isNotBlank() },
                        g.referenceNotes.takeIf { it.isNotBlank() }
                    ).distinct().joinToString("\n\n")
                    listOf(
                        FieldbookStep(
                            id = "${g.id}_card_1",
                            title = g.title,
                            detail = cardDetail,
                            orderRequired = false
                        )
                    )
                }
            }

            effectiveSteps.forEach { st ->
                raw.add(Triple(st, g.id, g.title))
                val child = st.subGuideId?.let { byId[it] }
                if (child != null && child.id != g.id) {
                    walk(child, depth + 1)
                }
            }

            if (depth == 0) {
                collectChildGuideIds(g).forEach { childId ->
                    val child = byId[childId]
                    if (child != null && child.id !in visited) {
                        walk(child, 1)
                    }
                }
            }
        }

        walk(rootGuide, 0)
        val total = raw.size.coerceAtLeast(1)
        return raw.mapIndexed { idx, (step, ownerId, ownerTitle) ->
            FieldbookResolvedStep(
                stepIndex = idx,
                totalSteps = total,
                step = step,
                ownerGuideId = ownerId,
                ownerGuideTitle = ownerTitle,
                isFromSubGuide = ownerId != rootGuide.id
            )
        }
    }

    fun recordRevision(
        existing: FieldbookGuide,
        note: String = "Edited",
        nowMs: Long = System.currentTimeMillis()
    ): List<FieldbookRevision> {
        val snap = FieldbookRevision(
            id = "rev_${nowMs}_${existing.revisions.size + 1}",
            editedAtMs = nowMs,
            note = note,
            title = existing.title,
            summary = existing.summary,
            whenToUse = existing.whenToUse,
            shape = existing.shape,
            steps = existing.steps,
            referenceNotes = existing.referenceNotes,
            checklistItems = existing.checklistItems,
            checklistGroups = existing.checklistGroups,
            rememberCard = existing.rememberCard,
            recipe = existing.recipe,
            situation = existing.situation,
            decision = existing.decision,
            troubleshoot = existing.troubleshoot,
            skillPath = existing.skillPath,
            referenceGuide = existing.referenceGuide,
            projectGuide = existing.projectGuide,
            linkedGuideIds = existing.linkedGuideIds
        )
        return (listOf(snap) + existing.revisions).take(12)
    }

    fun restoreRevision(guide: FieldbookGuide, revisionId: String, nowMs: Long = System.currentTimeMillis()): FieldbookGuide? {
        val target = guide.revisions.firstOrNull { it.id == revisionId } ?: return null
        val updatedHistory = recordRevision(guide, note = "Before restore", nowMs = nowMs)
        return guide.copy(
            title = target.title.ifBlank { guide.title },
            summary = target.summary,
            whenToUse = target.whenToUse,
            shape = target.shape,
            purpose = shapeMeta(target.shape).defaultPurpose,
            steps = target.steps,
            referenceNotes = target.referenceNotes,
            checklistItems = target.checklistItems,
            checklistGroups = target.checklistGroups,
            rememberCard = target.rememberCard,
            recipe = target.recipe,
            situation = target.situation,
            decision = target.decision,
            troubleshoot = target.troubleshoot,
            skillPath = target.skillPath,
            referenceGuide = target.referenceGuide,
            projectGuide = target.projectGuide,
            linkedGuideIds = target.linkedGuideIds,
            revisions = updatedHistory,
            updatedAtMs = nowMs
        )
    }

    /**
     * Calm spaced refresh grading specifically matched to Quick Memory cards:
     * Again / Hard / Good / Easy without guilt or inflated mastery claims.
     */
    fun gradeRememberCard(
        guide: FieldbookGuide,
        grade: String, // "again" | "hard" | "good" | "easy"
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): FieldbookGuide {
        val current = guide.rememberCard ?: FieldbookRememberBlock(
            whatToRemember = guide.summary,
            whyItMatters = guide.referenceNotes
        )
        val prevInterval = current.reviewIntervalDays.coerceAtLeast(1)
        val nextEase = when (grade) {
            "again" -> (current.reviewEase - 0.25).coerceIn(1.3, 2.8)
            "hard" -> (current.reviewEase - 0.1).coerceIn(1.3, 2.8)
            "easy" -> (current.reviewEase + 0.15).coerceIn(1.3, 3.0)
            else -> current.reviewEase
        }
        val nextInterval = when (grade) {
            "again" -> 1
            "hard" -> max(1, (prevInterval * 1.2).roundToInt())
            "easy" -> max(3, (prevInterval * nextEase * 1.3).roundToInt()).coerceAtMost(120)
            else -> max(2, (prevInterval * nextEase).roundToInt()).coerceAtMost(90)
        }
        val nextDue = DateTimeUtils.addDays(todayStr, nextInterval)
        val updatedBlock = current.copy(
            reviewEase = nextEase,
            reviewIntervalDays = nextInterval,
            nextReviewDate = nextDue,
            lastReviewedDate = todayStr,
            reviewCount = current.reviewCount + 1
        )
        val updatedReminder = if (guide.reminder.mode == "interval_days") {
            guide.reminder.copy(
                intervalDays = nextInterval,
                nextDueDate = nextDue,
                lastRemindedDate = todayStr
            )
        } else guide.reminder

        return guide.copy(
            rememberCard = updatedBlock,
            reminder = updatedReminder,
            lastUsedAtMs = nowMs,
            lastUsedDate = todayStr,
            useCount = guide.useCount + 1,
            updatedAtMs = nowMs
        )
    }

    fun computeIngredientScaledAmount(amountStr: String, multiplier: Double): String {
        val clean = amountStr.trim()
        if (clean.isEmpty() || multiplier == 1.0) return clean
        val parsed = parseFractionOrDouble(clean) ?: return clean
        val scaled = parsed * multiplier
        val rounded = (scaled * 100.0).roundToInt() / 100.0
        return if (rounded % 1.0 == 0.0) {
            rounded.toInt().toString()
        } else {
            String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
        }
    }

    private fun parseFractionOrDouble(raw: String): Double? {
        raw.toDoubleOrNull()?.let { return it }
        val parts = raw.split(" ").filter { it.isNotBlank() }
        if (parts.size == 1 && "/" in parts[0]) {
            val f = parts[0].split("/")
            val num = f.getOrNull(0)?.toDoubleOrNull() ?: return null
            val den = f.getOrNull(1)?.toDoubleOrNull()?.takeIf { it != 0.0 } ?: return null
            return num / den
        }
        if (parts.size == 2 && "/" in parts[1]) {
            val whole = parts[0].toDoubleOrNull() ?: return null
            val f = parts[1].split("/")
            val num = f.getOrNull(0)?.toDoubleOrNull() ?: return null
            val den = f.getOrNull(1)?.toDoubleOrNull()?.takeIf { it != 0.0 } ?: return null
            return whole + (num / den)
        }
        return null
    }

    fun formatGuideMarkdownExport(
        guide: FieldbookGuide,
        allGuides: List<FieldbookGuide>,
        useLogs: List<FieldbookUseLog> = emptyList(),
        includePrivatePrep: Boolean = false
    ): String = buildString {
        val shapeLabel = shapeMeta(guide.shape).label
        append("# ").append(guide.title).append('\n')
        append("**Type:** ").append(shapeLabel)
        append(" · **Purpose:** ").append(purposeMeta(guide.purpose).label).append('\n')
        if (guide.whenToUse.isNotBlank()) {
            append("**When to use:** ").append(guide.whenToUse).append('\n')
        }
        if (guide.contextTags.isNotEmpty()) {
            append("**Context:** ").append(guide.contextTags.joinToString(", ")).append('\n')
        }
        if (guide.sourceAttribution.isNotBlank() || !guide.lastCheckedDate.isNullOrBlank()) {
            append("**Source:** ").append(guide.sourceAttribution.ifBlank { "Personal field note" })
            guide.lastCheckedDate?.let { append(" (last checked ").append(it).append(')') }
            append('\n')
        }
        append('\n')
        if (guide.summary.isNotBlank()) {
            append(guide.summary).append("\n\n")
        }

        guide.rememberCard?.let { rc ->
            if (rc.whatToRemember.isNotBlank()) append("## What to remember\n").append(rc.whatToRemember).append("\n\n")
            if (rc.whyItMatters.isNotBlank()) append("**Why it matters:** ").append(rc.whyItMatters).append("\n")
            if (rc.recallCue.isNotBlank()) append("**Recall cue:** ").append(rc.recallCue).append("\n")
            if (rc.personalExample.isNotBlank()) append("**Example:** ").append(rc.personalExample).append("\n")
            append('\n')
        }

        guide.recipe?.let { r ->
            append("## Recipe (${r.servings.ifBlank { "Flexible" }} · ${r.prepMinutes}m prep · ${r.cookMinutes}m cook)\n")
            if (r.equipment.isNotEmpty()) append("**Equipment:** ").append(r.equipment.joinToString(", ")).append("\n\n")
            if (r.prepFirstSteps.isNotEmpty()) {
                append("### Prep first\n")
                r.prepFirstSteps.forEach { append("- ").append(it).append('\n') }
                append('\n')
            }
            if (r.ingredients.isNotEmpty()) {
                append("### Ingredients\n")
                r.ingredients.forEach { ing ->
                    val qty = listOf(ing.amount, ing.unit, ing.name).filter { it.isNotBlank() }.joinToString(" ")
                    append("- ").append(qty)
                    if (ing.optional) append(" (optional)")
                    if (ing.substitution.isNotBlank()) append(" — Sub: ").append(ing.substitution)
                    append('\n')
                }
                append('\n')
            }
            if (r.heatAndTiming.isNotBlank()) append("**Heat & timing:** ").append(r.heatAndTiming).append("\n")
            if (r.sensoryCues.isNotEmpty()) {
                append("### Sensory cues\n")
                r.sensoryCues.forEach { append("- ").append(it).append('\n') }
            }
            if (r.storageNotes.isNotBlank()) append("\n**Storage:** ").append(r.storageNotes).append("\n")
            append('\n')
        }

        guide.situation?.let { s ->
            if (s.intention.isNotBlank()) append("**Intention:** ").append(s.intention).append("\n\n")
            if (s.sayAloudPhrases.isNotEmpty()) {
                append("### Words to say aloud\n")
                s.sayAloudPhrases.forEach { append("- “").append(it).append("”\n") }
                append('\n')
            }
            if (s.whatToNotice.isNotEmpty()) {
                append("### What to notice\n")
                s.whatToNotice.forEach { append("- ").append(it).append('\n') }
                append('\n')
            }
            if (s.beforeSteps.isNotEmpty()) {
                append("### Before\n")
                s.beforeSteps.forEach { append("- ").append(it).append('\n') }
                append('\n')
            }
            if (s.duringSteps.isNotEmpty()) {
                append("### During\n")
                s.duringSteps.forEach { append("- ").append(it).append('\n') }
                append('\n')
            }
            if (s.afterSteps.isNotEmpty()) {
                append("### After\n")
                s.afterSteps.forEach { append("- ").append(it).append('\n') }
                append('\n')
            }
            if (s.questionsToAsk.isNotEmpty()) {
                append("### Helpful questions\n")
                s.questionsToAsk.forEach { append("- ").append(it).append('\n') }
                append('\n')
            }
            if (s.avoidList.isNotEmpty()) {
                append("### Avoid\n")
                s.avoidList.forEach { append("- ").append(it).append('\n') }
                append('\n')
            }
            if (s.boundaryOrExit.isNotBlank()) append("**Boundary / exit:** ").append(s.boundaryOrExit).append('\n')
            if (s.unsureBranch.isNotBlank()) append("**If unsure:** ").append(s.unsureBranch).append('\n')
            if (includePrivatePrep && s.privatePrepNotes.isNotBlank()) {
                append("\n### Private prep notes\n").append(s.privatePrepNotes).append('\n')
            }
            append('\n')
        }

        guide.decision?.let { d ->
            if (d.question.isNotBlank()) append("## Decision: ").append(d.question).append("\n\n")
            if (d.signsToPause.isNotEmpty()) {
                append("### Signs to pause\n")
                d.signsToPause.forEach { append("- ").append(it).append('\n') }
                append('\n')
            }
            d.branches.forEach { b ->
                append("- **If ").append(b.conditionLabel).append(":** ").append(b.chosenPath)
                if (b.consequences.isNotBlank()) append(" _(Expect: ").append(b.consequences).append(")_")
                append('\n')
            }
            if (d.otherPathNote.isNotBlank()) append("- **Other:** ").append(d.otherPathNote).append('\n')
            if (d.unsurePathNote.isNotBlank()) append("- **I'm not sure:** ").append(d.unsurePathNote).append('\n')
            if (d.chosenOutcome.isNotBlank()) append("\n**Chosen outcome:** ").append(d.chosenOutcome).append('\n')
            append('\n')
        }

        guide.troubleshoot?.let { ts ->
            if (ts.firstSafeChecks.isNotEmpty()) {
                append("### First safe checks\n")
                ts.firstSafeChecks.forEachIndexed { idx, s -> append("${idx + 1}. ").append(s).append('\n') }
                append('\n')
            }
            if (ts.causes.isNotEmpty()) {
                append("### Symptoms & causes\n")
                ts.causes.forEach { c ->
                    append("- **").append(c.symptom).append("** -> ").append(c.likelyCause).append('\n')
                    c.fixSteps.forEach { fs -> append("  - ").append(fs).append('\n') }
                }
                append('\n')
            }
            if (ts.stopConditions.isNotEmpty()) {
                append("### Stop conditions\n")
                ts.stopConditions.forEach { append("- ").append(it).append('\n') }
            }
            if (ts.whenToAskHelp.isNotBlank()) append("\n**When to ask help:** ").append(ts.whenToAskHelp).append('\n')
            append('\n')
        }

        guide.skillPath?.let { sp ->
            if (sp.whyItMatters.isNotBlank()) append("**Why this skill matters:** ").append(sp.whyItMatters).append('\n')
            if (sp.currentComfort.isNotBlank()) append("**Starting comfort:** ").append(sp.currentComfort).append('\n')
            if (sp.milestones.isNotEmpty()) {
                append("### Milestones\n")
                sp.milestones.forEachIndexed { idx, ms ->
                    val mark = if (idx in sp.completedMilestoneIndices) "[x]" else "[ ]"
                    append("- ").append(mark).append(' ').append(ms).append('\n')
                }
            }
            if (sp.practiceRepsHint.isNotBlank()) append("**Practice reps:** ").append(sp.practiceRepsHint).append('\n')
            if (sp.examples.isNotEmpty()) {
                append("### Examples\n")
                sp.examples.forEach { append("- ").append(it).append('\n') }
            }
            if (sp.progressEvidenceNotes.isNotEmpty()) {
                append("### Real-life evidence\n")
                sp.progressEvidenceNotes.forEach { append("- ").append(it).append('\n') }
            }
            append('\n')
        }

        guide.referenceGuide?.let { rg ->
            if (rg.coreInfo.isNotBlank()) append("### Core Reference\n").append(rg.coreInfo).append("\n\n")
            if (rg.definitions.isNotEmpty()) {
                append("### Definitions\n")
                rg.definitions.forEach { append("- ").append(it).append('\n') }
                append('\n')
            }
            if (rg.examples.isNotEmpty()) {
                append("### Examples\n")
                rg.examples.forEach { append("- ").append(it).append('\n') }
                append('\n')
            }
            if (rg.exceptions.isNotEmpty()) {
                append("### Exceptions\n")
                rg.exceptions.forEach { append("- ").append(it).append('\n') }
                append('\n')
            }
        }

        guide.projectGuide?.let { pg ->
            if (pg.outcome.isNotBlank()) append("**Project outcome:** ").append(pg.outcome).append("\n\n")
            if (pg.phases.isNotEmpty()) {
                append("### Phases\n")
                pg.phases.forEachIndexed { idx, ph ->
                    val mark = if (ph.done) "[x]" else "[ ]"
                    append("${idx + 1}. $mark **${ph.title}**")
                    if (ph.checkpoint.isNotBlank()) append(" (Checkpoint: ${ph.checkpoint})")
                    append('\n')
                }
                append('\n')
            }
            if (pg.dependencies.isNotEmpty()) {
                append("### Dependencies\n")
                pg.dependencies.forEach { append("- ").append(it).append('\n') }
                append('\n')
            }
            if (pg.checkpoints.isNotEmpty()) {
                append("### Checkpoints\n")
                pg.checkpoints.forEachIndexed { idx, cp ->
                    val mark = if (idx in pg.completedCheckpoints) "[x]" else "[ ]"
                    append("- ").append(mark).append(' ').append(cp).append('\n')
                }
                append('\n')
            }
        }

        if (guide.checklistGroups.isNotEmpty()) {
            guide.checklistGroups.forEach { grp ->
                append("### ").append(grp.groupTitle.ifBlank { "Checklist" }).append('\n')
                grp.items.forEach { item -> append("- [ ] ").append(item).append('\n') }
                append('\n')
            }
        } else if (guide.checklistItems.isNotEmpty()) {
            append("### Checklist\n")
            guide.checklistItems.forEachIndexed { idx, item ->
                val mark = if ("item_$idx" in guide.checkedChecklistKeys) "[x]" else "[ ]"
                append("- ").append(mark).append(' ').append(item).append('\n')
            }
            append('\n')
        }

        if (guide.steps.isNotEmpty()) {
            append("### Steps\n")
            guide.steps.forEachIndexed { idx, st ->
                append("${idx + 1}. **${st.title}**")
                if (st.detail.isNotBlank()) append(" — ${st.detail}")
                if (st.sensoryCue.isNotBlank()) append(" _(Notice: ${st.sensoryCue})_")
                if (st.warningNote.isNotBlank()) append(" _(Care: ${st.warningNote})_")
                append('\n')
            }
            append('\n')
        }

        if (guide.referenceNotes.isNotBlank()) {
            append("### Notes\n").append(guide.referenceNotes).append("\n\n")
        }

        val linked = resolveLinkedGuides(allGuides, guide)
        if (linked.isNotEmpty()) {
            append("### Reusable Linked Guides\n")
            linked.forEach { append("- ").append(it.title).append(" (").append(shapeMeta(it.shape).label).append(")\n") }
            append('\n')
        }

        val guideLogs = useLogs.filter { it.guideId == guide.id }.take(5)
        if (guideLogs.isNotEmpty()) {
            append("### Used in real life\n")
            guideLogs.forEach { log ->
                append("- ${log.dateStr} · ${log.outcome.replace('_', ' ')}")
                val note = log.whatWorked.ifBlank { log.whatToChangeNextTime }.ifBlank { log.whatNoticed }
                if (note.isNotBlank()) append(": $note")
                append('\n')
            }
        }
    }.trim()

    fun buildLearningDigest(
        state: AppState,
        daysWindow: Int = 7,
        todayStr: String = DateTimeUtils.todayStr()
    ): FieldbookLearningDigest {
        val safeWindow = if (daysWindow >= 28) 30 else 7
        val startDate = DateTimeUtils.addDays(todayStr, -(safeWindow - 1))
        val windowLabel = if (safeWindow >= 28) "Last 30 days" else "Last 7 days"

        val logs = state.fieldbookUseLogs.orEmpty().filter { it.dateStr in startDate..todayStr }
        val usedGuideIds = logs.map { it.guideId }.toSet()
        val guidesById = state.fieldbookGuides.orEmpty().associateBy { it.id }

        val skillIdsFromGuides = usedGuideIds.mapNotNull { guidesById[it] }.flatMap { it.linkedSkillIds }.toSet()
        val skillNames = state.nodes.filter { it.id in skillIdsFromGuides }.map { it.n }.distinct()

        val pathwayIdsFromLogs = state.becomingLogs.orEmpty()
            .filter { it.dateStr in startDate..todayStr && it.outcome in setOf("done", "adapted") }
            .map { it.pathwayId }
            .toSet()
        val pathwayIdsFromGuides = usedGuideIds.mapNotNull { guidesById[it] }.flatMap { it.linkedBecomingPathwayIds }.toSet()
        val allPathwayIds = pathwayIdsFromLogs + pathwayIdsFromGuides
        val pathwayNames = state.becomingPathways.orEmpty()
            .filter { it.id in allPathwayIds }
            .map { it.domainName }
            .distinct()

        val learnedCount = state.learnedItems.orEmpty().count {
            (it.lastReviewedDate ?: "") in startDate..todayStr
        }
        val recallCount = state.recallAttempts.orEmpty().count {
            it.createdAt.take(10) in startDate..todayStr
        }

        val takeaways = logs.mapNotNull { log ->
            val note = log.whatWorked.ifBlank { log.whatToChangeNextTime }.ifBlank { log.whatNoticed }
            if (note.isNotBlank()) "${log.guideTitleSnapshot}: $note" else null
        }.take(3)

        val headline = when {
            logs.isEmpty() && learnedCount == 0 && recallCount == 0 && pathwayNames.isEmpty() ->
                "Quiet period in $windowLabel — open any guide whenever it helps in real life."
            else -> buildString {
                append("${usedGuideIds.size} guide")
                if (usedGuideIds.size != 1) append("s")
                append(" used")
                if (logs.isNotEmpty()) append(" (${logs.size}×)")
                if (pathwayNames.isNotEmpty()) append(" · ${pathwayNames.size} skill path${if (pathwayNames.size == 1) "" else "s"}")
                if (learnedCount + recallCount > 0) append(" · ${learnedCount + recallCount} memory recalls")
            }
        }

        return FieldbookLearningDigest(
            windowDays = safeWindow,
            windowLabel = windowLabel,
            guidesUsedCount = usedGuideIds.size,
            sessionsLogged = logs.size,
            skillsPractisedNames = skillNames,
            pathwaysPractisedNames = pathwayNames,
            learnedReviewsCount = learnedCount,
            recallAttemptsCount = recallCount,
            highlightedTakeaways = takeaways,
            headline = headline
        )
    }

    fun computeNextDueDate(
        config: FieldbookReminderConfig,
        fromDateStr: String = DateTimeUtils.todayStr()
    ): String? {
        return when (config.mode) {
            "none" -> null
            "one_off_date" -> config.oneOffDate?.takeIf { it.isNotBlank() } ?: fromDateStr
            "interval_days" -> DateTimeUtils.addDays(fromDateStr, config.intervalDays.coerceIn(1, 365))
            "weekdays_times" -> {
                val allowed = config.weekdays.toSet()
                if (allowed.isEmpty()) return DateTimeUtils.addDays(fromDateStr, 1)
                val base = DateTimeUtils.parseDateISO(fromDateStr)
                for (offset in 0..7) {
                    val cand = base.plusDays(offset.toLong())
                    if (DateTimeUtils.toJsDayOfWeek(cand) in allowed) {
                        return cand.toString()
                    }
                }
                fromDateStr
            }
            else -> null
        }
    }

    fun isGuideDueOnDate(guide: FieldbookGuide, dateStr: String): Boolean {
        if (guide.archived) return false
        val rem = guide.reminder
        if (rem.mode != "none") {
            val reminderDue = when (rem.mode) {
                "one_off_date" -> rem.oneOffDate == dateStr
                "weekdays_times" -> {
                    val dow = DateTimeUtils.toJsDayOfWeek(DateTimeUtils.parseDateISO(dateStr))
                    rem.weekdays.isEmpty() || dow in rem.weekdays
                }
                "interval_days" -> {
                    val due = rem.nextDueDate
                    due == null || due <= dateStr
                }
                else -> false
            }
            if (reminderDue) return true
        }
        val cardDue = guide.rememberCard?.nextReviewDate
        return guide.shape == FieldbookShapeIds.REMEMBER_CARD && cardDue != null && cardDue <= dateStr
    }

    fun computeTodayFieldbookCues(
        state: AppState,
        todayStr: String = DateTimeUtils.todayStr()
    ): List<FieldbookTodayCue> {
        val guidesById = activeGuides(state).associateBy { it.id }
        val result = mutableListOf<FieldbookTodayCue>()
        val seenIds = hashSetOf<String>()

        // 1. Time blocks linked to a Fieldbook guide today
        state.timeBlocks.orEmpty()
            .filter { it.date == todayStr && it.linkedEntityType == "fieldbook" && !it.linkedEntityId.isNullOrBlank() }
            .forEach { blk ->
                val guide = guidesById[blk.linkedEntityId] ?: return@forEach
                if (seenIds.add(guide.id)) {
                    result.add(
                        FieldbookTodayCue(
                            guide = guide,
                            reasonLabel = if (blk.completed || blk.outcome == "completed") "Practised today" else "Scheduled block",
                            scheduledTime = blk.scheduledTime.takeIf { it.isNotBlank() },
                            linkedTimeBlockId = blk.id,
                            isDueFreshness = false
                        )
                    )
                }
            }

        // 2. Calm scheduled/refresh Fieldbook reminders due today
        guidesById.values.forEach { g ->
            if (g.id !in seenIds && isGuideDueOnDate(g, todayStr)) {
                val label = when {
                    g.reminder.mode == "none" && g.shape == FieldbookShapeIds.REMEMBER_CARD -> "Quick refresh"
                    g.reminder.reviewBehavior == "check_source" -> "Check source freshness"
                    g.reminder.reviewBehavior == "teach_back" -> "Quick explain-back"
                    g.reminder.reviewBehavior == "rehearse" -> "Calm rehearsal"
                    g.reminder.reviewBehavior == "calm_refresh" -> "Keep fresh"
                    else -> "Scheduled guide"
                }
                if (seenIds.add(g.id)) {
                    result.add(
                        FieldbookTodayCue(
                            guide = g,
                            reasonLabel = label,
                            scheduledTime = g.reminder.times.firstOrNull(),
                            linkedTimeBlockId = null,
                            isDueFreshness = true
                        )
                    )
                }
            }
        }
        return result.take(5)
    }

    fun evaluateFieldbookAdaptiveReminders(
        state: AppState,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMinutes: Int = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr()),
        nowEpochMs: Long = System.currentTimeMillis()
    ): List<AdaptiveReminderItem> {
        val settings = state.adaptiveReminderSettings ?: AdaptiveReminderEngine.DEFAULT_SETTINGS
        val jsDow = DateTimeUtils.toJsDayOfWeek(DateTimeUtils.parseDateISO(todayStr))
        val quietNow = AdaptiveReminderEngine.isWithinQuietHoursAtMinutes(settings, nowMinutes) ||
            AdaptiveReminderEngine.isWithinMultiScheduleQuietHoursAtMinutes(
                schedules = state.quietHourSchedules.orEmpty(),
                currentMinutes = nowMinutes,
                jsDayOfWeek = jsDow
            ).isQuiet
        val snoozeSet = settings.snoozedUntil.orEmpty()
        val dismissedSet = settings.dismissedToday.orEmpty()

        return activeGuides(state).mapNotNull { guide ->
            val rem = guide.reminder
            if (rem.mode == "none") return@mapNotNull null
            if (rem.quietHoursAware && quietNow) return@mapNotNull null
            if (!isGuideDueOnDate(guide, todayStr)) return@mapNotNull null
            if (rem.lastRemindedDate == todayStr && rem.mode == "interval_days") return@mapNotNull null

            val alertId = "fieldbook_keepfresh_${guide.id}"
            val isSnoozed = snoozeSet[alertId]?.let { it > nowEpochMs } == true
            val isDismissed = dismissedSet[alertId] == todayStr
            if (isSnoozed || isDismissed) return@mapNotNull null

            val actionCopy = when (rem.reviewBehavior) {
                "check_source" -> "Verify source & last-checked date"
                "teach_back" -> "Quick explain-back check"
                "rehearse" -> "Calm practice rehearsal"
                else -> "Keep practical guide fresh"
            }
            AdaptiveReminderItem(
                id = alertId,
                title = "Fieldbook: ${guide.title}",
                message = "$actionCopy · ${shapeMeta(guide.shape).label}",
                category = "fieldbook",
                urgency = "gentle",
                icon = "📖",
                domainBadge = "Fieldbook",
                dueTimeLabel = rem.times.firstOrNull() ?: "Today",
                timestamp = nowEpochMs,
                actionType = "open_fieldbook",
                actionPayload = guide.id,
                actionLabel = "Open Guide"
            )
        }
    }

    fun summarizeEvidenceForGuide(state: AppState, guideId: String): FieldbookEvidenceSummary {
        val logs = state.fieldbookUseLogs.orEmpty()
            .filter { it.guideId == guideId }
            .sortedByDescending { it.timestampMs }
        return buildEvidenceSummary(logs)
    }

    fun findGuidesForSkill(state: AppState, skillId: String): List<FieldbookGuide> =
        activeGuides(state).filter { skillId in it.linkedSkillIds }

    fun findGuidesForPathway(state: AppState, pathwayId: String): List<FieldbookGuide> =
        activeGuides(state).filter { pathwayId in it.linkedBecomingPathwayIds }

    fun summarizeEvidenceForSkill(state: AppState, skillId: String): FieldbookEvidenceSummary {
        val guideIds = state.fieldbookGuides.orEmpty()
            .filter { skillId in it.linkedSkillIds }
            .map { it.id }
            .toSet()
        val logs = state.fieldbookUseLogs.orEmpty()
            .filter { it.guideId in guideIds }
            .sortedByDescending { it.timestampMs }
        return buildEvidenceSummary(logs)
    }

    fun summarizeEvidenceForPathway(state: AppState, pathwayId: String): FieldbookEvidenceSummary {
        val guideIds = state.fieldbookGuides.orEmpty()
            .filter { pathwayId in it.linkedBecomingPathwayIds }
            .map { it.id }
            .toSet()
        val logs = state.fieldbookUseLogs.orEmpty()
            .filter { it.guideId in guideIds }
            .sortedByDescending { it.timestampMs }
        return buildEvidenceSummary(logs)
    }

    private fun buildEvidenceSummary(logs: List<FieldbookUseLog>): FieldbookEvidenceSummary {
        val worked = logs.count { it.outcome == "worked_for_me" }
        val changed = logs.count { it.outcome == "changed_it" }
        val tried = logs.count { it.outcome == "tried_it" }
        val latest = logs.firstOrNull()
        val headline = when {
            logs.isEmpty() -> "Saved for real use — not yet logged in practice."
            worked > 0 && changed > 0 -> "Used in ${logs.size} real sessions · $worked worked · $changed adjusted"
            worked > 0 -> "Used in ${logs.size} real sessions · Worked for you $worked×"
            else -> "Used in ${logs.size} real sessions"
        }
        val takeaway = latest?.let {
            it.whatWorked.ifBlank { it.whatToChangeNextTime }.ifBlank { it.whatNoticed }
        }?.takeIf { it.isNotBlank() }
        return FieldbookEvidenceSummary(
            totalUses = logs.size,
            workedCount = worked,
            changedCount = changed,
            triedCount = tried,
            lastUsedDate = latest?.dateStr,
            recentTakeaway = takeaway,
            headline = headline
        )
    }

    fun analyzeDeleteImpact(
        state: AppState,
        guideId: String,
        journalRecords: List<JournalHubRecord> = emptyList()
    ): FieldbookDeleteImpact {
        val guides = state.fieldbookGuides.orEmpty()
        val target = guides.firstOrNull { it.id == guideId }
        val parents = guides.filter { g ->
            g.id != guideId && guideId in collectChildGuideIds(g)
        }.map { it.title }
        val linkedBlockIds = buildSet {
            state.timeBlocks.orEmpty()
                .filter { it.linkedEntityType == "fieldbook" && it.linkedEntityId == guideId }
                .forEach { add(it.id) }
            state.connectedTimeBlocks.orEmpty()
                .filter { it.linkedEntityType == "fieldbook" && it.linkedEntityId == guideId }
                .forEach { add(it.id) }
        }
        val blocksCount = linkedBlockIds.size
        val logsCount = state.fieldbookUseLogs.orEmpty().count { it.guideId == guideId }
        val journalCount = journalRecords.count { rec ->
            rec.metadata.deletedAtMs == null &&
                rec.metadata.links.any { it.targetType == "fieldbook" && it.targetId == guideId }
        }
        return FieldbookDeleteImpact(
            guideId = guideId,
            guideTitle = target?.title.orEmpty(),
            referencedByGuideTitles = parents,
            linkedTimeBlockCount = blocksCount,
            hasActiveReminder = target?.reminder?.mode != null && target.reminder.mode != "none",
            useLogCount = logsCount,
            linkedJournalCount = journalCount
        )
    }

    fun deleteGuideAndCascade(
        state: AppState,
        guideId: String,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        val nextGuides = state.fieldbookGuides.orEmpty()
            .filterNot { it.id == guideId }
            .map { g ->
                g.copy(
                    linkedGuideIds = g.linkedGuideIds.filterNot { it == guideId },
                    steps = g.steps.map { st -> if (st.subGuideId == guideId) st.copy(subGuideId = null) else st },
                    decision = g.decision?.let { d ->
                        d.copy(branches = d.branches.map { b -> if (b.subGuideId == guideId) b.copy(subGuideId = null) else b })
                    },
                    troubleshoot = g.troubleshoot?.let { t ->
                        t.copy(causes = t.causes.map { c -> if (c.subGuideId == guideId) c.copy(subGuideId = null) else c })
                    },
                    projectGuide = g.projectGuide?.let { pg ->
                        pg.copy(phases = pg.phases.map { ph ->
                            ph.copy(linkedGuideIds = ph.linkedGuideIds.filterNot { it == guideId })
                        })
                    }
                )
            }

        val nextBlocks = state.timeBlocks?.map { tb ->
            if (tb.linkedEntityType == "fieldbook" && tb.linkedEntityId == guideId) {
                tb.copy(linkedEntityType = "standalone", linkedEntityId = null)
            } else tb
        }
        val nextConnectedBlocks = state.connectedTimeBlocks?.map { cb ->
            if (cb.linkedEntityType == "fieldbook" && cb.linkedEntityId == guideId) {
                cb.copy(linkedEntityType = "standalone", linkedEntityId = null, updatedAt = nowMs)
            } else cb
        }
        val nextLogs = state.fieldbookUseLogs.orEmpty().filterNot { it.guideId == guideId }
        val prefs = state.fieldbookPreferences?.let { p ->
            p.copy(recentGuideIds = p.recentGuideIds.filterNot { it == guideId })
        }

        return state.copy(
            fieldbookGuides = nextGuides,
            fieldbookUseLogs = nextLogs,
            fieldbookPreferences = prefs,
            timeBlocks = nextBlocks,
            connectedTimeBlocks = nextConnectedBlocks
        )
    }

    fun repairReferentialIntegrity(state: AppState): AppState {
        val guides = state.fieldbookGuides ?: return state
        val guideIds = guides.map { it.id }.toSet()
        val skillIds = state.nodes.map { it.id }.toSet()
        val pathwayIds = state.becomingPathways.orEmpty().map { it.id }.toSet()
        val learnedIds = state.learnedItems.orEmpty().map { it.id }.toSet()
        val feynmanIds = state.st.map { it.id }.toSet()
        val systemIds = state.systems.orEmpty().map { it.id }.toSet()
        val bookIds = state.bookResources.map { it.id }.toSet()
        val collectionIds = state.fieldbookCollections.orEmpty().map { it.id }.toSet()

        val cleanedGuides = guides.map { g ->
            g.copy(
                collectionId = g.collectionId?.takeIf { it in collectionIds },
                linkedGuideIds = g.linkedGuideIds.filter { it in guideIds && it != g.id },
                steps = g.steps.map { st ->
                    st.copy(subGuideId = st.subGuideId?.takeIf { it in guideIds && it != g.id })
                },
                decision = g.decision?.let { d ->
                    d.copy(branches = d.branches.map { b ->
                        b.copy(subGuideId = b.subGuideId?.takeIf { it in guideIds && it != g.id })
                    })
                },
                troubleshoot = g.troubleshoot?.let { t ->
                    t.copy(causes = t.causes.map { c ->
                        c.copy(subGuideId = c.subGuideId?.takeIf { it in guideIds && it != g.id })
                    })
                },
                projectGuide = g.projectGuide?.let { pg ->
                    pg.copy(phases = pg.phases.map { ph ->
                        ph.copy(linkedGuideIds = ph.linkedGuideIds.filter { it in guideIds && it != g.id })
                    })
                },
                linkedSkillIds = g.linkedSkillIds.filter { it in skillIds },
                linkedBecomingPathwayIds = g.linkedBecomingPathwayIds.filter { it in pathwayIds },
                linkedLearnedItemIds = g.linkedLearnedItemIds.filter { it in learnedIds },
                linkedFeynmanTopicIds = g.linkedFeynmanTopicIds.filter { it in feynmanIds },
                linkedSystemIds = g.linkedSystemIds.filter { it in systemIds },
                linkedBookIds = g.linkedBookIds.filter { it in bookIds }
            )
        }
        val cleanedLogs = state.fieldbookUseLogs?.filter { it.guideId in guideIds }
        val cleanedPrefs = state.fieldbookPreferences?.let { p ->
            p.copy(recentGuideIds = p.recentGuideIds.filter { it in guideIds })
        }
        return state.copy(
            fieldbookGuides = cleanedGuides,
            fieldbookUseLogs = cleanedLogs,
            fieldbookPreferences = cleanedPrefs
        )
    }
}
