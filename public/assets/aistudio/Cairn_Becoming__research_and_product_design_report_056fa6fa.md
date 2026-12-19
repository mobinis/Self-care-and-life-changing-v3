# Cairn Becoming: research and product design report

Cairn should make identity-informed behavior change a core, cross-app layer called **Becoming**, anchored in the existing Growth → Transformation area and surfaced in Today, Reflect, Time Blocking, Insights, learning, health, and relationship journeys. It should help a person clarify what matters, choose a flexible direction, practice small actions in real contexts, notice evidence, and revise the plan without shame. Neuroplasticity makes learning and adaptation biologically plausible; it does not show that a person can rapidly rewrite their whole identity or guarantee love, success, or life transformation through a branded “identity-shifting” method. Controlled evidence is strongest for specific behaviors and outcomes, not universal identity transformation.[1] [2] [3]

This report is a product proposal and evidence review. It does not change Cairn source code, claim that proposed functions exist, or authorize repository edits. The recommendations are tailored to the Native Android app and the user’s stated local-first, offline, English, Ink & Ember, Journal Hub, granular-plugin, and strict no-API/no-key preferences.

## What the terms mean—and which wording to use

**Neuroplasticity** is the brain’s ability to alter its structure, function, or neural connections in response to experience, learning, environmental conditions, injury, and other influences. Adult plasticity persists, but it is context-dependent and regulated. It is a mechanism-level explanation for learning and adaptation, not a consumer technique, a promise that thoughts alone will rewire a person, or proof of “manifesting” a desired life.[1]

**Identity** is not one single construct. Personal identity can include traits and characteristics. Social identity can include relationships, roles, and group membership. Identity-based motivation research treats identity content and accessibility as responsive to the current situation. Identity can make some actions feel relevant and can shape how people interpret ease and difficulty. In this framework, difficulty may feel meaningful or impossible depending on context; the theory is not a universal step-by-step identity-change treatment.[2]

**Identity-based motivation** is a useful research term for Cairn’s design rationale. **Possible selves** describes imagined future versions of oneself. **Future-self continuity** describes how connected someone feels to future-self representations. These ideas should be offered as optional reflection lenses, not identity scores or fixed personality labels. A 2025 systematic review of future-self-continuity interventions found promising behavioral results but mixed findings across a relatively small set of studies, many with young adult or online samples.[4]

**Identity shifting** is an informal, broad label rather than one agreed psychological intervention. People may mean imagining a desired self, changing self-talk, trying a new role, adopting new habits, revising a personal story, or changing one’s social context. Ask what the person means before turning the phrase into a feature. In Cairn, the user-facing phrase should be **“practice becoming”** or **“build evidence for the person you want to be.”** The feature name **Becoming** is warm and understandable. Research references can be labelled “Identity-based motivation,” “Possible selves,” “Future-self continuity,” or “Behavior-change planning” so the app does not market an unvalidated technique as science.

Do not market Becoming as “rewiring your brain,” “becoming a new person in 30 days,” “manifesting your soulmate,” or a guaranteed route to success. A better promise is: **“Choose a direction that matters to you, practice it in small ways, and learn from what happens.”** This preserves agency and hope without claiming outcomes Cairn cannot establish.

## What the evidence supports

