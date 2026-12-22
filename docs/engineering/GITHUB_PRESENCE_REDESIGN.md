# Cairn — GitHub Presence & Project Website Redesign

## What Was Built

1. **Public GitHub Pages Site (`docs/site/`):**
   - Zero-dependency static site (`index.html`, `styles.css`, `app.js`, and `assets/`) leaving the root React/Vite companion (`index.html`, `src/`) untouched.
   - Editorial design system inspired by physical cairns and daylight notebooks: warm alabaster (`#FAF7F2`), stone surface (`#F2ECE2`), deep slate ink (`#1F1C18`), restrained terracotta ember (`#9E4A2E`), sage green (`#375746`), and cohesive dark mode (`prefers-color-scheme` + accessible theme toggle).
   - Typography: `Fraunces` (display), `Plus Jakarta Sans` (body), `JetBrains Mono` (versions, metrics, commands).
   - Four cohesive generated editorial photographs stored locally under `docs/site/assets/` (`hero-sanctuary.jpg`, `feature-timeblock.jpg`, `feature-growth.jpg`, `feature-privacy.jpg` — `3.0M` total, zero external stock links).
   - Accessible interactive walkthrough tabs (`Morning Plan`, `Focus & Cues`, `Evening Reflect`, `Lock & Backup`) with keyboard arrow/Home/End navigation, responsive mobile drawer with Escape close, copy-command buttons, `skip-link`, WCAG AA contrast, and `prefers-reduced-motion: reduce`.
   - Honest Verification Ledger table quoting real Run #29 (`50962003041` / `50962002887`) results, clearly labeling API 34 (`#74`) as `INVESTIGATING / CI_PENDING` and API 35 exploration (`#101`) as `HARDENED / CI_PENDING`.
2. **GitHub Pages Workflow (`.github/workflows/pages.yml`):**
   - Deploys `docs/site/` automatically on pushes to `main` touching `docs/site/**` or `.github/workflows/pages.yml` (plus manual `workflow_dispatch`).
3. **Redesigned `/README.md`:**
   - Clean public entry point with real CI badges, honest feature matrix, `latest-apk` debug download link, architecture overview, accurate Run #29 status, local build commands, and links to engineering docs.

## Browser Verification Summary

- Verified in headless Chromium via `playwright-cli` against local HTTP server (`127.0.0.1:4173`):
  - **Round 1** caught a `390×844` horizontal overflow (`scrollW=635`) and shorthand `padding` override on `.hero-grid` / `.spec-row`.
  - **Round 2** confirmed `overflow: false` (`scrollW=390`, `innerW=390`, `heroPadL=24px`, `specPadL=24px`), desktop `1440×900` light & dark modes, `4/4` images loaded (`complete: true`, `naturalWidth > 0`), tab switching, mobile nav open/close, and **`0` console errors / `0` warnings**.

## Owner Actions Required to Publish Live

1. Push commits to `main`.
2. Open **Repository → Settings → Pages → Build and deployment → Source: GitHub Actions**.
3. Run **Actions → Deploy GitHub Pages** (or push under `docs/site/**`).
4. Update GitHub repository **About** section: replace `"Google gemini "` description and set Website to the published GitHub Pages URL.
5. Optionally add a `LICENSE` file (currently none committed).
