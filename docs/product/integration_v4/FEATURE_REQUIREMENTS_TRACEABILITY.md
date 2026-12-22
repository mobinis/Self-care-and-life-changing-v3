# Cairn — Feature Requirements Traceability Matrix

**Status:** `PROPOSED` (reconciles all `17` whole-life domains, `.clx` vs `.cxext`, `O-01`–`O-12`, and `IA-01`–`IA-20` against live disk `2026-12-22`)  
**A–H Legend:** `A` Keep · `B` Expose better · `C` Improve · `D` Connect · `E` Consolidate duplicate · `F` Genuine gap · `G` Governed/deferred · `H` Retire after approval.

---

## 1. Whole-Life Domain Traceability (`17` Domains)

| # | Whole-Life Domain | Current Source Anchor (`OBSERVED`) | Status / A–H | Canonical Owner | Target UI Home | Gap & Plan | Acceptance / Test Scenario | Gate |
|---|---|---|---|---|---|---|---|---|
| 1 | **Self-Understanding & Identity** | `AppState.identityCompass`; `dom_psych` (`PersonalDevelopmentCurriculumCatalog.kt`) | `PARTIAL` / `B,C` | `UserProfileEntity` + `LearningPackage` | `You` + `Learn -> Paths` | Connect `identityCompass` to `Journal` & competence goals without hardcoded personal dogma. | Profile edits persist across restart; zero hardcoded personal strings in engine defaults. | `G3`/`G4` |
| 2 | **Psychology & Cognitive Science** | `dom_psych` + `dom_critical` (`PersonalDevelopmentCurriculumCatalog.kt`) | `PARTIAL` / `B,C` | `Learn` `.clx` | `Learn -> Paths` | Already `8` lessons/domain + `12` scenarios + assessment engine; export/unify as `.clx`, expand depth via packs. | All exercises graded by rubric; non-clinical disclaimer visible. | `G4` |
| 3 | **Social Dynamics & Manipulation Defense** | `dom_social` (`PersonalDevelopmentCurriculumCatalog.kt`) | `PARTIAL` / `B,C` | `Learn` `.clx` | `Learn -> Paths` + `Vault -> Playbooks` | Add anti-coercion ethical guardrails + real-world boundary transfer scenarios. | Rejects manipulative/coercive scripts; links boundary cue to `Today`. | `G4` |
| 4 | **Emotional Wellbeing & Regulation** | `dom_emotion` + `URGE` + `ReflectScreen` + `BreathProtocolEngine` | `PARTIAL` / `B,C` | `Learn` + `Vault -> Journal` | `Today` (Reset) + `Learn` + `Vault` | Keep non-clinical boundary; link calm reset cues from `Playbooks`. | Non-clinical notice present; `Journal` isolated from auto-AI. | `G3`/`G4` |
| 5 | **Habits, Systems & Execution** | `dom_habits` + `LifeSystemEngine` + `HabitAutomaticityAndCbtEngine` + `TimeBlocking*` | `PARTIAL` / `C,E` | `HabitSystemEntity` + `TimeBlockEntity` | `Today` + `Plan` | Simplify 24h dial/wave clutter; preserve `P3-TB-01` DST/overnight fixes & Low-Energy mode. | Missed-block recovery, DST, overnight split, Min/Std/Stretch tests pass. | `G3` |
| 6 | **Communication & English (Kept Distinct!)** | **Comm:** `dom_comm` · **English:** `EnglishFlagshipCurriculumCatalog.kt` (`26` lessons, `13` scenarios, `17` playbooks) + `EnglishTtsController` | `PARTIAL` / `B,D` | `Learn` `.clx` | `Learn -> Paths` (two distinct entries!) | Keep general interpersonal communication **separate** from English fluency/speaking drills. Add optional `OD-11` voice later. | TTS plays safely; `VoiceCaptureCapabilityInspector` handles `MANIFEST_GATED` cleanly. | `G4`/`G8` |
| 7 | **Relationships & People** | `AppState.relationshipContacts`; `LifeRealm.PEOPLE_FAMILY`; `applyRelationshipCheckInCascade` | `PARTIAL` / `C` | `ContactEntity` (`Vault -> People`) | `Vault -> People` | Expand minimal model into privacy-isolated CRM (rename confusion vs `RelationshipEngine` entity links resolved). | Personal contacts excluded from Venture client picker unless linked. | `G3`/`G5` |
| 8 | **Body, Health & Wellbeing** | `GrowthHub.BODY`, `workoutTemplates/Sessions`, `LifeRealm.BODY_VITALS`, `FOOD_NUTRITION` | `PARTIAL` / `B,C` | `Vault -> Life Ledger` (`BODY_VITALS`) | `Vault -> Life Ledger` + `Plan` | Merge duplicate trackers into `Life Ledger`; keep 0-set workout guard. | Workout logs & PRs persist; 0-set completion rejected. | `G3` |
| 9 | **Foundational Education (Maths/Logic/Science/CS)** | `NONE` (absent from `PersonalDevelopmentCurriculumCatalog.kt`) | `MISSING` / `F` | `Learn` `.clx` | `Learn -> Paths` | Author as portable `.clx` packs — **not** hardcoded Kotlin! | Import `.clx` CS/Maths pack without app code changes. | `G4` |
| 10 | **Creativity & Content Production** | `NONE` (`0` content pipeline models) | `MISSING` / `F` | `ContentItemEntity` (`Vault -> Venture`) | `Vault -> Venture` + `Plan` | Build stage pipeline (`IDEA -> PUBLISHED -> RETRO`) + optional portfolio links. | Move content item across stages; schedule edit block in `Plan`. | `G5` |
| 11 | **Practical Life & Home/Admin** | `LifeAtlasCatalog.kt` (`HOME_MAINTENANCE`, `DOCS_ADMIN`, `GEAR_INVENTORY`, `MEDIA_CULTURE`) + `Fieldbook` | `PARTIAL` / `E` | `VaultItemEntity` (`Vault -> Life Ledger`) | `Vault -> Life Ledger` | Merge `Fieldbook` + `Life Atlas` (`OD-10`); surface renewals in `Plan -> Horizon`. | Renewal due date appears in `Plan -> Horizon`; rehearsal cue pins to `Today`. | `G3` |
| 12 | **Career & Work Craft** | `LifeRealm.WORK_CRAFT` (`10` blueprints) | `PARTIAL` / `C,F` | `GoalEntity` + `PortfolioItemEntity` | `Plan` + `Vault -> Venture` | Add career milestones, skill-to-offer mapping, interview practice `.clx` links. | Career goal links skill, portfolio item, and weekly study block. | `G4`/`G5` |
| 13 | **Money & Personal/Business Finance** | `LifeAtlasCatalog.kt:23-32` (`10` `"$"` blueprints ONLY) | `MISSING` (ledger) / `F` | `Finance*Entity` (`Vault -> Money`) | `Vault -> Money` | Multi-currency (`BDT` defaultable), transaction ledger, paid vs committed, received vs expected, gross vs profit, cash vs net worth, personal vs business. | Zero currency conflation; personal vs business P&L isolated cleanly. | `G5` |
| 14 | **Business Execution & Venture** | `NONE` (`0` hits for `clientLead`/`prospect`/`venture`/`shortForm`/`SaaS`) | `MISSING` / `F` | `Venture*Entity` (`Vault -> Venture`) | `Vault -> Venture` | Opportunities, leads, offers, client delivery, portfolio + **configurable 90-day editing path (`M0–M8`)** as ONE path. | No fake income/demand claims; links delivery deadlines to `Plan`. | `G5` |
| 15 | **Life Direction & Purpose** | `AppState.identityCompass`, `becomingPathways`, `VIRTUES`, `roadmapGoals` | `PARTIAL` / `C,E` | `GoalEntity` + `UserProfileEntity` | `You` + `Plan -> Horizon` | Consolidate 3 goal lists into single `Goal -> Project -> Task` hierarchy. | Horizon goals link habits, learning paths, and quarterly reviews. | `G3` |
| 16 | **Digital & AI Literacy** | `NONE` (curriculum); legacy `13.5k` LOC AI tooling is **developer UI**, not literacy | `MISSING` / `F` | `Learn` `.clx` + `You -> AI Gateway` | `Learn -> Paths` + `You` | Author practical AI/digital-literacy `.clx` pack; keep `AI Gateway` clean & consent-gated (`OD-03`). | Pack teaches verification/prompting/privacy; `AI Gateway` blocks auto-Journal reads. | `G4`/`G7` |
| 17 | **Custom Domains (`.clx` vs. `.cxext`)** | **`.clx`:** `MISSING` · **`.cxext`:** legacy 3-era `plugins/` (`28,717` LOC) | `MISSING` / `H→F` | **`.clx`:** `Learn` · **`.cxext`:** `core:extensions` | `Learn -> Import` vs. `You -> Studio` | **Keep strictly separate:** `.clx` = learning content/drills/recall; `.cxext` = declarative UI/tracker/action extensions (`AD-03`). | ZIP-slip/bomb rejected; `.clx` preserves user notes on re-import; `.cxext` respects Never-Grant denylist. | `G4`/`G6` |