| Evidence area | What the research found | Product implication |
|---|---|---|
| Neuroplasticity | A 2023 review describes neural adaptation in learning, memory, and responses to experience across the lifespan. Plasticity in adulthood is more context-dependent than during development.[1] | Support repeatable learning, practice, recovery, and context design. Do not imply that an app directly measures brain change. |
| Identity-change interventions | A rapid evidence assessment screened 400 studies and retained 22. Most carried low weight of evidence. Quantitative studies gave little indication that interventions reliably change identity.[3] | Define outcomes as chosen actions and user-reported meaning. Treat identity as a changing reflection, not an efficacy endpoint promised by the product. |
| Identity-based motivation | The framework links identity cues, action readiness, and interpretation of experienced difficulty to situated self-regulation.[2] | Help users ask “What would this value look like here?” and “What is making this hard?” Avoid one-size-fits-all scripts or treating struggle as proof of growth. |
| Physical-activity identity interventions | A 2024 meta-analysis reported an identity effect of *g* = 0.18 across 40 effect sizes and 4,939 people. Across 30 studies measuring activity, the behavior effect was *g* = 0.61, with substantial heterogeneity and potential publication bias.[5] | Activity-specific identity and behavior practices are promising. Do not generalize these estimates to romance, income, or total life success. |
| Future-self continuity | A 2025 systematic review retained 14 articles with 23 studies from 1,256 initial records. Results were mixed, despite small-to-large behavioral effects in some included studies.[4] | Offer a future-self letter or vivid-future exercise as optional and review its personal usefulness. Do not imply that vivid visualization alone changes behavior. |
| Best Possible Self | A 2019 meta-analysis of 29 studies and 2,909 participants found effects on well-being (*d* = 0.325), optimism (*d* = 0.334), and positive affect (*d* = 0.511). Effects on depression and negative affect were smaller. These are outcomes of an exercise, not proof of broad life success.[6] | Offer a guided, bounded “possible future” reflection paired with practical steps and a grounding option. Avoid presenting it as treatment. |
| Behavior diagnosis | COM-B frames behavior as the interaction of capability, opportunity, and motivation.[7] | When an action stalls, inspect skill/energy, environment/access, and motivation/meaning before telling someone to try harder. |
| Mental contrasting and if-then planning | A 2021 meta-analysis of 21 studies, 24 effects, and 15,907 participants found a small-to-moderate average effect (*g* = 0.336); a trim-and-fill adjustment estimated *g* = 0.242. Heterogeneity and possible publication bias were noted.[8] | Make “desired outcome → likely obstacle → if-then response” an optional planning tool, not a guarantee. |
| Habit formation | A 2024 review included 20 studies and 2,601 people. Reported habit development varied widely; 11 studies had high risk of bias. A universal “66-day” promise is not supported.[9] | Avoid fixed countdowns and streak pressure. Let users adjust a practice to their context and track repetition as information. |
| Autonomy-supportive change | A meta-analysis of 73 studies and 30,088 people found modest, heterogeneous gains from self-determination-informed health interventions.[10] | Make choice, competence, and connection design principles. Keep goals user-chosen and allow a practice to be paused or changed. |
| Relationships | Relationship-education reviews find modest evidence for communication-skill outcomes in structured education.[11] | Relationship use cases should focus on the user’s actions—listening, boundaries, honest communication—not control over another person or guaranteed romantic outcomes. |
| Personal stories | Narrative identity research describes an evolving life story that links reconstructed past and imagined future, while noting that causal processes need further study.[12] | Journal tools may help users make meaning. Never ask them to rewrite trauma, excuse harm, or force a tidy redemption story. |

The reported “1,000 people say it works” is not a defined study or dataset in the information provided. There is no known sampling method, comparison group, measured outcome, or follow-up. Testimonials can help Cairn understand the language people use, discover which practices they value, and generate research questions. They cannot establish efficacy or show that a method caused better health, love, income, or general success. Ask contributors what they tried, for how long, what changed, what else changed at the same time, what did not work, and whether results lasted. Label these as personal experiences, not clinical proof.

## Proposed feature: Becoming

Becoming should be a **shared product layer**, not a standalone self-help page and not a new duplicate task manager. It connects a user’s chosen direction to existing actions and evidence. Its core loop is:

1. **Choose a domain and value.** The user selects an area such as health, learning, work, creativity, connection, or daily care. They describe what matters in their own words.
2. **Describe a flexible direction.** The user completes “I want to practice being someone who…” or “When this matters, I want to…” The language is tentative and revisable, not an absolute identity claim.
3. **Translate the direction into observable actions.** Example: “I’m becoming a reliable friend” becomes “send one honest check-in this week” or “listen without solving for ten minutes.”
4. **Check the real conditions.** Cairn asks what ability, opportunity, energy, time, support, or emotional barrier affects the action. This prevents a motivational label from hiding a practical obstacle.[7]
5. **Choose a minimum practice.** The user picks a small action that can fit a normal day, with optional standard and stretch versions. A miss is a signal to adapt, not evidence that the person has failed as a human being.
6. **Place it in life.** Link the action to an existing goal, task, habit, time block, reminder, routine, or journal prompt. The user controls reminder intensity and can opt out.
7. **Notice evidence and revise.** Capture what happened, what it meant, and what should change next. Insights show consistency and friction without turning identity into a score.

The product’s central unit should be a **Becoming pathway**: one domain or value, a flexible direction statement, selected practices, linked existing Cairn entities, and periodic review. A pathway can be active, paused, revised, archived, or restarted. A user may have more than one, but Today should surface at most one suggested practice at a time by default.

### How it fits the Native app now

The source audit found Native routes for Today, Reflect, Urge Surfing, Time Blocking, Growth, Insights, Reminders, Settings, Plugins, Plugin Detail, and Plugin Editor. Growth already contains Domains, Life Systems, Things I Learned, Roadmap, Mind Map, Calisthenics, Transformation, Progression Lab, Feynman Recall, Library, Explorations, Compounding, and Franklin Virtues. Today navigation groups daily work under Today, Time Block, Growth, and Insights.[13]

