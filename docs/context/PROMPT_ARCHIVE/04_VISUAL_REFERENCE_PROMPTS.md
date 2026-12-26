
# Cairn — Visual Reference Archive and Design-Generation Prompt Atlas

**Purpose:** Preserve every visual reference embedded in the previous blueprint discussion and turn each one into an actionable visual/design prompt for the native Android app.

**Important:** These references are inspiration and direction, not permission to copy a third party's exact screen, artwork, logo, typography or proprietary design. Use their stated qualities to produce an original, coherent Cairn design. The reference images were supplied in the conversation as image URLs; links are retained below. Some references may be unavailable later, so the written prompt is the durable design requirement.

---

## 1. Master visual prompt — apply to every screen and component

> Design an original native Android interface for Cairn, a private whole-life learning and development environment. Use a calm, tactile, editorial and exploratory visual language with a subtle game-like layer. Build on warm neutral surfaces, restrained domain accents, strong typography, carefully controlled spacing, rounded but disciplined card geometry, clear iconography, soft depth, and focused illustrations/diagrams. Everyday management screens should feel calm and uncluttered; learning screens may be immersive, richly visual and interactive; skill progression may be subtly game-like. Every visual must have a functional purpose and communicate a real relationship, action or state. Optimize first for an Android phone in portrait orientation, narrow screens, one-handed interaction and 2.0× font scaling. Provide light/dark and low-stimulation variants, reduced-motion behavior, accessible contrast, semantic labels and non-color status cues. Do not imitate the reference screen literally. Do not add decorative charts, badges, streaks, gradients or animation without a defined user question or benefit. Use real content hierarchy and plausible data; label sample content as illustrative and never present fake activity as user data.

## 2. Core design tokens and composition rules

### 2.1 Visual identity

- **Surface foundation:** warm neutral/stone/cream in light theme; deep charcoal and low-glare neutral in dark theme.
- **Typography:** readable editorial hierarchy, with distinct title, section, body, supporting and metadata roles. Avoid overly small metadata.
- **Shapes:** a consistent family of rounded corners; cards should not all be nested cards.
- **Spacing:** consistent spacing scale and generous grouping; avoid dense walls of controls.
- **Color:** restrained semantic domain accents; status always includes text/icon/shape as well as color.
- **Depth:** subtle layers, borders and elevation; avoid glassmorphism that harms readability.
- **Iconography:** consistent stroke weight, recognizable metaphors, no mixed visual libraries without a system.
- **Illustration:** purposeful diagrams, course maps, skill maps and a small set of original visual motifs related to Cairn's cairn/stone/path metaphor. Avoid childish mascots or generic stock art.

### 2.2 Suggested domain accents

Psychology—lavender; physical wellbeing—sage; communication—teal; learning—indigo; career/business—amber; money—forest; creativity—rose; life management—slate; identity—deep blue; safety—charcoal. Keep a neutral base and use accents sparingly.

### 2.3 Functional screen quality bar

Every prompt output must include:
- Screen purpose and primary question answered.
- Primary action and secondary actions.
- Visual hierarchy and reading order.
- Data states: empty, loading, populated, error, offline, locked, permission denied, partial and completed.
- Small Android screen layout and large font scale layout.
- TalkBack semantics and minimum touch targets.
- Reduced-motion alternative.
- Compose component breakdown and reusable design tokens.
- Navigation origin/destination and back behavior.
- Clear explanation of which underlying canonical records are displayed or changed.

### 2.4 Do not do

- Do not create five unrelated mini-design systems.
- Do not add extra root tabs for life domains.
- Do not show XP as skill mastery.
- Do not fill all screens with cards, charts or badges.
- Do not make calendar layouts unusable at narrow width.
- Do not hide the main action below decorative headers.
- Do not use color as the only status signal.
- Do not use unbounded animation or parallax.
- Do not copy reference branding or exact proprietary layout.

---

## 3. Visual reference catalogue and prompts

The 37 entries below preserve the references from the earlier blueprint in their original order. Two repeated Pathforge references are intentionally retained because they were used for different purposes in the original discussion.

### Reference 01 — Whole-life life wheel

