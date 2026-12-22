package com.selfcarehero.nativeapp.domain

/**
 * Shared, content-driven curriculum catalog for Cairn's Phase 5 Personal Development Ecosystem.
 *
 * Integrity & honesty rules:
 * - Zero invented studies, citations, author quotes, or fabricated statistics.
 * - Every lesson explicitly tags its epistemic status using [RESEARCH_TAGS].
 * - Domain B treats influence and manipulation awareness purely as ethical self-defense and autonomy protection.
 * - Domain C focuses on general communication competence and cross-links to Phase 4 English Studio
 *   without duplicating or conflating language proficiency with interpersonal skill.
 * - Domain F is strictly educational and skills-focused (never clinical diagnosis or psychiatric assessment).
 */
object PersonalDevelopmentCurriculumCatalog {

    val RESEARCH_TAGS: Set<String> = setOf(
        "established_finding",
        "scientific_theory",
        "ongoing_debate",
        "practical_framework",
        "illustrative_example",
        "needs_sourcing",
        "personal_exercise"
    )

    fun researchTagLabel(tag: String): String = when (tag) {
        "established_finding" -> "Established Research Pattern"
        "scientific_theory" -> "Theoretical Model"
        "ongoing_debate" -> "Debated / Context-Dependent"
        "practical_framework" -> "Practical Framework"
        "illustrative_example" -> "Illustrative Example"
        "needs_sourcing" -> "Needs Primary Sourcing"
        "personal_exercise" -> "Personal Reflection Exercise"
        else -> "Practical Framework"
    }

    val DOMAINS: List<LearningDomainSpec> = listOf(
        LearningDomainSpec(
            id = "dom_psych",
            code = "A",
            title = "Self-Understanding & Human Psychology",
            shortTitle = "Psychology",
            subtitle = "How attention, perception, memory, habits, and mental shortcuts shape everyday experience.",
            whyItMatters = "Understanding basic human tendencies helps you pause before blaming yourself or judging others too quickly.",
            categoryKey = "learning",
            difficultyBand = "Foundations -> Applied",
            ethicalNote = "Explores general psychological concepts for self-understanding—never labels, diagnoses, or rates personality traits.",
            relatedDomainIds = listOf("dom_critical", "dom_habits"),
            crossDomainLinks = listOf(
                LearningCrossDomainLink(
                    targetDomainId = "dom_critical",
                    targetLessonId = "pd_crit_5",
                    conceptBridge = "Evidence Limits & Research Literacy",
                    educationalReason = "Understanding bias and memory limits helps you weigh everyday claims before treating them as settled facts."
                ),
                LearningCrossDomainLink(
                    targetDomainId = "dom_habits",
                    targetLessonId = "pd_habits_1",
                    conceptBridge = "Cues & Behaviour Loops",
                    educationalReason = "Seeing how cues, attention, and reinforcement shape choices makes environment design more realistic."
                )
            ),
            competencies = listOf(
                LearningCompetencySpec(
                    id = "comp_psych_triggers",
                    domainId = "dom_psych",
                    title = "Noticing Context & Triggers",
                    description = "Distinguish immediate situation, automatic interpretation, and chosen response.",
                    observableIndicator = "Names situation + first thought before acting in a real moment."
                ),
                LearningCompetencySpec(
                    id = "comp_psych_memory_bias",
                    domainId = "dom_psych",
                    title = "Cognitive Shortcut Awareness",
                    description = "Spot when memory, confirmation, or hindsight shortcuts distort certainty.",
                    observableIndicator = "Tests an alternative explanation before reaching a conclusion."
                ),
                LearningCompetencySpec(
                    id = "comp_psych_evidence_limits",
                    domainId = "dom_psych",
                    title = "Limits of Popular Claims",
                    description = "Recognize oversimplified self-help claims and distinguish frameworks from evidence.",
                    observableIndicator = "Asks how a psychological claim would be tested or fail."
                ),
                LearningCompetencySpec(
                    id = "comp_psych_curiosity",
                    domainId = "dom_psych",
                    title = "Self-Observation Without Judgment",
                    description = "Describe patterns neutrally as data to adjust rather than fixed flaws.",
                    observableIndicator = "Logs a pattern neutrally and identifies one testable tweak."
                )
            )
        ),
        LearningDomainSpec(
            id = "dom_social",
            code = "B",
            title = "Human Behaviour & Social Dynamics",
            shortTitle = "Social Dynamics",
            subtitle = "Needs, incentives, trust, cooperation, negotiation, and protecting autonomy against manipulation.",
            whyItMatters = "Seeing incentives and boundaries clearly improves fair cooperation while helping you spot unhealthy pressure early.",
            categoryKey = "relationships",
            difficultyBand = "Foundations -> Applied",
            ethicalNote = "Defensive & ethical framing only: manipulation and coercion topics teach recognition, consent, and boundary protection—never exploitation.",
            relatedDomainIds = listOf("dom_comm", "dom_critical"),
            crossDomainLinks = listOf(
                LearningCrossDomainLink(
                    targetDomainId = "dom_comm",
                    targetLessonId = "pd_comm_3",
                    conceptBridge = "Calm Boundaries Under Pressure",
                    educationalReason = "Recognizing urgency or guilt pressure is most useful when paired with clear, neutral boundary phrasing."
                ),
                LearningCrossDomainLink(
                    targetDomainId = "dom_critical",
                    targetLessonId = "pd_crit_7",
                    conceptBridge = "Evaluating Persuasive Arguments",
                    educationalReason = "Separating emotional pressure from actual premises helps protect independent judgment."
                )
            ),
            competencies = listOf(
                LearningCompetencySpec(
                    id = "comp_social_incentives",
                    domainId = "dom_social",
                    title = "Reading Needs & Incentives",
                    description = "Look beneath surface positions to underlying needs, constraints, and incentives.",
                    observableIndicator = "Identifies at least one practical incentive on both sides of a disagreement."
                ),
                LearningCompetencySpec(
                    id = "comp_social_trust",
                    domainId = "dom_social",
                    title = "Trust & Fair Reciprocity",
                    description = "Build trust through small reliable commitments rather than grand promises.",
                    observableIndicator = "Sets clear expectations and follows through or updates early."
                ),
                LearningCompetencySpec(
                    id = "comp_social_autonomy",
                    domainId = "dom_social",
                    title = "Recognizing Pressure & Manipulation",
                    description = "Identify guilt-tripping, false urgency, shifting goalposts, and isolation cues.",
                    observableIndicator = "Slows down decisions under pressure and checks consent/facts independently."
                ),
                LearningCompetencySpec(
                    id = "comp_social_conflict",
                    domainId = "dom_social",
                    title = "Interest-Based Negotiation",
                    description = "Seek workable options that respect both sides' core constraints without self-erasure.",
                    observableIndicator = "States a clear minimum boundary alongside a collaborative option."
                )
            )
        ),
        LearningDomainSpec(
            id = "dom_comm",
            code = "C",
            title = "Communication & Interpersonal Mastery",
            shortTitle = "Communication",
            subtitle = "Active listening, assertiveness, boundaries, clear explanations, disagreement, and storytelling.",
            whyItMatters = "General communication skill is distinct from English language fluency: clear structure and warmth work in any language.",
            categoryKey = "relationships",
            difficultyBand = "Foundations -> Applied",
            ethicalNote = "Pairs cleanly with the Phase 4 Everyday English Speaking Studio while keeping language fluency separate from interpersonal competence.",
            relatedDomainIds = listOf("dom_emotion"),
            crossDomainLinks = listOf(
                LearningCrossDomainLink(
                    targetDomainId = "dom_emotion",
                    targetLessonId = "pd_emo_7",
                    conceptBridge = "Naming Needs Under Frustration",
                    educationalReason = "Clear communication improves when you can notice and name your own emotional state before replying."
                )
            ),
            linksToEnglishStudio = true,
            competencies = listOf(
                LearningCompetencySpec(
                    id = "comp_comm_listening",
                    domainId = "dom_comm",
                    title = "Active Listening & Reflection",
                    description = "Reflect the speaker's core point before adding advice or counter-arguments.",
                    observableIndicator = "Summarizes another person's concern accurately before replying."
                ),
                LearningCompetencySpec(
                    id = "comp_comm_boundaries",
                    domainId = "dom_comm",
                    title = "Assertiveness & Calm Boundaries",
                    description = "Make clear requests and say no kindly without over-apologizing or hostility.",
                    observableIndicator = "States a direct boundary in 1–2 neutral sentences."
                ),
                LearningCompetencySpec(
                    id = "comp_comm_disagreement",
                    domainId = "dom_comm",
                    title = "Constructive Disagreement",
                    description = "Separate ideas from identity and clarify shared goals before debating options.",
                    observableIndicator = "Acknowledges valid parts of another view before sharing divergence."
                ),
                LearningCompetencySpec(
                    id = "comp_comm_clarity",
                    domainId = "dom_comm",
                    title = "Structured Clarity & Storytelling",
                    description = "Adapt explanations to audience context using concrete examples and simple arcs.",
                    observableIndicator = "Explains an idea with context -> core point -> concrete example."
                )
            )
        ),
        LearningDomainSpec(
            id = "dom_habits",
            code = "D",
            title = "Habits, Behaviour Change & Self-Management",
            shortTitle = "Habits & Systems",
            subtitle = "Habit loops, environment design, starting hard tasks, systems vs motivation, and setback recovery.",
            whyItMatters = "Consistent progress depends less on bursts of willpower and more on clear cues, friction design, and compassionate resets.",
            categoryKey = "body",
            difficultyBand = "Foundations -> Applied",
            relatedDomainIds = listOf("dom_emotion", "dom_critical"),
            crossDomainLinks = listOf(
                LearningCrossDomainLink(
                    targetDomainId = "dom_emotion",
                    targetLessonId = "pd_emo_5",
                    conceptBridge = "Rest, Energy & Consistency",
                    educationalReason = "Sustainable habits depend on matching effort to realistic recovery rather than endless willpower."
                ),
                LearningCrossDomainLink(
                    targetDomainId = "dom_critical",
                    targetLessonId = "pd_crit_8",
                    conceptBridge = "Updating Plans & Forecasting",
                    educationalReason = "Treating missed days as data lets you revise schedules calmly instead of abandoning your goals."
                )
            ),
            competencies = listOf(
                LearningCompetencySpec(
                    id = "comp_habits_loops",
                    domainId = "dom_habits",
                    title = "Cue & Environment Design",
                    description = "Shape physical and digital surroundings to make helpful actions easier to start.",
                    observableIndicator = "Pairs a small habit with an existing daily anchor and reduces friction."
                ),
                LearningCompetencySpec(
                    id = "comp_habits_starting",
                    domainId = "dom_habits",
                    title = "Starting Small Under Low Energy",
                    description = "Use scaled minimums and task slicing to overcome procrastination without shame.",
                    observableIndicator = "Defines a 2-minute starting version and completes it on a low-energy day."
                ),
                LearningCompetencySpec(
                    id = "comp_habits_focus",
                    domainId = "dom_habits",
                    title = "Goal Decomposition & Attention",
                    description = "Break ambiguous goals into observable next steps and protect distraction-free blocks.",
                    observableIndicator = "Converts one broad goal into 2–3 concrete scheduled actions."
                ),
                LearningCompetencySpec(
                    id = "comp_habits_recovery",
                    domainId = "dom_habits",
                    title = "Setback Recovery & Iteration",
                    description = "Treat missed days as cue-design feedback instead of abandoning the whole system.",
                    observableIndicator = "Adjusts cue, timing, or scope after a missed streak instead of resetting."
                )
            )
        ),
        LearningDomainSpec(
            id = "dom_critical",
            code = "E",
            title = "Critical Thinking & Decision-Making",
            shortTitle = "Critical Thinking",
            subtitle = "Evidence evaluation, fallacies, uncertainty, correlation vs causation, and structured trade-offs.",
            whyItMatters = "Clearer reasoning protects your time, attention, and commitments when faced with confident but weakly supported claims.",
            categoryKey = "mind",
            difficultyBand = "Foundations -> Applied",
            relatedDomainIds = emptyList(),
            competencies = listOf(
                LearningCompetencySpec(
                    id = "comp_crit_evidence",
                    domainId = "dom_critical",
                    title = "Evaluating Claims & Evidence",
                    description = "Separate anecdotes, assumptions, and verifiable evidence before accepting a claim.",
                    observableIndicator = "Names what evidence would support and falsify a claim."
                ),
                LearningCompetencySpec(
                    id = "comp_crit_causation",
                    domainId = "dom_critical",
                    title = "Correlation vs Causation",
                    description = "Identify confounders, reverse causality, and coincidence before inferring cause.",
                    observableIndicator = "Lists at least one plausible alternative cause for an observed pattern."
                ),
                LearningCompetencySpec(
                    id = "comp_crit_fallacies",
                    domainId = "dom_critical",
                    title = "Spotting Framing & Fallacies",
                    description = "Recognize straw-manning, false dilemmas, ad hominem shifts, and base-rate neglect.",
                    observableIndicator = "Reframes a polarized claim into concrete options and probabilities."
                ),
                LearningCompetencySpec(
                    id = "comp_crit_decisions",
                    domainId = "dom_critical",
                    title = "Structured Trade-Offs & Humility",
                    description = "Weigh reversible vs irreversible decisions, criteria, uncertainty, and update triggers.",
                    observableIndicator = "States confidence level and one condition that would change their mind."
                )
            )
        ),
        LearningDomainSpec(
            id = "dom_emotion",
            code = "F",
            title = "Emotional Skills & Personal Wellbeing",
            shortTitle = "Emotional Skills",
            subtitle = "Emotional vocabulary, stress awareness, responding vs reacting, self-compassion, rest, and support.",
            whyItMatters = "Naming feelings accurately and building recovery routines steadies daily choices across every other area of life.",
            categoryKey = "joy",
            difficultyBand = "Foundations -> Applied",
            nonClinicalDisclaimer = "Educational self-development skill building only—NOT medical advice, psychiatric assessment, therapy, or clinical diagnosis. If distress feels persistent or overwhelming, consider speaking with a qualified healthcare professional or trusted support person.",
            relatedDomainIds = listOf("dom_critical"),
            crossDomainLinks = listOf(
                LearningCrossDomainLink(
                    targetDomainId = "dom_critical",
                    targetLessonId = "pd_crit_6",
                    conceptBridge = "Steadier Decisions Under Stress",
                    educationalReason = "Pausing strong emotional spikes makes it easier to examine trade-offs, probabilities, and alternatives clearly."
                )
            ),
            competencies = listOf(
                LearningCompetencySpec(
                    id = "comp_emo_labeling",
                    domainId = "dom_emotion",
                    title = "Emotional Vocabulary & Granularity",
                    description = "Move beyond vague 'bad/stressed' labels to specific feelings and underlying needs.",
                    observableIndicator = "Names a nuanced feeling alongside the physical cue or context."
                ),
                LearningCompetencySpec(
                    id = "comp_emo_pause",
                    domainId = "dom_emotion",
                    title = "Responding Instead of Reacting",
                    description = "Create a brief breathing/labeling gap between emotional spike and action.",
                    observableIndicator = "Uses a short pause before answering or deciding during mild tension."
                ),
                LearningCompetencySpec(
                    id = "comp_emo_compassion",
                    domainId = "dom_emotion",
                    title = "Self-Compassion Over Rumination",
                    description = "Replace harsh global self-criticism with realistic, actionable accountability.",
                    observableIndicator = "Reframes a mistake into neutral observation plus one next step."
                ),
                LearningCompetencySpec(
                    id = "comp_emo_recovery",
                    domainId = "dom_emotion",
                    title = "Rest, Energy & Seeking Support",
                    description = "Treat recovery as necessary maintenance and recognize when outside support helps.",
                    observableIndicator = "Plans deliberate rest or reaches out to a trusted person when overloaded."
                )
            )
        )
    )

    val PATHWAYS: List<LearningPathwaySpec> = listOf(
        LearningPathwaySpec(
            id = "path_psych",
            domainId = "dom_psych",
            title = "Foundations of Self-Understanding",
            summary = "Move from automatic reactions to curious, evidence-aware observation of how your mind interprets situations.",
            targetOutcome = "Spot context, cognitive shortcuts, and overstated claims in daily life.",
            estimatedMinutesPerSession = 8,
            stages = listOf(
                LearningStageSpec("st_psych_1", 1, "Foundations", "Foundations", "Situation, interpretation, and attention.", listOf("mod_psych_1")),
                LearningStageSpec("st_psych_2", 2, "Developing", "Developing", "Biases, memory, and automatic loops.", listOf("mod_psych_2")),
                LearningStageSpec("st_psych_3", 3, "Applied", "Applied", "Social context and research limits.", listOf("mod_psych_3"))
            )
        ),
        LearningPathwaySpec(
            id = "path_social",
            domainId = "dom_social",
            title = "Social Dynamics & Autonomy Protection",
            summary = "Understand needs, incentives, trust, fair negotiation, and ethical defense against coercive pressure.",
            targetOutcome = "Navigate everyday social dynamics clearly while protecting personal autonomy.",
            estimatedMinutesPerSession = 8,
            stages = listOf(
                LearningStageSpec("st_social_1", 1, "Foundations", "Foundations", "Needs, norms, and incentives.", listOf("mod_social_1")),
                LearningStageSpec("st_social_2", 2, "Developing", "Developing", "Trust, fairness, and conflict.", listOf("mod_social_2")),
                LearningStageSpec("st_social_3", 3, "Applied", "Applied", "Manipulation awareness & consent.", listOf("mod_social_3"))
            )
        ),
        LearningPathwaySpec(
            id = "path_comm",
            domainId = "dom_comm",
            title = "Interpersonal Communication Mastery",
            summary = "General human communication skills—distinct from English language drills—linking directly to Phase 4 when desired.",
            targetOutcome = "Listen clearly, set calm boundaries, disagree constructively, and structure explanations.",
            estimatedMinutesPerSession = 8,
            stages = listOf(
                LearningStageSpec("st_comm_1", 1, "Foundations", "Foundations", "Listening and calm assertiveness.", listOf("mod_comm_1")),
                LearningStageSpec("st_comm_2", 2, "Developing", "Developing", "Boundaries and disagreement.", listOf("mod_comm_2")),
                LearningStageSpec("st_comm_3", 3, "Applied", "Applied", "Clarity, storytelling, and trust.", listOf("mod_comm_3"))
            )
        ),
        LearningPathwaySpec(
            id = "path_habits",
            domainId = "dom_habits",
            title = "Practical Behaviour Change & Self-Management",
            summary = "Build durable routines with environment design, 2-minute starts, focus systems, and compassionate resets.",
            targetOutcome = "Keep core commitments steady even during busy or low-energy weeks.",
            estimatedMinutesPerSession = 7,
            stages = listOf(
                LearningStageSpec("st_habits_1", 1, "Foundations", "Foundations", "Habit loops and environments.", listOf("mod_habits_1")),
                LearningStageSpec("st_habits_2", 2, "Developing", "Developing", "Starting hard tasks and systems.", listOf("mod_habits_2")),
                LearningStageSpec("st_habits_3", 3, "Applied", "Applied", "Attention and setback recovery.", listOf("mod_habits_3"))
            )
        ),
        LearningPathwaySpec(
            id = "path_critical",
            domainId = "dom_critical",
            title = "Clear Thinking & Trade-Off Decisions",
            summary = "Evaluate evidence, spot common reasoning traps, weigh uncertainty, and update beliefs honestly.",
            targetOutcome = "Make steadier decisions without false certainty or rushed conclusions.",
            estimatedMinutesPerSession = 9,
            stages = listOf(
                LearningStageSpec("st_critical_1", 1, "Foundations", "Foundations", "Claims, evidence, and fallacies.", listOf("mod_critical_1")),
                LearningStageSpec("st_critical_2", 2, "Developing", "Developing", "Uncertainty and causation.", listOf("mod_critical_2")),
                LearningStageSpec("st_critical_3", 3, "Applied", "Applied", "Research literacy and decisions.", listOf("mod_critical_3"))
            )
        ),
        LearningPathwaySpec(
            id = "path_emotion",
            domainId = "dom_emotion",
            title = "Emotional Skills & Daily Recovery",
            summary = "Non-clinical skills for naming emotions, pausing under stress, self-compassion, rest, and seeking support.",
            targetOutcome = "Respond steadier during friction and know when rest or human support is needed.",
            estimatedMinutesPerSession = 7,
            stages = listOf(
                LearningStageSpec("st_emotion_1", 1, "Foundations", "Foundations", "Emotional vocabulary and stress.", listOf("mod_emotion_1")),
                LearningStageSpec("st_emotion_2", 2, "Developing", "Developing", "Responding vs reacting.", listOf("mod_emotion_2")),
                LearningStageSpec("st_emotion_3", 3, "Applied", "Applied", "Rest cycles and seeking support.", listOf("mod_emotion_3"))
            )
        )
    )

