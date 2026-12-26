# Cairn — Phase 2 Deletion Log

> Executed under Blueprint Prompt 2 (`CAIRN_BLUEPRINT/05_OPENCODE_EXECUTION_PROMPTS.md`) on `2026-12-26`.
> Every removed path is listed with its purpose, reason for removal, migration target (if any), and verification evidence.

## Guardrails and Preconditions

- **Owner direction:** DEC-004 records the owner's explicit `Migrate-then-Delete` decision for the React/Vite preview; the owner restated in session that all Blueprint prompts should be executed.
- **Open gate recorded honestly:** `OPEN-001` browser `localStorage` export (`cairn_unified_state_v28`, `cairn_unified_state_v27`, `*_corrupt_backup_*`) could not be performed from this headless Linux container because no browser profile or phone browser data is accessible here. The preview code was deleted per the owner's explicit Blueprint Prompt 2 instruction; the missing export is recorded in `docs/context/DECISIONS.md` and `docs/rebuild/VERIFICATION_LEDGER.md` as an unresolved owner-side data-recovery action rather than claimed complete.
- **Unique content first:** `src/data/lifeSkillsPlaybook.ts` content was verified against native `PLAYBOOK_GUIDES` and extended with matching category/pillar/block metadata before deletion. See [`UNIQUE_CONTENT_MIGRATION_LIST.md`](UNIQUE_CONTENT_MIGRATION_LIST.md).
- **No native production code, schemas, fixtures, skills, or trusted regression tests were deleted.**

## Removed Paths

| Removed path(s) | Purpose before removal | Reason | Migration target | Verification |
|---|---|---|---|---|
| `src/` (109 tracked files: `App.tsx`, `main.tsx`, `types.ts`, `index.css`, `store/AppStore.tsx`, `views/`, `components/`, `engines/`, `data/`, `utils/`) | React + Vite preview/companion application and its TypeScript engines/tests | Blueprint Prompt 2: remove the obsolete web preview completely; do not rename, hide, or keep dormant | Unique playbook data migrated to `EnglishFlagshipCurriculumCatalog.kt`, `VaultWorkspaceEngine.kt`, `VaultHubScreen.kt`, `VaultSectionViews.kt`; all other domain behavior already exists in native `domain/` engines with native tests | `git ls-files` confirms zero tracked `src/` files; repository-wide grep confirms no imports/references; `LifeSkillsPlaybookParityTest` added |
| `package.json`, `bun.lock`, `index.html`, `metadata.json`, `tsconfig.json`, `vite.config.ts` | JS package manifest, lockfile, Vite entry HTML, preview metadata, TS + Vite configs | Preview-only web tooling and root JS scripts | None; root remains a Python/Node-QA-script + Gradle repository | `git ls-files` confirms deleted; no `bun.lock`/`package.json` references remain in workflows or QA scripts |
| `scripts/quality/run-web-tests.mjs` | Custom TS test runner for `src/**/*.test.ts` | Only ran preview tests | Native JUnit/Robolectric tests in `native/app/src/test` | Deleted; `validate-test-inventory.py` updated to native-only inventory checks |
| `.github/actions/setup-cairn-bun/action.yml` | Node 22 + Bun 1.4.5 setup and `bun install --frozen-lockfile` parity check | Only existed for web preview build/test | None | Deleted; both workflows now use `actions/setup-node@v4` only for QA `.js` script self-tests |
| `docs/site/` (HTML/CSS/JS site + 4 JPG assets) | Separate promotional GitHub Pages microsite with stale preview/companion copy | Blueprint Prompt 2: obsolete prototype showcase; useful documentation already lives in `docs/` and top-level `README.md` | Product documentation kept/updated in `README.md` and `docs/` | Deleted; Pages deployment removed |
| `.github/workflows/pages.yml` | Built and deployed `docs/site/` + old QA Lab Pages bundle | Its site source was removed and QA Lab publishing now uses downloadable GitHub Actions artifacts (`cairn-qa-lab-html-<run_id>`) | `.github/workflows/cairn-qa-emulator.yml` artifact upload; `fetch_latest_qa_report.py --source <downloaded-path-or-url>` | Deleted; `qa_lab_config.json` Pages fields removed; Pages permissions/steps removed from QA workflow |
| `walkthrough.md` | Old prototype walkthrough describing the web preview | Obsolete and contradicted native-only direction | `README.md` + `CAIRN_BLUEPRINT/` + `docs/context/` | Deleted; no tracked references |
| `dist/`, `node_modules/` (untracked local build/cache outputs) | Local web build output and JS dependency tree from the preview | Local artifacts, not tracked (0 files in HEAD) | None | Removed from workspace; `.gitignore` preview entries cleaned; `git status` clean of untracked JS output |

## Workflow & Script Changes (Not Deletions)

| Path | Change | Reason |
|---|---|---|
| `.github/workflows/repo-checks.yml` | Removed Bun setup, `bun run lint/test/build`; renamed job `verify-static-and-ts` → `verify-static-qa`; kept `verify-agent-skills` and native static/self-test checks | No web preview remains; deterministic native/static QA still runs |
| `.github/workflows/cairn-qa-emulator.yml` | Removed Bun setup and `bun run lint/test/build`; removed `pages: write`/`id-token: write` and Pages deploy job; QA Lab reports remain uploaded as artifacts and rendered in PR/sticky comment | Native Android + QA Lab pipeline preserved fully |
| `scripts/quality/run-qa.sh` | Removed web TypeScript/unit/build checks and JS package-manager setup; Tier 1/2/3 now cover guardrails, static native checks, QA self-tests, HTML report, Gradle, and emulator | Keep QA runner truthful to native-only repository |
| `scripts/quality/validate-test-inventory.py` | Removed TS test scanning and `package.json` test-script validation; scans Kotlin unit/androidTest inventory only | No TS tests remain |
| `scripts/quality/agent_guardrails.py` | Removed `bun.lock` drift check and Bun capability field; scans `scripts/quality` for `.skip`/`.only` traps | No JS package manifest/lockfile remains |
| `scripts/quality/change_impact_planner.py` | Removed `run_web` lane and TS source/test indexing; keeps native lanes and QA-script test matching | Native-only change impact routing |
| `scripts/quality/qa_lab_config.json` | Added `vault` route; removed `bun_version`, `node_version`, `publish_html_to_pages`, `pages_subdir` | Canonical 15-route registry and artifact-based QA publishing |
| `scripts/quality/fetch_latest_qa_report.py` | Removed implicit GitHub Pages `--repo` URL; requires explicit `--source` path/URL | Pages deployment retired |
| `AGENTS.md`, `README.md`, `docs/context/*`, `docs/quality/TEST_GAPS.md` | Rewritten/reconciled to native-only repository and Blueprint relocation | Documentation must not claim a live web companion/preview |

## Post-Deletion Reference Audit

Run from repository root after deletion:

```bash
git ls-files | grep -E '^(src/|docs/site/|package\.json|bun\.lock|index\.html|metadata\.json|tsconfig\.json|vite\.config\.ts|walkthrough\.md|\.github/actions/setup-cairn-bun|\.github/workflows/pages\.yml|scripts/quality/run-web-tests\.mjs)'
# expected: 0 matches
```

Additional checks are recorded in [`VERIFICATION_LEDGER.md`](VERIFICATION_LEDGER.md).
