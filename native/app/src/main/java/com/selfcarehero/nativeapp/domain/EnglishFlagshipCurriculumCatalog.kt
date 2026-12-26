package com.selfcarehero.nativeapp.domain

data class EnglishSkillDimension(
    val id: String,
    val title: String,
    val shortTitle: String,
    val description: String
)

data class EnglishLevelSpec(
    val id: String,
    val order: Int,
    val title: String,
    val subtitle: String,
    val focusSummary: String,
    val moduleIds: List<String>
)

data class EnglishModuleSpec(
    val id: String,
    val levelId: String,
    val order: Int,
    val title: String,
    val summary: String,
    val dimensionId: String
)

data class EnglishDialogueExample(
    val context: String,
    val naturalLine: String,
    val whyItWorks: String
)

data class EnglishMistakeContrast(
    val awkwardOrLiteral: String,
    val naturalCorrection: String,
    val whyCorrectionWorks: String
)

data class EnglishSpeakingCue(
    val promptTitle: String,
    val targetSeconds: Int = 60,
    val lowEnergySeconds: Int = 30,
    val modelLines: List<String>,
    val stressNote: String,
    val rhythmTip: String,
    val checklistPrompts: List<String>
)

data class EnglishExerciseOption(
    val id: String,
    val text: String,
    val optionFeedback: String
)

data class EnglishExerciseSpec(
    val id: String,
    val kind: String, // "choice" | "upgrade" | "open_draft" | "fill_blank" | "order_words" | "error_correction" | "sentence_build"
    val prompt: String,
    val options: List<EnglishExerciseOption> = emptyList(),
    val correctOptionId: String? = null,
    val hint: String,
    val explanation: String,
    val keywordSignals: List<String> = emptyList(),
    val acceptedAlternatives: List<String> = emptyList(),
    val blankTemplate: String = "",
    val wordBankTokens: List<String> = emptyList(),
    val expectedOrderTokens: List<String> = emptyList(),
    val erroneousSentence: String = "",
    val sampleStrongResponse: String = ""
)

data class EnglishLessonSpec(
    val id: String,
    val levelId: String,
    val moduleId: String,
    val order: Int,
    val title: String,
    val dimensionId: String,
    val estimatedMinutes: Int,
    val objective: String,
    val whyItMatters: String = "",
    val plainExplanation: String,
    val corePattern: String,
    val examples: List<EnglishDialogueExample>,
    val commonMistakes: List<EnglishMistakeContrast>,
    val speakingCue: EnglishSpeakingCue,
    val exercises: List<EnglishExerciseSpec>,
    val lowEnergyTip: String,
    val realWorldChallenge: String = "",
    val prerequisiteLessonIds: List<String> = emptyList(),
    val recallQuestion: String,
    val recallAnswer: String
)

data class ScenarioResponseChoice(
    val id: String,
    val spokenText: String,
    val toneTag: String,
    val isStrongChoice: Boolean,
    val feedback: String
)

data class ScenarioTurnSpec(
    val turnIndex: Int,
    val speakerName: String,
    val speakerLine: String,
    val listenerCue: String,
    val choices: List<ScenarioResponseChoice>
)

data class EnglishConversationScenarioSpec(
    val id: String,
    val title: String,
    val category: String,
    val difficultyLabel: String,
    val dimensionId: String,
    val contextSummary: String,
    val conversationalObjective: String = "",
    val recommendedLevelId: String = "level_1_foundations",
    val takeawayRule: String,
    val turns: List<ScenarioTurnSpec>
)

data class EnglishPlaybookScriptItem(
    val label: String,
    val text: String
)

data class PlaybookCategoryMeta(
    val id: String,
    val label: String,
    val shortLabel: String,
    val categoryKey: String
)

data class EnglishPlaybookGuideSpec(
    val id: String,
    val title: String,
    val categoryId: String,
    val categoryLabel: String,
    val durationMinutes: Int,
    val pillarId: String = "mind",
    val blockCategory: String = "systems",
    val whenToUse: String,
    val steps: List<String>,
    val scripts: List<EnglishPlaybookScriptItem>,
    val recallPrompt: String,
    val recallAnswer: String
)

object EnglishFlagshipCurriculumCatalog {

    val DIMENSIONS: List<EnglishSkillDimension> = listOf(
        EnglishSkillDimension(
            id = "clarity_pacing",
            title = "Clarity & Pacing",
            shortTitle = "Clarity",
            description = "Speaking in calm, bite-sized chunks without rushing or apologizing."
        ),
        EnglishSkillDimension(
            id = "listening_followups",
            title = "Listening & Follow-Ups",
            shortTitle = "Listening",
            description = "Catching meaning cleanly, confirming unclear points, and bouncing the conversation back."
        ),
        EnglishSkillDimension(
            id = "grammar_structure",
            title = "Everyday Sentence Building",
            shortTitle = "Structure",
            description = "Connecting ideas naturally with because, so, although, and clear time frames."
        ),
        EnglishSkillDimension(
            id = "pronunciation_rhythm",
            title = "Pronunciation & Rhythm",
            shortTitle = "Rhythm",
            description = "Word stress, natural pauses, and smooth linking words so listeners follow effortlessly."
        ),
        EnglishSkillDimension(
            id = "social_disagreement",
            title = "Social Ease & Boundaries",
            shortTitle = "Social Ease",
            description = "Handling requests, small talk, unfamiliar rooms, and respectful disagreement calmly."
        ),
        EnglishSkillDimension(
            id = "explaining_ideas",
            title = "Explaining Ideas & Stories",
            shortTitle = "Explaining",
            description = "Turning complex thoughts, feelings, and everyday events into clear three-step stories."
        )
    )

    val LEVELS: List<EnglishLevelSpec> = listOf(
        EnglishLevelSpec(
            id = "level_1_foundations",
            order = 1,
            title = "Level 1 · Everyday Foundations",
            subtitle = "Warm openers, simple needs & steady tone",
            focusSummary = "Build reliable openings, polite everyday vocabulary, and clear requests without stiff textbook lines.",
            moduleIds = listOf("mod_1_1_foundations", "mod_1_2_practical")
        ),
        EnglishLevelSpec(
            id = "level_2_sentences",
            order = 2,
            title = "Level 2 · Building Clear Sentences",
            subtitle = "Connectors, listening checks & spoken rhythm",
            focusSummary = "Link thoughts smoothly, confirm what you heard without embarrassment, and pace key stressed words.",
            moduleIds = listOf("mod_2_1_grammar", "mod_2_2_listening_rhythm")
        ),
        EnglishLevelSpec(
            id = "level_3_conversation",
            order = 3,
            title = "Level 3 · Confident Everyday Talk",
            subtitle = "Natural questions, opinions & needs",
            focusSummary = "Keep dialogues flowing two-way, express preferences warmly, and explain how you think or feel.",
            moduleIds = listOf("mod_3_1_questions", "mod_3_2_thoughts_needs")
        ),
        EnglishLevelSpec(
            id = "level_4_connection",
            order = 4,
            title = "Level 4 · Stories & Unfamiliar Moments",
            subtitle = "Three-beat stories, small talk & repair",
            focusSummary = "Share memorable moments, enter unfamiliar rooms calmly, and recover cleanly when lost or misheard.",
            moduleIds = listOf("mod_4_1_storytelling", "mod_4_2_unfamiliar_repair")
        ),
        EnglishLevelSpec(
            id = "level_5_fluency",
            order = 5,
            title = "Level 5 · Confident Communication",
            subtitle = "Discussions, disagreement & complex ideas",
            focusSummary = "Participate in group talks, disagree kindly without tension, and explain complicated topics in plain words.",
            moduleIds = listOf("mod_5_1_discussions", "mod_5_2_complex_fluency")
        ),
        EnglishLevelSpec(
            id = "level_6_advanced",
            order = 6,
            title = "Level 6 · Advanced Communication",
            subtitle = "Nuance, persuasion, audience & pressure Q&A",
            focusSummary = "Adapt register to any audience, build persuasive structured arguments, and think clearly during critical discussions.",
            moduleIds = listOf("mod_6_1_persuasion_audience", "mod_6_2_critical_presentation")
        )
    )

    val MODULES: List<EnglishModuleSpec> = listOf(
        EnglishModuleSpec(
            id = "mod_1_1_foundations",
            levelId = "level_1_foundations",
            order = 1,
            title = "1.1 Calm Openers & Introductions",
            summary = "Sound natural and approachable in the first ten seconds.",
            dimensionId = "clarity_pacing"
        ),
        EnglishModuleSpec(
            id = "mod_1_2_practical",
            levelId = "level_1_foundations",
            order = 2,
            title = "1.2 Everyday Expressions & Needs",
            summary = "Practical daily phrases for preferences, help, and favors.",
            dimensionId = "social_disagreement"
        ),
        EnglishModuleSpec(
            id = "mod_2_1_grammar",
            levelId = "level_2_sentences",
            order = 1,
            title = "2.1 Real-Communication Connectors",
            summary = "Link cause, contrast, and time clearly while speaking.",
            dimensionId = "grammar_structure"
        ),
        EnglishModuleSpec(
            id = "mod_2_2_listening_rhythm",
            levelId = "level_2_sentences",
            order = 2,
            title = "2.2 Listening Checks & Speech Rhythm",
            summary = "Word stress, natural pauses, linking, and confirming what you heard.",
            dimensionId = "pronunciation_rhythm"
        ),
        EnglishModuleSpec(
            id = "mod_3_1_questions",
            levelId = "level_3_conversation",
            order = 1,
            title = "3.1 Asking & Answering Naturally",
            summary = "Escape one-word answers and dead-end interviews.",
            dimensionId = "listening_followups"
        ),
        EnglishModuleSpec(
            id = "mod_3_2_thoughts_needs",
            levelId = "level_3_conversation",
            order = 2,
            title = "3.2 Thoughts, Feelings & Boundaries",
            summary = "Say what you think or need clearly without over-apologizing.",
            dimensionId = "social_disagreement"
        ),
        EnglishModuleSpec(
            id = "mod_4_1_storytelling",
            levelId = "level_4_connection",
            order = 1,
            title = "4.1 Everyday Storytelling & Social Flow",
            summary = "Tell tight three-beat stories and join ongoing chats.",
            dimensionId = "explaining_ideas"
        ),
        EnglishModuleSpec(
            id = "mod_4_2_unfamiliar_repair",
            levelId = "level_4_connection",
            order = 2,
            title = "4.2 Unfamiliar Rooms & Repair",
            summary = "Handle blank minds, misunderstandings, and new social spaces.",
            dimensionId = "listening_followups"
        ),
        EnglishModuleSpec(
            id = "mod_5_1_discussions",
            levelId = "level_5_fluency",
            order = 1,
            title = "5.1 Discussions & Respectful Disagreement",
            summary = "Agree selectively, build on others, and dissent warmly.",
            dimensionId = "social_disagreement"
        ),
        EnglishModuleSpec(
            id = "mod_5_2_complex_fluency",
            levelId = "level_5_fluency",
            order = 2,
            title = "5.2 Explaining Complex Ideas Simply",
            summary = "Translate dense topics into everyday pictures people remember.",
            dimensionId = "explaining_ideas"
        ),
        EnglishModuleSpec(
            id = "mod_6_1_persuasion_audience",
            levelId = "level_6_advanced",
            order = 1,
            title = "6.1 Audience Adaptation & Nuanced Tone",
            summary = "Calibrate vocabulary, hedging, and framing for different listeners.",
            dimensionId = "clarity_pacing"
        ),
        EnglishModuleSpec(
            id = "mod_6_2_critical_presentation",
            levelId = "level_6_advanced",
            order = 2,
            title = "6.2 Persuasion & High-Stakes Q&A",
            summary = "Structure arguments cleanly and answer unexpected questions calmly.",
            dimensionId = "explaining_ideas"
        )
    )