Cairn’s model layer already defines `TransformationDomain` with vision, desired outcome, why it matters, baseline, and linked goal, habit, skill, task, and time-block IDs. `ConnectedGoal`, `ConnectedTask`, `ConnectedTimeBlock`, `TransformationCycle`, and `ProgressEventRecord` also exist in the model source. `FutureHorizonPlan` includes optional WOOP outcome, obstacle, and plan fields. These are existing data concepts in source; this report does **not** claim every screen or behavior is fully implemented.[13]

Recommended fit:

- **Growth → Transformation** becomes the Becoming Studio: pathways, direction statements, practices, and review. Keep the existing Transformation identity where users already recognize it; position “Becoming” as the user-facing guided workflow within it rather than launching a competing hub.
- **Today** shows one “Practice today” card when a pathway has an actionable item. It should not take over Today or show an identity dashboard. The user can do, snooze, swap, or hide the practice.
- **Reflect / Journal Hub** can open directly to a short, optional reflection linked to a pathway. Journal content stays private and remains under existing journal controls.
- **Time Blocking** can schedule an existing task or practice as a short flexible block. The planned-versus-actual review asks whether the environment or plan needs adjustment.
- **Insights** can summarize practice count, completed actions, adaptations, user-rated fit, and domain activity over time. It should not claim to measure identity transformation, brain change, personality, or destiny.
- **Growth domains, goals, habits, skills, tasks, and milestones** remain the working units. Becoming adds relationships and a guided workflow across them, not duplicates of them.
- **Library and learning** can hold source cards and user notes. A resource may inform a practice, but the user should see the source type and evidence category.
- **Reminders and routines** can support optional, respectful prompts. Avoid hard alarms and high-pressure reminders for identity practice.
- **Plugins** may offer additional user-authored practices through named, granular grants and a reviewed version. They should not gain broad journal or relationship access by default.

### Interface and navigation changes

Use the Ink & Ember system that Cairn already prefers. Keep the surface calm, warm, and legible. Do not add an identity-themed visual system that competes with the whole app. On a Samsung Galaxy M31s, prioritize a single-column layout, readable touch targets, low-friction forms, scalable font sizes, and reliable offline use.

The Becoming Studio should have five clear sections: **Direction**, **Practices**, **Plan**, **Review**, and **Sources**. Start users in a guided flow, then reveal advanced options such as WOOP, multiple measures, and custom review cadence. A pathway overview card should show the user's own phrase, one next action, and the latest review date. Avoid a large life wheel, streak wall, or personality quiz as the main screen.

Today should remain a home base. Its optional card can include: “Your direction,” the practice due today, a minimum-version button, a simple “done / adapt / not today” choice, and a link to journal. Show one card, not every linked goal, resource, journal, and metric at once. Growth remains the place for planning and pathway management.

The review screen should use neutral prompts: “What made this easier?”, “What got in the way?”, “What did you learn?”, and “What do you want to change?” Include “I don’t know yet” and “Skip.” Never say “You are not the person you claim to be.” A lapse is behavior data, not a moral verdict.

## User journeys and examples

### Health and movement

A user chooses “care for my body” and writes “I want to become more consistent with movement.” Cairn asks what makes movement hard. The user selects low energy and an unpredictable schedule. Together they choose a minimum practice—five minutes of mobility after brushing teeth—and an optional standard version of a short walk. A linked task or routine appears in Today. If the prompt fails because the user wakes late, the review can move the cue to lunch or create a low-energy version. The system records practice and adaptation; it does not infer a health diagnosis or claim neural change. Physical-activity identity evidence makes this a reasonable domain for a pilot, while effect estimates should stay explicitly activity-specific.[5]

### Work and learning

A user chooses “be a person who learns steadily.” A single concrete practice might be a 20-minute recall session after dinner twice per week. Cairn links an existing skill, Feynman Recall prompt, and time block. If the user repeatedly skips it, the barrier check considers time, difficulty, fatigue, unclear material, and environment. A better next move could be shortening the session or choosing an easier starting topic, rather than increasing pressure. This use applies identity-based motivation’s context sensitivity and behavior diagnosis through COM-B.[2] [7]

### Friendship and romantic relationships

A user chooses “show up with care and honesty.” They select behaviors under their control: initiate one check-in, make a clear request, listen without interrupting, or set a boundary. A review can ask what they learned about fit and reciprocity. Cairn must not imply that the practice will make another person love them, keep a partner, or respond in a particular way. The research cited supports communication education in bounded settings, not romantic success guarantees.[11]

### Urge, lapse, and return

A user notices a trigger and opens the existing Urge Surfing or Reflect route. After the immediate coping flow, Becoming can offer an optional next-day review: “What was happening around the urge?”, “What helped for even one minute?”, and “What support would make the next attempt easier?” Avoid punitive streak deletion, moral labels, or framing a lapse as identity failure. If the user is distressed, skip identity prompts and lead with the existing calming and support options.