---

## 2. Core Outcomes (`O-01`–`O-12`) & Integration Architecture Requirements (`IA-01`–`IA-20`)

| ID | Requirement Summary | Current Status (`OBSERVED`) | Target Plan & Gate |
|---|---|---|---|
| `O-01` | Offline-first daily clarity (`Today` calm loop) | `PARTIAL` (`TodayScreen` 3,919 LOC + XP clutter) | Trim to focused blocks/essentials/cues (`G3`). |
| `O-02` | Flexible, guilt-free execution (`Plan`) | `PARTIAL` (`P3-TB-01` fixed; 24h dial/wave noisy) | Calm `Day/Week/Horizon/Projects` (`OD-09`, `G3`). |
| `O-03` | Evidence-gated competence over XP farming | `MISSING` (coins/shop active; Ph5 has partial rubric) | 7-stage Competence + Weekly Rhythm (`OD-08`, `G3`). |
| `O-04` | Unified knowledge + real-world life ledger | `DUPLICATED` (`Fieldbook` + `Life Atlas`) | Merge into `Vault` (`OD-10`, `G3`). |
| `O-05` | Deep psychology & wellbeing w/ non-clinical bounds | `PARTIAL` (Ph5 `48` lessons + `12` scenarios on disk) | Unify w/ `.clx` + ethical/safety checks (`G4`). |
| `O-06` | Distinct flagship English speaking studio | `PARTIAL` (Ph4 `26` lessons + TTS; no mic) | Expose clearly; add optional voice (`G4`/`G8`). |
| `O-07` | Universal subject-independent learning (`.clx`) | `MISSING` (only static Kotlin catalogs) | Portable `.clx` loader/diff/exporter (`OD-06`, `G4`). |
| `O-08` | Honest curated + personal video learning | `BROKEN` (`7` Google cartoon MP4 URLs in seed) | Fix `P3-CONTENT-01`; SAF + timestamp notes (`G4`). |
| `O-09` | Optional local-first voice practice & DSP | `PARTIAL` (TTS + `MANIFEST_GATED` inspector only) | On-demand mic, encrypted `.m4a`, Tier 1–3 (`G8`). |
| `O-10` | Real personal/business finance & venture execution | `MISSING` (only `10` `"$"` Atlas blueprints) | `Money` + `Venture` workspaces + `M0–M8` (`G5`). |
| `O-11` | Safe declarative extensibility (`OD-02`) | `BROKEN/LEGACY` (`28.7k` LOC + `Theme` coupling) | Decouple `Theme`, retire legacy, ship `.cxext` (`G6`). |
| `O-12` | Safe, consent-gated AI & sideload APK integrity | `BROKEN/LEGACY` (`13.5k` LOC AI; `TD-02` pending) | Retire MCP/Swarm/OAuth; lock release keystore (`G0`/`G7`). |
| `IA-01` | Zero parallel app / preserve user data | `OBSERVED` (single APK `io.github.mobinis.cairn`) | Enforced across `G0–G8`; pre-cutover `.scb` backup. |
| `IA-02` | Room `v5` ≠ `AppState.v = 23` documented | `OBSERVED` | Enforced in `CANONICAL_DATA_OWNERSHIP.md` (`G2`). |
| `IA-03` | Single authoritative write owner per family | `DUPLICATED` (see `CANONICAL_DATA_OWNERSHIP.md`) | Resolved in `TD-01` + Room v6 (`G2`). |
| `IA-04` | Single SM-2 engine & recall queue | `DUPLICATED` (`SM2Algorithm` + `SpacedRepetitionEngine`) | Unified in `G2`. |
| `IA-05` | `5` root tabs (`Today/Plan/Learn/Vault/You`) | `PROPOSED` (`12` routes / `14` hubs today) | `AD-01` cutover (`G3`). |
| `IA-06` | `Theme.kt` / `ThemePresets.kt` zero `plugins.*` | `BROKEN` (`25` external callers) | `:core:designsystem` extraction (`P3-GATE-05`, `G2`). |
| `IA-07` | Typed cross-domain edge graph + DAG checks | `PARTIAL` (`EntityRelationEngine.kt` missing 6 domains) | Extend into `entity_links` (`G2`/`G3`). |
| `IA-08` | Journal & Voice hard-isolated from auto-AI | `PARTIAL` (no unified gateway yet) | Kernel-level policy in `core:ai` (`G7`). |
| `IA-09` | Zero silent `SeedDataFactory` overwrite on corrupt vault | `BROKEN` (`SanctuaryRepository.kt:157-162`) | Dedicated Recovery UI (`G2`). |
| `IA-10` | `companion_stores` contract covers all `5` keys | `BROKEN` (`cairn_ai_agent_vault_json` unlisted) | Reconcile contract / retire w/ AI (`G2`/`G7`). |
| `IA-11` | Global search respects lock & privacy tiers | `MISSING` (unified search not implemented) | Search index filters `PRIVATE_VAULT`/`SENSITIVE_FINANCE` (`G3`). |
| `IA-12` | Clean `.clx` vs `.cxext` separation | `MISSING` / `LEGACY` | Distinct MIME, validator, storage & UI (`G4`/`G6`). |
| `IA-13` | `BDT` + multi-currency without silent FX mixing | `MISSING` (`"$"` hardcoded in `LifeAtlasCatalog`) | Explicit `currencyCode` on every monetary row (`G5`). |
| `IA-14` | Accounting separation (gross/profit, paid/committed) | `MISSING` | Typed enums & separate summary totals (`G5`). |
| `IA-15` | Configurable 90-day editing path as ONE venture path | `MISSING` | Data-driven milestone template (`G5`). |
| `IA-16` | Android-first (`src/` Web expansion frozen) | `PARTIAL` (`54` Web files intact; `bun.lock` active) | Freeze features; port `lifeSkillsPlaybook.ts` (`OD-05`). |
| `IA-17` | Sideload release keystore fail-closed (`TD-02`) | `PARTIALLY VERIFIED` (`verifyReleaseSigning` on disk) | Owner `RELEASE_KEYSTORE_*` secrets + CI check (`G0`). |
| `IA-18` | Accessibility (`48dp`, `2.0×` font, TalkBack ATF) | `PARTIALLY VERIFIED` (`P3-A11Y-01` local edits) | Real API 34+ ATF + manual TalkBack (`G1`/`G3`). |
| `IA-19` | Non-happy states designed on every screen | `PARTIAL` | Standardized across `USER_JOURNEYS_AND_SCREEN_CONTRACTS.md` (`G3–G8`). |
| `IA-20` | Honest CI & no source-text fake-green tests | `PARTIAL` (`86` source-read JVM tests remain) | Behavioral Robolectric + Emulator matrix (`G0–G8`). |
