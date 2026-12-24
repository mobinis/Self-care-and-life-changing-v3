package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable

@Serializable
data class WholeLifeCompetencySpec(
    val id: String,
    val domainId: String,
    val title: String,
    val observableIndicator: String
)

@Serializable
data class WholeLifeLessonSpec(
    val id: String,
    val domainId: String,
    val title: String,
    val durationMinutes: Int,
    val epistemicTag: String,
    val summary: String,
    val keyPrinciples: List<String>,
    val commonTrap: String,
    val recallPrompt: String,
    val recallAnswer: String
)

@Serializable
data class WholeLifeExerciseSpec(
    val id: String,
    val domainId: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

@Serializable
data class WholeLifeDomainSpec(
    val id: String,
    val order: Int,
    val title: String,
    val shortTitle: String,
    val pillarGroup: String, // "body" | "mind" | "craft" | "life"
    val linkedScorecardKeys: List<String>,
    val linkedGrowthHubId: String,
    val linkedRouteAction: String? = null, // "money" | "english_studio" | "personal_dev" | "toolkit" | "urge" | "ai_hub"
    val specialActionLabel: String? = null,
    val summary: String,
    val whyItMatters: String,
    val nonClinicalBoundaryNote: String,
    val microChallengeTitle: String,
    val defaultBlockCategory: String,
    val defaultBlockMinutes: Int,
    val competencies: List<WholeLifeCompetencySpec>,
    val lessons: List<WholeLifeLessonSpec>,
    val exercise: WholeLifeExerciseSpec
)

/**
 * Full 16-Domain Whole-Life Curriculum & Action Atlas.
 * Preserves Phase 4 English Studio and Phase 5 PersonalDevelopmentCurriculumCatalog intact
 * while expanding practical education, self-checks, and cross-hub links across all 16 domains.
 */
object WholeLifeDomainCatalog {

    val DOMAINS: List<WholeLifeDomainSpec> = listOf(
        WholeLifeDomainSpec(
            id = "wl_physical_vitality",
            order = 1,
            title = "Physical Vitality & Fitness",
            shortTitle = "Vitality",
            pillarGroup = "body",
            linkedScorecardKeys = listOf("fitness_movement"),
            linkedGrowthHubId = "body",
            summary = "Progressive functional strength, aerobic capacity, and sustainable joint mobility without burnout.",
            whyItMatters = "Physical capacity expands daily stamina, cognitive endurance, and stress buffering.",
            nonClinicalBoundaryNote = "Educational fitness habits only — consult a qualified clinician before intense exertion after injury.",
            microChallengeTitle = "Complete 20 min progressive push/pull or brisk walk",
            defaultBlockCategory = "health",
            defaultBlockMinutes = 35,
            competencies = listOf(
                WholeLifeCompetencySpec("wl_c_01a", "wl_physical_vitality", "Minimum Effective Dose Consistency", "Keeps 2–3 weekly movement sessions even on tight weeks by scaling sets down."),
                WholeLifeCompetencySpec("wl_c_01b", "wl_physical_vitality", "Balanced Movement Patterning", "Pairs push, pull, hinge, squat, and aerobic work rather than overtraining one pattern.")
            ),
            lessons = listOf(
                WholeLifeLessonSpec(
                    id = "wl_l_01a",
                    domainId = "wl_physical_vitality",
                    title = "Floor-Over-Ceiling Training Volume",
                    durationMinutes = 6,
                    epistemicTag = "practical_framework",
                    summary = "Consistent moderate sessions compound strength faster than heroic bouts followed by two missed weeks.",
                    keyPrinciples = listOf(
                        "Define a 12-minute fallback session for exhausted days so momentum stays unbroken.",
                        "Add 1–2 reps or a slower eccentric tempo only when form stays clean."
                    ),
                    commonTrap = "Treating a 20-minute workout as worthless because it is not a 90-minute gym split.",
                    recallPrompt = "Why does a 12-minute fallback workout outperform skipping entirely?",
                    recallAnswer = "It preserves neuromuscular motor patterns and identity continuity without accruing soreness debt."
                ),
                WholeLifeLessonSpec(
                    id = "wl_l_01b",
                    domainId = "wl_physical_vitality",
                    title = "Zone 2 Aerobic Base & Joint Prep",
                    durationMinutes = 6,
                    epistemicTag = "established_finding",
                    summary = "Conversational-pace movement improves capillary density and recovery between intense efforts.",
                    keyPrinciples = listOf(
                        "Aim for conversational nose-breathing cadence during low-intensity walks or cycling.",
                        "Mobilize thoracic spine, hips, and ankles before loaded reps."
                    ),
                    commonTrap = "Turning every easy recovery walk into a breathlessly hard sprint.",
                    recallPrompt = "What is the simplest field gauge for Zone 2 aerobic effort?",
                    recallAnswer = "Being able to speak full sentences calmly without gasping between words."
                )
            ),
            exercise = WholeLifeExerciseSpec(
                id = "wl_e_01",
                domainId = "wl_physical_vitality",
                prompt = "After three heavy workdays leave you drained, you only have 15 minutes before evening chores. What protects progress best?",
                options = listOf(
                    "Skip movement until next week when you have a full hour",
                    "Run a crisp 15-minute mobility + two clean submaximal bodyweight sets",
                    "Push to muscular failure as fast as possible without warm-up"
                ),
                correctIndex = 1,
                explanation = "A submaximal 15-minute session keeps the habit groove alive while respecting recovery limits."
            )
        ),
        WholeLifeDomainSpec(
            id = "wl_sleep_recovery",
            order = 2,
            title = "Sleep & Circadian Recovery",
            shortTitle = "Sleep",
            pillarGroup = "body",
            linkedScorecardKeys = listOf("sleep_recovery"),
            linkedGrowthHubId = "domains",
            summary = "Circadian light timing, stable wake anchors, caffeine cutoffs, and calming evening transitions.",
            whyItMatters = "Restorative sleep governs attention stability, emotional patience, and memory consolidation.",
            nonClinicalBoundaryNote = "General sleep hygiene education — not medical care for chronic insomnia or sleep apnea.",
            microChallengeTitle = "Protect a 30-min low-light pre-bed wind-down gate",
            defaultBlockCategory = "rest",
            defaultBlockMinutes = 30,
            competencies = listOf(
                WholeLifeCompetencySpec("wl_c_02a", "wl_sleep_recovery", "Consistent Wake Anchor", "Keeps wake time within a 60-minute band across weekdays and weekends."),
                WholeLifeCompetencySpec("wl_c_02b", "wl_sleep_recovery", "Evening Cognitive Offload", "Writes tomorrow’s top 2 items before shutting down devices.")
            ),
            lessons = listOf(
                WholeLifeLessonSpec(
                    id = "wl_l_02a",
                    domainId = "wl_sleep_recovery",
                    title = "Morning Light & Evening Darkness Contrast",
                    durationMinutes = 6,
                    epistemicTag = "established_finding",
                    summary = "Early outdoor daylight sets the circadian clock; bright screens late at night delay melatonin onset.",
                    keyPrinciples = listOf(
                        "Seek 10–15 minutes of outdoor daylight within 45 minutes of waking.",
                        "Dim overhead lights 60 minutes before target sleep."
                    ),
                    commonTrap = "Keeping bright overhead LEDs on at midnight while blaming racing thoughts.",
                    recallPrompt = "Which two circadian cues create the sharpest biological contrast?",
                    recallAnswer = "Outdoor daylight shortly after waking paired with dim, warm light during the last evening hour."
                ),
                WholeLifeLessonSpec(
                    id = "wl_l_02b",
                    domainId = "wl_sleep_recovery",
                    title = "Revenge Bedtime Procrastination Triage",
                    durationMinutes = 5,
                    epistemicTag = "practical_framework",
                    summary = "Late-night scrolling often compensates for missing daytime autonomy rather than lack of tiredness.",
                    keyPrinciples = listOf(
                        "Schedule a small guilt-free 20-minute leisure pocket earlier in the evening.",
                        "Dock phones outside reach of the pillow."
                    ),
                    commonTrap = "Trying to force willpower at 23:45 while completely starved of leisure all day.",
                    recallPrompt = "What upstream change cuts late-night revenge scrolling fastest?",
                    recallAnswer = "Claiming an intentional 20-minute guilt-free recharge block earlier in the evening."
                )
            ),
            exercise = WholeLifeExerciseSpec(
                id = "wl_e_02",
                domainId = "wl_sleep_recovery",
                prompt = "You fell asleep 90 minutes late last night. What stabilizes tonight’s circadian rhythm most effectively?",
                options = listOf(
                    "Stay in bed 2 hours past your usual wake time and double afternoon coffee",
                    "Wake near your normal anchor, get morning outdoor light, and protect a normal bedtime",
                    "Take a 2-hour nap at 17:00 after heavy caffeine"
                ),
                correctIndex = 1,
                explanation = "Holding the morning wake anchor with outdoor light builds clean sleep drive for tonight."
            )
        ),
        WholeLifeDomainSpec(
            id = "wl_nutrition_hydration",
            order = 3,
            title = "Nutrition & Hydration",
            shortTitle = "Nutrition",
            pillarGroup = "body",
            linkedScorecardKeys = listOf("nutrition_hydration"),
            linkedGrowthHubId = "life_atlas",
            summary = "Whole-food defaults, reliable protein/fiber anchors, morning hydration, and steady energy pacing.",
            whyItMatters = "Steady blood sugar and hydration prevent artificial afternoon slumps and brain fog.",
            nonClinicalBoundaryNote = "General nutrition literacy — not individualized medical nutrition therapy or dieting prescriptions.",
            microChallengeTitle = "Stage 500 ml water + whole-food protein anchor",
            defaultBlockCategory = "health",
            defaultBlockMinutes = 25,
            competencies = listOf(
                WholeLifeCompetencySpec("wl_c_03a", "wl_nutrition_hydration", "Frictionless Hydration Staging", "Keeps water visible before morning caffeine and during deep focus."),
                WholeLifeCompetencySpec("wl_c_03b", "wl_nutrition_hydration", "Default Whole-Food Swaps", "Batches simple staples so rushed meals do not default to ultra-processed sugar.")
            ),
            lessons = listOf(
                WholeLifeLessonSpec(
                    id = "wl_l_03a",
                    domainId = "wl_nutrition_hydration",
                    title = "Protein-First Morning Stability",
                    durationMinutes = 5,
                    epistemicTag = "practical_framework",
                    summary = "Combining protein, fiber, and water early avoids sharp mid-morning energy crashes.",
                    keyPrinciples = listOf(
                        "Lead with water before coffee so mild dehydration does not masquerade as hunger.",
                        "Keep 2 zero-prep protein + produce defaults stocked for tight mornings."
                    ),
                    commonTrap = "Relying solely on sweet pastry + strong coffee at 09:00 and crashing by 11:30.",
                    recallPrompt = "How do you make healthy eating survive busy weekdays?",
                    recallAnswer = "Pre-stage 2 effortless protein-and-fiber defaults instead of relying on midday willpower."
                ),
                WholeLifeLessonSpec(
                    id = "wl_l_03b",
                    domainId = "wl_nutrition_hydration",
                    title = "Smart Default Environment Design",
                    durationMinutes = 5,
                    epistemicTag = "practical_framework",
                    summary = "Kitchen counter visibility shapes snacks far more reliably than willpower notes.",
                    keyPrinciples = listOf(
                        "Put washed fruit, nuts, and water carafe in the first visual zone.",
                        "Store treats out of arm’s reach or buy single-serving portions."
                    ),
                    commonTrap = "Keeping hyper-palatable snacks next to the keyboard while expecting pure restraint.",
                    recallPrompt = "Why does changing visual shelf placement beat trying harder?",
                    recallAnswer = "Adding even 15 seconds of friction lets reflective intent catch automatic snacking."
                )
            ),
            exercise = WholeLifeExerciseSpec(
                id = "wl_e_03",
                domainId = "wl_nutrition_hydration",
                prompt = "Every afternoon at 15:00 you automatically reach for sugary snacks at your desk. Best structural fix?",
                options = listOf(
                    "Stock water + mixed nuts/fruit near desk and move sweets off the work surface",
                    "Skip lunch completely so calories stay lower",
                    "Rely on a sticky note reading \"Just have more discipline\""
                ),
                correctIndex = 0,
                explanation = "Changing physical availability plus offering a steady afternoon fuel option breaks automatic grazing."
            )
        ),
        WholeLifeDomainSpec(
            id = "wl_appearance_environment",
            order = 4,
            title = "Appearance, Grooming & Environment",
            shortTitle = "Grooming & Space",
            pillarGroup = "body",
            linkedScorecardKeys = listOf("appearance_grooming", "lifestyle_environment"),
            linkedGrowthHubId = "life_atlas",
            summary = "Calm personal upkeep, capsule wardrobe simplicity, and clutter-free workspaces that lower cognitive friction.",
            whyItMatters = "External order communicates self-respect and frees working memory during deep work.",
            nonClinicalBoundaryNote = "Practical hygiene and workspace curation — zero consumerist status pressure.",
            microChallengeTitle = "10-min desk surface reset + evening clothing stage",
            defaultBlockCategory = "admin",
            defaultBlockMinutes = 20,
            competencies = listOf(
                WholeLifeCompetencySpec("wl_c_04a", "wl_appearance_environment", "Consistent Basic Upkeep", "Executes simple 4-minute morning/evening skincare, hair, and nail checklist cleanly."),
                WholeLifeCompetencySpec("wl_c_04b", "wl_appearance_environment", "Evening Workspace Shutdown Reset", "Leaves desk clear with zero dishes or loose cables overnight.")
            ),
            lessons = listOf(
                WholeLifeLessonSpec(
                    id = "wl_l_04a",
                    domainId = "wl_appearance_environment",
                    title = "Capsule Simplicity & Reliable Grooming",
                    durationMinutes = 5,
                    epistemicTag = "practical_framework",
                    summary = "Clean fit, consistent hygiene, and low-decision outfits deliver 90% of composed presentation.",
                    keyPrinciples = listOf(
                        "Keep skincare minimal: gentle cleanser, moisturizer, daytime sunscreen.",
                        "Stage tomorrow’s clean outfit before sleep to protect morning focus."
                    ),
                    commonTrap = "Buying 12 complex products you abandon after four days instead of mastering basics.",
                    recallPrompt = "What wins long-term in grooming and wardrobe upkeep?",
                    recallAnswer = "Minimal, repeatable basics plus evening staging rather than elaborate routines you drop."
                ),
                WholeLifeLessonSpec(
                    id = "wl_l_04b",
                    domainId = "wl_appearance_environment",
                    title = "One-Touch Desk Reset & Context Cues",
                    durationMinutes = 5,
                    epistemicTag = "practical_framework",
                    summary = "A visible physical setup invites immediate work; clutter triggers procrastination.",
                    keyPrinciples = listOf(
                        "Assign every desk item a physical home within one reach.",
                        "Run a 3-minute timer at shutdown so mornings start clean."
                    ),
                    commonTrap = "Starting deep work at 08:30 surrounded by yesterday’s cups and scattered papers.",
                    recallPrompt = "When is the highest-leverage time to tidy a desk?",
                    recallAnswer = "During the previous evening shutdown, before morning energy begins."
                )
            ),
            exercise = WholeLifeExerciseSpec(
                id = "wl_e_04",
                domainId = "wl_appearance_environment",
                prompt = "You spend 20 minutes each morning picking clothes and clearing yesterday’s desk clutter. Best fix?",
                options = listOf(
                    "Spend 5 minutes at evening shutdown staging clothes and clearing desk surface",
                    "Set an alarm 30 minutes earlier to clean while groggy",
                    "Ignore the clutter all month and deep clean only once per quarter"
                ),
                correctIndex = 0,
                explanation = "Shifting 5 minutes to evening shutdown eliminates morning decision friction cleanly."
            )
        ),
        WholeLifeDomainSpec(
            id = "wl_posture_ergonomics",
            order = 5,
            title = "Posture & Ergonomics",
            shortTitle = "Posture",
            pillarGroup = "body",
            linkedScorecardKeys = listOf("posture_body_language"),
            linkedGrowthHubId = "domains",
            summary = "Monitor height, spinal neutrality, breathing mechanics, and relaxed, open non-verbal poise.",
            whyItMatters = "Reduced neck and lower-back strain sustains longer focus blocks and steadier presence.",
            nonClinicalBoundaryNote = "Ergonomic awareness only — consult a physical therapist for persistent pain or numbness.",
            microChallengeTitle = "Calibrate screen top at eye level + 3 thoracic stretches",
            defaultBlockCategory = "health",
            defaultBlockMinutes = 15,
            competencies = listOf(
                WholeLifeCompetencySpec("wl_c_05a", "wl_posture_ergonomics", "Ergonomic Desk Alignment", "Keeps top third of screen near eye height with elbows relaxed near 90°."),
                WholeLifeCompetencySpec("wl_c_05b", "wl_posture_ergonomics", "Movement-Over-Static-Perfection", "Changes position or walks 2 minutes every 45–60 minutes.")
            ),
            lessons = listOf(
                WholeLifeLessonSpec(
                    id = "wl_l_05a",
                    domainId = "wl_posture_ergonomics",
                    title = "Next Posture Is Best Posture",
                    durationMinutes = 5,
                    epistemicTag = "practical_framework",
                    summary = "Rigidly holding any single posture fatigues tissues; raise the screen and vary positions regularly.",
                    keyPrinciples = listOf(
                        "Prop laptops onto books/stand with external keyboard when seated long.",
                        "Take a 60-second doorway stretch whenever refilling water."
                    ),
                    commonTrap = "Forcing a stiff military arch for 15 minutes then collapsing hunched over a low laptop.",
                    recallPrompt = "Why is fixing screen height more effective than forcing back tension?",
                    recallAnswer = "Because eye-level screen placement removes forward-head gravity load effortlessly."
                ),
                WholeLifeLessonSpec(
                    id = "wl_l_05b",
                    domainId = "wl_posture_ergonomics",
                    title = "Grounded Stance & Vocal Breath Support",
                    durationMinutes = 5,
                    epistemicTag = "practical_framework",
                    summary = "Balanced weight over both feet and dropped shoulders let breathing stay deep under stress.",
                    keyPrinciples = listOf(
                        "Drop shoulders away from ears during calls.",
                        "Exhale slowly before speaking to keep pace measured."
                    ),
                    commonTrap = "Shallow upper-chest breathing while hunched toward a webcam.",
                    recallPrompt = "What physical cue immediately projects calm poise before speaking?",
                    recallAnswer = "Dropping the shoulders, uncrossing clenched arms, and completing one slow exhale."
                )
            ),
            exercise = WholeLifeExerciseSpec(
                id = "wl_e_05",
                domainId = "wl_posture_ergonomics",
                prompt = "Your neck aches after 3 hours coding on a low kitchen-table laptop. Highest-impact ergonomic change?",
                options = listOf(
                    "Raise laptop screen to eye height on books + use external keyboard + stand briefly every hour",
                    "Buy an expensive lumbar cushion while keeping the laptop screen flat on the desk",
                    "Force yourself to stay completely motionless all afternoon"
                ),
                correctIndex = 0,
                explanation = "Bringing the screen to eye level plus micro-movement breaks stops neck flexion directly."
            )
        ),
        WholeLifeDomainSpec(
            id = "wl_emotional_wellbeing",
            order = 6,
            title = "Emotional Wellbeing & Regulation",
            shortTitle = "Emotional Health",
            pillarGroup = "mind",
            linkedScorecardKeys = listOf("emotional_wellbeing"),
            linkedGrowthHubId = "domains",
            linkedRouteAction = "urge",
            specialActionLabel = "Open Urge Surfing",
            summary = "Affect labeling, cognitive reappraisal, urge-wave tolerance, and steady self-compassion.",
            whyItMatters = "Observing spikes without automatic numbing restores conscious choice.",
            nonClinicalBoundaryNote = "Educational self-regulation tools only — not therapy or clinical psychiatric care.",
            microChallengeTitle = "Practice 90s Urge Wave + Name-One-Thought check-in",
            defaultBlockCategory = "rest",
            defaultBlockMinutes = 20,
            competencies = listOf(
                WholeLifeCompetencySpec("wl_c_06a", "wl_emotional_wellbeing", "Affect Labeling Under Load", "Names specific feeling and physical sensation before reacting."),
                WholeLifeCompetencySpec("wl_c_06b", "wl_emotional_wellbeing", "Non-Shaming Recovery Reset", "Identifies upstream trigger without self-berating after a rough patch.")
            ),
            lessons = listOf(
                WholeLifeLessonSpec(
                    id = "wl_l_06a",
                    domainId = "wl_emotional_wellbeing",
                    title = "Name It to Tame It & Physiological Sigh",
                    durationMinutes = 6,
                    epistemicTag = "established_finding",
                    summary = "Putting neutral language on stress and lengthening the exhale shifts autonomic tone smoothly.",
                    keyPrinciples = listOf(
                        "Say internally: \"Notice tightness in shoulders — I am feeling overloaded right now.\"",
                        "Run two double-inhale, long-exhale sighs before answering terse messages."
                    ),
                    commonTrap = "Treating first anxious thoughts as commands requiring instant action.",
                    recallPrompt = "How does affect labeling change emotional reactivity?",
                    recallAnswer = "Observing and naming an emotion moves processing from reactive alarm toward reflective awareness."
                ),
                WholeLifeLessonSpec(
                    id = "wl_l_06b",
                    domainId = "wl_emotional_wellbeing",
                    title = "Urge Waves Crest Without Being Obeyed",
                    durationMinutes = 6,
                    epistemicTag = "practical_framework",
                    summary = "Cravings and avoidance urges surge and decay like waves when tracked neutrally for 2–3 minutes.",
                    keyPrinciples = listOf(
                        "Surf the sensation with a timer instead of arguing with the urge.",
                        "Swap environmental triggers (walk room, cold water) immediately."
                    ),
                    commonTrap = "Judging yourself morally for merely experiencing a fatigue craving.",
                    recallPrompt = "What happens if you watch an impulse urge without feeding or fighting it for 3 minutes?",
                    recallAnswer = "Its somatic peak typically crests and softens as autonomic arousal subsides."
                )
            ),
            exercise = WholeLifeExerciseSpec(
                id = "wl_e_06",
                domainId = "wl_emotional_wellbeing",
                prompt = "A harsh critique hits your inbox and triggers instant defensiveness. What protects both clarity and dignity?",
                options = listOf(
                    "Reply within 30 seconds while heart rate is elevated to prove them wrong",
                    "Pause, label the spike (\"defensive tightness\"), step away for 10 min, then draft a neutral response",
                    "Ruminate silently for 3 hours without opening anything else"
                ),
                correctIndex = 1,
                explanation = "Naming the physiological spike and creating a brief delay restores analytical clarity."
            )
        ),
        WholeLifeDomainSpec(
            id = "wl_communication",
            order = 7,
            title = "Communication & Expression",
            shortTitle = "Communication",
            pillarGroup = "mind",
            linkedScorecardKeys = listOf("communication"),
            linkedGrowthHubId = "recall",
            linkedRouteAction = "english_studio",
            specialActionLabel = "Open English Studio (Separate)",
            summary = "Structured speaking, active listening, calm boundary scripts, and clear async writing (distinct from English language fluency drills).",
            whyItMatters = "Clear communication resolves misalignment early and builds genuine trust.",
            nonClinicalBoundaryNote = "General communication craft; everyday spoken English fluency stays separate in English Practice Studio.",
            microChallengeTitle = "Write one 3-line BLUF update + 1 active-listening check",
            defaultBlockCategory = "deep-work",
            defaultBlockMinutes = 25,
            competencies = listOf(
                WholeLifeCompetencySpec("wl_c_07a", "wl_communication", "Bottom-Line-Up-Front (BLUF) Clarity", "States request, decision needed, or key outcome in the opening two sentences."),
                WholeLifeCompetencySpec("wl_c_07b", "wl_communication", "Charitable Active Listening", "Paraphrases the other person’s point before presenting counter-arguments.")
            ),
            lessons = listOf(
                WholeLifeLessonSpec(
                    id = "wl_l_07a",
                    domainId = "wl_communication",
                    title = "BLUF Writing & PREP Speaking Structure",
                    durationMinutes = 6,
                    epistemicTag = "practical_framework",
                    summary = "Lead with the main point, give one reason, share one concrete example, and restate clearly.",
                    keyPrinciples = listOf(
                        "Put ask + deadline at the very top of long emails or Slack updates.",
                        "Note separately: English vocabulary/pronunciation belongs to English Studio, separate from interpersonal structure."
                    ),
                    commonTrap = "Burying your actual ask inside paragraph four of a chronological narrative.",
                    recallPrompt = "What does BLUF stand for in async work communication?",
                    recallAnswer = "Bottom Line Up Front — putting the core conclusion or request in sentence one."
                ),
                WholeLifeLessonSpec(
                    id = "wl_l_07b",
                    domainId = "wl_communication",
                    title = "Neutral Repair & Boundary Statements",
                    durationMinutes = 6,
                    epistemicTag = "practical_framework",
                    summary = "Warm boundaries pair sincere appreciation with an unambiguous, excuse-free statement.",
                    keyPrinciples = listOf(
                        "Skip fragile excuses that invite pushback.",
                        "Describe observable facts before naming requests."
                    ),
                    commonTrap = "Saying \"yes\" out of guilt and quietly slipping or resenting the commitment.",
                    recallPrompt = "Why do elaborate excuses weaken a polite decline?",
                    recallAnswer = "Detailed excuses turn a firm boundary into a solvable logistics puzzle for the requester."
                )
            ),
            exercise = WholeLifeExerciseSpec(
                id = "wl_e_07",
                domainId = "wl_communication",
                prompt = "You need a teammate to review a short spec by Thursday 14:00. Clear opening line?",
                options = listOf(
                    "A 12-line backstory about last Tuesday ending with \"let me know thoughts sometime\"",
                    "\"Could you review Section 2 by Thu 14:00 so we lock scope? Here are the 2 open questions:\"",
                    "\"Urgent!! Need this immediately thanks\""
                ),
                correctIndex = 1,
                explanation = "Clear ask, specific scope, and explicit timestamp eliminate back-and-forth guessing."
            )
        ),
        WholeLifeDomainSpec(
            id = "wl_relationships_family",
            order = 8,
            title = "Relationships, Family & Trust",
            shortTitle = "Relationships",
            pillarGroup = "mind",
            linkedScorecardKeys = listOf("social_confidence"),
            linkedGrowthHubId = "lab",
            linkedRouteAction = "personal_dev",
            specialActionLabel = "Open PD Scenarios",
            summary = "Reliable check-in cadence, screen-free presence, compassionate boundaries, and ethical trust repair.",
            whyItMatters = "Deep high-trust relationships anchor resilience across every life season.",
            nonClinicalBoundaryNote = "Mutual respect and healthy autonomy only — never coercive influence tactics or relationship diagnosis.",
            microChallengeTitle = "Send 1 thoughtful check-in + log 1 unhurried shared moment",
            defaultBlockCategory = "relationships",
            defaultBlockMinutes = 25,
            competencies = listOf(
                WholeLifeCompetencySpec("wl_c_08a", "wl_relationships_family", "Consistent Warm Cadence", "Keeps small periodic check-ins with close friends and family rather than waiting for crises."),
                WholeLifeCompetencySpec("wl_c_08b", "wl_relationships_family", "Respectful Autonomy & Repair", "Listens without trying to control outcomes and repairs misunderstandings early.")
            ),
            lessons = listOf(
                WholeLifeLessonSpec(
                    id = "wl_l_08a",
                    domainId = "wl_relationships_family",
                    title = "Low-Friction Check-Ins & Attention Bids",
                    durationMinutes = 6,
                    epistemicTag = "practical_framework",
                    summary = "Brief, sincere check-ins without needing a two-hour agenda keep important ties alive.",
                    keyPrinciples = listOf(
                        "Notice small updates someone mentioned last week and follow up genuinely.",
                        "Keep phones face-down during family meals or catch-ups."
                    ),
                    commonTrap = "Waiting until you have 2 free hours to call, causing months of silence.",
                    recallPrompt = "Why do regular 5-minute check-ins beat rare 2-hour catch-ups?",
                    recallAnswer = "Frequency and reliability maintain emotional closeness without calendar friction."
                ),
                WholeLifeLessonSpec(
                    id = "wl_l_08b",
                    domainId = "wl_relationships_family",
                    title = "Autonomy-Respecting Boundaries",
                    durationMinutes = 6,
                    epistemicTag = "practical_framework",
                    summary = "Healthy relationships respect each person’s consent, agency, and right to say no calmly.",
                    keyPrinciples = listOf(
                        "Focus on what you will do calmly rather than trying to force another person to change.",
                        "Recognize guilt pressure and uphold respectful limits."
                    ),
                    commonTrap = "Confusing scorekeeping or control with care.",
                    recallPrompt = "What separates a healthy boundary from control?",
                    recallAnswer = "A boundary governs your own response and availability; control tries to dictate another person’s choices."
                )
            ),
            exercise = WholeLifeExerciseSpec(
                id = "wl_e_08",
                domainId = "wl_relationships_family",
                prompt = "You realize you have not checked on a close friend in five weeks because life got busy. Best move today?",
                options = listOf(
                    "Wait another month until you can host a full weekend meetup",
                    "Send a warm 2-line note sharing something you thought of them about, with zero pressure",
                    "Send a passive note complaining nobody ever reaches out"
                ),
                correctIndex = 1,
                explanation = "Warm, zero-pressure outreach breaks silence cleanly and rebuilds natural rhythm."
            )
        ),
        WholeLifeDomainSpec(
            id = "wl_career_craft",
            order = 9,
            title = "Career, Deep Work & Craft",
            shortTitle = "Career & Craft",
            pillarGroup = "craft",
            linkedScorecardKeys = listOf("career_earning"),
            linkedGrowthHubId = "roadmap",
            summary = "Rare skill deliberate practice, proof-of-work portfolios, estimation hygiene, and peak-focus protection.",
            whyItMatters = "Deep craft compounds professional autonomy, reliability, and earning leverage.",
            nonClinicalBoundaryNote = "Evidence-backed craft & portfolio focus — no guaranteed promotion or income claims.",
            microChallengeTitle = "Protect 1 unbroken 60m deep craft sprint before checking feeds",
            defaultBlockCategory = "deep-work",
            defaultBlockMinutes = 60,
            competencies = listOf(
                WholeLifeCompetencySpec("wl_c_09a", "wl_career_craft", "Proof-of-Work Artifact Creation", "Ships verifiable case studies, repos, or samples instead of only polishing resumes."),
                WholeLifeCompetencySpec("wl_c_09b", "wl_career_craft", "Honest Scope & Time Estimation", "Tracks actual vs estimated hours and builds slack into client/team deadlines.")
            ),
            lessons = listOf(
                WholeLifeLessonSpec(
                    id = "wl_l_09a",
                    domainId = "wl_career_craft",
                    title = "Deliberate Craft vs Busy Shallow Coordination",
                    durationMinutes = 6,
                    epistemicTag = "practical_framework",
                    summary = "Guarding 60–90 uninterrupted morning minutes compounds rare skill far more than 8 hours of chat reactivity.",
                    keyPrinciples = listOf(
                        "Batch email/Slack into explicit check windows rather than constant tabs.",
                        "Define a single visible deliverable at the start of every focus block."
                    ),
                    commonTrap = "Feeling exhausted from constant message triage while shipping zero portfolio artifacts.",
                    recallPrompt = "How do you measure a productive deep-work sprint cleanly?",
                    recallAnswer = "By one finished or measurably advanced tangible artifact, not hours spent online."
                ),
                WholeLifeLessonSpec(
                    id = "wl_l_09b",
                    domainId = "wl_career_craft",
                    title = "Calibrating Estimates & Proof Portfolios",
                    durationMinutes = 6,
                    epistemicTag = "practical_framework",
                    summary = "Real before/after case artifacts and honest timelines build stronger career trust than buzzwords.",
                    keyPrinciples = listOf(
                        "Log estimated vs actual hours on recurring tasks to improve future pricing & commitments.",
                        "Document context -> decision -> verifiable result for major shipped work."
                    ),
                    commonTrap = "Promising best-case optimistic timelines that crumble on normal real-world interruptions.",
                    recallPrompt = "Why keep an estimate-vs-actual log?",
                    recallAnswer = "It replaces optimistic guessing with real personal velocity data."
                )
            ),
            exercise = WholeLifeExerciseSpec(
                id = "wl_e_09",
                domainId = "wl_career_craft",
                prompt = "You want to transition toward higher-skill technical or creative work within 6 months. Strongest weekly habit?",
                options = listOf(
                    "Spend 4h every Sunday rewriting bullet points on a resume with zero new artifacts",
                    "Protect 4 morning blocks/week shipping concrete portfolio case studies + request honest peer critique",
                    "Browse 50 job listings nightly without building samples"
                ),
                correctIndex = 1,
                explanation = "Shipping verifiable artifacts plus structured critique compounds both real capability and visible proof."
            )
        ),
        WholeLifeDomainSpec(
            id = "wl_money_ventures",
            order = 10,
            title = "Money, Wealth Literacy & Ventures",
            shortTitle = "Money & Ventures",
            pillarGroup = "craft",
            linkedScorecardKeys = listOf("financial_capability"),
            linkedGrowthHubId = "roadmap",
            linkedRouteAction = "money",
            specialActionLabel = "Open Money & Venture Pillar",
            summary = "Personal cash awareness, runway resilience, skill-to-income execution, business validation, unit economics, and multi-venture guardrails.",
            whyItMatters = "Financial clarity reduces survival anxiety and converts skills into durable autonomy.",
            nonClinicalBoundaryNote = "Educational financial literacy and tracking only — NOT licensed financial, tax, legal, or investment advice.",
            microChallengeTitle = "Reconcile ledger cash vs commitments + complete 1 Money lesson",
            defaultBlockCategory = "deep-work",
            defaultBlockMinutes = 45,
            competencies = listOf(
                WholeLifeCompetencySpec("wl_c_10a", "wl_money_ventures", "Cash, Runway & Scope Separation", "Keeps Personal vs Business accounts separated with honest emergency runway tracking."),
                WholeLifeCompetencySpec("wl_c_10b", "wl_money_ventures", "Validation Before Overextension", "Validates offers with real customer discovery while respecting active-venture WIP caps.")
            ),
            lessons = listOf(
                WholeLifeLessonSpec(
                    id = "wl_l_10a",
                    domainId = "wl_money_ventures",
                    title = "Baseline Margin, Emergency Runway & Scope Boundaries",
                    durationMinutes = 6,
                    epistemicTag = "practical_framework",
                    summary = "Emergency months depend on actual essential burn rate and personal liquidity—not gross business revenue.",
                    keyPrinciples = listOf(
                        "Track Cash vs Net Worth separately (debt/liabilities count in net worth).",
                        "Keep Personal household accounts isolated from Business client deposits and tax reserves."
                    ),
                    commonTrap = "Treating incoming business revenue as disposable personal spending before taxes and expenses.",
                    recallPrompt = "Why must Business revenue never equal Personal take-home pay?",
                    recallAnswer = "Delivery costs, tools, taxes, and operating reserves must be subtracted before safe owner draws."
                ),
                WholeLifeLessonSpec(
                    id = "wl_l_10b",
                    domainId = "wl_money_ventures",
                    title = "Single-Channel Focus & Honest Unit Economics",
                    durationMinutes = 7,
                    epistemicTag = "practical_framework",
                    summary = "Contribution margin after variable delivery labor determines whether scaling actually grows profit.",
                    keyPrinciples = listOf(
                        "Cap active simultaneous ventures until one reliably delivers proof and cash.",
                        "Validate real client willingness to pay before building complex automation."
                    ),
                    commonTrap = "Opening five ventures simultaneously while finishing none to repeatable revenue.",
                    recallPrompt = "Why limit active concurrent ventures with a WIP cap?",
                    recallAnswer = "Customer acquisition, fulfillment, and iteration demand concentrated hours that dilute rapidly across too many ventures."
                )
            ),
            exercise = WholeLifeExerciseSpec(
                id = "wl_e_10",
                domainId = "wl_money_ventures",
                prompt = "Your freelance studio just collected a client retainer while you also want to launch two unrelated SaaS ideas this week. Soundest next step?",
                options = listOf(
                    "Spend the retainer personally and split focus equally across all 3 ventures",
                    "Log retainer under Business scope, reserve tax/delivery buffer, keep 1–2 active WIP focus, and validate next idea only on paper",
                    "Quit all client work immediately assuming passive SaaS revenue will cover rent month one"
                ),
                correctIndex = 1,
                explanation = "Strict Personal/Business separation plus controlled WIP preserves cash stability and delivery trust."
            )
        ),
        WholeLifeDomainSpec(
            id = "wl_knowledge_stem",
            order = 11,
            title = "Knowledge, Logic, Science & Critical Thinking",
            shortTitle = "Logic & STEM",
            pillarGroup = "mind",
            linkedScorecardKeys = listOf("knowledge_learning"),
            linkedGrowthHubId = "recall",
            summary = "Quantitative numeracy, base rates, scientific method, logical fallacies, and Feynman spaced retrieval.",
            whyItMatters = "Clear reasoning prevents expensive blind spots and turns study into durable capability.",
            nonClinicalBoundaryNote = "Conceptual & reasoning education — complex coding/labs run cleanly in dedicated external tools.",
            microChallengeTitle = "Teach back 1 tricky concept aloud in plain words (Feynman Recall)",
            defaultBlockCategory = "learning",
            defaultBlockMinutes = 35,
            competencies = listOf(
                WholeLifeCompetencySpec("wl_c_11a", "wl_knowledge_stem", "Base-Rate & Probabilistic Thinking", "Checks sample size, selection bias, and falsifiability before accepting bold claims."),
                WholeLifeCompetencySpec("wl_c_11b", "wl_knowledge_stem", "Active Retrieval Over Passive Rereading", "Tests recall blind and schedules spaced repetition intervals via SM-2.")
            ),
            lessons = listOf(
                WholeLifeLessonSpec(
                    id = "wl_l_11a",
                    domainId = "wl_knowledge_stem",
                    title = "Feynman Gaps, Base Rates & Survivorship Bias",
                    durationMinutes = 7,
                    epistemicTag = "established_finding",
                    summary = "Highlighting feels fluent without proving memory; explaining simply reveals exact missing links.",
                    keyPrinciples = listOf(
                        "Ask: \"Which failed examples are invisible here?\" (survivorship bias).",
                        "Write a 4-sentence plain-English explanation without jargon before checking notes."
                    ),
                    commonTrap = "Copying success routines from extreme outliers while ignoring base failure rates.",
                    recallPrompt = "How do you spot survivorship bias in popular business or study stories?",
                    recallAnswer = "Notice whether you are only shown winners while the unsuccessful majority who tried the same tactic go uncounted."
                ),
                WholeLifeLessonSpec(
                    id = "wl_l_11b",
                    domainId = "wl_knowledge_stem",
                    title = "Correlation vs Causation & Falsifiable Hypotheses",
                    durationMinutes = 6,
                    epistemicTag = "established_finding",
                    summary = "Testing what would prove a belief wrong protects against confirmation traps.",
                    keyPrinciples = listOf(
                        "State what outcome would falsify your assumption before running an experiment.",
                        "Check for third confounding variables before claiming cause."
                    ),
                    commonTrap = "Collecting only anecdotes that confirm an initial hunch.",
                    recallPrompt = "What question converts vague intuition into testable reasoning?",
                    recallAnswer = "What observable evidence would prove this idea false?"
                )
            ),
            exercise = WholeLifeExerciseSpec(
                id = "wl_e_11",
                domainId = "wl_knowledge_stem",
                prompt = "A viral post claims \"90% of people who read 2h before dawn get rich.\" Which critical thinking flaw stands out first?",
                options = listOf(
                    "None — personal stories always prove causation",
                    "Selection / survivorship bias plus missing comparison against people who woke early without succeeding",
                    "Needs more exclamation marks"
                ),
                correctIndex = 1,
                explanation = "Evaluating any success claim requires checking the uncounted baseline and confounding variables."
            )
        ),
        WholeLifeDomainSpec(
            id = "wl_digital_ai",
            order = 12,
            title = "Digital Wellbeing & AI Literacy",
            shortTitle = "Digital & AI",
            pillarGroup = "craft",
            linkedScorecardKeys = listOf("digital_presence"),
            linkedGrowthHubId = "lab",
            linkedRouteAction = "settings",
            specialActionLabel = "Open Security & Privacy",
            summary = "Prompt engineering structure, verifying AI hallucinations, privacy/vault boundaries, phishing defense, and attention ceilings.",
            whyItMatters = "Modern craft uses AI as an assistant with strict verification rather than leaking data or trusting errors blindly.",
            nonClinicalBoundaryNote = "Verify factual, legal, medical, and financial AI drafts independently — treat outputs as drafts.",
            microChallengeTitle = "Audit notification rules + review AI Privacy Redaction settings",
            defaultBlockCategory = "learning",
            defaultBlockMinutes = 30,
            competencies = listOf(
                WholeLifeCompetencySpec("wl_c_12a", "wl_digital_ai", "AI Draft Verification & Prompt Structure", "Provides role, context, constraints, and verifies citations/calculations manually."),
                WholeLifeCompetencySpec("wl_c_12b", "wl_digital_ai", "Data Hygiene & Phishing Defense", "Never sends passwords, keys, private journals, or sensitive financial IDs to external models.")
            ),
            lessons = listOf(
                WholeLifeLessonSpec(
                    id = "wl_l_12a",
                    domainId = "wl_digital_ai",
                    title = "Why LLMs Confidently Hallucinate & Verification Habits",
                    durationMinutes = 6,
                    epistemicTag = "established_finding",
                    summary = "Language models predict plausible continuations — not verified truth tables.",
                    keyPrinciples = listOf(
                        "Always verify numbers, legal clauses, URLs, and medical/finance claims from primary sources.",
                        "Give clear output format, edge cases, and ask the model to state unknowns explicitly."
                    ),
                    commonTrap = "Pasting unverified AI citations or calculations directly to a client.",
                    recallPrompt = "How should AI outputs always be treated before external delivery?",
                    recallAnswer = "As unverified first drafts requiring human inspection of facts, math, and edge cases."
                ),
                WholeLifeLessonSpec(
                    id = "wl_l_12b",
                    domainId = "wl_digital_ai",
                    title = "Attention Ceilings & Vault Privacy Boundaries",
                    durationMinutes = 6,
                    epistemicTag = "practical_framework",
                    summary = "Separate ephemeral algorithmic feeds from intentional creative or research work.",
                    keyPrinciples = listOf(
                        "Keep API keys, financial ledger entries, and private journals isolated from shared prompts.",
                        "Turn off non-human banner notifications so attention stays user-directed."
                    ),
                    commonTrap = "Leaving sensitive PII or API secrets inside copied chat logs.",
                    recallPrompt = "What types of records must stay strictly excluded from external AI prompts?",
                    recallAnswer = "Credentials, API keys, private financial ledger balances, and locked personal journal entries."
                )
            ),
            exercise = WholeLifeExerciseSpec(
                id = "wl_e_12",
                domainId = "wl_digital_ai",
                prompt = "An AI model writes a polished tax summary with confident numbers and a statute link you have never seen. Right step?",
                options = listOf(
                    "Copy-paste straight to a client because the tone sounds authoritative",
                    "Verify the exact math independently and look up the official tax source directly",
                    "Ask the same chat window \"Are you sure?\" and trust yes"
                ),
                correctIndex = 1,
                explanation = "Confidence in phrasing does not prove factual accuracy; always verify figures externally."
            )
        ),
        WholeLifeDomainSpec(
            id = "wl_habits_systems",
            order = 13,
            title = "Habits & Life Systems",
            shortTitle = "Habits & Systems",
            pillarGroup = "life",
            linkedScorecardKeys = listOf("lifestyle_environment", "career_earning"),
            linkedGrowthHubId = "systems",
            summary = "Cue-routine-reward loops, Minimum/Standard/Stretch scaling, IF-THEN plans, and streak-safe relapse recovery.",
            whyItMatters = "Systems outlast fleeting motivation when energy dips.",
            nonClinicalBoundaryNote = "Zero streak-shame framing — missed days signal friction to redesign, never moral failure.",
            microChallengeTitle = "Define a 2-min Minimum floor for one shaky Life System",
            defaultBlockCategory = "systems",
            defaultBlockMinutes = 25,
            competencies = listOf(
                WholeLifeCompetencySpec("wl_c_13a", "wl_habits_systems", "Minimum / Standard / Stretch Scaling", "Executes a 2–5 minute Minimum version on low-energy days instead of zero."),
                WholeLifeCompetencySpec("wl_c_13b", "wl_habits_systems", "IF-THEN Implementation Intentions", "Pairs concrete environmental trigger with pre-decided obstacle fallback.")
            ),
            lessons = listOf(
                WholeLifeLessonSpec(
                    id = "wl_l_13a",
                    domainId = "wl_habits_systems",
                    title = "Two-Day Recovery & Environment Friction",
                    durationMinutes = 6,
                    epistemicTag = "established_finding",
                    summary = "Missing once rarely alters habit trajectories; what breaks loops is all-or-nothing shame after a miss.",
                    keyPrinciples = listOf(
                        "Use \"Never miss twice\" with a tiny 2-minute floor.",
                        "Add steps before bad habits; remove steps before good ones."
                    ),
                    commonTrap = "Abandoning a whole routine on Wednesday because Tuesday slipped.",
                    recallPrompt = "What does a Minimum Viable version prevent?",
                    recallAnswer = "All-or-nothing abandonment on stressed or exhausted days."
                ),
                WholeLifeLessonSpec(
                    id = "wl_l_13b",
                    domainId = "wl_habits_systems",
                    title = "System Stacking onto Stable Daily Anchors",
                    durationMinutes = 5,
                    epistemicTag = "practical_framework",
                    summary = "Attaching a new cue onto an existing daily anchor beats relying on clock alarms alone.",
                    keyPrinciples = listOf(
                        "Format: \"After [existing reliable action], I will immediately do [tiny new rep].\"",
                        "Review stalling systems weekly to lower initial friction."
                    ),
                    commonTrap = "Adding five unrelated morning habits simultaneously with vague timing.",
                    recallPrompt = "Why attach new habits to an existing routine anchor?",
                    recallAnswer = "Existing habits already fire reliably without spare working-memory effort."
                )
            ),
            exercise = WholeLifeExerciseSpec(
                id = "wl_e_13",
                domainId = "wl_habits_systems",
                prompt = "You broke a 12-day reading habit yesterday due to a late work emergency. Best response today?",
                options = listOf(
                    "Declare the streak ruined and drop reading for the month",
                    "Run the 2-minute Minimum (read 1 crisp page after dinner) to restart continuity cleanly",
                    "Read 3 hours tonight out of guilt to compensate"
                ),
                correctIndex = 1,
                explanation = "A low-friction 2-minute restart protects continuity without creating burnout or shame."
            )
        ),
        WholeLifeDomainSpec(
            id = "wl_creativity_content",
            order = 14,
            title = "Creativity & Content Production",
            shortTitle = "Creativity & Media",
            pillarGroup = "craft",
            linkedScorecardKeys = listOf("communication", "career_earning"),
            linkedGrowthHubId = "exploration",
            linkedRouteAction = "money",
            specialActionLabel = "Open Content Studio (Money)",
            summary = "Idea capture, storytelling clarity, short-form pacing & hooks, audio/visual craft, and honest publishing retrospectives.",
            whyItMatters = "Shipping original creative work builds voice, teaching mastery, and audience trust.",
            nonClinicalBoundaryNote = "Focus on repeatable creative craft — zero fabricated viral promises.",
            microChallengeTitle = "Draft 1 sharp 3-second hook + 1 published or review-ready draft",
            defaultBlockCategory = "deep-work",
            defaultBlockMinutes = 45,
            competencies = listOf(
                WholeLifeCompetencySpec("wl_c_14a", "wl_creativity_content", "Separate Creation From Editing", "Drafts freely first without mid-sentence perfectionism, then cuts 30% in editing."),
                WholeLifeCompetencySpec("wl_c_14b", "wl_creativity_content", "Viewer Clarity & Pacing Craft", "Hooks with clear stakes/curiosity in first 3 seconds and reviews retention objectively.")
            ),
            lessons = listOf(
                WholeLifeLessonSpec(
                    id = "wl_l_14a",
                    domainId = "wl_creativity_content",
                    title = "Divergent Drafting vs Convergent Editing",
                    durationMinutes = 6,
                    epistemicTag = "practical_framework",
                    summary = "Switching between generating and judging mid-sentence stalls creative output.",
                    keyPrinciples = listOf(
                        "Generate messy bullets fast in a capture sprint; edit clarity in a second pass.",
                        "Cut dead openings so attention lands directly on the core premise."
                    ),
                    commonTrap = "Rewriting opening sentence #1 twenty times before outlining the rest of the piece.",
                    recallPrompt = "Why separate drafting and editing into distinct passes?",
                    recallAnswer = "Trying to invent and critique simultaneously induces premature self-censorship and stalls momentum."
                ),
                WholeLifeLessonSpec(
                    id = "wl_l_14b",
                    domainId = "wl_creativity_content",
                    title = "Short-Form Pacing, Audio Hygiene & Retros",
                    durationMinutes = 6,
                    epistemicTag = "practical_framework",
                    summary = "Clean voice audio, pattern interrupts tied to meaning, and retro logs compound editing craft.",
                    keyPrinciples = listOf(
                        "Listeners tolerate imperfect visuals longer than muddy clipped audio.",
                        "Log one concrete editing improvement per published piece."
                    ),
                    commonTrap = "Adding chaotic sound effects without tightening the narrative arc.",
                    recallPrompt = "Which production upgrade lifts viewer retention fastest on a low budget?",
                    recallAnswer = "Clear, intelligible vocal audio paired with tight opening pacing."
                )
            ),
            exercise = WholeLifeExerciseSpec(
                id = "wl_e_14",
                domainId = "wl_creativity_content",
                prompt = "You have stared at a blank timeline for 35 minutes trying to perfect an opening clip transition. Best move?",
                options = listOf(
                    "Keep tweaking glow shaders until midnight",
                    "Finish a rough A-roll cut end-to-end in 20 minutes first, then polish audio and hooks on pass two",
                    "Scrap the entire project and search for a brand-new niche"
                ),
                correctIndex = 1,
                explanation = "Locking story structure before polish stops local micro-tweaks from stalling completion."
            )
        ),
        WholeLifeDomainSpec(
            id = "wl_practical_admin",
            order = 15,
            title = "Practical Life & Admin",
            shortTitle = "Life Admin",
            pillarGroup = "life",
            linkedScorecardKeys = listOf("lifestyle_environment", "financial_capability"),
            linkedGrowthHubId = "life_atlas",
            linkedRouteAction = "toolkit",
            specialActionLabel = "Open Real-Life Toolkit",
            summary = "Region-agnostic document security, recurring household upkeep, backups, errands batching, and calm checklists.",
            whyItMatters = "Smooth admin prevents small neglected chores from turning into expensive crises.",
            nonClinicalBoundaryNote = "Adapt regional ID, tax, and warranty checklists locally; store sensitive numbers only in secure storage.",
            microChallengeTitle = "Clear 15m batched admin pocket + verify backup/document shelf",
            defaultBlockCategory = "admin",
            defaultBlockMinutes = 25,
            competencies = listOf(
                WholeLifeCompetencySpec("wl_c_15a", "wl_practical_admin", "Weekly Batched Admin Sprint", "Handles renewals, bills, and errands in one calm 30-min weekly batch."),
                WholeLifeCompetencySpec("wl_c_15b", "wl_practical_admin", "Offline-Ready Document & Backup Hygiene", "Maintains encrypted backups plus clear expiry reminders for IDs/warranties.")
            ),
            lessons = listOf(
                WholeLifeLessonSpec(
                    id = "wl_l_15a",
                    domainId = "wl_practical_admin",
                    title = "Weekly Admin Batching & Paper-Trail Calm",
                    durationMinutes = 5,
                    epistemicTag = "practical_framework",
                    summary = "Grouping scattered forms, renewals, and errands into one Friday pocket removes daily mental static.",
                    keyPrinciples = listOf(
                        "Capture admin tasks immediately to an inbox; execute only during your admin window.",
                        "Set renewal reminders 30 days ahead of expiry."
                    ),
                    commonTrap = "Answering tiny admin errands mid-deep-work and losing 45 minutes of focus each time.",
                    recallPrompt = "How do you keep life admin from hijacking peak focus mornings?",
                    recallAnswer = "Capture it quickly and process everything during one scheduled afternoon admin block."
                ),
                WholeLifeLessonSpec(
                    id = "wl_l_15b",
                    domainId = "wl_practical_admin",
                    title = "3-2-1 Backup & Emergency Prep Checklist",
                    durationMinutes = 6,
                    epistemicTag = "practical_framework",
                    summary = "Encrypted backups and offline copies protect critical work and identity records against device loss.",
                    keyPrinciples = listOf(
                        "Keep 2+ copies on separate media with periodic test restores.",
                        "Export encrypted Cairn backups regularly before major updates."
                    ),
                    commonTrap = "Assuming cloud sync alone protects against accidental deletion or lockouts.",
                    recallPrompt = "Why test restoring an encrypted backup occasionally?",
                    recallAnswer = "An untested backup file only looks safe until you urgently need to unlock it."
                )
            ),
            exercise = WholeLifeExerciseSpec(
                id = "wl_e_15",
                domainId = "wl_practical_admin",
                prompt = "While in morning deep work you remember to renew an ID and order detergent. What protects focus cleanly?",
                options = listOf(
                    "Stop deep work immediately for 25 minutes to compare prices and log into portals",
                    "Capture both to Inbox in 10 seconds and handle them during today’s 16:00 Admin batch",
                    "Keep repeating them mentally while trying to write"
                ),
                correctIndex = 1,
                explanation = "Fast capture plus afternoon batching preserves both deep work continuity and reliability."
            )
        ),
        WholeLifeDomainSpec(
            id = "wl_values_purpose",
            order = 16,
            title = "Values, Purpose & Character",
            shortTitle = "Values & Character",
            pillarGroup = "life",
            linkedScorecardKeys = listOf("values_life_direction"),
            linkedGrowthHubId = "virtues",
            summary = "Franklin virtues, self-authorship without dogma, quiet kindness deeds, and honest weekly/quarterly course corrections.",
            whyItMatters = "Direction without character creates hollow speed; values align daily effort with who you want to be.",
            nonClinicalBoundaryNote = "Reflective character exploration supporting user autonomy — never ideological dogma.",
            microChallengeTitle = "Complete today’s Franklin Virtue check + 1 unannounced kindness deed",
            defaultBlockCategory = "rest",
            defaultBlockMinutes = 20,
            competencies = listOf(
                WholeLifeCompetencySpec("wl_c_16a", "wl_values_purpose", "Weekly Principle-Action Alignment", "Checks weekly calendar against stated top 3 personal values."),
                WholeLifeCompetencySpec("wl_c_16b", "wl_values_purpose", "Quiet Integrity Under Low Visibility", "Keeps promises and kind gestures even when nobody keeps score.")
            ),
            lessons = listOf(
                WholeLifeLessonSpec(
                    id = "wl_l_16a",
                    domainId = "wl_values_purpose",
                    title = "Franklin One-Virtue-Per-Week Practice",
                    durationMinutes = 6,
                    epistemicTag = "practical_framework",
                    summary = "Concentrating attention on one concrete virtue per week makes abstract ideals actionable.",
                    keyPrinciples = listOf(
                        "Pick one specific daily proof action for your focus virtue (e.g., Temperance, Sincerity, Order).",
                        "Audit gently at dusk without harsh condemnation."
                    ),
                    commonTrap = "Listing 15 sweeping values in a journal yet changing zero Tuesday calendar blocks.",
                    recallPrompt = "Why focus deeply on one virtue each week rather than all 13 at maximum intensity?",
                    recallAnswer = "Single-theme practice focuses attention cleanly in real daily decisions without overwhelm."
                ),
                WholeLifeLessonSpec(
                    id = "wl_l_16b",
                    domainId = "wl_values_purpose",
                    title = "Calibrating Ambition With Enoughness",
                    durationMinutes = 6,
                    epistemicTag = "practical_framework",
                    summary = "Defining clear sufficiency alongside growth goals prevents endless hedonic treadmill drift.",
                    keyPrinciples = listOf(
                        "Name what \"enough for peace and generosity\" looks like this year.",
                        "Review relationships and health alongside craft metrics every Sunday."
                    ),
                    commonTrap = "Treating money or productivity numbers as a substitute for character and presence.",
                    recallPrompt = "What checks whether ambition is drifting out of harmony with your values?",
                    recallAnswer = "A Sunday look at whether your calendar reflects relationships, health, and integrity—not output alone."
                )
            ),
            exercise = WholeLifeExerciseSpec(
                id = "wl_e_16",
                domainId = "wl_values_purpose",
                prompt = "During Sunday review you realize all 55 weekly hours went into work metrics while family and health got zero margin. Best move?",
                options = listOf(
                    "Promise yourself you will fix balance only after hitting an arbitrary income target years away",
                    "Protect 2 modest, concrete blocks for family + sleep gate right into Monday–Wednesday’s schedule",
                    "Delete all ambition goals completely"
                ),
                correctIndex = 1,
                explanation = "Embedding small concrete calendar protections turns stated values into real lived choices."
            )
        )
    )

    fun domainById(id: String): WholeLifeDomainSpec? = DOMAINS.firstOrNull { it.id == id }

    fun lessonById(id: String): WholeLifeLessonSpec? =
        DOMAINS.asSequence().flatMap { it.lessons.asSequence() }.firstOrNull { it.id == id }
}