## A purposeful 110-feature catalogue

The catalogue is staged so Cairn can build the core loop first. Items marked **P0** are foundational. **P1** extends the loop after the basics work. **P2** is optional or later. Each item has a product purpose; it is not a request to add all 110 as separate screens.

### Direction and onboarding

1. **P0 — Optional intro:** Explain Becoming in plain language and let users skip it, so the feature is not forced on people who only want existing Cairn tools.
2. **P0 — “What do you mean by identity shifting?” chooser:** Translate the phrase into goals, habits, roles, self-talk, relationships, or future-self reflection before giving suggestions.
3. **P0 — Domain picker:** Start from a chosen life area, keeping personal priorities ahead of app defaults.
4. **P0 — Values prompt:** Ask what matters in that area, giving the pathway a user-defined reason.
5. **P0 — Flexible direction statement:** Use “I want to practice…” wording to avoid rigid identity declarations.
6. **P1 — Future-self snapshot:** Let users describe an ordinary day in a desired future, connecting vision to lived behavior.
7. **P1 — Best Possible Self writing exercise:** Offer a bounded, optional imagery-and-writing activity with an exit or grounding path.[6]
8. **P1 — Future-self letter:** Allow an optional private letter to a future self, linked to a chosen review date.[4]
9. **P1 — Current-self strengths inventory:** Let users note existing resources and skills so the pathway builds from continuity, not self-rejection.
10. **P0 — “What I will not sacrifice” prompt:** Let users set boundaries and non-negotiables so growth does not become overwork or self-erasure.

### Pathway and identity design

11. **P0 — Pathway card:** Combine a domain, direction, and one next practice in a single manageable unit.
12. **P0 — Multiple pathways with a soft limit:** Let users work on more than one direction while recommending a small active set to reduce overload.
13. **P0 — Edit history:** Preserve prior wording and dates so users can revise without losing their earlier thinking.
14. **P0 — Pause, resume, archive:** Make non-linear change a normal product state.
15. **P1 — Role and context map:** Let users identify where a chosen value matters, such as home, work, study, or friendships.
16. **P1 — “What does this mean to me?” definitions:** Capture the user's own examples instead of imposing a generic identity template.
17. **P1 — “Not this” distinction:** Help clarify a desired direction without defining self-worth by opposition to a stigmatized group or past self.
18. **P1 — Social support map:** Note people, groups, places, and services that make the practice easier, with privacy controls.
19. **P1 — Identity tension notes:** Allow a user to record competing roles and values without requiring a single “true self.”
20. **P2 — Context-specific identity cues:** Save optional cues that help the user remember a value in a chosen setting, without claiming they permanently change identity.[2]

### Practices and behavior formation

21. **P0 — Observable practice builder:** Convert broad identity language into an action that another person could describe, reducing vague aspirations.
22. **P0 — Minimum / standard / stretch options:** Let users choose a practice size matched to energy and context.
23. **P0 — Cue selection:** Link practice to a time, place, existing routine, or event so it can happen in real life.
24. **P0 — Practice frequency:** Allow flexible weekly frequency instead of defaulting to daily compliance.
25. **P0 — One-tap done / adapt / skip:** Record behavior without making every check-in a long journal entry.
26. **P0 — Barrier diagnosis:** Ask whether the obstacle is capability, opportunity, or motivation before changing the plan.[7]
27. **P0 — Action-size adjustment:** Offer shorter or simpler versions when the plan exceeds available resources.
28. **P1 — Practice menu:** Provide several user-editable actions for the same value, preserving choice.
29. **P1 — Skill ladder:** Link beginner steps to an existing skill or learning path without making mastery a condition of identity.
30. **P1 — Repeat and recovery pattern:** Track both practice and return after a miss, preventing streaks from defining success.

### Planning and obstacles

31. **P0 — WOOP-style plan:** Record a wish, outcome, obstacle, and plan using existing future-plan concepts where appropriate.[8]
32. **P0 — If-then plan builder:** Create a specific response to a likely situation, such as “If I finish lunch, then I take a five-minute walk.”[8]
33. **P1 — Obstacle library:** Save recurring internal and external barriers so users can recognize patterns.
34. **P1 — Environment edit suggestion:** Offer small changes to access, visibility, friction, or social support when opportunity is the barrier.[7]
35. **P1 — Plan B:** Let users select an alternative action for travel, illness, schedule changes, or low energy.
36. **P1 — “Difficulty means what?” reflection:** Help users distinguish task importance from evidence that the task is too hard or poorly designed.[2]
37. **P1 — Uncertainty check:** Ask whether a goal or practice is still genuinely wanted before escalating commitment.
38. **P1 — Capacity check:** Surface existing commitments and time blocks before suggesting a new practice.
39. **P2 — Context rehearsal:** Let users briefly rehearse a difficult conversation or practice, with a stop control and no outcome promise.
40. **P2 — Review-date choice:** Let users select a light review cadence based on need rather than a universal 30-day transformation deadline.

