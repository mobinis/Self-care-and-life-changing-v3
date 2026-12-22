# Cairn — Full Project Audit

- **Repository:** `mobinis/Self-care-and-life-changing-v3`
- **Baseline Remote Commit (`main`):** `5f278f4f1f9ecf61e95f5ae74676d60117be4ea8` (`2026-12-22T04:24:08Z`)
- **Baseline CI Runs:**
  - `Repository Checks`: `50971666452` (`PASS`)
  - `Deploy GitHub Pages`: `50971666444` (`PASS` — live at `https://mobinis.github.io/Self-care-and-life-changing-v3/`)
  - `Cairn Android Emulator QA Lab`: `50971666463` (`6 PASS / 3 FAIL`: APKs, Static/Web, JVM, API 26, and **API 35 exploration `#101` `CLEAN`** all `PASS`; API 34 & API 35 instrumentation failed `#74` `post_recreate_unlock`, failing `Final Honest Quality Gate`)
- **Workspace Condition:** `.git` directory absent in sandbox (`NO_GIT_DIR`); remote state queried read-only via GitHub REST API.
- **Product Identity:** `io.github.mobinis.cairn` · `v3.6.0` (`versionCode = 37`) · `minSdk 26` / `targetSdk 36` · Room schema `v5`.

## Scope & Inventory

| Layer | Count / Size | Key Status |
|---|---|---|
| Native Android main (`native/app/src/main`) | `182` `.kt` files | Active production app; Room v5, Direct Boot, AES-256-GCM intact. |
| Native Android unit/Robolectric tests | `100` `.kt` files (`1,048 @Test`) | `1,047` passed on JDK 17 CI (`50971666463`); `+1` lifecycle test added (`CI_PENDING`). |
| Native Android instrumentation tests | `13` `.kt` files (`85 @Test`) | API 26 `PASS` (`85/85`); API 34 & API 35 failing `#74` (`post_recreate_unlock`). |
| Web Companion (`src/`) | `51` `.ts`/`.tsx` files (`64` engine tests) | Passing (`bun install --frozen-lockfile`, `lint`, `test`, `build`). |
| Redesigned GitHub Pages (`docs/site/`) | `7` files (`2.99 MB`, `4` images) | Live v1 `HTTP/2 200`; elevated local v2 verified in Chromium (`1440×900` & `390×844`, light/dark). |
| Pruned Dead Bloat | `~52.9M` removed | `public/` has `0` files; unused ZIP/AI Studio dump/JPGs removed. |

## Key Findings Consolidated

1. **`QA-DIAG-TRUNC-01` (Verified in CI `50971666463`):** Raising caps to `1500` chars across all three reporters recovered the full `uiSnapshot` (`nodes=19`) on both API 34 and API 35.
2. **`QA-CHAOS-03` (`#101`, Verified in CI `50971666463`):** `Emulator App Exploration & Chaos (API 35)` (`157360065748`) **passed** with `#101` marked **`CLEAN`**.
3. **`QA-RUN26-API34-LOCK-SYNC` (`#74`, `INVESTIGATING` / `CI_PENDING`):** Unclipped snapshots showed `desc=[PIN entry 0 of 4 digits]` and default unlock subtitle (disproving stuck `"Verifying PIN..."`). Added zero-secret `entryTrace` + `collectSafeVmPinDiagnostics` (~780 chars), `rememberUpdatedState` on `PinLockScreen.kt`, and a new JVM lifecycle test (`1,048 @Test`).
4. **`N-BUG-39` (Confirmed Sibling Defect — `FIXED_UNVERIFIED`):** Wrapped `viewModel.verifyPinWithRateLimit(pinInput)` in `try/finally { verifyingPin = false }` in `SettingsScreen.kt:1120–1128`.
5. **Keep Decisions Confirmed:** `LEGACY_SALT = "bloomquest_salt_v1"` (`PinSecurityAndBackupEngine.kt:125`, v1 PIN compat), `activeReminders` `WhileSubscribed(5000)` (`SanctuaryViewModel.kt:336`, Compose-only derived flow), `metadata.json` `"name": "BloomQuest"` (platform rule), and current workflow action pins (`BUILD-ACT-NODE20-01`, `ACCEPTED_RISK`).
6. **`GH-PRESENCE-01` (Live Confirmed + v2 Elevated):** Live Pages `HTTP/2 200` confirmed; elevated `docs/site/` v2 adds conceptual MVD switcher (safe DOM APIs), animated SVG local-first data-flow diagram, and Run `50971666463` ledger. Repo metadata description (`"Google gemini "`), homepage URL, and `LICENSE` still require owner action.

## Related Engineering Records

- [`ISSUE_REGISTRY.json`](ISSUE_REGISTRY.json)
- [`REPAIR_PLAN.md`](REPAIR_PLAN.md)
- [`ARCHITECTURE_AND_CONSISTENCY_AUDIT.md`](ARCHITECTURE_AND_CONSISTENCY_AUDIT.md)
- [`DEPENDENCY_AND_COMPATIBILITY_AUDIT.md`](DEPENDENCY_AND_COMPATIBILITY_AUDIT.md)
- [`TEST_COVERAGE_MATRIX.md`](TEST_COVERAGE_MATRIX.md)
- [`GITHUB_PRESENCE_REDESIGN.md`](GITHUB_PRESENCE_REDESIGN.md)
- [`FINAL_VERIFICATION_REPORT.md`](FINAL_VERIFICATION_REPORT.md)
- [`ENGINEERING_LESSONS.md`](ENGINEERING_LESSONS.md) (`EL-001`–`EL-023`)
