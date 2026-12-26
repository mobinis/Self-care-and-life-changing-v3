# Cairn — Phase 2 Unique Content Migration List

> Inventory of preview-only content reviewed before deleting `src/` and `docs/site/` per Blueprint Prompt 2 (`CAIRN_BLUEPRINT/05_OPENCODE_EXECUTION_PROMPTS.md`) on `2026-12-26`.

## 1. Migrated: Real-Life Playbooks (`src/data/lifeSkillsPlaybook.ts`)

This was the only preview data file identified by the Blueprint as unique content requiring native porting before removal.

### Source inventory

- **8 categories:** communication, focus, money/admin, sleep/energy, home/errands, emotional regulation, learning/memory, relationships.
- **16 guides:** each with title, category, duration, when-to-use, steps, spoken scripts, and a recall prompt/answer.
- **Guide IDs verified against source:** `pb-say-no-warmly`, `pb-hard-conversation`, `pb-unblock-procrastination`, `pb-shutdown-ritual`, `pb-weekly-money-calm`, `pb-admin-batch`, `pb-midday-energy-dip`, `pb-evening-wind-down`, `pb-10-min-room-reset`, `pb-errand-packing`, `pb-overwhelm-triage`, `pb-self-compassion-after-slip`, `pb-feynman-study-loop`, `pb-meaningful-reading`, `pb-warm-checkin`, `pb-active-listening`.

### Native destination

| Native path | Content added / verified |
|---|---|
| `native/app/src/main/java/com/selfcarehero/nativeapp/domain/EnglishFlagshipCurriculumCatalog.kt` | `PlaybookCategoryMeta` + `PLAYBOOK_CATEGORIES` (8 entries) and `EnglishPlaybookGuideSpec` entries for all 16 guides, each carrying `id`, `title`, `categoryId`, `categoryLabel`, `pillarId`, `blockCategory`, `durationMinutes`, `whenToUse`, `steps`, `scripts`, `recallPrompt`, `recallAnswer`. |
| `native/app/src/main/java/com/selfcarehero/nativeapp/domain/VaultWorkspaceEngine.kt` | `VaultSection.PLAYBOOKS("playbooks", "Playbooks")` added to Vault workspace sections and snapshot/resource filtering. |
| `native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/VaultHubScreen.kt` | `VaultSection.PLAYBOOKS` wired to `vaultPlaybooksSection(...)` with `viewModel.practiceEnglishPlaybook(...)`. |
| `native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/VaultSectionViews.kt` | `vaultPlaybooksSection`: category filter chips, expandable guide cards showing when-to-use, steps, scripts, recall answer, and "Practise" / "Practise + Recall" actions driven by canonical `appState.englishPracticeStudio?.completedPlaybookIds`. |

### Regression verification

- Added `native/app/src/test/java/com/selfcarehero/nativeapp/LifeSkillsPlaybookParityTest.kt`:
  - category IDs and non-empty labels match the migrated metadata;
  - exactly 16 unique guide IDs exist in the migrated order;
  - every guide has non-empty title, known category, positive duration, pillar/block metadata, when-to-use, steps, scripts, recall prompt, and recall answer;
  - canonical content spot checks (e.g. say-no script text, Feynman pillar/category/duration, active-listening category label).
- Local static checks: `python3 native/scripts/check_kotlin_syntax.py native/app/src` and `python3 native/scripts/check_static_quality.py` pass (execution of the JUnit test itself requires JDK 17 + Android SDK 36 on GitHub Actions CI).

## 2. Reviewed and Dispositioned: Other `src/` Modules

The remaining preview files were ported earlier in the native rebuild or are preview-only shells; no additional unique content was found that lacked a native counterpart.

| Preview area | Disposition | Native counterpart / notes |
|---|---|---|
| `src/engines/*.ts` (CLX, curated resources, money, whole-life, mind map, Feynman/SM-2, gamification, competence, voice, AI gateway, harness, research discovery, almanac calendar, science/sky, QA contract) | Already ported natively | Native equivalents under `native/app/src/main/java/com/selfcarehero/nativeapp/domain/` and `plugins/`, covered by native unit/Robolectric suites. |
| `src/data/seedState.ts` | Not migrated as a new payload | Native `SeedDataFactory` owns initial state; preview localStorage data cannot be auto-imported from this container (see unresolved owner export note below). |
| `src/views/*.tsx`, `src/components/**`, `src/store/AppStore.tsx`, `src/utils/*` | Preview-only React UI/store shell | Replaced by native Jetpack Compose screens under `native/app/src/main/java/com/selfcarehero/nativeapp/ui/`; obsolete UI not ported. |
| `src/engines/__tests__/*.test.ts` | Preview test suite | Native Kotlin unit/Robolectric suites cover the same engines; no web test runner remains. |

## 3. Reviewed and Dispositioned: `docs/site/`

`docs/site/` contained a 5-file static showcase (`index.html`, `styles.css`, `app.js`) plus 4 JPG screenshots (`feature-growth.jpg`, `feature-privacy.jpg`, `feature-timeblock.jpg`, `hero-sanctuary.jpg`). Its copy referenced the retired preview/companion and it existed only to publish that showcase via GitHub Pages. No unique engineering documentation was present (product docs live under `docs/`, agent/context docs under `docs/context/`, and the approved Blueprint under `CAIRN_BLUEPRINT/`). Removed together with `.github/workflows/pages.yml`.

## 4. Open Data-Recovery Note (`OPEN-001`)

Browser `localStorage` data created by the old preview (`cairn_unified_state_v28`, `cairn_unified_state_v27`, and any `*_corrupt_backup_*` keys) lived in the user's browsers/devices and is not accessible from this container. The owner-directed Prompt 2 removal was executed, but any real preview user data must be recovered from the original browser profile by the owner (for example exporting those keys from the browser console and importing into native Cairn via the supported backup/import path if compatible). This is recorded as an unresolved owner-side action in `docs/context/DECISIONS.md` (`OPEN-001`) and `docs/rebuild/VERIFICATION_LEDGER.md`; it is not claimed as completed.