### Today and cross-app links

41. **P0 — Today practice card:** Surface one relevant next action without turning Today into a second Growth dashboard.
42. **P0 — Quick complete:** Record practice from the card with one tap.
43. **P0 — “Make it smaller” action:** Offer an immediate lower-effort alternative.
44. **P0 — “Not today” action:** Snooze or skip without guilt language.
45. **P0 — Link to existing goal:** Attach an existing goal instead of making a parallel goal record.
46. **P0 — Link to habit or routine:** Reuse existing practice structures where the model supports them.
47. **P0 — Link to task and milestone:** Turn a selected practice into an action within an existing roadmap.
48. **P1 — Link to time block:** Schedule a practice within the existing time-block flow, subject to user confirmation.
49. **P1 — Link to reminder:** Create an optional normal reminder, never a hard alarm by default.
50. **P1 — Deep link from any related record:** Return to the relevant pathway from a linked task, journal entry, or activity record.

### Journal and reflection

51. **P0 — Short reflection template:** Offer three optional prompts about context, action, and learning.
52. **P0 — Journal link:** Attach a private journal entry to a pathway without copying the content into a new store.
53. **P0 — Keep notes private by default:** Require deliberate choice before any export or AI handoff.
54. **P1 — Evidence-of-action log:** Capture a brief concrete event that supports or challenges the user's chosen direction.
55. **P1 — “What did I learn?” prompt:** Convert experience into a future adjustment rather than only a rating.
56. **P1 — Positive event capture:** Let users save small moments that felt aligned with a value.
57. **P1 — Setback reflection:** Use nonjudgmental wording and allow a skip.
58. **P1 — Gratitude or appreciation prompt:** Make it optional and avoid presenting it as a substitute for problem-solving or care.
59. **P2 — Narrative timeline:** Show user-selected turning points with edit and delete controls, not an automatic life story.
60. **P2 — Exportable personal summary:** Create a user-reviewed text summary for local backup or chosen sharing, respecting journal controls.

### Obstacles, urges, and returning

61. **P0 — “What got in the way?” tags:** Capture practical friction quickly so users can adjust the system.
62. **P0 — Missed-practice recovery:** Offer one small restart action instead of a streak penalty.
63. **P0 — Low-energy mode compatibility:** Respect Cairn’s existing low-energy approach and favor essential actions.
64. **P1 — Trigger-to-response link:** Connect an urge or trigger note to an optional coping practice.
65. **P1 — Post-urge follow-up:** Offer a later review only with user consent and quiet reminder behavior.
66. **P1 — Boundary check:** Ask whether a practice is safe and within the user’s control.
67. **P1 — Support option:** Let the user attach a chosen person, professional, or service to a plan.
68. **P1 — Compassionate reset:** Clear a streak display without deleting useful history or implying failure.
69. **P2 — Pause all identity prompts:** A visible switch to hide Becoming prompts during difficult periods.
70. **P2 — “This is not working” route:** Make it easy to stop a practice and document why.

### Relationships and social context

71. **P0 — Control boundary:** Phrase relationship practices around the user’s behavior, not another person’s response.
72. **P0 — Communication practice menu:** Offer actions such as asking clearly, listening, and reflecting back.
73. **P0 — Consent-aware reminder rules:** Do not encourage repeated contact or intrusive monitoring of another person.
74. **P1 — Values in relationships:** Let users choose honesty, respect, care, autonomy, or safety in their own words.
75. **P1 — Boundary rehearsal:** Draft what the user wants to say without sending messages automatically.
76. **P1 — Repair reflection:** Ask what responsibility and repair look like after conflict, without excusing harmful behavior.
77. **P1 — Reciprocity reflection:** Track whether a relationship feels mutual without scoring or diagnosing the other person.
78. **P1 — Social-support goal link:** Connect a relationship action to Cairn’s existing contacts or check-in features only with explicit permission.
79. **P2 — Conversation preparation card:** Help organize a user-controlled conversation goal and possible opening sentence.
80. **P2 — Relationship resource shelf:** Link evidence-informed education resources, clearly separate from therapy or crisis services.

### Learning and source literacy

