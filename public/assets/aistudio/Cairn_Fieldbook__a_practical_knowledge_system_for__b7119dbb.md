# Cairn Fieldbook: a practical knowledge system for real life

## Product idea

Cairn needs a home for the useful things a person learns and wants to remember, organize, practise, and use again. That includes one important detail, a recipe, a sequence of steps, a guide for a difficult conversation, a decision tree, a troubleshooting procedure, and a skill that develops over months.

This is not a notebook with labels. It is a **Fieldbook**: a personal, searchable library of usable knowledge. Each entry has a shape that suits what it helps the user do. Entries can stand alone, link to one another, appear in the Dayline when scheduled, and open in the right Cairn feature when needed.

The original “Next best step” card is not part of this direction. The Dayline can show when a guide or practice is planned, but it is not the Fieldbook’s central interface.

## Experience goals

- Make it easy to capture useful knowledge before it is lost.
- Help the user choose a structure without needing to know information-architecture terms.
- Make each guide usable in the moment, including when the user is busy, unsure, or offline.
- Let knowledge grow from a quick memory into a detailed, reusable guide without forcing the user to fill every field.
- Make the library enjoyable to browse and emotionally rewarding to build, without relying on guilt, streaks, or points.
- Connect learning to practice, reminders, reflection, and real situations across Cairn.

## Name and visual direction

Use **Fieldbook** as the working feature name. It should feel like a thoughtfully made personal reference shelf: warm, tactile, and varied, with clear signs that the entries are things the user can do, not just things they have written down.

Keep Cairn’s Ink & Ember visual language. Use warm paper or charcoal backgrounds, ink-dark text, ash dividers, and restrained ember accents. Give each entry type a distinct line-art stamp or visual texture. A recipe can use ingredient marks and a small plate outline; a conversation guide can use paired speech marks; a step guide can use connected numbered stones. Keep the palette mostly monochrome so the library feels coherent rather than like a wall of unrelated colorful cards.

Use layered card sizes and editorial typography to create rhythm. Do not make every item a same-size rounded rectangle. A pinned guide can have a broad cover-like card. Short references can appear as compact slips. A collection can use a small collage of its own entries. Use subtle paper grain or pressed-line detail only where it stays legible on the Galaxy M31s and does not reduce contrast.

The emotional reward comes from seeing the Fieldbook become more useful and more personal. Show specific evidence such as “Used in 3 cooking sessions” or “You practised this conversation twice.” Avoid points as the primary feedback, streak-loss warnings, or red overdue badges.

## Fieldbook home screen

The Fieldbook home is a place to orient and retrieve, not a dashboard to clear. On a phone, use this order:

1. **Fieldbook header:** title, a one-line invitation such as “Keep what helps. Find it when it matters.”, and a small count of guides or collections only if it feels informative.
2. **Universal search:** search titles and guide contents. Support plain terms such as “rice,” “apologize,” “first aid,” or “what to ask before agreeing.” Keep it visible without consuming a full screen of empty search chrome.
3. **Capture button:** “Make a guide” opens a short chooser. A second small control supports quick capture of one memory without asking the user to build a full guide.
4. **Pick up again:** a small horizontal set of recently opened, pinned, or in-progress guides. Show practical titles and their next relevant use, not generic dates alone.
5. **Browse by purpose:** an attractive, customizable set of entry points such as **Make / Do**, **Remember**, **Decide**, **Practise**, and **Fix**. These describe what the user is trying to do, not a rigid subject taxonomy.
6. **Collections:** user-made groups such as “Weeknight cooking,” “Hard conversations,” “Moving house,” or “New job.” Show these as distinct curated shelves, with a short description and a few visible guide covers.
7. **Recently used:** a compact activity trail that shows where the Fieldbook has helped. Keep it secondary and hideable.

Allow the user to choose a list, compact grid, or visual shelf layout. Remember the selection. Do not force a single “perfect” filing system; each guide can have a primary purpose, multiple user tags, and links to collections.

### Home-screen sketch

```text
┌────────────────────────────────────┐
│ FIELDbook                      ⋯   │
│ Keep what helps. Find it when it   │
│ matters.                           │
│ ┌────────────────────────────────┐ │
│ │ Search your guides…            │ │
│ └────────────────────────────────┘ │
│ [ + Make a guide ]  [ Quick memory ]│
│                                    │
│ PICK UP AGAIN                      │
│ ┌───────────────┐ ┌──────────────┐ │
│ │ The first     │ │ Shakshuka    │ │
│ │ hard minute   │ │ Weeknight    │ │
│ │ Conversation  │ │ recipe       │ │
│ └───────────────┘ └──────────────┘ │
│                                    │
│ WHAT DO YOU NEED?                  │
│ [ Make / Do ] [ Remember ]         │
│ [ Decide ]     [ Practise ] [ Fix ]│
│                                    │
│ YOUR COLLECTIONS                   │
│ Weeknight cooking       8 guides → │
│ People & conversations  5 guides →│
│                                    │
│ RECENTLY USED                      │
│ “Ask one clear question first”     │
│ Used in Reflect · 2 days ago       │
└────────────────────────────────────┘
```