**Original reference:** [Personal Reflection Tools: LifePie Introspection Tracks Daily Life Categories And Boosts… | Trend Hunter](https://images.openai.com/static-rsc-4/oC1BVVPDQY_ExDeYLHKjiNM3XzxEkuNqVvYQwywCdMVMfYh_k8f0ehuIqGaqkoya4tI5gfwOV5DTBaIngkQpDXXeeABlh9_xSI2bjyrpUqPRmOm0IuZ3omAnp-M5s14AJ8Y98BySNBgD6AAgnasalmrYdcra436wkDKwFy1Wow24KQLwJTTiIXEcxMK8qMNs?purpose=fullsize)

**Use for:** You → Life Map / initial assessment.

**Visual prompt:** Create a life-wheel assessment interface with 8–12 configurable life domains around a central personal overview. Use distinct restrained domain colors and readable labels. Distinguish assessed, unassessed, uncertain and intentionally-not-focused domains without treating unassessed as low. Let the user tap a segment to open a concise assessment panel, adjust a rating or confidence, add a note and inspect historical change. The wheel should remain legible on a phone and have a list-based accessible alternative. Avoid implying that the score is scientific or objective.

### Reference 02 — Universal capture inbox

**Original reference:** [AnyNotes+ • Personal AI Inbox for Notes, Voice, Photos, and Links](https://images.openai.com/static-rsc-4/Bnkk-9mEiJWuecrUnE751HSIEaSVGkf3StzMz5Y6D04qxCbgkY42yKC-O-lEzgJreteiPi70t8F2ngkSndXkL8wU8CCUWdOXz3Qs_c6_EWFjsc5E6PtI8OZdFcxIDSPNhXBLGfAMB3srbHvL1uV7j7tfZ9t32pnB9f8cUyMUXjzUUByPDjeLuw8wjbfDOv36?purpose=fullsize)

**Use for:** Global Capture and Vault Inbox.

**Visual prompt:** Design a low-friction capture sheet that opens from every root destination. Put a large text field first, with optional type chips for thought, task, goal, question, note, resource, practice, journal, finance, venture, person, event, voice and attachment. Do not require a category before saving. Show clear autosave state and “Saved to Inbox.” Below, show a compact recent-captures list and optional follow-up classification. The AI action, if present, is secondary and opt-in. No complex folder picker at capture time.

### Reference 03 — Private mental wellbeing journal

**Original reference:** [Conscio - Mental Health Journaling App by Emura on Dribbble](https://images.openai.com/static-rsc-4/VqjS3moHEj1w_Nn14103UfZjRjQGMQnw1hPjCYVkeoEWZ82uGXI3EkqCDKdsev1TZOzDBJl9huZAtLsC0x1Js1nhO71X_u6OaBnaDVwHFYhailUnlZSWtQSqFAsDIQBGWQlyPjl-fUYay8MUgqDeA2ndUclu0HHtyG_j-B5zhn8gXx0C3e7_Qm3DmPRsttaO?purpose=fullsize)

**Use for:** Vault → Journal; Today optional wellbeing check-in.

**Visual prompt:** Create a private, low-stimulation journal screen. Use a clear date/title, optional mood/energy/stress check-in with text labels, a large writing area, optional guided prompts, attachments and explicit save/lock state. Make privacy visible but not alarming. Journal content must not appear in global previews or automatic AI context. Support free writing without forcing mood ratings. Include a separate neutral recovery/grounding entry point, not a diagnostic dashboard.

### Reference 04 — Communication practice coach

**Original reference:** [SpeakEasy: Conversation Coach](https://images.openai.com/static-rsc-4/MWqeXzxh15kBcxgJW16kWheYor7AooNVgWxbx0lCk7vK60h8H89nsoKmD_aVxzegcwD4C7F9H2sALxwmf3rTK6bDlTh-3bC7cg5VoDEoxbchHM8kXTsJU8anidBSXvrlHfIYVKKYpUTox_2w0LUuJen4XDghOupj6iIwYZRAR2YIvh6h4JteUeLwhMdjZli6?purpose=fullsize)

**Use for:** Learn → Communication scenarios and practice.

**Visual prompt:** Design an interpersonal communication practice screen with one clear scenario, context, learning objective, and a choice of role-play or structured response. Present dialogue turns in a readable conversational layout; provide replay, reflection and optional rubric feedback. Distinguish ethical communication from coercive tactics. Offer skills such as listening, questioning, assertiveness and conflict de-escalation. End with one realistic real-world micro-application and an option to record evidence.

### Reference 05 — English learning and practice

**Original reference:** [Exercícios de Inglês online para todos os níveis - Flexge](https://images.openai.com/static-rsc-4/OGwpuIvPjRTkgbANwyoNjZpQyUm6nOGlfaBkWBf4hK832JGXz2PlT6Iu3zQhI2cg1AIffAwql5NXpY8jO55fzaC11TWyVRQXpvOWs27DaefRSoJWjdt8NSPfNOBnG5YhjaMzQQ2VrkDgHSH9m1LkZv546lanhEisKTzQAq57sfqo3XhwsjnPSMFXYwb1k13Y?purpose=fullsize)

**Use for:** Learn → English path, lesson, exercise and assessment.

**Visual prompt:** Build an English-learning interface with a clear proficiency level, skill dimensions (grammar, vocabulary, listening, pronunciation, speaking, reading, writing), and one focused exercise at a time. Show the target concept, worked example, user attempt, specific correction and next practice. Include a personal error notebook and a way to jump back to the foundational rule behind repeated errors. Keep English separate from general communication training. Avoid gamified clutter or accent-shaming labels.

### Reference 06 — Physical wellbeing dashboard

**Original reference:** [Wellness360 – Mobile Fitness App by Valeryia Tselabionak on Dribbble](https://images.openai.com/static-rsc-4/kqZD6-Tc-Ciw9VL7oHsOpZIwXby6vMBsLtbH1sVqV5VM7P-ZZIpOm4pG2jt7EqBcqFTvUiGZwigMnLFLYXgkUzlHcb7IEHAQtovhGVJ5HwzsZjdqt-C_YJnWyfUvOahF5Xo3rArl-MzRFIq7V6wwRIEbXG3R3O1nW828Xte9hGmynlfDn9M9MZrN-8dOsEX9p?purpose=fullsize)

**Use for:** Vault → Life Ledger → Body/Wellbeing; Today check-ins.

**Visual prompt:** Design a restrained wellbeing overview with optional sleep, energy, movement, workout and recovery summaries. Show trends only when enough real records exist. Make workout logging fast and separate planned workouts from completed sessions. Provide a body/health detail view with limitations and rest days. Avoid medical claims, body-shaming, arbitrary targets or fake health integrations.

### Reference 07 — Career and portfolio presentation

**Original reference:** [Yeremia Milano Mawuntu — Portfolio](https://images.openai.com/static-rsc-4/oLx3PTY4IVIWSttOIxTVup9kJ9UJXa33IZn9Rf8eeQp7C6E2W8PUxuC7rXYbUt5kTAa43_2UkxhYy5L-btFx1QOAnCm0QIsMkyM1vx_XcTcAvs3AOZ3qCrHVhxK4D32G5tw_O44XE4wle5mAxTtU3ZIpSZBmgKXuFuG1T6DrrhHAbAgPnup9oMCB_vJrLMZM?purpose=fullsize)

**Use for:** Vault → Venture/Portfolio and You → Evidence archive.

**Visual prompt:** Create a professional portfolio presentation with large project thumbnails or artifact previews, concise role/skill labels, objective, process, outcome and evidence. Support private drafts and public-ready items as separate visibility states. Make every portfolio item connect to a project, capability, learning path or client delivery. The interface should feel curated and editorial, not like a generic social feed.

### Reference 08 — Foundational curriculum path

**Original reference:** [Pathforge](https://images.openai.com/static-rsc-4/kxX1zQH71wmiGVx_HknyUhi2a1B3Yn4gshX7xQiRWEpzi68zMMOxH40Q_YoMwP5DoPR14VuL2I1zkvk6kqLfQ3QRYk-wA4cNyrijl6_us7sPiLWrtsAiye0kH8YI9shipTTVVBTK4KOFI6geYlagB82M6_LEp-9aKGhHNtHvQMo_bCfrOxAI8XiPQcaqKaV-?purpose=fullsize)

**Use for:** Learn → path overview and curriculum progression.

**Visual prompt:** Create an engaging subject journey from “start here” foundations through branches, modules, lessons and advanced applications. Show prerequisites, optional branches, completed/current/locked-by-prerequisite states and the next recommended node. Include a simple outline alternative. The map should communicate that advanced work rests on foundations; it must not imply a rigid linear route when branches can be explored.

### Reference 09 — Interactive learning lesson

**Original reference:** [Interactive Learning - Web Design by Tino on Dribbble](https://images.openai.com/static-rsc-4/IHAVxkSKi-JqyJuoEae5ZO3eQeoiai1Zi7ocrDo7gXMhLj0bvOwzKd0-MyU40nzPMXyK-qmbHbrQT5wGQB_mzTFKtHu63KLxif_Vz1l38V1t0VIW8r65KFr4v4LK6DR1YbZ8_dUdoRSOw85tUkrjLr8sUAePOhwzv6rU_XJRvQz0zzWWlf1I3QQXvKw1Hxil?purpose=fullsize)

**Use for:** Learn → lesson player and interactive explanation.

**Visual prompt:** Design a lesson player that alternates readable explanation, interactive visual, worked example and small comprehension check. Keep the concept title and progress visible without turning the screen into a progress dashboard. Let the user expand “why it works,” ask for a simpler explanation, inspect a counterexample and write a teach-back. Provide a calm reading mode and a clear return/resume state.

### Reference 10 — Personal knowledge graph for external memory

**Original reference:** [Second Brain: A Knowledge Graph for ADHD Minds | Devpost](https://images.openai.com/static-rsc-4/TZfpQVP1WPyxHNGJZAay3bDYeaxzTN_b9Vqxs3I-nEYvvyUvZll4IzfUmipzJyEKfWemM6FD8o3t7Il6P1L4u3vv6v88oeHtstql5WOL5tfAu-KtjKCz-LdIc3cfBbpsE9udQQrAaD6n0lusb2oVpo2pDa11zx9MMfWlQN_UiowDm5p2lDEn_CIjrrGjBKiV?purpose=fullsize)

**Use for:** Vault → Notes & Concepts, relationship browser.

**Visual prompt:** Create a personal knowledge map connecting concepts, notes, resources, lessons, skills and projects. Use visual clusters, clear edge labels and a focused selected-node panel. Make graph exploration optional; include a readable list/outline. Allow filters by domain and relation type. Avoid a confusing hairball: show a small local neighborhood first and let users expand progressively. Protect private records from graph previews when locked.

### Reference 11 — Visual course map and progress tracker

**Original reference:** [Visual Course Map & Progress Tracker for Educators | EduTree](https://images.openai.com/static-rsc-4/7YLpR-Ldush1aa1pOC0pQASDgJN9CDKPJyZVxd9VciF8tGlBB2kP6uKLHymwWGMVvvj0FL2pwYQsBIw3bIhsjo3q_QduEjDT81lSdndkxkMrZDE-dHIwFyHqMfpsJmMYc0Vb7D3P-YP36Fbiqo3Nm8A_rHkV4QBaF8WccRUEcdLY1eDFfXozR_hWhZpwe1Xv?purpose=fullsize)

**Use for:** Learn → curriculum map and path progress.

**Visual prompt:** Build a course map with modules, lessons, prerequisites, optional activities, completion state and assessment evidence. Use clear hierarchy and a selected-module detail panel. A learner should be able to tell what is next, what is optional, what is blocked by a prerequisite and what they have actually demonstrated. Never equate a watched lesson with mastery.

### Reference 12 — Skill and progression tree (second Pathforge reference)

**Original reference:** [Pathforge](https://images.openai.com/static-rsc-4/kxX1zQH71wmiGVx_HknyUhi2a1B3Yn4gshX7xQiRWEpzi68zMMOxH40Q_YoMwP5DoPR14VuL2I1zkvk6kqLfQ3QRYk-wA4cNyrijl6_us7sPiLWrtsAiye0kH8YI9shipTTVVBTK4KOFI6geYlagB82M6_LEp-9aKGhHNtHvQMo_bCfrOxAI8XiPQcaqKaV-?purpose=fullsize)

**Use for:** You → Skill Tree / Competence progression.

**Visual prompt:** Design a skill progression map whose nodes represent real capabilities, not generic XP levels. Each node shows current evidence stage, prerequisites, practice activity and proof artifacts. Use branching routes and subtle visual unlocks, but avoid implying that a user “unlocks” human worth. Selecting a node opens criteria and evidence. Provide list mode, keyboard/screen-reader navigation and a non-map fallback.

### Reference 13 — Goal strategy map

**Original reference:** [Atlas - Your Personal Goal Strategy Map - DEV Community](https://images.openai.com/static-rsc-4/3U8TcwxJnvrknx2EXqZwvCTHK7yfIB5hQH9iJ2qbpVfwWFM0TaDEWM47Hk7pYrSK3SNGXJzRLDOHHNUZk62g4Aoev-03txtJOEEBnUtzE2H0hEdQA2dot4wVXk0RktZgSy0jpFz9N354uHpfD5hcDka8-unPG4_gSpctmYofGXBctL0iUlRmvqSG3fXINNYG?purpose=fullsize)

**Use for:** Plan → Horizon / goals and outcomes.

**Visual prompt:** Create an outcome strategy map linking a long-term goal to quarterly outcomes, milestones, projects and next actions. Show dependencies and completion evidence; avoid a decorative mind-map with unstructured lines. The user should be able to zoom from horizon to one next task and understand the path back up. Provide an accessible outline.

### Reference 14 — Progress and reflection overview

**Original reference:** [Growthday](https://images.openai.com/static-rsc-4/pDF8bGWggnomb9JNDUtSoLyIZ0kvU08wxOvp8vXgMdogqoGjZRL9z63oXgNmXNkUXaBkfZujuWgiqGui778ZgbNoV00_9-lLITH4wShRfX_NWr5YWZIsGK9W9baa4Tix1MyMpVMCaiY3tLUieypIYQ1iD2z8i8ykdmcH91l65W8Fa5FXLulN5-8sWM9qGW2y?purpose=fullsize)

**Use for:** You → Progress/Insights and periodic review.

**Visual prompt:** Design a progress overview that combines activity, completed work, learning, practice, goals and milestones without flattening them into one score. Include a time-range selector and concise weekly reflection prompts. Show only metrics with real data and provide definitions. The tone should be observational and constructive, never guilt-inducing or competitive.

### Reference 15 — Skill trees and roadmaps

**Original reference:** [SkillTrees & RoadMaps - PeerPush](https://images.openai.com/static-rsc-4/2bvd0wMiY-K-4c8E3f_2ySZrizkZtgsLMUgLIkAWXGVxjRnmcEdLKdHQGF8PJKH1UhIAeqFEBqdor8BDPkNQDcK1PY0T44ol5TtPDvWVhzmkqSqcgPbO4IrJo9CfsOjtR3oblw2HYJp-_V8_J-NNX4HS4zx31gxHUg5ve_bxsK82D2xLLy5S2i5AU5gypcWG?purpose=fullsize)

**Use for:** You → Competence; Learn → prerequisites and roadmaps.

**Visual prompt:** Create a combined skill tree and development roadmap where each branch has prerequisite links, learning routes, practice tasks and evidence criteria. Let users zoom from an overview into a capability. Show alternative routes and optional specializations. Avoid giant static trees that require horizontal scrolling; progressively expand relevant branches.

### Reference 16 — Meaningful image/description accessibility (reference preserved as supplied)

**Original reference:** [Alt Text Examples: Good vs. Bad for 8 Common Image Types | ImageContext](https://images.openai.com/static-rsc-4/LwPcSqAym8VirV_jIG_VarxhaqG65J2K16gLPA4KLOS91_2YwBLEe7-qPdNPC6waLNDx7hAMLehN6VLKrEW7diTvj3ZdDYurpUFR6iTqm6Ywa4cyVU3GqaKHQle18s8kL8HQUR5E4eo8SNuW47jmg4ypYxwUsqv_O8prCh5wqTeYY-LfxRpM0WZBSNYz3rnB?purpose=fullsize)

**Use for:** image descriptions, visual-resource accessibility and content authoring rules.

**Visual prompt:** Treat this as an accessibility/content-quality reference rather than a screen-style reference. Define how Cairn images and diagrams receive meaningful alternative text: describe the information and function, not merely appearance; keep decorative images silent to assistive technology; ensure charts/maps provide a text summary and data/list alternative. Add accessibility review prompts to the design QA checklist.

### Reference 17 — Daily planner and command center

**Original reference:** [Daily Planner App For Smarter Time Management | Arcush](https://images.openai.com/static-rsc-4/bAtPMPXdBxqMH49CMX1K1_2qgOODQYctrnE5K73d3RjRwjPrlop_mdPG1kEgGcfjksArzXhBiVxG7HT9vCuUNViKsXlf1DwUpz7pVjNj5sgULO5Z_Uqpng09Lwkpjxcfu_Op-CdEZHScn_bhDXX6UbUy2N-G6loMZEvM1KQH-pSZMiN2a7mMh9XM4?purpose=fullsize)

**Use for:** Today daily command center and Plan day view.

**Visual prompt:** Design a daily overview that prioritizes the next action, a short list of priorities, schedule context and meaningful work already completed. Keep the timeline readable and allow a quick move to the full calendar. Avoid a dense agenda that fills the whole screen. Show flexible blocks and unplanned time; do not imply that every minute must be booked.

### Reference 18 — HabitFlow routine tracking

**Original reference:** [HabitFlow - Habit Tracker App by ONEBOX | Layers](https://images.openai.com/static-rsc-4/Gmhx3C0AdZfZtP8p7rbOVQTFKc65C9AYVgrUO-BwsXdVaAn9YvRyB82VaPGE_0f1kTqFRK8KEq3TEHYsfr33j6eDyvzn0dNnJUZ4MXtr6khd6rJxemCJdRnluZ8_kfbshkchg37TZZgOwfDrSY8XfOQId_E7eOFyDPTIlUlEul5lV0Xj_ok6lmRn6d87MfAJ?purpose=fullsize)

**Use for:** Today essentials and Plan routines.

**Visual prompt:** Design a compact routine tracker with clear action names, optional minimum/standard/stretch variants, gentle completion feedback and a week view. Distinguish completed, partial, intentionally skipped, paused and missed. No broken-streak red badges or debt accumulation. Support a quick completion and a simple edit path.

### Reference 19 — Habit card interactions

**Original reference:** [Habits App by Andrew Larin on Dribbble](https://images.openai.com/static-rsc-4/QfyAZKdp_f_2JGa7W6hjzlh5tKc57KDijm6rvHX0ks7XfxlCs6wu3HCPEXp4a4XyDs6TFtXp14UZHCB7qULdExaAttIj40dppBci2N-CgjL5s_rWX4KfDXok-R0ghyqQ9rG3mT3l81C8tX3FIQTbvIdGARmjxAFQQO8B1jsmbF_NHAxupQ9WWMRIeBhKB67Q?purpose=fullsize)

**Use for:** routine/behavior cards and Today quick interactions.

**Visual prompt:** Produce a reusable routine card with a clear title, context cue, next action, optional duration and distinct completion/partial/defer controls. Use a restrained color accent and one compact progress signal. Expanding a card reveals notes, trigger and history. Keep touch targets comfortable and avoid squeezing many icons into one row.

### Reference 20 — Goal and life planning dashboard

**Original reference:** [Griply 3.0 | Peerlist](https://images.openai.com/static-rsc-4/A6vWCCZPUsdKlSKgrtyf_gGDD8tYuJ_2vTus8ERGAdzCQAsj0z6tcdSjQT97vg2QYdxW47NsmiuK0-hAoDobkUxyoF4_EJyzel_RvEHunM3ex99m2dfYSfOhwBCeNYDd5jcqfUMbffDgSjSqe57X6Q-t1io1JesT9RUyI6hS3H_HseK8FK6aKWW9gmpFDBH?purpose=fullsize)

**Use for:** Plan → Horizon, goals and milestones.

**Visual prompt:** Create a goal dashboard with outcome statement, reason/importance, progress evidence, milestones, linked projects and the next practical action. Show multiple life goals without making them feel like a performance scorecard. Allow priority changes, pause and review. A goal without a concrete next action should offer to create one rather than displaying fake progress.

### Reference 21 — Freelancer and client project management

**Original reference:** [Project Management Built For Freelancers | Moxie™](https://images.openai.com/static-rsc-4/ONU3-gC1fmT9i-ZJ3WUWiV3tBbe01THRnOgntcI6v0a9XtWcQo5BSOVlqgXBfobh9M5nY2LxNIgB2sZH7EBULk4b4KAOM2448jWFIRz8_c0RkUdlEzciCBCuf9Ea_SR55eXt2ebnR7sL0RnYmPlSrXyjMmwvkPMWbnwcrvj_5Fy_53OEUVB451Davrqx_Ziv?purpose=fullsize)

**Use for:** Vault → Venture / client delivery; Plan project view.

**Visual prompt:** Design a lightweight venture-delivery workspace for solo work: opportunities, leads, offers, active client delivery, scope, milestones, due dates, tasks, payment state and portfolio outcome. Keep the personal People workspace separated; linking a contact to a client is explicit. Do not clone a heavy enterprise CRM. Make delivery status and next action clear.

### Reference 22 — Time blocking and calendar

**Original reference:** [The Ultimate Guide to Time-Blocking Planner Apps in 2025 - Akiflow](https://images.openai.com/static-rsc-4/F5pbmNLXM2izzKhlEmu-2wXKXwsIqY2cTvEJSpyzPUU4TFJ9X1y8h66SFNxdRitBXUAZJ9vhmWqL9waMyoxsmzvvEGwCXgomST69Y6IEPsMNdyEn7mvOhMz3iwG3YkkuJP9M7_ZW9ITpTbDKWhBxd5uUkElPdbO9vq7LrtuyoncZP9l4GK3KNDXSg3P8aLHu?purpose=fullsize)

**Use for:** Plan → Day/Week and Today schedule preview.

**Visual prompt:** Build an Android-friendly time-blocking interface with a vertical day timeline and compact week overview. Blocks must be movable/reschedulable with an accessible edit alternative, show task/appointment context, distinguish estimated from actual time and make free time visible. Preserve overnight blocks, timezone/DST correctness, reminders and alarm state. Do not force a 24-hour radial dial as the primary interaction.

### Reference 23 — AI-assisted milestone creation

**Original reference:** [How to Get AI-Generated Milestones for Your Goals](https://images.openai.com/static-rsc-4/N5hHsCCoDm4jxDKloAK7jAapHslScmPwL9cKNYmtifH12J1LOZ_utNcqTwv3BiCB0mUaVK1rcZKD-YrJTT2siNZr_r2198fbvHElHxqH8qYrHF_QgGEVobqg5HfZfUITRkOZBeqmVG9waW1o18co7OOoH2SytphbAAU0qwybRKm8z_GI7Q8bt2e1y06-gi3j?purpose=fullsize)

**Use for:** Plan goal decomposition assistant (optional AI).

**Visual prompt:** Create a proposal review flow where AI can suggest milestones and tasks from a user-approved goal. Show assumptions, dependencies, uncertainty and estimated effort; let the user edit, accept selectively or reject. Nothing is written to Plan until confirmed. Provide a manual fallback. No false certainty or autonomous life-plan changes.

### Reference 24 — Private notes library

**Original reference:** [Oaklet Notes — Private, AI-Powered Note-Taking App](https://images.openai.com/static-rsc-4/IOOjptqBPi-B8JWTG4oBmevlHYW8ZeKBYN_FKXCtpV635i0LC2Jo5n3j1iDhAO6lZjYpwO6FQ9mZeOvkAguVihLfsvAJSxR2jzS2KXic7-ZWsPfVAUbUBMtNyNTx72wIy9SV7_n8bLZKkyJQLL-Tx6eriptmphNaT0UFyZags2lZx2goXrHRMrDdtHsYpKKR?purpose=fullsize)

**Use for:** Vault → Notes and private knowledge.

**Visual prompt:** Design a private notes library with lightweight note cards, clear titles, tags/collections, backlinks, source references and creation/update dates. Provide fast search and a readable editor. Separate private notes/journal from ordinary searchable notes. Make offline persistence and save status visible. AI suggestions are optional and must not read private notes without authorization.

### Reference 25 — Thought vault and journaling

**Original reference:** [Thought Vault - Journal app design concept by Anshika Khola on Dribbble](https://images.openai.com/static-rsc-4/JTrtxvjuAhrst7DPql4WFxnAutTYq3HdXCV7YnGSvQSxEonaRLJLQflWvV8IeaWV1IrhodPQe2wivLrEJPLTEAooDbZChd4n1YKun82jMmzWjJZFmLOxFGn0qMFPXhGJMovHPFKwlWqeg5R5IOBZc14KlXH6OGLxVT525hajq-ugmIBK7l83Pn3PqYLWn-SI?purpose=fullsize)

**Use for:** Vault → Journal archive and reflection history.

**Visual prompt:** Create a calm journal archive with chronological entries, optional mood markers, reflection labels and clear locked/private state. Allow search only when unlocked and opted in. Show month/week organization, but do not expose sensitive entry content in thumbnails or notification previews. Keep writing surface uncluttered.

### Reference 26 — Structured personal knowledge navigation

**Original reference:** [UNMS](https://images.openai.com/static-rsc-4/YxQdvnaP8H53KKiyhQ24Wwd8VC4RqBhrgnpJVtz5lWwNfnoGal38pa504QY9UwhAKHxPOifCwkPyADboHyRJWM1dNSXAuN3NmGQ0ZhqtYpwAlatJkXt7V_pwR32TJoho2MWTNOzGzmItF_EYKtJOpmtPa-CfbgqscOqewAHPirLY7SFzmD9VipjJ3LfLIEON?purpose=fullsize)

**Use for:** Vault navigation and information architecture.

**Visual prompt:** Design a structured personal knowledge environment with clear category hierarchy, recent items, tags and cross-links. Use a concise overview and predictable navigation. Do not reproduce a complex nested folder tree; surface relationships and search. Keep the five Cairn root destinations stable and put categories inside Vault.

### Reference 27 — Object-based personal knowledge workspace

**Original reference:** [Capacities - A studio for your mind | Capacities](https://images.openai.com/static-rsc-4/5M62Ko-CY_8jF3nPP7R7IUEISPiHYNMTlzhU2weITLe1MyRGG_Cu7EFC7pKfdhZFZaJSu02TewehbKHdXJuVarCGsZp1n-pXcXo2PMyPNFkE4OfESg7pfuFvNi_hbrLmwXGY7gbihufdRbOYrgODsZVEpydUjwN0a6exmp72VBqtiKHdmdARxX-G4sbObf5e?purpose=fullsize)

**Use for:** Vault object types and linked record detail screens.

**Visual prompt:** Create an object-based personal workspace where a note, concept, resource, person, project or playbook has its own clear detail page and links to related objects. Provide a consistent metadata header, body, backlinks/relations and activity history. Avoid building a separate database or duplicated object for every area. Make record type and privacy classification clear.

### Reference 28 — Personal development dashboard

**Original reference:** [Ritma - Goal Tracking, Habit Tracker, Weekly Planning](https://images.openai.com/static-rsc-4/ZlYnA2QuQi6DwEdl00VziEZX7UlNAVHjV7LugtovxnoHBqMalJ2Pmh-Pk45ZMOZ8nN-PmnXA9-vNd3601HVdHw8lh3oCr7H67uW5krCTb-RriVh61v9twd4e2IrzQ_SAme4G06UA5-lQrFdMzziVokKWbrgpOsXxZ91Y6nIHczLWStA6fOVnhtxbZm7WbB-?purpose=fullsize)

**Use for:** You → personal progress and weekly planning overview.

**Visual prompt:** Design a personal development home showing current focus areas, goals, routine continuity, completed effort and this week's next actions. Keep progress descriptive and grounded in activity/evidence. Let the user pause goals and hide domains. Do not use a universal score or streak as the main indicator.

### Reference 29 — Daily goals/self-improvement visual language

**Original reference:** [Mobile App UI for Daily Goals & Self-Improvement by Yuliia Zarzhytska on Dribbble](https://images.openai.com/static-rsc-4/xC0tbM-wAMC94dqECudSuDLTNEWfAL9RgTzu5Rc8bH43xj1wqfmsC86EmJaS1jhjjT3tAL3H7evioW9Ot6icmIqrfmytZawDBnVKv7VcbtqYX8FF6EwFiD0RxaapZXLWU8JEkd943qlqYi4HgxBbnElq4xA8TX3Pd40Vaqg7Rq1QCIJxpeHqDn0dEdwkBiJ7?purpose=fullsize)

**Use for:** Today priorities and goal-related quick cards.

**Visual prompt:** Create a personal daily-goal layout with one primary focus, two or three manageable actions, completion feedback and a compact “what you did” record. Make the user able to change the plan and choose a minimum version. Use a calm visual tone and real action labels rather than abstract motivational slogans.

### Reference 30 — Creative personal portfolio / identity page

**Original reference:** [Adam Doyle | IADT OnShow](https://images.openai.com/static-rsc-4/1xbPIMk9HUUFddexFRF5fw9JD8V7ZGku6wSubbFbFkzYnFQoM1_qvvn5OGdCqgQM9aUzAjUTq7YN8KJfZIVK_f6q0l-xw5JjZc61A9DR59pXLQUapThLxxENtfvdO8bFLvONwexE7DfBdwo7tW7IAaT466QoYM3HVIHK_t20kROxEsKg27JSftUqB15ZFE6?purpose=fullsize)

**Use for:** You → personal identity/portfolio and Vault personal history.

**Visual prompt:** Design an expressive but restrained personal profile/portfolio page with a clear identity statement, selected strengths/areas of interest, projects, artifacts and milestones. Make private information private by default and avoid forced public self-branding. It should work as a personal archive even if the user never publishes it.

### Reference 31 — Whole-life assessment wheel

**Original reference:** [Wheel of Life Assessment - Rate 10 Life Areas - loggd.life](https://images.openai.com/static-rsc-4/rYXxemuE2NkXVzKNO2HcZP0v-nhT-ukOvDqZ5kUEMMd7aozbkdFQ855a1vBwmWaFIUZu55RoGgleXkOfIYv-9EppDPhhgOS5eZERyPBYfCn--M4xGls-AYTdfAy9GbnFitOrmI-p_eyHTDAuRMxUgIYA6ILlabSmSegEnkOZH4L5sF63voh14y8eL-EjpCoy?purpose=fullsize)

**Use for:** You → baseline assessment and history comparison.

**Visual prompt:** Create a second life-wheel treatment focused on assessment clarity and reflection. Show editable categories, historical snapshots and confidence/unknown states. Compare two dates without treating every category as equally important. Include a short reflection prompt and the ability to hide or add categories. Present a simple list alternative for accessibility.

### Reference 32 — Adaptive schedule and interruption recovery

**Original reference:** [FlowSavvy: AI Schedule Planner](https://images.openai.com/static-rsc-4/bHB2upEOpSQBxdE0OH00Mo_nnh88Ee-tlB1_wDu4s5fgt6Gll5O3U4ozSxfRuLHZllNiveyN1qqmWNzRNvPrIArzeSlBUpZTkVbD9LYq7gQBHvulVKF_o0bRUcyvZ4rgjPwxRp05_zDPXGPRQztwJuJXOaORViigUlu5oLolnBj_ZB_HvVFIyarCS4ZhgHJ7?purpose=fullsize)

**Use for:** Plan adaptive scheduling and Today recovery.

**Visual prompt:** Design an adaptive planner that helps place tasks into available time while exposing estimates and assumptions. It must show what moved and why, require confirmation for significant rescheduling, respect fixed commitments and energy settings, and avoid turning the day into a rigid optimized puzzle. Include a “replan gently” mode after interruption and a manual control path.

### Reference 33 — Focus/task initiation timer

**Original reference:** [FlowStack | 집중 작업용 집중 작업 타이머 및 습관 스태커](https://images.openai.com/static-rsc-4/UaFq2y1qYxq0xIibg3WLPGt13FGbTpjN1HeDKY2rPV7pZQx_8YB6vLhmHhR3ClJbU6ZCV0udHazq6FNwaeZmbwjVDBuCBxopuYKwKDBrYHZgfJ33osaiRHkvRriFlqXpGLrcYmsv7ocop-sYRCMcP1B_FSo5Gs-8pDIBFQeptCKqK9XavpQpZx6FRBSreFJ2?purpose=fullsize)

**Use for:** Today focus mode and task start flow.

**Visual prompt:** Create a focused single-task screen with the concrete first action, optional timer, required materials and a visible finish condition. Provide start/pause/stop without losing session notes. Keep distractions hidden but allow an exit and recovery. Timer is optional; the task can be completed without timing. Support reduced motion and large touch targets.

### Reference 34 — Calm, tactile overall design language

**Original reference:** [Zenlife - Mobile Apps by SLAB Design Studio on Dribbble](https://images.openai.com/static-rsc-4/S3POU18WvT_fBaxOGYMfssl0yVUS1ReOnKxgCj_zzpeWShjTS4y7yZXzw8zz0LnoYOw6u6Zskn2OZ6zjOJiKMgwh9qUOy1XEBiLISkfcVf0wwZrvtetA6a7uNrSwi_aI1YROr4QQP5Ky90ad3TJ15aJN98hAnLPvxQBNUSWJOzNKtdo4KbmQsNptbWkwRH-F?purpose=fullsize)

**Use for:** Cairn visual design system and daily screens.

**Visual prompt:** Define Cairn's overall visual language: quiet composition, warm surfaces, calm color, expressive but restrained typography, purposeful whitespace, tactile cards and small moments of delight. Build a consistent component system for Android. The result should feel personal and inviting without becoming a wellness cliché or a decorative mood board.

### Reference 35 — Immersive learning/progression visual language (second Pathforge reference)

**Original reference:** [Pathforge](https://images.openai.com/static-rsc-4/kxX1zQH71wmiGVx_HknyUhi2a1B3Yn4gshX7xQiRWEpzi68zMMOxH40Q_YoMwP5DoPR14VuL2I1zkvk6kqLfQ3QRYk-wA4cNyrijl6_us7sPiLWrtsAiye0kH8YI9shipTTVVBTK4KOFI6geYlagB82M6_LEp-9aKGhHNtHvQMo_bCfrOxAI8XiPQcaqKaV-?purpose=fullsize)

**Use for:** Learn immersive maps and subtle game-like growth.

**Visual prompt:** Define a visual progression environment with connected learning zones, milestone nodes and visible forward movement. Keep the metaphoric map grounded in real concepts, lessons and capabilities. Use small, rewarding transitions and a clear outline mode; never gate essential content behind cosmetic levels or XP.

### Reference 36 — Habit-tracking visual component

**Original reference:** [Habit Tracking App designs, themes, templates and downloadable graphic elements on Dribbble](https://images.openai.com/static-rsc-4/8qnWR0dYh_rSwxJRJYNUWQuxkkKOFjGYwDS2JhYlEHz3c21RF_aRv5QIK4U5xR94LIr8163h0CfmHeAXVk5Y7OKZKYdjBM4r7aIYuZXG7Sj6nf4H06UDT-mpQJv7nIGc3hlfFQz5hNJ0mTF5yvbuvoSmen6gNI4lVlNQGY7d7yCvAeJ9mAB3b8TZ0-Au8MK3?purpose=fullsize)

**Use for:** reusable habit/routine components and weekly rhythm.

**Visual prompt:** Create a small family of reusable routine visualizations: one-tap action card, weekly completion grid, gentle streak/consistency view and a routine detail panel. Explicitly show “paused,” “partial,” “intentionally skipped” and “not scheduled.” Do not use red failure states or erase historical effort. Keep visual density configurable.

### Reference 37 — Local-first knowledge environment

**Original reference:** [Monolith - Your Local-First Knowledge Operating System](https://images.openai.com/static-rsc-4/rvZzk0qFNKubwd8pvsS7TjNOebJVluLPO3M5ns1TtP5GMxhRGXc3o6mCKH8Ia7Hqz7x7K5EZW0dtcldKix04EfFZdX5S5zCwE0etKFAKFxTzXZJRLJPtKTzwisE3tlpGoRESNjmNW-4WXRDakNyYm2X_C_GrMdIwn8Bjef5dAror9eqXmwBIWePEbjb2PJt4?purpose=fullsize)

**Use for:** Vault and overall local-first product architecture/design.

**Visual prompt:** Design a local-first knowledge environment that makes offline storage, organization, search and relationships feel dependable and calm. Provide a clear library/inbox split, object-level details, local file/source indicators and visible backup status. Avoid dark hacker aesthetics or complex node graphs as the default. The user should feel that their information is durable, private and retrievable.

---

## 4. Additional screen-specific prompts derived from the full blueprint

These are implementation prompts, not additional third-party image references.

### 4.1 Today — “Your day, in focus”

> Design a Today dashboard for a real Android app. Start with a calm date/day heading and a “balanced day” or user-selected mode. Place a single “Your next step” card near the top with a concise action, estimated duration, reason and direct start button. Under it show a short editable priorities list, a compact schedule preview, a learning-resume card with exact lesson position, a small practice/recall queue, selected routines and a daily evidence summary. Show completed effort without gamified clutter. Include Global Capture, Low-Energy and Recovery controls. Handle empty, interrupted, offline and low-energy states.

### 4.2 Plan — Day / Week / Horizon / Projects

> Create a Plan workspace with four clear views. Day: readable timeline, task/time-block relationships and actual vs estimated time. Week: capacity, fixed commitments and flexible focus blocks. Horizon: goals, outcomes, milestones and recurring life commitments. Projects: objective, status, Kanban/list, timeline, blockers, dependencies and retrospective. Keep all views connected to one canonical task/goal model. Make narrow-screen calendar interactions and accessibility alternatives explicit.

### 4.3 Learn — curriculum and lesson experience

> Create an immersive learning environment with subject discovery, continue-learning card, foundational path map, prerequisite graph and readable outline. The lesson screen should combine explanation, first principles, diagrams, examples, counterexamples, common misconceptions, guided practice, independent test, application and teach-back. Clearly distinguish encountered/understood/practised/applied/demonstrated/maintained. Show source quality and uncertainty. Allow free exploration and skip only with a visible prerequisite gap state.

### 4.4 Vault — library and playbooks

> Create a personal library with an Inbox, Notes & Concepts, Resources, Playbooks, Life Ledger and optional Money/Venture/People areas. Present records as useful objects with title, kind, source, privacy state, tags and relationships. Keep global capture quick. Journal is visually distinct and clearly locked/private. Do not turn Vault into a folder maze or show AI summaries of private records by default.

### 4.5 You — identity and progress observatory

> Create a personal development observatory with a profile/values area, Life Wheel, capability/skill tree, evidence portfolio, six-dimension progress dashboard, historical timeline and review entry points. Keep “activity,” “completion,” “knowledge,” “skill,” “outcomes” and “consistency” separate. Make uncertainty visible. No universal self-worth score, punitive streak or leaderboards.

### 4.6 Money — accurate personal/business finance

> Design an optional finance workspace with a clear Personal/Business switch, currency label on every amount, cash-flow summary, transactions, commitments, budget vs actual, savings/debt/assets/net-worth views and explicit expected vs received and paid vs committed states. Mask sensitive details in notifications/search previews. BDT is supported, but users may add other currencies. Never silently combine currencies or show an unlabelled normalized amount.

### 4.7 Venture — practical execution

> Design an optional venture workspace with opportunity evidence, leads, offers, delivery pipeline, content production stages, milestones, finance links and portfolio artifacts. Show evidence behind an opportunity rather than confidence theater. Link learning requirements and project tasks. Keep personal contacts separate unless explicitly linked. The 90-day editing path is one configurable learning path with milestones M0–M8, not a separate app.

### 4.8 Recovery mode

> Design a non-punitive return screen after an interruption. State that previous work remains saved, show the exact previous context, summarize only a few relevant unfinished items and offer one small next action, reschedule, pause, discard or review. Do not show every overdue task, streak losses or guilt language. Let the user dismiss the summary.

### 4.9 Accessibility and high-density variants

> For every major screen generate Simple, Balanced and Detailed density variants; include 1.0× and 2.0× font scale layouts, TalkBack reading order and semantic labels, large touch targets, reduced-motion alternatives, high contrast and color-blind-safe state representation. Any graph or chart must have an accessible text/list alternative. No status may depend on color alone.

---

## 5. Visual-generation workflow for OpenCode

1. Establish the design system tokens and reusable Compose components first.
2. Generate visual concepts only for the target five-area information architecture.
3. For each screen, create low-fidelity structure, then high-fidelity visual, then Compose implementation.
4. Do not generate images merely to decorate screens. Prioritize diagrams that explain life, concepts, prerequisites, progress, goals and schedules.
5. Store generated design assets in an organized native asset directory with licensing/provenance metadata.
6. If a third-party image is not licensed for reuse, do not bundle it. Recreate the conceptual treatment with original vector/Compose illustrations.
7. Verify every design against small screens, large fonts, dark mode, reduced motion, TalkBack and data-state variants.
8. Update the design reference map when a screen changes. The visual prompt is not done until it is reflected in a tested native screen.