    val LESSONS: List<EnglishLessonSpec> = listOf(
        // LEVEL 1
        EnglishLessonSpec(
            id = "l_1_greet_open",
            levelId = "level_1_foundations",
            moduleId = "mod_1_1_foundations",
            order = 1,
            title = "Warm Greetings & Two-Part Introductions",
            dimensionId = "clarity_pacing",
            estimatedMinutes = 6,
            objective = "Introduce yourself in two calm sentences that invite an easy reply.",
            plainExplanation = "Many learners freeze because they try to recite a full biography. Natural introductions use a simple 2-part shape: your name + one concrete anchor about what you are doing today or enjoy.",
            corePattern = "Hi, I'm [Name] — [brief role or present context]. Nice to meet you!",
            examples = listOf(
                EnglishDialogueExample(
                    context = "At a community workshop",
                    naturalLine = "Hi, I'm Maya — I just moved to the neighborhood last month. How long have you been coming here?",
                    whyItWorks = "Gives a warm fact plus one effortless open question back."
                ),
                EnglishDialogueExample(
                    context = "Joining a new team call",
                    naturalLine = "Morning everyone, I'm Sam — I'll be helping on the design side this sprint. Glad to join you.",
                    whyItWorks = "Clear, unhurried, and tells people immediately how you connect."
                )
            ),
            commonMistakes = listOf(
                EnglishMistakeContrast(
                    awkwardOrLiteral = "Sorry to disturb, my English is not good, my name is Alex and I live in...",
                    naturalCorrection = "Hi, I'm Alex — I work in local logistics. Great to meet you.",
                    whyCorrectionWorks = "Opening with an apology puts tension in the room. Start with your name and one simple anchor."
                ),
                EnglishMistakeContrast(
                    awkwardOrLiteral = "Hello. How are you? I am fine thank you, and you?",
                    naturalCorrection = "Hey, good to see you! How's your morning going so far?",
                    whyCorrectionWorks = "Specific time-anchored greetings ('morning', 'week') sound natural and lived-in."
                )
            ),
            speakingCue = EnglishSpeakingCue(
                promptTitle = "Speak a calm 2-part introduction aloud",
                targetSeconds = 60,
                lowEnergySeconds = 30,
                modelLines = listOf(
                    "Hi, I'm Jordan — I'm focusing on building better daily habits this season.",
                    "Great to meet you. What brought you here today?"
                ),
                stressNote = "Pause gently for half a second right after your name so listeners catch it clearly.",
                rhythmTip = "Speak slightly slower on your name than on the rest of the sentence.",
                checklistPrompts = listOf(
                    "Did I say my name with a clear pause afterward?",
                    "Did I skip apologizing for my English?",
                    "Did I end with an easy hook or question?"
                )
            ),
            exercises = listOf(
                EnglishExerciseSpec(
                    id = "ex_l1_1_c",
                    kind = "choice",
                    prompt = "You meet someone in a cafe workspace line. Which opener sounds warm and low-pressure?",
                    options = listOf(
                        EnglishExerciseOption("a", "Excuse me, sorry for talking, please excuse my bad pronunciation, I am Sara.", "Pre-apologizing feels tense and pushes focus onto worry rather than connection."),
                        EnglishExerciseOption("b", "Hey, I'm Sara — I'm tackling some reading here today. Have you tried their iced tea?", "Natural name + context + light question makes conversation effortless."),
                        EnglishExerciseOption("c", "My name is Sara. I am 29 years old and come from my city.", "Reads like an immigration form rather than a friendly moment.")
                    ),
                    correctOptionId = "b",
                    hint = "Look for Name + Present Context + Easy Hook.",
                    explanation = "Warm everyday English skips unnecessary apologies and links your greeting to the shared moment."
                ),
                EnglishExerciseSpec(
                    id = "ex_l1_1_ord",
                    kind = "order_words",
                    prompt = "Arrange these phrases into a natural, warm two-part introduction:",
                    wordBankTokens = listOf("to meet you!", "I'm Maya —", "Nice", "Hi,", "I just joined the team."),
                    expectedOrderTokens = listOf("Hi,", "I'm Maya —", "I just joined the team.", "Nice", "to meet you!"),
                    hint = "Start with the greeting, add your name + context, then finish warmly.",
                    explanation = "Opening with a light greeting + name + short anchor feels relaxed and easy to follow.",
                    sampleStrongResponse = "Hi, I'm Maya — I just joined the team. Nice to meet you!"
                ),
                EnglishExerciseSpec(
                    id = "ex_l1_1_d",
                    kind = "open_draft",
                    prompt = "Draft your own 2-sentence introduction for a setting you care about (work, study group, or neighbor).",
                    hint = "Include your name, what you are up to right now, and one friendly question back.",
                    explanation = "Strong introductions give the other person an easy bridge to respond to.",
                    keywordSignals = listOf("i'm", "i am", "my name is"),
                    sampleStrongResponse = "Hi, I'm Omar — I just started a neighborhood running group. Do you live around this area too?"
                )
            ),
            lowEnergyTip = "On low-energy days, use just 7 words: 'Hi, I'm [Name] — good to meet you.'",
            realWorldChallenge = "Use a relaxed 2-part intro (name + short anchor) once today without apologizing.",
            recallQuestion = "What are the 2 parts of a low-pressure introduction?",
            recallAnswer = "Your name (with a tiny pause) plus one concrete anchor or present context — no apology."
        ),
        EnglishLessonSpec(
            id = "l_1_small_anchors",
            levelId = "level_1_foundations",
            moduleId = "mod_1_1_foundations",
            order = 2,
            title = "Everyday Vocabulary & Conversation Softeners",
            dimensionId = "clarity_pacing",
            estimatedMinutes = 6,
            objective = "Use friendly softeners ('actually', 'by the way', 'sounds good') to keep speech natural.",
            plainExplanation = "Individual nouns and verbs carry meaning, while tiny connecting phrases carry warmth. Softeners stop simple English sentences from sounding robotic or sharp.",
            corePattern = "[Warm softener] + [short clear statement] — e.g. 'Sounds good — let's do that after lunch.'",
            examples = listOf(
                EnglishDialogueExample(
                    context = "Changing your mind casually",
                    naturalLine = "Actually, could we meet at 3 instead? Something ran a little long.",
                    whyItWorks = "'Actually' signals a gentle shift politely without sounding defensive."
                ),
                EnglishDialogueExample(
                    context = "Closing a brief chat warmly",
                    naturalLine = "Anyway, I should let you get back to your day — talk soon!",
                    whyItWorks = "'Anyway' marks a polite transition out of a conversation."
                )
            ),
            commonMistakes = listOf(
                EnglishMistakeContrast(
                    awkwardOrLiteral = "No. Give me tea, not coffee.",
                    naturalCorrection = "Actually, could I switch that to tea instead? Thanks so much.",
                    whyCorrectionWorks = "Adding 'actually' + 'could I' turns an abrupt command into an everyday request."
                )
            ),
            speakingCue = EnglishSpeakingCue(
                promptTitle = "Practice 3 softeners aloud with steady breathing",
                targetSeconds = 60,
                lowEnergySeconds = 30,
                modelLines = listOf(
                    "Sounds good — that works really well for me.",
                    "Actually, could we push this back ten minutes?",
                    "By the way, thanks again for sending that earlier."
                ),
                stressNote = "Stress the content word ('ten', 'earlier'), not the softener ('actually', 'by the way').",
                rhythmTip = "Keep softeners light and smooth, then pause a beat.",
                checklistPrompts = listOf(
                    "Did 'actually' sound light instead of defensive?",
                    "Did I smile lightly through the phrase to keep my tone warm?"
                )
            ),
            exercises = listOf(
                EnglishExerciseSpec(
                    id = "ex_l1_2_u",
                    kind = "upgrade",
                    prompt = "Upgrade this abrupt reply: 'I cannot go at 2. Move it to 4.'",
                    options = listOf(
                        EnglishExerciseOption("a", "It is completely impossible at 2, change to 4.", "Still sounds rigid and demanding."),
                        EnglishExerciseOption("b", "Actually, 2 is a bit tight for me — would 4 work for you instead?", "Gentle softener + honest brief reason + collaborative question."),
                        EnglishExerciseOption("c", "Please forgive me a thousand times, maybe 4 if you want.", "Over-apologizing blurs your real scheduling preference.")
                    ),
                    correctOptionId = "b",
                    hint = "Pick the reply that is both warm and clear about 4:00.",
                    explanation = "'A bit tight for me' + 'would 4 work instead?' is clear, polite, and confident."
                )
            ),
            lowEnergyTip = "Keep three anchor phrases in your pocket: 'Sounds good', 'No worries', 'Good catch'.",
            recallQuestion = "Why do everyday speakers use softeners like 'actually' or 'by the way'?",
            recallAnswer = "They signal topic shifts or plan changes gently so short sentences don't feel abrupt."
        ),
        EnglishLessonSpec(
            id = "l_1_requests_help",
            levelId = "level_1_foundations",
            moduleId = "mod_1_2_practical",
            order = 3,
            title = "Asking for Help & Everyday Favors Clearly",
            dimensionId = "social_disagreement",
            estimatedMinutes = 7,
            objective = "Ask for directions, clarification, or a small favor directly and politely.",
            plainExplanation = "Directness in English feels polite when paired with 'Would you mind...' or 'Could you help me...'. People prefer knowing exactly what you need rather than guessing from vague hints.",
            corePattern = "Excuse me — would you mind [clear request]? / Could you point me toward [place]?",
            examples = listOf(
                EnglishDialogueExample(
                    context = "Asking a coworker for a quick favor",
                    naturalLine = "Hey Lee, do you have a quick minute? Could you double-check this line before I send it?",
                    whyItWorks = "Respects their time first ('quick minute') then names one specific task."
                ),
                EnglishDialogueExample(
                    context = "Asking for directions in town",
                    naturalLine = "Excuse me — do you happen to know which bus goes near Central Library?",
                    whyItWorks = "'Do you happen to know' gives an easy out if they are unsure."
                )
            ),
            commonMistakes = listOf(
                EnglishMistakeContrast(
                    awkwardOrLiteral = "Tell me where is the station.",
                    naturalCorrection = "Excuse me, could you tell me where the station is?",
                    whyCorrectionWorks = "Inside 'could you tell me...', the verb moves after the subject ('the station is')."
                )
            ),
            speakingCue = EnglishSpeakingCue(
                promptTitle = "Voice 2 polite, direct help requests",
                targetSeconds = 60,
                lowEnergySeconds = 30,
                modelLines = listOf(
                    "Do you have a quick second? I'm trying to figure out the best way to handle this form.",
                    "Would you mind repeating that last part a little more slowly?"
                ),
                stressNote = "Stress 'quick' and 'slowly' gently, with a slight upward friendly finish on the question.",
                rhythmTip = "Leave one clean breath between the opener ('Do you have a second?') and the request.",
                checklistPrompts = listOf(
                    "Did I make one clear, concrete ask?",
                    "Was the word order natural ('where the station is')?"
                )
            ),
            exercises = listOf(
                EnglishExerciseSpec(
                    id = "ex_l1_3_c",
                    kind = "choice",
                    prompt = "You need a coworker to review a 2-line message. Which ask respects their time best?",
                    options = listOf(
                        EnglishExerciseOption("a", "Can you look at my computer right now, I don't know if this is okay.", "Commands attention without framing scope."),
                        EnglishExerciseOption("b", "Hey, when you have two minutes, could you sanity-check this short reply?", "Clear scope ('two minutes', 'short reply') and polite opener."),
                        EnglishExerciseOption("c", "Sorry, I know you are super busy and hate helping, sorry...", "Creates guilt and delays saying what you actually need.")
                    ),
                    correctOptionId = "b",
                    hint = "Clear scope + respectful timing wins.",
                    explanation = "Naming the small size ('two minutes', 'short reply') makes it much easier for someone to say yes."
                ),
                EnglishExerciseSpec(
                    id = "ex_l1_3_err",
                    kind = "error_correction",
                    prompt = "Fix the indirect question word order so it sounds completely natural:",
                    erroneousSentence = "Excuse me, could you tell me where is the train station?",
                    acceptedAlternatives = listOf(
                        "Excuse me, could you tell me where the train station is?",
                        "Could you tell me where the train station is?",
                        "Excuse me, do you know where the train station is?",
                        "Do you know where the station is?",
                        "Could you tell me where the station is?"
                    ),
                    hint = "Inside 'could you tell me...', put 'is' at the END after the noun.",
                    explanation = "Embedded questions use statement word order: 'where the station is' (not 'where is the station').",
                    sampleStrongResponse = "Excuse me, could you tell me where the train station is?"
                ),
                EnglishExerciseSpec(
                    id = "ex_l1_3_d",
                    kind = "open_draft",
                    prompt = "Write a polite request asking a clerk or receptionist to explain an unclear fee or form.",
                    hint = "Use 'Could you walk me through...' or 'Would you mind clarifying...'",
                    explanation = "Specific curiosity keeps the interaction friendly and constructive.",
                    keywordSignals = listOf("could", "would", "please", "mind"),
                    sampleStrongResponse = "Excuse me — would you mind clarifying what this second fee covers before I sign?"
                )
            ),
            lowEnergyTip = "When tired, one line is enough: 'Could you point me in the right direction for ___?'",
            realWorldChallenge = "Ask one small clarifying question today using 'Could you tell me where/how ___ is?'",
            prerequisiteLessonIds = listOf("l_1_greet_open"),
            recallQuestion = "Why does naming a time scope ('Do you have two minutes?') improve help requests?",
            recallAnswer = "It shows respect for the listener's attention and tells them the request is small and manageable."
        ),
        EnglishLessonSpec(
            id = "l_1_preferences",
            levelId = "level_1_foundations",
            moduleId = "mod_1_2_practical",
            order = 4,
            title = "Expressing Everyday Preferences Without Friction",
            dimensionId = "social_disagreement",
            estimatedMinutes = 6,
            objective = "State what you enjoy, prefer, or want to skip using warm everyday phrasing.",
            plainExplanation = "Saying 'I prefer X' can sometimes sound overly formal, while saying 'I hate Y' can feel harsh. Warm preferences use phrases like 'I'd rather...', 'I'm leaning toward...', and 'I'm not huge on...'.",
            corePattern = "I'm leaning toward [choice] / Honestly, I'd rather [alternative] if that's cool.",
            examples = listOf(
                EnglishDialogueExample(
                    context = "Picking lunch with friends",
                    naturalLine = "I'm leaning toward Thai food today — how do you feel about that?",
                    whyItWorks = "Shows your preference clearly while inviting everyone else in."
                ),
                EnglishDialogueExample(
                    context = "Passing on loud crowded venues",
                    naturalLine = "I'm not huge on super loud bars — somewhere quiet where we can talk sounds better to me.",
                    whyItWorks = "Softens refusal without criticizing anyone who likes bars."
                )
            ),
            commonMistakes = listOf(
                EnglishMistakeContrast(
                    awkwardOrLiteral = "No, I hate seafood. Choose another restaurant.",
                    naturalCorrection = "I'm not really a big seafood person — could we look at the Italian place instead?",
                    whyCorrectionWorks = "Framing it around your personal taste keeps the mood friendly."
                )
            ),
            speakingCue = EnglishSpeakingCue(
                promptTitle = "State a genuine preference + invite the other person",
                targetSeconds = 60,
                lowEnergySeconds = 30,
                modelLines = listOf(
                    "Honestly, I'd rather walk than take a cab since the weather is nice.",
                    "I'm leaning toward getting an early start tomorrow — does 9 work for you?"
                ),
                stressNote = "Stress the option you actually prefer ('walk', 'early start').",
                rhythmTip = "Pause before 'does 9 work for you?' so it lands smoothly.",
                checklistPrompts = listOf(
                    "Did I state my preference clearly instead of saying 'anything is fine' when it isn't?",
                    "Did I keep the tone relaxed?"
                )
            ),
            exercises = listOf(
                EnglishExerciseSpec(
                    id = "ex_l1_4_u",
                    kind = "upgrade",
                    prompt = "Make this softer without losing clarity: 'I don't want to sit outside. It is windy.'",
                    options = listOf(
                        EnglishExerciseOption("a", "Outside is bad. Move inside.", "Blunt and commanding."),
                        EnglishExerciseOption("b", "I'd actually prefer sitting inside since it's a bit breezy — is that alright with you?", "Clear reason + friendly preference + check-in."),
                        EnglishExerciseOption("c", "Maybe inside, or outside, whatever you like, I don't care.", "Hides your genuine preference.")
                    ),
                    correctOptionId = "b",
                    hint = "Look for 'I'd rather / I'd prefer' plus a light reason.",
                    explanation = "Owning your preference warmly prevents passive resentment later."
                )
            ),
            lowEnergyTip = "Try 'I'm good with either X or Y' when you genuinely don't mind — save energy for real preferences.",
            recallQuestion = "What phrasing softens 'I dislike X' in casual conversation?",
            recallAnswer = "Saying 'I'm not huge on X' or 'I'm not really a X person — could we try Y instead?'"
        ),

        // LEVEL 2
        EnglishLessonSpec(
            id = "l_2_because_so_but",
            levelId = "level_2_sentences",
            moduleId = "mod_2_1_grammar",
            order = 1,
            title = "Real-Speech Grammar: Connecting Ideas Clearly",
            dimensionId = "grammar_structure",
            estimatedMinutes = 7,
            objective = "Connect two short thoughts cleanly using because, so, though, and actually.",
            plainExplanation = "Fluent speaking does not require complicated grammar tables. Three tiny bridges carry 80% of daily speech: 'because' (reason), 'so' (result), and 'though / but' (contrast). Keep clauses short so your listener never loses the thread.",
            corePattern = "[Claim] + because [reason], so [next step]. / [Positive point], though [limitation].",
            examples = listOf(
                EnglishDialogueExample(
                    context = "Explaining a schedule shift",
                    naturalLine = "The train was delayed, so I'm running about ten minutes late — sorry about that!",
                    whyItWorks = "Cause first + 'so' + concrete timing keeps the listener calm and informed."
                ),
                EnglishDialogueExample(
                    context = "Giving balanced feedback",
                    naturalLine = "I really liked the layout; it felt a bit text-heavy on mobile, though.",
                    whyItWorks = "End-of-sentence 'though' feels conversational and gentle."
                )
            ),
            commonMistakes = listOf(
                EnglishMistakeContrast(
                    awkwardOrLiteral = "Because I slept late, so I missed the bus.",
                    naturalCorrection = "Because I slept late, I missed the bus. (OR: I slept late, so I missed the bus.)",
                    whyCorrectionWorks = "In English, use EITHER 'because' OR 'so' between two clauses — never both together."
                )
            ),
            speakingCue = EnglishSpeakingCue(
                promptTitle = "Speak 2 cause-and-effect sentences without doubling 'because' + 'so'",
                targetSeconds = 60,
                lowEnergySeconds = 30,
                modelLines = listOf(
                    "I wanted to protect my morning focus, so I turned notifications off until noon.",
                    "The meeting ended early because we agreed on the timeline right away."
                ),
                stressNote = "Emphasize 'so' and 'because' slightly as signposts so listeners follow your logic.",
                rhythmTip = "Take a micro-pause right before 'so'.",
                checklistPrompts = listOf(
                    "Did I avoid saying 'Because..., so...' in the same sentence?",
                    "Were my connected thoughts clear and concise?"
                )
            ),
            exercises = listOf(
                EnglishExerciseSpec(
                    id = "ex_l2_1_c",
                    kind = "choice",
                    prompt = "Which sentence is natural, grammatically clean everyday English?",
                    options = listOf(
                        EnglishExerciseOption("a", "Because the cafe was packed, so we walked to the park.", "Doubles 'because' and 'so' for a single link."),
                        EnglishExerciseOption("b", "The cafe was packed, so we ended up walking to the park instead.", "Clean single connector ('so') + natural phrasing ('ended up')."),
                        EnglishExerciseOption("c", "Although it rained, but we still enjoyed the walk.", "Doubles 'although' and 'but' together.")
                    ),
                    correctOptionId = "b",
                    hint = "English uses ONE bridge ('so' OR 'because', 'although' OR 'but') between two ideas.",
                    explanation = "Dropping the double conjunction instantly makes your spoken English sharper and easier to parse."
                ),
                EnglishExerciseSpec(
                    id = "ex_l2_1_d",
                    kind = "open_draft",
                    prompt = "Explain a real decision you made this week in 2 connected sentences using 'so' or 'because'.",
                    hint = "Keep each half under 10 words for crystal clarity.",
                    explanation = "Short clauses joined by 'because' or 'so' sound confident and fluent.",
                    keywordSignals = listOf("because", "so", "though", "since"),
                    sampleStrongResponse = "I cooked dinner at home yesterday because I was drained, so I got to bed an hour earlier."
                )
            ),
            lowEnergyTip = "One connector is plenty: Action + 'so' + Result.",
            recallQuestion = "What common double-connector trap should you avoid in English?",
            recallAnswer = "Never pair 'because' + 'so' or 'although' + 'but' in the same sentence — pick one."
        ),
        EnglishLessonSpec(
            id = "l_2_time_frames",
            levelId = "level_2_sentences",
            moduleId = "mod_2_1_grammar",
            order = 2,
            title = "Clear Time Frames: Past, Routine & Next Steps",
            dimensionId = "grammar_structure",
            estimatedMinutes = 6,
            objective = "Signal clearly whether something already happened, happens regularly, or is coming next.",
            plainExplanation = "When listeners get confused, it is often about timing, not vocabulary. Anchor your opening word ('Yesterday...', 'Usually...', 'Next week...') and your verb form falls neatly into place.",
            corePattern = "[Time anchor]: Usually I [base verb] / Earlier I [past] / Later I'm going to [plan].",
            examples = listOf(
                EnglishDialogueExample(
                    context = "Sharing your weekly rhythm",
                    naturalLine = "Normally I wrap up around six, though yesterday I stayed a bit later to finish notes.",
                    whyItWorks = "'Normally' vs 'yesterday' makes the contrast unmistakable immediately."
                )
            ),
            commonMistakes = listOf(
                EnglishMistakeContrast(
                    awkwardOrLiteral = "Yesterday I go to doctor and discuss my schedule.",
                    naturalCorrection = "Yesterday I went to the doctor and we sorted out my schedule.",
                    whyCorrectionWorks = "Simple irregular past ('went', 'did', 'said', 'made') anchors past events cleanly."
                )
            ),
            speakingCue = EnglishSpeakingCue(
                promptTitle = "Tell a 3-sentence past/present/future contrast aloud",
                targetSeconds = 60,
                lowEnergySeconds = 30,
                modelLines = listOf(
                    "Last month I felt scattered every afternoon.",
                    "Now I take a ten-minute walk after lunch.",
                    "Next week I'm going to try keeping my phone in another room."
                ),
                stressNote = "Punch the time anchors lightly: 'Last month...', 'Now...', 'Next week...'.",
                rhythmTip = "Pause cleanly between the three time shifts.",
                checklistPrompts = listOf(
                    "Did I mark past, present, and future clearly with time anchors?"
                )
            ),
            exercises = listOf(
                EnglishExerciseSpec(
                    id = "ex_l2_2_c",
                    kind = "choice",
                    prompt = "Choose the clearest way to describe a finished conversation earlier today:",
                    options = listOf(
                        EnglishExerciseOption("a", "Earlier today I speak with Jordan and we agree on Friday.", "Uses present verbs for a past event."),
                        EnglishExerciseOption("b", "Earlier today I spoke with Jordan, and we agreed to meet on Friday.", "Time anchor + accurate past verbs ('spoke', 'agreed')."),
                        EnglishExerciseOption("c", "Today Jordan and me speaking for Friday.", "Missing time clarity and finite verb.")
                    ),
                    correctOptionId = "b",
                    hint = "Past anchor ('Earlier today') pairs with past verbs.",
                    explanation = "A few high-frequency past verbs ('went', 'spoke', 'had', 'made', 'took') cover almost every story."
                )
            ),
            lowEnergyTip = "Start with the time word first ('Yesterday...', 'Next week...') — your listener understands immediately.",
            recallQuestion = "What helps listeners follow timing even if a verb slips?",
            recallAnswer = "Putting a clear time anchor at the front of your sentence ('Earlier...', 'Normally...', 'Tomorrow...')."
        ),
        EnglishLessonSpec(
            id = "l_2_listen_confirm",
            levelId = "level_2_sentences",
            moduleId = "mod_2_2_listening_rhythm",
            order = 3,
            title = "Active Listening & Confirming What You Heard",
            dimensionId = "listening_followups",
            estimatedMinutes = 7,
            objective = "Catch the main idea while listening and confirm details calmly without saying 'What?' repeatedly.",
            plainExplanation = "Fluent listeners don't catch 100% of every syllable — they catch the core meaning and verify details quickly. Saying 'Just to make sure I got that...' shows care and competence, not weakness.",
            corePattern = "Just to make sure I caught that — [repeat key detail in your words]?",
            examples = listOf(
                EnglishDialogueExample(
                    context = "Confirming an appointment time",
                    naturalLine = "Got it — so we're meeting at 10:30 by the north entrance, right?",
                    whyItWorks = "Proves you were listening while protecting against costly mix-ups."
                ),
                EnglishDialogueExample(
                    context = "When someone talks too fast",
                    naturalLine = "Sorry, I caught the first part about Thursday — could you repeat the room number?",
                    whyItWorks = "Asking specifically for the missing detail is far better than 'Huh? Repeat everything.'"
                )
            ),
            commonMistakes = listOf(
                EnglishMistakeContrast(
                    awkwardOrLiteral = "What? Speak slowly! I didn't understand anything.",
                    naturalCorrection = "Sorry, it's a little noisy here — could you say that last part one more time?",
                    whyCorrectionWorks = "Keeps warmth high and asks cleanly for one clear repetition."
                )
            ),
            speakingCue = EnglishSpeakingCue(
                promptTitle = "Listen to the model line, then repeat a natural confirmation check",
                targetSeconds = 60,
                lowEnergySeconds = 30,
                modelLines = listOf(
                    "So just to double-check, you'd like the updated slides before noon on Thursday?",
                    "Wait, I caught the budget part — could you clarify the deadline one more time?"
                ),
                stressNote = "Stress the specific detail you are checking ('noon on Thursday', 'deadline').",
                rhythmTip = "Use a gentle rising question tone at the end.",
                checklistPrompts = listOf(
                    "Did I ask for the exact missing detail instead of a vague 'what?'",
                    "Did my tone stay relaxed and collaborative?"
                )
            ),
            exercises = listOf(
                EnglishExerciseSpec(
                    id = "ex_l2_3_u",
                    kind = "upgrade",
                    prompt = "You heard the date ('Tuesday') cleanly, but missed the address. What do you say?",
                    options = listOf(
                        EnglishExerciseOption("a", "What? Say it again please.", "Forces them to guess which part you missed."),
                        EnglishExerciseOption("b", "Got Tuesday! Could you repeat the street name one more time?", "Confirms what you heard and targets the missing piece."),
                        EnglishExerciseOption("c", "Nod and pretend you heard so it isn't awkward.", "Leads to getting lost later.")
                    ),
                    correctOptionId = "b",
                    hint = "Acknowledge what you caught + ask cleanly for the missing detail.",
                    explanation = "Targeting the exact gap shows active listening and keeps the conversation natural."
                ),
                EnglishExerciseSpec(
                    id = "ex_l2_3_d",
                    kind = "open_draft",
                    prompt = "Draft a confirmation check after someone quickly explains 3 project steps to you.",
                    hint = "Start with 'Just to make sure I'm on the same page...'",
                    explanation = "Paraphrasing confirms shared understanding fast.",
                    keywordSignals = listOf("make sure", "so", "right", "page", "?"),
                    sampleStrongResponse = "Just to make sure I'm on the same page — I draft the outline today and send it to you by 4, right?"
                )
            ),
            lowEnergyTip = "Short saver: 'Wait — did you say Friday or Thursday?'",
            recallQuestion = "Why is repeating back one detail better than saying 'I didn't understand'?",
            recallAnswer = "It shows what you already understood and lets the speaker clarify the exact missing piece quickly."
        ),
        EnglishLessonSpec(
            id = "l_2_stress_pausing",
            levelId = "level_2_sentences",
            moduleId = "mod_2_2_listening_rhythm",
            order = 4,
            title = "Pronunciation & Rhythm: Stress, Pauses & Thought Groups",
            dimensionId = "pronunciation_rhythm",
            estimatedMinutes = 7,
            objective = "Break long sentences into natural thought groups with clean pauses and word stress.",
            plainExplanation = "Accent rarely blocks understanding — rushing without pauses does. English speakers group words into short meaningful chunks ('thought groups') and make ONE main word louder and slightly longer inside each chunk.",
            corePattern = "[Chunk 1 · PAUSE] + [Chunk 2 · KEY WORD LOUDER] — never one breathless sprint.",
            examples = listOf(
                EnglishDialogueExample(
                    context = "Giving clear instructions",
                    naturalLine = "When you get to the lobby / take the elevator on the left / to floor four.",
                    whyItWorks = "Three crisp chunks with 0.3s pauses make directions effortless to absorb."
                )
            ),
            commonMistakes = listOf(
                EnglishMistakeContrast(
                    awkwardOrLiteral = "Stressing every single word flatly: I-WANT-TO-TELL-YOU-ABOUT-MY-PLAN.",
                    naturalCorrection = "I wanted to SHARE / a quick UPDATE / about our PLAN.",
                    whyCorrectionWorks = "Contrasting light helper words ('to', 'a', 'about') against clear key words creates natural rhythm."
                )
            ),
            speakingCue = EnglishSpeakingCue(
                promptTitle = "Practice pausing at slashes '/' and stretching the CAP key word",
                targetSeconds = 60,
                lowEnergySeconds = 30,
                modelLines = listOf(
                    "Before we WRAP up / let's pick ONE small step / for toMORROW.",
                    "I took a MINUTE to breathe / and the WHOLE conversation / felt CALMER."
                ),
                stressNote = "Make the stressed vowel slightly longer and clearer, not harsh.",
                rhythmTip = "Honor every '/' slash with a genuine half-second silence.",
                checklistPrompts = listOf(
                    "Did I actually pause between thought groups?",
                    "Did the key nouns and verbs stand out?"
                )
            ),
            exercises = listOf(
                EnglishExerciseSpec(
                    id = "ex_l2_4_c",
                    kind = "choice",
                    prompt = "What makes spoken English easiest for a listener to understand quickly?",
                    options = listOf(
                        EnglishExerciseOption("a", "Speaking as fast as possible with no pauses.", "Overloads listener processing."),
                        EnglishExerciseOption("b", "Speaking in short chunks, pausing briefly between ideas, and emphasizing key words.", "Matches how native and fluent listeners segment meaning."),
                        EnglishExerciseOption("c", "Pronouncing every helper word ('to', 'a', 'of') at maximum volume.", "Flattens rhythm and hides what is important.")
                    ),
                    correctOptionId = "b",
                    hint = "Chunking + pauses + stressed key words carry clarity.",
                    explanation = "Thought groups and clean pauses buy both you and your listener breathing room."
                )
            ),
            lowEnergyTip = "Slow down by 10% and pause after commas — clarity jumps immediately.",
            recallQuestion = "What are 'thought groups' in spoken English?",
            recallAnswer = "Short 3–6 word meaningful phrases separated by brief pauses so listeners absorb ideas cleanly."
        ),
        EnglishLessonSpec(
            id = "l_2_linking_sounds",
            levelId = "level_2_sentences",
            moduleId = "mod_2_2_listening_rhythm",
            order = 5,
            title = "Smooth Word Linking & Clear Word Endings",
            dimensionId = "pronunciation_rhythm",
            estimatedMinutes = 6,
            objective = "Recognize natural word linking in fast speech and keep critical word endings crisp.",
            plainExplanation = "In real conversation, words link together smoothly ('pick it up' sounds like 'pi-ki-tup'). Knowing this makes fast speakers easier to understand, while keeping endings like '-s', '-ed', and '-t/d' clear keeps your own speech sharp.",
            corePattern = "Blend common pairs gently ('sort of', 'kind of', 'pick it up'), keep key final consonants audible.",
            examples = listOf(
                EnglishDialogueExample(
                    context = "Everyday smooth speech",
                    naturalLine = "Let's wrap it up and head out before five.",
                    whyItWorks = "'wrap-it-up' and 'head-out' glide on one smooth breath."
                )
            ),
            commonMistakes = listOf(
                EnglishMistakeContrast(
                    awkwardOrLiteral = "Dropping endings that carry meaning: 'I work three day last week.'",
                    naturalCorrection = "I worked three days last week.",
                    whyCorrectionWorks = "Light final '-t/-d' and plural '-s' protect meaning in both work and daily talk."
                )
            ),
            speakingCue = EnglishSpeakingCue(
                promptTitle = "Shadow smooth phrase linking + clear endings",
                targetSeconds = 60,
                lowEnergySeconds = 30,
                modelLines = listOf(
                    "Hold on a second — let me look at it.",
                    "I walked ten minutes and picked up two things."
                ),
                stressNote = "Glide 'hold on a', keep crisp endings on 'walked', 'minutes', 'picked', 'things'.",
                rhythmTip = "Use TTS slow mode (0.85x) once, then match at 1.0x.",
                checklistPrompts = listOf(
                    "Did linked phrases flow without robotic chopping?",
                    "Were plural '-s' and past '-ed' endings still audible?"
                )
            ),
            exercises = listOf(
                EnglishExerciseSpec(
                    id = "ex_l2_5_c",
                    kind = "choice",
                    prompt = "Why do people sometimes sound hard to follow when they say 'Pick. It. Up.' word-by-word?",
                    options = listOf(
                        EnglishExerciseOption("a", "Separating every tiny word stops natural rhythm and breaks thought groups.", "Linking small words together is how fluent phrases breathe."),
                        EnglishExerciseOption("b", "Because English forbids consonants.", "False — linking just connects final consonants smoothly to vowels."),
                        EnglishExerciseOption("c", "Because 'up' is always silent.", "False — 'up' actually carries the main stress.")
                    ),
                    correctOptionId = "a",
                    hint = "Connect small words inside one chunk; keep key endings clear.",
                    explanation = "Smooth linking inside short chunks + crisp final consonants on key words equals natural clarity."
                )
            ),
            lowEnergyTip = "Practice just two linked pairs: 'Hold on a sec' and 'What do you mean?'",
            recallQuestion = "Why does understanding linking improve listening comprehension?",
            recallAnswer = "It stops your ear from expecting textbook spaces between fast everyday words like 'pi-ki-tup'."
        ),

        // LEVEL 3
        EnglishLessonSpec(
            id = "l_3_open_followups",
            levelId = "level_3_conversation",
            moduleId = "mod_3_1_questions",
            order = 1,
            title = "Asking Open & Follow-Up Questions",
            dimensionId = "listening_followups",
            estimatedMinutes = 7,
            objective = "Ask questions starting with 'How', 'What', and 'Tell me about...' that keep talk flowing.",
            plainExplanation = "Yes/No questions ('Did you like the trip?') often stall conversation with a single 'Yeah'. Swapping 'Did you...' for 'What was the best part of...?' or 'How did you end up...' unlocks natural two-way flow.",
            corePattern = "What stood out to you about ___? / How did you get into ___?",
            examples = listOf(
                EnglishDialogueExample(
                    context = "Following up after someone mentions a weekend hobby",
                    naturalLine = "Oh nice! How did you first get into pottery?",
                    whyItWorks = "Shows real curiosity and invites a story, not a one-word reply."
                )
            ),
            commonMistakes = listOf(
                EnglishMistakeContrast(
                    awkwardOrLiteral = "Is your job good? Do you live far? Are you tired?",
                    naturalCorrection = "What's been keeping you busy at work lately?",
                    whyCorrectionWorks = "A single open question feels conversational rather than like an interrogation."
                )
            ),
            speakingCue = EnglishSpeakingCue(
                promptTitle = "Turn 2 closed yes/no questions into warm open follow-ups",
                targetSeconds = 60,
                lowEnergySeconds = 30,
                modelLines = listOf(
                    "Oh, you went to Kyoto? What surprised you most about the city?",
                    "Sounds like a packed week — what's been the highlight so far?"
                ),
                stressNote = "React warmly first ('Oh, nice!', 'Sounds packed!'), pause slightly, then ask.",
                rhythmTip = "Reaction + Open Question beats firing cold questions.",
                checklistPrompts = listOf(
                    "Did I react briefly before asking my question?",
                    "Was my question open ('What / How') instead of yes/no?"
                )
            ),
            exercises = listOf(
                EnglishExerciseSpec(
                    id = "ex_l3_1_u",
                    kind = "upgrade",
                    prompt = "Your friend says: 'I tried a new cooking class yesterday!' Which follow-up sparks the best chat?",
                    options = listOf(
                        EnglishExerciseOption("a", "Was it good?", "Invites only 'Yes, it was.'"),
                        EnglishExerciseOption("b", "Oh fun! What did you end up making, and would you recommend it?", "Warm reaction + invites specifics and opinion."),
                        EnglishExerciseOption("c", "Cool. I eat dinner at 7.", "Drops their topic abruptly.")
                    ),
                    correctOptionId = "b",
                    hint = "React + Ask 'What' or 'How'.",
                    explanation = "Echoing their excitement and asking a specific open question makes people feel genuinely heard."
                ),
                EnglishExerciseSpec(
                    id = "ex_l3_1_d",
                    kind = "open_draft",
                    prompt = "Someone says: 'I finally changed teams at work last Monday.' Write a natural reaction + open follow-up.",
                    hint = "Acknowledge the milestone + ask how it has felt or what is different.",
                    explanation = "Combining acknowledgement + open curiosity keeps social conversations alive.",
                    keywordSignals = listOf("how", "what", "?"),
                    sampleStrongResponse = "Oh congrats! How is the new team feeling so far compared to your old group?"
                )
            ),
            lowEnergyTip = "When low on energy, rely on one golden opener: 'Oh really — how was that?'",
            recallQuestion = "Why do 'What' and 'How' follow-ups beat 'Did you...' questions?",
            recallAnswer = "They invite concrete stories and feelings instead of one-word 'yes/no' dead ends."
        ),
        EnglishLessonSpec(
            id = "l_3_clear_answers",
            levelId = "level_3_conversation",
            moduleId = "mod_3_1_questions",
            order = 2,
            title = "Giving Clear, Complete Answers (Answer + Detail + Bounce)",
            dimensionId = "listening_followups",
            estimatedMinutes = 7,
            objective = "Give balanced answers using the 3-beat rhythm: Answer + One Detail + Bounce Back.",
            plainExplanation = "When nervous, speakers either freeze with one word ('Fine') or ramble nervously for three minutes. The Answer-Detail-Bounce rhythm gives the exact sweet spot every time.",
            corePattern = "1) Direct Answer · 2) One concrete detail · 3) Bounce ('How about you?')",
            examples = listOf(
                EnglishDialogueExample(
                    context = "Answering 'How was your weekend?'",
                    naturalLine = "Pretty relaxing, actually! I spent Sunday morning reading at the park. How about yours — get any rest?",
                    whyItWorks = "Complete, human, and hands the ball cleanly back."
                )
            ),
            commonMistakes = listOf(
                EnglishMistakeContrast(
                    awkwardOrLiteral = "Good. (silence)",
                    naturalCorrection = "Pretty good! I've been trying out a new morning walk routine. How's your week treating you?",
                    whyCorrectionWorks = "One concrete detail gives the other person something real to talk about."
                )
            ),
            speakingCue = EnglishSpeakingCue(
                promptTitle = "Answer 'What have you been up to lately?' in 3 clear beats",
                targetSeconds = 60,
                lowEnergySeconds = 30,
                modelLines = listOf(
                    "Honestly, keeping things pretty steady this week.",
                    "I've been practicing short daily speaking drills over coffee.",
                    "How about you — anything fun coming up this weekend?"
                ),
                stressNote = "Keep each beat crisp — 1 sentence per beat.",
                rhythmTip = "Notice when you finish your 1 detail, stop talking and toss the question back.",
                checklistPrompts = listOf(
                    "Did I give a direct answer?",
                    "Did I include 1 concrete detail?",
                    "Did I bounce a question back?"
                )
            ),
            exercises = listOf(
                EnglishExerciseSpec(
                    id = "ex_l3_2_d",
                    kind = "open_draft",
                    prompt = "Draft your own 3-beat answer to: 'So, how has your week been going?'",
                    hint = "Include: 1 headline feeling, 1 tiny specific detail, 1 question back.",
                    explanation = "Three short sentences cover every casual check-in naturally.",
                    keywordSignals = listOf("?", "you"),
                    sampleStrongResponse = "Pretty solid so far! I finally cleared a big project on Tuesday. How's your week shaping up?"
                )
            ),
            lowEnergyTip = "Low-energy version: 'Pretty quiet week — mostly resting up. How about yours?'",
            recallQuestion = "What are the 3 beats of a natural conversational answer?",
            recallAnswer = "Direct Answer + One Concrete Detail + Friendly Bounce-Back Question."
        ),
        EnglishLessonSpec(
            id = "l_3_structured_opinions",
            levelId = "level_3_conversation",
            moduleId = "mod_3_2_thoughts_needs",
            order = 3,
            title = "Explaining Opinions Without Rambling",
            dimensionId = "explaining_ideas",
            estimatedMinutes = 8,
            objective = "State your opinion, back it with one concrete reason or example, and wrap cleanly.",
            plainExplanation = "When people ask 'What do you think?', circling around the point loses confidence. Use Point-Reason-Example: state your view in sentence one, explain why in sentence two, and ground it cleanly.",
            corePattern = "In my view / Honestly, I think [Point] — mainly because [Reason], for example [Example].",
            examples = listOf(
                EnglishDialogueExample(
                    context = "Team discussion on remote vs in-person planning",
                    naturalLine = "Personally, I think short daily check-ins work better than one long Friday meeting — mainly because small blockers get fixed before they pile up.",
                    whyItWorks = "Clear thesis up front, practical reason right after."
                )
            ),
            commonMistakes = listOf(
                EnglishMistakeContrast(
                    awkwardOrLiteral = "Maybe I don't know, well it depends, perhaps both are good and bad...",
                    naturalCorrection = "I lean toward Option A for now, mainly because it's easier to test quickly.",
                    whyCorrectionWorks = "Even a tentative view ('I lean toward...') is clearer when paired with one reason."
                )
            ),
            speakingCue = EnglishSpeakingCue(
                promptTitle = "Voice a clear Point + Reason opinion in 45 seconds",
                targetSeconds = 60,
                lowEnergySeconds = 30,
                modelLines = listOf(
                    "Personally, I think learning 15 minutes every day beats cramming two hours on Sunday.",
                    "Mainly because your brain remembers habits best when you revisit them calmly."
                ),
                stressNote = "Land firmly on your Point first — don't bury your opinion at the end.",
                rhythmTip = "Pause cleanly between your Point and 'Mainly because...'.",
                checklistPrompts = listOf(
                    "Did I state my view clearly in sentence 1?",
                    "Did I give 1 concrete reason without circling?"
                )
            ),
            exercises = listOf(
                EnglishExerciseSpec(
                    id = "ex_l3_3_c",
                    kind = "choice",
                    prompt = "Which reply expresses a balanced opinion with the highest clarity?",
                    options = listOf(
                        EnglishExerciseOption("a", "Morning workouts are good, also evenings are fine, people have different bodies so hard to say.", "Never picks a clear anchor."),
                        EnglishExerciseOption("b", "For me, morning workouts work best — mostly because once work starts, something always comes up later.", "Clear anchor + practical reason."),
                        EnglishExerciseOption("c", "Evening workouts are pointless and wrong.", "Unnecessarily rigid and dismissive.")
                    ),
                    correctOptionId = "b",
                    hint = "Clear personal framing ('For me...') + concrete reason.",
                    explanation = "Owning your perspective ('For me...' / 'Personally...') sounds both confident and respectful."
                ),
                EnglishExerciseSpec(
                    id = "ex_l3_3_d",
                    kind = "open_draft",
                    prompt = "Write a 2-sentence opinion on whether notifications should stay off during deep focus.",
                    hint = "Sentence 1: Point. Sentence 2: Mainly because...",
                    explanation = "Point + Reason structure keeps opinions crisp under pressure.",
                    keywordSignals = listOf("because", "since", "think", "view", "personally"),
                    sampleStrongResponse = "I'm a big fan of silencing notifications during focus blocks — mainly because even a quick glance takes ten minutes to recover from."
                )
            ),
            lowEnergyTip = "Use the 2-part frame: 'I prefer X because Y.'",
            recallQuestion = "Where should your main point go when sharing an opinion aloud?",
            recallAnswer = "Right at the beginning (Point first, then Reason and Example) so listeners immediately understand your stance."
        ),
        EnglishLessonSpec(
            id = "l_3_emotions_needs",
            levelId = "level_3_conversation",
            moduleId = "mod_3_2_thoughts_needs",
            order = 4,
            title = "Expressing Emotions & Practical Needs Calmly",
            dimensionId = "social_disagreement",
            estimatedMinutes = 7,
            objective = "Name how a situation affects you and state a constructive need using I-statements.",
            plainExplanation = "Under stress, people either bottle up frustration or sound blaming ('You always...'). Clear I-statements name the situation, the impact on you, and one doable next step.",
            corePattern = "When [situation] happens, I feel [feeling/impact]. Could we try [concrete need]?",
            examples = listOf(
                EnglishDialogueExample(
                    context = "Asking for calmer pacing on a project",
                    naturalLine = "When requirements change mid-day, I feel a bit scrambled. Could we lock priorities each morning at 9?",
                    whyItWorks = "Zero blame, names the real impact, and proposes a clear fix."
                ),
                EnglishDialogueExample(
                    context = "Letting a friend know you're drained",
                    naturalLine = "I've had a heavy week and my battery is low — I'd love to catch up properly on Saturday instead.",
                    whyItWorks = "Honest energy check builds deeper trust than canceling silently."
                )
            ),
            commonMistakes = listOf(
                EnglishMistakeContrast(
                    awkwardOrLiteral = "You always overwhelm me and never care about my schedule.",
                    naturalCorrection = "When last-minute tasks land at 5 PM, it's tough for me to finish carefully. Can we flag urgent items before 2?",
                    whyCorrectionWorks = "Replaces sweeping blame ('always/never') with observable facts and a collaborative adjustment."
                )
            ),
            speakingCue = EnglishSpeakingCue(
                promptTitle = "Speak a calm Observation + Feeling + Need statement aloud",
                targetSeconds = 60,
                lowEnergySeconds = 30,
                modelLines = listOf(
                    "When plans shift at the last minute, I feel a little rushed.",
                    "Would it work to give a quick heads-up earlier in the day when possible?"
                ),
                stressNote = "Keep your pitch calm and steady on 'When...' — don't sharpen into accusation.",
                rhythmTip = "Pause gently before asking 'Would it work to...?'",
                checklistPrompts = listOf(
                    "Did I describe what happened without 'you always / you never'?",
                    "Did I ask for one specific, doable next step?"
                )
            ),
            exercises = listOf(
                EnglishExerciseSpec(
                    id = "ex_l3_4_u",
                    kind = "upgrade",
                    prompt = "Upgrade: 'You keep interrupting me in meetings and it is rude!'",
                    options = listOf(
                        EnglishExerciseOption("a", "Stop talking over people right now.", "Triggers defensiveness immediately."),
                        EnglishExerciseOption("b", "I lost my train of thought there — could I finish this last point and then hear your take?", "Calm, direct, and opens the floor cleanly after your point."),
                        EnglishExerciseOption("c", "Never mind, my idea wasn't important anyway.", "Shuts yourself down unnecessarily.")
                    ),
                    correctOptionId = "b",
                    hint = "Look for calm ownership + clear floor-holding request.",
                    explanation = "Asking cleanly to finish your point protects your voice without escalating conflict."
                )
            ),
            lowEnergyTip = "Short honest line: 'My battery is pretty low today — could we keep this quick or pick up tomorrow?'",
            recallQuestion = "What are the 3 pieces of a calm I-statement?",
            recallAnswer = "Observable Situation + Personal Impact/Feeling + One Specific, Doable Request."
        ),
        EnglishLessonSpec(
            id = "l_3_warm_boundaries",
            levelId = "level_3_conversation",
            moduleId = "mod_3_2_thoughts_needs",
            order = 5,
            title = "Saying No Warmly & Protecting Your Boundaries",
            dimensionId = "social_disagreement",
            estimatedMinutes = 6,
            objective = "Decline requests kindly without weak excuses or over-explaining.",
            plainExplanation = "Over-explaining ('Well my cousin might visit and I have laundry...') invites debate. Warm boundaries have two clean parts: appreciation first, plain limit second — plus an optional alternative only if you truly want one.",
            corePattern = "Thanks for thinking of me! My plate is full this week, so I'll have to pass this time.",
            examples = listOf(
                EnglishDialogueExample(
                    context = "Declining an extra evening social plan",
                    naturalLine = "Thank you so much for inviting me! I'm keeping my evenings quiet this week to recharge, though let's catch coffee next week.",
                    whyItWorks = "Appreciative, unambiguous, zero guilt spiral."
                )
            ),
            commonMistakes = listOf(
                EnglishMistakeContrast(
                    awkwardOrLiteral = "I'm so sorry, maybe I can try, well actually probably not because...",
                    naturalCorrection = "Thanks for asking — I won't be able to make it on Thursday, hope it goes great!",
                    whyCorrectionWorks = "A clear 'won't be able to' leaves zero false hope and ends gracefully."
                )
            ),
            speakingCue = EnglishSpeakingCue(
                promptTitle = "Deliver a kind, firm boundary in under 15 seconds",
                targetSeconds = 45,
                lowEnergySeconds = 25,
                modelLines = listOf(
                    "Thanks for thinking of me for this.",
                    "My schedule is full right now, so I'm going to pass, though I appreciate you asking!"
                ),
                stressNote = "Keep your tone warm and settled — no nervous upward inflection at the end.",
                rhythmTip = "Say the 'no' sentence cleanly and STOP — resist filling the silence with excuses.",
                checklistPrompts = listOf(
                    "Did I thank them briefly?",
                    "Did I avoid inventing fragile excuses?"
                )
            ),
            exercises = listOf(
                EnglishExerciseSpec(
                    id = "ex_l3_5_c",
                    kind = "choice",
                    prompt = "What weakens a spoken boundary most often?",
                    options = listOf(
                        EnglishExerciseOption("a", "Thanking the person before saying no.", "Warmth actually strengthens trust."),
                        EnglishExerciseOption("b", "Over-explaining with vague 'maybe / probably not' excuses.", "Signals doubt and invites persuasion."),
                        EnglishExerciseOption("c", "Pausing briefly after stating your limit.", "Pausing shows calm confidence.")
                    ),
                    correctOptionId = "b",
                    hint = "Clear + brief > long justification.",
                    explanation = "A kind, firm 'I won't be able to take that on' closes the loop cleanly."
                )
            ),
            lowEnergyTip = "Pocket phrase: 'I'm tapped out this week, so I'll pass — thank you for asking!'",
            recallQuestion = "Why does avoiding fragile excuses strengthen a boundary?",
            recallAnswer = "Excuses invite negotiation; brief warmth plus a plain limit keeps trust intact."
        ),

        // LEVEL 4
        EnglishLessonSpec(
            id = "l_4_three_beat_story",
            levelId = "level_4_connection",
            moduleId = "mod_4_1_storytelling",
            order = 1,
            title = "Everyday Storytelling: Setup, Twist & Takeaway",
            dimensionId = "explaining_ideas",
            estimatedMinutes = 8,
            objective = "Tell an engaging 45-second everyday story without getting lost in irrelevant backstory.",
            plainExplanation = "Great conversational storytellers aren't dramatic actors — they simply trim clutter. Use 3 beats: 1) Setup (where/what you expected), 2) Turn (the surprise or snag), 3) Landing (how it ended or felt).",
            corePattern = "Setup ('So yesterday I tried...') -> Turn ('Turns out...') -> Landing ('Lesson learned: ...')",
            examples = listOf(
                EnglishDialogueExample(
                    context = "Sharing a funny small mistake with a friend",
                    naturalLine = "So yesterday I rushed out early to beat the line at the bakery — turns out I stood outside for five minutes before realizing it's closed on Mondays! Ended up getting a great bagel around the corner instead.",
                    whyItWorks = "40 seconds, clear picture, crisp landing with zero unnecessary street details."
                )
            ),
            commonMistakes = listOf(
                EnglishMistakeContrast(
                    awkwardOrLiteral = "First I woke up at 7:02, brushed my teeth, wore blue socks, no maybe gray...",
                    naturalCorrection = "So I hurried over before 8 to grab bread — only to realize the place is shut Mondays!",
                    whyCorrectionWorks = "Skip details that don't change the turn or landing."
                )
            ),
            speakingCue = EnglishSpeakingCue(
                promptTitle = "Tell a real 3-beat mini-story from your week under 60 seconds",
                targetSeconds = 60,
                lowEnergySeconds = 30,
                modelLines = listOf(
                    "Setup: So earlier this week I planned a super quiet morning.",
                    "Turn: Turns out my neighbor started sanding furniture right outside.",
                    "Landing: In the end, I took my notebook to the park and got more done than usual."
                ),
                stressNote = "Lighten your voice slightly on 'Turns out...' and settle calmly on 'In the end...'.",
                rhythmTip = "Use signpost words: 'So...', 'Turns out...', 'In the end...'.",
                checklistPrompts = listOf(
                    "Did I start right near the action instead of long backstory?",
                    "Did the listener clearly hear the Turn and Landing?"
                )
            ),
            exercises = listOf(
                EnglishExerciseSpec(
                    id = "ex_l4_1_d",
                    kind = "open_draft",
                    prompt = "Write a 3-sentence story from real life using Setup -> Turns out -> In the end.",
                    hint = "Pick something tiny (a commute surprise, recipe, or lucky find).",
                    explanation = "Practicing 3-beat stories trains concise, vivid speaking.",
                    keywordSignals = listOf("turns out", "ended up", "in the end", "but", "so"),
                    sampleStrongResponse = "So I tried making sourdough for the first time on Sunday. Turns out I forgot the salt completely! In the end, toasted slices with salted butter still tasted great."
                )
            ),
            lowEnergyTip = "Share just a 2-sentence micro-story: 'Tried X today — turned out Y!'",
            recallQuestion = "What are the 3 beats that keep everyday stories engaging?",
            recallAnswer = "Setup (quick context) -> Turn ('Turns out / Suddenly...') -> Landing ('In the end...')."
        ),
        EnglishLessonSpec(
            id = "l_4_join_conversation",
            levelId = "level_4_connection",
            moduleId = "mod_4_1_storytelling",
            order = 2,
            title = "Joining & Bridging Ongoing Conversations",
            dimensionId = "social_disagreement",
            estimatedMinutes = 7,
            objective = "Enter small group chats smoothly and pivot topics naturally without interrupting awkwardly.",
            plainExplanation = "Joining an ongoing conversation feels awkward when you try to invent a brilliant opening. Instead, listen for 5 seconds, echo a key phrase they just said, and add one light reaction.",
            corePattern = "Sorry to jump in — are you folks talking about [topic]? / That reminds me of...",
            examples = listOf(
                EnglishDialogueExample(
                    context = "Stepping into a small circle at an event",
                    naturalLine = "Mind if I join? I caught you mentioning good hiking trails nearby — have you tried the ridge loop?",
                    whyItWorks = "Shows polite awareness and connects right into their active thread."
                )
            ),
            commonMistakes = listOf(
                EnglishMistakeContrast(
                    awkwardOrLiteral = "Walking up silently for two minutes, then changing to a totally unrelated topic.",
                    naturalCorrection = "Hey, mind if I jump in? Wait, you just tried that cafe — how was it?",
                    whyCorrectionWorks = "Acknowledging their current topic makes joining feel organic."
                )
            ),
            speakingCue = EnglishSpeakingCue(
                promptTitle = "Practice a 2-sentence group join + topic bridge",
                targetSeconds = 60,
                lowEnergySeconds = 30,
                modelLines = listOf(
                    "Mind if I join in? I overheard you talking about great podcasts.",
                    "That actually reminds me — I've been looking for calm commute listens."
                ),
                stressNote = "Keep your volume friendly and match the group's energy.",
                rhythmTip = "Make eye contact first, ask 'Mind if I join?', then bridge.",
                checklistPrompts = listOf(
                    "Did I connect to what they were actually discussing?",
                    "Was my transition phrase smooth ('That reminds me...')?"
                )
            ),
            exercises = listOf(
                EnglishExerciseSpec(
                    id = "ex_l4_2_c",
                    kind = "choice",
                    prompt = "Two colleagues are chatting near coffee about weekend street markets. Best way to join?",
                    options = listOf(
                        EnglishExerciseOption("a", "Did you finish the spreadsheet yet?", "Jarring work interruption mid-casual break."),
                        EnglishExerciseOption("b", "Morning! Sounds like you're talking weekend markets — did you check out the Sunday one?", "Matches tone, acknowledges their topic, invites response."),
                        EnglishExerciseOption("c", "Stand silently smiling without saying hello.", "Can feel awkward for everyone.")
                    ),
                    correctOptionId = "b",
                    hint = "Bridge straight onto their active topic.",
                    explanation = "Bridging onto what people are already enjoying is the easiest social entry."
                )
            ),
            lowEnergyTip = "Even if you don't want to talk much, 'Mind if I listen in? Sounds interesting' works well.",
            recallQuestion = "What is the simplest rule when joining a group chat?",
            recallAnswer = "Listen briefly, ask warmly if you can join, and link straight onto the thread they are already on."
        ),
        EnglishLessonSpec(
            id = "l_4_misunderstandings",
            levelId = "level_4_connection",
            moduleId = "mod_4_2_unfamiliar_repair",
            order = 3,
            title = "Handling Misunderstandings & Mind Blanks Gracefully",
            dimensionId = "listening_followups",
            estimatedMinutes = 7,
            objective = "Recover smoothly when you miss a word, lose your phrasing mid-sentence, or get misunderstood.",
            plainExplanation = "Confident speakers don't avoid blanks — they narrate their way calmly out of them. Using a bridge phrase ('How do I put this...', 'What I mean is...') keeps listeners relaxed with you while your brain catches the right word.",
            corePattern = "Sorry, let me rephrase that — what I'm trying to say is [simpler words].",
            examples = listOf(
                EnglishDialogueExample(
                    context = "Forgetting an exact English noun mid-sentence",
                    naturalLine = "Wait, I blanked on the word — it's the thin paper you put under baked cookies... parchment paper!",
                    whyItWorks = "Describing purpose or shape lets the listener help cleanly without panic."
                ),
                EnglishDialogueExample(
                    context = "Realizing your phrasing sounded confusing",
                    naturalLine = "Let me say that a clearer way — I meant Tuesday morning, not afternoon.",
                    whyItWorks = "Calm self-correction sounds composed and reliable."
                )
            ),
            commonMistakes = listOf(
                EnglishMistakeContrast(
                    awkwardOrLiteral = "Freezing in panicked silence: 'Uh... uh... oh no, forget it, never mind.'",
                    naturalCorrection = "Hold on, the word slipped my mind — it's like a small notebook for groceries. Basically, a checklist.",
                    whyCorrectionWorks = "Circumlocution ('It's like...') + 'Basically...' keeps meaning moving."
                )
            ),
            speakingCue = EnglishSpeakingCue(
                promptTitle = "Describe an everyday object without using its name, then rephrase calmly",
                targetSeconds = 60,
                lowEnergySeconds = 30,
                modelLines = listOf(
                    "Oh, the word just slipped my mind — it's the metal flask that keeps tea hot all morning.",
                    "Let me put that simpler: I'll send the draft before dinner."
                ),
                stressNote = "Stay unhurried when you say 'Hold on, let me rephrase that'.",
                rhythmTip = "Buy 2 seconds comfortably with 'Let me think how to phrase this...'.",
                checklistPrompts = listOf(
                    "Did I stay calm and avoid saying 'never mind'?",
                    "Did I describe what it does in simple words?"
                )
            ),
            exercises = listOf(
                EnglishExerciseSpec(
                    id = "ex_l4_3_u",
                    kind = "upgrade",
                    prompt = "You realize the listener thinks you meant Friday instead of Thursday. Best repair line?",
                    options = listOf(
                        EnglishExerciseOption("a", "No, you didn't listen properly, I said Thursday.", "Blaming creates instant defensiveness."),
                        EnglishExerciseOption("b", "Oh, let me clarify — I meant Thursday the 14th, sorry if that sounded unclear!", "Friendly ownership + exact date fixes the mix-up effortlessly."),
                        EnglishExerciseOption("c", "Say nothing and adjust your own week silently.", "Causes real scheduling harm.")
                    ),
                    correctOptionId = "b",
                    hint = "Use 'Let me clarify...' + exact detail.",
                    explanation = "Gentle repair ('Oh, let me clarify...') protects the relationship and fixes the fact immediately."
                )
            ),
            lowEnergyTip = "Pocket saver: 'Let me say that in simpler words: ...'",
            recallQuestion = "What do you do when an English word vanishes mid-sentence?",
            recallAnswer = "Name the blank calmly ('word slipped my mind') and describe what the thing does or feels like."
        ),
        EnglishLessonSpec(
            id = "l_4_unfamiliar_rooms",
            levelId = "level_4_connection",
            moduleId = "mod_4_2_unfamiliar_repair",
            order = 4,
            title = "Confidence in Unfamiliar Conversations",
            dimensionId = "social_disagreement",
            estimatedMinutes = 7,
            objective = "Stay grounded in new environments (clinics, networking, local shops, interviews) with calm curiosity.",
            plainExplanation = "Unfamiliar rooms feel intimidating because our brain tries to script the whole encounter beforehand. Instead, use the Curiosity Shift: carry 2 reliable check-in lines and let the other person explain how their space works.",
            corePattern = "It's actually my first time here — how does [check-in / process] usually work?",
            examples = listOf(
                EnglishDialogueExample(
                    context = "Arriving at a new community class or office",
                    naturalLine = "Hi there, it's my first time at this studio — is there anywhere special I should sign in?",
                    whyItWorks = "Admitting 'first time' invites instant warmth and clear guidance."
                )
            ),
            commonMistakes = listOf(
                EnglishMistakeContrast(
                    awkwardOrLiteral = "Pretending you know where to go and ending up stressed in the wrong line.",
                    naturalCorrection = "Hey, first time visiting here — could you point me to check-in?",
                    whyCorrectionWorks = "People genuinely enjoy helping newcomers when asked cleanly."
                )
            ),
            speakingCue = EnglishSpeakingCue(
                promptTitle = "Voice 2 grounded questions for an unfamiliar situation",
                targetSeconds = 60,
                lowEnergySeconds = 30,
                modelLines = listOf(
                    "Hi! I'm new to how this neighborhood co-op runs — how does pickup usually work?",
                    "Thanks for patience while I get oriented — what's the best next step?"
                ),
                stressNote = "Drop your shoulders slightly before speaking — breath steadies pitch.",
                rhythmTip = "Speak 10% slower than your anxious internal tempo.",
                checklistPrompts = listOf(
                    "Did I ask cleanly instead of guessing silently?",
                    "Did my pacing stay calm?"
                )
            ),
            exercises = listOf(
                EnglishExerciseSpec(
                    id = "ex_l4_4_d",
                    kind = "open_draft",
                    prompt = "Draft an opener for walking into an unfamiliar clinic, meetup, or office for the very first time.",
                    hint = "Combine 'Hi, it's my first time...' with one practical question.",
                    explanation = "Honesty up front melts social pressure immediately.",
                    keywordSignals = listOf("first time", "new", "work", "how", "?"),
                    sampleStrongResponse = "Hi! It's actually my first time here today — how does the check-in process usually work?"
                )
            ),
            lowEnergyTip = "One golden line works everywhere: 'Hi, first time here — where do I start?'",
            recallQuestion = "Why does saying 'It's my first time here' lower conversation anxiety?",
            recallAnswer = "It removes pressure to act like an expert and invites warm, clear guidance from the listener."
        ),
        EnglishLessonSpec(
            id = "l_4_calm_repair",
            levelId = "level_4_connection",
            moduleId = "mod_4_2_unfamiliar_repair",
            order = 5,
            title = "Checking Tone & Navigating Awkward Moments",
            dimensionId = "social_disagreement",
            estimatedMinutes = 6,
            objective = "Acknowledge awkward pauses or tense moments calmly so tension fades instead of growing.",
            plainExplanation = "When a silence or minor misunderstanding makes a conversation tight, gently naming reality diffuses the room faster than forcing fake cheerfulness.",
            corePattern = "That came out clumsier than I meant — what I appreciate is [truth] / Let's reset for a second.",
            examples = listOf(
                EnglishDialogueExample(
                    context = "After accidentally talking at the same time on a call",
                    naturalLine = "Haha, classic call delay — go ahead first, I'll follow right after!",
                    whyItWorks = "Light humor + yielding politely clears overlap in 2 seconds."
                )
            ),
            commonMistakes = listOf(
                EnglishMistakeContrast(
                    awkwardOrLiteral = "Talking faster and louder after an awkward pause.",
                    naturalCorrection = "Sorry, didn't mean to talk over you — please go ahead.",
                    whyCorrectionWorks = "A relaxed pause and passing the floor back restores instant ease."
                )
            ),
            speakingCue = EnglishSpeakingCue(
                promptTitle = "Practice smoothly yielding or resetting a minor hiccup",
                targetSeconds = 45,
                lowEnergySeconds = 25,
                modelLines = listOf(
                    "Oh sorry, go ahead — I didn't mean to cut you off!",
                    "That came out blunt, sorry — I just meant we have a tight deadline."
                ),
                stressNote = "Keep your tone warm on 'go ahead' and 'blunt'.",
                rhythmTip = "Wait a full second after yielding so they actually feel invited to speak.",
                checklistPrompts = listOf(
                    "Did I pass the floor cleanly?",
                    "Did I keep humor or warmth light without spiraling into ten apologies?"
                )
            ),
            exercises = listOf(
                EnglishExerciseSpec(
                    id = "ex_l4_5_c",
                    kind = "choice",
                    prompt = "You both start speaking at once on a video call. Smooth response?",
                    options = listOf(
                        EnglishExerciseOption("a", "Speak louder so the other person stops.", "Creates subtle friction."),
                        EnglishExerciseOption("b", "Oh, go right ahead! I'll chime in after you.", "Warm, gracious, instant reset."),
                        EnglishExerciseOption("c", "Mute permanently and never bring your point up.", "Costs your valuable contribution.")
                    ),
                    correctOptionId = "b",
                    hint = "Yield graciously, then speak after them.",
                    explanation = "'Go ahead, I'll follow right after' holds space cleanly for both voices."
                )
            ),
            lowEnergyTip = "'Oops, delay — go ahead!' solves 90% of call overlaps.",
            recallQuestion = "What is the best reaction after accidentally interrupting someone?",
            recallAnswer = "Briefly apologize once, say 'Go ahead — please finish your thought,' and wait calmly."
        ),

        // LEVEL 5
        EnglishLessonSpec(
            id = "l_5_build_and_pivot",
            levelId = "level_5_fluency",
            moduleId = "mod_5_1_discussions",
            order = 1,
            title = "Participating in Group Discussions & Building on Others",
            dimensionId = "listening_followups",
            estimatedMinutes = 8,
            objective = "Enter active discussions, link your idea to a previous speaker's point, and summarize concisely.",
            plainExplanation = "Fluent discussion participants rarely drop completely unrelated monologues. They hook onto the last point ('Building on what Maya said...'), add ONE clear angle, and invite reactions.",
            corePattern = "Building on what [Name] mentioned, I'd add [one angle] — what do others think?",
            examples = listOf(
                EnglishDialogueExample(
                    context = "Contributing in a team meeting",
                    naturalLine = "To build on Maya's point about speed — keeping the form to three fields might cut drop-offs in half. Has anyone seen numbers on mobile?",
                    whyItWorks = "Gives credit, states a concrete idea concisely, and loops the group back in."
                )
            ),
            commonMistakes = listOf(
                EnglishMistakeContrast(
                    awkwardOrLiteral = "Ignore the last 3 people and say 'Well my idea is completely different...'",
                    naturalCorrection = "I see that angle too — another way to look at it is...",
                    whyCorrectionWorks = "Bridging phrases ('another way to look at it') earn attention before introducing contrast."
                )
            ),
            speakingCue = EnglishSpeakingCue(
                promptTitle = "Deliver a 25-second meeting bridge + concrete suggestion",
                targetSeconds = 60,
                lowEnergySeconds = 30,
                modelLines = listOf(
                    "Building on what Sam raised about timing — could we test a smaller pilot this Friday?",
                    "That way we get real feedback before committing the whole week."
                ),
                stressNote = "Stress the bridge name ('Sam') and your core proposal ('smaller pilot').",
                rhythmTip = "Keep contributions under 30 seconds in fast discussions.",
                checklistPrompts = listOf(
                    "Did I connect to a prior point cleanly?",
                    "Did I keep my proposal crisp and actionable?"
                )
            ),
            exercises = listOf(
                EnglishExerciseSpec(
                    id = "ex_l5_1_d",
                    kind = "open_draft",
                    prompt = "Draft a 2-sentence group comment building on a colleague's idea ('Priya suggested shortening onboarding') while adding your suggestion ('add a 1-minute example video').",
                    hint = "Start with 'Building on Priya's point...' or 'Going off what Priya said...'",
                    explanation = "Co-building signals fluency and collaborative leadership.",
                    keywordSignals = listOf("priya", "build", "add", "could", "?"),
                    sampleStrongResponse = "Building on Priya's point about shorter onboarding, we could pair it with a 1-minute example walkthrough. Would that cover most common questions?"
                )
            ),
            lowEnergyTip = "Short value add: 'I second that — especially the part about ___.'",
            recallQuestion = "Why does 'Building on what [Name] said...' boost your impact in discussions?",
            recallAnswer = "It proves you were listening closely and invites the whole room to connect your idea to theirs."
        ),
        EnglishLessonSpec(
            id = "l_5_disagree_respectfully",
            levelId = "level_5_fluency",
            moduleId = "mod_5_1_discussions",
            order = 2,
            title = "Disagreeing Respectfully Without Tension",
            dimensionId = "social_disagreement",
            estimatedMinutes = 8,
            objective = "Challenge an assumption or propose a different path while protecting warmth and mutual respect.",
            plainExplanation = "Disagreeing strongly in fluent English uses 'Steelman + Pivot': validate the smart part of their intention FIRST ('I get why X matters...'), avoid the hard crash of 'Yes, but...', and pivot smoothly with 'At the same time...' or 'Where I hesitate is...'.",
            corePattern = "I see why [their goal] makes sense. Where I hesitate is [concern] — what if we [alternative]?",
            examples = listOf(
                EnglishDialogueExample(
                    context = "Disagreeing gently on launch timing",
                    naturalLine = "I totally get wanting to ship before the holiday. Where I hesitate is skipping mobile QA — could we launch Tuesday morning instead so we catch obvious bugs?",
                    whyItWorks = "Respects their goal while naming the exact risk and offering a constructive path."
                )
            ),
            commonMistakes = listOf(
                EnglishMistakeContrast(
                    awkwardOrLiteral = "You're wrong, that makes zero sense and will break everything.",
                    naturalCorrection = "I see it slightly differently — if we rush Friday, support tickets might spike Monday.",
                    whyCorrectionWorks = "Critiques the outcome/risk ('if we rush...'), never the speaker's intelligence."
                )
            ),
            speakingCue = EnglishSpeakingCue(
                promptTitle = "Speak a calm Steelman + Pivot disagreement aloud",
                targetSeconds = 60,
                lowEnergySeconds = 30,
                modelLines = listOf(
                    "I appreciate why you want to keep the policy broad.",
                    "Where I see it a bit differently is how new folks might read it.",
                    "What if we add two concrete examples at the bottom?"
                ),
                stressNote = "Keep your tone steady and matter-of-fact on 'Where I see it differently'.",
                rhythmTip = "Replace 'but' with 'at the same time' or 'where I hesitate is...'.",
                checklistPrompts = listOf(
                    "Did I validate their good intent first?",
                    "Did I focus on the idea/risk instead of attacking the person?",
                    "Did I suggest a constructive option?"
                )
            ),
            exercises = listOf(
                EnglishExerciseSpec(
                    id = "ex_l5_2_u",
                    kind = "upgrade",
                    prompt = "A teammate says 'Let's cancel user testing to save 2 days.' How do you disagree constructively?",
                    options = listOf(
                        EnglishExerciseOption("a", "That's a terrible idea, nobody skips testing.", "Dismissive and triggers defensive pushback."),
                        EnglishExerciseOption("b", "I hear you on saving two days — where I hesitate is flying blind on the checkout flow. What if we run 3 quick 15-minute tests tomorrow morning?", "Validates speed goal + names specific risk + proposes light compromise."),
                        EnglishExerciseOption("c", "Okay, sure, if you think so.", "Abandons an important risk silently.")
                    ),
                    correctOptionId = "b",
                    hint = "Validate goal + name concern + propose workable alternative.",
                    explanation = "Steelman + Pivot keeps collaboration strong even when opinions clash."
                ),
                EnglishExerciseSpec(
                    id = "ex_l5_2_d",
                    kind = "open_draft",
                    prompt = "Write a respectful disagreement when someone suggests adding 5 new features right before a deadline.",
                    hint = "Use 'I get why...' + 'Where I hesitate is...' + 'What if we...'",
                    explanation = "Practicing diplomatic pushback builds quiet executive fluency.",
                    keywordSignals = listOf("see", "get", "hesitate", "what if", "different"),
                    sampleStrongResponse = "I get why those extra features look exciting. Where I hesitate is squeezing five changes into three days — what if we ship the core reliably first and queue the extras for Monday?"
                )
            ),
            lowEnergyTip = "Short diplomatic pushback: 'I see the upside — my only hesitation is ___.'",
            recallQuestion = "Why does 'Where I hesitate is...' work better than 'Yes, but you're wrong'?",
            recallAnswer = "It avoids framing the talk as a fight and draws attention calmly to a specific practical risk."
        ),
        EnglishLessonSpec(
            id = "l_5_complex_ideas_plain",
            levelId = "level_5_fluency",
            moduleId = "mod_5_2_complex_fluency",
            order = 3,
            title = "Explaining Complex Ideas Simply (Analogy + Example)",
            dimensionId = "explaining_ideas",
            estimatedMinutes = 8,
            objective = "Explain a technical, financial, or nuanced concept clearly to someone outside your field.",
            plainExplanation = "True mastery sounds simple, not jargon-heavy. When explaining a complex idea aloud, follow 3 steps: 1) Headline in 1 plain sentence, 2) Everyday analogy ('Think of it like...'), 3) Check understanding ('Does that picture make sense?').",
            corePattern = "In plain terms, [Core idea]. Think of it like [everyday analogy]. In practice, that means [result].",
            examples = listOf(
                EnglishDialogueExample(
                    context = "Explaining spaced repetition to a friend",
                    naturalLine = "In plain words, it's timing your reviews right before you forget. Think of it like watering a plant when the soil just gets dry — instead of flooding it ten times on day one.",
                    whyItWorks = "Zero technical terms, visual mental model anyone immediately grasps."
                )
            ),
            commonMistakes = listOf(
                EnglishMistakeContrast(
                    awkwardOrLiteral = "Dumping 4 acronyms in sentence one without context.",
                    naturalCorrection = "Basically, it works like a two-lock safe: you need both keys before opening.",
                    whyCorrectionWorks = "A relatable picture unlocks understanding first; details can follow only if they ask."
                )
            ),
            speakingCue = EnglishSpeakingCue(
                promptTitle = "Explain a complex work or study idea in 3 plain sentences",
                targetSeconds = 90,
                lowEnergySeconds = 40,
                modelLines = listOf(
                    "In plain terms, encryption scrambles a note so only your key can read it.",
                    "Think of it like locking a diary in a steel box before mailing it.",
                    "So even if someone grabs the envelope, all they see is gibberish."
                ),
                stressNote = "Pause clearly after your 1-sentence headline before offering the analogy.",
                rhythmTip = "Check your listener's face or ask 'Does that analogy track?'",
                checklistPrompts = listOf(
                    "Did I drop unnecessary jargon?",
                    "Did I use one concrete everyday comparison ('Think of it like...')?",
                    "Could an intelligent 12-year-old follow my explanation cleanly?"
                )
            ),
            exercises = listOf(
                EnglishExerciseSpec(
                    id = "ex_l5_3_c",
                    kind = "choice",
                    prompt = "You need to explain 'compounding habits' to a busy neighbor. Which opening lands fastest?",
                    options = listOf(
                        EnglishExerciseOption("a", "Nonlinear exponential behavioral trajectories dictate cumulative marginal utility.", "Dense jargon creates instant distance."),
                        EnglishExerciseOption("b", "Think of small habits like saving five dollars a week — tiny on Tuesday, surprising by December.", "Clear everyday analogy + memorable contrast."),
                        EnglishExerciseOption("c", "Read this 400-page neuroscience textbook first.", "Refuses to translate.")
                    ),
                    correctOptionId = "b",
                    hint = "Look for an everyday picture ('Think of it like...').",
                    explanation = "Analogies bridge expert knowledge into warm everyday conversation."
                ),
                EnglishExerciseSpec(
                    id = "ex_l5_3_d",
                    kind = "open_draft",
                    prompt = "Explain ONE topic you know well (budgeting, backups, muscle recovery, or cooking) using 'In plain terms... Think of it like...'",
                    hint = "Skip technical terms; focus on what it does for a real person.",
                    explanation = "Feynman plain-language translation is the capstone of confident English fluency.",
                    keywordSignals = listOf("like", "plain", "means", "basically"),
                    sampleStrongResponse = "In plain terms, backing up data means keeping a second copy somewhere safe. Think of it like having a spare house key with a trusted friend in case your main key snaps."
                )
            ),
            lowEnergyTip = "One-line Feynman check: 'Basically, it's like [familiar thing], except [difference].'",
            realWorldChallenge = "Explain one idea from your day to someone in 2 simple sentences using an everyday comparison.",
            prerequisiteLessonIds = listOf("l_5_disagree_respectfully"),
            recallQuestion = "What 3 steps turn a complicated topic into clear fluent English?",
            recallAnswer = "1) Plain-language headline, 2) Everyday analogy ('Think of it like...'), 3) Check if it clicks."
        ),

        // LEVEL 6 — ADVANCED COMMUNICATION
        EnglishLessonSpec(
            id = "l_6_audience_adaptation",
            levelId = "level_6_advanced",
            moduleId = "mod_6_1_persuasion_audience",
            order = 1,
            title = "Adapting Tone & Register for Different Audiences",
            dimensionId = "clarity_pacing",
            estimatedMinutes = 8,
            objective = "Adjust vocabulary, directness, and framing smoothly between friends, teammates, and leadership.",
            whyItMatters = "Using casual slang in a formal briefing undermines authority, while stiff memos make friendships feel distant. Audience awareness is the hallmark of fluent maturity.",
            plainExplanation = "Say the same core truth three different ways: warm & concise with friends, structured & actionable with peers, and outcome-first with decision-makers.",
            corePattern = "Headline for the listener's priority -> match formality -> close with the next relevant step.",
            examples = listOf(
                EnglishDialogueExample(
                    context = "Same update to a friend vs. executive lead",
                    naturalLine = "Peer: 'We hit a snag on the export — pushing QA to Thursday.' Lead: 'To protect release quality, we're moving launch from Wednesday to Thursday; risk is contained.'",
                    whyItWorks = "Identical honest fact framed for what each listener cares about most."
                )
            ),
            commonMistakes = listOf(
                EnglishMistakeContrast(
                    awkwardOrLiteral = "Reading a 10-minute raw troubleshooting log to a busy stakeholder.",
                    naturalCorrection = "Bottom line up front: checkout is stable again, and we added a safeguard against repeats.",
                    whyCorrectionWorks = "Leading with the bottom line respects attention; technical details stay optional."
                )
            ),
            speakingCue = EnglishSpeakingCue(
                promptTitle = "Deliver one update twice: once casual, once executive",
                targetSeconds = 90,
                lowEnergySeconds = 40,
                modelLines = listOf(
                    "Casual: 'Hey, I'm running 15 minutes behind — traffic froze.'",
                    "Executive: 'Quick heads-up: I'll join at 10:15. Please kick off item one without me.'"
                ),
                stressNote = "Keep executive updates crisp and unhurried; avoid sounding flustered or overly apologetic.",
                rhythmTip = "Drop filler intros ('I just wanted to quickly reach out to say...').",
                checklistPrompts = listOf(
                    "Did I lead with the listener's main takeaway?",
                    "Did the tone match the relationship?"
                )
            ),
            exercises = listOf(
                EnglishExerciseSpec(
                    id = "ex_l6_1_fb",
                    kind = "fill_blank",
                    prompt = "Complete this polished executive framing so it sounds calm and outcome-focused:",
                    blankTemplate = "Bottom line ____ front: the draft is ready for review tomorrow morning.",
                    acceptedAlternatives = listOf("up"),
                    hint = "Classic 4-word executive phrase meaning 'headline first'.",
                    explanation = "'Bottom line up front' (BLUF) signals clarity and confidence immediately.",
                    sampleStrongResponse = "Bottom line up front: the draft is ready for review tomorrow morning."
                ),
                EnglishExerciseSpec(
                    id = "ex_l6_1_d",
                    kind = "sentence_build",
                    prompt = "Rewrite this casual text into a polite, clear stakeholder update: 'Hey the printer broke so no handouts today oops.'",
                    hint = "Keep it concise, state the impact, and give the practical alternative.",
                    explanation = "Calm ownership + alternative solution reads as reliable and mature.",
                    keywordSignals = listOf("digital", "link", "send", "share", "slide", "today", "unavailable"),
                    sampleStrongResponse = "Quick heads-up: our office printer is unavailable today, so I've shared the digital copy ahead of the meeting."
                )
            ),
            lowEnergyTip = "Ask yourself one question before speaking: 'What is the one sentence they actually need first?'",
            realWorldChallenge = "Send or say one message today using 'Bottom line / Quick takeaway:' in the first sentence.",
            prerequisiteLessonIds = listOf("l_5_complex_ideas_plain"),
            recallQuestion = "How does an executive update differ from a peer update?",
            recallAnswer = "It leads with the outcome, impact, and clear next step instead of chronological troubleshooting."
        ),
        EnglishLessonSpec(
            id = "l_6_persuasion_framing",
            levelId = "level_6_advanced",
            moduleId = "mod_6_2_critical_presentation",
            order = 1,
            title = "Persuasion & Nuanced Argumentation (Claim → Reason → Tradeoff)",
            dimensionId = "explaining_ideas",
            estimatedMinutes = 9,
            objective = "Present a convincing recommendation honestly by naming both the benefit and one real tradeoff.",
            whyItMatters = "One-sided pitches trigger skepticism. Naming the tradeoff calmly before anyone asks makes listeners trust your judgment far more deeply.",
            plainExplanation = "Use a 3-part frame: 1) Clear recommendation, 2) Strongest practical reason, 3) Honest tradeoff + mitigation.",
            corePattern = "I recommend [option] because [core payoff]. The main tradeoff is [cost/risk], which we can manage by [safeguard].",
            examples = listOf(
                EnglishDialogueExample(
                    context = "Proposing a phased rollout",
                    naturalLine = "I recommend rolling out to ten percent first because it protects reliability. The tradeoff is waiting two extra days for full launch, which keeps support calm.",
                    whyItWorks = "Balances conviction with realism — sounds thoughtful rather than pushy."
                )
            ),
            commonMistakes = listOf(
                EnglishMistakeContrast(
                    awkwardOrLiteral = "My idea is definitely perfect with zero downsides, just approve it.",
                    naturalCorrection = "It adds one extra day upfront, though it saves us a full week of rework later.",
                    whyCorrectionWorks = "Acknowledging real costs earns immediate credibility."
                )
            ),
            speakingCue = EnglishSpeakingCue(
                promptTitle = "Pitch a 3-part decision aloud with calm conviction",
                targetSeconds = 90,
                lowEnergySeconds = 45,
                modelLines = listOf(
                    "I recommend simplifying the onboarding form to three questions.",
                    "More people will finish cleanly, and the tradeoff is asking for optional preferences later."
                ),
                stressNote = "Lower your pitch slightly at the end of your recommendation to sound grounded.",
                rhythmTip = "Take a full breath right before 'The tradeoff is...'.",
                checklistPrompts = listOf(
                    "Did I state a clear recommendation instead of hedging endlessly?",
                    "Did I honestly name one tradeoff?"
                )
            ),
            exercises = listOf(
                EnglishExerciseSpec(
                    id = "ex_l6_2_ord",
                    kind = "order_words",
                    prompt = "Arrange these blocks into a strong Claim -> Reason -> Tradeoff recommendation:",
                    wordBankTokens = listOf("which keeps the schedule steady.", "I recommend piloting first", "The main tradeoff is a slower start,", "so we catch issues early."),
                    expectedOrderTokens = listOf("I recommend piloting first", "so we catch issues early.", "The main tradeoff is a slower start,", "which keeps the schedule steady."),
                    hint = "Start with 'I recommend...', give the benefit, then acknowledge the tradeoff.",
                    explanation = "Leading with recommendation + naming the tradeoff builds trust fast.",
                    sampleStrongResponse = "I recommend piloting first so we catch issues early. The main tradeoff is a slower start, which keeps the schedule steady."
                ),
                EnglishExerciseSpec(
                    id = "ex_l6_2_d",
                    kind = "open_draft",
                    prompt = "Propose one improvement at home, study, or work using Claim + Reason + Tradeoff.",
                    hint = "Include 'I recommend...' or 'I suggest...' plus 'tradeoff' or 'downside'.",
                    explanation = "Balanced persuasion sounds confident and trustworthy across cultures.",
                    keywordSignals = listOf("recommend", "suggest", "tradeoff", "trade-off", "downside", "though"),
                    sampleStrongResponse = "I recommend batching email twice a day so we can focus deeply. The tradeoff is slightly slower instant replies, though urgent messages can still use phone."
                )
            ),
            lowEnergyTip = "Short persuasion: 'My vote is [X] — small cost now, bigger relief later.'",
            realWorldChallenge = "Share one opinion today that names both why you like it AND one fair limitation.",
            prerequisiteLessonIds = listOf("l_6_audience_adaptation"),
            recallQuestion = "Why does naming a tradeoff make an argument MORE persuasive?",
            recallAnswer = "It shows balanced judgment and reduces defensiveness because listeners feel you already weighed the risks."
        ),
        EnglishLessonSpec(
            id = "l_6_pressure_qa",
            levelId = "level_6_advanced",
            moduleId = "mod_6_2_critical_presentation",
            order = 2,
            title = "Thinking Clearly Under Pressure & Unexpected Q&A",
            dimensionId = "listening_followups",
            estimatedMinutes = 9,
            objective = "Buy calm thinking space when caught off guard without rushing or guessing inaccurately.",
            whyItMatters = "High-pressure moments test poise more than vocabulary size. Pausing cleanly and acknowledging uncertainty earns far more respect than improvising a shaky answer.",
            plainExplanation = "Use the Bridge Pattern: 1) Buy 2 calm seconds ('That's a fair question — let me make sure I answer directly.'), 2) Anchor what you DO know, 3) Promise exact follow-up if needed.",
            corePattern = "Good question — the part I'm certain of is [known fact]. I'll confirm [unknown detail] and follow up by [time].",
            examples = listOf(
                EnglishDialogueExample(
                    context = "Asked a specific metric you don't recall",
                    naturalLine = "That's a useful angle — I don't want to guess the exact figure off the top of my head. Directionally it's trending up, and I'll send the exact number right after this call.",
                    whyItWorks = "Protects honesty, keeps calm momentum, and commits to concrete follow-through."
                )
            ),
            commonMistakes = listOf(
                EnglishMistakeContrast(
                    awkwardOrLiteral = "Uh um well maybe probably around 40% I think? Sorry I forgot.",
                    naturalCorrection = "I don't have the exact number in front of me, so let me verify and share it by 4 PM.",
                    whyCorrectionWorks = "Confident honesty outperforms anxious guessing every single time."
                )
            ),
            speakingCue = EnglishSpeakingCue(
                promptTitle = "Practice answering 2 surprise questions calmly",
                targetSeconds = 60,
                lowEnergySeconds = 30,
                modelLines = listOf(
                    "That's a fair point — give me one moment to put that clearly.",
                    "I don't want to guess the exact number; I'll confirm and follow up by tomorrow morning."
                ),
                stressNote = "Exhale silently for 1 beat before your bridge phrase — rushing betrays tension.",
                rhythmTip = "Speak 10% slower than normal during tough Q&A.",
                checklistPrompts = listOf(
                    "Did I pause cleanly instead of filling silence with 'uh/um'?",
                    "Did I avoid inventing a shaky guess?"
                )
            ),
            exercises = listOf(
                EnglishExerciseSpec(
                    id = "ex_l6_3_fb",
                    kind = "fill_blank",
                    prompt = "Fill in the natural English idiom meaning 'from memory without checking notes':",
                    blankTemplate = "I don't want to guess that number off the ____ of my head.",
                    acceptedAlternatives = listOf("top"),
                    hint = "Three-word idiom: 'off the ___ of my head'.",
                    explanation = "'Off the top of my head' sounds effortless and idiomatic in live conversation.",
                    sampleStrongResponse = "I don't want to guess that number off the top of my head."
                ),
                EnglishExerciseSpec(
                    id = "ex_l6_3_err",
                    kind = "error_correction",
                    prompt = "Replace the anxious guess with calm, credible honesty:",
                    erroneousSentence = "Uh sorry I forgot completely, maybe it is 500 or 1000, I don't know.",
                    acceptedAlternatives = listOf(
                        "I don't have the exact figure in front of me, so let me verify and follow up.",
                        "I don't want to guess the exact figure — I'll double-check and follow up.",
                        "Let me verify the exact number and get back to you."
                    ),
                    hint = "Name that you won't guess, and commit to checking and following up.",
                    explanation = "Calm commitment preserves credibility far better than apologetic guessing.",
                    sampleStrongResponse = "I don't have the exact figure in front of me, so let me verify and follow up."
                )
            ),
            lowEnergyTip = "Golden Q&A pocket line: 'Good question — let me double-check and give you an exact answer.'",
            realWorldChallenge = "Next time you're unsure in conversation, pause 2 seconds and say 'Let me check that so I give you an exact answer.'",
            prerequisiteLessonIds = listOf("l_6_persuasion_framing"),
            recallQuestion = "What are the 3 beats of answering a surprise question you aren't 100% sure about?",
            recallAnswer = "1) Calm bridge pause, 2) Share what you know cleanly without guessing, 3) Name when you'll confirm."
        )
    )