## Guided creation: start with what the user is trying to do

Tapping **Make a guide** opens a visual, plain-language choice. Do not begin with a blank text field or ask the user to select a data type.

- **I want to remember something** — a fact, term, lesson, preference, or cue.
- **I want to do something in order** — a procedure, routine, recipe, or checklist.
- **I need help in a situation** — a conversation, boundary, meeting, appointment, or other context-specific guide.
- **I need to choose what to do** — options, conditions, trade-offs, and “if this, then that” branches.
- **I want to get better at something** — a skill path with practice steps and signs of progress.
- **I need to figure out why something is not working** — symptoms, checks, likely causes, and safe next actions.
- **I’m not sure** — ask two or three short questions and suggest a starting structure. The user can change it later.
- **Other** — start a flexible guide with a title and let the user choose sections.

Give each option a small visual sample of the finished guide, so the user can recognize the format before choosing. Ask one question at a time. Offer **Other** and **Not sure** anywhere the form uses choices. Never hide free editing behind the guided flow.

At creation, ask for the title and one practical question: **“When will you want to use this?”** Offer situations, people, places, or projects as optional context. Let the user skip. Then show only the sections appropriate to the selected guide. An item can begin as a title plus one useful line and expand later.

## Guide types and their natural structures

Each guide has a small set of required basics and optional sections. Do not force every guide into one “note” template.

| Guide shape | Useful sections | Example |
|---|---|---|
| **Remember card** | What to remember, why it matters, cue for recall, source or personal example | “The pan is hot after the burner is off.” |
| **Step guide** | Goal, things needed, prepare, ordered steps, timing, checkpoints, finish, variations | “Clean the coffee grinder.” |
| **Recipe** | Servings, ingredients, equipment, prep first, ordered cooking steps, heat and timing, sensory cues, substitutions, storage | “Shakshuka for two.” |
| **Situation guide** | Situation, intention, notice, before / during / after, words to try, questions, avoid, boundary or exit, unsure branch | “Ask for clearer expectations at work.” |
| **Decision guide** | Decision, options, conditions, consequences, signs to pause, “if unsure” branch, chosen outcome | “Should I accept this commitment?” |
| **Skill path** | Why it matters, current comfort, small milestones, practice reps, feedback, examples, evidence of progress | “Speak up clearly in a group.” |
| **Troubleshooting guide** | Problem, first safe checks, symptoms, likely causes, steps, stop conditions, when to ask for help | “Why will the laptop not charge?” |
| **Checklist or routine** | When to use, grouped actions, optional order, completion state, repeat schedule | “Pack for a day hike.” |
| **Reference guide** | Core information, definitions, examples, exceptions, source, last checked | “What the labels on these medicines mean.” |
| **Project guide** | Outcome, phases, linked guides, dependencies, checkpoints, review date | “Prepare for a move.” |

The shapes can be nested and composed. A project can contain a checklist and several step guides. A recipe can link to a knife-skills guide. A conversation guide can point to a remembered principle and a practice prompt. Reuse a guide by reference rather than copying it into multiple places.

## A usable guide view

A guide opens in a focused, readable view with its distinctive type mark, title, short purpose, and a compact **Use this** action. The content follows the guide’s shape. Keep the top of the screen practical: the user should see where they are, what the guide is for, and how to begin.

For long guides, provide a small contents rail or collapsible section index. For a step-by-step guide, offer a **Do it step by step** mode that presents one step at a time, preserves the full guide, and makes previous/next navigation obvious. Include a progress marker such as “Step 2 of 6,” but do not lock later steps unless sequence matters.

For recipes, give ingredients and preparation a separate scan-friendly section from the cooking sequence. Keep timing, heat, and sensory cues beside the step where they matter. For situation guides, separate private preparation from words the user might say aloud. For a decision guide, make branch conditions visible and allow “I’m not sure” to continue safely without inventing an answer.

Persistent actions include **Edit**, **Use now**, **Schedule practice**, **Add to collection**, and an overflow menu for duplicate, archive, export, or delete. Editing should preserve an explicit version history or undo path where supported. Deleting a guide must explain whether reminders or links will be removed before confirmation.

## Find, sort, and connect knowledge

Search should inspect titles, steps, ingredients, prompts, tags, and linked situations. Support filters for guide shape, collection, context, favourites, recently used, due for review, and status. Allow user-defined tags and sorting by edited, used, created, or title. Provide “No folder yet” and “Unsorted” as real, usable states rather than treating them as errors.