    val MODULES: List<LearningModuleSpec> = listOf(
        // Domain A
        LearningModuleSpec("mod_psych_1", "path_psych", "st_psych_1", "Situation & Interpretation", "Notice what happened vs the story added.", emptyList(), listOf("pd_psych_1", "pd_psych_2")),
        LearningModuleSpec("mod_psych_2", "path_psych", "st_psych_2", "Memory, Load & Mental Shortcuts", "How working memory, shortcuts, and conditioning shape intuition.", listOf("mod_psych_1"), listOf("pd_psych_3", "pd_psych_4", "pd_psych_7")),
        LearningModuleSpec("mod_psych_3", "path_psych", "st_psych_3", "Social Context, Dual-Process & Evidence Limits", "Balancing behavioural insights with research humility.", listOf("mod_psych_2"), listOf("pd_psych_5", "pd_psych_6", "pd_psych_8")),
        // Domain B
        LearningModuleSpec("mod_social_1", "path_social", "st_social_1", "Needs, Incentives & Norms", "How everyday context shapes choices.", emptyList(), listOf("pd_social_1", "pd_social_2")),
        LearningModuleSpec("mod_social_2", "path_social", "st_social_2", "Trust, Conflict & Negotiation", "Fair agreements without self-erasure.", listOf("mod_social_1"), listOf("pd_social_3", "pd_social_4")),
        LearningModuleSpec("mod_social_3", "path_social", "st_social_3", "Recognizing Manipulation & Autonomy", "Ethical defense against coercive patterns, framing, and conflicts of interest.", listOf("mod_social_2"), listOf("pd_social_5", "pd_social_6", "pd_social_7", "pd_social_8")),
        // Domain C
        LearningModuleSpec("mod_comm_1", "path_comm", "st_comm_1", "Listening & Assertive Basics", "Clarity before persuasion.", emptyList(), listOf("pd_comm_1", "pd_comm_2")),
        LearningModuleSpec("mod_comm_2", "path_comm", "st_comm_2", "Boundaries, Disagreement & Nonverbal Caveats", "Respectful firmness without pretending to read hidden thoughts.", listOf("mod_comm_1"), listOf("pd_comm_3", "pd_comm_4", "pd_comm_7")),
        LearningModuleSpec("mod_comm_3", "path_comm", "st_comm_3", "Explanations, Storytelling & Audiences", "Helping ideas land clearly across settings.", listOf("mod_comm_2"), listOf("pd_comm_5", "pd_comm_6", "pd_comm_8")),
        // Domain D
        LearningModuleSpec("mod_habits_1", "path_habits", "st_habits_1", "Cues & Environment Design", "Make the next right step visible.", emptyList(), listOf("pd_habits_1", "pd_habits_2")),
        LearningModuleSpec("mod_habits_2", "path_habits", "st_habits_2", "Starting Small & Systems", "Action before motivation arrives.", listOf("mod_habits_1"), listOf("pd_habits_3", "pd_habits_4")),
        LearningModuleSpec("mod_habits_3", "path_habits", "st_habits_3", "Focus, Regulation & Maintenance", "Designing for imperfect weeks and long-term upkeep.", listOf("mod_habits_2"), listOf("pd_habits_5", "pd_habits_6", "pd_habits_7", "pd_habits_8")),
        // Domain E
        LearningModuleSpec("mod_critical_1", "path_critical", "st_critical_1", "Claims, Arguments & Fallacies", "Separate premises and evidence from rhetoric.", emptyList(), listOf("pd_crit_1", "pd_crit_2", "pd_crit_7")),
        LearningModuleSpec("mod_critical_2", "path_critical", "st_critical_2", "Uncertainty & Causation", "Think in likelihoods and confounders.", listOf("mod_critical_1"), listOf("pd_crit_3", "pd_crit_4")),
        LearningModuleSpec("mod_critical_3", "path_critical", "st_critical_3", "Research Literacy, Forecasting & Decisions", "Structured trade-offs and honest belief revision.", listOf("mod_critical_2"), listOf("pd_crit_5", "pd_crit_6", "pd_crit_8")),
        // Domain F
        LearningModuleSpec("mod_emotion_1", "path_emotion", "st_emotion_1", "Vocabulary & Stress Signals", "Name specific feelings without diagnosis.", emptyList(), listOf("pd_emo_1", "pd_emo_2")),
        LearningModuleSpec("mod_emotion_2", "path_emotion", "st_emotion_2", "Pause, Frustration & Self-Compassion", "Steady choices and clear needs under discomfort.", listOf("mod_emotion_1"), listOf("pd_emo_3", "pd_emo_4", "pd_emo_7")),
        LearningModuleSpec("mod_emotion_3", "path_emotion", "st_emotion_3", "Rest, Routines & Seeking Support", "Sustainable energy, honest science limits, and connection.", listOf("mod_emotion_2"), listOf("pd_emo_5", "pd_emo_6", "pd_emo_8"))
    )

