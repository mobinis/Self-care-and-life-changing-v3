# Cairn — GitHub Presence & Project Website Redesign

## What Was Built

1. **Public GitHub Pages Site (`docs/site/`):**
   - Zero-dependency static site (`index.html`, `styles.css`, `app.js`, and `assets/`) leaving the root React/Vite companion (`index.html`, `src/`) untouched.
   - Editorial design system inspired by physical cairns and daylight notebooks: warm alabaster (`#FAF7F2`), stone surface (`#F2ECE2`), deep slate ink (`#1F1C18`), restrained terracotta ember (`#9E4A2E`), sage green (`#375746`), and cohesive dark mode (`prefers-color-scheme` + accessible theme toggle).
   - Typography: `Fraunces` (display), `Plus Jakarta Sans` (body), `JetBrains Mono` (versions, metrics, commands).
   - Four cohesive generated editorial photographs stored locally under `docs/site/assets/` (`hero-sanctuary.jpg`, `feature-timeblock.jpg`, `feature-growth.jpg`, `feature-privacy.jpg` — `3.0M` total, zero external stock links).
   - Accessible interactive walkthrough tabs (`Morning Plan`, `Focus & Cues`, `Evening Reflect`, `Lock & Backup`) with keyboard arrow/Home/End navigation, responsive mobile drawer with Escape close, copy-command buttons, `skip-link`, WCAG AA contrast, and `prefers-reduced-motion: reduce`.
   - Honest Verification Ledger table quoting real Run `50971666463` / `50971666452` / `50971666444` (`5f278f4f1f`) results: `#101` **`PASS`/`CLEAN`**, API 26 `PASS`, and API 34 & API 35 `#74` `INVESTIGATING / CI_PENDING` with `PIN entry 0 of 4 digits` snapshot evidence.
   - **v2 Elevation:** Added a clearly labeled conceptual interactive switcher (`Full-Energy Day` ↔ `Low-Energy (MVD)`) using safe DOM APIs (`replaceChildren` + `createElement`), an animated SVG local-first data-flow diagram respecting `prefers-reduced-motion: reduce`, and progressive-enhancement scroll reveals (`IntersectionObserver`).
2. **GitHub Pages Workflow (`.github/workflows/pages.yml`):**
   - Deploys `docs/site/` automatically on pushes to `main` touching `docs/site/**` or `.github/workflows/pages.yml` (plus manual `workflow_dispatch`).
   - **Live URL Confirmed:** `https://mobinis.github.io/Self-care-and-life-changing-v3/` (`HTTP/2 200`, deployed by run `50971666444`).
3. **Redesigned `/README.md`:**
   - Clean public entry point with real CI badges, live GitHub Pages link, honest feature matrix, `latest-apk` debug download link, architecture overview, accurate Run `50971666463` status, local build commands, and links to engineering docs (`EL-001`–`EL-023`).

## Browser Verification Summary

- **Live v1 (`https://mobinis.github.io/Self-care-and-life-changing-v3/`):** Verified in `playwright-cli` (`1440×900`): `scrollW: 1440 === innerW: 1440`, `4/4` images loaded, `0` console errors/warnings.
- **Elevated Local v2 (`docs/site/`):** Verified in headless Chromium via `playwright-cli`:
  - `1440×900` light mode with MVD switcher toggled (`Showing 3 core anchors — 3 optional blocks gently paused for a low-energy day.`) and dark mode animated SVG diagram: `scrollW: 1440 === innerW: 1440`, `0` broken images, `archVisible: "1"`, `mvdVisible: "1"`, `0` console errors/warnings.
  - `390×844` mobile verification table: `scrollW: 390 === innerW: 390`, clean horizontal scroll inside `.table-wrap`, `0` console errors/warnings.

## Owner Actions Required

1. Push local edits to `main` to redeploy elevated `docs/site/` v2 via `.github/workflows/pages.yml`.
2. Update GitHub repository **About** section: replace `"Google gemini "` description and set Website to `https://mobinis.github.io/Self-care-and-life-changing-v3/`.
3. Optionally add a `LICENSE` file (currently none committed).
