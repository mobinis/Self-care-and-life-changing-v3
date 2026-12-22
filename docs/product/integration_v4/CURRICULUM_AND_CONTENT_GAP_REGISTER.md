# Cairn — Curriculum and Content Gap Register (`17` Domains)

**Status:** `OBSERVED` (current disk counts verified `2026-12-22`) + `PROPOSED` (missing content delivered as portable `.clx` packs, **not** hardcoded Kotlin monoliths)  
**Critical Boundary:** Do **NOT** conflate:
1. **Communication & Interpersonal Mastery** (`dom_comm` in Phase 5 `PersonalDevelopmentCurriculumCatalog.kt`), and
2. **Everyday English Speaking & Confident Conversation** (Phase 4 `EnglishFlagshipCurriculumCatalog.kt` + `EnglishTtsController`).

---

## 1. Existing Verified On-Disk Curriculum Assets (`OBSERVED`)

| Asset Catalog | Source Path | Live Counts | Gaps / Quality Notes |
|---|---|---|---|
| **Phase 5 Personal Development Ecosystem** (`Ultimate Upgrade`) | `native/app/src/main/java/com/selfcarehero/nativeapp/domain/PersonalDevelopmentCurriculumCatalog.kt` (`3,640` LOC) + `PersonalDevelopmentScenariosCatalog.kt` (`886` LOC) + `PersonalDevelopmentAssessmentEngine.kt` (`397` LOC) | `6` `LearningDomainSpec` (`dom_psych`, `dom_social`, `dom_comm`, `dom_habits`, `dom_critical`, `dom_emotion`), `6` pathways, `18` stages, `18` modules, `48` lessons (`42` core + `6` optional), `96` exercises, `24` competencies, `12` scenarios (`24` turns, `60` options), `8` acyclic `LearningCrossDomainLink`s | Still hardcoded Kotlin (not yet `.clx` package); needs external academic reference verification status review (`sourceValidationStatus` field already exists in `Models.kt`). |
| **Phase 4 English Practice Studio** | `native/app/src/main/java/com/selfcarehero/nativeapp/domain/EnglishFlagshipCurriculumCatalog.kt` (`2,902` LOC) | `7` `EnglishLevelSpec`, `7` `EnglishSkillDimension`, `13` `EnglishModuleSpec`, `26` `EnglishLessonSpec`, `39` `EnglishExerciseSpec` (`55` options), `13` `EnglishConversationScenarioSpec`, `34` `EnglishDialogueExample`, `27` `EnglishMistakeContrast`, `17` `EnglishPlaybookGuideSpec` (`20` script items), `26` `EnglishSpeakingCue` | Kept separate from `dom_comm`! TTS playback present (`EnglishTtsController`); mic recording/DSP/STT still `MISSING` (`P3-VOICE-01`). Contains incidental words (`"taka"`, `"budget"`, `"invoice"`) inside dialogues — not finance training. |
| **Fieldbook Practical Guides** | `domain/FieldbookEngine.kt` (`1,738` LOC) + `FieldbookModels.kt` (`335` LOC) | Practical guides (`MAKE_DO`, `DECIDE`, `FIX`, `PRACTISE`), rehearsal, stamps | Merges into `Vault -> Playbooks` (`OD-10`); keep cross-links to `.clx`. |
| **Web Unique Playbook Content** | `src/data/lifeSkillsPlaybook.ts` (`514` LOC) | Structured Web-only life-skills playbook entries | Audit & port unique entries into Native `Playbooks`/`.clx` before archiving Web (`OD-05`). |
| **Library Video Seed List** | `domain/PinSecurityAndBackupEngine.kt` | `7` seeded entries | **`BROKEN` (`P3-CONTENT-01`):** points to Google sample cartoon MP4s (`BigBuckBunny`, `ForBiggerBlazes`, `ElephantsDream`, `TearsOfSteel`) under self-care titles. |

---

## 2. Full `17`-Domain Curriculum Gap Register

