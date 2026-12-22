package com.selfcarehero.nativeapp.domain

/**
 * 12 multi-turn applied scenarios spanning Domains A–F.
 * Every scenario honors multiple valid alternative strategies (no brittle single-script grading),
 * uses honest illustrative framing, and teaches ethical autonomy protection in Domain B.
 */
object PersonalDevelopmentScenariosCatalog {

    val SCENARIOS: List<LearningScenarioSpec> = listOf(
        // ==================== DOMAIN A ====================
        LearningScenarioSpec(
            id = "pds_psych_label_check",
            domainId = "dom_psych",
            pathwayId = "path_psych",
            title = "Short Reply Without Spiral",
            subtitle = "Separate observable fact from quick assumptions after a terse message.",
            difficultyRank = 1,
            learningObjective = "Separate an ambiguous message from automatic rejection stories before reacting.",
            relevantInformation = "A peer answered briefly and asked to talk tomorrow; they have not stated a verdict.",
            decisionOpportunity = "Choose whether to pause and check facts, politely ask for prep context, or jump straight to assuming failure.",
            evaluationCriteria = listOf("Distinguishes observable fact from interpretation", "Leaves room for benign explanations", "Updates calmly when new context arrives"),
            transferableLesson = "Short or delayed replies are incomplete data—verify context before writing the ending.",
            ethicalFraming = "Self-observation scenario; encourages checking facts over mind-reading.",
            competencyIds = listOf("comp_psych_triggers", "comp_psych_memory_bias"),
            linkedLessonIds = listOf("pd_psych_1", "pd_psych_3"),
            turns = listOf(
                LearningScenarioTurnSpec(
                    id = "t1",
                    prompt = "You shared an idea you worked hard on. A peer replies only: 'Not sure yet. Let's talk tomorrow.'",
                    contextNote = "Notice your first pull before answering.",
                    options = listOf(
                        LearningScenarioOptionSpec(
                            id = "o1",
                            label = "Name event vs interpretation first",
                            responseMove = "Fact: they want to discuss tomorrow. Alternative: maybe they need time or more context.",
                            quality = "strong",
                            rationale = "Separating facts from assumptions keeps judgment steady and curious.",
                            nextTurnId = "t2"
                        ),
                        LearningScenarioOptionSpec(
                            id = "o2",
                            label = "Ask briefly for preparation context",
                            responseMove = "'Sure—is there a specific question I should prepare thoughts on for tomorrow?'",
                            quality = "valid_alternative",
                            isValidAlternative = true,
                            rationale = "Valid alternative: politely checks real info instead of guessing overnight.",
                            nextTurnId = "t2"
                        ),
                        LearningScenarioOptionSpec(
                            id = "o3",
                            label = "Assume rejection immediately",
                            responseMove = "'They clearly hated it—I shouldn't share ideas again.'",
                            quality = "weak",
                            rationale = "Treats an ambiguous message as a settled verdict and shuts down learning.",
                            nextTurnId = "t2"
                        )
                    )
                ),
                LearningScenarioTurnSpec(
                    id = "t2",
                    prompt = "Next morning you hear they hadn't opened the appendix yet. What closes the loop cleanly?",
                    contextNote = "Final turn.",
                    options = listOf(
                        LearningScenarioOptionSpec(
                            id = "o4",
                            label = "Walk through key points calmly & note the lesson",
                            responseMove = "Share the 2-sentence summary and note that short texts rarely mean rejection.",
                            quality = "strong",
                            rationale = "Updates your belief with real data and strengthens future pause habits."
                        ),
                        LearningScenarioOptionSpec(
                            id = "o5",
                            label = "Lead with the headline next time",
                            responseMove = "Share the core outcome right above the link so busy readers grasp context faster.",
                            quality = "valid_alternative",
                            isValidAlternative = true,
                            rationale = "Valid alternative: fixes the communication bottleneck rather than dwelling on the scare."
                        )
                    )
                )
            )
        ),
        LearningScenarioSpec(
            id = "pds_psych_pop_claim",
            domainId = "dom_psych",
            pathwayId = "path_psych",
            title = "Evaluating a Viral Psychology Video",
            subtitle = "Test a bold personality label before treating it as permanent truth.",
            difficultyRank = 3,
            learningObjective = "Evaluate bold personality labels carefully before turning them into permanent limits.",
            relevantInformation = "A viral clip claims one morning preference proves permanent leadership unsuitability without showing who was studied.",
            decisionOpportunity = "Decide how much weight to give a sweeping claim and how to frame it honestly to a friend.",
            evaluationCriteria = listOf("Checks definitions and overgeneralization", "Uses real personal observation over rigid boxes", "Communicates nuance respectfully"),
            transferableLesson = "Confident delivery is not proof—test broad psychological labels against actual context and exceptions.",
            ethicalFraming = "Encourages nuanced curiosity over rigid self-labeling.",
            competencyIds = listOf("comp_psych_evidence_limits", "comp_psych_curiosity"),
            linkedLessonIds = listOf("pd_psych_4", "pd_psych_6"),
            turns = listOf(
                LearningScenarioTurnSpec(
                    id = "t1",
                    prompt = "A viral clip says: 'If you prefer quiet mornings, science proves you're permanently unsuited to leadership.'",
                    contextNote = "How do you weigh this claim?",
                    options = listOf(
                        LearningScenarioOptionSpec(
                            id = "o1",
                            label = "Question the universal jump",
                            responseMove = "Check what 'leadership' means, who was studied, and whether quiet traits can also excel.",
                            quality = "strong",
                            rationale = "Catches overgeneralization and hidden definitions quickly.",
                            nextTurnId = "t2"
                        ),
                        LearningScenarioOptionSpec(
                            id = "o2",
                            label = "Treat it as a loose observation only",
                            responseMove = "Test which leadership contexts energize me instead of accepting a fixed box.",
                            quality = "valid_alternative",
                            isValidAlternative = true,
                            rationale = "Valid alternative: uses real personal observation over sweeping headlines.",
                            nextTurnId = "t2"
                        ),
                        LearningScenarioOptionSpec(
                            id = "o3",
                            label = "Accept the label as destiny",
                            responseMove = "Drop all leadership opportunities permanently because the clip sounded confident.",
                            quality = "weak",
                            rationale = "Hands major life choices to an unverified generalization.",
                            nextTurnId = "t2"
                        )
                    )
                ),
                LearningScenarioTurnSpec(
                    id = "t2",
                    prompt = "A friend asks if they should share the clip as 'proven science.' What do you say?",
                    contextNote = "Final turn.",
                    options = listOf(
                        LearningScenarioOptionSpec(
                            id = "o4",
                            label = "Encourage honest framing",
                            responseMove = "'Interesting opinion, though it skips nuance—I'd frame it as a personal take, not settled science.'",
                            quality = "strong",
                            rationale = "Protects epistemic honesty without sounding condescending."
                        ),
                        LearningScenarioOptionSpec(
                            id = "o5",
                            label = "Offer a concrete counter-example",
                            responseMove = "'Listening carefully and calm decisions are huge leadership strengths too.'",
                            quality = "valid_alternative",
                            isValidAlternative = true,
                            rationale = "Valid alternative: disproves absolute wording cleanly with real-world contrast."
                        )
                    )
                )
            )
        ),

        // ==================== DOMAIN B ====================
        LearningScenarioSpec(
            id = "pds_social_pressure_defense",
            domainId = "dom_social",
            pathwayId = "path_social",
            title = "Recognizing Urgency & Guilt Pressure",
            subtitle = "Protect autonomy and consent calmly when pushed for an instant yes.",
            difficultyRank = 2,
            learningObjective = "Slow down urgent, guilt-based pressure to protect autonomous consent calmly.",
            relevantInformation = "A request asks for an immediate yes while implying reluctance would be selfish.",
            decisionOpportunity = "Respond without harsh escalation or rushed self-erasure, keeping time to decide freely.",
            evaluationCriteria = listOf("Pauses artificial urgency", "States a calm boundary without over-apologizing", "Checks facts independently"),
            transferableLesson = "Legitimate requests can survive a calm pause to think and check your real capacity.",
            ethicalFraming = "Defensive autonomy & consent scenario—never teaches exploitation.",
            competencyIds = listOf("comp_social_autonomy"),
            linkedLessonIds = listOf("pd_social_5", "pd_social_6"),
            turns = listOf(
                LearningScenarioTurnSpec(
                    id = "t1",
                    prompt = "An acquaintance urges you to lend a large sum right now: 'If you really trusted me, you wouldn't pause to check your budget.'",
                    contextNote = "Artificial urgency + loyalty hook.",
                    options = listOf(
                        LearningScenarioOptionSpec(
                            id = "o1",
                            label = "Slow the clock neutrally",
                            responseMove = "'I never make financial decisions on the spot. I'll review my budget and reply tomorrow.'",
                            quality = "strong",
                            rationale = "Holds your boundary cleanly without accusing or escalating.",
                            nextTurnId = "t2"
                        ),
                        LearningScenarioOptionSpec(
                            id = "o2",
                            label = "State a clear firm no immediately",
                            responseMove = "'I care about our friendship, and I'm not able to lend that amount.'",
                            quality = "valid_alternative",
                            isValidAlternative = true,
                            rationale = "Valid alternative: clear direct refusal when you already know your limit.",
                            nextTurnId = "t2"
                        ),
                        LearningScenarioOptionSpec(
                            id = "o3",
                            label = "Comply fast to prove loyalty",
                            responseMove = "Transfer money immediately despite doubting your budget.",
                            quality = "risky",
                            rationale = "Lets guilt override informed consent and financial safety.",
                            nextTurnId = "t2"
                        )
                    )
                ),
                LearningScenarioTurnSpec(
                    id = "t2",
                    prompt = "They push again: 'You're making a big deal out of nothing.' How do you close calmly?",
                    contextNote = "Final turn.",
                    options = listOf(
                        LearningScenarioOptionSpec(
                            id = "o4",
                            label = "Repeat the boundary briefly without debating intent",
                            responseMove = "'I hear you're frustrated, and my answer stays the same—I'll stick to my plan.'",
                            quality = "strong",
                            rationale = "Calm repetition prevents being dragged into circular guilt debates."
                        ),
                        LearningScenarioOptionSpec(
                            id = "o5",
                            label = "Offer a non-financial help alternative only if comfortable",
                            responseMove = "'I can't lend money, though I'm glad to help brainstorm options tomorrow.'",
                            quality = "valid_alternative",
                            isValidAlternative = true,
                            rationale = "Valid alternative: keeps care visible without compromising the hard boundary."
                        )
                    )
                )
            )
        ),
        LearningScenarioSpec(
            id = "pds_social_incentive_clash",
            domainId = "dom_social",
            pathwayId = "path_social",
            title = "Repairing Misaligned Incentives",
            subtitle = "Turn a recurring handoff clash into a clear mutual agreement.",
            difficultyRank = 3,
            learningObjective = "Uncover underlying incentives and constraints on both sides of a practical disagreement.",
            relevantInformation = "Both parties sound stuck on opposite surface positions with hidden schedule or risk constraints.",
            decisionOpportunity = "Ask about core priorities and propose workable trade-offs rather than forcing one winner.",
            evaluationCriteria = listOf("Separates positions from underlying interests", "Names real constraints clearly", "Offers balanced options"),
            transferableLesson = "Understanding the other side's incentive opens options that pushing harder rarely finds.",
            ethicalFraming = "Interest-based collaboration respecting both sides' constraints.",
            competencyIds = listOf("comp_social_incentives", "comp_social_conflict"),
            linkedLessonIds = listOf("pd_social_1", "pd_social_4"),
            turns = listOf(
                LearningScenarioTurnSpec(
                    id = "t1",
                    prompt = "One team wants rapid changes while your team is blamed for every bug. Tensions spike in the weekly meeting.",
                    contextNote = "Notice the structural incentive clash.",
                    options = listOf(
                        LearningScenarioOptionSpec(
                            id = "o1",
                            label = "Surface both incentives neutrally",
                            responseMove = "'We're aiming for speed and reliability—let's define a clear trade-off for fast launches.'",
                            quality = "strong",
                            rationale = "Replaces personal blame with shared system clarity.",
                            nextTurnId = "t2"
                        ),
                        LearningScenarioOptionSpec(
                            id = "o2",
                            label = "Propose a small pilot buffer",
                            responseMove = "'Could we ship behind a quick check with 1 day of QA before opening to everyone?'",
                            quality = "valid_alternative",
                            isValidAlternative = true,
                            rationale = "Valid alternative: introduces a concrete experiment both metrics can live with.",
                            nextTurnId = "t2"
                        ),
                        LearningScenarioOptionSpec(
                            id = "o3",
                            label = "Blame the other team's attitude",
                            responseMove = "'You never care about quality—we refuse every rush request.'",
                            quality = "weak",
                            rationale = "Hardens positions and hides the structural incentive mismatch.",
                            nextTurnId = "t2"
                        )
                    )
                ),
                LearningScenarioTurnSpec(
                    id = "t2",
                    prompt = "How do you prevent the agreement from slipping next week?",
                    contextNote = "Final turn.",
                    options = listOf(
                        LearningScenarioOptionSpec(
                            id = "o4",
                            label = "Write a 2-line mutual expectation summary",
                            responseMove = "Confirm the agreed timeline, scope trade-off, and check-in owner briefly in writing.",
                            quality = "strong",
                            rationale = "Written clarity prevents moving goalposts and builds reliable trust."
                        ),
                        LearningScenarioOptionSpec(
                            id = "o5",
                            label = "Schedule a 5-minute retrospective after the first launch",
                            responseMove = "Review real outcomes together next week and adjust the rule using evidence.",
                            quality = "valid_alternative",
                            isValidAlternative = true,
                            rationale = "Valid alternative: treats the new agreement as a measurable experiment."
                        )
                    )
                )
            )
        ),

        // ==================== DOMAIN C ====================
        LearningScenarioSpec(
            id = "pds_comm_listen_first",
            domainId = "dom_comm",
            pathwayId = "path_comm",
            title = "Listening Before Fixing",
            subtitle = "Support a frustrated colleague without rushing in with unwanted fixes.",
            difficultyRank = 1,
            learningObjective = "Verify understanding through reflection before jumping into advice or fixes.",
            relevantInformation = "Someone shares frustration about a messy week and has not asked for a solution yet.",
            decisionOpportunity = "Choose whether to reflect their main concern, ask how they want support, or rush to fix it.",
            evaluationCriteria = listOf("Reflects content before advising", "Checks what kind of support is welcome", "Keeps tone warm and concise"),
            transferableLesson = "People usually feel clearer after being accurately heard than after receiving premature advice.",
            ethicalFraming = "Interpersonal communication skill applicable in any language.",
            competencyIds = listOf("comp_comm_listening"),
            linkedLessonIds = listOf("pd_comm_1"),
            turns = listOf(
                LearningScenarioTurnSpec(
                    id = "t1",
                    prompt = "A friend sighs: 'Every time I start a new routine, I collapse by Wednesday and feel useless.'",
                    contextNote = "Avoid jumping straight to lectures.",
                    options = listOf(
                        LearningScenarioOptionSpec(
                            id = "o1",
                            label = "Reflect & ask preference",
                            responseMove = "'That sounds really discouraging when you keep trying. Do you want to vent or brainstorm one tweak together?'",
                            quality = "strong",
                            rationale = "Honors their experience and puts them in charge of the next step.",
                            nextTurnId = "t2"
                        ),
                        LearningScenarioOptionSpec(
                            id = "o2",
                            label = "Validate briefly with curiosity",
                            responseMove = "'Wednesday keeps tripping you up—what usually changes around midweek?'",
                            quality = "valid_alternative",
                            isValidAlternative = true,
                            rationale = "Valid alternative: curious open question invites insight without preaching.",
                            nextTurnId = "t2"
                        ),
                        LearningScenarioOptionSpec(
                            id = "o3",
                            label = "Hand over a rigid 10-step lecture",
                            responseMove = "'You just need to wake up at 5 AM and stop complaining.'",
                            quality = "weak",
                            rationale = "Dismisses feelings and triggers defensiveness.",
                            nextTurnId = "t2"
                        )
                    )
                ),
                LearningScenarioTurnSpec(
                    id = "t2",
                    prompt = "They say: 'Honestly, I'd love one tiny idea.' How do you keep it light?",
                    contextNote = "Final turn.",
                    options = listOf(
                        LearningScenarioOptionSpec(
                            id = "o4",
                            label = "Offer 1 small experiment and invite choice",
                            responseMove = "'What about a 2-minute minimum on Wednesdays only, so the day feels doable?'",
                            quality = "strong",
                            rationale = "Brief, concrete, and leaves ownership with your friend."
                        ),
                        LearningScenarioOptionSpec(
                            id = "o5",
                            label = "Ask what felt easiest on Monday/Tuesday",
                            responseMove = "'Let's shrink whatever worked Monday so it still fits a busier midweek.'",
                            quality = "valid_alternative",
                            isValidAlternative = true,
                            rationale = "Valid alternative: builds directly on their own existing evidence."
                        )
                    )
                )
            )
        ),
        LearningScenarioSpec(
            id = "pds_comm_respectful_disagree",
            domainId = "dom_comm",
            pathwayId = "path_comm",
            title = "Disagreeing Without Breaking Trust",
            subtitle = "Hold an honest alternative view when a group leans quickly toward one plan.",
            difficultyRank = 3,
            learningObjective = "Disagree constructively by separating ideas from identity and anchoring shared goals.",
            relevantInformation = "A teammate proposes a shortcut you believe creates risk, while both sides want a smooth launch.",
            decisionOpportunity = "Acknowledge valid intent while raising concrete trade-offs and testing a workable alternative.",
            evaluationCriteria = listOf("Focuses on the idea, not the person", "Names shared goals", "Offers concrete evidence or next check"),
            transferableLesson = "Curiosity plus clear trade-offs keeps disagreement productive instead of defensive.",
            ethicalFraming = "Respectful clarity—pairs smoothly with Phase 4 English Studio 'Disagree Respectfully'.",
            competencyIds = listOf("comp_comm_disagreement", "comp_comm_boundaries"),
            linkedLessonIds = listOf("pd_comm_3", "pd_comm_4"),
            turns = listOf(
                LearningScenarioTurnSpec(
                    id = "t1",
                    prompt = "Everyone agrees to send a major draft out today without proofreading. You see two real errors.",
                    contextNote = "Speak clearly while respecting the shared goal.",
                    options = listOf(
                        LearningScenarioOptionSpec(
                            id = "o1",
                            label = "Shared goal + specific concern + small fix",
                            responseMove = "'I know we want this out fast. I spotted two errors that could confuse readers—could I take 15 minutes to clean them first?'",
                            quality = "strong",
                            rationale = "Combines momentum respect with clear, actionable protection of quality.",
                            nextTurnId = "t2"
                        ),
                        LearningScenarioOptionSpec(
                            id = "o2",
                            label = "Flag exact risk objectively",
                            responseMove = "'Here are the two lines needing a quick check; sending as-is risks follow-up questions.'",
                            quality = "valid_alternative",
                            isValidAlternative = true,
                            rationale = "Valid alternative: concise factual flagging lets the group decide cleanly.",
                            nextTurnId = "t2"
                        ),
                        LearningScenarioOptionSpec(
                            id = "o3",
                            label = "Stay silent to avoid friction",
                            responseMove = "Let the broken draft go out without mentioning the errors.",
                            quality = "weak",
                            rationale = "Trading temporary comfort for avoidable mistakes erodes trust later.",
                            nextTurnId = "t2"
                        )
                    )
                ),
                LearningScenarioTurnSpec(
                    id = "t2",
                    prompt = "The group appreciates the catch and asks to update the draft right now. Final step?",
                    contextNote = "Final turn.",
                    options = listOf(
                        LearningScenarioOptionSpec(
                            id = "o4",
                            label = "Confirm exact ETA & deliver cleanly",
                            responseMove = "'Great—I'll share the cleaned draft in 15 minutes and note the two edits clearly.'",
                            quality = "strong",
                            rationale = "Follows through reliably without taking over the whole meeting."
                        ),
                        LearningScenarioOptionSpec(
                            id = "o5",
                            label = "Suggest adding a quick 2-minute checklist next time",
                            responseMove = "'Next sprint, a 2-minute read-through before sending could prevent last-minute catches.'",
                            quality = "valid_alternative",
                            isValidAlternative = true,
                            rationale = "Valid alternative: converts a one-off catch into a calm system improvement."
                        )
                    )
                )
            )
        ),

        // ==================== DOMAIN D ====================
        LearningScenarioSpec(
            id = "pds_habits_low_energy_week",
            domainId = "dom_habits",
            pathwayId = "path_habits",
            title = "Surviving a Low-Energy Week",
            subtitle = "Adapt routines with scaled minimums instead of collapsing into guilt.",
            difficultyRank = 2,
            learningObjective = "Adapt commitments compassionately during a drained week instead of quitting outright.",
            relevantInformation = "Multiple deadlines and fatigue cut normal practice time sharply.",
            decisionOpportunity = "Pick a sustainable minimum version, preserve rest, and schedule a clean reset.",
            evaluationCriteria = listOf("Avoids all-or-nothing thinking", "Uses a realistic scaled floor", "Treats missed days as feedback"),
            transferableLesson = "Maintaining a tiny steady version on hard weeks protects long-term consistency better than restarting from zero.",
            ethicalFraming = "Compassionate systems approach protecting recovery and continuity.",
            competencyIds = listOf("comp_habits_starting", "comp_habits_recovery"),
            linkedLessonIds = listOf("pd_habits_3", "pd_habits_4", "pd_habits_6"),
            turns = listOf(
                LearningScenarioTurnSpec(
                    id = "t1",
                    prompt = "After three exhausting days, you realize you skipped every 30-minute routine on your list.",
                    contextNote = "Avoid all-or-nothing collapse.",
                    options = listOf(
                        LearningScenarioOptionSpec(
                            id = "o1",
                            label = "Activate 2-minute minimum for one priority",
                            responseMove = "Pick 1 core habit, do its 2-minute version tonight, and let the rest pause guilt-free.",
                            quality = "strong",
                            rationale = "Maintains rhythm safely while respecting real energy.",
                            nextTurnId = "t2"
                        ),
                        LearningScenarioOptionSpec(
                            id = "o2",
                            label = "Prioritize recovery first tonight",
                            responseMove = "Get proper sleep and food tonight, and schedule a tiny morning restart cue.",
                            quality = "valid_alternative",
                            isValidAlternative = true,
                            rationale = "Valid alternative: genuine recovery sets up tomorrow's restart better than forced grinding.",
                            nextTurnId = "t2"
                        ),
                        LearningScenarioOptionSpec(
                            id = "o3",
                            label = "Try cramming 90 minutes to punish yourself",
                            responseMove = "Stay up late doubling all missed tasks.",
                            quality = "weak",
                            rationale = "Deepens sleep debt and trains dread around the habit.",
                            nextTurnId = "t2"
                        )
                    )
                ),
                LearningScenarioTurnSpec(
                    id = "t2",
                    prompt = "Next week starts clearer. What adjustment keeps this smoother?",
                    contextNote = "Final turn.",
                    options = listOf(
                        LearningScenarioOptionSpec(
                            id = "o4",
                            label = "Keep the Minimum explicitly written next to Standard",
                            responseMove = "Pair every habit with a visible 2-minute backup for busy days.",
                            quality = "strong",
                            rationale = "Pre-decided minimums eliminate mid-week shame negotiations."
                        ),
                        LearningScenarioOptionSpec(
                            id = "o5",
                            label = "Review whether the schedule fits real energy peaks",
                            responseMove = "Move the hardest focus habit to your calmest hour instead of late evening.",
                            quality = "valid_alternative",
                            isValidAlternative = true,
                            rationale = "Valid alternative: aligns timing with biological and work reality."
                        )
                    )
                )
            )
        ),
        LearningScenarioSpec(
            id = "pds_habits_focus_slice",
            domainId = "dom_habits",
            pathwayId = "path_habits",
            title = "Unsticking a Vague Project",
            subtitle = "Turn dread and procrastination into a doable 2-minute slice.",
            difficultyRank = 2,
            learningObjective = "Overcome mental friction by slicing an ambiguous task into one observable 2-minute start.",
            relevantInformation = "A broad task sits untouched because the first concrete step feels vague and heavy.",
            decisionOpportunity = "Lower starting friction and shape your immediate environment before waiting for motivation.",
            evaluationCriteria = listOf("Replaces vague goals with tiny physical steps", "Removes obvious distraction friction", "Starts gently"),
            transferableLesson = "Clarity of the very first step often unlocks momentum faster than waiting to feel ready.",
            ethicalFraming = "Practical friction-reduction scenario.",
            competencyIds = listOf("comp_habits_loops", "comp_habits_focus"),
            linkedLessonIds = listOf("pd_habits_2", "pd_habits_5"),
            turns = listOf(
                LearningScenarioTurnSpec(
                    id = "t1",
                    prompt = "'Organize career plan' has sat untouched on your list for 3 weeks. You feel resistance opening it.",
                    contextNote = "Why does it feel heavy?",
                    options = listOf(
                        LearningScenarioOptionSpec(
                            id = "o1",
                            label = "Slice into one concrete 5-minute step",
                            responseMove = "'List 3 skills I enjoyed using this year on a blank note.'",
                            quality = "strong",
                            rationale = "Concrete tiny action dissolves vague ambiguity.",
                            nextTurnId = "t2"
                        ),
                        LearningScenarioOptionSpec(
                            id = "o2",
                            label = "Schedule a protected 15-min block & remove alerts",
                            responseMove = "Mute notifications and commit to sketching rough questions for 15 minutes only.",
                            quality = "valid_alternative",
                            isValidAlternative = true,
                            rationale = "Valid alternative: clear timebox + low distraction makes starting safe.",
                            nextTurnId = "t2"
                        ),
                        LearningScenarioOptionSpec(
                            id = "o3",
                            label = "Copy it to tomorrow's list unchanged",
                            responseMove = "Keep the exact vague phrase for week 4.",
                            quality = "weak",
                            rationale = "Preserves the exact ambiguity that causes stalling.",
                            nextTurnId = "t2"
                        )
                    )
                ),
                LearningScenarioTurnSpec(
                    id = "t2",
                    prompt = "You finish the 5-minute slice and feel clearer. Good next habit?",
                    contextNote = "Final turn.",
                    options = listOf(
                        LearningScenarioOptionSpec(
                            id = "o4",
                            label = "Write tomorrow's exact next physical step before closing",
                            responseMove = "End with one verb-first note: 'Compare 2 target roles for 10 min tomorrow.'",
                            quality = "strong",
                            rationale = "Leaves a warm launchpad so tomorrow avoids starting cold."
                        ),
                        LearningScenarioOptionSpec(
                            id = "o5",
                            label = "Pause proudly & protect momentum",
                            responseMove = "Stop cleanly on time so the task feels rewarding rather than endless.",
                            quality = "valid_alternative",
                            isValidAlternative = true,
                            rationale = "Valid alternative: keeping the stop promise builds trust with yourself."
                        )
                    )
                )
            )
        ),

        // ==================== DOMAIN E ====================
        LearningScenarioSpec(
            id = "pds_crit_headline_audit",
            domainId = "dom_critical",
            pathwayId = "path_critical",
            title = "Auditing a Bold 'Miracle Habit' Claim",
            subtitle = "Check causation, confounders, and replication before rearranging your week.",
            difficultyRank = 2,
            learningObjective = "Audit a dramatic headline for correlation vs causation, sample limits, and primary sourcing.",
            relevantInformation = "A viral headline announces a sweeping cause-and-effect claim without naming study scope or alternatives.",
            decisionOpportunity = "Check primary provenance and alternative explanations before accepting or resharing.",
            evaluationCriteria = listOf("Distinguishes correlation from causation", "Looks for missing sample/source details", "Shares with honest uncertainty"),
            transferableLesson = "Checking one step closer to the primary source catches most exaggerated everyday headlines.",
            ethicalFraming = "Intellectual honesty and evidence literacy.",
            competencyIds = listOf("comp_crit_evidence", "comp_crit_causation"),
            linkedLessonIds = listOf("pd_crit_1", "pd_crit_4", "pd_crit_5"),
            turns = listOf(
                LearningScenarioTurnSpec(
                    id = "t1",
                    prompt = "A blog claims: 'People who drink green tea at 5 AM earn more—start waking at 5 AM to boost income!'",
                    contextNote = "Spot the logical leap.",
                    options = listOf(
                        LearningScenarioOptionSpec(
                            id = "o1",
                            label = "Identify likely confounders",
                            responseMove = "Ask about job schedules, resources, and habits that could influence both income and morning tea.",
                            quality = "strong",
                            rationale = "Directly catches correlation confused with causation.",
                            nextTurnId = "t2"
                        ),
                        LearningScenarioOptionSpec(
                            id = "o2",
                            label = "Check the sample & source limits",
                            responseMove = "Look for whether the claim came from an anecdote, a small survey, or a replicated comparison.",
                            quality = "valid_alternative",
                            isValidAlternative = true,
                            rationale = "Valid alternative: verifies evidence strength before acting.",
                            nextTurnId = "t2"
                        ),
                        LearningScenarioOptionSpec(
                            id = "o3",
                            label = "Set a 5 AM alarm immediately despite working late shifts",
                            responseMove = "Adopt the rule without questioning sleep loss or relevance.",
                            quality = "risky",
                            rationale = "Trades proven rest for an unsubstantiated headline.",
                            nextTurnId = "t2"
                        )
                    )
                ),
                LearningScenarioTurnSpec(
                    id = "t2",
                    prompt = "If you are still curious about waking 20 minutes earlier, what is the rational way to test it?",
                    contextNote = "Final turn.",
                    options = listOf(
                        LearningScenarioOptionSpec(
                            id = "o4",
                            label = "Run a reversible personal trial & track energy",
                            responseMove = "Try 1 week without losing sleep and compare actual focus calmly.",
                            quality = "strong",
                            rationale = "Tests real local value while staying grounded in uncertainty."
                        ),
                        LearningScenarioOptionSpec(
                            id = "o5",
                            label = "Drop the claim and protect current sleep",
                            responseMove = "Prioritize steady sleep since the evidence for the shortcut is weak.",
                            quality = "valid_alternative",
                            isValidAlternative = true,
                            rationale = "Valid alternative: rationally protects known good inputs."
                        )
                    )
                )
            )
        ),
        LearningScenarioSpec(
            id = "pds_crit_tradeoff_choice",
            domainId = "dom_critical",
            pathwayId = "path_critical",
            title = "Weighing a Career/Learning Trade-Off",
            subtitle = "Use reversibility, base rates, and update triggers instead of binary panic.",
            difficultyRank = 4,
            learningObjective = "Compare competing choices using reversibility, core criteria, and update triggers.",
            relevantInformation = "Two realistic options each have upside and trade-offs with incomplete certainty.",
            decisionOpportunity = "Structure criteria clearly, test a small reversible step when possible, and decide when to revisit.",
            evaluationCriteria = listOf("Weighs reversibility and downside risk", "States criteria explicitly", "Includes a calm update trigger"),
            transferableLesson = "Good decisions name their assumptions and update path instead of chasing impossible certainty.",
            ethicalFraming = "Decision support—keeps ownership strictly with the learner.",
            competencyIds = listOf("comp_crit_fallacies", "comp_crit_decisions"),
            linkedLessonIds = listOf("pd_crit_2", "pd_crit_3", "pd_crit_6"),
            turns = listOf(
                LearningScenarioTurnSpec(
                    id = "t1",
                    prompt = "You feel torn: 'Either I quit my job today to study full-time, or I'll never grow.'",
                    contextNote = "Spot the false dilemma.",
                    options = listOf(
                        LearningScenarioOptionSpec(
                            id = "o1",
                            label = "Generate middle reversible options",
                            responseMove = "Compare part-time evening study, reduced hours, or a 3-month savings buffer before deciding.",
                            quality = "strong",
                            rationale = "Breaks the binary trap and reduces irreversible risk.",
                            nextTurnId = "t2"
                        ),
                        LearningScenarioOptionSpec(
                            id = "o2",
                            label = "Check realistic base rates & finances",
                            responseMove = "Estimate typical transition timelines and reserve funds objectively before committing.",
                            quality = "valid_alternative",
                            isValidAlternative = true,
                            rationale = "Valid alternative: grounds ambition in realistic probability ranges.",
                            nextTurnId = "t2"
                        ),
                        LearningScenarioOptionSpec(
                            id = "o3",
                            label = "Decide hastily from frustration",
                            responseMove = "Treat 'quit today' as the only real proof of commitment.",
                            quality = "risky",
                            rationale = "Mistakes extreme risk for seriousness.",
                            nextTurnId = "t2"
                        )
                    )
                ),
                LearningScenarioTurnSpec(
                    id = "t2",
                    prompt = "How do you lock in intellectual humility for whichever option you test?",
                    contextNote = "Final turn.",
                    options = listOf(
                        LearningScenarioOptionSpec(
                            id = "o4",
                            label = "Write one 90-day checkpoint & update rule",
                            responseMove = "Record what real progress looks like at day 90 and what would trigger a pivot.",
                            quality = "strong",
                            rationale = "Turns a scary choice into a calm, revisable feedback loop."
                        ),
                        LearningScenarioOptionSpec(
                            id = "o5",
                            label = "Review the plan with a trusted mentor",
                            responseMove = "Ask an independent perspective what risk or blind spot you might be underestimating.",
                            quality = "valid_alternative",
                            isValidAlternative = true,
                            rationale = "Valid alternative: counters overconfidence with outside grounding."
                        )
                    )
                )
            )
        ),

        // ==================== DOMAIN F (NON-CLINICAL!) ====================
        LearningScenarioSpec(
            id = "pds_emo_pause_reply",
            domainId = "dom_emotion",
            pathwayId = "path_emotion",
            title = "Choosing Your Tone Under Stress",
            subtitle = "Use labeling and a brief pause before sending a frustrated message.",
            difficultyRank = 1,
            learningObjective = "Insert a brief grounding pause between a sharp emotional spike and hitting send.",
            relevantInformation = "A terse, unexpected message sparks frustration while time is not truly an emergency.",
            decisionOpportunity = "Pause to name what you feel, draft without sending immediately, and reply steadily.",
            evaluationCriteria = listOf("Creates a brief pause gap", "Names feeling accurately without blaming", "Chooses a calm practical reply"),
            transferableLesson = "A short pause rarely slows real solutions—and frequently prevents avoidable repair conversations.",
            ethicalFraming = "Everyday non-clinical emotional skill practice.",
            competencyIds = listOf("comp_emo_labeling", "comp_emo_pause"),
            linkedLessonIds = listOf("pd_emo_1", "pd_emo_3"),
            turns = listOf(
                LearningScenarioTurnSpec(
                    id = "t1",
                    prompt = "Late at night you receive a sharp criticism about a shared project. Your chest feels tight and you want to snap back.",
                    contextNote = "Pause -> Name -> Choose.",
                    options = listOf(
                        LearningScenarioOptionSpec(
                            id = "o1",
                            label = "Name the feeling & wait until morning",
                            responseMove = "Label: 'stung and overtired.' Save a calm draft reply for tomorrow morning.",
                            quality = "strong",
                            rationale = "Protects both dignity and clarity when fatigue amplifies threat.",
                            nextTurnId = "t2"
                        ),
                        LearningScenarioOptionSpec(
                            id = "o2",
                            label = "Send a short neutral placeholder",
                            responseMove = "'Got your note—let's go through this calmly tomorrow with fresh eyes.'",
                            quality = "valid_alternative",
                            isValidAlternative = true,
                            rationale = "Valid alternative: acknowledges receipt without escalating late at night.",
                            nextTurnId = "t2"
                        ),
                        LearningScenarioOptionSpec(
                            id = "o3",
                            label = "Send a sharp rebuttal right now",
                            responseMove = "Vent every frustration immediately while exhausted.",
                            quality = "weak",
                            rationale = "Often creates a much larger repair burden the next day.",
                            nextTurnId = "t2"
                        )
                    )
                ),
                LearningScenarioTurnSpec(
                    id = "t2",
                    prompt = "Next morning you feel steadier. What closes this well?",
                    contextNote = "Final turn.",
                    options = listOf(
                        LearningScenarioOptionSpec(
                            id = "o4",
                            label = "Address the specific fact & your own boundary",
                            responseMove = "Review the real feedback calmly and ask for clear expectations moving forward.",
                            quality = "strong",
                            rationale = "Separates useful info from sting while protecting respect."
                        ),
                        LearningScenarioOptionSpec(
                            id = "o5",
                            label = "Do a 2-minute physical reset if tension lingers",
                            responseMove = "Drop shoulders, breathe out slowly, and note what calmed the spike.",
                            quality = "valid_alternative",
                            isValidAlternative = true,
                            rationale = "Valid alternative: reinforces awareness of your own calming cues."
                        )
                    )
                )
            )
        ),
        LearningScenarioSpec(
            id = "pds_emo_heavy_week_support",
            domainId = "dom_emotion",
            pathwayId = "path_emotion",
            title = "When Solo Tools Aren't Enough",
            subtitle = "Balance self-compassion, real rest, and reaching out to trusted human support.",
            difficultyRank = 3,
            learningObjective = "Recognize when everyday self-help tools hit their limit and human/professional support matters.",
            relevantInformation = "Strain has persisted across weeks and is starting to wear down sleep and everyday energy.",
            decisionOpportunity = "Choose whether to keep grinding solo inside an app or reach out to trusted people / qualified care.",
            evaluationCriteria = listOf("Honors non-clinical tool boundaries", "Identifies realistic trusted support paths", "Normalizes asking early"),
            transferableLesson = "Self-development tools complement real human and professional support—they never replace it.",
            ethicalFraming = "Educational only—encourages real human/professional support for persistent distress; zero diagnosis.",
            competencyIds = listOf("comp_emo_compassion", "comp_emo_recovery"),
            linkedLessonIds = listOf("pd_emo_4", "pd_emo_5", "pd_emo_6"),
            turns = listOf(
                LearningScenarioTurnSpec(
                    id = "t1",
                    prompt = "Over several weeks you notice sleep slipping, constant fatigue, and harsh self-talk about 'not trying hard enough.'",
                    contextNote = "Notice when solo routines hit their honest limit.",
                    options = listOf(
                        LearningScenarioOptionSpec(
                            id = "o1",
                            label = "Acknowledge the strain & reach out to trusted support",
                            responseMove = "Drop self-blame, simplify commitments, and check in with a trusted friend or qualified professional.",
                            quality = "strong",
                            rationale = "Matches persistent strain with genuine human/professional care rather than grinding.",
                            nextTurnId = "t2"
                        ),
                        LearningScenarioOptionSpec(
                            id = "o2",
                            label = "Protect basic rest first while planning a check-in",
                            responseMove = "Pause non-essential tasks tonight and pick a specific person to text tomorrow.",
                            quality = "valid_alternative",
                            isValidAlternative = true,
                            rationale = "Valid alternative: concrete small bridge toward recovery and support.",
                            nextTurnId = "t2"
                        ),
                        LearningScenarioOptionSpec(
                            id = "o3",
                            label = "Ignore it and pile on more self-improvement habits",
                            responseMove = "Blame willpower and double daily targets.",
                            quality = "risky",
                            rationale = "Masks persistent strain and deepens exhaustion."
                        )
                    )
                ),
                LearningScenarioTurnSpec(
                    id = "t2",
                    prompt = "You send a short message to someone you trust. What helps keep expectations grounded?",
                    contextNote = "Final turn.",
                    options = listOf(
                        LearningScenarioOptionSpec(
                            id = "o4",
                            label = "Ask simply to talk honestly & keep next steps small",
                            responseMove = "'Been feeling stretched thin lately—would appreciate 10 minutes to catch up.'",
                            quality = "strong",
                            rationale = "Clear, human, and low-pressure way to receive real support."
                        ),
                        LearningScenarioOptionSpec(
                            id = "o5",
                            label = "Also check in with a qualified healthcare professional if strain continues",
                            responseMove = "Book a routine appointment when sleep or mood stays affected over weeks.",
                            quality = "valid_alternative",
                            isValidAlternative = true,
                            rationale = "Valid alternative: treats persistent wellbeing concerns with appropriate expertise."
                        )
                    )
                )
            )
        )
    )
}