81. **P0 — Source label:** Distinguish research review, individual study, book, course, expert opinion, and personal story.
82. **P0 — Claim-to-source note:** Explain which claim a resource supports, preventing loose science branding.
83. **P1 — Evidence strength label:** Use plain-language categories such as meta-analysis, controlled study, qualitative study, or anecdote.
84. **P1 — Saved glossary:** Explain terms like possible selves, COM-B, future-self continuity, and implementation intention.
85. **P1 — Read/watch progress:** Reuse the existing Library and video resource concepts where available.
86. **P1 — Learn-to-practice link:** Let the user connect a resource takeaway to a real practice.
87. **P1 — Skeptic’s questions:** Prompt “Who was studied?”, “What changed?”, and “How long was follow-up?”
88. **P2 — Course pathway:** Curate optional learning such as Yale’s Science of Well-Being, noting free course access and that certificates may cost.[14]
89. **P2 — Tiny Habits resource card:** Point to BJ Fogg’s official Behavior Model and Tiny Habits material as a learning resource, not proof of identity change.[15]
90. **P2 — Books and practical resources:** List Atomic Habits and How to Change as practitioner resources; separate their advice from controlled efficacy evidence.[16] [17]

### Insights and evaluation

91. **P0 — Behavior count:** Show actions completed or attempted in a selected period, not a numerical identity score.
92. **P0 — Flexibility count:** Show adaptations and returns as useful behavior, not failure.
93. **P0 — User-rated fit:** Ask whether a practice feels useful, neutral, or unhelpful.
94. **P0 — User-defined outcome:** Allow a person to select their own relevant result measure.
95. **P1 — Plan-versus-actual review:** Compare scheduled and completed actions to improve planning.
96. **P1 — Friction trends:** Summarize recurring barriers with user-controlled time windows.
97. **P1 — Context comparison:** Let users inspect whether a practice works better in different contexts, without implying causal certainty.
98. **P1 — Domain balance view:** Show active pathway load to help prevent overcommitment.
99. **P2 — Personal experiment mode:** Let users try one change at a time and record observations without calling it clinical research.
100. **P2 — Exportable progress snapshot:** Create a user-reviewed summary for personal reflection or sharing.

### Privacy, safety, accessibility, and trust

101. **P0 — Offline-first operation:** All core pathway, practice, and reflection actions work without network access.
102. **P0 — Local backup compatibility:** Ensure new pathway data participates in existing local backup/restore only through the approved current backup bridge.
103. **P0 — Data minimization:** Store only what the workflow needs; do not create a parallel copy of journal or reminder data.
104. **P0 — User deletion and archive controls:** Let users remove or archive pathways and related optional content with clear consequences.
105. **P0 — No automatic clinical inference:** Do not infer diagnosis, trauma history, attachment style, personality, or mania from pathway data.
106. **P0 — Distress-safe exit:** Allow users to skip visualization, stop an exercise, and return to a neutral screen.
107. **P1 — Sleep and activation safety copy:** If a user reports sharply reduced need for sleep, racing thoughts, unusually elevated activity, or grand beliefs, avoid intensifying identity exercises and offer neutral encouragement to seek qualified support. Do not diagnose.[18]
108. **P1 — Accessibility controls:** Support TalkBack labels, scalable fonts, reduced motion, high contrast, and controls that do not rely on color alone.
109. **P1 — Clear AI handoff:** Any future AI use must show the exact context being exported, require opt-in, avoid API keys, and return a plan for local validation and user confirmation. Do not claim automatic tool calling.
110. **P1 — Plugin permissions:** Becoming plugins must request per-plugin grants to named Cairn data, show proposed actions, preserve review/version/rollback controls, and have no default journal access.

## Implementation order and acceptance criteria

### Phase 0: product definition and source audit

Keep this report as a product brief. Before implementation, inspect the live Native route, view, model, repository, backup bridge, and quality-test ownership for Growth, Transformation, journal, Today, time blocks, and Insight. The audit documents an offline-first Native app with distinct state owners and bridges. Preserve those boundaries. Do not merge physical stores or assume that a logical relationship means one database.[13]

### Phase 1: minimal Becoming loop

Build the pathway card and create/edit flow within Transformation Studio. Reuse existing domain, goal, habit, skill, task, time-block, and WOOP concepts only where their actual state ownership is verified. Add a small set of user-authored practices and one neutral review. Surface one optional next action on Today. Provide pause, revise, and archive.

Acceptance criteria:

- A user can create a pathway, choose a domain, write a direction, and add at least one concrete practice.
- A pathway can link to an existing entity without duplicating that entity.
- Today shows no more than one Becoming suggestion by default and has working done, adapt, skip, and hide controls.
- A user can use the core flow offline, close and reopen the app, and find the saved state intact.
- A user can pause, revise, archive, and resume without losing prior entries unexpectedly.
- Journal text is not duplicated into a new feature record or exposed to plugins/AI by default.
- No outcome promise says identity, love, health, or success is guaranteed.

### Phase 2: planning and cross-app journeys