| # | Domain | Current Lessons / Scenarios / Competencies | Missing Content & Recommended Delivery Format | Safety / Accuracy Rule |
|---|---|---|---|---|
| 1 | **Self-Understanding & Identity** | `dom_psych` (`8` lessons, `4` competencies, `2` scenarios) + `identityCompass` | Values clarification, strengths/weaknesses evidence logs, personal blind-spot `.clx` pack | Non-clinical self-reflection; zero personality-disorder diagnosis |
| 2 | **Psychology & Cognitive Science** | `dom_psych` (`8` lessons, `4` competencies) | Deeper memory, attention, perception, cognitive bias labs & primary-source citations (`.clx`) | Cite only verified mechanisms; flag uncertain findings |
| 3 | **Social Dynamics & Manipulation Defense** | `dom_social` (`8` lessons, `4` competencies, `2` scenarios) | Expanded ethical influence, gaslighting/guilt/false-urgency defense drills, workplace power dynamics (`.clx`) | **Strict anti-coercion rule:** recognition & boundary defense only, never manipulative tactics |
| 4 | **Emotional Wellbeing & Regulation** | `dom_emotion` (`8` lessons, `4` competencies, `2` scenarios) + `URGE` / `BreathProtocolEngine` | Burnout recovery, grief/stress pacing, boundary fatigue, sleep-emotion link (`.clx`) | Mandatory non-clinical boundary; never replace therapy/medical care |
| 5 | **Habits, Behaviour Change & Self-Management** | `dom_habits` (`8` lessons, `4` competencies, `2` scenarios) + `LifeSystemEngine` | Relapse recovery, environment design, energy-based planning, procrastination root-cause labs (`.clx`) | Zero streak-shame mechanics (`OD-08`) |
| 6 | **Communication & English (Two Separate Tracks)** | **6A General Comm (`dom_comm`):** `8` lessons, `4` competencies, `2` scenarios · **6B English Studio:** `26` lessons, `13` scenarios, `17` playbooks, `26` cues | **6A:** Conflict resolution, negotiation, active listening, writing clarity (`.clx`). **6B:** Accent-respectful intelligibility, pronunciation drills, unscripted PREP speaking (`.clx` + optional `OD-11` voice) | Never claim voice acoustic metrics detect "confidence" or "intelligence" |
| 7 | **Relationships & People** | `PARTIAL` (touched inside `dom_social`/`dom_comm`; `0` standalone domain) | Family dynamics, friendship maintenance, trust repair, healthy boundaries, caregiving (`.clx`) | Keep private interpersonal notes isolated (`PRIVATE_VAULT`) |
| 8 | **Body, Health & Wellbeing** | `0` `.clx` lessons (tracker blueprints only in `LifeAtlas` `BODY_VITALS` / `FOOD_NUTRITION` & `BODY` hub) | Sleep hygiene, sustainable strength basics, nutrition literacy, ergonomics, movement habits (`.clx`) | Non-medical education only; never prescribe clinical treatment |
| 9 | **Foundational Education (Maths, Logic, Science, CS)** | **`MISSING` (`0` lessons)** | Quantitative reasoning, statistics literacy, scientific method, programming/CS fundamentals (`.clx`) | External IDEs/tools handle code execution; `.clx` handles concepts, drills & recall |
| 10 | **Creativity & Content Production** | **`MISSING` (`0` lessons)** | Storytelling, visual hierarchy, short-form pacing/hooks, editing craft, audio hygiene, publishing retro (`.clx`) | Focus on verifiable craft skills; zero viral-guarantee claims |
| 11 | **Practical Life & Admin** | `0` `.clx` lessons (`LifeAtlas` `HOME_MAINTENANCE`, `DOCS_ADMIN`, `GEAR_INVENTORY` blueprints + `Fieldbook`) | Personal admin checklists, document security, household maintenance, travel/emergency prep (`.clx` + Playbooks) | Region-configurable checklists (avoid US-only tax/law assumptions) |
| 12 | **Career & Work Craft** | **`MISSING` (`0` lessons)** (`WORK_CRAFT` blueprints only) | Deep work, portfolio building, interviewing, client communication, estimation, ethical self-advocacy (`.clx`) | Evidence-based portfolio artifacts over hype |
| 13 | **Money, Personal Finance & Wealth Literacy** | **`MISSING` (`0` lessons)** (`10` `"$"` `MONEY_ASSETS` blueprints only) | Budgeting basics, emergency runway, cash flow vs. net worth, debt awareness, local vs. international taxes overview, compound risk/return literacy (`.clx`) | **Educational only — NOT financial/investment/tax advice; zero guaranteed return claims** |
| 14 | **Business Execution & Freelancing / Venture** | **`MISSING` (`0` lessons)** | Problem discovery, offer design, ethical outreach, scoping/contracts, client delivery, pricing fundamentals, **configurable 90-day short-form editing path (`M0–M8`)** (`.clx` + `Vault -> Venture`) | **Zero invented income figures, demand guarantees, or get-rich-quick claims** |
| 15 | **Life Direction, Purpose & Critical Thinking** | `dom_critical` (`8` lessons, `4` competencies, `2` scenarios) + `VIRTUES` / `identityCompass` | Decision journals, probabilistic thinking, trade-off analysis, long-horizon review cadences (`.clx`) | Support user autonomy; zero ideological dogma (`OD-01`) |
| 16 | **Digital & AI Literacy** | **`MISSING` (`0` lessons)** | Privacy hygiene, verification/fact-checking, prompt structure, spotting AI hallucinations, scam/phishing defense, backup discipline (`.clx`) | Teach skepticism toward AI outputs (`AI-Generated Draft` ethos) |
| 17 | **Custom User Domains (`.clx`)** | **`MISSING` (`0` `.clx` loader)** | User/community `.clx` bundles (e.g., Photography, Rust, Design, Languages) | Strictly isolated from `.cxext` executable extensions; validated ZIP/schema import |

---

## 3. Content Integrity & Remediation Priorities

1. **Fix `P3-CONTENT-01` First (Owner-Approved):** Remove all `7` sample cartoon MP4 URLs from `PinSecurityAndBackupEngine.kt` and replace with honest offline study summaries or owner-approved real HTTPS links labeled `Requires Internet`.
2. **Do NOT Expand Hardcoded Kotlin Catalogs:** Keep Phase 4 (`English`) and Phase 5 (`Personal Dev`) intact; deliver domains `7–17` and deeper expansions as **portable `.clx` bundles** once `G4` builds the `.clx` loader, avoiding `200k+` LOC Kotlin catalog bloat.
3. **Audit `sourceValidationStatus`:** Mark Phase 4/5 lessons honestly (`SELF_AUTHORED_EDUCATIONAL` / `NEEDS_PRIMARY_SOURCE_CHECK`) instead of implying peer-reviewed academic validation where citations haven't been checked.