    val LESSONS: List<LearningLessonSpec> = listOf(
        // ==================== DOMAIN A: PSYCHOLOGY ====================
        LearningLessonSpec(
            id = "pd_psych_1",
            domainId = "dom_psych",
            pathwayId = "path_psych",
            stageId = "st_psych_1",
            moduleId = "mod_psych_1",
            orderIndex = 1,
            title = "Event vs Interpretation",
            summary = "Separate observable facts from the automatic story your mind attaches.",
            estimatedMinutes = 6,
            difficultyRank = 1,
            prerequisiteLessonIds = emptyList(),
            competencyIds = listOf("comp_psych_triggers"),
            learningObjectives = listOf(
                "Separate an observable event from an interpretation.",
                "Draft one neutral alternative explanation before reacting."
            ),
            whyItMatters = "Treating your first guess as a fact triggers unnecessary stress and conflict.",
            coreExplanation = "Human minds automatically compress ambiguous cues into quick stories. A delayed reply is an event; 'they are upset with me' is an interpretation. Separating the two gives you room to check evidence before reacting or spiraling.",
            concreteExamples = listOf(
                "Event: A colleague walked past without smiling. Story: 'They dislike me.' Alternative: 'They were rushing to a call or lost in thought.'",
                "Event: You missed a study block. Story: 'I always quit.' Alternative: 'Tuesday evening ran late; the cue needs adjusting.'"
            ),
            commonMisconceptions = listOf(
                "Positive thinking does not mean ignoring real issues—it means checking facts before picking a response."
            ),
            researchTag = "practical_framework",
            researchNote = "A widely used cognitive-behavioural self-observation framework; no specific trial citation claimed here.",
            appliedChallengePrompt = "Once today, notice one moment of irritation and write down: Fact -> First Story -> One Alternative.",
            recallQuestion = "What is the practical difference between an event and an interpretation?",
            recallAnswer = "An event can be observed neutrally (e.g., on video), while an interpretation adds meaning, motive, or prediction.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_psych_1_a",
                    kind = "choice",
                    prompt = "Which statement describes an observable event rather than an interpretation?",
                    options = listOf(
                        "My manager ignored my message because they don't value my work.",
                        "My message from 10:00 AM has no reply yet at 3:00 PM.",
                        "My team is secretly annoyed about the schedule change."
                    ),
                    correctOptionIndex = 1,
                    explanation = "Timestamps and absence of a reply are observable; assumed motives are interpretations.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_psych_1_b",
                    kind = "open_reflection",
                    prompt = "Think of a recent minor misunderstanding. What was the plain fact vs your first assumption?",
                    contextHint = "Private reflection only—stored locally and never graded.",
                    explanation = "Noticing assumptions calmly weakens automatic reactivity.",
                    researchTag = "personal_exercise",
                    isNonGradedReflection = true
                )
            ),
            relatedLessonIds = listOf("pd_emo_1"),
            crossDomainNote = "Connects directly to Emotional Vocabulary (Domain F): accurate labels depend on seeing facts clearly."
        ),
        LearningLessonSpec(
            id = "pd_psych_2",
            domainId = "dom_psych",
            pathwayId = "path_psych",
            stageId = "st_psych_1",
            moduleId = "mod_psych_1",
            orderIndex = 2,
            title = "Attention Is Selective",
            summary = "Understand why your brain filters most details and amplifies what feels urgent or familiar.",
            estimatedMinutes = 6,
            difficultyRank = 2,
            prerequisiteLessonIds = listOf("pd_psych_1"),
            competencyIds = listOf("comp_psych_triggers", "comp_psych_curiosity"),
            learningObjectives = listOf(
                "Explain why confidence in memory does not guarantee completeness.",
                "Identify what pulls attention away from intended priorities."
            ),
            whyItMatters = "What you miss often matters as much as what grabbed your focus first.",
            coreExplanation = "Working attention handles only a narrow slice of incoming information at once. Stress, novelty, and strong emotions act like spotlights that zoom in sharply while hiding context. Knowing attention is selective encourages checking notes, asking others, and pausing before declaring 'nothing good happened today.'",
            concreteExamples = listOf(
                "After one awkward remark in a 30-minute chat, attention replays that 5-second moment and hides 29 pleasant minutes.",
                "Checking phone alerts mid-task breaks continuity even when you only glance for two seconds."
            ),
            commonMisconceptions = listOf(
                "Multitasking rarely processes two complex thoughts simultaneously; it switches attention rapidly with friction."
            ),
            researchTag = "established_finding",
            researchNote = "Broad, well-established cognitive psychology principle regarding limited attentional capacity; exact effect sizes depend on task design.",
            appliedChallengePrompt = "At day's end, name one helpful or neutral detail you almost overlooked because something urgent grabbed attention.",
            recallQuestion = "Why can two honest people remember the same conversation differently?",
            recallAnswer = "Selective attention spotlights different details based on each person's stress, goals, and expectations.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_psych_2_a",
                    kind = "scenario_analysis",
                    prompt = "You leave a meeting feeling it 'went terribly' because you stumbled on one sentence. Which lens is most accurate?",
                    options = listOf(
                        "My feeling proves the entire meeting failed.",
                        "My attention zoomed into one awkward moment; I should check concrete outcomes and reactions.",
                        "I should stop speaking up so I never stumble again."
                    ),
                    correctOptionIndex = 1,
                    explanation = "Emotional salience amplifies errors while hiding neutral or positive feedback.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_psych_2_b",
                    kind = "choice",
                    prompt = "What is the main cost of frequent notification checks during deep reading?",
                    options = listOf(
                        "Attention switching adds mental reset cost and fragments comprehension.",
                        "It trains the brain to read faster with zero error.",
                        "It improves long-term memory recall."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Task switching interrupts working context and requires time to reload.",
                    researchTag = "established_finding"
                )
            ),
            relatedLessonIds = listOf("pd_habits_5"),
            crossDomainNote = "Connects to Attention & Goal Decomposition (Domain D)."
        ),
        LearningLessonSpec(
            id = "pd_psych_3",
            domainId = "dom_psych",
            pathwayId = "path_psych",
            stageId = "st_psych_2",
            moduleId = "mod_psych_2",
            orderIndex = 3,
            title = "Confirmation & Hindsight Shortcuts",
            summary = "Spot the subtle pull to collect supporting clues and assume outcomes were 'obvious all along.'",
            estimatedMinutes = 8,
            difficultyRank = 3,
            prerequisiteLessonIds = listOf("pd_psych_2"),
            competencyIds = listOf("comp_psych_memory_bias"),
            learningObjectives = listOf(
                "Identify confirmation bias in personal judgements.",
                "Describe one habit that reduces hindsight overconfidence."
            ),
            whyItMatters = "Fast pattern-seeking feels intelligent, yet it quietly hardens wrong first impressions.",
            coreExplanation = "Once we hold a hypothesis—about ourselves, a friend, or a plan—we naturally notice evidence that fits it and dismiss counter-examples as exceptions. Afterward, hindsight makes the final outcome feel predictable. Writing predictions briefly before events helps keep honesty intact.",
            concreteExamples = listOf(
                "Deciding 'I'm bad at mornings' makes you remember sleepy days and forget the times you felt fine after walking outside.",
                "Judging a past decision only by its lucky or unlucky outcome hides what you could actually know beforehand."
            ),
            commonMisconceptions = listOf(
                "Being smart does not eliminate confirmation bias; it can make rationalizing a first belief even easier."
            ),
            researchTag = "established_finding",
            researchNote = "Robust phenomenon across judgment literature; individual bias magnitude varies widely by context and incentives.",
            appliedChallengePrompt = "Before making one small belief statement today, ask: 'What would change my mind about this?'",
            recallQuestion = "What is the best simple counterweight to hindsight bias?",
            recallAnswer = "Writing down your reasoning and uncertainty *before* seeing the outcome.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_psych_3_a",
                    kind = "evidence_check",
                    prompt = "Which question best counters confirmation bias when testing 'I am terrible at presentations'?",
                    options = listOf(
                        "Why do I always mess up when people look at me?",
                        "What are two moments where I explained something clearly, and what was different then?",
                        "Which famous speakers were born confident?"
                    ),
                    correctOptionIndex = 1,
                    explanation = "Actively searching for disconfirming examples balances selective memory.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_psych_3_b",
                    kind = "choice",
                    prompt = "Evaluating a past choice solely by whether it turned out well—ignoring the information available at the time—is an example of:",
                    options = listOf(
                        "Outcome/hindsight bias",
                        "Active listening",
                        "Environment design"
                    ),
                    correctOptionIndex = 0,
                    explanation = "Good decisions can face unlucky outcomes and risky decisions can get lucky.",
                    researchTag = "scientific_theory"
                )
            ),
            relatedLessonIds = listOf("pd_crit_1"),
            crossDomainNote = "Directly feeds Critical Thinking (Domain E): testing beliefs against counter-evidence."
        ),
        LearningLessonSpec(
            id = "pd_psych_4",
            domainId = "dom_psych",
            pathwayId = "path_psych",
            stageId = "st_psych_2",
            moduleId = "mod_psych_2",
            orderIndex = 4,
            title = "State vs Fixed Identity",
            summary = "Distinguish temporary energy or mood states from permanent personality traits.",
            estimatedMinutes = 7,
            difficultyRank = 4,
            prerequisiteLessonIds = listOf("pd_psych_3"),
            competencyIds = listOf("comp_psych_curiosity"),
            learningObjectives = listOf(
                "Reframe trait labels into changeable state descriptions.",
                "Notice how sleep, hunger, and stress shift daily perception."
            ),
            whyItMatters = "Calling a tired afternoon 'I am lazy' turns a solvable cue problem into a heavy identity verdict.",
            coreExplanation = "People routinely underestimate how strongly short-term states—sleep debt, hunger, social overload, low sunlight—change patience and motivation. Saying 'I am running low on focus right now' invites practical recovery rather than despair.",
            concreteExamples = listOf(
                "Label: 'I'm an irritable person.' State view: 'After 5 hours of sleep and skipped lunch, my patience dropped.'",
                "Label: 'I'm shy forever.' State view: 'I felt tense entering a loud room where I knew nobody.'"
            ),
            commonMisconceptions = listOf(
                "Explaining behaviour via state does not excuse harmful actions; it identifies levers that make better choices realistic."
            ),
            researchTag = "practical_framework",
            researchNote = "Practical self-observation distinction grounded in basic situation-person interaction principles.",
            appliedChallengePrompt = "Replace one 'I am [negative trait]' thought today with 'Right now I feel [state] after [context].'",
            recallQuestion = "Why is describing a state more actionable than assigning a fixed label?",
            recallAnswer = "States point to concrete levers like rest, timing, support, or smaller steps.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_psych_4_a",
                    kind = "rewrite_prompt",
                    prompt = "Rewrite 'I'm hopeless at staying organized' as a neutral, specific observation.",
                    contextHint = "Include a context cue or timeframe (e.g., 'this week', 'when', 'right now').",
                    requiredSignals = listOf("this week", "right now", "when", "today", "lately", "queue", "list", "morning", "evening"),
                    explanation = "Specific context words ('when', 'this week', 'right now') turn a global verdict into a solvable pattern.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_psych_4_b",
                    kind = "choice",
                    prompt = "Which phrase keeps accountability while avoiding fixed identity labeling?",
                    options = listOf(
                        "I snapped because I'm just a bad friend.",
                        "I snapped while overwhelmed; I owe an apology and a plan to pause earlier.",
                        "It doesn't count because I was tired."
                    ),
                    correctOptionIndex = 1,
                    explanation = "Context explains friction without removing responsibility or repair.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = listOf("pd_emo_4"),
            crossDomainNote = "Reinforces Self-Compassion Over Rumination (Domain F)."
        ),
        LearningLessonSpec(
            id = "pd_psych_5",
            domainId = "dom_psych",
            pathwayId = "path_psych",
            stageId = "st_psych_3",
            moduleId = "mod_psych_3",
            orderIndex = 5,
            title = "Context Shapes Behaviour More Than We Guess",
            summary = "Account for situational pressures when explaining both your own choices and others'.",
            estimatedMinutes = 8,
            difficultyRank = 5,
            prerequisiteLessonIds = listOf("pd_psych_4"),
            competencyIds = listOf("comp_psych_memory_bias"),
            learningObjectives = listOf(
                "Avoid blaming character alone before checking context.",
                "Recognize double standards in how we judge ourselves vs others."
            ),
            whyItMatters = "People often excuse their own slip with context ('bad day') while judging others' slip as character ('rude').",
            coreExplanation = "Social situations carry unspoken norms, deadlines, power differences, and resource limits. Asking 'What context would make a reasonable person act this way?' widens perspective—without abandoning clear personal boundaries when behaviour causes harm.",
            concreteExamples = listOf(
                "A driver cutting you off might be rushing to an emergency—or careless. You still keep safe distance without escalating anger.",
                "Skipping a workout during a travel week reflects disrupted environment rather than lost values."
            ),
            commonMisconceptions = listOf(
                "Understanding context does NOT mean tolerating mistreatment; you can hold firm boundaries while staying curious."
            ),
            researchTag = "scientific_theory",
            researchNote = "Draws on attribution asymmetry concepts in social psychology; cultural variation exists across populations.",
            appliedChallengePrompt = "Notice one judgment about someone else today and list one plausible situational constraint.",
            recallQuestion = "What asymmetry often appears when we judge mistakes?",
            recallAnswer = "We explain our own slips with circumstances and others' slips with fixed character traits.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_psych_5_a",
                    kind = "scenario_analysis",
                    prompt = "A teammate misses a handoff deadline during a hectic launch week. Which response balances empathy and accountability?",
                    options = listOf(
                        "Assume they don't care about the team and cut them out.",
                        "Ask what blocked the handoff, clarify the impact, and agree on a backup check-in.",
                        "Say nothing and quietly redo their work every time."
                    ),
                    correctOptionIndex = 1,
                    explanation = "Exploring context while naming impact preserves both fairness and standards.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_psych_5_b",
                    kind = "choice",
                    prompt = "Does considering situational context prevent setting firm boundaries?",
                    options = listOf(
                        "No—you can understand why someone acted a way and still decline harmful behaviour.",
                        "Yes—context always excuses everything."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Explanation is not the same as justification or permission.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = listOf("pd_social_1"),
            crossDomainNote = "Bridges Psychology (Domain A) directly into Social Dynamics (Domain B)."
        ),
        LearningLessonSpec(
            id = "pd_psych_6",
            domainId = "dom_psych",
            pathwayId = "path_psych",
            stageId = "st_psych_3",
            moduleId = "mod_psych_3",
            orderIndex = 6,
            title = "Limits of Pop Psychology",
            summary = "Spot oversimplified personality quizzes, universal 'rules,' and unreplicated claims.",
            estimatedMinutes = 8,
            difficultyRank = 6,
            prerequisiteLessonIds = listOf("pd_psych_5"),
            competencyIds = listOf("comp_psych_evidence_limits"),
            learningObjectives = listOf(
                "Distinguish metaphors and frameworks from replicated empirical findings.",
                "Question claims promising one universal fix for all humans."
            ),
            whyItMatters = "Treating a catchy slogan as hard science leads to false certainty and misplaced self-criticism.",
            coreExplanation = "Human behaviour varies widely across cultures, ages, and situations. When a book, video, or quiz claims 'science proves 100% of people do X' or sorts everyone into rigid boxes, check whether it describes a loose metaphor, an unverified headline, or a carefully replicated pattern with limits.",
            concreteExamples = listOf(
                "Claim: '21 days automatically locks in any habit.' Reality: habit formation timelines vary hugely by complexity and consistency.",
                "Quiz result: 'You are strictly Type X.' Useful only as a playful conversation starter, not a permanent identity ceiling."
            ),
            commonMisconceptions = listOf(
                "Skepticism is not cynicism—you can still borrow helpful practical metaphors as long as you label them honestly."
            ),
            researchTag = "ongoing_debate",
            researchNote = "Many popularized behavioural findings face replication and context-sensitivity debates; exact primary citations should be verified before asserting quantitative claims.",
            appliedChallengePrompt = "Next time you hear a viral psychology claim, ask: 'Under what conditions might this NOT hold?'",
            recallQuestion = "Why is it important to label a practical framework separately from an established finding?",
            recallAnswer = "Frameworks can help organize action without claiming universal scientific proof.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_psych_6_a",
                    kind = "evidence_check",
                    prompt = "A social post says: 'Everyone forms any habit in exactly 21 days—neuroscience proved it.' What is the clearest assessment?",
                    options = listOf(
                        "An oversimplified claim presented with false certainty; real timelines vary widely.",
                        "A guaranteed law that works identically for everyone.",
                        "Proof you failed if day 22 still feels hard."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Healthy scientific literacy treats exact universal timelines skeptically.",
                    researchTag = "ongoing_debate"
                ),
                LearningExerciseSpec(
                    id = "ex_psych_6_b",
                    kind = "open_reflection",
                    prompt = "Is there one popular self-help rule you've treated as absolute that actually works only sometimes for you?",
                    contextHint = "Private note only—never scored.",
                    explanation = "Adapting ideas to your real context beats rigid self-blame.",
                    researchTag = "personal_exercise",
                    isNonGradedReflection = true
                )
            ),
            relatedLessonIds = listOf("pd_crit_5"),
            crossDomainNote = "Connects directly to Research Literacy (Domain E)."
        ),
        LearningLessonSpec(
            id = "pd_psych_7",
            domainId = "dom_psych",
            pathwayId = "path_psych",
            stageId = "st_psych_2",
            moduleId = "mod_psych_2",
            orderIndex = 7,
            title = "Working Memory, Encoding & Cognitive Load",
            summary = "Why holding too many details at once stalls learning, and how chunking and retrieval strengthen recall.",
            estimatedMinutes = 8,
            difficultyRank = 6,
            sourceValidationStatus = "validated_concept",
            prerequisiteLessonIds = listOf("pd_psych_4"),
            competencyIds = listOf("comp_psych_memory_bias"),
            learningObjectives = listOf(
                "Distinguish temporary working memory capacity from durable long-term encoding.",
                "Spot avoidable cognitive load in study or work instructions."
            ),
            whyItMatters = "When a task feels overwhelming, it is often overloaded working memory rather than weak effort.",
            coreExplanation = "Working memory holds only a handful of unfamiliar items while you manipulate them. Long-term memory stores connected schemas that lighten load when retrieved later. Spacing recall, chunking steps into plain sequences, and writing intermediate notes free mental workspace for actual reasoning.",
            concreteExamples = listOf(
                "Writing down 3 key steps before editing a complex draft instead of juggling all revisions mentally.",
                "Testing yourself from a blank card beats re-reading the same highlighted paragraph three times."
            ),
            commonMisconceptions = listOf(
                "Familiarity while re-reading is not the same as durable retrieval under real pressure.",
                "Multitasking rarely multiplies output; rapid switching creates extra working-memory friction."
            ),
            researchTag = "established_finding",
            researchNote = "General cognitive psychology principle; exact individual capacity varies by context, prior knowledge, and fatigue.",
            appliedChallengePrompt = "Next time you feel mentally stuck on a task, externalize 3 loose details onto paper before continuing.",
            recallQuestion = "Why does writing down intermediate steps often reduce overwhelm immediately?",
            recallAnswer = "It offloads limited working memory so attention can focus on reasoning and one concrete step at a time.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_psych_7_a",
                    kind = "choice",
                    prompt = "Which study move usually builds stronger long-term recall than passively re-reading notes?",
                    options = listOf(
                        "Brief self-testing from memory, followed by checking gaps and spacing the next review.",
                        "Highlighting entire pages in brighter colors while switching apps."
                    ),
                    correctOptionIndex = 0,
                    rubricCriteria = listOf("Identifies active retrieval", "Accounts for spacing"),
                    whyItMattersHint = "Passive recognition feels easy in the moment, which can mislead self-assessment.",
                    alternativeReasoningHint = "Explaining an idea simply to someone else is another strong active retrieval format.",
                    explanation = "Active retrieval strengthens the pathway back to the idea when notes are closed.",
                    researchTag = "established_finding"
                ),
                LearningExerciseSpec(
                    id = "ex_psych_7_b",
                    kind = "multi_step",
                    prompt = "Break down one mentally crowded task using a 3-step working-memory reset.",
                    multiStepPrompts = listOf(
                        "1. Name the single outcome you want.",
                        "2. Write the 2–3 details you are juggling mentally.",
                        "3. Pick one tiny next action under 5 minutes."
                    ),
                    requiredSignals = listOf("step", "next", "write", "list", "focus", "action"),
                    rubricCriteria = listOf("Externalizes loose details", "Ends with a concrete next step"),
                    whyItMattersHint = "Reducing hidden load lowers resistance to starting.",
                    explanation = "Externalizing and sequencing turns mental clutter into a manageable plan.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = listOf("pd_habits_5"),
            crossDomainNote = "Connects directly to Attention & Task Slicing (Domain D)."
        ),
        LearningLessonSpec(
            id = "pd_psych_8",
            domainId = "dom_psych",
            pathwayId = "path_psych",
            stageId = "st_psych_3",
            moduleId = "mod_psych_3",
            orderIndex = 8,
            title = "Conditioning, Dual-Process Limits & Uncertainty",
            summary = "Optional enrichment on reinforcement loops, why simple 'System 1 vs 2' slogans have limits, and cautious interpretation.",
            estimatedMinutes = 9,
            difficultyRank = 6,
            isOptional = true,
            sourceValidationStatus = "framework",
            prerequisiteLessonIds = listOf("pd_psych_6"),
            competencyIds = listOf("comp_psych_evidence_limits", "comp_psych_curiosity"),
            learningObjectives = listOf(
                "Explain how immediate cues and unpredictable rewards reinforce repeated checking.",
                "Avoid overstating dual-process metaphors as two literal separate brains."
            ),
            whyItMatters = "Treating useful psychological models as exact mechanical blueprints can create false certainty.",
            coreExplanation = "Conditioning and reinforcement help explain why immediate feedback or variable rewards keep attention pulling back to a cue. Meanwhile, 'fast vs slow thinking' is a helpful metaphor for automatic vs deliberate effort—not two literally separate switches inside the head. Useful models guide questions while staying open to exceptions and context.",
            concreteExamples = listOf(
                "Checking notifications repeatedly when updates arrive unpredictably feels pullier than checking on a fixed schedule."
            ),
            commonMisconceptions = listOf(
                "Human habits are rarely explained by one universal reward rule alone; stress, values, and constraints interact.",
                "Calling someone 'purely emotional' or 'purely rational' ignores how attention and feeling constantly inform judgment."
            ),
            researchTag = "ongoing_debate",
            researchNote = "Theoretical models are actively refined; Cairn presents them as bounded thinking tools, not settled absolutes.",
            appliedChallengePrompt = "Spot one daily checking loop and notice whether its cue or unpredictable payoff drives the pull.",
            recallQuestion = "Why should 'fast vs slow thinking' be treated as a helpful metaphor rather than a literal brain split?",
            recallAnswer = "Because automatic and deliberate processing interact continuously rather than acting as two isolated systems.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_psych_8_a",
                    kind = "argument_evaluation",
                    prompt = "Evaluate this reasoning about everyday checking habits.",
                    argumentPremises = listOf(
                        "Premise 1: Variable rewards can make checking behaviour more persistent.",
                        "Premise 2: Therefore, every distraction is strictly caused by dopamine addiction and willpower never matters."
                    ),
                    options = listOf(
                        "The premise notes a real tendency, but the conclusion overreaches into an absolute claim ignoring context and environment.",
                        "The conclusion follows logically without exception for all people."
                    ),
                    correctOptionIndex = 0,
                    rubricCriteria = listOf("Distinguishes bounded tendency from absolute claim", "Checks omitted factors"),
                    whyItMattersHint = "Pop-science leaps often turn a real pattern into an exaggerated total explanation.",
                    explanation = "A real reinforcement tendency does not erase environment design, goals, or deliberate adjustments.",
                    researchTag = "ongoing_debate"
                ),
                LearningExerciseSpec(
                    id = "ex_psych_8_b",
                    kind = "open_reflection",
                    prompt = "Which popular psychology slogan do you want to hold more lightly this week?",
                    contextHint = "Private local reflection—never scored or uploaded.",
                    explanation = "Holding models lightly keeps curiosity sharper than rigid labels.",
                    researchTag = "personal_exercise",
                    isNonGradedReflection = true
                )
            ),
            relatedLessonIds = listOf("pd_crit_5"),
            crossDomainNote = "Optional enrichment bridging into Critical Thinking (Domain E)."
        ),

        // ==================== DOMAIN B: SOCIAL DYNAMICS ====================
        LearningLessonSpec(
            id = "pd_social_1",
            domainId = "dom_social",
            pathwayId = "path_social",
            stageId = "st_social_1",
            moduleId = "mod_social_1",
            orderIndex = 1,
            title = "Needs & Incentives Behind Positions",
            summary = "Look past stated demands to understand what people are trying to protect or gain.",
            estimatedMinutes = 7,
            difficultyRank = 1,
            prerequisiteLessonIds = emptyList(),
            competencyIds = listOf("comp_social_incentives"),
            learningObjectives = listOf(
                "Separate a surface position from underlying needs or incentives.",
                "Identify how misaligned incentives create recurring friction."
            ),
            whyItMatters = "Arguing only over surface positions creates deadlocks; addressing needs opens practical options.",
            coreExplanation = "A position is what someone demands ('Do this by Friday'). An interest is why ('I'm measured on avoiding launch surprises'). Incentives—time, reputation, safety, belonging, fairness—quietly guide choices in families, teams, and communities.",
            concreteExamples = listOf(
                "Position: 'No remote work.' Possible interests: predictable collaboration, fairness across shifts, or feeling informed.",
                "Position: 'Stop reminding me.' Possible interest: autonomy and trust to manage commitments."
            ),
            commonMisconceptions = listOf(
                "Identifying someone's incentive does not mean they are selfish; safety, clarity, and fairness are healthy needs."
            ),
            researchTag = "practical_framework",
            researchNote = "Core principle of interest-based analysis and organizational dynamics.",
            appliedChallengePrompt = "In one mild disagreement today, quietly ask: 'What need or constraint matters most to each of us?'",
            recallQuestion = "What distinguishes a 'position' from an 'interest' in social friction?",
            recallAnswer = "A position is one specific demand; an interest is the underlying need or incentive behind it.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_social_1_a",
                    kind = "scenario_analysis",
                    prompt = "A teammate resists your new workflow document. What question uncovers underlying incentives?",
                    options = listOf(
                        "Why are you always resisting improvements?",
                        "What part of the current flow protects something important to you or your workload?",
                        "Can you just follow the new doc without asking?"
                    ),
                    correctOptionIndex = 1,
                    explanation = "Exploring hidden constraints surfaces practical risks before escalating conflict.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_social_1_b",
                    kind = "choice",
                    prompt = "When the same misunderstanding repeats between two reasonable people, what should you check first?",
                    options = listOf(
                        "Whether their incentives, roles, or success metrics conflict.",
                        "Who has the worse personality.",
                        "Who spoke louder last time."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Systemic incentive mismatches routinely produce conflict among well-meaning people.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = listOf("pd_comm_1"),
            crossDomainNote = "Pairs with Active Listening (Domain C) to test your guesses respectfully."
        ),
        LearningLessonSpec(
            id = "pd_social_2",
            domainId = "dom_social",
            pathwayId = "path_social",
            stageId = "st_social_1",
            moduleId = "mod_social_1",
            orderIndex = 2,
            title = "Social Identity & Belonging Cues",
            summary = "See how group belonging shapes norms, conformity pressure, and quick us-vs-them reactions.",
            estimatedMinutes = 7,
            difficultyRank = 2,
            prerequisiteLessonIds = listOf("pd_social_1"),
            competencyIds = listOf("comp_social_incentives"),
            learningObjectives = listOf(
                "Notice when belonging pressure substitutes for independent thinking.",
                "Recognize how small ingroup/outgroup labels distort fairness."
            ),
            whyItMatters = "Wanting to belong is deeply human—but unnoticed group pressure can override judgment or kindness.",
            coreExplanation = "Humans evolved as cooperative group thinkers, so disagreement with our circle can feel socially risky. That makes shared norms helpful for coordination yet vulnerable to 'everyone here thinks X, so questioning it feels disloyal.'",
            concreteExamples = listOf(
                "Staying silent in a group chat when a harsh rumor spreads to avoid sounding awkward.",
                "Dismissing a useful idea solely because it came from 'the other department.'"
            ),
            commonMisconceptions = listOf(
                "Independent thinking does not require rejecting community—it means balancing belonging with honest standards."
            ),
            researchTag = "scientific_theory",
            researchNote = "Grounded in social identity theory and conformity research themes; no single quantitative figure claimed.",
            appliedChallengePrompt = "Notice one situation where you almost agreed just to keep the room comfortable. Pause and check your real view.",
            recallQuestion = "Why can dissenting from a close group feel harder than debating a stranger?",
            recallAnswer = "Belonging carries social value, so disagreement can trigger fear of exclusion or tension.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_social_2_a",
                    kind = "choice",
                    prompt = "Which move keeps belonging intact while preserving honest judgment in a group?",
                    options = listOf(
                        "Stay silent even when a plan has a serious flaw.",
                        "Appreciate the shared goal, then raise one concrete concern with an alternative.",
                        "Mock the group publicly to prove independence."
                    ),
                    correctOptionIndex = 1,
                    explanation = "Pairing shared commitment with concrete critique reduces defensiveness.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_social_2_b",
                    kind = "open_reflection",
                    prompt = "Which group norms help you thrive, and which ones quietly pressure you against your values?",
                    contextHint = "Private local reflection—never graded.",
                    explanation = "Naming norms helps you choose participation consciously.",
                    researchTag = "personal_exercise",
                    isNonGradedReflection = true
                )
            ),
            relatedLessonIds = listOf("pd_crit_2"),
            crossDomainNote = "Connects to Framing & Fallacies (Domain E)."
        ),
        LearningLessonSpec(
            id = "pd_social_3",
            domainId = "dom_social",
            pathwayId = "path_social",
            stageId = "st_social_2",
            moduleId = "mod_social_2",
            orderIndex = 3,
            title = "Trust Through Small Reliability",
            summary = "Understand how consistency, transparency, and early updates build durable trust.",
            estimatedMinutes = 7,
            difficultyRank = 3,
            prerequisiteLessonIds = listOf("pd_social_2"),
            competencyIds = listOf("comp_social_trust"),
            learningObjectives = listOf(
                "Identify behaviours that build vs quietly erode trust.",
                "Communicate delays early rather than hiding risk."
            ),
            whyItMatters = "Trust rarely grows from dramatic promises; it grows from small expectations met repeatedly.",
            coreExplanation = "People estimate reliability from predictability: Do your words match follow-through? Do you warn early when a plan slips? Are you fair about credit and mistakes? Honesty about limits earns more trust than over-promising and disappearing.",
            concreteExamples = listOf(
                "Sending 'I won't finish by 2 PM; I can send a clean draft by 5 PM' beats promising 2 PM and going silent.",
                "Giving clear credit publicly and handling confusion calmly builds lasting goodwill."
            ),
            commonMisconceptions = listOf(
                "Saying 'yes' to everything to seem reliable actually breaks trust once overload causes missed deadlines."
            ),
            researchTag = "practical_framework",
            researchNote = "Practical interpersonal reliability model.",
            appliedChallengePrompt = "Make one small, clear promise today with a realistic timeframe—and keep it or update early.",
            recallQuestion = "Why does saying 'yes' to unrealistic commitments erode trust faster than a clear 'no'?",
            recallAnswer = "Unkept promises create surprise and cost others time, whereas honest limits let everyone plan reliably.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_social_3_a",
                    kind = "scenario_analysis",
                    prompt = "You realize at 11 AM you cannot complete a promised task by noon. What preserves the most trust?",
                    options = listOf(
                        "Stay quiet and hope they don't notice until tomorrow.",
                        "Update immediately with what is ready, the new realistic time, and any options.",
                        "Blame someone else for being distracting."
                    ),
                    correctOptionIndex = 1,
                    explanation = "Early transparent updates let others adjust and prove reliability even under friction.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_social_3_b",
                    kind = "choice",
                    prompt = "Which pattern steadily strengthens long-term trust?",
                    options = listOf(
                        "Impressive promises paired with unpredictable follow-through.",
                        "Modest commitments matched by consistent delivery and clear repair.",
                        "Avoiding commitments completely."
                    ),
                    correctOptionIndex = 1,
                    explanation = "Consistency beats spectacle in real relationships.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = listOf("pd_comm_3"),
            crossDomainNote = "Connects to Calm Boundaries (Domain C)."
        ),
        LearningLessonSpec(
            id = "pd_social_4",
            domainId = "dom_social",
            pathwayId = "path_social",
            stageId = "st_social_2",
            moduleId = "mod_social_2",
            orderIndex = 4,
            title = "Fair Negotiation & Conflict Repair",
            summary = "Hold your core needs firmly while searching for workable options both sides can accept.",
            estimatedMinutes = 8,
            difficultyRank = 4,
            prerequisiteLessonIds = listOf("pd_social_3"),
            competencyIds = listOf("comp_social_conflict"),
            learningObjectives = listOf(
                "Prepare a realistic walk-away threshold and flexible options before negotiating.",
                "Separate repairing tension from giving up legitimate boundaries."
            ),
            whyItMatters = "Avoiding every conflict breeds resentment; dominating every conflict destroys trust.",
            coreExplanation = "Constructive negotiation balances firmness on your real constraints with flexibility on how to meet them. Naming shared constraints first ('We both want this done cleanly without burning out the weekend') lowers defensiveness so creative trade-offs appear.",
            concreteExamples = listOf(
                "Scope trade-off: 'I can hit Friday if we drop section 3, or keep everything and deliver Tuesday.'",
                "Conflict repair: 'I want to clarify my tone earlier—my point still matters, and I want to hear yours too.'"
            ),
            commonMisconceptions = listOf(
                "Compromise does not mean always splitting everything 50/50; sometimes each side values different pieces unequally."
            ),
            researchTag = "practical_framework",
            researchNote = "Interest-based negotiation principles; adapted for everyday interpersonal situations.",
            appliedChallengePrompt = "Before your next negotiation or chore/time split, write down 1 must-have and 2 flexible trade-offs.",
            recallQuestion = "What is the value of offering two workable options instead of one rigid 'take it or leave it'?",
            recallAnswer = "Options keep the other person's autonomy respected while protecting your own constraints.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_social_4_a",
                    kind = "scenario_analysis",
                    prompt = "You are asked to deliver a full project in half the usual time. Which response demonstrates firm, collaborative negotiation?",
                    options = listOf(
                        "Say yes silently and risk delivering broken work.",
                        "Offer a trade-off: prioritize core deliverables for the early date, or keep full scope for the original date.",
                        "Refuse abruptly and cut off the conversation."
                    ),
                    correctOptionIndex = 1,
                    explanation = "Trade-offs make real constraints visible while inviting joint prioritization.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_social_4_b",
                    kind = "choice",
                    prompt = "What is the healthiest way to repair tension after a sharp exchange?",
                    options = listOf(
                        "Own your specific part plainly without self-abasement, then invite a calm reset.",
                        "Pretend nothing happened until resentment erupts later.",
                        "Demand the other person apologize first before listening."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Specific ownership protects self-respect and invites mutual accountability.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = listOf("pd_comm_4"),
            crossDomainNote = "Pairs directly with Constructive Disagreement (Domain C)."
        ),
        LearningLessonSpec(
            id = "pd_social_5",
            domainId = "dom_social",
            pathwayId = "path_social",
            stageId = "st_social_3",
            moduleId = "mod_social_3",
            orderIndex = 5,
            title = "Recognizing Manipulation & Pressure Tactics",
            summary = "Spot common coercive influence patterns so you can slow down and protect autonomy.",
            estimatedMinutes = 9,
            difficultyRank = 5,
            prerequisiteLessonIds = listOf("pd_social_4"),
            competencyIds = listOf("comp_social_autonomy"),
            learningObjectives = listOf(
                "Identify false urgency, guilt-tripping, moving goalposts, and reality distortion cues.",
                "Distinguish healthy persuasion from coercive manipulation."
            ),
            whyItMatters = "Awareness protects your consent, time, and wellbeing—strictly as self-defense, never to manipulate others.",
            coreExplanation = "Healthy persuasion shares clear facts, respects a 'no,' and gives time to decide. Coercive pressure tries to bypass free choice using artificial urgency ('Decide right now or lose everything'), guilt ('After all I did for you'), shifting expectations, isolation from trusted advice, or dismissing clear memories/facts.",
            concreteExamples = listOf(
                "False urgency: 'This offer vanishes the second you hang up—don't talk to anyone first.'",
                "Guilt hook: Turning a polite 'I'm unavailable tonight' into 'So you don't care about me at all?'"
            ),
            commonMisconceptions = listOf(
                "A single awkward or stressed remark isn't automatically manipulation; look for repeated patterns that undermine autonomy and consent."
            ),
            researchTag = "practical_framework",
            researchNote = "Ethical defensive communication framework focused on consent and autonomy; not a clinical diagnostic tool.",
            appliedChallengePrompt = "Whenever you feel pressured to agree instantly, practice one phrase: 'I need time to check my schedule and will reply tomorrow.'",
            recallQuestion = "What single test best distinguishes healthy persuasion from manipulation?",
            recallAnswer = "Whether the other person still respects your facts, time to think, and freedom to say no.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_social_5_a",
                    kind = "scenario_analysis",
                    prompt = "Someone says: 'If you really valued our friendship, you'd agree right now without checking your budget.' Which tactic pattern appears here?",
                    options = listOf(
                        "Transparent request respecting autonomy",
                        "Guilt leverage combined with artificial urgency",
                        "Active listening"
                    ),
                    correctOptionIndex = 1,
                    explanation = "Tying loyalty to immediate compliance bypasses free, informed consent.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_social_5_b",
                    kind = "choice",
                    prompt = "How should this knowledge about influence patterns be used?",
                    options = listOf(
                        "Strictly to recognize unhealthy pressure, verify facts, and uphold mutual consent.",
                        "To pressure people into faster agreement.",
                        "To label every disagreement as abuse immediately."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Defensive literacy protects fairness and guards against cynical over-labeling too.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = listOf("pd_comm_3"),
            crossDomainNote = "Connects to Calm Boundaries (Domain C) and Fallacy Spotting (Domain E)."
        ),
        LearningLessonSpec(
            id = "pd_social_6",
            domainId = "dom_social",
            pathwayId = "path_social",
            stageId = "st_social_3",
            moduleId = "mod_social_3",
            orderIndex = 6,
            title = "Protecting Consent, Facts & Support Lines",
            summary = "Respond calmly to pressure with pauses, neutral record-keeping, and trusted second opinions.",
            estimatedMinutes = 8,
            difficultyRank = 6,
            prerequisiteLessonIds = listOf("pd_social_5"),
            competencyIds = listOf("comp_social_autonomy", "comp_social_trust"),
            learningObjectives = listOf(
                "Use neutral time-buying statements under pressure.",
                "Verify commitments in writing and consult trusted outside perspectives."
            ),
            whyItMatters = "Spotting manipulation is only half the skill; calm, repeatable habits keep you grounded without escalating.",
            coreExplanation = "When pressure rises, debates over motive usually drain energy. Grounded protection relies on simple mechanics: slow the clock ('Let me think and reply tomorrow'), summarize agreements plainly in writing, decline to argue endlessly about whether your 'no' is justified, and talk through confusing situations with a trusted, independent friend or mentor.",
            concreteExamples = listOf(
                "Time buffer: 'I don't make financial or schedule commitments on the spot—I'll send a clear answer Friday.'",
                "Fact anchor: 'Here is what we agreed in writing last week; let's revisit honestly if needs changed.'"
            ),
            commonMisconceptions = listOf(
                "You do not need to win an argument about someone's intent to protect your own boundary."
            ),
            researchTag = "practical_framework",
            researchNote = "Defensive autonomy practices; for unsafe or coercive living/work situations, consult trusted local support services.",
            appliedChallengePrompt = "Write down 2 short, calm 'pause phrases' you can keep ready whenever you feel rushed into a yes.",
            recallQuestion = "Why is putting key agreements briefly in writing so helpful when expectations keep shifting?",
            recallAnswer = "It provides a calm, neutral reference point that prevents confusion and moving goalposts.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_social_6_a",
                    kind = "rewrite_prompt",
                    prompt = "Draft a brief, calm response that pauses a rushed request without attacking the other person.",
                    contextHint = "Include a pause/time signal (e.g., 'time', 'tomorrow', 'check', 'get back').",
                    requiredSignals = listOf("time", "tomorrow", "check", "think", "get back", "later", "schedule"),
                    explanation = "A neutral pause protects autonomy without adding fuel to conflict.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_social_6_b",
                    kind = "choice",
                    prompt = "When someone keeps isolating a big decision from everyone else's input, what is the wisest safeguard?",
                    options = listOf(
                        "Seek a grounded second opinion from a trusted, independent person before deciding.",
                        "Hide the decision to avoid awkwardness.",
                        "Decide faster to end the discomfort."
                    ),
                    correctOptionIndex = 0,
                    explanation = "External reality-checking counteracts tunnel vision and pressure.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = listOf("pd_emo_6"),
            crossDomainNote = "Connects to Seeking Support (Domain F)."
        ),
        LearningLessonSpec(
            id = "pd_social_7",
            domainId = "dom_social",
            pathwayId = "path_social",
            stageId = "st_social_3",
            moduleId = "mod_social_3",
            orderIndex = 7,
            title = "Gaslighting Patterns, Intimidation & Isolation",
            summary = "Careful defensive definitions: recognizing repeated reality-distortion patterns without rushing to label isolated mistakes.",
            estimatedMinutes = 8,
            difficultyRank = 6,
            sourceValidationStatus = "framework",
            prerequisiteLessonIds = listOf("pd_social_6"),
            competencyIds = listOf("comp_social_autonomy"),
            learningObjectives = listOf(
                "Distinguish an isolated misremembering or clumsy disagreement from a repeated gaslighting pattern.",
                "Identify safe grounding steps when intimidation or isolation pressure appears."
            ),
            whyItMatters = "Using serious terms accurately protects clarity: neither dismissing persistent harm nor mislabeling ordinary errors.",
            coreExplanation = "Gaslighting refers to a repeated pattern of denying verifiable facts, rewriting history, or undermining someone's trust in their own memory and judgment—especially when paired with intimidation, shifting blame, or pressure to pull away from outside support. An isolated forgetful remark or honest disagreement about how an event felt is NOT proof of malicious gaslighting.",
            concreteExamples = listOf(
                "Isolated error: 'Wait, I really thought we said Tuesday—let me check our message thread.' (Verifiable and open to correction.)",
                "Pattern concern: Repeatedly denying written agreements, ridiculing you for double-checking, and discouraging talking with trusted friends."
            ),
            commonMisconceptions = listOf(
                "One awkward conversation rarely proves deliberate manipulation—look for repeated patterns, accountability, and willingness to verify facts.",
                "If a situation involves ongoing intimidation or safety concerns, reach out to trusted people or qualified local support services."
            ),
            researchTag = "practical_framework",
            researchNote = "Strictly defensive & educational framing. Not a clinical or legal assessment; prioritize safety and external verification.",
            appliedChallengePrompt = "When you feel repeatedly confused about an agreement, switch to calm written confirmation and check with a trusted neutral perspective.",
            recallQuestion = "What separates an honest memory disagreement from a gaslighting pattern?",
            recallAnswer = "Gaslighting involves a repeated pattern that undermines trust in verifiable reality and resists checking facts, whereas honest errors welcome verification.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_social_7_a",
                    kind = "scenario_analysis",
                    prompt = "A teammate says, 'I thought I sent that file yesterday,' checks their outbox, sees they didn't, and apologizes. What is the fairest read?",
                    options = listOf(
                        "An ordinary memory error corrected by checking facts—not evidence of a manipulative pattern.",
                        "Conclusive proof of calculated gaslighting."
                    ),
                    correctOptionIndex = 0,
                    rubricCriteria = listOf("Avoids premature malicious labeling", "Looks for openness to verifiable evidence"),
                    whyItMattersHint = "Overusing manipulation labels hurts trust and masks genuine repeated harm.",
                    explanation = "Willingness to verify facts and update honestly distinguishes mistakes from deceptive patterns.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_social_7_b",
                    kind = "choice",
                    prompt = "If someone repeatedly denies written messages and pressures you not to speak with outside friends, what protects autonomy safely?",
                    options = listOf(
                        "Keep calm factual records, stay connected with trusted outside perspectives, and seek support if you feel unsafe.",
                        "Stop keeping notes and isolate yourself further to avoid disagreement."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Outside grounding and calm documentation protect clarity without escalating conflict.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = listOf("pd_emo_6"),
            crossDomainNote = "Connects directly to Seeking Support (Domain F)."
        ),
        LearningLessonSpec(
            id = "pd_social_8",
            domainId = "dom_social",
            pathwayId = "path_social",
            stageId = "st_social_3",
            moduleId = "mod_social_3",
            orderIndex = 8,
            title = "Conflicts of Interest, Authority & Framing",
            summary = "Optional enrichment on spotting hidden incentives, unverified authority appeals, and asymmetric framing.",
            estimatedMinutes = 8,
            difficultyRank = 6,
            isOptional = true,
            sourceValidationStatus = "framework",
            prerequisiteLessonIds = listOf("pd_social_5"),
            competencyIds = listOf("comp_social_incentives", "comp_social_autonomy"),
            learningObjectives = listOf(
                "Ask what incentive a recommender faces before accepting urgent advice.",
                "Separate genuine domain expertise from borrowed authority or loaded framing."
            ),
            whyItMatters = "Recognizing structural incentives helps you stay calm and independent without assuming everyone acts in bad faith.",
            coreExplanation = "A conflict of interest simply means the person giving advice benefits differently depending on what you choose—for example, earning a commission or saving their own time. Knowing an incentive does not prove someone is lying; it simply tells you to verify the facts independently and compare neutral options before committing.",
            concreteExamples = listOf(
                "Asking: 'What happens if I wait 48 hours or compare one independent alternative?'"
            ),
            commonMisconceptions = listOf(
                "Confidence, formal titles, or urgency cues are not substitutes for transparent evidence and aligned incentives."
            ),
            researchTag = "practical_framework",
            researchNote = "Defensive decision-hygiene framing; encourages fair verification without cynicism.",
            appliedChallengePrompt = "Before making one non-trivial commitment this week, write down one visible incentive for the proposer and one independent check.",
            recallQuestion = "Does a conflict of interest automatically prove someone is dishonest?",
            recallAnswer = "No—it signals a reason to verify facts independently and compare neutral alternatives, not to assume malice.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_social_8_a",
                    kind = "argument_evaluation",
                    prompt = "Evaluate this persuasion pitch.",
                    argumentPremises = listOf(
                        "Premise 1: A well-dressed speaker on stage recommends buying their exclusive program tonight.",
                        "Premise 2: Therefore, the program must be objectively effective and worth signing up for immediately."
                    ),
                    options = listOf(
                        "Appearance and urgency do not establish effectiveness; check independent evidence and incentives after pausing.",
                        "Stage presence removes any need to compare alternatives."
                    ),
                    correctOptionIndex = 0,
                    rubricCriteria = listOf("Spots incentive/authority gap", "Recommends independent verification"),
                    explanation = "Ethical judgment checks outcomes and incentives separately from polish or pressure.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_social_8_b",
                    kind = "open_reflection",
                    prompt = "Where is one low-stakes place you can ask a polite clarifying question about trade-offs?",
                    contextHint = "Private local reflection—never scored or uploaded.",
                    explanation = "Curious clarifying questions protect autonomy respectfully.",
                    researchTag = "personal_exercise",
                    isNonGradedReflection = true
                )
            ),
            relatedLessonIds = listOf("pd_crit_7"),
            crossDomainNote = "Optional enrichment linking to Argument Structure (Domain E)."
        ),

        // ==================== DOMAIN C: COMMUNICATION (cross-links Phase 4 English!) ====================
        LearningLessonSpec(
            id = "pd_comm_1",
            domainId = "dom_comm",
            pathwayId = "path_comm",
            stageId = "st_comm_1",
            moduleId = "mod_comm_1",
            orderIndex = 1,
            title = "Active Listening Before Advice",
            summary = "Reflect meaning and ask one open question before rushing to fix or debate.",
            estimatedMinutes = 7,
            difficultyRank = 1,
            prerequisiteLessonIds = emptyList(),
            competencyIds = listOf("comp_comm_listening"),
            learningObjectives = listOf(
                "Paraphrase the speaker's core concern accurately.",
                "Ask whether someone wants listening or problem-solving."
            ),
            whyItMatters = "General communication competence starts with making the other person feel heard—regardless of language.",
            coreExplanation = "Most people jump straight into advice, stories about themselves, or reassurance. A short pause plus a paraphrase ('Sounds like the tight deadline caught you off guard—am I getting that right?') reduces friction and invites clarity before you offer ideas.",
            concreteExamples = listOf(
                "Instead of 'You should just quit,' try 'That sounds exhausting. Do you want ideas right now, or just to vent?'"
            ),
            commonMisconceptions = listOf(
                "Paraphrasing doesn't mean repeating words like a robot; summarize the main point naturally in your own words."
            ),
            researchTag = "practical_framework",
            researchNote = "Classic interpersonal communication technique. Practise English phrasing separately inside Phase 4 English Studio if desired.",
            appliedChallengePrompt = "In one conversation today, reflect the person's main point before sharing your own opinion.",
            recallQuestion = "What quick question prevents giving unwanted advice?",
            recallAnswer = "'Do you want me to just listen right now, or brainstorm options together?'",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_comm_1_a",
                    kind = "scenario_analysis",
                    prompt = "A friend says: 'I studied all week and still bombed the quiz.' What reflects active listening best?",
                    options = listOf(
                        "You probably studied the wrong way—here's my schedule.",
                        "That feels really discouraging after putting in all that work. What tripped you up most?",
                        "Don't worry, quizzes don't matter anyway."
                    ),
                    correctOptionIndex = 1,
                    explanation = "Validating the frustration before exploring next steps keeps the conversation open.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_comm_1_b",
                    kind = "choice",
                    prompt = "How is general communication skill related to English language fluency?",
                    options = listOf(
                        "They are completely identical.",
                        "They are distinct: listening, structure, and respect work in any language; English fluency adds phrasing ease."
                    ),
                    correctOptionIndex = 1,
                    explanation = "Keeping them distinct ensures Cairn measures both honestly.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = listOf("pd_emo_1"),
            crossDomainNote = "Want English speaking reps? Open the linked Phase 4 scenario ('Small Talk') without duplicating progress.",
            englishStudioScenarioId = "sc_everyday_small_talk"
        ),
        LearningLessonSpec(
            id = "pd_comm_2",
            domainId = "dom_comm",
            pathwayId = "path_comm",
            stageId = "st_comm_1",
            moduleId = "mod_comm_1",
            orderIndex = 2,
            title = "Clear Requests Without Hinting",
            summary = "Turn vague frustrations into concrete, actionable asks people can honestly accept or decline.",
            estimatedMinutes = 6,
            difficultyRank = 2,
            prerequisiteLessonIds = listOf("pd_comm_1"),
            competencyIds = listOf("comp_comm_boundaries"),
            learningObjectives = listOf(
                "Replace indirect hints with specific, kind requests.",
                "Specify who, what, and when clearly."
            ),
            whyItMatters = "Hints force others to guess and leave you disappointed when they guess wrong.",
            coreExplanation = "A clear request has three simple pieces: brief context, one concrete action, and a timeframe—paired with space for the other person to say yes, no, or counter-propose.",
            concreteExamples = listOf(
                "Hint: 'It's always so loud here.' Clear ask: 'I have a call from 2 to 3 PM—could you wear headphones until then?'"
            ),
            commonMisconceptions = listOf(
                "Being direct is not rude when your tone stays calm and you respect the other person's answer."
            ),
            researchTag = "practical_framework",
            researchNote = "Assertive communication framework.",
            appliedChallengePrompt = "Turn one silent frustration today into one clear, polite request.",
            recallQuestion = "What three elements make an everyday request easy to answer?",
            recallAnswer = "Brief context, one specific action, and a clear timeframe.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_comm_2_a",
                    kind = "rewrite_prompt",
                    prompt = "Turn 'Nobody ever helps clean up around here' into one specific request.",
                    contextHint = "Include an action verb and timeframe (e.g., 'could you', 'please', 'tonight', 'before').",
                    requiredSignals = listOf("could you", "would you", "can you", "please", "tonight", "today", "before", "after"),
                    explanation = "Specific asks with a timeframe invite cooperation instead of defensiveness.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_comm_2_b",
                    kind = "choice",
                    prompt = "What separates a genuine request from a hidden demand?",
                    options = listOf(
                        "Using formal vocabulary.",
                        "Being willing to hear a respectful 'no' or negotiate an alternative."
                    ),
                    correctOptionIndex = 1,
                    explanation = "Respecting autonomy makes requests trustworthy.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = emptyList(),
            crossDomainNote = "Practise making requests aloud in English Studio ('Make Clear Requests').",
            englishStudioScenarioId = "sc_make_clear_requests"
        ),
        LearningLessonSpec(
            id = "pd_comm_3",
            domainId = "dom_comm",
            pathwayId = "path_comm",
            stageId = "st_comm_2",
            moduleId = "mod_comm_2",
            orderIndex = 3,
            title = "Saying No & Holding Boundaries",
            summary = "Deliver kind, brief boundaries without rambling excuses that invite negotiation.",
            estimatedMinutes = 7,
            difficultyRank = 3,
            prerequisiteLessonIds = listOf("pd_comm_2"),
            competencyIds = listOf("comp_comm_boundaries"),
            learningObjectives = listOf(
                "State a clear 'no' in 1–2 calm sentences.",
                "Stop over-explaining excuses when a simple decline is enough."
            ),
            whyItMatters = "Long excuses invite pushback; warm brevity keeps both self-respect and goodwill intact.",
            coreExplanation = "A boundary describes what *you* will do or accept—not a demand controlling someone else. Use: Warm acknowledgment + Clear limit + Optional alternative (only if you genuinely mean it).",
            concreteExamples = listOf(
                "'Thanks for thinking of me. I can't take this on this week, so I'm going to pass.'",
                "'I want to talk this through, and I'll step away for 10 minutes if shouting starts.'"
            ),
            commonMisconceptions = listOf(
                "People might feel mildly disappointed when you say no—disappointment does not mean you did something wrong."
            ),
            researchTag = "practical_framework",
            researchNote = "Practical boundary-setting structure.",
            appliedChallengePrompt = "Decline one low-priority ask or interruption cleanly in two sentences without fabricating an excuse.",
            recallQuestion = "Why do long excuses often weaken a boundary?",
            recallAnswer = "Every extra excuse hands the other person a problem to 'solve' so your no turns into a yes.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_comm_3_a",
                    kind = "scenario_analysis",
                    prompt = "You're already overbooked and a peer asks for an optional favor tonight. Which reply is clearest?",
                    options = listOf(
                        "Well maybe, I guess I have laundry and I'm tired and my phone is low...",
                        "I appreciate you asking, but I can't help tonight. Good luck with it!",
                        "Sure, no problem! (and resent it all evening)"
                    ),
                    correctOptionIndex = 1,
                    explanation = "Warm clarity respects both your capacity and their planning.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_comm_3_b",
                    kind = "choice",
                    prompt = "A healthy personal boundary primarily defines:",
                    options = listOf(
                        "What you will do or allow to protect your wellbeing.",
                        "How someone else must feel at all times."
                    ),
                    correctOptionIndex = 0,
                    explanation = "You control your own actions and participation, not another person's emotions.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = listOf("pd_social_6"),
            crossDomainNote = "Practise expressing preferences calmly in Phase 4 English Studio.",
            englishStudioScenarioId = "sc_express_preferences"
        ),
        LearningLessonSpec(
            id = "pd_comm_4",
            domainId = "dom_comm",
            pathwayId = "path_comm",
            stageId = "st_comm_2",
            moduleId = "mod_comm_2",
            orderIndex = 4,
            title = "Constructive Disagreement",
            summary = "Disagree firmly with an idea while keeping respect for the person intact.",
            estimatedMinutes = 8,
            difficultyRank = 4,
            prerequisiteLessonIds = listOf("pd_comm_3"),
            competencyIds = listOf("comp_comm_disagreement"),
            learningObjectives = listOf(
                "Name a fair point in the other person's view before diverging.",
                "Focus debate on evidence, goals, and options—not personal labels."
            ),
            whyItMatters = "Avoiding disagreement produces fragile group choices; attacking people turns disagreement into warfare.",
            coreExplanation = "A steady sequence keeps disagreement productive: (1) Shared goal, (2) What you genuinely see as valid in their view, (3) Your concern/evidence, (4) A question or option to test together.",
            concreteExamples = listOf(
                "'We both want this rollout smooth. Starting fast saves time, and my concern is support overload—could we pilot with 10 people first?'"
            ),
            commonMisconceptions = listOf(
                "Acknowledging a valid aspect of another view does not weaken your position; it raises your credibility."
            ),
            researchTag = "practical_framework",
            researchNote = "Structured dialogue framework.",
            appliedChallengePrompt = "Use 'I see why X matters; my concern is Y—what if we test Z?' in one real discussion.",
            recallQuestion = "What lowers defensiveness right before you share a disagreeing view?",
            recallAnswer = "Naming the shared goal and accurately acknowledging a valid part of their perspective.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_comm_4_a",
                    kind = "scenario_analysis",
                    prompt = "You disagree with a proposed group deadline. Which opener keeps dialogue constructive?",
                    options = listOf(
                        "That deadline makes zero sense—obviously nobody thought this through.",
                        "I see why launching early helps momentum. My concern is quality risk—could we review what's realistic by Wednesday?",
                        "Whatever you say, I'll stay quiet."
                    ),
                    correctOptionIndex = 1,
                    explanation = "Acknowledging intent while stating a specific concern invites joint problem-solving.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_comm_4_b",
                    kind = "choice",
                    prompt = "What is the main danger of turning a disagreement about a plan into a claim about someone's character?",
                    options = listOf(
                        "It shifts focus from solving the problem to defending ego.",
                        "It resolves the issue faster."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Personal attacks trigger threat responses and hide real facts.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = listOf("pd_crit_2"),
            crossDomainNote = "Practise diplomatic disagreement in Phase 4 English Studio ('Disagree Respectfully').",
            englishStudioScenarioId = "sc_disagree_respectfully"
        ),
        LearningLessonSpec(
            id = "pd_comm_5",
            domainId = "dom_comm",
            pathwayId = "path_comm",
            stageId = "st_comm_3",
            moduleId = "mod_comm_3",
            orderIndex = 5,
            title = "Explaining Complex Ideas Simply",
            summary = "Lead with the headline, anchor to something familiar, and drop jargon the listener doesn't need.",
            estimatedMinutes = 8,
            difficultyRank = 5,
            prerequisiteLessonIds = listOf("pd_comm_4"),
            competencyIds = listOf("comp_comm_clarity"),
            learningObjectives = listOf(
                "Structure an explanation as Headline -> Analogy/Example -> Key Detail.",
                "Tailor technical depth to the listener's goal."
            ),
            whyItMatters = "People remember clarity, not vocabulary density.",
            coreExplanation = "Once you know a topic well, it feels obvious—a trap often called forgetting what it felt like not to know. Start with why the listener cares, give the 1-sentence bottom line, illustrate with one concrete example, and only then layer details they ask for.",
            concreteExamples = listOf(
                "Headline: 'This setting backs up your data automatically.' Example: 'Think of it like saving a spare key with a trusted friend.' Detail: 'Only encrypted copies leave your phone.'"
            ),
            commonMisconceptions = listOf(
                "Simplifying accurately does not mean dumbing down; it means removing noise so the core structure shines."
            ),
            researchTag = "practical_framework",
            researchNote = "Practical explanatory structure aligned with the Feynman recall style used across Cairn.",
            appliedChallengePrompt = "Explain one idea you know well to a friend—or aloud to yourself—in 30 seconds without jargon.",
            recallQuestion = "What order helps listeners absorb a complex explanation fastest?",
            recallAnswer = "Bottom-line headline -> concrete example/analogy -> extra details as needed.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_comm_5_a",
                    kind = "choice",
                    prompt = "You have 45 seconds to update a busy teammate on a technical change. What should come FIRST?",
                    options = listOf(
                        "The full chronological story of how you found the issue.",
                        "The 1-sentence outcome/decision and why it matters to them.",
                        "Every acronym involved in the module."
                    ),
                    correctOptionIndex = 1,
                    explanation = "Leading with the headline lets listeners anchor subsequent details.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_comm_5_b",
                    kind = "choice",
                    prompt = "A good test of whether an explanation worked is:",
                    options = listOf(
                        "Whether the listener can paraphrase the key takeaway or next step accurately.",
                        "Whether you spoke without pausing."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Shared understanding—not speaking speed—measures clarity.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = emptyList(),
            crossDomainNote = "Practise explaining ideas aloud in Phase 4 English Studio ('Explain Complex Idea').",
            englishStudioScenarioId = "sc_explain_complex_idea"
        ),
        LearningLessonSpec(
            id = "pd_comm_6",
            domainId = "dom_comm",
            pathwayId = "path_comm",
            stageId = "st_comm_3",
            moduleId = "mod_comm_3",
            orderIndex = 6,
            title = "Everyday Storytelling That Connects",
            summary = "Use Context -> Tension -> Shift -> Takeaway to share experiences without rambling.",
            estimatedMinutes = 8,
            difficultyRank = 6,
            prerequisiteLessonIds = listOf("pd_comm_5"),
            competencyIds = listOf("comp_comm_clarity"),
            learningObjectives = listOf(
                "Shape an everyday update or reflection with a clear turning point.",
                "Edit unnecessary detours while keeping warmth and honesty."
            ),
            whyItMatters = "A clear 45-second story makes ideas stick far better than abstract bullet points.",
            coreExplanation = "Good everyday stories don't need drama—just contrast: (1) Quick context, (2) A small obstacle or surprise, (3) What changed or what you tried, (4) What you noticed or took away.",
            concreteExamples = listOf(
                "'I used to avoid asking questions in meetings. Last Tuesday I tried writing one question before joining. I asked it calmly, two others built on it, and I felt much less stuck.'"
            ),
            commonMisconceptions = listOf(
                "Good stories stay honest and modest; exaggerating breaks trust immediately."
            ),
            researchTag = "practical_framework",
            researchNote = "Narrative structure pattern for interpersonal communication.",
            appliedChallengePrompt = "Share one 30-second 'Context -> Moment -> Takeaway' story in conversation or in your Journal today.",
            recallQuestion = "What four beats keep an everyday story concise and engaging?",
            recallAnswer = "Context -> tension/surprise -> action/shift -> honest takeaway.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_comm_6_a",
                    kind = "choice",
                    prompt = "What element turns a flat list of events ('I went there, then ate, then left') into a relatable story?",
                    options = listOf(
                        "A small tension, surprise, or choice that led to a takeaway.",
                        "Adding twice as many timestamps.",
                        "Using complicated adjectives."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Contrast and reflection give listeners a reason to care.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_comm_6_b",
                    kind = "open_reflection",
                    prompt = "Outline one small real-life shift from this month using Context -> Shift -> Takeaway.",
                    contextHint = "Private local note—never graded.",
                    explanation = "Reflecting on small shifts strengthens both communication and memory.",
                    researchTag = "personal_exercise",
                    isNonGradedReflection = true
                )
            ),
            relatedLessonIds = listOf("pd_emo_5"),
            crossDomainNote = "Practise joining discussions in Phase 4 English Studio ('Join Discussion').",
            englishStudioScenarioId = "sc_join_discussion"
        ),
        LearningLessonSpec(
            id = "pd_comm_7",
            domainId = "dom_comm",
            pathwayId = "path_comm",
            stageId = "st_comm_2",
            moduleId = "mod_comm_2",
            orderIndex = 7,
            title = "Nonverbal Cues — With Honest Caveats",
            summary = "Use tone, pacing, and posture to communicate warmth and clarity while refusing to treat body language as mind-reading.",
            estimatedMinutes = 7,
            difficultyRank = 6,
            sourceValidationStatus = "validated_concept",
            prerequisiteLessonIds = listOf("pd_comm_4"),
            competencyIds = listOf("comp_comm_listening"),
            learningObjectives = listOf(
                "Notice observable cues (pace, volume, posture) as tentative context rather than secret proof.",
                "Ask direct respectful questions instead of claiming to decode hidden thoughts."
            ),
            whyItMatters = "Overconfident 'body-language reading' myths cause unnecessary misunderstandings across cultures, fatigue levels, and neurotypes.",
            coreExplanation = "Nonverbal cues—like crossed arms, looking away, or speaking quickly—are heavily shaped by temperature, comfort, habit, culture, fatigue, and individual differences. They NEVER reliably reveal hidden lies or secret intentions on their own. Treat shifts in tone or pacing purely as gentle prompts to check in politely ('Should we pause here or clarify?'), never as a verdict.",
            concreteExamples = listOf(
                "Instead of 'You looked away, so you must be lying,' try: 'I want to be sure we're aligned—what feels most uncertain about this plan?'"
            ),
            commonMisconceptions = listOf(
                "There is no universal single gesture (like fidgeting or avoiding eye contact) that reliably proves deception."
            ),
            researchTag = "established_finding",
            researchNote = "Honest caveat: isolated nonverbal cues have low reliability for detecting hidden intent or deception; context and verbal verification matter far more.",
            appliedChallengePrompt = "Next time someone's expression seems hard to read, ask one open clarifying question instead of guessing.",
            recallQuestion = "Why shouldn't you treat crossed arms or avoiding eye contact as proof of hidden thoughts or dishonesty?",
            recallAnswer = "Because nonverbal habits vary widely by comfort, culture, fatigue, and individual style—they are ambiguous cues, not mind-reading tools.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_comm_7_a",
                    kind = "evidence_check",
                    prompt = "During a meeting, a colleague sits with crossed arms and rarely looks directly at the screen. Which response is most accurate and respectful?",
                    options = listOf(
                        "Avoid guessing their inner motive; check verbally later whether they have questions or constraints.",
                        "Conclude privately that they are definitely hiding opposition or being deceptive."
                    ),
                    correctOptionIndex = 0,
                    rubricCriteria = listOf("Rejects mind-reading certainty", "Uses polite verbal check-in"),
                    whyItMattersHint = "Cold rooms, fatigue, or focused listening often look identical to defensiveness.",
                    explanation = "Verbal verification respects individual differences and avoids false accusations.",
                    researchTag = "established_finding"
                ),
                LearningExerciseSpec(
                    id = "ex_comm_7_b",
                    kind = "rewrite_prompt",
                    prompt = "Rewrite this guess as a polite clarifying question: 'You sighed, so you hate my idea.'",
                    requiredSignals = listOf("?", "how", "thoughts", "check", "sense", "okay", "feel", "pause"),
                    rubricCriteria = listOf("Drops mind-reading accusation", "Asks an open verifying question"),
                    explanation = "Checking openly invites real feedback without putting the other person on trial.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = listOf("pd_psych_1"),
            crossDomainNote = "Connects to Observation vs Interpretation (Domain A).",
            englishStudioScenarioId = "sc_handle_misunderstanding"
        ),
        LearningLessonSpec(
            id = "pd_comm_8",
            domainId = "dom_comm",
            pathwayId = "path_comm",
            stageId = "st_comm_3",
            moduleId = "mod_comm_3",
            orderIndex = 8,
            title = "Adapting to Audiences & Public Speaking",
            summary = "Optional enrichment on tailoring depth, pacing, and examples for busy, skeptical, or beginner listeners.",
            estimatedMinutes = 8,
            difficultyRank = 6,
            isOptional = true,
            sourceValidationStatus = "framework",
            prerequisiteLessonIds = listOf("pd_comm_6"),
            competencyIds = listOf("comp_comm_clarity"),
            learningObjectives = listOf(
                "Identify what the audience cares about and already knows before structuring a short talk.",
                "Use one concrete example and a crisp closing takeaway."
            ),
            whyItMatters = "Clear speaking is rarely about fancy vocabulary; it is about matching structure to the listener's attention.",
            coreExplanation = "Before presenting an idea, answer three brief questions: Who is listening? What problem do they care about? What single takeaway matters most after we finish? Lead with the core point, trim jargon, anchor with one realistic example, and invite a specific question.",
            concreteExamples = listOf(
                "Leading a 2-minute update with 'The headline is X; here is the 1 trade-off to decide today.'"
            ),
            commonMisconceptions = listOf(
                "Sharing every background detail rarely builds credibility—it often hides the main decision."
            ),
            researchTag = "practical_framework",
            researchNote = "Applies in any language; pair with Phase 4 English Studio only when you specifically want spoken English reps.",
            appliedChallengePrompt = "Rewrite one short message for a busy reader by putting the main takeaway in sentence 1.",
            recallQuestion = "What three questions should you ask before adapting an explanation to a new audience?",
            recallAnswer = "Who is listening, what do they care about / already know, and what single takeaway matters most?",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_comm_8_a",
                    kind = "choice",
                    prompt = "When presenting a technical idea to a non-specialist audience, what usually helps it land first?",
                    options = listOf(
                        "Open with the plain-language purpose and one familiar example before adding extra detail.",
                        "Read out every internal term first so nobody can question rigor."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Shared context makes later precision easier to follow and remember.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_comm_8_b",
                    kind = "open_reflection",
                    prompt = "Which everyday audience (peer, family, leader, beginner) feels trickiest to adapt for?",
                    contextHint = "Private local reflection—never scored or uploaded.",
                    explanation = "Noticing the audience clarifies what to simplify and what to keep.",
                    researchTag = "personal_exercise",
                    isNonGradedReflection = true
                )
            ),
            relatedLessonIds = listOf("pd_comm_5"),
            crossDomainNote = "Optional speaking practice available in Phase 4 English Studio ('Presentation Q&A').",
            englishStudioScenarioId = "sc_presentation_qa"
        ),

        // ==================== DOMAIN D: HABITS & SELF-MANAGEMENT ====================
        LearningLessonSpec(
            id = "pd_habits_1",
            domainId = "dom_habits",
            pathwayId = "path_habits",
            stageId = "st_habits_1",
            moduleId = "mod_habits_1",
            orderIndex = 1,
            title = "Habit Loops: Cue -> Action -> Reward",
            summary = "Map what sparks a routine, the smallest action it runs, and what keeps it repeating.",
            estimatedMinutes = 6,
            difficultyRank = 1,
            prerequisiteLessonIds = emptyList(),
            competencyIds = listOf("comp_habits_loops"),
            learningObjectives = listOf(
                "Identify the cue and reward behind one helpful or unhelpful loop.",
                "Pair a desired habit with a reliable existing anchor."
            ),
            whyItMatters = "Changing a habit blindly fails; modifying the cue or making the action smaller actually sticks.",
            coreExplanation = "Repeated behaviours tend to form loops: an internal or external cue triggers an action that delivers relief, connection, or satisfaction. To build a new habit, attach it to a rock-solid anchor ('After pouring morning tea, I read 1 page'). To soften an unhelpful loop, add friction to the cue and keep the healthy need met.",
            concreteExamples = listOf(
                "Anchor: 'After brushing teeth at night' -> Action: 'Put phone charger outside the arm's reach zone.'"
            ),
            commonMisconceptions = listOf(
                "A habit does not require dramatic euphoria—mild ease, relief, or completion is often enough reward."
            ),
            researchTag = "established_finding",
            researchNote = "Broadly supported cue-response learning model; individual timeline to automaticity varies substantially.",
            appliedChallengePrompt = "Write one clear 'After [existing cue], I will [2-minute action]' line for tomorrow.",
            recallQuestion = "Why does attaching a new habit to an existing anchor work better than 'whenever I have time'?",
            recallAnswer = "Vague intentions force repeated decision-making, whereas anchors trigger action automatically.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_habits_1_a",
                    kind = "choice",
                    prompt = "Which plan uses an effective implementation cue?",
                    options = listOf(
                        "I'll try to stretch more sometime this week.",
                        "After closing my laptop for lunch, I will do 60 seconds of shoulder rolls.",
                        "I'll stretch whenever I feel motivated."
                    ),
                    correctOptionIndex = 1,
                    explanation = "A concrete anchor removes ambiguity about when to start.",
                    researchTag = "established_finding"
                ),
                LearningExerciseSpec(
                    id = "ex_habits_1_b",
                    kind = "choice",
                    prompt = "What is usually easier when reshaping a sticky habit loop?",
                    options = listOf(
                        "Adjusting the cue and friction while keeping the core need addressed.",
                        "Relying purely on willpower at midnight."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Willpower dips with fatigue; cues and friction stay steady.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = listOf("pd_psych_1"),
            crossDomainNote = "Connects to noticing situational triggers in Psychology (Domain A)."
        ),
        LearningLessonSpec(
            id = "pd_habits_2",
            domainId = "dom_habits",
            pathwayId = "path_habits",
            stageId = "st_habits_1",
            moduleId = "mod_habits_1",
            orderIndex = 2,
            title = "Environment Design & Friction",
            summary = "Make helpful choices one step easier and distracting ones slightly harder.",
            estimatedMinutes = 6,
            difficultyRank = 2,
            prerequisiteLessonIds = listOf("pd_habits_1"),
            competencyIds = listOf("comp_habits_loops"),
            learningObjectives = listOf(
                "Spot one physical or digital friction point blocking a helpful routine.",
                "Add small friction to an unwanted distraction."
            ),
            whyItMatters = "Small environmental nudges outperform heroic self-control over months.",
            coreExplanation = "Human effort flows downhill toward whatever is easiest right now. Moving a book onto your pillow lowers starting friction; placing a distracting app in a folder or logging out raises impulse friction by a few crucial seconds.",
            concreteExamples = listOf(
                "Keeping a water bottle filled on your desk lowers friction to hydrating.",
                "Leaving shoes by the door makes a short walk far likelier than digging them out of a closet."
            ),
            commonMisconceptions = listOf(
                "Environment design does not remove free choice—it aligns your defaults with what you already want."
            ),
            researchTag = "practical_framework",
            researchNote = "Practical choice-architecture principle.",
            appliedChallengePrompt = "Change ONE thing in your room or phone home screen today to lower friction on a habit you care about.",
            recallQuestion = "How does adding 10 seconds of friction curb impulsive habits?",
            recallAnswer = "It breaks autopilot and creates a brief window to ask whether you actually want the action.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_habits_2_a",
                    kind = "scenario_analysis",
                    prompt = "You keep checking social feeds right before sleep despite wanting to read. Which tweak redesigns the environment best?",
                    options = listOf(
                        "Promise yourself to 'be stricter' while keeping the phone on your pillow.",
                        "Charge the phone across the room and place your book beside the lamp.",
                        "Delete sleep goals for the month."
                    ),
                    correctOptionIndex = 1,
                    explanation = "Swapping physical reach flips which choice is effortless.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_habits_2_b",
                    kind = "open_reflection",
                    prompt = "What single friction change in your space would save you the most daily willpower?",
                    contextHint = "Private local reflection.",
                    explanation = "One physical change can repeat its benefit hundreds of times.",
                    researchTag = "personal_exercise",
                    isNonGradedReflection = true
                )
            ),
            relatedLessonIds = listOf("pd_psych_5"),
            crossDomainNote = "Reflects Context Shapes Behaviour (Domain A)."
        ),
        LearningLessonSpec(
            id = "pd_habits_3",
            domainId = "dom_habits",
            pathwayId = "path_habits",
            stageId = "st_habits_2",
            moduleId = "mod_habits_2",
            orderIndex = 3,
            title = "Starting Hard Tasks & Procrastination",
            summary = "Treat procrastination as friction or discomfort avoidance—and shrink the opening step.",
            estimatedMinutes = 7,
            difficultyRank = 3,
            prerequisiteLessonIds = listOf("pd_habits_2"),
            competencyIds = listOf("comp_habits_starting"),
            learningObjectives = listOf(
                "Identify whether delay comes from ambiguity, perfectionism, or overload.",
                "Define a concrete 2-minute starting action."
            ),
            whyItMatters = "Waiting to 'feel ready' often keeps you stuck for days; starting tiny shifts momentum.",
            coreExplanation = "Procrastination is rarely laziness. It is usually an emotional/energy dodge from a task that feels vague ('Write report'), too huge, or threatening to self-image ('What if it's bad?'). Defining a tiny ugly start ('Open doc and write 3 bullet points') cuts dread in half.",
            concreteExamples = listOf(
                "Instead of 'Clean entire apartment,' start with 'Put 5 items into the laundry basket.'"
            ),
            commonMisconceptions = listOf(
                "Self-criticism rarely beats procrastination; harsh shame increases avoidance pressure."
            ),
            researchTag = "established_finding",
            researchNote = "Mood-regulation view of procrastination is well-represented in behavioural literature; individual drivers vary.",
            appliedChallengePrompt = "Pick one task you've delayed today and do ONLY its 2-minute opening step.",
            recallQuestion = "Why does 'Write a messy 3-bullet outline' beat 'Finish the report' when stuck?",
            recallAnswer = "It eliminates both vagueness and perfectionism friction so momentum can start.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_habits_3_a",
                    kind = "scenario_analysis",
                    prompt = "You keep putting off updating your resume because it feels overwhelming. What is the strongest first move?",
                    options = listOf(
                        "Block 4 unbroken hours on Saturday and refuse to start until then.",
                        "Open the file for 2 minutes and list just 2 recent accomplishments as rough bullets.",
                        "Call yourself undisciplined and scroll to reset."
                    ),
                    correctOptionIndex = 1,
                    explanation = "A concrete 2-minute micro-start beats perfectionist waiting.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_habits_3_b",
                    kind = "choice",
                    prompt = "Procrastination is most often driven by:",
                    options = listOf(
                        "Avoiding discomfort, ambiguity, or fear of doing something imperfectly.",
                        "Pure inability to understand calendars."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Treating the emotional friction directly unlocks movement.",
                    researchTag = "established_finding"
                )
            ),
            relatedLessonIds = listOf("pd_emo_2"),
            crossDomainNote = "Connects to Stress & Discomfort Signals (Domain F)."
        ),
        LearningLessonSpec(
            id = "pd_habits_4",
            domainId = "dom_habits",
            pathwayId = "path_habits",
            stageId = "st_habits_2",
            moduleId = "mod_habits_2",
            orderIndex = 4,
            title = "Systems vs Motivation",
            summary = "Build repeatable workflows and scaled Minimum/Standard versions rather than chasing hype.",
            estimatedMinutes = 7,
            difficultyRank = 4,
            prerequisiteLessonIds = listOf("pd_habits_3"),
            competencyIds = listOf("comp_habits_starting"),
            learningObjectives = listOf(
                "Define Minimum, Standard, and Stretch versions for one key habit.",
                "Separate reliable systems from temporary bursts of enthusiasm."
            ),
            whyItMatters = "Motivation opens the door; a scaled system keeps you walking on tired Tuesdays.",
            coreExplanation = "Goals pick your direction ('Speak more confidently'), while systems carry your week ('10-minute practice daily, or 2-minute spoken summary on low-energy days'). Scaling down intentionally beats abandoning routines completely.",
            concreteExamples = listOf(
                "Standard: 25-minute workout. Low-Energy Minimum: 5-minute walk or 1 stretch round."
            ),
            commonMisconceptions = listOf(
                "Using a 2-minute Minimum is NOT cheating—it preserves rhythm and identity when energy drops honestly."
            ),
            researchTag = "practical_framework",
            researchNote = "Core design principle reflected directly in Cairn's Low-Energy Mode.",
            appliedChallengePrompt = "Write down the 2-minute Low-Energy Minimum for your single most important habit.",
            recallQuestion = "How does a pre-defined Minimum prevent all-or-nothing collapse?",
            recallAnswer = "It gives you an honest, doable win on hard days instead of forcing a choice between perfection and zero.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_habits_4_a",
                    kind = "choice",
                    prompt = "You slept poorly and cannot handle a full 30-minute study session. Which reflects system thinking?",
                    options = listOf(
                        "Skip completely and feel guilty until Monday.",
                        "Run the pre-decided 2-minute recall minimum and rest guilt-free.",
                        "Force 60 minutes anyway to punish yourself."
                    ),
                    correctOptionIndex = 1,
                    explanation = "Preserving rhythm while respecting recovery wins over the long run.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_habits_4_b",
                    kind = "choice",
                    prompt = "A good system differs from a wishful goal because it specifies:",
                    options = listOf(
                        "Repeatable cues, scaled actions, and review checkpoints.",
                        "A bigger end-of-year trophy."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Systems turn future outcomes into concrete daily inputs.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = listOf("pd_emo_5"),
            crossDomainNote = "Connects directly to Rest & Energy Cycles (Domain F)."
        ),
        LearningLessonSpec(
            id = "pd_habits_5",
            domainId = "dom_habits",
            pathwayId = "path_habits",
            stageId = "st_habits_3",
            moduleId = "mod_habits_3",
            orderIndex = 5,
            title = "Goal Decomposition & Protected Attention",
            summary = "Turn fuzzy ambitions into observable next actions protected in calm time blocks.",
            estimatedMinutes = 8,
            difficultyRank = 5,
            prerequisiteLessonIds = listOf("pd_habits_4"),
            competencyIds = listOf("comp_habits_focus"),
            learningObjectives = listOf(
                "Break a broad goal into milestones and concrete next actions.",
                "Protect one short distraction-free focus block daily."
            ),
            whyItMatters = "Ambiguous items stall endlessly on to-do lists because the brain cannot picture the exact action.",
            coreExplanation = "Compare 'Learn critical thinking' vs 'Complete 1 lesson on correlation vs causation and write 1 example from the news.' Concrete next actions let you schedule realistic 20–45 minute blocks with a clear stopping point.",
            concreteExamples = listOf(
                "Goal: Improve communication -> Next action: 'Practise 1 boundary script aloud for 3 minutes after lunch.'"
            ),
            commonMisconceptions = listOf(
                "Longer time blocks aren't always better; one protected 25-minute block beats 3 fragmented hours."
            ),
            researchTag = "practical_framework",
            researchNote = "Practical goal decomposition and time-blocking structure.",
            appliedChallengePrompt = "Pick one fuzzy goal on your list and rewrite it as a single 15-minute physical action.",
            recallQuestion = "Why do vague goals like 'Get healthier' sit untouched on lists?",
            recallAnswer = "Without a specific next physical action and time slot, there is no clear way to begin.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_habits_5_a",
                    kind = "rewrite_prompt",
                    prompt = "Turn 'Be better with money' into one concrete next step with a verb and time.",
                    contextHint = "Include a concrete action + timeframe (e.g., 'tonight', '15 min', 'list', 'check', 'review').",
                    requiredSignals = listOf("min", "tonight", "today", "tomorrow", "list", "review", "check", "write", "open", "sunday"),
                    explanation = "Concrete verbs and small timeframes make execution immediately clear.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_habits_5_b",
                    kind = "choice",
                    prompt = "When attention fragments constantly, what usually helps most first?",
                    options = listOf(
                        "One short protected block with notifications silenced and a single goal.",
                        "Adding five new productivity apps simultaneously."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Removing competing signals beats complex tooling.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = listOf("pd_psych_2"),
            crossDomainNote = "Connects to Selective Attention (Domain A)."
        ),
        LearningLessonSpec(
            id = "pd_habits_6",
            domainId = "dom_habits",
            pathwayId = "path_habits",
            stageId = "st_habits_3",
            moduleId = "mod_habits_3",
            orderIndex = 6,
            title = "Setback Recovery Without Quitting",
            summary = "Treat missed days as diagnostic data to adjust cue, timing, or scope.",
            estimatedMinutes = 7,
            difficultyRank = 6,
            prerequisiteLessonIds = listOf("pd_habits_5"),
            competencyIds = listOf("comp_habits_recovery"),
            learningObjectives = listOf(
                "Run a 30-second friction check after missing 2–3 times.",
                "Restart smoothly with zero shame debt."
            ),
            whyItMatters = "Every long-term builder misses days; what matters is how quickly and calmly you return.",
            coreExplanation = "A missed streak doesn't erase previous practice or proof. Instead of restarting at zero emotionally, ask three quick design questions: Was the cue invisible? Was the timing mismatched to real energy? Was the step too large?",
            concreteExamples = listOf(
                "If evening reading keeps slipping past 10 PM, move the cue to morning tea or shrink to 1 paragraph."
            ),
            commonMisconceptions = listOf(
                "Perfection is fragile; resilience is returning calmly after an off day."
            ),
            researchTag = "practical_framework",
            researchNote = "Practical relapse/setback recovery model used in Cairn's friction prompts.",
            appliedChallengePrompt = "Look at one routine that slipped recently. Choose one tweak: Shrink step, Move time, or Swap cue.",
            recallQuestion = "What three questions turn a missed routine into useful design feedback?",
            recallAnswer = "Was the cue clear? Did the timing fit my real energy? Was the step too big?",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_habits_6_a",
                    kind = "scenario_analysis",
                    prompt = "You missed your evening walk 3 days straight because work ended late. What is the best redesign?",
                    options = listOf(
                        "Quit the goal because the streak broke.",
                        "Shift to a 5-minute midday loop or lower-energy minimum until the rush passes.",
                        "Double tomorrow's walk to 2 hours to 'make up' for it."
                    ),
                    correctOptionIndex = 1,
                    explanation = "Adapting timing and size preserves continuity without backlash.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_habits_6_b",
                    kind = "choice",
                    prompt = "Does missing one day erase the skill you built across prior weeks?",
                    options = listOf(
                        "No—real capability and habits decay far slower than a streak counter suggests.",
                        "Yes—everything resets to zero."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Honest evidence tracks total practice, not brittle streak perfection.",
                    researchTag = "established_finding"
                )
            ),
            relatedLessonIds = listOf("pd_emo_4"),
            crossDomainNote = "Connects directly to Self-Compassion Over Rumination (Domain F)."
        ),
        LearningLessonSpec(
            id = "pd_habits_7",
            domainId = "dom_habits",
            pathwayId = "path_habits",
            stageId = "st_habits_3",
            moduleId = "mod_habits_3",
            orderIndex = 7,
            title = "Self-Regulation & Long-Term Maintenance",
            summary = "Keep helpful routines steady across changing schedules using planned checkpoints, friction audits, and flexible minimums.",
            estimatedMinutes = 8,
            difficultyRank = 6,
            sourceValidationStatus = "framework",
            prerequisiteLessonIds = listOf("pd_habits_6"),
            competencyIds = listOf("comp_habits_recovery", "comp_habits_focus"),
            learningObjectives = listOf(
                "Design a lightweight maintenance version for travel, deadlines, or low-energy seasons.",
                "Separate healthy self-regulation from harsh all-or-nothing perfectionism."
            ),
            whyItMatters = "Starting a routine for one energized week is common; adapting it calmly across messy months is the real skill.",
            coreExplanation = "Long-term maintenance rarely relies on holding the exact same daily intensity forever. Instead, define a full version, a steady normal version, and a minimum maintenance version for busy seasons. Review monthly: what cue broke, what got easier, and what should shrink so the system stays honest?",
            concreteExamples = listOf(
                "Full session: 25 minutes. Busy week: 10 minutes. Hard day: 2 minutes of review without guilt."
            ),
            commonMisconceptions = listOf(
                "Scaling down temporarily is smart maintenance—not 'falling off the wagon.'"
            ),
            researchTag = "practical_framework",
            researchNote = "Practical self-management framework; individual schedules and responsibilities differ widely.",
            appliedChallengePrompt = "Write down your full, steady, and 2-minute maintenance version for one habit you care about.",
            recallQuestion = "Why does defining a maintenance minimum help habits survive busy seasons?",
            recallAnswer = "It prevents all-or-nothing quitting by keeping a realistic version alive until normal capacity returns.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_habits_7_a",
                    kind = "multi_step",
                    prompt = "Draft a 3-tier maintenance plan for one real routine.",
                    multiStepPrompts = listOf(
                        "1. Full version on a calm day",
                        "2. Normal steady version",
                        "3. 2-minute minimum for messy days"
                    ),
                    requiredSignals = listOf("min", "2", "day", "week", "normal", "full", "busy"),
                    rubricCriteria = listOf("Includes realistic scaled floor", "Avoids all-or-nothing standard"),
                    explanation = "Graduated versions protect continuity across shifting energy and commitments.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_habits_7_b",
                    kind = "choice",
                    prompt = "When a routine stops fitting after a schedule change, what is the strongest adjustment?",
                    options = listOf(
                        "Re-anchor the cue and scope to the new schedule instead of blaming willpower.",
                        "Keep the broken timing and promise to try twice as hard."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Systems stay sustainable when updated as life constraints evolve.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = listOf("pd_emo_5"),
            crossDomainNote = "Connects to Rest & Recovery Cycles (Domain F)."
        ),
        LearningLessonSpec(
            id = "pd_habits_8",
            domainId = "dom_habits",
            pathwayId = "path_habits",
            stageId = "st_habits_3",
            moduleId = "mod_habits_3",
            orderIndex = 8,
            title = "Reflective Practice & Limits of Habit Formulas",
            summary = "Optional enrichment on why no single '21-day rule' fits everyone and how weekly reflection beats rigid scripts.",
            estimatedMinutes = 7,
            difficultyRank = 6,
            isOptional = true,
            sourceValidationStatus = "validated_concept",
            prerequisiteLessonIds = listOf("pd_habits_6"),
            competencyIds = listOf("comp_habits_recovery"),
            learningObjectives = listOf(
                "Explain why universal habit timelines (like '21 days guaranteed') mislead learners.",
                "Use a 3-question weekly review to adjust based on actual observations."
            ),
            whyItMatters = "Rigid formulas make people quit when real progress takes longer or follows a different rhythm.",
            coreExplanation = "No single day-count guarantees every behaviour becomes effortless. Complex, high-friction routines take far longer and depend heavily on context, sleep, stress, and genuine meaning than simple cues like drinking water. A short weekly reflection—What worked? What added friction? What tiny experiment next week?—beats chasing one universal formula.",
            concreteExamples = listOf(
                "Comparing 'worked on 4/7 mornings when shoes were ready' vs judging yourself against an arbitrary streak number."
            ),
            commonMisconceptions = listOf(
                "Missing a single day does not erase prior practice; learning comes from noticing what disrupted the cue."
            ),
            researchTag = "established_finding",
            researchNote = "Cairn avoids citing fixed universal day-counts; habit formation time varies substantially across people and behaviours.",
            appliedChallengePrompt = "Run a 2-minute reflection at the end of the week: 1 win, 1 friction point, 1 tiny tweak.",
            recallQuestion = "Why is there no single universal day-count that makes every habit automatic?",
            recallAnswer = "Because formation depends heavily on behaviour complexity, context stability, energy, and environment.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_habits_8_a",
                    kind = "evidence_check",
                    prompt = "A post claims: 'Every single habit becomes effortless in exactly 21 days—if not, you lack discipline.' What's the clearest critique?",
                    options = listOf(
                        "Habit automaticity varies widely by task complexity and context; a fixed universal number misleads and blames the person.",
                        "It is universally exact for every complex life skill."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Honest expectations prevent discouragement when real change takes steady iteration.",
                    researchTag = "established_finding"
                ),
                LearningExerciseSpec(
                    id = "ex_habits_8_b",
                    kind = "open_reflection",
                    prompt = "What single friction point showed up most often this past week?",
                    contextHint = "Private local reflection—never scored or uploaded.",
                    explanation = "Noticing friction calmly turns guesswork into a small testable tweak.",
                    researchTag = "personal_exercise",
                    isNonGradedReflection = true
                )
            ),
            relatedLessonIds = listOf("pd_psych_6"),
            crossDomainNote = "Optional enrichment linking back to Popular Claim Limits (Domain A)."
        ),

        // ==================== DOMAIN E: CRITICAL THINKING ====================
        LearningLessonSpec(
            id = "pd_crit_1",
            domainId = "dom_critical",
            pathwayId = "path_critical",
            stageId = "st_critical_1",
            moduleId = "mod_critical_1",
            orderIndex = 1,
            title = "Claims, Assumptions & Evidence",
            summary = "Break persuasive statements into what is claimed, what is assumed, and what actually supports it.",
            estimatedMinutes = 8,
            difficultyRank = 1,
            prerequisiteLessonIds = emptyList(),
            competencyIds = listOf("comp_crit_evidence"),
            learningObjectives = listOf(
                "Separate a conclusion from its hidden assumptions.",
                "Distinguish personal anecdotes from broader evidence."
            ),
            whyItMatters = "Confident delivery is not proof. Checking structure protects against costly hype.",
            coreExplanation = "Almost every claim has three layers: (1) The headline conclusion, (2) Unspoken assumptions needed for it to hold, and (3) Supporting evidence (anecdote, estimate, controlled test, or repeated observation). Checking the weakest link saves hours of wasted debate.",
            concreteExamples = listOf(
                "Claim: 'This app doubled my productivity.' Hidden assumption: nothing else changed that week, and 'productivity' was measured fairly."
            ),
            commonMisconceptions = listOf(
                "Anecdotes aren't useless—they spark good questions—but they cannot prove universal reliability."
            ),
            researchTag = "practical_framework",
            researchNote = "Foundational argument-mapping and evidence evaluation framework.",
            appliedChallengePrompt = "Pick one strong claim you read today and identify 1 unspoken assumption inside it.",
            recallQuestion = "Why can a vivid personal story be misleading as sole proof of a general rule?",
            recallAnswer = "Single stories lack comparison groups and may reflect luck, context, or selection bias.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_crit_1_a",
                    kind = "evidence_check",
                    prompt = "Which type of evidence generally gives the strongest check on a broad causal claim?",
                    options = listOf(
                        "One enthusiastic testimonial.",
                        "A well-designed comparison accounting for confounders and replicated independently.",
                        "How many likes the headline received."
                    ),
                    correctOptionIndex = 1,
                    explanation = "Structured comparisons with replication limit chance and bias.",
                    researchTag = "established_finding"
                ),
                LearningExerciseSpec(
                    id = "ex_crit_1_b",
                    kind = "choice",
                    prompt = "What is a 'hidden assumption' in an argument?",
                    options = listOf(
                        "An unstated condition that must be true for the conclusion to follow.",
                        "A footnote at the bottom of a page."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Exposing unstated assumptions often resolves disagreements fastest.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = listOf("pd_psych_3"),
            crossDomainNote = "Connects to Confirmation Bias (Domain A)."
        ),
        LearningLessonSpec(
            id = "pd_crit_2",
            domainId = "dom_critical",
            pathwayId = "path_critical",
            stageId = "st_critical_1",
            moduleId = "mod_critical_1",
            orderIndex = 2,
            title = "Common Fallacies & Framing Traps",
            summary = "Spot false dilemmas, straw-man arguments, and personal attacks quickly.",
            estimatedMinutes = 8,
            difficultyRank = 2,
            prerequisiteLessonIds = listOf("pd_crit_1"),
            competencyIds = listOf("comp_crit_fallacies"),
            learningObjectives = listOf(
                "Identify false dilemmas, straw-manning, and ad hominem shifts.",
                "Reframe polarized arguments toward real options."
            ),
            whyItMatters = "Recognizing flawed structure helps you stay calm instead of getting pulled into trap debates.",
            coreExplanation = "Three everyday traps derail clear thinking: (1) False dilemma ('Either work 70 hours or admit you don't care')—hides middle options. (2) Straw man—distorting a reasonable view into an extreme caricature before attacking it. (3) Ad hominem—attacking the speaker's character instead of addressing the evidence.",
            concreteExamples = listOf(
                "False dilemma fix: 'Those aren't the only two paths—we can scope milestones and protect rest.'"
            ),
            commonMisconceptions = listOf(
                "Shouting 'Fallacy!' rarely persuades anyone; calmly naming the missing middle option works far better."
            ),
            researchTag = "practical_framework",
            researchNote = "Informal logic fundamentals.",
            appliedChallengePrompt = "Spot one 'either/or' false dilemma today and name at least one third option.",
            recallQuestion = "What is the best practical reply to a false dilemma?",
            recallAnswer = "Calmly introduce the overlooked middle or alternative options.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_crit_2_a",
                    kind = "fallacy_spot",
                    prompt = "'You want fewer pointless meetings? So you hate teamwork and want everyone working alone!' Which trap is this?",
                    options = listOf(
                        "Straw man (distorting the claim into an extreme caricature)",
                        "Correlation vs causation",
                        "Base-rate calibration"
                    ),
                    correctOptionIndex = 0,
                    explanation = "Replacing 'fewer pointless meetings' with 'no teamwork' attacks a distortion.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_crit_2_b",
                    kind = "fallacy_spot",
                    prompt = "'Either you adopt this system today or you're okay staying disorganized forever.' Which trap is this?",
                    options = listOf(
                        "Active listening",
                        "False dilemma (hiding realistic alternatives)",
                        "Replication check"
                    ),
                    correctOptionIndex = 1,
                    explanation = "Ignoring partial trials or other methods creates artificial pressure.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = listOf("pd_social_5"),
            crossDomainNote = "Connects to Recognizing Pressure Tactics (Domain B)."
        ),
        LearningLessonSpec(
            id = "pd_crit_3",
            domainId = "dom_critical",
            pathwayId = "path_critical",
            stageId = "st_critical_2",
            moduleId = "mod_critical_2",
            orderIndex = 3,
            title = "Probability, Base Rates & Uncertainty",
            summary = "Think in ranges and likelihoods instead of demanding 100% or 0% certainty.",
            estimatedMinutes = 9,
            difficultyRank = 3,
            prerequisiteLessonIds = listOf("pd_crit_2"),
            competencyIds = listOf("comp_crit_decisions"),
            learningObjectives = listOf(
                "Express beliefs as approximate confidence levels.",
                "Consider base rates before reacting to vivid rare events."
            ),
            whyItMatters = "Rare dramatic headlines distort judgment when you forget how common an event actually is.",
            coreExplanation = "Most real-life choices happen under uncertainty. Instead of 'Will this work: yes or no?', ask 'How likely does this look—roughly 20%, 60%, or 85%—and what base rate do similar efforts usually see?' Clear ranges encourage smarter preparation and calm backups.",
            concreteExamples = listOf(
                "Thinking '70% chance traffic adds 20 min' prompts leaving earlier without panic."
            ),
            commonMisconceptions = listOf(
                "Admitting uncertainty is not indecisiveness; it is honest calibration."
            ),
            researchTag = "established_finding",
            researchNote = "Core probabilistic reasoning concept; base-rate neglect is broadly documented in judgment research.",
            appliedChallengePrompt = "Attach a rough confidence % (e.g., 60%) to one prediction you make today and note why.",
            recallQuestion = "What is a 'base rate'?",
            recallAnswer = "How commonly an event happens in the overall relevant group before looking at one specific case.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_crit_3_a",
                    kind = "evidence_check",
                    prompt = "You read 3 viral stories about rare travel disasters. What helps estimate your actual risk fairly?",
                    options = listOf(
                        "Checking how often millions of trips succeed safely (the base rate).",
                        "Counting how emotional the stories felt.",
                        "Assuming vividness equals likelihood."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Vivid stories ignore the huge quiet denominator of normal outcomes.",
                    researchTag = "established_finding"
                ),
                LearningExerciseSpec(
                    id = "ex_crit_3_b",
                    kind = "choice",
                    prompt = "If someone predicts '80% likely it rains tomorrow' and it stays dry, were they definitely lying or irrational?",
                    options = listOf(
                        "No—a 20% chance outcome happens roughly 1 in 5 times.",
                        "Yes—any probability above 50% guarantees the outcome."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Probabilistic forecasts must be judged across many outcomes, not one coin flip.",
                    researchTag = "scientific_theory"
                )
            ),
            relatedLessonIds = emptyList(),
            crossDomainNote = "Supports realistic planning inside Habits & Self-Management (Domain D)."
        ),
        LearningLessonSpec(
            id = "pd_crit_4",
            domainId = "dom_critical",
            pathwayId = "path_critical",
            stageId = "st_critical_2",
            moduleId = "mod_critical_2",
            orderIndex = 4,
            title = "Correlation vs Causation",
            summary = "Spot confounders, coincidence, and reverse causality before declaring 'A caused B.'",
            estimatedMinutes = 8,
            difficultyRank = 4,
            prerequisiteLessonIds = listOf("pd_crit_3"),
            competencyIds = listOf("comp_crit_causation"),
            learningObjectives = listOf(
                "List at least two non-causal explanations for two things moving together.",
                "Identify plausible confounding factors in everyday patterns."
            ),
            whyItMatters = "Mistaking correlation for causation drives superstitious habits, wasted spending, and bad advice.",
            coreExplanation = "When A and B rise together, four possibilities exist: (1) A causes B, (2) B causes A (reverse causality), (3) A third factor C drives both (confounder), or (4) Pure coincidence in a noisy dataset. Checking C and B->A immediately sharpens judgment.",
            concreteExamples = listOf(
                "People who buy expensive running shoes may run more—yet motivation (confounder C) often drove both the purchase and the running."
            ),
            commonMisconceptions = listOf(
                "Correlation is NOT worthless—it can signal a real clue worth testing carefully—it simply does not prove cause alone."
            ),
            researchTag = "established_finding",
            researchNote = "Fundamental principle of scientific and statistical inference.",
            appliedChallengePrompt = "Notice one headline or habit claim ('X led to Y') and list one possible third factor.",
            recallQuestion = "What are the three classic alternatives to 'A caused B' when A and B occur together?",
            recallAnswer = "Reverse causality (B caused A), a confounder (C caused both), or coincidence.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_crit_4_a",
                    kind = "evidence_check",
                    prompt = "A survey finds people who own journals report calmer evenings. Which alternative explains this without proving journaling alone caused calm?",
                    options = listOf(
                        "Confounder: people who prioritize evening quiet both buy journals and sleep calmer.",
                        "Paper physically absorbs stress waves.",
                        "Survey sample size doesn't matter."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Shared lifestyle priorities often drive both variables simultaneously.",
                    researchTag = "established_finding"
                ),
                LearningExerciseSpec(
                    id = "ex_crit_4_b",
                    kind = "choice",
                    prompt = "Does correlation ever prove causation by itself?",
                    options = listOf(
                        "No—it identifies patterns to investigate further with stronger designs.",
                        "Yes, whenever the graph looks steep."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Controlled variation, timing, and mechanism checks are needed to infer causation.",
                    researchTag = "established_finding"
                )
            ),
            relatedLessonIds = listOf("pd_psych_6"),
            crossDomainNote = "Connects directly to evaluating pop-psychology claims (Domain A)."
        ),
        LearningLessonSpec(
            id = "pd_crit_5",
            domainId = "dom_critical",
            pathwayId = "path_critical",
            stageId = "st_critical_3",
            moduleId = "mod_critical_3",
            orderIndex = 5,
            title = "Research Literacy & Replication Limits",
            summary = "Read summaries with healthy curiosity about sample, context, incentives, and uncertainty.",
            estimatedMinutes = 9,
            difficultyRank = 5,
            prerequisiteLessonIds = listOf("pd_crit_4"),
            competencyIds = listOf("comp_crit_evidence"),
            learningObjectives = listOf(
                "Ask 4 fast quality questions when reading a study headline.",
                "Distinguish exploratory findings from independently replicated patterns."
            ),
            whyItMatters = "Headlines routinely compress cautious findings into loud absolute rules.",
            coreExplanation = "Before trusting a headline saying 'Study Proves X,' run four fast checks: (1) Who/what was measured (size & diversity)? (2) Was it observational or randomized? (3) How big was the real-world difference (not just 'statistically noticeable')? (4) Has independent replication confirmed it?",
            concreteExamples = listOf(
                "A small single-site study suggests a promising idea to explore—not a mandatory rule for every person globally."
            ),
            commonMisconceptions = listOf(
                "Science revising an early claim is a sign of the process working honestly—not proof nothing can be known."
            ),
            researchTag = "ongoing_debate",
            researchNote = "General methodological principles; Cairn intentionally avoids fabricating citation details when primary sources are not attached.",
            appliedChallengePrompt = "Next time you see 'Science proves...', check whether the article mentions sample size or limitations.",
            recallQuestion = "What four fast checks help evaluate a 'Study Proves...' headline?",
            recallAnswer = "Sample, design (observational vs controlled), real-world effect size, and independent replication.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_crit_5_a",
                    kind = "evidence_check",
                    prompt = "An article declares a breakthrough based on one tiny unreplicated survey with a catchy title. What is the honest label for that claim?",
                    options = listOf(
                        "Needs replication / preliminary clue",
                        "Established universal law",
                        "Guaranteed personal prescription"
                    ),
                    correctOptionIndex = 0,
                    explanation = "Preliminary findings merit curiosity and testing, not certainty.",
                    researchTag = "ongoing_debate"
                ),
                LearningExerciseSpec(
                    id = "ex_crit_5_b",
                    kind = "choice",
                    prompt = "Why do Cairn lessons display epistemic tags like 'Practical Framework' or 'Ongoing Debate'?",
                    options = listOf(
                        "To avoid disguising useful frameworks or debated ideas as settled universal science.",
                        "To discourage readers from ever acting."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Intellectual honesty respects the learner's judgment.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = listOf("pd_psych_6"),
            crossDomainNote = "Mirrors Cairn's own epistemic labeling standard across all 6 domains."
        ),
        LearningLessonSpec(
            id = "pd_crit_6",
            domainId = "dom_critical",
            pathwayId = "path_critical",
            stageId = "st_critical_3",
            moduleId = "mod_critical_3",
            orderIndex = 6,
            title = "Trade-Offs, Reversibility & Intellectual Humility",
            summary = "Match decision effort to stakes, name trade-offs openly, and decide what would update your view.",
            estimatedMinutes = 9,
            difficultyRank = 6,
            prerequisiteLessonIds = listOf("pd_crit_5"),
            competencyIds = listOf("comp_crit_decisions"),
            learningObjectives = listOf(
                "Separate reversible low-stakes decisions from hard-to-reverse ones.",
                "Write down one condition that would make you revise a decision."
            ),
            whyItMatters = "Treating every choice as fatal causes paralysis; rushing irreversible commitments causes regret.",
            coreExplanation = "Before agonizing over a choice, ask: 'Is this easily reversible (a small experiment), or costly to undo?' Move quickly on reversible experiments with clear check-in dates. Slow down for hard-to-reverse decisions: list explicit trade-offs, get outside input, and pre-define what evidence would tell you to adjust course.",
            concreteExamples = listOf(
                "Reversible: trying a new 7-day study time slot. Hard to reverse: quitting a stable job without a buffer."
            ),
            commonMisconceptions = listOf(
                "Changing your mind when new evidence appears is strength and calibration—not weakness."
            ),
            researchTag = "practical_framework",
            researchNote = "Structured decision-making and reversibility heuristic.",
            appliedChallengePrompt = "For one current dilemma, label it 'Reversible Experiment' or 'High-Stakes' and set a review date.",
            recallQuestion = "Why does writing 'What would change my mind?' improve decision quality?",
            recallAnswer = "It reduces ego attachment and turns future surprises into clear learning checkpoints.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_crit_6_a",
                    kind = "scenario_analysis",
                    prompt = "You're hesitating for weeks over whether to move a morning routine to 6:30 AM. What is the wisest move?",
                    options = listOf(
                        "Treat it as a reversible 5-day experiment and review energy honestly on day 6.",
                        "Keep debating abstractly until certainty hits 100%.",
                        "Commit permanently regardless of how awful you feel."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Reversible small trials gather real evidence faster than rumination.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_crit_6_b",
                    kind = "open_reflection",
                    prompt = "Name one decision you're facing and one piece of evidence that would change your mind.",
                    contextHint = "Private local reflection.",
                    explanation = "Pre-defining update triggers keeps humility practical.",
                    researchTag = "personal_exercise",
                    isNonGradedReflection = true
                )
            ),
            relatedLessonIds = listOf("pd_habits_6"),
            crossDomainNote = "Connects to Setback Recovery & Iteration (Domain D)."
        ),
        LearningLessonSpec(
            id = "pd_crit_7",
            domainId = "dom_critical",
            pathwayId = "path_critical",
            stageId = "st_critical_1",
            moduleId = "mod_critical_1",
            orderIndex = 7,
            title = "Argument Structure, Premises & Source Verification",
            summary = "Break claims into premises and conclusions, test the weakest link, and verify primary sources rather than memorizing fallacy labels.",
            estimatedMinutes = 9,
            difficultyRank = 6,
            sourceValidationStatus = "framework",
            prerequisiteLessonIds = listOf("pd_crit_2"),
            competencyIds = listOf("comp_crit_evidence", "comp_crit_fallacies"),
            learningObjectives = listOf(
                "Separate stated premises, hidden assumptions, and the conclusion in everyday claims.",
                "Trace a dramatic quote or statistic back to its original source context before sharing."
            ),
            whyItMatters = "Naming a fallacy label proves very little; explaining exactly which premise fails to support the conclusion is real reasoning.",
            coreExplanation = "Every persuasive claim is built from premises (reasons offered), unstated assumptions (bridges taken for granted), and a conclusion. Check two things: (1) Are the premises actually true and backed by a traceable primary source? (2) Even if true, do they genuinely justify the conclusion? Look for who benefits, what was omitted, and whether the original source says the same thing as the headline.",
            concreteExamples = listOf(
                "Headline claims a sweeping outcome; clicking the primary summary reveals a tiny pilot sample or completely different population."
            ),
            commonMisconceptions = listOf(
                "Memorizing Latin fallacy names does not substitute for explaining the concrete gap in reasoning.",
                "Multiple viral posts repeating the same claim still count as one source if they all copy the same origin."
            ),
            researchTag = "practical_framework",
            researchNote = "Practical critical-reasoning and source-verification method.",
            appliedChallengePrompt = "Pick one strong claim in your feed this week and trace it one step closer to its original source.",
            recallQuestion = "What are the two core checks when evaluating any argument beyond naming fallacy labels?",
            recallAnswer = "Check whether the premises are actually reliable/traceable, and whether they truly justify the conclusion without hidden leaps.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_crit_7_a",
                    kind = "argument_evaluation",
                    prompt = "Evaluate this everyday argument based on its reasoning gap (not just a label).",
                    argumentPremises = listOf(
                        "Premise 1: Five popular blogs repeated the same productivity percentage this week.",
                        "Premise 2: All five cite each other or the same unsourced marketing post.",
                        "Conclusion: The percentage must be independently verified scientific truth."
                    ),
                    options = listOf(
                        "Repeated echoes from one origin do not equal independent verification; trace the primary source before trusting the claim.",
                        "Five repetitions automatically multiply independent scientific proof by five."
                    ),
                    correctOptionIndex = 0,
                    rubricCriteria = listOf("Spots circular / single-origin sourcing", "Requests primary source check"),
                    whyItMattersHint = "Circular citation is a common reason weak numbers look widely confirmed online.",
                    explanation = "Source independence matters far more than raw repetition count.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_crit_7_b",
                    kind = "rewrite_prompt",
                    prompt = "Write one neutral verification question to check a surprising headline before sharing it.",
                    requiredSignals = listOf("source", "original", "who", "sample", "evidence", "study", "data", "measured", "?"),
                    rubricCriteria = listOf("Targets provenance or evidence scope", "Maintains neutral tone"),
                    explanation = "Specific provenance questions expose missing context faster than debating slogans.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = listOf("pd_psych_6", "pd_social_8"),
            crossDomainNote = "Connects directly to Popular Claim Limits (Domain A) and Conflicts of Interest (Domain B)."
        ),
        LearningLessonSpec(
            id = "pd_crit_8",
            domainId = "dom_critical",
            pathwayId = "path_critical",
            stageId = "st_critical_3",
            moduleId = "mod_critical_3",
            orderIndex = 8,
            title = "Forecasting, Risk & Honest Belief Revision",
            summary = "Optional enrichment on expressing uncertainty as ranges, spotting irreversible risks, and pre-committing to update triggers.",
            estimatedMinutes = 8,
            difficultyRank = 6,
            isOptional = true,
            sourceValidationStatus = "framework",
            prerequisiteLessonIds = listOf("pd_crit_6"),
            competencyIds = listOf("comp_crit_decisions"),
            learningObjectives = listOf(
                "Replace vague 'definitely / never' predictions with honest confidence levels and failure checks.",
                "Name one observable condition that would revise your plan before getting emotionally invested."
            ),
            whyItMatters = "Intellectual humility is practical: updating early limits sunk costs and improves future judgment.",
            coreExplanation = "Strong thinkers track predictions gently instead of relying on hindsight. Write down: what you expect, how confident you feel (e.g., rough low/medium/high), the biggest risk if wrong, and what observable evidence would make you adjust course. Reviewing old estimates calmly reveals where overconfidence sneaks in.",
            concreteExamples = listOf(
                "'Medium confidence this schedule works; if we slip twice in two weeks, we'll shrink scope instead of skipping recovery.'"
            ),
            commonMisconceptions = listOf(
                "Changing your mind when clear new evidence arrives is improved calibration—not weakness."
            ),
            researchTag = "practical_framework",
            researchNote = "Practical decision-calibration method; avoids claiming exact numerical probabilities without real base-rate data.",
            appliedChallengePrompt = "Before one decision this week, state your confidence level and one condition that would change your mind.",
            recallQuestion = "Why is writing down an update trigger before starting a plan so useful?",
            recallAnswer = "It reduces hindsight rationalization and makes calm revision easier when reality sends unexpected feedback.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_crit_8_a",
                    kind = "choice",
                    prompt = "What best signals intellectual humility when new reliable evidence contradicts your earlier plan?",
                    options = listOf(
                        "Acknowledge the new evidence clearly and revise your view or plan proportionally.",
                        "Defend the original guess solely to appear consistent."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Updating to match stronger evidence keeps long-term judgment trustworthy.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_crit_8_b",
                    kind = "open_reflection",
                    prompt = "What is one current assumption where naming an update trigger would reduce stress?",
                    contextHint = "Private local reflection—never scored or uploaded.",
                    explanation = "Pre-planned flexibility protects both accuracy and calm.",
                    researchTag = "personal_exercise",
                    isNonGradedReflection = true
                )
            ),
            relatedLessonIds = listOf("pd_habits_7"),
            crossDomainNote = "Optional enrichment pairing with Long-Term Maintenance (Domain D)."
        ),

        // ==================== DOMAIN F: EMOTIONAL SKILLS (NON-CLINICAL!) ====================
        LearningLessonSpec(
            id = "pd_emo_1",
            domainId = "dom_emotion",
            pathwayId = "path_emotion",
            stageId = "st_emotion_1",
            moduleId = "mod_emotion_1",
            orderIndex = 1,
            title = "Emotional Vocabulary & Specific Signals",
            summary = "Move past vague 'bad' or 'stressed' labels to more precise words for everyday feelings.",
            estimatedMinutes = 6,
            difficultyRank = 1,
            prerequisiteLessonIds = emptyList(),
            competencyIds = listOf("comp_emo_labeling"),
            learningObjectives = listOf(
                "Replace vague labels ('bad/fine') with specific feelings.",
                "Notice one physical cue linked with the feeling."
            ),
            whyItMatters = "Specific names clarify what you need—'exhausted' calls for rest, while 'overwhelmed' calls for slicing tasks.",
            coreExplanation = "Educational emotional skill starts with simple precision. 'I feel bad' points nowhere. Asking 'Is this closer to drained, frustrated, embarrassed, restless, or disappointed?' clarifies both the context and a fitting next action. This is an everyday self-awareness skill—never a diagnosis or clinical score.",
            concreteExamples = listOf(
                "Instead of 'I feel awful,' try 'I feel stretched thin and mildly anxious about tomorrow's presentation.'"
            ),
            commonMisconceptions = listOf(
                "Uncomfortable feelings are normal human signals—not proof something is broken about you."
            ),
            researchTag = "practical_framework",
            researchNote = "Educational affect-labeling practice. Not medical advice or diagnostic assessment.",
            appliedChallengePrompt = "Once today, name a feeling with 2 words more specific than 'good,' 'bad,' or 'stressed.'",
            recallQuestion = "Why does distinguishing 'drained' from 'restless' change your next step?",
            recallAnswer = "'Drained' usually calls for rest or fuel, whereas 'restless' often responds to movement or a tiny start.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_emo_1_a",
                    kind = "choice",
                    prompt = "You haven't slept well and missed lunch; every small message irritates you. Which label is most actionable?",
                    options = listOf(
                        "I'm broken and angry at everyone.",
                        "I'm depleted and irritable—food and a brief break come first.",
                        "Everything is going wrong permanently."
                    ),
                    correctOptionIndex = 1,
                    explanation = "Specific state labeling points directly to practical care.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_emo_1_b",
                    kind = "open_reflection",
                    prompt = "What feeling word do you overuse most, and what 2 more accurate words might sit beneath it?",
                    contextHint = "Private local reflection—never clinical or scored.",
                    explanation = "Building vocabulary expands everyday self-awareness.",
                    researchTag = "personal_exercise",
                    isNonGradedReflection = true
                )
            ),
            relatedLessonIds = listOf("pd_psych_1"),
            crossDomainNote = "Pairs with Event vs Interpretation (Domain A)."
        ),
        LearningLessonSpec(
            id = "pd_emo_2",
            domainId = "dom_emotion",
            pathwayId = "path_emotion",
            stageId = "st_emotion_1",
            moduleId = "mod_emotion_1",
            orderIndex = 2,
            title = "Understanding Everyday Stress Cycles",
            summary = "Recognize body stress cues early and complete the cycle with simple recovery habits.",
            estimatedMinutes = 7,
            difficultyRank = 2,
            prerequisiteLessonIds = listOf("pd_emo_1"),
            competencyIds = listOf("comp_emo_labeling", "comp_emo_recovery"),
            learningObjectives = listOf(
                "Spot early personal cues of stress buildup.",
                "Choose a short practical reset that fits your setting."
            ),
            whyItMatters = "Fixing an email problem alone doesn't always tell a tense body the rush is over.",
            coreExplanation = "Everyday stress shows up in posture (tight jaw, raised shoulders), pace (rushed speech, shallow breathing), and narrowed thinking. Brief grounding—slow exhales, stepping outside, gentle movement, or talking with a friend—helps settle the body once the immediate task ends. If distress stays intense or persistent, seek qualified professional support.",
            concreteExamples = listOf(
                "Two slow longer exhales after a tense call help release shoulder tension before starting the next task."
            ),
            commonMisconceptions = listOf(
                "Managing stress doesn't mean eliminating every challenge; it means cycling smoothly between effort and recovery."
            ),
            researchTag = "practical_framework",
            researchNote = "Non-clinical everyday wellbeing education. Seek qualified healthcare support for persistent or severe distress.",
            appliedChallengePrompt = "Notice one physical stress cue today (jaw, shoulders, pace) and take 3 slow exhales.",
            recallQuestion = "Why can you still feel tense after solving the stressful task itself?",
            recallAnswer = "Physical activation settles more slowly than thoughts; deliberate grounding helps close the loop.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_emo_2_a",
                    kind = "choice",
                    prompt = "Which action helps settle everyday physical tension after a hectic task?",
                    options = listOf(
                        "Brief slow breathing, a short walk, or dropping shoulders deliberately.",
                        "Reading alarming news feeds non-stop.",
                        "Skipping water and meals to push harder."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Gentle physical cues help shift out of rush mode.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_emo_2_b",
                    kind = "choice",
                    prompt = "Is Cairn's Emotional Skills domain a tool for diagnosing mental health conditions?",
                    options = listOf(
                        "No—it teaches everyday skills only and encourages professional support for persistent distress.",
                        "Yes—it replaces doctors and therapists."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Honest non-clinical boundaries protect safety and trust.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = listOf("pd_habits_3"),
            crossDomainNote = "Connects to Procrastination & Discomfort (Domain D)."
        ),
        LearningLessonSpec(
            id = "pd_emo_3",
            domainId = "dom_emotion",
            pathwayId = "path_emotion",
            stageId = "st_emotion_2",
            moduleId = "mod_emotion_2",
            orderIndex = 3,
            title = "Responding Instead of Reacting",
            summary = "Create a tiny Pause -> Name -> Choose buffer during tense moments.",
            estimatedMinutes = 7,
            difficultyRank = 3,
            prerequisiteLessonIds = listOf("pd_emo_2"),
            competencyIds = listOf("comp_emo_pause"),
            learningObjectives = listOf(
                "Use a 10-second pause before replying when annoyed or rushed.",
                "Pick one values-aligned response over a reflexive snap."
            ),
            whyItMatters = "One calm 10-second pause prevents hours of regret and repair later.",
            coreExplanation = "Strong emotions push fast action ('Reply right now!'). Using Stop -> Breathe once -> Name the cue ('I feel defensive') -> Choose one helpful step shifts control back from reflex to judgment.",
            concreteExamples = listOf(
                "Drafting a heated message, leaving it unsent for 10 minutes, then trimming it to two calm sentences."
            ),
            commonMisconceptions = listOf(
                "Pausing doesn't mean swallowing real concerns—it helps you express them clearly so people can actually hear you."
            ),
            researchTag = "practical_framework",
            researchNote = "Everyday emotional regulation habit.",
            appliedChallengePrompt = "Next time a message stings, wait 60 seconds and take one breath before typing your reply.",
            recallQuestion = "What are the three short steps inside the Pause buffer?",
            recallAnswer = "Stop/breathe briefly -> Name the feeling -> Choose one steady response.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_emo_3_a",
                    kind = "scenario_analysis",
                    prompt = "You receive a blunt message that feels unfair while you're rushing. What move best reflects responding over reacting?",
                    options = listOf(
                        "Fire back a sharp paragraph immediately before rereading.",
                        "Pause briefly, note the sting, re-read calmly, then reply or schedule a short clarification call.",
                        "Delete the app forever."
                    ),
                    correctOptionIndex = 1,
                    explanation = "A short pause clarifies intent and keeps your dignity intact.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_emo_3_b",
                    kind = "choice",
                    prompt = "Does pausing before answering mean avoiding honest feedback?",
                    options = listOf(
                        "No—it helps deliver honest feedback calmly and effectively.",
                        "Yes—it means you must always agree."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Steady clarity carries more weight than rushed frustration.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = listOf("pd_comm_4"),
            crossDomainNote = "Connects directly to Constructive Disagreement (Domain C)."
        ),
        LearningLessonSpec(
            id = "pd_emo_4",
            domainId = "dom_emotion",
            pathwayId = "path_emotion",
            stageId = "st_emotion_2",
            moduleId = "mod_emotion_2",
            orderIndex = 4,
            title = "Self-Compassion Over Rumination",
            summary = "Hold realistic accountability using the same steady fairness you'd offer a close friend.",
            estimatedMinutes = 7,
            difficultyRank = 4,
            prerequisiteLessonIds = listOf("pd_emo_3"),
            competencyIds = listOf("comp_emo_compassion"),
            learningObjectives = listOf(
                "Separate healthy accountability from repetitive harsh self-attack.",
                "Spot when reflection turns into unproductive rumination."
            ),
            whyItMatters = "Rumination drains energy and rarely produces a better plan.",
            coreExplanation = "Productive reflection asks 'What happened, and what's one thing I'll adjust?' Rumination loops endlessly on 'Why am I always like this?' Self-compassion isn't lowering standards—it's acknowledging a mistake plainly, recognizing imperfect effort is human, and choosing the next constructive step.",
            concreteExamples = listOf(
                "Rumination: 'I wasted the whole week.' Compassionate accountability: 'This week slid off plan; I'll pick 1 small reset tomorrow.'"
            ),
            commonMisconceptions = listOf(
                "Self-compassion does NOT create laziness; reducing shame actually makes facing mistakes easier."
            ),
            researchTag = "practical_framework",
            researchNote = "Educational self-compassion framing; not a clinical intervention.",
            appliedChallengePrompt = "If you catch a harsh self-label today, write the sentence you would say to a close friend in the same spot.",
            recallQuestion = "What is the quickest sign reflection has turned into rumination?",
            recallAnswer = "You keep replaying the same fault without uncovering any new fact or next action.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_emo_4_a",
                    kind = "rewrite_prompt",
                    prompt = "Rewrite 'I ruined everything by forgetting that call' with honest accountability and kindness.",
                    contextHint = "Include an ownership or next-step word (e.g., 'sorry', 'apologize', 'reschedule', 'next', 'reminder').",
                    requiredSignals = listOf("sorry", "apologize", "reschedule", "next", "reminder", "calendar", "adjust", "missed"),
                    explanation = "Naming the specific miss plus a practical fix replaces despair with action.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_emo_4_b",
                    kind = "choice",
                    prompt = "How does self-compassion affect taking responsibility for mistakes?",
                    options = listOf(
                        "It makes owning mistakes easier because you don't have to hide from crushing shame.",
                        "It removes responsibility for fixing mistakes."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Kind honesty encourages repair instead of avoidance.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = listOf("pd_habits_6"),
            crossDomainNote = "Connects directly to Setback Recovery (Domain D)."
        ),
        LearningLessonSpec(
            id = "pd_emo_5",
            domainId = "dom_emotion",
            pathwayId = "path_emotion",
            stageId = "st_emotion_3",
            moduleId = "mod_emotion_3",
            orderIndex = 5,
            title = "Rest, Recovery & Sustainable Pace",
            summary = "Plan real rest deliberately instead of treating exhaustion as the only permission slip to pause.",
            estimatedMinutes = 7,
            difficultyRank = 5,
            prerequisiteLessonIds = listOf("pd_emo_4"),
            competencyIds = listOf("comp_emo_recovery"),
            learningObjectives = listOf(
                "Distinguish passive numb scrolling from genuinely restorative rest.",
                "Protect at least one short daily recovery cue."
            ),
            whyItMatters = "Constant half-effort drains more energy than deliberate focus followed by true rest.",
            coreExplanation = "Rest isn't just collapsing after burnout. Notice what actually restores you—sleep consistency, quiet walks, sunlight, unhurried tea, creative play, time with people who feel safe—vs activities that leave you wired and foggy afterward.",
            concreteExamples = listOf(
                "Trading 20 minutes of late-night doom-scrolling for quiet stretching or earlier wind-down."
            ),
            commonMisconceptions = listOf(
                "Needing rest doesn't mean you are weak; recovery is built into how human attention and stamina function."
            ),
            researchTag = "practical_framework",
            researchNote = "General wellbeing and recovery habit framing.",
            appliedChallengePrompt = "Schedule one small 15-minute genuinely restorative break today without guilt.",
            recallQuestion = "What quick check tells you whether a break was genuinely restorative?",
            recallAnswer = "You return feeling slightly steadier and clearer—not more wired or drained.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_emo_5_a",
                    kind = "choice",
                    prompt = "Which afternoon break is more likely to restore real attention?",
                    options = listOf(
                        "10 minutes away from screens with water and fresh air.",
                        "10 minutes arguing in social comment threads."
                    ),
                    correctOptionIndex = 0,
                    explanation = "True rest reduces cognitive stimulation rather than spiking it.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_emo_5_b",
                    kind = "open_reflection",
                    prompt = "List 2 low-cost activities that genuinely leave you calmer afterward.",
                    contextHint = "Private local reflection.",
                    explanation = "Having a personal rest menu makes recovery easy to pick when tired.",
                    researchTag = "personal_exercise",
                    isNonGradedReflection = true
                )
            ),
            relatedLessonIds = listOf("pd_habits_4"),
            crossDomainNote = "Connects to Systems vs Motivation (Domain D)."
        ),
        LearningLessonSpec(
            id = "pd_emo_6",
            domainId = "dom_emotion",
            pathwayId = "path_emotion",
            stageId = "st_emotion_3",
            moduleId = "mod_emotion_3",
            orderIndex = 6,
            title = "Knowing When to Seek Support",
            summary = "Recognize limits of self-guided tools and build a practical map of trusted human and professional support.",
            estimatedMinutes = 6,
            difficultyRank = 6,
            prerequisiteLessonIds = listOf("pd_emo_5"),
            competencyIds = listOf("comp_emo_recovery"),
            learningObjectives = listOf(
                "Identify when self-guided skills are not enough on their own.",
                "Name at least one trusted peer, mentor, or professional resource path."
            ),
            whyItMatters = "No app or solo checklist can replace genuine human support when life feels heavy or persistent.",
            coreExplanation = "Self-directed tools work best for everyday habits, reflection, and skill building. When strain disrupts sleep, relationships, work, or daily functioning over weeks—or whenever you feel stuck or unsafe—reaching out to a trusted friend, family member, doctor, counselor, or local support service is a smart, grounded decision.",
            concreteExamples = listOf(
                "Sending a simple check-in text: 'Hey, this week has been heavy—do you have 10 minutes to catch up?'"
            ),
            commonMisconceptions = listOf(
                "Asking for support early is practical maintenance, not a failure of self-reliance."
            ),
            researchTag = "practical_framework",
            researchNote = "Non-clinical boundary guidance. Cairn cannot diagnose conditions or provide emergency crisis intervention.",
            appliedChallengePrompt = "Write down (privately, outside this quiz) the name of 1–2 people or services you'd contact during a tough week.",
            recallQuestion = "What is a clear sign to move beyond solo self-help tools and seek human or professional support?",
            recallAnswer = "When distress persists across weeks, disrupts daily life/sleep, or feels unsafe or too heavy to carry alone.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_emo_6_a",
                    kind = "choice",
                    prompt = "Which statement describes healthy use of self-development apps alongside real-world support?",
                    options = listOf(
                        "Apps support everyday practice, while persistent distress or safety issues call for trusted human or qualified professional support.",
                        "An app should handle every crisis silently without telling anyone."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Knowing tool boundaries keeps self-development honest and safe.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_emo_6_b",
                    kind = "open_reflection",
                    prompt = "What small signal tells you it's time to reach out instead of pushing through solo?",
                    contextHint = "Private local reflection—never scored or uploaded.",
                    explanation = "Deciding early lowers hesitation when tough weeks arrive.",
                    researchTag = "personal_exercise",
                    isNonGradedReflection = true
                )
            ),
            relatedLessonIds = listOf("pd_social_6"),
            crossDomainNote = "Pairs with Support Lines & Grounding (Domain B)."
        ),
        LearningLessonSpec(
            id = "pd_emo_7",
            domainId = "dom_emotion",
            pathwayId = "path_emotion",
            stageId = "st_emotion_2",
            moduleId = "mod_emotion_2",
            orderIndex = 7,
            title = "Everyday Frustration & Communicating Emotional Needs",
            summary = "Translate everyday irritation or tension into clear, non-blaming requests without suppressing feelings or exploding.",
            estimatedMinutes = 7,
            difficultyRank = 6,
            sourceValidationStatus = "framework",
            prerequisiteLessonIds = listOf("pd_emo_3"),
            competencyIds = listOf("comp_emo_labeling", "comp_emo_pause"),
            learningObjectives = listOf(
                "Separate an emotional signal from a blaming accusation.",
                "Formulate one simple request expressing what would genuinely help."
            ),
            whyItMatters = "Unspoken frustration quietly builds friction, while blunt venting often puts the other person on defense.",
            coreExplanation = "Everyday emotional clarity uses a grounded three-part check: (1) observable situation, (2) specific feeling or strain, (3) one doable request. Saying 'When plans shift late, I feel stretched—could we confirm changes by 4pm when possible?' gives others actionable clarity instead of a vague criticism. Strictly an everyday communication & wellbeing skill—not clinical counseling.",
            concreteExamples = listOf(
                "Blame: 'You never respect my evenings.' Clear need: 'I'm pretty drained after 7pm—could we move this check-in to tomorrow morning?'"
            ),
            commonMisconceptions = listOf(
                "Communicating a need does not guarantee the other person says yes; it simply starts an honest conversation."
            ),
            researchTag = "practical_framework",
            researchNote = "Non-clinical everyday communication & emotional-skill guidance only; never a substitute for professional mental health care.",
            appliedChallengePrompt = "Next time mild frustration pops up, draft one calm sentence naming situation + feeling + request.",
            recallQuestion = "What three parts help communicate an everyday emotional need without blaming?",
            recallAnswer = "The observable situation, the specific feeling or strain, and one concrete doable request.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_emo_7_a",
                    kind = "rewrite_prompt",
                    prompt = "Rewrite this complaint as a calm situation + feeling + request: 'You always drop urgent tasks on me at the last minute!'",
                    requiredSignals = listOf("feel", "stretched", "overwhelmed", "could", "would", "can we", "headsup", "heads up", "earlier", "notice"),
                    rubricCriteria = listOf("Replaces global accusation with specific context", "Includes a doable request"),
                    explanation = "Specific requests lower defensiveness and make cooperation realistic.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_emo_7_b",
                    kind = "choice",
                    prompt = "If someone still cannot meet your request after you ask clearly, what is a grounded next move?",
                    options = listOf(
                        "Explore a realistic compromise or boundary while respecting both sides' constraints.",
                        "Conclude you should never express needs again."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Healthy communication pairs honest expression with collaborative problem-solving.",
                    researchTag = "practical_framework"
                )
            ),
            relatedLessonIds = listOf("pd_comm_3"),
            crossDomainNote = "Connects directly to Calm Boundaries (Domain C)."
        ),
        LearningLessonSpec(
            id = "pd_emo_8",
            domainId = "dom_emotion",
            pathwayId = "path_emotion",
            stageId = "st_emotion_3",
            moduleId = "mod_emotion_3",
            orderIndex = 8,
            title = "Healthy Routines & Limits of Brain Shortcuts",
            summary = "Optional non-clinical enrichment on separating realistic everyday recovery habits from hyped neuroscience claims.",
            estimatedMinutes = 7,
            difficultyRank = 6,
            isOptional = true,
            sourceValidationStatus = "framework",
            prerequisiteLessonIds = listOf("pd_emo_5"),
            competencyIds = listOf("comp_emo_recovery"),
            learningObjectives = listOf(
                "Favor steady basics (rest, movement, connection, reflection) over miracle neuro-hack claims.",
                "Recognize when wellness marketing overstates medical or brain-science evidence."
            ),
            whyItMatters = "Calm skepticism protects you from guilt and spending energy on exaggerated quick-fix promises.",
            coreExplanation = "Everyday wellbeing tends to be supported by unglamorous fundamentals: enough sleep, regular breaks, gentle physical movement, realistic workloads, and supportive human contact. Be cautious with bold claims promising a 30-second 'dopamine reset' or permanent emotional rewiring—simple educational routines help everyday regulation, never cure medical conditions.",
            concreteExamples = listOf(
                "Swapping a late-night 'productivity brain hack' reel for an actual 20-minute earlier wind-down."
            ),
            commonMisconceptions = listOf(
                "No short breathing tip or app exercise treats clinical conditions—seek qualified healthcare professionals for persistent symptoms."
            ),
            researchTag = "practical_framework",
            researchNote = "Strictly educational and non-clinical. Zero medical claims, diagnosis, or treatment advice.",
            appliedChallengePrompt = "Choose one simple restorative basic (sleep, short walk, screen break, or friend check-in) over a flashy hack this week.",
            recallQuestion = "What is a healthy skepticism check for bold online 'brain hack' wellness promises?",
            recallAnswer = "Check whether it promises instant universal cures without evidence, and compare it against steady non-clinical basics and qualified care.",
            exercises = listOf(
                LearningExerciseSpec(
                    id = "ex_emo_8_a",
                    kind = "evidence_check",
                    prompt = "An online ad promises a 60-second trick that 'permanently rewires your brain and eliminates all stress forever.' How should you treat it?",
                    options = listOf(
                        "With healthy skepticism—everyday stress regulation relies on steady routines and real support, not instant permanent cures.",
                        "Treat it as verified medical treatment replacing professional care."
                    ),
                    correctOptionIndex = 0,
                    explanation = "Honest expectations keep wellbeing tools grounded, practical, and safe.",
                    researchTag = "practical_framework"
                ),
                LearningExerciseSpec(
                    id = "ex_emo_8_b",
                    kind = "open_reflection",
                    prompt = "Which simple everyday recovery basic tends to help you most on a busy week?",
                    contextHint = "Private local reflection—never scored or uploaded.",
                    explanation = "Noticing what actually helps beats chasing trendy hacks.",
                    researchTag = "personal_exercise",
                    isNonGradedReflection = true
                )
            ),
            relatedLessonIds = listOf("pd_psych_6", "pd_emo_6"),
            crossDomainNote = "Optional non-clinical enrichment connecting back to Popular Claims (Domain A)."
        )
    )

    val SCENARIOS: List<LearningScenarioSpec> get() = PersonalDevelopmentScenariosCatalog.SCENARIOS

    private val domainsByIdCache: Map<String, LearningDomainSpec> by lazy {
        DOMAINS.associateBy { it.id }
    }
    private val pathwaysByIdCache: Map<String, LearningPathwaySpec> by lazy {
        PATHWAYS.associateBy { it.id }
    }
    private val pathwaysByDomainCache: Map<String, LearningPathwaySpec> by lazy {
        PATHWAYS.associateBy { it.domainId }
    }
    private val stagesByIdCache: Map<String, LearningStageSpec> by lazy {
        PATHWAYS.flatMap { it.stages }.associateBy { it.id }
    }
    private val modulesByIdCache: Map<String, LearningModuleSpec> by lazy {
        MODULES.associateBy { it.id }
    }
    private val lessonsByIdCache: Map<String, LearningLessonSpec> by lazy {
        LESSONS.associateBy { it.id }
    }
    private val lessonsByDomainCache: Map<String, List<LearningLessonSpec>> by lazy {
        LESSONS.groupBy { it.domainId }.mapValues { (_, list) -> list.sortedBy { it.orderIndex } }
    }
    private val lessonsByModuleCache: Map<String, List<LearningLessonSpec>> by lazy {
        LESSONS.groupBy { it.moduleId }.mapValues { (_, list) -> list.sortedBy { it.orderIndex } }
    }
    private val lessonsByCompetencyCache: Map<String, List<LearningLessonSpec>> by lazy {
        val map = mutableMapOf<String, MutableList<LearningLessonSpec>>()
        LESSONS.forEach { lesson ->
            lesson.competencyIds.forEach { compId ->
                map.getOrPut(compId) { mutableListOf() }.add(lesson)
            }
        }
        map.mapValues { (_, list) -> list.sortedBy { it.orderIndex } }
    }
    private val competenciesByIdCache: Map<String, LearningCompetencySpec> by lazy {
        DOMAINS.flatMap { it.competencies }.associateBy { it.id }
    }
    private val scenariosByIdCache: Map<String, LearningScenarioSpec> by lazy {
        SCENARIOS.associateBy { it.id }
    }
    private val scenariosByDomainCache: Map<String, List<LearningScenarioSpec>> by lazy {
        SCENARIOS.groupBy { it.domainId }.mapValues { (_, list) -> list.sortedBy { it.difficultyRank } }
    }
    private val scenariosByCompetencyCache: Map<String, List<LearningScenarioSpec>> by lazy {
        val map = mutableMapOf<String, MutableList<LearningScenarioSpec>>()
        SCENARIOS.forEach { sc ->
            sc.competencyIds.forEach { compId ->
                map.getOrPut(compId) { mutableListOf() }.add(sc)
            }
        }
        map.mapValues { (_, list) -> list.sortedBy { it.difficultyRank } }
    }
    private val crossLinksByDomainCache: Map<String, List<LearningCrossDomainLink>> by lazy {
        DOMAINS.associate { it.id to it.crossDomainLinks }
    }

    fun domainById(id: String?): LearningDomainSpec? = id?.let { domainsByIdCache[it] }
    fun pathwayById(id: String?): LearningPathwaySpec? = id?.let { pathwaysByIdCache[it] }
    fun stageById(id: String?): LearningStageSpec? = id?.let { stagesByIdCache[it] }
    fun moduleById(id: String?): LearningModuleSpec? = id?.let { modulesByIdCache[it] }
    fun lessonById(id: String?): LearningLessonSpec? = id?.let { lessonsByIdCache[it] }
    fun competencyById(id: String?): LearningCompetencySpec? = id?.let { competenciesByIdCache[it] }
    fun scenarioById(id: String?): LearningScenarioSpec? = id?.let { scenariosByIdCache[it] }

    fun pathwayForDomain(domainId: String): LearningPathwaySpec? = pathwaysByDomainCache[domainId]

    fun lessonsForDomain(domainId: String): List<LearningLessonSpec> =
        lessonsByDomainCache[domainId].orEmpty()

    fun lessonsForModule(moduleId: String): List<LearningLessonSpec> =
        lessonsByModuleCache[moduleId].orEmpty()

    fun lessonsForCompetency(competencyId: String): List<LearningLessonSpec> =
        lessonsByCompetencyCache[competencyId].orEmpty()

    fun scenariosForDomain(domainId: String): List<LearningScenarioSpec> =
        scenariosByDomainCache[domainId].orEmpty()

    fun scenariosForCompetency(competencyId: String): List<LearningScenarioSpec> =
        scenariosByCompetencyCache[competencyId].orEmpty()

    fun crossLinksForDomain(domainId: String): List<LearningCrossDomainLink> =
        crossLinksByDomainCache[domainId].orEmpty()

    fun orderedLessons(): List<LearningLessonSpec> = LESSONS

    private val VALID_SOURCE_STATUSES: Set<String> = setOf(
        "validated_concept",
        "framework",
        "needs_research_validation"
    )
    private val CHOICE_EXERCISE_KINDS: Set<String> = setOf(
        "choice",
        "scenario_analysis",
        "evidence_check",
        "fallacy_spot",
        "argument_evaluation"
    )

    fun validateCurriculumIntegrity(): List<String> {
        val errors = mutableListOf<String>()

        fun checkUnique(kind: String, ids: List<String>) {
            val seen = mutableSetOf<String>()
            ids.forEach { id ->
                if (id.isBlank()) errors += "$kind has blank ID"
                else if (!seen.add(id)) errors += "Duplicate $kind ID: $id"
            }
        }

        checkUnique("domain", DOMAINS.map { it.id })
        checkUnique("pathway", PATHWAYS.map { it.id })
        checkUnique("stage", PATHWAYS.flatMap { p -> p.stages.map { it.id } })
        checkUnique("module", MODULES.map { it.id })
        checkUnique("lesson", LESSONS.map { it.id })
        checkUnique("exercise", LESSONS.flatMap { l -> l.exercises.map { it.id } })
        checkUnique("competency", DOMAINS.flatMap { d -> d.competencies.map { it.id } })
        checkUnique("scenario", SCENARIOS.map { it.id })

        // Domain F must preserve explicit non-clinical disclaimer
        val emotionDomain = domainById("dom_emotion")
        if (emotionDomain == null || emotionDomain.nonClinicalDisclaimer.isNullOrBlank()) {
            errors += "Domain F (dom_emotion) must carry an explicit nonClinicalDisclaimer"
        }

        // Cross-domain link validity + educational reasons + 3-color DFS cycle detection
        val domainIds = domainsByIdCache.keys
        DOMAINS.forEach { d ->
            d.relatedDomainIds.forEach { target ->
                if (target !in domainIds) errors += "Domain ${d.id} links to unknown relatedDomainId $target"
            }
            d.crossDomainLinks.forEach { link ->
                if (link.targetDomainId !in domainIds) {
                    errors += "Domain ${d.id} crossDomainLink references unknown targetDomainId ${link.targetDomainId}"
                }
                if (link.targetLessonId != null && link.targetLessonId !in lessonsByIdCache) {
                    errors += "Domain ${d.id} crossDomainLink references unknown targetLessonId ${link.targetLessonId}"
                }
                if (link.educationalReason.isBlank()) {
                    errors += "Domain ${d.id} crossDomainLink to ${link.targetDomainId} missing educationalReason"
                }
            }
        }
        detectGraphCycles(
            nodes = DOMAINS.map { it.id },
            neighbors = { id ->
                val dom = domainById(id)
                (dom?.relatedDomainIds.orEmpty() + dom?.crossDomainLinks.orEmpty().map { it.targetDomainId }).distinct()
            }
        ).forEach { cycleNode -> errors += "Cycle detected in cross-domain links involving $cycleNode" }

        // Pathways & modules reference integrity
        PATHWAYS.forEach { p ->
            if (p.domainId !in domainIds) errors += "Pathway ${p.id} references unknown domainId ${p.domainId}"
            p.stages.forEach { s ->
                s.moduleIds.forEach { mid ->
                    if (mid !in modulesByIdCache) errors += "Stage ${s.id} references unknown moduleId $mid"
                }
            }
        }
        MODULES.forEach { m ->
            if (m.pathwayId !in pathwaysByIdCache) errors += "Module ${m.id} references unknown pathwayId ${m.pathwayId}"
            if (m.stageId !in stagesByIdCache) errors += "Module ${m.id} references unknown stageId ${m.stageId}"
            m.prerequisiteModuleIds.forEach { pm ->
                if (pm !in modulesByIdCache) errors += "Module ${m.id} references unknown prerequisiteModuleId $pm"
            }
            m.lessonIds.forEach { lid ->
                if (lid !in lessonsByIdCache) errors += "Module ${m.id} references unknown lessonId $lid"
            }
        }

        // Lesson reference, completeness, provenance, difficulty ordering, Phase 4 link check
        val validEnglishScenarios = EnglishFlagshipCurriculumCatalog.CONVERSATION_SCENARIOS.map { it.id }.toSet()
        LESSONS.forEach { l ->
            if (l.domainId !in domainIds) errors += "Lesson ${l.id} has unknown domainId ${l.domainId}"
            if (l.pathwayId !in pathwaysByIdCache) errors += "Lesson ${l.id} has unknown pathwayId ${l.pathwayId}"
            if (l.stageId !in stagesByIdCache) errors += "Lesson ${l.id} has unknown stageId ${l.stageId}"
            if (l.moduleId !in modulesByIdCache) errors += "Lesson ${l.id} has unknown moduleId ${l.moduleId}"
            if (l.learningObjectives.isEmpty()) errors += "Lesson ${l.id} missing learningObjectives"
            if (l.coreExplanation.isBlank()) errors += "Lesson ${l.id} missing coreExplanation"
            if (l.whyItMatters.isBlank()) errors += "Lesson ${l.id} missing whyItMatters"
            if (l.researchTag !in RESEARCH_TAGS) errors += "Lesson ${l.id} invalid researchTag ${l.researchTag}"
            if (l.sourceValidationStatus !in VALID_SOURCE_STATUSES) {
                errors += "Lesson ${l.id} invalid sourceValidationStatus ${l.sourceValidationStatus}"
            }
            if (l.researchNote.isBlank()) errors += "Lesson ${l.id} missing researchNote"
            if (l.exercises.isEmpty()) errors += "Lesson ${l.id} missing exercises"
            l.competencyIds.forEach { cid ->
                if (cid !in competenciesByIdCache) errors += "Lesson ${l.id} unknown competencyId $cid"
            }
            l.prerequisiteLessonIds.forEach { pid ->
                if (pid !in lessonsByIdCache) errors += "Lesson ${l.id} unknown prerequisiteLessonId $pid"
            }
            l.relatedLessonIds.forEach { rid ->
                if (rid !in lessonsByIdCache) errors += "Lesson ${l.id} unknown relatedLessonId $rid"
            }
            if (l.englishStudioScenarioId != null && l.englishStudioScenarioId !in validEnglishScenarios) {
                errors += "Lesson ${l.id} references unknown Phase 4 English scenario ${l.englishStudioScenarioId}"
            }
            l.exercises.forEach { ex ->
                if (ex.prompt.isBlank()) errors += "Exercise ${ex.id} missing prompt"
                if (ex.researchTag !in RESEARCH_TAGS) errors += "Exercise ${ex.id} invalid researchTag ${ex.researchTag}"
                if (ex.explanation.isBlank()) errors += "Exercise ${ex.id} missing explanation"
                if (ex.kind in CHOICE_EXERCISE_KINDS && ex.options.size < 2) {
                    errors += "Exercise ${ex.id} requires at least 2 options"
                }
                if (ex.kind in CHOICE_EXERCISE_KINDS && ex.correctOptionIndex !in ex.options.indices) {
                    errors += "Exercise ${ex.id} has out-of-range correctOptionIndex ${ex.correctOptionIndex}"
                }
                if (ex.kind == "argument_evaluation" && ex.argumentPremises.isEmpty()) {
                    errors += "Exercise ${ex.id} (argument_evaluation) missing argumentPremises"
                }
                if (ex.kind == "multi_step" && ex.multiStepPrompts.size < 2) {
                    errors += "Exercise ${ex.id} (multi_step) requires at least 2 multiStepPrompts"
                }
            }
        }

        // Difficulty ordering strictly non-decreasing within each pathway
        PATHWAYS.forEach { p ->
            val pLessons = lessonsForDomain(p.domainId)
            for (i in 1 until pLessons.size) {
                if (pLessons[i].difficultyRank < pLessons[i - 1].difficultyRank) {
                    errors += "Difficulty regression in pathway ${p.id}: ${pLessons[i - 1].id} -> ${pLessons[i].id}"
                }
            }
        }

        // Lesson prerequisite DAG cycle detection (3-color DFS)
        detectGraphCycles(
            nodes = LESSONS.map { it.id },
            neighbors = { id -> lessonById(id)?.prerequisiteLessonIds.orEmpty() }
        ).forEach { cycleNode -> errors += "Cycle detected in lesson prerequisites involving $cycleNode" }

        // Reachability check: every lesson in a module belongs to a stage in a pathway
        val reachableLessons = PATHWAYS.flatMap { it.stages }
            .flatMap { it.moduleIds }
            .mapNotNull { moduleById(it) }
            .flatMap { it.lessonIds }
            .toSet()
        LESSONS.forEach { l ->
            if (l.id !in reachableLessons) errors += "Unreachable lesson ${l.id} not attached to any pathway stage/module"
        }

        // Scenarios integrity, learning metadata & dead-end check
        SCENARIOS.forEach { sc ->
            if (sc.domainId !in domainIds) errors += "Scenario ${sc.id} unknown domainId ${sc.domainId}"
            if (sc.pathwayId !in pathwaysByIdCache) errors += "Scenario ${sc.id} unknown pathwayId ${sc.pathwayId}"
            if (sc.learningObjective.isBlank()) errors += "Scenario ${sc.id} missing learningObjective"
            if (sc.transferableLesson.isBlank()) errors += "Scenario ${sc.id} missing transferableLesson"
            if (sc.evaluationCriteria.isEmpty()) errors += "Scenario ${sc.id} missing evaluationCriteria"
            if (sc.turns.isEmpty()) errors += "Scenario ${sc.id} has no turns"
            val turnIds = sc.turns.map { it.id }.toSet()
            if (turnIds.size != sc.turns.size) errors += "Scenario ${sc.id} has duplicate turn IDs"
            sc.turns.forEach { t ->
                if (t.options.isEmpty()) errors += "Scenario ${sc.id} turn ${t.id} has no options"
                t.options.forEach { opt ->
                    if (opt.nextTurnId != null && opt.nextTurnId !in turnIds) {
                        errors += "Scenario ${sc.id} turn ${t.id} option ${opt.id} points to unknown turn ${opt.nextTurnId}"
                    }
                }
            }
        }

        return errors
    }

    /** Exposed for unit tests to verify cycle detection catches defective graphs directly. */
    fun detectGraphCycles(
        nodes: List<String>,
        neighbors: (String) -> List<String>
    ): List<String> {
        val color = mutableMapOf<String, Int>() // 0 = unvisited, 1 = visiting, 2 = done
        val cycles = mutableListOf<String>()

        fun dfs(node: String) {
            color[node] = 1
            for (next in neighbors(node)) {
                when (color[next] ?: 0) {
                    1 -> if (next !in cycles) cycles += next
                    0 -> dfs(next)
                }
            }
            color[node] = 2
        }

        for (n in nodes) {
            if ((color[n] ?: 0) == 0) dfs(n)
        }
        return cycles
    }
}