Add COM-B barrier checks, minimum/standard/stretch practice options, optional if-then planning, and links to the existing task, reminder, time-block, Journal Hub, and learning flows. The feature must not schedule or write into another area without the same user action and permission that area requires.

Acceptance criteria:

- Each suggestion explains whether it changes action size, ability, opportunity, or cue.
- Reminders are opt-in, editable, and non-punitive.
- The user can complete the practice from Today and find the resulting record from its linked area.
- A missed practice never deletes progress or labels the person a failure.
- A relationship practice is limited to the user’s own actions.

### Phase 3: insights and evidence-aware learning

Add user-defined outcomes and trend summaries, source cards, resource-to-practice links, and optional review prompts. Keep simple counts separate from research claims. Do not treat an uncontrolled self-experiment as evidence that Becoming causes a life outcome.

Acceptance criteria:

- Insights identify the measured event and selected date range.
- Any effect claim has an adjacent source and clear population/outcome scope.
- Testimonials are labelled as personal experience.
- The user can inspect, export, and delete optional Becoming data using approved current data flows.

### Phase 4: plugin and AI extension

Only after the Native core is stable should a reviewed plugin surface allow user-authored pathway templates or advanced workflows. Any AI support remains a user-controlled handoff: show provider/model and exact context before export; return a draft plan; validate it locally; ask before executing an app action. No API/key is required or silently stored. No claim of automatic consumer-model tool calling.

Acceptance criteria:

- A plugin cannot read or write unnamed data.
- The user sees permission diffs and can review, disable, roll back, or uninstall.
- AI-generated actions remain drafts until locally validated and approved.
- Imported content cannot bypass existing plugin execution and data boundaries.

## What to add, change, keep, or avoid

**Add:** one Becoming workflow inside Growth → Transformation; small user-authored practices; pathways that connect to existing entities; one optional Today action; contextual reflection; a friction review; evidence-aware educational cards; and non-punitive insights.

**Change:** clarify Growth’s organization so Transformation is the obvious home for direction and pathway planning. Make Today the action doorway, Reflect the meaning-making doorway, Time Blocking the scheduling doorway, and Insights the review doorway. Use shared entry points and deep links rather than forcing every function into one screen.

**Keep:** current Native Android as source of truth, local-first/offline operation, existing backup/restore boundaries, Ink & Ember styling, the integrated Journal Hub, user-selected reminders, existing growth concepts, and all 1,450 catalogued quality checks. Add acceptance coverage without replacing or inflating the existing checks.[13]

**Defer:** broad identity questionnaires, social comparison, network sharing, outcome prediction, automated AI coaching, personality analysis, AI-generated journal interpretation, complex pathway analytics, and research dashboards. These add privacy and interpretation risk before the basic workflow has demonstrated usefulness.

**Avoid:** one physical database merger; changing protected Room schemas or migrations, manifest, alarms/Direct Boot, backup/security/PIN, identity, signing, or plugin execution boundaries without specific approval; auto-deleting resources; deleting “dead code” based only on a product redesign; fixed transformation deadlines; shame-based streak mechanics; manipulative reminders; grandiose identity claims; and feature designs that imply a person can control another person’s affection or behavior.

The current Native audit reports separate stores and responsibilities for primary state, Room projections, settings, journal companion data, video progress, Cloud AI session, alarms/Direct Boot, and isolated plugin state. The right design is one **logical experience with explicit links**, not a physical database consolidation. Any model or backup change needs a separate engineering review, a compatibility and migration plan, recovery path, and tests. The existing 1,450 checks must remain exactly intact unless the user separately authorizes a scoped change.[13]

## Safety and research governance

Becoming is a self-management and learning tool, not therapy or diagnosis. Let the user reject any exercise. Keep their existing self-description visible and editable. Do not imply that an unwanted identity is pathological. Do not direct users to confront a relationship, disclose a trauma, stop treatment, or make a major financial or medical decision based on a pathway prompt.

A small number of prompts can touch on distress, compulsive behavior, sleep, mood, or trauma. The feature should not evaluate symptoms. NIMH lists decreased need for sleep, racing thoughts, increased activity, and unusually grand self-beliefs among possible mania symptoms. If a user reports sharp changes of that kind, the product should stop intensifying identity or productivity prompts and offer calm, neutral advice to contact a qualified clinician or trusted support. It must not diagnose bipolar disorder or label the user.[18]

For any later evaluation, predefine a modest, user-relevant outcome: practice completion, perceived usefulness, ease of returning after a miss, or goal progress. Report retention and harms alongside use. Separate observed action logs, user self-reports, and any controlled experiment. Do not infer that a feature caused a relationship, health, or financial outcome from before-and-after correlations. If Cairn tests efficacy, use independent research oversight appropriate to the population and outcome, transparent consent, and a protocol that users can leave.