Every guide can be reached from the Fieldbook and from relevant places across Cairn. Add actions such as **Use a guide** to Today, a time block, a Playbook session, Reflect, and relevant practice or reminder flows. These are links to the same source guide, not copied text. If the guide changes, linked entry points open the updated version.

- **Today / Dayline:** show a guide when the user schedules a real practice or wants a dated reminder. The timeline displays the action and link, not a duplicate of the full guide.
- **Time Blocking:** schedule a duration for doing or practising the guide. Starting the block opens the guide in its usable mode.
- **Learning & Memory:** retain Things I Learned for short prompt-and-answer recall, and Feynman Recall for explain, apply, compare, and transfer prompts. A Fieldbook guide can link to either review source when appropriate; it does not replace their distinct review flows.
- **Becoming / Growth:** link a skill path to the user's selected identity direction or growth area. Show concrete practice evidence rather than a score claiming identity change.
- **Reflect / Journal Hub:** after use, offer an optional reflection: “What worked?”, “What would you change next time?”, or “What did you notice?” Link the reflection back to the guide.
- **Reminders:** let the user schedule review by chosen weekdays and times or by a selected gap. Reminders open the correct review or guide mode.

## Reminders and different kinds of review

Do not give every entry the same flashcard schedule. During creation or later editing, offer an optional **Keep this fresh** setting. The user chooses whether to receive a reminder and selects weekdays and times, a repeat interval, or a one-off date. Include **No reminders** and quiet-hour controls.

Match the interaction to the knowledge:

- A Remember card can use prompt, reveal, and Again / Hard / Good / Easy grading.
- Feynman Recall can use its existing question modes, confidence or difficulty input, and review-gap choices.
- A recipe or procedure can ask the user to recall the first steps, then reveal the guide, or simply reopen it before use.
- A situation guide can invite a short rehearsal before an expected event, not repeatedly quiz the user on sensitive details.
- A skill path can remind the user to practise a small rep or reflect after using it.
- A safety-critical reference should make its source and last-checked date prominent. Do not gamify it or imply that a memory score makes it safe.

Let reminders be snoozed, rescheduled, or turned off without penalty. Keep reminder delivery and existing alarm behavior within current app boundaries; this specification does not authorize changes to protected alarm architecture.

## Reward and personal progress

The Fieldbook should make building useful knowledge feel satisfying. Use several quiet forms of feedback:

- When a guide becomes usable, show a subtle **Ready to use** mark, not a completion score.
- After a real practice, let the user record “Tried it,” “Changed it,” or “Worked for me.” Keep the user's own wording.
- Show a private **Used in real life** trail on each guide. The trail can link to practice blocks or reflections the user chose to associate.
- For skill paths, show completed practice milestones as warm marks on a path. Let the user describe their own evidence of change.
- Offer a small weekly or monthly **What you’ve been learning** view that connects guides used and skills practised. Make it optional and grounded in actual app data.

Keep the rewards calm and specific. Do not imply that missing a reminder is failure, that a guide is “mastered” because it was reviewed, or that a person has permanently changed because they checked off a step. The product recognizes effort and makes it easier to return.

## Accessibility and phone use

Design for one-handed portrait use on the Samsung Galaxy M31s. Keep the primary capture and search controls easy to reach. Support Android font scaling, minimum 48 dp touch targets, TalkBack labels, clear heading structure, and high contrast in light and dark themes. Do not rely on color, fine drag gestures, long-press, or animation to convey type, order, urgency, or completion.

Make step controls forgiving: users can move backward, pause, and resume. Preserve entered content if the user leaves the editor. Keep reading and editing comfortable offline. Respect reduced-motion settings. Visual flourishes must never slow search, make the content harder to scan, or cover important text.

## Product boundaries

This document defines an experience and behavior direction. It does not authorize Native code edits, a schema or migration, manifest changes, backup/security/PIN changes, alarm or Direct Boot changes, identity/signing changes, or deletion of existing code or resources. Keep Native Android as the product source of truth, preserve local-first use and backup/restore expectations, and preserve the existing 1,450 quality checks.

## Acceptance checks

- A user can create a quick memory, recipe, multi-step procedure, situation guide, decision tree, troubleshooting guide, and skill path without forcing them all into one template.
- The creation flow uses plain language, offers **Other** and **Not sure**, and allows later editing.
- Guides can be nested, linked, searched by their contents, sorted, grouped, and reused without creating duplicate copies.
- A guide is readable and usable in the real situation it was made for, including an optional one-step-at-a-time mode.
- Users can set or disable reminders using weekdays/times, intervals, or a one-off date, with review behavior suited to the guide type.
- Today, Time Blocking, Learning & Memory, Growth, Reflect, Journal Hub, and reminders link back to the same source guide where relevant.
- Progress feedback reflects actual practice and use, avoids guilt, and does not claim that recall scores prove mastery.
- The feature remains useful offline and accessible with large text, TalkBack, reduced motion, and one-handed touch targets.