    val CONVERSATION_SCENARIOS: List<EnglishConversationScenarioSpec> = listOf(
        EnglishConversationScenarioSpec(
            id = "sc_introduce_self",
            title = "1. Introducing Yourself Naturally",
            category = "Foundations",
            difficultyLabel = "Level 1",
            dimensionId = "clarity_pacing",
            contextSummary = "You arrive early at a local evening workshop and sit beside someone friendly.",
            takeawayRule = "Name + brief context + light question beats rehearsed speeches every time.",
            turns = listOf(
                ScenarioTurnSpec(
                    turnIndex = 0,
                    speakerName = "Taylor",
                    speakerLine = "Hey! Mind if I grab this empty seat beside you?",
                    listenerCue = "Warm and casual — give a natural intro without apologizing.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Yes sit, I am sorry my English isn't good.", "Over-apologetic", false, "Polite intent, though apologizing early adds needless stiffness."),
                        ScenarioResponseChoice("b", "Of course, go right ahead! I'm Alex — is this your first workshop here?", "Warm & Natural", true, "Friendly permission + your name + effortless open question."),
                        ScenarioResponseChoice("c", "Seat is empty.", "Abrupt", false, "Grammatically okay, yet socially closed off.")
                    )
                ),
                ScenarioTurnSpec(
                    turnIndex = 1,
                    speakerName = "Taylor",
                    speakerLine = "Nice to meet you, Alex! Actually it's my second time — the speaker is great. What brought you out tonight?",
                    listenerCue = "Give a short Answer + 1 Detail + Bounce back.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "I've been focusing on communicating more clearly at work, so the topic stood out. What did you enjoy most last time?", "Balanced & Curious", true, "Answers directly with one concrete detail and invites Taylor's perspective."),
                        ScenarioResponseChoice("b", "Learning things.", "Too Vague", false, "Too short — gives Taylor nothing to build on."),
                        ScenarioResponseChoice("c", "My whole life story starts in 2018 when my manager...", "Too Long", false, "Save longer stories for later once rapport is built.")
                    )
                ),
                ScenarioTurnSpec(
                    turnIndex = 2,
                    speakerName = "Taylor",
                    speakerLine = "Last time they shared super practical templates! Oh, looks like they're about to start.",
                    listenerCue = "Wrap up smoothly before the talk begins.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Sounds promising — glad we bumped into each other! Catch you at the break.", "Smooth Closure", true, "Warm, relaxed closure that leaves the door open for later."),
                        ScenarioResponseChoice("b", "Be quiet now.", "Sharp", false, "Too blunt — softens better with 'looks like we're starting, chat after!'")
                    )
                )
            )
        ),
        EnglishConversationScenarioSpec(
            id = "sc_meet_someone_new",
            title = "2. Meeting Someone New Through a Friend",
            category = "Social Flow",
            difficultyLabel = "Level 1–2",
            dimensionId = "clarity_pacing",
            contextSummary = "A friend introduces you to Priya at a Saturday park picnic.",
            takeawayRule = "Link straight onto the mutual connection so opening talk feels easy.",
            turns = listOf(
                ScenarioTurnSpec(
                    turnIndex = 0,
                    speakerName = "Priya",
                    speakerLine = "Hey! I've heard so much about you from Jordan. Good to finally put a face to the name!",
                    listenerCue = "Match warmth and bridge through the shared connection.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Likewise! Everything good, I hope? How do you and Jordan know each other?", "Playful & Engaging", true, "Warm humor + natural open question through Jordan."),
                        ScenarioResponseChoice("b", "Thank you. Nice to meet you.", "Stiff", false, "Polite enough, though misses an easy hook to keep talking.")
                    )
                ),
                ScenarioTurnSpec(
                    turnIndex = 1,
                    speakerName = "Priya",
                    speakerLine = "Haha, only good stories! We met in a photography club two summers ago.",
                    listenerCue = "React warmly and ask an open 'How/What' follow-up.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Do you have a camera?", "Yes/No Trap", false, "Likely returns just 'Yeah.'"),
                        ScenarioResponseChoice("b", "Oh nice! What kind of things do you like shooting most around here?", "Open Follow-Up", true, "Specific curiosity invites an enthusiastic story.")
                    )
                ),
                ScenarioTurnSpec(
                    turnIndex = 2,
                    speakerName = "Priya",
                    speakerLine = "Mostly quiet street scenes early in the morning before crowds wake up.",
                    listenerCue = "Reflect back genuine interest.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Early light has such a calm vibe — I'd love to see some of your shots sometime.", "Warm Appreciation", true, "Reflects a detail ('early light') and deepens connection."),
                        ScenarioResponseChoice("b", "Okay, cool. Good luck.", "Abrupt End", false, "Closes conversation suddenly without acknowledging what Priya shared.")
                    )
                )
            )
        ),
        EnglishConversationScenarioSpec(
            id = "sc_everyday_small_talk",
            title = "3. Everyday Small Talk With a Neighbor",
            category = "Daily Life",
            difficultyLabel = "Level 2",
            dimensionId = "listening_followups",
            contextSummary = "You cross paths with your neighbor Leo waiting for the elevator.",
            takeawayRule = "Shared moment + brief check-in + zero pressure.",
            turns = listOf(
                ScenarioTurnSpec(
                    turnIndex = 0,
                    speakerName = "Leo",
                    speakerLine = "Morning! Wild weather shift overnight, huh?",
                    listenerCue = "Respond warmly to the shared moment.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Right? Felt like summer yesterday and suddenly it's jacket weather! How's your week starting off?", "Warm & Natural", true, "Echoes the weather briefly and opens an easy check-in."),
                        ScenarioResponseChoice("b", "Yes, 14 degrees Celsius.", "Robotic", false, "Fact-only answers end neighborly warmth.")
                    )
                ),
                ScenarioTurnSpec(
                    turnIndex = 1,
                    speakerName = "Leo",
                    speakerLine = "Busy already — trying to get errands done before noon. Heading to work?",
                    listenerCue = "Answer concisely + bounce cleanly.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Just stepping out for a quick coffee walk before I tackle emails. Hope your errands go smoothly!", "Crisp & Friendly", true, "Fits a 30-second elevator ride perfectly."),
                        ScenarioResponseChoice("b", "No.", "Too Curt", false, "One-word denials feel cold.")
                    )
                ),
                ScenarioTurnSpec(
                    turnIndex = 2,
                    speakerName = "Leo",
                    speakerLine = "Thanks! Have a good morning.",
                    listenerCue = "Warm parting note.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "You too, Leo — see you around!", "Warm Parting", true, "Natural everyday sign-off."),
                        ScenarioResponseChoice("b", "Goodbye sir.", "Over-Formal", false, "Too stiff for a friendly neighbor.")
                    )
                )
            )
        ),
        EnglishConversationScenarioSpec(
            id = "sc_ask_for_help",
            title = "4. Asking for Help & Clarifying Details",
            category = "Practical Needs",
            difficultyLabel = "Level 2",
            dimensionId = "listening_followups",
            contextSummary = "You are picking up a parcel at a busy counter and instructions on the notice are confusing.",
            takeawayRule = "Lead with a polite opener, ask clearly, and repeat back the key detail.",
            turns = listOf(
                ScenarioTurnSpec(
                    turnIndex = 0,
                    speakerName = "Desk Clerk",
                    speakerLine = "Next in line — how can I help you today?",
                    listenerCue = "State your need cleanly in one sentence.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Hi there — I'm trying to pick up a parcel, though the slip wasn't clear which window handles returns vs pickups.", "Clear & Polite", true, "Specific context lets the clerk help right away."),
                        ScenarioResponseChoice("b", "Why is your sign so bad? Give me my box.", "Tense", false, "Blaming slows help down.")
                    )
                ),
                ScenarioTurnSpec(
                    turnIndex = 1,
                    speakerName = "Desk Clerk",
                    speakerLine = "Oh yeah, blue slips go to Counter B around the corner after 2 PM, or grab a green ticket here for oversized.",
                    listenerCue = "Confirm ONLY the detail relevant to you calmly.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "What? Speak slowly!", "Sharp", false, "Sounds impatient instead of collaborative."),
                        ScenarioResponseChoice("b", "Got it — mine is a blue slip and it's after two, so Counter B around the corner, right?", "Smart Verification", true, "Confirms exact action politely.")
                    )
                ),
                ScenarioTurnSpec(
                    turnIndex = 2,
                    speakerName = "Desk Clerk",
                    speakerLine = "Yep, right past the yellow pillar — they'll get you sorted fast!",
                    listenerCue = "Thank them concisely.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Super clear — appreciate your help, thanks!", "Warm Appreciation", true, "Crisp and appreciative."),
                        ScenarioResponseChoice("b", "Okay whatever.", "Dismissive", false, "Lacks everyday courtesy.")
                    )
                )
            )
        ),
        EnglishConversationScenarioSpec(
            id = "sc_express_preferences",
            title = "5. Expressing Preferences With Friends",
            category = "Daily Life",
            difficultyLabel = "Level 2–3",
            dimensionId = "social_disagreement",
            contextSummary = "Deciding evening plans with two friends when you want a quieter setting.",
            takeawayRule = "Own your preference lightly and suggest a concrete alternative.",
            turns = listOf(
                ScenarioTurnSpec(
                    turnIndex = 0,
                    speakerName = "Sam",
                    speakerLine = "Want to hit that huge new arcade bar downtown tonight?",
                    listenerCue = "Express your preference warmly without judging their idea.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Actually, my ears are pretty tired this week — I'd love somewhere calmer where we can actually hear each other talk. How about the tea house on 4th?", "Warm Alternative", true, "Names your honest reason + keeps the vibe social + offers a solid option."),
                        ScenarioResponseChoice("b", "No, arcade bars are terrible.", "Harsh", false, "Judges what Sam suggested."),
                        ScenarioResponseChoice("c", "Sure I guess... (feels miserable all night)", "People-Pleasing", false, "Ignoring your real limit drains everyone.")
                    )
                ),
                ScenarioTurnSpec(
                    turnIndex = 1,
                    speakerName = "Sam",
                    speakerLine = "Oh fair enough! The tea house sounds nice — do they stay open past 9?",
                    listenerCue = "Reply cleanly and make next step easy.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Yep, open till 10:30 — I'll walk over around 7:30 if that works for both of you.", "Helpful & Decisive", true, "Locks plan smoothly."),
                        ScenarioResponseChoice("b", "Maybe, go check yourself.", "Unhelpful", false, "Sounds brusque.")
                    )
                ),
                ScenarioTurnSpec(
                    turnIndex = 2,
                    speakerName = "Sam",
                    speakerLine = "7:30 works great — see you there!",
                    listenerCue = "Confirm warmly.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Awesome — looking forward to catching up!", "Warm Sign-Off", true, "Great close.")
                    )
                )
            )
        ),
        EnglishConversationScenarioSpec(
            id = "sc_make_clear_requests",
            title = "6. Making Clear Work Requests & Deadlines",
            category = "Work & Study",
            difficultyLabel = "Level 3",
            dimensionId = "clarity_pacing",
            contextSummary = "Asking a teammate for updated budget numbers before tomorrow's review.",
            takeawayRule = "Clear context + exact deliverable + friendly timing beats vague nudges.",
            turns = listOf(
                ScenarioTurnSpec(
                    turnIndex = 0,
                    speakerName = "Jordan",
                    speakerLine = "Hey! Got a minute? Saw your message on Slack.",
                    listenerCue = "Frame what you need and WHY in two calm sentences.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Thanks! I'm pulling together tomorrow's 10 AM deck — could you drop your Q3 spend total in the sheet by 4 PM today?", "Crisp & Specific", true, "States reason ('tomorrow's 10 AM deck'), exact item, and clear time."),
                        ScenarioResponseChoice("b", "I need all your files soon please.", "Too Vague", false, "'All files' and 'soon' cause follow-up confusion.")
                    )
                ),
                ScenarioTurnSpec(
                    turnIndex = 1,
                    speakerName = "Jordan",
                    speakerLine = "Wait — I'm still waiting on one invoice, so total might shift slightly by morning.",
                    listenerCue = "Offer a calm fallback so the work stays unblocked.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Impossible, I need exact numbers today!", "Rigid", false, "Pushes pressure instead of problem-solving."),
                        ScenarioResponseChoice("b", "No problem — an estimate today is totally fine, and just flag that one pending line so I can note it.", "Practical Flexibility", true, "Solves the bottleneck smoothly without stress.")
                    )
                ),
                ScenarioTurnSpec(
                    turnIndex = 2,
                    speakerName = "Jordan",
                    speakerLine = "Oh great, that takes the pressure off! I'll put the estimate in right after lunch.",
                    listenerCue = "Appreciate and wrap cleanly.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Perfect — appreciate you jumping on it quickly!", "Warm Wrap", true, "Reinforces easy teamwork.")
                    )
                )
            )
        ),
        EnglishConversationScenarioSpec(
            id = "sc_handle_misunderstanding",
            title = "7. Resolving a Scheduling Misunderstanding",
            category = "Repair & Clarity",
            difficultyLabel = "Level 3–4",
            dimensionId = "listening_followups",
            contextSummary = "Your study partner messages asking why you weren't on the 3 PM call — you had 4 PM written down.",
            takeawayRule = "Fix the confusion warmly before arguing who misheard whom.",
            turns = listOf(
                ScenarioTurnSpec(
                    turnIndex = 0,
                    speakerName = "Chris",
                    speakerLine = "Hey, just hopped on the link — are we still on for 3?",
                    listenerCue = "Own the confusion calmly and suggest immediate action.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Oh shoot, let me clarify — I had 4 PM down on my end! Are you free right now if I jump on in two minutes, or should we keep 4?", "Composed Repair", true, "Zero blame, immediate practical options."),
                        ScenarioResponseChoice("b", "You definitely typed 3 wrong, check your chat.", "Blaming", false, "Starts an argument over a tiny slip.")
                    )
                ),
                ScenarioTurnSpec(
                    turnIndex = 1,
                    speakerName = "Chris",
                    speakerLine = "Haha, my fault too — I had 3 in my calendar! I can jump on now if that doesn't rush you.",
                    listenerCue = "Pick the timing that protects calm focus.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Actually, jumping on now works fine — give me 60 seconds to open my notes!", "Clear & Warm", true, "Smooth, friendly coordination."),
                        ScenarioResponseChoice("b", "Fine whatever.", "Cold", false, "Sounds annoyed.")
                    )
                ),
                ScenarioTurnSpec(
                    turnIndex = 2,
                    speakerName = "Chris",
                    speakerLine = "Sounds good, see you in the room in a minute!",
                    listenerCue = "Quick sign-off.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "See you shortly!", "Clean", true, "Simple and clear.")
                    )
                )
            )
        ),
        EnglishConversationScenarioSpec(
            id = "sc_join_discussion",
            title = "8. Joining a Group Team Discussion",
            category = "Work & Study",
            difficultyLabel = "Level 4",
            dimensionId = "listening_followups",
            contextSummary = "Your project group is debating how to welcome new community members smoothly.",
            takeawayRule = "Bridge onto a prior speaker's point, keep yours concise, invite input.",
            turns = listOf(
                ScenarioTurnSpec(
                    turnIndex = 0,
                    speakerName = "Elena",
                    speakerLine = "People seem overwhelmed by the 12-page welcome guide right when they sign up.",
                    listenerCue = "Build cleanly onto Elena's observation.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "To build on Elena's point — what if day one only sends a 3-step quickstart and saves the full guide for later?", "Constructive Bridge", true, "Validates Elena and pitches one light experiment."),
                        ScenarioResponseChoice("b", "Anyway, can we change the logo font?", "Off-Topic", false, "Breaks group focus.")
                    )
                ),
                ScenarioTurnSpec(
                    turnIndex = 1,
                    speakerName = "Marcus",
                    speakerLine = "I like keeping it simple, though won't people miss safety rules?",
                    listenerCue = "Address Marcus's valid concern directly.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Good catch — maybe step 1 of the quickstart IS the two essential safety notes, so nothing crucial gets buried.", "Thoughtful Synthesis", true, "Integrates his worry instead of brushing it aside."),
                        ScenarioResponseChoice("b", "Nobody reads rules anyway.", "Dismissive", false, "Undermines a serious concern.")
                    )
                ),
                ScenarioTurnSpec(
                    turnIndex = 2,
                    speakerName = "Elena",
                    speakerLine = "Oh, that solves both problems cleanly! Want to mock up those 3 bullets?",
                    listenerCue = "Accept or clarify scope confidently.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Happily — I'll share a quick 3-bullet draft tomorrow morning for feedback.", "Reliable Ownership", true, "Clear deliverable and timeline.")
                    )
                )
            )
        ),
        EnglishConversationScenarioSpec(
            id = "sc_disagree_respectfully",
            title = "9. Disagreeing Respectfully on Scope",
            category = "Fluent Dialogue",
            difficultyLabel = "Level 5",
            dimensionId = "social_disagreement",
            contextSummary = "A colleague suggests adding complex live charts 24 hours before a community demo.",
            takeawayRule = "Steelman their good intention -> Name practical risk -> Propose calm alternative.",
            turns = listOf(
                ScenarioTurnSpec(
                    turnIndex = 0,
                    speakerName = "Devon",
                    speakerLine = "Should we squeeze three live analytics charts onto the home screen before tomorrow's demo?",
                    listenerCue = "Respect the excitement while pushing back safely.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "I love how visual those charts would feel — where I hesitate is risking new bugs tonight before tomorrow's demo. What if we demo the core flow rock-solid and tease the chart mockup on the final slide?", "Steelman + Pivot", true, "Honors their visual instinct, protects stability, offers a strong compromise."),
                        ScenarioResponseChoice("b", "No, that's reckless and impossible.", "Sharp", false, "Turns collaboration adversarial."),
                        ScenarioResponseChoice("c", "Okay, I'll stay up till 3 AM breaking things.", "Silent Resentment", false, "Risks demo failure and burnout.")
                    )
                ),
                ScenarioTurnSpec(
                    turnIndex = 1,
                    speakerName = "Devon",
                    speakerLine = "Hmm, good point — breaking the demo tonight would hurt worse than missing extra visuals.",
                    listenerCue = "Reinforce shared alignment warmly.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Agreed — let's lock reliability first, and we can tackle the live charts right after tomorrow's feedback.", "Aligned Partnership", true, "Leaves both people feeling respected and united.")
                    )
                ),
                ScenarioTurnSpec(
                    turnIndex = 2,
                    speakerName = "Devon",
                    speakerLine = "Deal! Thanks for speaking up calmly on that.",
                    listenerCue = "Close smoothly.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Anytime — glad we talked it through!", "Warm Close", true, "Confident, gracious ending.")
                    )
                )
            )
        ),
        EnglishConversationScenarioSpec(
            id = "sc_explain_complex_idea",
            title = "10. Explaining a Complex Idea Simply",
            category = "Fluent Dialogue",
            difficultyLabel = "Level 5",
            dimensionId = "explaining_ideas",
            contextSummary = "A curious friend asks what 'spaced repetition' or 'habit stacking' actually means in plain life.",
            takeawayRule = "Plain headline -> Relatable everyday analogy -> Short check-in.",
            turns = listOf(
                ScenarioTurnSpec(
                    turnIndex = 0,
                    speakerName = "Nina",
                    speakerLine = "People keep mentioning 'spaced repetition' — sounds super academic. What is it really?",
                    listenerCue = "Give a 1-sentence plain headline + everyday comparison.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "It's an algorithmic memory decay scheduler using SM-2 ease coefficients.", "Jargon Overload", false, "Technically accurate, socially confusing."),
                        ScenarioResponseChoice("b", "In plain words, it's reviewing an idea right before you're about to forget it. Think of it like watering a plant only when the soil dries out, instead of dumping a bucket once.", "Plain + Analogy", true, "Clear headline + visual picture anyone catches instantly.")
                    )
                ),
                ScenarioTurnSpec(
                    turnIndex = 1,
                    speakerName = "Nina",
                    speakerLine = "Oh! That actually makes total sense — so each reminder buys more memory time?",
                    listenerCue = "Confirm & give one tiny concrete example.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Exactly right! So you review a new English phrase after 1 day, then 3 days, then a week — spending minutes instead of hours cramming.", "Crisp Confirmation", true, "Validates her insight and anchors it in real numbers.")
                    )
                ),
                ScenarioTurnSpec(
                    turnIndex = 2,
                    speakerName = "Nina",
                    speakerLine = "Super clear — thanks for not burying me in textbook words!",
                    listenerCue = "Wrap warmly.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Haha, glad the plant example worked!", "Warm Finish", true, "Natural and human.")
                    )
                )
            )
        ),
        EnglishConversationScenarioSpec(
            id = "sc_presentation_qa",
            title = "11. Unexpected Q&A Under Pressure",
            category = "Advanced Fluency",
            difficultyLabel = "Level 6",
            dimensionId = "listening_followups",
            contextSummary = "You just presented a 3-minute project idea and a senior listener challenges a figure you don't have memorized.",
            conversationalObjective = "Hold poise, avoid guessing, and commit to a clear follow-up.",
            recommendedLevelId = "level_6_advanced",
            takeawayRule = "Pause cleanly -> state what IS certain -> commit to verifying unknowns.",
            turns = listOf(
                ScenarioTurnSpec(
                    turnIndex = 0,
                    speakerName = "Director",
                    speakerLine = "Walk me through the exact support-cost drop from last quarter — is it 18% or 28%?",
                    listenerCue = "Buy one calm beat and avoid inventing a guess.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Uh maybe 25%? Sorry I forgot to memorize that slide.", "Anxious Guess", false, "Guessing undermines trust if the figure turns out wrong."),
                        ScenarioResponseChoice("b", "Good question — I don't want to guess the exact figure off the top of my head. Directionally it dropped clearly, and I'll confirm the exact percentage right after this meeting.", "Poised & Credible", true, "Honest, grounded, and decisive.")
                    )
                ),
                ScenarioTurnSpec(
                    turnIndex = 1,
                    speakerName = "Director",
                    speakerLine = "Fair enough. Then what makes you confident this rollout won't slow onboarding?",
                    listenerCue = "Name one concrete reason + one tradeoff safeguard.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Because we're testing on ten percent of new users first. The tradeoff is a slightly slower start, though any hiccup stays small and reversible.", "Balanced Framing", true, "Strong Claim -> Reason -> Tradeoff structure."),
                        ScenarioResponseChoice("b", "It definitely won't have any problems ever.", "Overconfident", false, "Sounds unrealistic to experienced listeners.")
                    )
                ),
                ScenarioTurnSpec(
                    turnIndex = 2,
                    speakerName = "Director",
                    speakerLine = "Makes sense — send that number over later today and we're good to pilot.",
                    listenerCue = "Close crisp and respectful.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Will do — I'll share the verified figure before 4 PM. Thanks for the sharp question!", "Crisp Executive Close", true, "Locks in exact next step with warmth.")
                    )
                )
            )
        ),
        EnglishConversationScenarioSpec(
            id = "sc_nuanced_debate",
            title = "12. Critical Discussion & Nuanced Views",
            category = "Advanced Fluency",
            difficultyLabel = "Level 6",
            dimensionId = "social_disagreement",
            contextSummary = "A dinner-table discussion turns polarized about remote work vs. in-person offices.",
            conversationalObjective = "Hold a nuanced middle view calmly without sounding evasive or combative.",
            recommendedLevelId = "level_6_advanced",
            takeawayRule = "Name the valid truth on both sides, then anchor your own nuanced criteria.",
            turns = listOf(
                ScenarioTurnSpec(
                    turnIndex = 0,
                    speakerName = "Chris",
                    speakerLine = "Honestly, remote work is killing teamwork completely. Everyone should just be in the office five days.",
                    listenerCue = "Validate the genuine observation without agreeing to the absolute claim.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "You're completely wrong and stuck in the past.", "Combative", false, "Shuts down curiosity instantly."),
                        ScenarioResponseChoice("b", "I see why people miss the spontaneous chats in person. At the same time, deep focused work often goes way smoother at home — it depends on what kind of work a team does.", "Nuanced Bridge", true, "Recognizes truth on both sides before introducing nuance.")
                    )
                ),
                ScenarioTurnSpec(
                    turnIndex = 1,
                    speakerName = "Chris",
                    speakerLine = "Yeah, okay, maybe deep focus is easier solo — how do you even balance both then?",
                    listenerCue = "Offer one concrete practical compromise.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "What seems to work best is tying office days to collaboration — brainstorming and onboarding together, and quiet execution remote.", "Concrete Synthesis", true, "Turns debate into clear problem-solving."),
                        ScenarioResponseChoice("b", "Whatever people want I guess.", "Evasive", false, "Drops out of offering thoughtful perspective.")
                    )
                ),
                ScenarioTurnSpec(
                    turnIndex = 2,
                    speakerName = "Chris",
                    speakerLine = "Huh, I hadn't thought about designing days around the work instead of counting days. That's actually pretty smart.",
                    listenerCue = "Acknowledge warmly without gloating.",
                    choices = listOf(
                        ScenarioResponseChoice("a", "Yeah, shifting the question from 'where' to 'what we're doing' usually cools the debate fast!", "Grounded Finish", true, "Insightful and genuinely gracious.")
                    )
                )
            )
        )
    )

    // All 16 Real-Life Playbook Scripts ported natively from src/data/lifeSkillsPlaybook.ts
    val PLAYBOOK_CATEGORIES: List<PlaybookCategoryMeta> = listOf(
        PlaybookCategoryMeta("communication", "Communication & Boundaries", "Boundaries", "relationships"),
        PlaybookCategoryMeta("focus", "Focus & Deep Work", "Focus", "deep-work"),
        PlaybookCategoryMeta("money_admin", "Money & Admin Calm", "Money & Admin", "systems"),
        PlaybookCategoryMeta("energy_sleep", "Sleep & Energy Reset", "Sleep & Energy", "health"),
        PlaybookCategoryMeta("home_errands", "Home & Errands", "Home", "systems"),
        PlaybookCategoryMeta("emotional", "Emotional Regulation", "Calm Mind", "rest"),
        PlaybookCategoryMeta("learning", "Learning & Memory", "Learning", "learning"),
        PlaybookCategoryMeta("relationships", "Social Warmth & Care", "Relationships", "relationships")
    )

    val PLAYBOOK_GUIDES: List<EnglishPlaybookGuideSpec> = listOf(
        EnglishPlaybookGuideSpec(
            id = "pb-say-no-warmly",
            title = "Decline a Request Warmly",
            categoryId = "communication",
            categoryLabel = "Communication & Boundaries",
            durationMinutes = 5,
            pillarId = "people",
            blockCategory = "relationships",
            whenToUse = "When your calendar or energy is full and saying yes would quietly build resentment.",
            steps = listOf(
                "Acknowledge the person or request sincerely in one short sentence.",
                "State your boundary plainly without inventing excuses or over-explaining.",
                "Offer a lighter alternative only if you genuinely want to."
            ),
            scripts = listOf(
                EnglishPlaybookScriptItem("Clean & kind no", "Thank you for thinking of me for this. My plate is full this week, so I won't be able to take it on."),
                EnglishPlaybookScriptItem("Later alternative", "I can't join on Thursday, though I'd love to catch up for 20 minutes next Tuesday afternoon if that works.")
            ),
            recallPrompt = "What weakens a clear boundary most often?",
            recallAnswer = "Over-explaining or inventing fragile excuses invites negotiation; brief warmth plus a plain no protects trust."
        ),
        EnglishPlaybookGuideSpec(
            id = "pb-hard-conversation",
            title = "Start a Tricky Conversation",
            categoryId = "communication",
            categoryLabel = "Communication & Boundaries",
            durationMinutes = 15,
            pillarId = "people",
            blockCategory = "relationships",
            whenToUse = "When something small has been bugging you for days and needs gentle honesty.",
            steps = listOf(
                "Ask for a calm 10-minute moment rather than dropping it mid-rush.",
                "Describe one observable fact without blaming ('When X happened...').",
                "Name what you felt or needed and end with one concrete next step."
            ),
            scripts = listOf(
                EnglishPlaybookScriptItem("Low-friction opener", "Hey, do you have ten quiet minutes? I care about how we work together and want to clear up one small thing early."),
                EnglishPlaybookScriptItem("Observation + need", "When plans change last minute, I feel a bit scrambled. Could we send a quick heads-up by noon when possible?")
            ),
            recallPrompt = "What are the 3 parts of a calm repair statement?",
            recallAnswer = "1) Neutral observation, 2) Honesty about your feeling/impact, 3) One specific, doable request."
        ),
        EnglishPlaybookGuideSpec(
            id = "pb-unblock-procrastination",
            title = "Break Through Starting Friction",
            categoryId = "focus",
            categoryLabel = "Focus & Deep Work",
            durationMinutes = 15,
            pillarId = "work",
            blockCategory = "deep-work",
            whenToUse = "When a task keeps sliding forward because it feels vague or too big.",
            steps = listOf(
                "Write the ugliest possible first physical action (e.g., 'open doc, type 3 bullets').",
                "Silence phone in another room and close unrelated tabs.",
                "Set a 12-minute permission-to-stop timer — you only have to begin."
            ),
            scripts = listOf(
                EnglishPlaybookScriptItem("Self-talk reset", "I am not finishing the whole project right now. I am only writing one rough paragraph for 12 minutes.")
            ),
            recallPrompt = "Why does a 12-minute timer reduce procrastination?",
            recallAnswer = "It shrinks perceived threat and lowers activation energy; once motion begins, focus usually carries itself."
        ),
        EnglishPlaybookGuideSpec(
            id = "pb-shutdown-ritual",
            title = "End-of-Day Work Shutdown",
            categoryId = "focus",
            categoryLabel = "Focus & Deep Work",
            durationMinutes = 10,
            pillarId = "work",
            blockCategory = "systems",
            whenToUse = "At the close of work so open loops stop humming through your evening.",
            steps = listOf(
                "Check tomorrow's calendar for hard appointments and energy peaks.",
                "Write tomorrow's single first morning task on one line.",
                "Close tabs, tidy desk surface for 60 seconds, and say a physical closing cue."
            ),
            scripts = listOf(
                EnglishPlaybookScriptItem("Closing note", "First brick tomorrow: [one 20-minute task]. Everything else is safely parked.")
            ),
            recallPrompt = "What is the main job of a work shutdown ritual?",
            recallAnswer = "It offloads unfinished tasks to a trusted place so your brain stops rehearsing them during rest."
        ),
        EnglishPlaybookGuideSpec(
            id = "pb-weekly-money-calm",
            title = "15-Minute Sunday Money Check",
            categoryId = "money_admin",
            categoryLabel = "Money & Admin Calm",
            durationMinutes = 15,
            pillarId = "mind",
            blockCategory = "systems",
            whenToUse = "Once a week with tea or coffee so finances stay boring and calm.",
            steps = listOf(
                "Check checking balance and any bills due in the next 14 days.",
                "Scan recent transactions for one forgotten subscription or impulse leak.",
                "Move a small planned amount to savings or buffer before spending week starts."
            ),
            scripts = listOf(
                EnglishPlaybookScriptItem("Subscription cancel note", "Hi, I would like to cancel my subscription effective at the end of the current billing period. Please confirm by email.")
            ),
            recallPrompt = "Why review money weekly for 15 minutes instead of once a month?",
            recallAnswer = "Short weekly reviews catch leaks early and replace avoidance anxiety with quiet familiarity."
        ),
        EnglishPlaybookGuideSpec(
            id = "pb-admin-batch",
            title = "Clear Dreaded Admin Paperwork",
            categoryId = "money_admin",
            categoryLabel = "Money & Admin Calm",
            durationMinutes = 25,
            pillarId = "mind",
            blockCategory = "systems",
            whenToUse = "When emails, forms, appointments, or receipts pile up quietly.",
            steps = listOf(
                "Put on instrumental music and gather the 3 oldest micro-errands.",
                "Handle the quickest 2-minute reply first to earn momentum.",
                "Stop cleanly at 25 minutes and schedule anything waiting on a reply."
            ),
            scripts = listOf(
                EnglishPlaybookScriptItem("Polite follow-up", "Hi [Name], bubbling this back up gently whenever you have a moment. No rush — happy to adjust the timing if needed.")
            ),
            recallPrompt = "What makes admin errands feel heavier than they are?",
            recallAnswer = "Task switching and vague first steps; batching them in a single 25-minute container protects deep work."
        ),
        EnglishPlaybookGuideSpec(
            id = "pb-midday-energy-dip",
            title = "Recover From the Afternoon Dip",
            categoryId = "energy_sleep",
            categoryLabel = "Sleep & Energy Reset",
            durationMinutes = 15,
            pillarId = "body",
            blockCategory = "health",
            whenToUse = "Between 13:30 and 16:00 when focus blurs and scrolling starts calling.",
            steps = listOf(
                "Drink a tall glass of cool water before reaching for extra caffeine.",
                "Step outside or near bright natural daylight for 5–10 minutes.",
                "Switch to low-friction tasks or take a 10-minute eyes-closed rest."
            ),
            scripts = listOf(
                EnglishPlaybookScriptItem("NSDR cue", "I will rest my eyes for 10 quiet minutes with a timer instead of forcing another foggy hour of output.")
            ),
            recallPrompt = "Why avoid caffeine late in the afternoon dip?",
            recallAnswer = "Caffeine's long half-life delays deep sleep onset hours later, compounding tomorrow's dip."
        ),
        EnglishPlaybookGuideSpec(
            id = "pb-evening-wind-down",
            title = "Gentle 30-Minute Sleep Runway",
            categoryId = "energy_sleep",
            categoryLabel = "Sleep & Energy Reset",
            durationMinutes = 30,
            pillarId = "rest",
            blockCategory = "rest",
            whenToUse = "About 45 minutes before target sleep to cue calm parasympathetic tone.",
            steps = listOf(
                "Dim overhead lights and switch to warm lamps or lower screen brightness.",
                "Plug your phone outside arm's reach and park stray thoughts on paper.",
                "Do 10 slow exhales longer than inhales, then read a calm physical page."
            ),
            scripts = listOf(
                EnglishPlaybookScriptItem("Night parking note", "Tonight is for repair. I can revisit [thought] at 09:00 tomorrow with a rested mind.")
            ),
            recallPrompt = "Which breath pattern cues relaxation fastest before sleep?",
            recallAnswer = "Extending the exhale longer than the inhale (such as 4s in, 6–8s out) slows heart rate gently."
        ),
        EnglishPlaybookGuideSpec(
            id = "pb-10-min-room-reset",
            title = "10-Minute Room & Surface Reset",
            categoryId = "home_errands",
            categoryLabel = "Home & Errands",
            durationMinutes = 10,
            pillarId = "body",
            blockCategory = "systems",
            whenToUse = "When visual clutter quietly raises tension before work or rest.",
            steps = listOf(
                "Clear trash and cups to kitchen first — instant contrast.",
                "Gather laundry or misplaced objects into one basket without perfecting closets.",
                "Wipe one primary surface (desk or counter) and open a window briefly."
            ),
            scripts = listOf(
                EnglishPlaybookScriptItem("Tidy rule", "Progress over perfection: reset the space for how I want to feel tonight in 10 minutes flat.")
            ),
            recallPrompt = "Why clear surfaces in a single room pass before sorting drawers?",
            recallAnswer = "Open horizontal surfaces reduce visual load immediately, creating calm momentum without getting stuck organizing."
        ),
        EnglishPlaybookGuideSpec(
            id = "pb-errand-packing",
            title = "Friction-Free Errand & Prep Loop",
            categoryId = "home_errands",
            categoryLabel = "Home & Errands",
            durationMinutes = 20,
            pillarId = "body",
            blockCategory = "systems",
            whenToUse = "Before groceries, appointments, or leaving the house for a busy day.",
            steps = listOf(
                "Group stops by neighborhood rather than priority order.",
                "Pack keys, water, charger, and one snack at the door the night before.",
                "Add one 10-minute return buffer so you never re-enter rushed."
            ),
            scripts = listOf(
                EnglishPlaybookScriptItem("Quick door checklist", "Keys · Water · List · Charger · Buffer back home.")
            ),
            recallPrompt = "What is the easiest way to cut errand stress in half?",
            recallAnswer = "Stage the essentials at the door the night before and add a short decompression buffer on return."
        ),
        EnglishPlaybookGuideSpec(
            id = "pb-overwhelm-triage",
            title = "Calm an Overwhelmed Moment",
            categoryId = "emotional",
            categoryLabel = "Emotional Regulation",
            durationMinutes = 5,
            pillarId = "mind",
            blockCategory = "rest",
            whenToUse = "When chest feels tight, thoughts race, or everything feels urgent at once.",
            steps = listOf(
                "Name 3 physical objects you see and feel both feet on the floor.",
                "Take 3 physiological sighs (double inhale through nose, long sigh out).",
                "Ask: 'What actually breaks if it waits until tomorrow?' — then park the rest."
            ),
            scripts = listOf(
                EnglishPlaybookScriptItem("Grounding anchor", "Not everything loud is urgent. I can handle the next single honest step and set the rest down for an hour.")
            ),
            recallPrompt = "Why does naming a feeling reduce its intensity?",
            recallAnswer = "Affect labeling shifts activity toward reflective prefrontal circuits and lowers alarm reactivity."
        ),
        EnglishPlaybookGuideSpec(
            id = "pb-self-compassion-after-slip",
            title = "Reset Kindly After a Bad Day",
            categoryId = "emotional",
            categoryLabel = "Emotional Regulation",
            durationMinutes = 5,
            pillarId = "mind",
            blockCategory = "rest",
            whenToUse = "After missing habits, breaking a boundary, or losing an afternoon.",
            steps = listOf(
                "Pause harsh self-criticism — guilt spirals cost tomorrow too.",
                "Note one practical friction factor ('I was tired and phone was next to bed').",
                "Choose one tiny 2-minute comeback stone so the chain restarts immediately."
            ),
            scripts = listOf(
                EnglishPlaybookScriptItem("Kind comeback script", "Yesterday was noisy, not permanent. My only job today is one small steady step.")
            ),
            recallPrompt = "Why does 'never miss twice' beat perfectionism?",
            recallAnswer = "A single slip is noise; self-kindness plus one small restart prevents turning a detour into a dropped habit."
        ),
        EnglishPlaybookGuideSpec(
            id = "pb-feynman-study-loop",
            title = "Learn Anything in 20 Minutes",
            categoryId = "learning",
            categoryLabel = "Learning & Memory",
            durationMinutes = 20,
            pillarId = "learn",
            blockCategory = "learning",
            whenToUse = "When reading feels passive and ideas slip away by the next morning.",
            steps = listOf(
                "Read or watch one small chunk without highlighting everything.",
                "Close the source and explain the idea in 3 plain sentences as if to a friend.",
                "Check what got blurry, re-read just that part, and turn it into one recall card."
            ),
            scripts = listOf(
                EnglishPlaybookScriptItem("Teach-back opener", "In plain words, the core idea is ___, it matters because ___, and the part I still confuse is ___.")
            ),
            recallPrompt = "What reveals true understanding faster than re-reading?",
            recallAnswer = "Closed-book plain-language recall immediately exposes fuzzy gaps so study stays targeted."
        ),
        EnglishPlaybookGuideSpec(
            id = "pb-meaningful-reading",
            title = "Turn Reading Into Lived Notes",
            categoryId = "learning",
            categoryLabel = "Learning & Memory",
            durationMinutes = 15,
            pillarId = "learn",
            blockCategory = "learning",
            whenToUse = "After finishing a book chapter, essay, or useful video.",
            steps = listOf(
                "Pick only ONE idea worth testing in real life this week.",
                "Write a short IF-THEN cue ('If I notice X, I will try Y').",
                "Save one question-answer card to Feynman Recall so it stays fresh."
            ),
            scripts = listOf(
                EnglishPlaybookScriptItem("Applied note template", "Idea: ___\nWhere it shows up in my week: ___\nTiny test this week: ___")
            ),
            recallPrompt = "How many actionable takeaways per chapter actually stick?",
            recallAnswer = "One tested idea practiced inside a real-life situation outperforms twenty highlighted quotes."
        ),
        EnglishPlaybookGuideSpec(
            id = "pb-warm-checkin",
            title = "Reconnect With Someone You Miss",
            categoryId = "relationships",
            categoryLabel = "Social Warmth & Care",
            durationMinutes = 5,
            pillarId = "people",
            blockCategory = "relationships",
            whenToUse = "When it has been weeks since checking in on a friend or family member.",
            steps = listOf(
                "Skip apologizing profusely for being busy — warmth matters more than guilt.",
                "Share one tiny honest memory or detail that reminded you of them.",
                "Leave zero pressure to write a long reply."
            ),
            scripts = listOf(
                EnglishPlaybookScriptItem("Low-pressure check-in", "Hey! Just saw something that made me think of you and smiled. Hope your week has been gentle — no rush to reply."),
                EnglishPlaybookScriptItem("Small invite", "Would love to hear how life's been treating you lately. Free for a quick walk or voice note sometime this week?")
            ),
            recallPrompt = "What keeps friendships warm across busy seasons?",
            recallAnswer = "Short, no-pressure sparks of genuine attention sent consistently beat waiting for a perfect long catch-up."
        ),
        EnglishPlaybookGuideSpec(
            id = "pb-active-listening",
            title = "Be a Calming Listener",
            categoryId = "relationships",
            categoryLabel = "Social Warmth & Care",
            durationMinutes = 10,
            pillarId = "people",
            blockCategory = "relationships",
            whenToUse = "When someone you care about is stressed or venting.",
            steps = listOf(
                "Put phone face down and hold back quick advice for the first 3 minutes.",
                "Reflect back the feeling briefly ('That sounds genuinely exhausting').",
                "Ask before fixing: 'Do you want to vent, brainstorm, or just hang out?'"
            ),
            scripts = listOf(
                EnglishPlaybookScriptItem("Support check question", "That sounds like a lot to carry. Right now, would it feel better to vent it out or brainstorm options together?")
            ),
            recallPrompt = "What single question prevents unwanted advice?",
            recallAnswer = "Asking 'Do you want comfort/listening or problem-solving right now?' respects what they actually need."
        )
    )

    private val moduleOrderById: Map<String, Int> by lazy {
        MODULES.associate { it.id to it.order }
    }

    private val lessonByIdMap: Map<String, EnglishLessonSpec> by lazy {
        LESSONS.associateBy { it.id }
    }

    private val scenarioByIdMap: Map<String, EnglishConversationScenarioSpec> by lazy {
        CONVERSATION_SCENARIOS.associateBy { it.id }
    }

    private val orderedLessonsCache: List<EnglishLessonSpec> by lazy {
        LEVELS.sortedBy { it.order }.flatMap { lvl ->
            LESSONS.filter { it.levelId == lvl.id }.sortedWith(
                compareBy<EnglishLessonSpec> { moduleOrderById[it.moduleId] ?: 99 }
                    .thenBy { it.order }
            )
        }
    }

    fun lessonById(id: String?): EnglishLessonSpec? = if (id == null) null else lessonByIdMap[id]

    fun lessonsForModule(moduleId: String): List<EnglishLessonSpec> =
        LESSONS.filter { it.moduleId == moduleId }.sortedBy { it.order }

    fun lessonsForLevel(levelId: String): List<EnglishLessonSpec> =
        orderedLessonsCache.filter { it.levelId == levelId }

    fun modulesForLevel(levelId: String): List<EnglishModuleSpec> =
        MODULES.filter { it.levelId == levelId }.sortedBy { it.order }

    fun scenarioById(id: String?): EnglishConversationScenarioSpec? =
        if (id == null) null else scenarioByIdMap[id]

    fun orderedLessons(): List<EnglishLessonSpec> = orderedLessonsCache

    /**
     * Deterministic DAG integrity check proving:
     * - No duplicate IDs across levels, modules, lessons, exercises, scenarios, or playbooks.
     * - Every prerequisite ID resolves to an existing lesson.
     * - Zero circular prerequisite chains or unreachable/permanently locked lessons.
     */
    fun validateCurriculumIntegrity(): List<String> {
        val issues = mutableListOf<String>()
        if (LEVELS.map { it.id }.toSet().size != LEVELS.size) issues += "Duplicate level IDs"
        if (MODULES.map { it.id }.toSet().size != MODULES.size) issues += "Duplicate module IDs"
        if (LESSONS.map { it.id }.toSet().size != LESSONS.size) issues += "Duplicate lesson IDs"
        if (CONVERSATION_SCENARIOS.map { it.id }.toSet().size != CONVERSATION_SCENARIOS.size) issues += "Duplicate scenario IDs"
        if (PLAYBOOK_GUIDES.map { it.id }.toSet().size != PLAYBOOK_GUIDES.size) issues += "Duplicate playbook IDs"

        val validDims = DIMENSIONS.map { it.id }.toSet()
        val validLevels = LEVELS.map { it.id }.toSet()
        val validModules = MODULES.map { it.id }.toSet()
        val allExIds = mutableSetOf<String>()

        LESSONS.forEach { lesson ->
            if (lesson.levelId !in validLevels) issues += "Lesson ${lesson.id} invalid levelId ${lesson.levelId}"
            if (lesson.moduleId !in validModules) issues += "Lesson ${lesson.id} invalid moduleId ${lesson.moduleId}"
            if (lesson.dimensionId !in validDims) issues += "Lesson ${lesson.id} invalid dimensionId ${lesson.dimensionId}"
            if (lesson.exercises.isEmpty()) issues += "Lesson ${lesson.id} has no exercises"
            lesson.exercises.forEach { ex ->
                if (!allExIds.add(ex.id)) issues += "Duplicate exercise ID ${ex.id}"
                when (ex.kind) {
                    "choice", "upgrade" -> {
                        if (ex.options.isEmpty() || ex.options.none { it.id == ex.correctOptionId }) {
                            issues += "Exercise ${ex.id} missing valid correctOptionId"
                        }
                    }
                    "order_words" -> {
                        if (ex.wordBankTokens.isEmpty() || ex.expectedOrderTokens.isEmpty()) {
                            issues += "Exercise ${ex.id} missing ordering tokens"
                        }
                    }
                    "fill_blank" -> {
                        if (ex.blankTemplate.isBlank() || ex.acceptedAlternatives.isEmpty()) {
                            issues += "Exercise ${ex.id} missing blank template or acceptedAlternatives"
                        }
                    }
                    "error_correction" -> {
                        if (ex.erroneousSentence.isBlank() || ex.acceptedAlternatives.isEmpty()) {
                            issues += "Exercise ${ex.id} missing erroneousSentence or acceptedAlternatives"
                        }
                    }
                }
            }
            lesson.prerequisiteLessonIds.forEach { prereq ->
                if (prereq == lesson.id) {
                    issues += "Lesson ${lesson.id} depends on itself"
                } else if (lessonByIdMap[prereq] == null) {
                    issues += "Lesson ${lesson.id} references unknown prerequisite $prereq"
                }
            }
        }

        // Cycle detection via 3-color DFS
        val visitState = mutableMapOf<String, Int>() // 0=unvisited, 1=visiting, 2=done
        fun dfs(id: String): Boolean {
            val s = visitState[id] ?: 0
            if (s == 1) return true
            if (s == 2) return false
            visitState[id] = 1
            val lesson = lessonByIdMap[id]
            if (lesson != null) {
                for (p in lesson.prerequisiteLessonIds) {
                    if (dfs(p)) {
                        issues += "Circular prerequisite detected involving $id -> $p"
                        visitState[id] = 2
                        return true
                    }
                }
            }
            visitState[id] = 2
            return false
        }
        LESSONS.forEach { dfs(it.id) }
        return issues
    }
}
