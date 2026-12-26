# Cairn — Foundational Whole-Life Prompt

> **Provenance note (recovery, not verbatim):** This file was recovered from the session history (the original user message stored in the OpenCode session database on `2026-12-26`). The recovered text is a reconstruction from the pasted content and may not match the owner's original prompt byte-for-byte. Treat the **union** in [`docs/context/MASTER_REQUIREMENTS.md`](../MASTER_REQUIREMENTS.md) as the authoritative, reconciled product specification, and re-supply the original prompt text if exact verbatim archiving is required.

### Cairn: the whole-life ecosystem blueprint

I would build Cairn around three interconnected systems:

* Life OS: Understand, organize, manage and improve every important area of life.

* Learning OS: Learn anything from its foundations, build knowledge, practise, and develop real capabilities.

* Progress OS: Record everything meaningful, make effort visible, measure improvement, and show what has changed.

These must not become three separate applications inside one app. They should share the same data, goals, activities, knowledge, and progress records.

I also want to make one distinction clear: being visually engaging is not the same as filling every screen with charts, animations, badges and colors. For Cairn, visual design should reduce the mental effort required to understand what is happening.

The goal is to make the app feel like a well-organized personal environment that you want to return to, not another system you have to maintain.

I inspected the existing product architecture and inventory documents. They already propose a five-area navigation structure, but that structure is still a proposal, not something I would treat as an approved implementation target. I would use it as a starting point and define the complete feature system beneath it.

### 1\. The complete product structure

### CAIRN

YOUR PERSONAL LIFE & DEVELOPMENT ECOSYSTEM

One connected system

TODAY

What matters now?

Actions · focus · daily life

PLAN

Where am I going?

Goals · projects · time

LEARN

What am I developing?

Foundations · skills · practice

VAULT

What should I retain?

Knowledge · journal · records

YOU

Who am I becoming?

Competence · assessments · identity · insights · system settings

Global Capture

Quickly record a thought, task, expense, learning note, practice session, idea or event from anywhere.

Proposed information architecture. The five areas are destinations, not five independent data systems.

The five areas have distinct responsibilities.

| Area  | Main responsibility                 | Main question                      |
| ----- | ----------------------------------- | ---------------------------------- |
| Today | Immediate execution and orientation | What should I do now?              |
| Plan  | Future direction and coordination   | What am I working towards?         |
| Learn | Structured development              | What am I learning and practising? |
| Vault | Personal memory and information     | What have I collected and learned? |
| You   | Self-understanding and progress     | How am I changing?                 |

There should be no separate root tab for every life domain. Psychology, money, English, business, fitness and relationships should be accessible through the appropriate shared systems.

### 2\. The foundational features every part of Cairn needs

Before listing individual life domains, we need the common infrastructure. These are the features that make the ecosystem work as one system.

### A. Life map and personal assessment

