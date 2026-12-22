# Cairn — Repair Plan & Execution Status

## Completed in This Cycle

1. **Preserve Core Invariants:** Verified zero changes to Room schema `5.json`, backup encryption formats, Direct Boot contracts, `AndroidManifest.xml`, `io.github.mobinis.cairn`, or `verifyReleaseSigning`.
2. **Diagnostic Visibility (`QA-DIAG-TRUNC-01`):** Raised truncation caps from `240`/`400`/`500` to `1500` chars across `run-android-instrumentation-fast.py`, `generate-bug-report.py`, and `sync-bugs-to-github-issues.js`; reordered `waitForHomeChromeWithDiagnostics` to place `uiSnapshot=[...]` first.
3. **PIN Verification Safety (`N-BUG-38`):** Wrapped `onAttemptPin` / `PinSecurity.verifyPin` in `try/finally` inside `PinLockScreen.kt` so `isVerifying` always resets cleanly.
4. **Chaos Runner Signal Accuracy (`QA-CHAOS-03`):** Separated recovered non-Cairn OS modals (`WARN_INFRA_RECOVERED` in `chaos-infra-recovered.txt`) from unrecovered infra incidents and Cairn defects (still hard `CHAOS_RC=1`).
5. **Dead Asset Removal (`ASSET-BLOAT-01`) & Brand Polish (`BRAND-01`):** Deleted `~52.9M` of unreferenced legacy files (`dist/` now `1.3M`); updated `InsightsReflectSettings.tsx:1373` heading to `"Cairn Native Companion"`.
6. **Public GitHub Presence (`GH-PRESENCE-01`):** Created redesigned static site under `docs/site/` (4 generated editorial photographs, zero runtime deps), added `.github/workflows/pages.yml`, and overhauled `README.md`.
7. **Browser-Verified Layout Repairs (`SITE-MOBILE-OVERFLOW-01`):** Fixed `390px` horizontal overflow and horizontal padding override caught during Playwright Chromium inspection.

## Next Actions (Owner / CI Required)

1. **Push changes to `main`** and run `Repository Checks` + `Cairn Android Emulator QA Lab` (note: sandbox has no `.git` directory or JDK 17/SDK/emulators).
2. **Inspect full `uiSnapshot` on Issue `#74` (API 34)** from the next CI run to diagnose and land the exact fix for `post_recreate_unlock`.
3. **Confirm API 35 exploration lane passes** when a recovered OS Pixel Launcher ANR occurs (`#101`), while verifying `chaos-infra-recovered.txt` still captures the full incident artifact.
4. **Enable GitHub Pages:** **Settings → Pages → Source: GitHub Actions**, then trigger `Deploy GitHub Pages` workflow.
5. **Tidy GitHub repo metadata:** Replace outdated description (`"Google gemini "`), set homepage to the published GitHub Pages URL, and add an explicit license file (e.g., MIT or Apache-2.0) when ready.
6. **Optional cleanup:** Triage/close stale auto-QA issues (`#62`–`#100`) that no longer reproduce on `main`.