## Resources worth using, with clear labels

- **Yale’s Science of Well-Being:** an English course presented as six weeks and about ten hours. Yale’s course page describes no-certificate Coursera access and course videos on YouTube at no cost; certificate access may cost money.[14]
- **BJ Fogg’s Behavior Model and Tiny Habits:** a practitioner framework that describes behavior through motivation, ability, and prompts. Useful for generating small-action ideas and reducing friction. Label as an expert-designed model and educational resource, not proof of universal identity transformation.[15]
- **WOOP:** an official resource for Wish, Outcome, Obstacle, Plan exercises. It fits the optional mental-contrasting/if-then part of the workflow.[8] [19]
- **Atomic Habits by James Clear:** a popular practical book about habit systems and cues. Use as an optional reading resource, not a peer-reviewed efficacy trial.[16]
- **How to Change by Katy Milkman:** a popular book about behavioral barriers and strategies. Use as a resource that can inform examples, not as proof every method works for every person.[17]
- **Personal accounts and videos:** invite specific, consented experiences about what people tried and what changed. Label the sample and collection method. Do not display a raw testimonial count as scientific validation.

## Recommended terminology for the product and future planning

Use **Becoming** as the feature name. Call its core records **pathways**, **directions**, **practices**, and **reviews**. Use “identity-based motivation” only to describe the research lens. Use “possible selves” or “future-self continuity” for optional exercises. Use “mental contrasting and implementation intentions” for the WOOP-style planning logic. Use “behavior diagnosis” for capability, opportunity, and motivation checks. Call the feedback “practice evidence” or “progress review,” not an identity test.

The short product brief for a later engineering task should say: **“Design Becoming as a core, Native-first Cairn workflow inside Growth → Transformation. It helps users connect their own values and flexible future direction to small, observable practices, and links those practices to existing goals, habits, tasks, time blocks, reminders, learning, journal entries, and reviews. Keep Today as a light action surface; keep Growth as the planning surface; keep Reflect as the private meaning-making surface. Reuse verified logical entities and do not create duplicate task or journal systems. Preserve offline-first behavior, local backup/restore boundaries, privacy and plugin permissions, Ink & Ember UI, and all 1,450 existing quality checks. Do not edit protected architecture or implement this from this report without a separately approved scoped change.”**

## References

[1]: https://pmc.ncbi.nlm.nih.gov/articles/PMC10741468/ "Exploring the Role of Neuroplasticity in Development, Aging, and Neurodegeneration"
[2]: https://doi.org/10.1080/1047840X.2017.1337406 "An Identity-Based Motivation Framework for Self-Regulation"
[3]: https://doi.org/10.1111/jasp.12776 "What Works to Change Identity? A Rapid Evidence Assessment of Interventions"
[4]: https://doi.org/10.1177/27000710251391610 "The Effects of Future Self-Continuity Interventions on Behavioral Outcomes in Adults"
[5]: https://doi.org/10.1080/17437199.2024.2412996 "Physical Activity Identity Interventions: A Meta-Analysis"
[6]: https://doi.org/10.1371/journal.pone.0222386 "Effects of the Best Possible Self Intervention: A Systematic Review and Meta-Analysis"
[7]: https://pmc.ncbi.nlm.nih.gov/articles/PMC3096582/ "The Behaviour Change Wheel: A New Method for Characterising and Designing Behaviour Change Interventions"
[8]: https://doi.org/10.3389/fpsyg.2021.565202 "A Meta-Analysis of the Effects of Mental Contrasting With Implementation Intentions on Goal Attainment"
[9]: https://doi.org/10.3390/healthcare12232488 "Time to Form a Habit: A Systematic Review and Meta-Analysis of Health Behaviour Habit Formation and Its Predictors"
[10]: https://doi.org/10.1080/17437199.2020.1718529 "A Meta-Analysis of Self-Determination Theory-Informed Intervention Studies in the Health Domain"
[11]: https://doi.org/10.1037/a0015211 "A Meta-Analytic Review of Relationship Education Programs"
[12]: https://doi.org/10.1177/0963721413475622 "The Psychological Self as Actor, Agent, and Author"
[13]: https://github.com/mobinis/Self-care-and-life-changing-v3 "Cairn Native source repository"
[14]: https://online.yale.edu/courses/science-well-being "The Science of Well-Being"
[15]: https://www.bjfogg.com/ "BJ Fogg official website"
[16]: https://jamesclear.com/atomic-habits "Atomic Habits"
[17]: https://www.katymilkman.com/how-to-change "How to Change"
[18]: https://www.nimh.nih.gov/health/publications/bipolar-disorder "Bipolar Disorder"
[19]: https://woopmylife.org/en/science "WOOP Science"