![Personal Reflection Tools: LifePie Introspection Tracks Daily Life Categories And Boosts… | Trend Hunter](https://images.openai.com/static-rsc-4/oC1BVVPDQY_ExDeYLHKjiNM3XzxEkuNqVvYQwywCdMVMfYh_k8f0ehuIqGaqkoya4tI5gfwOV5DTBaIngkQpDXXeeABlh9_xSI2bjyrpUqPRmOm0IuZ3omAnp-M5s14AJ8Y98BySNBgD6AAgnasalmrYdcra436wkDKwFy1Wow24KQLwJTTiIXEcxMK8qMNs?purpose=fullsize)

Purpose: Give you a visual understanding of your current life.

You need to see where things stand, what is going well, what needs attention and what you haven't assessed yet.

Required features:

* Customizable life domains and subdomains.

* Initial whole-life assessment.

* Baseline assessments for individual capabilities.

* Current circumstances and constraints.

* Strengths, weaknesses, interests and values.

* Important responsibilities.

* Life satisfaction and wellbeing check-ins.

* Areas you want to improve.

* Areas you don't currently want to focus on.

* Historical assessments and comparisons.

* Assessment confidence: known, estimated, uncertain or not assessed.

How it should work:

You complete a guided assessment, but you are never forced to rate every area. Cairn builds a life map from what you actually know.

A low score should not automatically become a task or a source of pressure. It is information.

The map should show both progress and uncertainty. An unassessed area should not look like an area where you're failing.

### B. Personal profile and self-understanding

This is deeper than a profile page.

It should gradually build a private, editable understanding of how you operate.

Features:

* Values and personal principles.

* Interests and motivations.

* Strengths and areas for development.

* Preferred learning methods.

* Personal goals and aspirations.

* Sources of energy and friction.

* Situations you find difficult.

* Personal routines and preferences.

* Decision-making patterns.

* Personal history and important milestones.

* Things you want to change about your behaviour.

* Personal boundaries and non-negotiables.

It should distinguish between your own observations and an AI-generated interpretation. Cairn must never silently decide who you are.

### C. Universal capture and external memory

This is particularly important for reducing the need to remember everything.

![AnyNotes+ • Personal AI Inbox for Notes, Voice, Photos, and Links](https://images.openai.com/static-rsc-4/Bnkk-9mEiJWuecrUnE751HSIEaSVGkf3StzMz5Y6D04qxCbgkY42yKC-O-lEzgJreteiPi70t8F2ngkSndXkL8wU8CCUWdOXz3Qs_c6_EWFjsc5E6PtI8OZdFcxIDSPNhXBLGfAMB3srbHvL1uV7j7tfZ9t32pnB9f8cUyMUXjzUUByPDjeLuw8wjbfDOv36?purpose=fullsize)

Purpose: Capture something immediately without first deciding where it belongs.

You should not have to navigate through five screens to record a thought.

Capture types:

* Thought or idea.

* Task or responsibility.

* Goal or aspiration.

* Learning question.

* New concept.

* Resource or video.

* Book or article.

* Practice session.

* Journal entry.

* Mood or wellbeing observation.

* Expense or income.

* Business opportunity.

* Person or relationship note.

* Important event.

* Voice memo.

* Photo or attachment.

Every captured item goes into an Inbox.

Cairn then helps you classify it, connect it to an existing item, schedule it, convert it into a learning activity, or archive it.

Important: capture should be fast; organization can happen later.

### D. Universal search and relationship navigation

You need to find anything without remembering which module contains it.

Search should include:

* Goals.

* Projects.

* Tasks.

* Skills.

* Courses.

* Lessons.

* Concepts.

* Resources.

* Journal entries, subject to privacy locks.

* People and records, subject to permissions.

* Progress evidence.

* Financial records.

Search results should show relationships.

For example, searching for active listening might show:

* The communication skill.

* Its foundational concepts.

* The lesson you completed.

* The exercises you practised.

* The book you saved.

* Your journal reflections.

* Your real-world application records.

* Your current competence assessment.

That is much more useful than returning six disconnected search results.

### 3\. The complete whole-life domain system

These are the areas I would support. They should share common templates and engines, but each needs its own subject-specific content and workflows.

The domains below are a comprehensive starting taxonomy. They are not all equally urgent, and they should remain editable.

### Domain 1 — Mind, psychology and self-understanding

![Conscio - Mental Health Journaling App by Emura on Dribbble](https://images.openai.com/static-rsc-4/VqjS3moHEj1w_Nn14103UfZjRjQGMQnw1hPjCYVkeoEWZ82uGXI3EkqCDKdsev1TZOzDBJl9huZAtLsC0x1Js1nhO71X_u6OaBnaDVwHFYhailUnlZSWtQSqFAsDIQBGWQlyPjl-fUYay8MUgqDeA2ndUclu0HHtyG_j-B5zhn8gXx0C3e7_Qm3DmPRsttaO?purpose=fullsize)

Purpose: Understand how you think, feel, react, make decisions and behave.

This should be one of Cairn's deepest learning and development areas.

| Feature                | What it should do                                                        |
| ---------------------- | ------------------------------------------------------------------------ |
| Self-awareness         | Identify thoughts, emotions, needs and recurring patterns                |
| Emotional literacy     | Recognize and name emotions, understand triggers and intensity           |
| Emotional regulation   | Learn and practise appropriate regulation strategies                     |
| Cognitive psychology   | Learn attention, memory, perception, learning and reasoning              |
| Behavioural psychology | Understand conditioning, reinforcement, motivation and behaviour         |
| Cognitive biases       | Recognize common thinking errors and test assumptions                    |
| Self-concept           | Explore identity, beliefs, confidence and self-respect                   |
| Stress management      | Identify stressors, responses, recovery and coping strategies            |
| Mental wellbeing       | Track subjective wellbeing, difficulties, support and recovery practices |
| Resilience             | Develop coping, adaptability and recovery skills                         |
| Decision-making        | Understand choices, uncertainty, consequences and trade-offs             |
| Personal patterns      | Record recurring situations, responses and outcomes                      |

It needs a guided curriculum from foundational psychology to advanced topics.

It should also have an important boundary: Cairn can support self-reflection, education, coping skills and tracking, but it must not diagnose conditions or pretend to replace professional mental healthcare. It should provide appropriate routes to human support when someone needs it.

### Domain 2 — Communication, social intelligence and relationships

![SpeakEasy: Conversation Coach](https://images.openai.com/static-rsc-4/MWqeXzxh15kBcxgJW16kWheYor7AooNVgWxbx0lCk7vK60h8H89nsoKmD_aVxzegcwD4C7F9H2sALxwmf3rTK6bDlTh-3bC7cg5VoDEoxbchHM8kXTsJU8anidBSXvrlHfIYVKKYpUTox_2w0LUuJen4XDghOupj6iIwYZRAR2YIvh6h4JteUeLwhMdjZli6?purpose=fullsize)

Purpose: Become better at understanding people, communicating clearly and managing relationships.

Features:

* Speaking clearly and organizing thoughts.

* Active listening.

* Asking good questions.

* Reading conversational context.

* Nonverbal communication.

* Body language and facial expressions.

* Emotional awareness in conversations.

* Empathy and perspective-taking.

* Assertiveness and boundaries.

* Conflict resolution.

* Negotiation.

* Persuasion and ethical influence.

* Public speaking.

* Social confidence.

* Difficult conversations.

* Relationship maintenance.

* Understanding manipulation, coercion and deceptive persuasion so you can recognize and defend against them.

* Ethical communication and respect for other people's autonomy.

Advanced learning should include social psychology, attribution, group dynamics, power relationships, influence, status, trust and interpersonal behaviour.

Interaction: Lessons lead to simulations, role-play, real-world conversation experiments, reflection and competence reassessment.

### Domain 3 — English and language development

![Exercícios de Inglês online para todos os níveis - Flexge](https://images.openai.com/static-rsc-4/OGwpuIvPjRTkgbANwyoNjZpQyUm6nOGlfaBkWBf4hK832JGXz2PlT6Iu3zQhI2cg1AIffAwql5NXpY8jO55fzaC11TWyVRQXpvOWs27DaefRSoJWjdt8NSPfNOBnG5YhjaMzQQ2VrkDgHSH9m1LkZv546lanhEisKTzQAq57sfqo3XhwsjnPSMFXYwb1k13Y?purpose=fullsize)

Purpose: Develop practical English ability, not merely complete English lessons.

Features:

* Initial proficiency assessment.

* Grammar from fundamentals.

* Vocabulary and word families.

* Pronunciation and phonetics.

* Listening comprehension.

* Speaking fluency.

* Sentence construction.

* Reading comprehension.

* Writing.

* Conversation practice.

* Everyday situations.

* Professional communication.

* Presentation and storytelling.

* Accent intelligibility.

* Error notebook.

* Personal vocabulary collection.

* Spaced repetition.

* Speech recordings, where device permissions and privacy settings allow.

* Playback and comparison of recordings.

* Speaking rubrics and progress assessments.

A major feature should be personal error intelligence.

If you repeatedly make a particular grammar or pronunciation error, Cairn should connect it to the foundational concept you need to relearn, then create targeted exercises.

### Domain 4 — Physical health, fitness and body

![Wellness360 – Mobile Fitness App by Valeryia Tselabionak on Dribbble](https://images.openai.com/static-rsc-4/kqZD6-Tc-Ciw9VL7oHsOpZIwXby6vMBsLtbH1sVq5VM7P-ZZIpOm4pG2jt7EqBcqFTvUiGZwigMnLFLYXgkUzlHcb7IEHAQtovhGVJ5HwzsZjdqt-C_YJnWyfUvOahF5Xo3rArl-MzRFIq7V6wwRIEbXG3R3O1nW828Xte9hGmynlfDn9M9MZrN-8dOsEX9p?purpose=fullsize)

Purpose: Manage physical wellbeing and develop physical capabilities.

Features:

* Fitness baseline.

* Strength training.

* Cardiovascular fitness.

* Mobility and flexibility.

* Posture and movement.

* Exercise programs.

* Workout logging.

* Exercise technique library.

* Progressive training plans.

* Recovery tracking.

* Sleep tracking.

* Energy check-ins.

* Nutrition education.

* Meal planning and food records.

* Hydration reminders.

* Body measurements, if desired.

* Personal records.

* Injury and limitation notes.

* Rest days and recovery plans.

The system should distinguish educational fitness guidance from medical advice. It should not prescribe treatment or assume that every body has the same needs.

### Domain 5 — Appearance, grooming and personal presentation

Features:

* Hygiene routines.

* Skincare education and routines.

* Haircare.

* Clothing fundamentals.

* Wardrobe inventory.

* Outfit combinations.

* Personal style exploration.

* Grooming checklists.

* Posture and presence.

* Body language practice.

* Occasion-based preparation.

* Shopping lists and wardrobe gaps.

* Personal presentation goals.

Visual features matter particularly here: outfit boards, before-and-after records (optional), wardrobe combinations, checklists and saved references.

### Domain 6 — Learning, knowledge and intellectual development

Features:

* Reading programs.

* Book library.

* Video and article library.

* Research projects.

* Note-taking.

* Concept maps.

* Critical thinking.

* Logic and reasoning.

* Scientific literacy.

* Information evaluation.

* Memory and recall.

* Study planning.

* Knowledge connections.

* Writing and explanation practice.

* Learning experiments.

* Personal knowledge graph.

This domain should power learning across all other domains, rather than becoming another isolated collection of courses.

### Domain 7 — Career, business and professional development

![Yeremia Milano Mawuntu — Portfolio](https://images.openai.com/static-rsc-4/oLx3PTY4IVIWSttOIxTVup9kJ9UJXa33IZn9Rf8eeQp7C6E2W8PUxuC7rXYbUt5kTAa43_2UkxhYy5L-btFx1QOAnCm0QIsMkyM1vx_XcTcAvs3AOZ3qCrHVhxK4D32G5tw_O44XE4wle5mAxTtU3ZIpSZBmgKXuFuG1T6DrrhHAbAgPnup9oMCB_vJrLMZM?purpose=fullsize)

Purpose: Turn interests and capabilities into useful professional work and economic opportunities.

Features:

* Career direction and exploration.

* Professional skill maps.

* Portfolio and project history.

* Business idea capture.

* Market research.

* Customer discovery.

* Business model design.

* AI automation agency development.

* SaaS product development.

* Software agency development.

* Digital product development.

* Content creation.

* E-commerce.

* Affiliate marketing.

* Sales and negotiation.

* Marketing and distribution.

* Lead and contact management.

* Offer development.

* Delivery workflows.

* Business financial tracking.

* Venture milestones and post-project reviews.

Your existing business interests can be represented as venture types rather than separate root applications.

A business project should connect to the skills required to execute it. For example, building a SaaS product might create learning goals for programming, product research, sales, UX and financial management.

### Domain 8 — Money and financial literacy

Features:

* Income and expense tracking.

* Categories and budgets.

* Recurring expenses.

* Savings goals.

* Emergency fund planning.

* Debt tracking.

* Financial obligations.

* Net worth.

* Asset and liability records.

* Cash-flow projections.

* Financial education.

* Investing education.

* Risk understanding.

* Business and personal finance separation.

* Financial milestones.

* Financial review.

For actual investment decisions, the system should distinguish educational material from personalized investment advice. It should also support local currency, including BDT, alongside other currencies.

### Domain 9 — Life management and responsibilities

Features:

* Tasks.

* Projects.

* Calendar.

* Time blocking.

* Reminders.

* Routines.

* Checklists.

* Recurring responsibilities.

* Household management.

* Document and renewal tracking.

* Maintenance schedules.

* Shopping lists.

* Errands.

* Important dates.

* Travel planning.

* Personal administration.

* Waiting-for lists.

* Delegated responsibilities.

* Daily and weekly reviews.

This is where Cairn helps manage the ordinary responsibilities that can otherwise consume attention.

### Domain 10 — Identity, values and direction

Features:

* Personal values.

* Life vision.

* Long-term aspirations.

* Principles and commitments.

* Identity exploration.

* Strengths and interests.

* Personal standards.

* Boundaries.

* Meaningful experiences.

* Life milestones.

* Decision journal.

* Reflection on the person you want to become.

This should not be a system that tells you who you ought to be. It should help you clarify and evaluate your own direction.

### Domain 11 — Creativity, hobbies and exploration

Features:

* Creative projects.

* Photography.

* Music learning.

* Writing.

* Art and design.

* Hobbies.

* Personal experiments.

* Experiences to try.

* Places to visit.

* Inspiration collections.

* Creative practice logs.

* Finished work portfolio.

This domain matters because a whole life cannot be reduced to productivity and self-improvement.

### Domain 12 — Safety, resilience and personal infrastructure

Features:

* Important documents inventory.

* Emergency contacts.

* Emergency plans.

* Digital security checklist.

* Account and device security records, without storing passwords in plain text.

* Backup status.

* Important renewal dates.

* Personal risk register.

* Recovery plans.

* Data privacy controls.

* Personal information access and deletion controls.

This is the domain that helps protect the rest of your life from avoidable disruption.

### 4\. The Learning OS — the most important shared engine

This is where I would invest particularly heavily.

You said something important: you need to learn from fundamentals because otherwise you end up building on gaps in your understanding.

Cairn should therefore have a universal learning engine, not just individual courses.

![Pathforge](https://images.openai.com/static-rsc-4/kxX1zQH71wmiGVx_HknyUhi2a1B3Yn4gshX7xQiRWEpzi68zMMOxH40Q_YoMwP5DoPR14VuL2I1zkvk6kqLfQ3QRYk-wA4cNyrijl6_us7sPiLWrtsAiye0kH8YI9shipTTVVBTK4KOFI6geYlagB82M6_LEp-9aKGhHNtHvQMo_bCfrOxAI8XiPQcaqKaV-?purpose=fullsize)

![Interactive Learning - Web Design by Tino on Dribbble](https://images.openai.com/static-rsc-4/IHAVxkSKi-JqyJuoEae5ZO3eQeoiai1Zi7ocrDo7gXMhLj0bvOwzKd0-MyU40nzPMXyK-qmbHbrQT5wGQB_mzTFKtHu63KLxif_Vz1l38V1t0VIW8r65KFr4v4LK6DR1YbZ8_dUdoRSOw85tUkrjLr8sUAePOhwzv6rU_XJRvQz0zzWWlf1I3QQXvKw1Hxil?purpose=fullsize)

![Second Brain: A Knowledge Graph for ADHD Minds | Devpost](https://images.openai.com/static-rsc-4/TZfpQVP1WPyxHNGJZAay3bDYeaxzTN_b9Vqxs3I-nEYvvyUvZll4IzfUmipzJyEKfWemM6FD8o3t7Il6P1L4u3vv6v88oeHtstql5WOL5tfAu-KtjKCz-LdIc3cfBbpsE9udQQrAaD6n0lusb2oVpo2pDa11zx9MMfWlQN_UiowDm5p2lDEn_CIjrrGjBKiV?purpose=fullsize)

![Visual Course Map & Progress Tracker for Educators | EduTree](https://images.openai.com/static-rsc-4/7YLpR-Ldush1aa1pOC0pQASDgJN9CDKPJyZVxd9VciF8tGlBB2kP6uKLHymwWGMVvvj0FL2pwYQsBIw3bIhsjo3q_QduEjDT81lSdndkxkMrZDE-dHIwFyHqMfpsJmMYc0Vb7D3P-YP36Fbiqo3Nm8A_rHkV4QBaF8WccRUEcdLY1eDFfXozR_hWhZpwe1Xv?purpose=fullsize)

### A. Every subject needs a learning hierarchy

The hierarchy should look like this:

Subject

Psychology, programming, English, finance, etc.

Domain / Branch

A major area within the subject

Foundational concepts

The principles and prerequisites you must understand

Modules and lessons

Structured explanations and guided examples

Practice and application

Exercises, scenarios, projects and real-world use

Assessment and mastery

Recall, explanation, performance and evidence

But the system must also support dependencies between concepts. Not every subject is a simple linear course.

For example, understanding machine learning requires some combination of mathematics, statistics, programming and data concepts. Cairn should show those prerequisites.

### B. Every lesson needs a consistent structure

Every substantial lesson should contain:

* Why this matters: What problem does the concept help solve?

* Prerequisites: What should you understand first?

* Plain-language explanation: Start with an accessible explanation.

* First principles: Explain the underlying mechanisms.

* Visual explanation: Diagram, model, animation or worked example.

* Examples: Show the concept in familiar and unfamiliar situations.

* Counterexamples: Show where the concept does not apply.

* Common misconceptions: Explain what beginners often get wrong.

* Guided practice: Work through an example together.

* Independent practice: Try without the explanation.

* Application: Use the concept in a realistic situation.

* Recall: Retrieve the idea later without looking.

* Teach-back: Explain it in your own words.

* Mastery check: Demonstrate the required understanding.

This structure should be configurable for different subjects, but the underlying learning principles should remain consistent.

### C. Build a prerequisite and knowledge graph

This is essential for your fundamentals-first requirement.

Suppose you are learning persuasion.

Cairn should show a dependency path such as:

* Basic communication.

* Attention and perception.

* Motivation.

* Needs and incentives.

* Social influence.

* Persuasion mechanisms.

* Ethical application.

* Advanced negotiation.

If you struggle with a later concept, Cairn should be able to identify the missing prerequisite and take you back to it.

The graph should allow:

* Prerequisite relationships.

* Related concepts.

* Contradictory ideas.

* Alternative explanations.

* Cross-subject connections.

* Difficulty levels.

* Mastery status.

* Source references.

You should be able to open a concept and see where it fits into the larger subject.

### D. Different ways to learn the same concept

Not everyone understands a concept through one explanation.

Each lesson should support:

* Text explanation.

* Diagrams.

* Step-by-step walkthroughs.

* Worked examples.

* Short videos.

* Audio explanations.

* Interactive exercises.

* Scenario simulations.

* Flashcards.

* Questions and answers.

* Practical projects.

A user should be able to say:

* Explain it more simply.

* Start from zero.

* Give me an analogy.

* Show me a diagram.

* Explain why it works.

* Give me a practical example.

* Test whether I actually understand it.

* Show me the prerequisite I am missing.

This should be a normal part of the learning experience, not an advanced AI feature hidden elsewhere.

### E. Learning quality and source management

Cairn should not pretend that every lesson or AI-generated explanation is authoritative.

Every substantial resource needs:

* Source and author.

* Publication date, where available.

* Subject and difficulty.

* Reliability classification.

* References.

* Learning objectives.

* Related concepts.

* Personal notes.

* Completion status.

* Application opportunities.

AI-generated explanations should distinguish established knowledge from hypotheses, interpretations and uncertainty.

### 5\. The Progress OS — make your effort visible

This needs to be a central system with its own data model.

![Pathforge](https://images.openai.com/static-rsc-4/kxX1zQH71wmiGVx_HknyUhi2a1B3Yn4gshX7xQiRWEpzi68zMMOxH40Q_YoMwP5DoPR14VuL2I1zkvk6kqLfQ3QRYk-wA4cNyrijl6_us7sPiLWrtsAiye0kH8YI9shipTTVVBTK4KOFI6geYlagB82M6_LEp-9aKGhHNtHvQMo_bCfrOxAI8XiPQcaqKaV-?purpose=fullsize)

![Atlas - Your Personal Goal Strategy Map - DEV Community](https://images.openai.com/static-rsc-4/3U8TcwxJnvrknx2EXqZwvCTHK7yfIB5hQH9iJ2qbpVfwWFM0TaDEWM47Hk7pYrSK3SNGXJzRLDOHHNUZk62g4Aoev-03txtJOEEBnUtzE2H0hEdQA2dot4wVXk0RktZgSy0jpFz9N354uHpfD5hcDka8-unPG4_gSpctmYofGXBctL0iUlRmvqSG3fXINNYG?purpose=fullsize)

![Growthday](https://images.openai.com/static-rsc-4/pDF8bGWggnomb9JNDUtSoLyIZ0kvU08wxOvp8vXgMdogqoGjZRL9z63oXgNmXNkUXaBkfZujuWgiqGui778ZgbNoV00_9-lLITH4wShRfX_NWr5YWZIsGK9W4baa4Tix1MyMpVMCaiY3tLUieypIYQ1iD2z8i8ykdmcH91l65W8Fa5FXLulN5-8sWM9qGW2y?purpose=fullsize)

![SkillTrees & RoadMaps - PeerPush](https://images.openai.com/static-rsc-4/2bvd0wMiY-K-4c8E3f_2ySZrizkZtgsLMUgLIkAWXGVxjRnmcEdLKdHQGF8PJKH1UhIAeqFEBqdor8BDPkNQDcK1PY0T44ol5TtPDvWVhzmkqSqcgPbO4IrJo9CfsOjtR3oblw2HYJp-_V8_J-NNX4HS4zx31gxHUg5ve_bxsK82D2xLLy5S2i5AU5gypcWG?purpose=fullsize)

I would not rely on one progress percentage.

You need at least six different forms of progress.

| Progress type | What it records                  | Visual representation          |
| ------------- | -------------------------------- | ------------------------------ |
| Activity      | What you did                     | Activity timeline              |
| Completion    | What you finished                | Milestones and checklists      |
| Knowledge     | What you understand and remember | Concept mastery map            |
| Skill         | What you can perform             | Skill levels and evidence      |
| Outcomes      | What changed in your life        | Before/after comparisons       |
| Consistency   | How regularly you engage         | Calendar and activity patterns |

### A. The personal activity timeline

Every meaningful action should generate a record.

Examples:

* Studied a lesson.

* Completed a practice exercise.

* Read ten pages.

* Practised English for fifteen minutes.

* Completed a workout.

* Recorded a reflection.

* Applied a new communication technique.

* Finished a project milestone.

* Learned a new concept.

* Completed a difficult responsibility.

Each event should record what happened, when, what it related to, and whether there is evidence or an artifact.

The timeline is important because it gives you a factual answer to:

What did I actually do?

### B. The mastery system

I recommend a progression model with distinct states:

### 0

Not started

Not yet explored

### 1

Discovered

You have encountered the concept

### 2

Understood

You can explain the basics

### 3

Practised

You have completed guided and independent practice

### 4

Applied

You have used it in a real or realistic situation

### 5

Demonstrated

Evidence shows you can perform it reliably

### 6

Maintained

You retain and apply it over time

Suggested progression states. Not every subject or skill needs to use every state.

This is not a claim that a person's ability can always be reduced to a number. It is a practical way of showing the difference between exposure and competence.

### C. The personal achievement archive

Every completed meaningful activity should leave behind something tangible.

For example:

* Completed work.

* Notes.

* A solved exercise.

* A project.

* A recording.

* A reflection.

* A skill assessment.

* A decision.

* A real-world application.

* A milestone.

You should be able to open a month and see what you produced.

This is particularly important when daily activity feels invisible.

### D. The progress dashboard

It should show:

* What you have done today.

* What you completed this week.

* Total learning time.

* Practice completed.

* Skills currently developing.

* Recent milestones.

* Projects moving forward.

* Goals achieved.

* Areas that have received no attention.

* Historical comparisons.

* Evidence of improvement.

* Your most significant accomplishments.

The dashboard should not turn everything into a competition against your past self. It should help you understand what happened.

### E. Gentle gamification

I would include game-like elements, but they should reward genuine development.

![PoE 2 0.4 Best Atlas Tree & Map Farming Strats (Fate of the Vaal) | PoE 2 The Last of the Druids Atlas Guide](https://images.openai.com/static-rsc-4/ErzI_0JBiBYqRrLiRrNAb4BWP8cq7APQrdoSxjalYAFpOt_0dy0YtJ2A3T3axpWe5q5_3U7ebWvHGML9DC3wwYXUn75jIyN8zAOz-vENP5_oHnMCx68ggcv9OTHqY6mDy8sYmDq9VYu_icuSCsc53VsqOIqeBRJqUdz3I8bpM_4_QcAMS-e_pNDMqD6m9vD3?purpose=fullsize)

Skill trees and progression maps

Skills unlock deeper learning paths as you demonstrate prerequisites and competence.

Potential features:

* Skill trees.

* Milestone celebrations.

* Personal badges.

* Collections of completed work.

* Level progression.

* Personal quests.

* Weekly challenges.

* Optional streaks.

* Experience points for meaningful actions.

* Visual growth maps.

* Custom rewards.

* Progress animations.

But there are rules:

* XP must not be treated as proof of competence.

* Missing a day must not erase progress.

* No punitive streak loss.

* No fake urgency.

* No meaningless points for opening the app.

* No leaderboards or social comparison by default.

* No reward mechanism that encourages unhealthy overwork.

The game layer should make progress satisfying, not make you dependent on the app.

### 6\. Today — your daily command center

![Alt Text Examples: Good vs. Bad for 8 Common Image Types | ImageContext](https://images.openai.com/static-rsc-4/LwPcSqAym8VirV_jIG_VarxhaqG65J2K16gLPA4KLOS91_2YwBLEe7-qPdNPC6waLNDx7hAMLehN6VLKrEW7diTvj3ZdDYurpUFR6iTqm6Ywa4cyVU3GqaKHQle18s8kL8HQUR5E4eo8SNuW47jmg4ypYxwUsqv_O8prCh5wqTeYY-LfxRpM0WZBSNYz3rnB?purpose=fullsize)

![Daily Planner App For Smarter Time Management | Arcush](https://images.openai.com/static-rsc-4/bAtPMPXdBxqMH49CMXxpXAixK_1ST2qgOODQYctrnE5K73d3RjRwjPrlop_mdPG1kEgGcfjksArzXhBiVxG7HT9vCuUNViKsXlf1DwUpz7pVjNj5sgULO5Z_Uqpng09Lwkpjxcfu_Op-CdEZHScn_bhDXX6UbUy2N-G6loMZEvM1KQH-pSZMiN2a7mMh9XM4?purpose=fullsize)

![HabitFlow - Habit Tracker App by ONEBOX | Layers](https://images.openai.com/static-rsc-4/Gmhx3C0AdZfZtP8p7rbOVQTFKc65C9AYVgrUO-BwsXdVaAn9YvRyB82VaPGE_0f1kTqFRK8KEq3TEHYsfr33j6eDyvzn0dNnJUZ4MXtr6khd6rJxemCJdRnluZ8_kfbshkchg37TZZgOwfDrSY8XfOQId_E7eOFyDPTIlUlEul5lV0Xj_ok6lmRn6d87MfAJ?purpose=fullsize)

![Habits App by Andrew Larin on Dribbble](https://images.openai.com/static-rsc-4/QfyAZKdp_f_2JGa7W6hjzlh5tKc57KDijm6rvHX0ks7XfxlCs6wu3HCPEXp4a4XyDs6TFtXp14UZHCB7qULdExaAttIj40dppBci2N-CgjL5s_rWX4KfDXok-R0ghyqQ9rG3mT3l81C8tX3FIQTbvIdGARmjxAFQQO8B1jsmbF_NHAxupQ9WWMRIeBhKB67Q?purpose=fullsize)

Today should answer three questions immediately:

* What is happening?

* What matters most?

* What is the next manageable action?

It should contain:

| Feature            | Function                                                      |
| ------------------ | ------------------------------------------------------------- |
| Daily overview     | See your day and important commitments                        |
| Next action        | One clearly recommended next step                             |
| Daily priorities   | Select a small number of meaningful priorities                |
| Schedule           | See time blocks and appointments                              |
| Tasks              | See due and available tasks                                   |
| Learning session   | Continue the active learning path                             |
| Practice queue     | Show exercises and recall due                                 |
| Routines           | Display selected daily routines                               |
| Wellbeing check-in | Optional mood, energy and stress check-in                     |
| Quick capture      | Record something immediately                                  |
| Progress summary   | See what you've already accomplished                          |
| Low-energy mode    | Reduce today's expectations                                   |
| Recovery mode      | Help restart after a difficult or disrupted period            |
| Pinned guidance    | Keep important instructions and personal reminders accessible |

### The most important feature: adaptive daily planning

A rigid planner assumes that every day is equally productive.

That is unrealistic.

Cairn should support three levels of a day:

Minimum

### 2–5

Minutes for essential continuity.

Standard

### Normal

Your realistic planned workload.

Stretch

### Extra

Optional additional work when capacity allows.

The app should help you scale the day without making you feel that you have failed.

It should also distinguish:

* Not completed.

* Deferred intentionally.

* No longer relevant.

* Blocked.

* Completed.

* Partially completed.

A missed task should not automatically become overdue forever. It should ask whether you want to reschedule, simplify, discard or reconsider it.

### 7\. Plan — goals, projects and time

![Griply 3.0 | Peerlist](https://images.openai.com/static-rsc-4/A6vWCCZPUsdKlSKgrtyf_gGDD8tYuJ_2vTus8ERGAdzCQAsj0z6tcdSjQT97vg2QYdxW47NsmiuK0-hAoDobkUxyoF-4_EJyzel_RvEHunM3ex99m2dfYSfOhwBCeNYDd5jcqfUMbffDgSjSqe57X6Q-t1io1JesT9RUyI6hS3H_HseK8FK6aKWW9gmpFDBH?purpose=fullsize)

![Project Management Built For Freelancers | Moxie™](https://images.openai.com/static-rsc-4/ONU3-gC1fmT9i-ZJ3WUWiV3tBbe01THRnOgntcI6v0a9XtWcQo5BSOVlqgXBfobh9M5nY2LxNIgB2sZH7EBULk4b4KAOM2448jWFIRz8_c0RkUdlEzciCBCuf9Ea_SR55eXt2ebnR7sL0RnYmPlSrXyjMmwvkPMWbnwcrvj_5Fy_53OEUVB451Davrqx_Ziv?purpose=fullsize)

![The Ultimate Guide to Time-Blocking Planner Apps in 2025 - Akiflow](https://images.openai.com/static-rsc-4/F5pbmNLXM2izzKhlEmu-2wXKXwsIqY2cTvEJSpyzPUU4TFJ9X1y8h66SFNxdRitBXUAZJ9vhmWqL9waMyoxsmzvvEGwCXgomST69Y6IEPsMNdyEn7mvOhMz3iwG3YkkuJP9M7_ZW9ITpTbDKWhBxd5uUkElPdbO9vq7LrtuyoncZP9l4GK3KNDXSg3P8aLHu?purpose=fullsize)

![How to Get AI-Generated Milestones for Your Goals](https://images.openai.com/static-rsc-4/N5hHsCCoDm4jxDKloAK7jAapHslScmPwL9cKNYmtifH12J1LOZ_utNcqTwv3BiCB0mUaVK1rcZKD-YrJTT2siNZr_r2198fbvHElHxqH8qYrHF_QgGEVobqg5HfZfUITRkOZBeqmVG9waW1o18co7OOoH2SytphbAAU0qwybRKm8z_GI7Q8bt2e1y06-gi3j?purpose=fullsize)

Plan should connect your long-term ambitions to the actions you take.

### Features

Direction and goals

* Life vision.

* Long-term goals.

* Annual goals.

* Quarterly goals.

* Monthly priorities.

* Weekly outcomes.

* Personal milestones.

* Goal dependencies.

* Goal reviews.

Projects

* Project creation.

* Project objectives.

* Milestones.

* Tasks and subtasks.

* Dependencies.

* Resources.

* Time estimates.

* Progress and completion.

* Project notes.

* Retrospectives.

Time management

* Calendar.

* Day and week views.

* Time blocking.

* Flexible scheduling.

* Focus sessions.

* Recurring events.

* Reminders.

* Appointment management.

* Time estimates versus actual time.

* Rescheduling.

* Energy-aware planning.

Personal systems

* Morning and evening routines.

* Weekly review.

* Monthly review.

* Maintenance routines.

* Recurring responsibilities.

* Habit experiments.

### The critical relationship

A goal should not be a disconnected entry.

For example:

`Become a better communicator`

Connects to:

* Communication capability assessment.

* Learning paths.

* Foundational concepts.

* Practice sessions.

* Real-world experiments.

* Weekly actions.

* Evidence.

* Reassessment.

A project should be able to generate tasks, learning requirements and milestones. Completing those activities should update the relevant project and goal records automatically.

### 8\. Vault — your external brain and personal knowledge system

![Oaklet Notes — Private, AI-Powered Note-Taking App](https://images.openai.com/static-rsc-4/IOOjptqBPi-B8JWTG4oBmevlHYW8ZeKBYN_FKXCtpV635i0LC2Jo5n3j1iDhAO6lZjYpwO6FQ9mZeOvkAguVihLfsvAJSxR2jzS2KXic7-ZWsPfVAUbUBMtNyNTx72wIy9SV7_n8bLZKkyJQLL-Tx6eriptmphNaT0UFyZags2lZx2goXrHRMrDdtHsYpKKR?purpose=fullsize)

![Thought Vault - Journal app design concept by Anshika Khola on Dribbble](https://images.openai.com/static-rsc-4/JTrtxvjuAhrst7DPql4WFxnAutTYq3HdXCV7YnGSvQSxEonaRLJLQflWvV8IeaWV1IrhodPQe2wivLrEJPLTEAooDbZChd4n1YKun82jMmzWjJZFmLOxFGn0qMFPXhGJMovHPFKwlWqeg5R5IOBZc14KlXH6OGLxVT525hajq-ugmIBK7l83Pn3PqYLWn-SI?purpose=fullsize)

![UNMS](https://images.openai.com/static-rsc-4/YxQdvnaP8H53KKiyhQ24Wwd8VC4RqBhrgnpJVtz5lWwNfnoGal38pa504QY9UwhAKHxPOifCwkPyADboHyRJWM1dNSXAuN3NmGQ0ZhqtYpwAlatJkXt7V_pwR32TJoho2MWTNOzGzmItF_EYKtJOpmtPa-CfbgqscOqewAHPirLY7SFzmD9VipjJ3LfLIEON?purpose=fullsize)

![Capacities - A studio for your mind | Capacities](https://images.openai.com/static-rsc-4/5M62Ko-CY_8jF3nPP7R7IUEISPiHYNMTlzhU2weITLe1MyRGG_Cu7EFC7pKfdhZFZaJSu02TewehbKHdXJuVarCGsZp1n-pXcXo2PMyPNFkE4OfESg7pfuFvNi_hbrLmwXGY7gbihufdRbOYrgODsZVEpydUjwN0a6exmp72VBqtiKHdmdARxX-G4sbObf5e?purpose=fullsize)

Vault should hold the information you want to preserve, retrieve and use.

It should not become a dumping ground.

### A. Knowledge library

* Notes.

* Concepts.

* Definitions.

* Questions.

* Explanations.

* Personal insights.

* Mind maps.

* Concept relationships.

* Sources and citations.

* Cross-domain connections.

* Tags and collections.

* Search and filters.

### B. Resource library

* Books.

* Videos.

* Articles.

* Websites.

* Courses.

* PDFs.

* Documents.

* Podcasts.

* Research papers.

* Saved tutorials.

* Personal references.

Each resource should support notes, timestamps, key ideas, learning objectives and links to related practice.

### C. Personal journal

* Daily journal.

* Free writing.

* Guided reflection.

* Mood notes.

* Difficult experiences.

* Gratitude.

* Decisions.

* Lessons learned.

* Personal milestones.

* Private attachments.

* Optional encryption and app lock.

The journal must remain separate from general AI processing unless you explicitly authorize access.

### D. Personal playbooks

This is an important feature that can connect learning to actual behaviour.

Examples:

* How to prepare for a difficult conversation.

* How to calm down when overwhelmed.

* How to conduct a weekly review.

* How to research a business opportunity.

* How to prepare for a presentation.

* How to handle a recurring responsibility.

* How to troubleshoot a problem.

A playbook should contain:

* When to use it.

* Why it works.

* What to prepare.

* Step-by-step instructions.

* Common mistakes.

* A quick version.

* A reflection or review afterward.

Playbooks should be pinnable to Today.

### E. Personal records

* Important life events.

* Milestones.

* Documents inventory.

* Personal projects archive.

* Work portfolio.

* Financial records.

* Relationship notes, if wanted.

* Personal history.

Vault should support structured information and free-form information without forcing everything into a rigid template.

### 9\. You — understand your development

![Ritma - Goal Tracking, Habit Tracker, Weekly Planning](https://images.openai.com/static-rsc-4/ZlYnA2QuQi6DwEdl00VziEZX7UlNAVHjV7LugtovxnoHBqMalJ2Pmh-Pk45ZMOZ8nN-PmnXA9-vNd3601HVdHw8lh3oCr7H67uW5krCTb-RriVh61v9twd4e2IrzQ_SAme4G06UA5L-mQrFdMzziVokKWbrgpOsXxZ91Y6nIHczLWStA6fOVnhtxbZm7WbB-?purpose=fullsize)

![Mobile App UI for Daily Goals & Self-Improvement by Yuliia Zarzhytska on Dribbble](https://images.openai.com/static-rsc-4/xC0tbM-wAMC94dqECudSuDLTNEWfAL9RgTzu5Rc8bH43xj1wqfmsC86EmJaS1jhjjT3tAL3H7evioW9Ot6icmIqrfmytZawDBnVKv7VcbtqYX8FF6EwFiD0RxaapZXLWU8JEkd943qlqYi4HgxBbnElq4xA8TX3Pd40Vaqg7Rq1QCIJxpeHqDn0dEdwkBiJ7?purpose=fullsize)

![Adam Doyle | IADT OnShow](https://images.openai.com/static-rsc-4/1xbPIMk9HUUFddexFRF5fw9JD8Vt7ZGku6wSubbFbFkzYnFQoM1_qvvn5OGcDqgQM9aUzAjUTq7YN8KJfZIVK_f6q0l-xw5JjZc61A9DR59pXLQUapThLxxENtfvdO8bFLvONwexE7DfBdwo7tW7IAaT466QoYM3HVIHK_t20kROxEsKg27JSftUqB15ZFE6?purpose=fullsize)

![Wheel of Life Assessment - Rate 10 Life Areas - loggd.life](https://images.openai.com/static-rsc-4/rYXxemuE2NkXVzKNO2HcZP0v-nhT-ukOvDqZ5kUEMMd7aozbkdFQ855a1vBwmWaFIUZu55RoGgleXkOfIYv-9EppDPhhgOS5eZERyPBYfCn--M4xGls-AYTdfAy9GbnFitOrmI-p_eyHTDAuRMxUgIYA6ILlabSmSegEnkOZH4L5sF63voh14y8eL-EjpCoy?purpose=fullsize)

This is where you see the bigger picture.

### Features

Self-understanding

* Personal profile.

* Values.

* Strengths.

* Interests.

* Preferences.

* Learning preferences.

* Personal patterns.

* Assessments.

Competence

* Skill tree.

* Capability registry.

* Mastery levels.

* Evidence portfolio.

* Skill comparisons over time.

* Development history.

Insights

* Activity trends.

* Learning consistency.

* Skill progress.

* Goal progress.

* Energy patterns.

* Areas receiving attention.

* Areas being neglected.

* Completed milestones.

* Historical comparisons.

Reflection and reviews

* Daily reflection.

* Weekly review.

* Monthly review.

* Quarterly review.

* Annual review.

* Goal reassessment.

* Learning-path reassessment.

* Project retrospectives.

System and personalization

* Modules and domains.

* Visual theme.

* Accessibility preferences.

* Notifications.

* Privacy.

* Backups.

* Data export.

* Data recovery.

* AI permissions.

* App security.

### 10\. How all these features must interact

This is the architectural heart of Cairn.

You should never have to manually update six different places because you completed one meaningful activity.

For example, completing a communication exercise should automatically connect to the appropriate learning path, skill record, goal, activity history and progress display.

Here is the relationship model I would use:

### One connected development graph

Life domain

Communication, psychology, health, business, etc.

Goal

Desired outcome

Capability

What you need to develop

Learning path and prerequisites

Concepts, lessons, resources and foundations

Practice

Exercises and simulations

Real-world application

Actual behaviour and projects

Evidence and reflection

Work, results, observations and feedback

Progress and reassessment

Update competence, goals and next steps

New findings can change the life assessment, priorities, learning path and plan.

### The shared objects every system needs

To support these relationships, I would establish canonical records for:

| Core record    | What it represents                                       |
| -------------- | -------------------------------------------------------- |
| Life domain    | An area of life                                          |
| Outcome        | A change you want to achieve                             |
| Goal           | A defined target                                         |
| Capability     | Something you want to be able to do                      |
| Concept        | An idea or principle you need to understand              |
| Prerequisite   | A concept or capability needed first                     |
| Learning path  | A structured development sequence                        |
| Lesson         | An instructional unit                                    |
| Resource       | A source of information                                  |
| Practice       | A deliberate exercise                                    |
| Application    | Use in a real or simulated situation                     |
| Evidence       | An artifact or observation demonstrating work or ability |
| Assessment     | A structured evaluation                                  |
| Activity event | A record of something you did                            |
| Reflection     | Your interpretation of an experience                     |
| Project        | A coordinated effort to achieve an outcome               |
| Task           | An actionable unit of work                               |
| Review         | A periodic evaluation and adjustment                     |

These records should have stable identities and explicit relationships.

For example, a single exercise could be linked to a lesson, a capability, a goal, a project and an evidence record. That doesn't mean five copies of the exercise should exist.

There should be one authoritative record, with multiple connections.

### 11\. The neurodivergent-friendly interaction system

I would treat this as a first-class product requirement, not an accessibility checklist added at the end.

I won't assume that every neurodivergent person has the same needs. Instead, Cairn should let you configure the experience around the difficulties you actually encounter.

The design objective is to reduce:

* Working-memory demands.

* Decision fatigue.

* Task initiation friction.

* Navigation complexity.

* Overwhelming information density.

* The feeling that work has disappeared.

* The difficulty of restarting after interruptions.

### A. Externalize memory

![FlowSavvy: AI Schedule Planner](https://images.openai.com/static-rsc-4/bHB2upEOpSQBxdE0OH00Mo_nnh88Ee-tlB1_wDu4s5fgt6Gll5O3U4ozSxfRuLHZllNiveyN1qqmWNzRNvPrIArzeSlBUpZTkVbD9LYq7gQBHvulVKF_o0bRUcyvZ4rgjPwxRp05_zDPXGPRQztwJuJXOaORViigUlu5oLolnBj_ZB_HvVFIyarCS4ZhgHJ7?purpose=fullsize)

The app should remember things so you don't have to.

Features:

* Universal capture.

* Persistent inbox.

* Automatic saving.

* Draft recovery.

* Contextual reminders.

* Waiting-for lists.

* Deferred-task tracking.

* Recently viewed items.

* Continue-where-you-left-off.

* Automatic progress recording.

* Visible unfinished work.

* Searchable personal history.

If you stop in the middle of a lesson, Cairn should remember the exact point, your notes, and the next step.

If you get interrupted while planning something, it should preserve the unfinished plan.

### B. Reduce task initiation friction

![FlowStack | 집중 작업용 집중 작업 타이머 및 습관 스태커](https://images.openai.com/static-rsc-4/UaFq2y1qYxq0xIibg3WLPGt13FGbTpjN1HeDKY2rPV7pZQx_8YB6vLhmHhR3ClJbU6ZCV0udHazq6FNwaeZmbwjVDBuCBxopuYKwKDBrYHZgfJ33osaiRHkvRriFlqXpGLrcYmsv7ocop-sYRCMcP1B_FSo5Gs-8pDIBFQeptCKqK9XavpQpZx6FRBSreFJ2?purpose=fullsize)

A task should have:

* A clear action.

* A clear starting point.

* A small first step.

* An estimated duration.

* Required materials.

* A reason it matters.

* A visible completion condition.

For example, instead of:

"Study psychology."

Cairn should help turn it into:

* Open the lesson on conditioning.

* Read the five-minute explanation.

* Look at the example diagram.

* Answer three questions.

* Record one example from everyday life.

You should be able to start with one tap.

### C. Adaptive information density

The same person may want different levels of complexity at different times.

I would implement three interface density settings:

Simple

Few choices. One next action. Minimal detail.

Balanced

Useful context and a manageable number of options.

Detailed

Full context, controls, metrics and detail.

These are presentation settings, not different feature sets. The underlying functionality remains available.

### D. Flexible focus and sensory controls

Include:

* Reduced motion.

* Animation intensity.

* Sound effects on/off.

* Haptic feedback on/off.

* Adjustable contrast.

* Font size and text spacing.

* Line-height controls.

* Dyslexia-friendly font option.

* Light, dark and low-stimulation themes.

* Color-blind-friendly status indicators.

* Hide distracting UI elements.

* Focus mode.

* Optional full-screen learning.

* Configurable notifications.

* Quiet hours.

* Adjustable reminder frequency.

Never communicate progress using color alone. Use icons, words and shapes as well.

### E. Make interruption recovery automatic

This is a feature I would consider essential.

When you return to Cairn, it should show:

* What you were doing.

* Where you stopped.

* What has changed since.

* What remains unfinished.

* The easiest way to resume.

It should not present a giant backlog of every missed activity.

A recovery screen could say:

"Welcome back. Your previous work is safe. You have three unfinished items. Choose one, or start with a small task."

No guilt. No lost progress.

### F. Give you a visible record of effort

The app should provide a daily and weekly visual history of your activity.

Even if you didn't complete a major goal, you should be able to see:

* What you learned.

* What you practised.

* What you created.

* What you organized.

* What you discovered.

* What you handled.

* What you attempted.

* What you completed.

This isn't about artificially celebrating everything. It's about not losing the evidence of your effort.

### 12\. Visual design: make Cairn something you enjoy using

I would not make Cairn look like a conventional corporate productivity dashboard.

It should have a distinct visual identity: calm, tactile, editorial, exploratory and subtly game-like.

![Zenlife - Mobile Apps by SLAB Design Studio on Dribbble](https://images.openai.com/static-rsc-4/S3POU18WvT_fBaxOGYMfssl0yVUS1ReOnKxgCj_zzpeWShjTS4y7yZXzw8zz0LnoYOw6u6Zskn2OZ6zjOJiKMgwh9qUOy1XEBiLISkfcVf0wwZrvtetA6a7uNrSwi_aI1YROr4QQP5Ky90ad3TJ15aJN98hAnLPvxQBNUSWJOzNKtdo4KbmQsNptbWkwRH-F?purpose=fullsize)

![Pathforge](https://images.openai.com/static-rsc-4/kxX1zQH71wmiGVx_HknyUhi2a1B3Yn4gshX7xQiRWEpzi68zMMOxH40Q_YoMwP5DoPR14VuL2I1zkvk6kqLfQ3QRYk-wA4cNyrijl6_us7sPiLWrtsAiye0kH8YI9shipTTVVBTK4KOFI6geYlagB82M6_LEp-9aKGhHNtHvQMo_bCfrOxAI8XiPQcaqKaV-?purpose=fullsize)

![Habit Tracking App designs, themes, templates and downloadable graphic elements on Dribbble](https://images.openai.com/static-rsc-4/8qnWR0dYh_rSwxJRJYNUWQuxkkKOFjGYwDS2JhYlEHz3c21RF_aRv5QIK4U5xR94LIr8163h0CfmHeAXVk5Y7OKZKYdjBM4r7aIYuZXG7Sj6nf4H06UDT-mpQJv7nIGc3hlfFQz5hNJ0mTF5yvbuvoSmen6gNI4lVlNQGY7d7yCvAeJ9mAB3b8TZ0-Au8MK3?purpose=fullsize)

![Monolith - Your Local-First Knowledge Operating System](https://images.openai.com/static-rsc-4/rvZzk0qFNKubwd8pvsS7TjNOebJVluLPO3M5ns1TtP5GMxhRGXc3o6mCKH8Ia7Hqz7x7K5EZW0dtcldKix04EfFZdX5S5zCwE0etKFAKFxTzXZJRLJPtKTzwisE3tlpGoRESNjmNW-4WXRDakNyYm2X_C_GrMdIwn8Bjef5dAror9eqXmwBIWePEbjb2PJt4?purpose=fullsize)

### A. Visual language

I would use:

* Warm neutral foundations.

* Distinct but restrained domain colors.

* Clear typographic hierarchy.

* Large, readable section titles.

* Rounded cards with consistent geometry.

* Carefully designed illustrations.

* Soft gradients for selected highlights.

* Clear visual progress indicators.

* Strong spacing.

* Consistent icons.

* Subtle depth and layering.

A possible domain palette:

| Domain                 | Suggested identity |
| ---------------------- | ------------------ |
| Psychology             | Lavender           |
| Physical wellbeing     | Sage               |
| Communication          | Teal               |
| Learning               | Indigo             |
| Career and business    | Amber              |
| Money                  | Forest green       |
| Creativity             | Rose               |
| Life management        | Slate              |
| Identity and direction | Deep blue          |
| Safety                 | Charcoal           |

These colors should identify context, not communicate success or failure.

### B. Use different visualizations for different kinds of information

Don't use a bar chart for everything.

| Information             | Best visual form                         |
| ----------------------- | ---------------------------------------- |
| Whole-life overview     | Life wheel                               |
| Skill development       | Skill tree                               |
| Knowledge relationships | Concept map                              |
| Daily activity          | Timeline                                 |
| Weekly activity         | Calendar heatmap                         |
| Goals                   | Roadmap                                  |
| Project work            | Kanban board                             |
| Time                    | Calendar and time-block view             |
| Learning progress       | Curriculum map                           |
| Competence              | Mastery profile                          |
| Personal history        | Milestone timeline                       |
| Money                   | Cash-flow charts and category breakdowns |
| Routines                | Compact visual checklist                 |
| Resource collection     | Visual library cards                     |

Each visualization should answer a specific question.

For example, a skill tree should show prerequisites and development. It shouldn't simply be a decorative map.

### C. Make the interface tactile and responsive

Useful interaction details:

* Animated completion states.

* Progress rings that update when work is recorded.

* Cards that expand to reveal details.

* Smooth transitions between related views.

* Interactive concept maps.

* Drag-and-drop planning, with an accessible alternative.

* Clear feedback after saving.

* Undo for destructive actions.

* Haptic confirmation, if enabled.

* Small milestone animations.

* Persistent contextual navigation.

Avoid unnecessary animation during focus or learning.

### D. Make personalization meaningful

You should be able to configure:

* Home dashboard layout.

* Visible domains.

* Favorite learning paths.

* Pinned projects.

* Preferred visualizations.

* Theme and accent colors.

* Information density.

* Focus duration defaults.

* Daily planning style.

* Notification behavior.

Customization should not be required during onboarding. It should be available gradually.

### 13\. AI features — useful assistance, not an AI-shaped distraction

Cairn can use AI to reduce friction and improve learning, but the core app should work without an AI subscription, API key or network connection.

I would build these capabilities as optional services with clear permissions.

| AI capability                | What it should do                                   |
| ---------------------------- | --------------------------------------------------- |
| Personal learning tutor      | Explain a concept at the right level                |
| Foundation checker           | Identify missing prerequisites                      |
| Socratic tutor               | Ask questions instead of giving answers             |
| Practice generator           | Generate exercises and scenarios                    |
| Feedback assistant           | Give structured feedback on submitted work          |
| Resource assistant           | Help organize and understand resources              |
| Reflection assistant         | Help identify themes in user-authorized reflections |
| Planning assistant           | Break goals into actionable steps                   |
| Review assistant             | Summarize progress and unfinished work              |
| Research assistant           | Help investigate topics with sources                |
| Pattern assistant            | Identify possible patterns in recorded data         |
| Capture assistant            | Classify notes, tasks and ideas                     |
| Personal knowledge assistant | Find connections between concepts and records       |

Important controls:

* Ask permission before using private records.

* Keep journal access separate.

* Show the sources behind factual answers.

* Mark uncertain interpretations.

* Never fabricate completion or progress.

* Allow corrections to AI-generated classifications.

* Don't let an AI silently change goals or assessments.

* Keep all essential functions usable offline.

I would also avoid an autonomous agent that changes your entire life plan without approval. AI should propose and explain. You should decide.

### 14\. The universal workflows Cairn must support

The best way to verify that all these features fit together is to define actual workflows.

These are the journeys I would require the product to support end-to-end.

| Workflow                      | Starting point              | Expected result                                          |
| ----------------------------- | --------------------------- | -------------------------------------------------------- |
| Start learning something new  | Search or capture a subject | A foundational learning path                             |
| Develop a skill               | Capability registry         | Practice and evidence of competence                      |
| Understand a personal problem | Reflection or assessment    | A structured understanding and next step                 |
| Manage a goal                 | Plan                        | Connected tasks, learning and milestones                 |
| Handle an overwhelming day    | Today                       | A reduced, realistic action plan                         |
| Record an idea                | Global Capture              | Saved and classified information                         |
| Learn from a resource         | Vault                       | Concepts, notes, exercises and application               |
| Track a real-world attempt    | Practice or journal         | An evidence record connected to a skill                  |
| Review progress               | You                         | A factual picture of changes over time                   |
| Resume after interruption     | Today                       | Exact previous context and a manageable next action      |
| Build a business              | Venture/project             | Learning, tasks, leads, milestones and financial records |
| Maintain wellbeing            | Today and Life domain       | Check-ins, routines, trends and support options          |

These workflows should share common components rather than each reinventing its own task system, progress system, resource library and reminders.

### 15\. The data and technical foundation needed underneath

The features above will become another mess if they are implemented as independent modules.

I would establish these technical rules before expanding the application.

| Foundation           | Required behavior                                                   |
| -------------------- | ------------------------------------------------------------------- |
| Canonical records    | One authoritative record for each goal, task, skill, resource, etc. |
| Relationship engine  | Records connect without copying the underlying data                 |
| Activity ledger      | Meaningful actions generate durable events                          |
| Evidence system      | Progress can be linked to actual work and observations              |
| Learning engine      | Shared across all subjects                                          |
| Assessment engine    | Supports baseline and repeated assessments                          |
| Search engine        | Searches all authorized records                                     |
| Notification engine  | One system for reminders and scheduled events                       |
| Planning engine      | Tasks, goals, projects and calendar share data                      |
| Privacy system       | Explicit boundaries around sensitive information                    |
| Backup and recovery  | Complete, tested restoration of personal data                       |
| Offline support      | Essential workflows remain usable without internet                  |
| Migration system     | Existing records survive architecture changes                       |
| Accessibility system | Consistent semantics, font scaling and interaction targets          |

There should also be a universal event model.

For example:

* `LessonCompleted`

* `PracticeCompleted`

* `ConceptUnderstood`

* `SkillAssessed`

* `GoalMilestoneReached`

* `TaskCompleted`

* `ReflectionCreated`

* `ProjectUpdated`

* `ResourceSaved`

Events update the relevant projections and summaries, but should not create duplicate copies of the underlying records.

One important architectural distinction: activity history, current state and evidence are different things.

A record saying you completed a lesson is an activity. A record saying you can explain the concept is an assessment. A recording of you explaining it is evidence. Cairn should preserve those distinctions.

### 16\. What should be on the actual screens?

This is how I would translate the feature system into the Android interface.

### Today screen concept

Good morning

Balanced day

### Your day, in focus.

A manageable plan, not a perfect day.

### 3

Done

### 2

Remaining

### 25m

Learning

Your next step

10 min

Continue: Foundations of human behaviour

Lesson 3 · Motivation and reinforcement

45% through this learning path

Continue learning · Concept onlyIllustrative layout, not a working navigation button.

Today's priorities

Complete one English exercise

Review today's project task

Take a short walk

Your progress today

Learning

25 min

Practice

2 activities

Completed work

3 records

Conceptual screen layout. It deliberately emphasizes a next action, visible effort and a limited number of decisions.

The same visual discipline should apply to every screen.

* Learn should feel like an interactive learning environment.

* Plan should feel like a visual control center.

* Vault should feel like a well-organized personal library.

* You should feel like a personal development observatory.

* Today should feel like a calm place to start.

### 17\. The order I would actually build this in

This is where I want to prevent the mistakes of the previous two months from happening again.

You can define the complete product now. You should not attempt to implement the entire product at once.

### Cairn development sequence

* Foundation and control

    First priority

    * Product specification and domain model.

    * Canonical data ownership.

    * Navigation and design system.

    * Global capture.

    * Search.

    * Activity and evidence records.

    * Reliable persistence and backup.

    * Accessibility and personalization.

* Whole-life management

    * Life domains.

    * Baseline assessments.

    * Goals and outcomes.

    * Projects and tasks.

    * Calendar and routines.

    * Daily planning.

    * Journal and reflection.

    * Weekly reviews.

* Universal learning and progress

    * Subject and skill registry.

    * Prerequisite graph.

    * Curriculum and lesson engine.

    * Resource library.

    * Practice engine.

    * Recall system.

    * Assessments.

    * Mastery and evidence tracking.

    * Visual skill trees.

* Deep domain development

    * Psychology and self-understanding.

    * Communication and relationships.

    * English.

    * Physical wellbeing.

    * Appearance and presentation.

    * Intellectual development.

    * Career and business.

    * Money.

    * Remaining life domains.

* Advanced intelligence and refinement

    * AI learning tutor.

    * Personalized recommendations.

    * Pattern analysis.

    * Adaptive planning.

    * Advanced visualizations.

    * Additional automation.

    * Further customization.

There is one important qualification: domain coverage should be represented from the beginning, even while deeper curriculum content is developed in stages. You should be able to record something about any life area without waiting for that area's full learning system to be implemented.

### 18\. How we will know each feature is actually finished

I would introduce a feature acceptance standard.

Every feature must have:

* A clearly defined user problem.

* A defined owner and place in the architecture.

* A visual design.

* A working user interaction.

* Persistent data.

* Relationships with relevant existing records.

* An appropriate progress mechanism.

* Search and retrieval behavior, where applicable.

* Accessibility behavior.

* Tests for its real workflow.

* Backup and recovery behavior, where applicable.

* A verified status.

And I would maintain a feature register with these statuses:

| Status        | Meaning                            |
| ------------- | ---------------------------------- |
| Not specified | Requirement still needs definition |
| Designed      | Behavior and interface specified   |
| Planned       | Approved for implementation        |
| Implemented   | Code exists                        |
| Integrated    | Connected to the rest of Cairn     |
| Tested        | Required tests pass                |
| Verified      | Real workflow has been checked     |
| Deferred      | Intentionally postponed            |
| Rejected      | Explicitly removed from scope      |

This prevents a screen being marked complete simply because an agent wrote its Kotlin code.

You should also have a visual coverage matrix showing which domains, workflows and screen states have actually been tested.

### 19\. The priorities I would protect above everything else

There is a lot here. I don't want the length of this specification to create another unmanageable development project.

These are the seven capabilities I would refuse to compromise on:

Essential

The seven pillars of Cairn

1\. Self-understanding

Understand your current situation, your patterns, needs, strengths and areas for development.

2\. Fundamentals-first learning

Learn subjects from foundations through advanced understanding, with prerequisites and multiple learning methods.

3\. Real capability development

Turn knowledge into practice, application and demonstrated skill.

4\. Whole-life management

Organize goals, responsibilities, time, health, money, projects and relationships.

5\. Visible progress and evidence

Preserve the history of what you did and make actual improvement visible.

6\. Cognitive accessibility

Reduce memory demands, task initiation friction, overload and the cost of restarting.

7\. An engaging personal environment

Beautiful visualizations, customization, satisfying interactions and meaningful rewards.

### 20\. What I want to establish before turning this into implementation work

There are still important product decisions that should not be made silently.

I want to separate requirements that are clearly implied by your request from choices that genuinely need your approval.

Here are three that affect the architecture substantially.

### Three product decisions

1\. How should learning progression work?

Deep and structured by default — prerequisites, fundamentals and mastery checks before advanced work.

Flexible — let me explore freely, but show prerequisites and gaps when they matter.

Hybrid — guided foundations by default, with freedom to explore and skip demonstrated knowledge.

2\. What kind of visual experience do you want?

Calm, elegant and editorial — visually rich but restrained.

Highly visual and game-like — skill trees, worlds, achievements and progression.

Hybrid — beautiful, calm everyday screens with immersive visual learning and game-like progression.

3\. How should learning content be supplied?

Primarily built-in, carefully structured curricula.

Primarily my own books, videos, courses and resources.

Both — built-in foundational curricula plus personal resources, external research and custom learning paths.

Save these decisions

My initial recommendation is the hybrid approach for all three.

The next deliverable should be a complete, repository-aware Cairn Product Blueprint, not another coding prompt. It should include:

* The complete feature catalogue and domain breakdown.

* Every feature's purpose, behavior, screens and interactions.

* The universal learning and mastery model.

* The progress and evidence data model.

* The neurodivergent-friendly interaction specification.

* Visual design direction and screen-by-screen layouts.

* The relationships between every major subsystem.

* A mapping of every existing Cairn feature to the target system.

* What to preserve, consolidate, replace, remove or build.

* A staged implementation plan with explicit acceptance criteria.

That blueprint should become the authoritative product specification. We should reconcile it with the existing repository before making another large change. This is how we prevent the next development phase from becoming another uncontrolled expansion.
