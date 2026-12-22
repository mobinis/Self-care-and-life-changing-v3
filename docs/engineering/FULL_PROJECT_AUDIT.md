# Cairn — Full Project Audit

- **Repository:** `mobinis/Self-care-and-life-changing-v3`
- **Baseline Remote Commit (`main`):** `77a49dbf7be8e7734d59ac0186f768d41dc72c40` (`2026-12-22T03:19:15Z`)
- **Baseline CI Runs:**
  - `Repository Checks`: `50962002887` (`PASS`)
  - `Cairn Android Emulator QA Lab`: `50962003041` (`FAIL` — 6 of 8 functional lanes passed; API 35 exploration hit recovered OS `LAUNCHER_ANR` `#101`, API 34 instrumentation hit `post_recreate_unlock` timeout `#74`)
- **Workspace Condition:** `.git` directory absent in sandbox (`NO_GIT_DIR`); remote state queried read-only via GitHub REST API.
- **Product Identity:** `io.github.mobinis.cairn` · `v3.6.0` (`versionCode = 37`) · `minSdk 26` / `targetSdk 36` · Room schema `v5`.

## Scope & Inventory

| Layer | Count / Size | Key Status |
|---|---|---|
| Native Android main (`native/app/src/main`) | `182` `.kt` files | Active production app; Room v5, Direct Boot, AES-256-GCM intact. |
| Native Android unit/Robolectric tests | `100` `.kt` files (`1,047 @Test`) | Passing on JDK 17 CI (`50962003041`). |
| Native Android instrumentation tests | `13` `.kt` files (`85 @Test`) | API 35 & API 26 PASS (`85/85`); API 34 failing `#74` (`post_recreate_unlock`). |
| Web Companion (`src/`) | `51` `.ts`/`.tsx` files (`64` engine tests) | Passing (`bun install --frozen-lockfile`, `lint`, `test`, `build`). |
| Redesigned GitHub Pages (`docs/site/`) | `4` editorial images (`3.0M`) + HTML/CSS/JS | Zero runtime deps; verified in Chromium (`1440×900` & `390×844`, light/dark). |
| Pruned Dead Bloat | `~52.9M` removed | `public/downloads/BloomQuest-App-Release.zip` (`23M`), `public/assets/aistudio/` (`22M`, 101 files), `src/assets/images/` (`7.9M`, 12 JPGs). |

## Key Findings Consolidated

1. **`QA-DIAG-TRUNC-01` (Confirmed & Fixed):** Three separate truncation caps clipped Issue `#74`'s failure message right at `uiSnapshot=[nodes=1` — `scripts/quality/run-android-instrumentation-fast.py` (`240` chars at lines `388` & `778`), `scripts/quality/sync-bugs-to-github-issues.js` (`400` chars at line `135`), and `scripts/quality/generate-bug-report.py` (`500` chars at line `86`). All three raised to `1500` chars, and `waitForHomeChromeWithDiagnostics` now prints `uiSnapshot=[...]` before `cause=`.
2. **`N-BUG-38` (Confirmed & Fixed — `CI_PENDING`):** `PinLockScreen.kt` cleared `isVerifying = false` outside `try/finally`, risking a permanently stuck keypad if `onAttemptPin` threw or cancelled. Wrapped in `try/finally`.
3. **`QA-CHAOS-03` (Confirmed & Fixed — `CI_PENDING`):** `run-aggressive-emulator-chaos.sh` called `record_failure` (forcing `CHAOS_RC=1`) even after successfully recovering from a non-Cairn OS `LAUNCHER_ANR` modal (`#101`, `recovery=RECOVERED`). Updated to log recovered OS/launcher modals to `chaos-infra-recovered.txt` (`WARN_INFRA_RECOVERED`) while preserving hard failure for all Cairn defects and unrecovered infra incidents.
4. **`QA-RUN26-API34-LOCK-SYNC` (`#74`, `INVESTIGATING`):** Still reproduces on API 34 (`50962003041`) after `scenario.recreate()` + `enterPinDigitsSafely("2","4","6","8")` during `post_recreate_unlock`. Root UI tree was hidden by the 240-char truncation above; full diagnostics will appear on the next API 34 CI run.
5. **`ASSET-BLOAT-01` (Confirmed & Fixed):** Removed `~52.9M` of confirmed-unreferenced legacy files, shrinking Vite `dist/` from `~47M` to `1.3M`.
6. **`BRAND-01` (Confirmed & Fixed):** Updated `src/views/InsightsReflectSettings.tsx:1373` from `"Cairn / BloomQuest Native Companion"` to `"Cairn Native Companion"`. `metadata.json` `"name"` kept unchanged per platform constraint (`ACCEPTED_RISK`).
7. **`GH-PRESENCE-01` (Confirmed & Fixed):** Repository previously had no GitHub Pages site (`has_pages: False`), outdated repo description (`"Google gemini "`), no committed license file, and a dense legacy `README.md`. Built `docs/site/` + `.github/workflows/pages.yml` and overhauled `README.md`.

## Related Engineering Records

- [`ISSUE_REGISTRY.json`](ISSUE_REGISTRY.json)
- [`REPAIR_PLAN.md`](REPAIR_PLAN.md)
- [`ARCHITECTURE_AND_CONSISTENCY_AUDIT.md`](ARCHITECTURE_AND_CONSISTENCY_AUDIT.md)
- [`DEPENDENCY_AND_COMPATIBILITY_AUDIT.md`](DEPENDENCY_AND_COMPATIBILITY_AUDIT.md)
- [`TEST_COVERAGE_MATRIX.md`](TEST_COVERAGE_MATRIX.md)
- [`GITHUB_PRESENCE_REDESIGN.md`](GITHUB_PRESENCE_REDESIGN.md)
- [`FINAL_VERIFICATION_REPORT.md`](FINAL_VERIFICATION_REPORT.md)
- [`ENGINEERING_LESSONS.md`](ENGINEERING_LESSONS.md) (`EL-001`–`EL-022`)
