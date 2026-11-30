# BloomQuest / Cairn v3.5.0 — Small Stones, Steady Days

> **DOCUMENTED-CONFLICT & RECONCILIATION NOTE (2026-11-29):**  
> Canonical current truth lives in [`docs/README.md`](docs/README.md) and `docs/CURRENT_*.md` ([`CURRENT_ARCHITECTURE.md`](docs/CURRENT_ARCHITECTURE.md), [`CURRENT_TESTING.md`](docs/CURRENT_TESTING.md), [`CURRENT_ANDROID_RELEASE.md`](docs/CURRENT_ANDROID_RELEASE.md), [`CURRENT_KNOWN_LIMITATIONS.md`](docs/CURRENT_KNOWN_LIMITATIONS.md)).  
> Notice below: `app/` and `.github/workflows/build-apk.yml` are **legacy/disabled** (the official native app is `native/`), `scripts/package_deliverables.py` has been updated so it no longer writes into frozen `app/src/main/assets/web` (stale ZIP bloat purged from `app/src/main/assets/web`), and `BETA_PROGRESS.md` & `CONTINUATION_PLAN.md` have moved to [`docs/archive/`](docs/archive/INDEX.md). See [`docs/CURRENT_KNOWN_LIMITATIONS.md`](docs/CURRENT_KNOWN_LIMITATIONS.md) for current verification blockers.

An offline-first, science-grounded mindful self-care, habit progression, deep work, active recall, and behavioral wellness companion built with **React 19 + TypeScript + Vite 6 + Tailwind CSS v4 (Ink & Ember)**, **Web Audio synthesis**, and a **native Android Kotlin + Gradle (`native/`, plus frozen legacy `:app`)** architecture.

## Features & Core Architecture

### 1. Layered Today Command Center & Life Systems
- **Repeatable Life Systems (`Systems` & `Today`)**: Anchor habits to daily systems with condition-aware prioritization (`MVD` low-energy triage mode, streaks, cue cards).
- **Lally et al. (2010) 66-Day Habit Automaticity**: Exponential saturation tracking ($A(d) = 1 - e^{-d/22}$) with single-miss resilience so missing one day never resets neural habit formation.
- **Gollwitzer & Sheeran (2006) Implementation Intentions**: Explicit `If [Anchor Cue] -> Then [Action]` anchors across practices and routines.
- **Horizon Planning & Anti-Goals**: Multi-day future advance reminders, behavioral avoid streaks, and cognitive reframing replacements.

### 2. 4-Tab Time Blocking & Restorative Focus Engine
- **4 Canonical Tabs**: `Today` (agenda + cross-app Later tray), `Timeline` (interactive hour grid), `Review` (24h rhythm strip, planned vs actual vs net unplanned tracking, evening shutdown to journal), and `Week` (7-day category breakdown + 28-day focus heatmap).
- **Kleitman (1963) & Ariga & Lleras (2011) Restorative Breaks**: Focus sprint modal recommends scaled recovery breaks (2m, 5m, 15m, 20m) upon completion.

### 3. Clinical Urge Surfing & Somatic Breath Pacer
- **10-Minute Wave Timer & Sine Visualizer**: Canvas waveform using Ink & Ember theme tokens while honoring `prefers-reduced-motion`.
- **Interoceptive Tagging & DBT Contexts**: Tracks somatic cues and pre/post craving intensity ratings.
- **Web Audio Soundscape Synthesizer**: Offline procedural Brown Noise and singing-bowl chimes via Web Audio API.

### 4. Feynman 18-Mode Active Recall & Book/Video Guides
- **Feynman Guided Recall Loop**: 18 teach-back/retrieval prompt modes separating self-rated confidence from accuracy with 5 spaced-repetition review intervals.
- **Global Mind Map & Outline Tree**: Outline-first expandable hierarchy paired with pan/zoom interactive spatial map and 1-click undo/redo.

### 5. Local AI Reflection Coach (Beck & Burns CBT + Affect Labeling)
- **100% Client-Side Privacy**: Zero cloud telemetry for private journal entries.
- **8-Pattern CBT Distortion Engine**: Local classifier for All-or-Nothing Thinking, Catastrophizing, Emotional Reasoning, Shoulds, Mental Filtering, Overgeneralization, Mind Reading, and Personalization.
- **Lieberman et al. (2007) Affect Labeling**: 8 one-tap emotion labels pairing somatic naming with instant reframing prompts.
- **Salted SHA-256 PIN Lock**: 4-digit keypad protecting private reflections.

### 6. Analytics, SDT Pillar Balance & Data Safeguards
- **Deci & Ryan (2000) 4-Pillar Equilibrium Radar**: Zero-baseline, coverage-weighted scoring across **Learn**, **Build**, **Body**, and **Mind** (`computePillarBalanceReport`).
- **Habit-Mood Correlation & 10-Slot Snapshots**: Full `chk_*` checksum-verified JSON export/import and portable `media://` asset bundling.

## Tech Stack
- **Web Frontend**: React 19, TypeScript 5.7, Vite 6, Tailwind CSS v4 (`vite-plugin-pwa`)
- **Design System**: **Ink & Ember** (3 Light + Dark presets: `ink_ember_default`, `editorial_paper`, `compact_grid`, flat `1px solid var(--line)` surfaces, 44px+ touch targets, `.tabular-nums`)
- **Native Android**: Kotlin / Jetpack Compose / WebView bridge (`:app` & `native/`), GitHub Actions APK pipeline (`.github/workflows/build-apk.yml`)
- **Audio & Feedback**: Web Audio API & Canvas-Confetti

## Canonical Project Documentation
- [Documentation Index (Canonical Source of Truth)](docs/README.md) & [Current Architecture](docs/CURRENT_ARCHITECTURE.md)
- [Current Testing](docs/CURRENT_TESTING.md), [Android Release](docs/CURRENT_ANDROID_RELEASE.md), & [Known Limitations](docs/CURRENT_KNOWN_LIMITATIONS.md)
- [Ink & Ember Cohesion Progress Ledger](docs/COHESION_PROGRESS.md)
- [Research & Science Register](docs/research/RESEARCH_REGISTER.md)
- [Ink & Ember Design Tokens](docs/DESIGN_TOKENS.md)
- [Beta Redesign Progress (Archived)](docs/archive/root-docs/BETA_PROGRESS.md) & [Continuation Handover Guide (Archived)](docs/archive/docs-legacy/CONTINUATION_PLAN.md)
- [Changelog](CHANGELOG.md)

## Development & Verification Commands

```bash
# Install canonical npm dependencies reproducibly
npm ci

# Verify protected alarm-lock file checksums (7/7 files)
npm run verify:alarm-lock

# Run full automated test suite (315+ pure-logic & parity tests across 42 suites)
npm test

# Run TypeScript type verification
npm run lint

# Build production Web/PWA bundle
npm run build

# Package clean Web-and-Docs & Source-and-AndroidCI ZIP deliverables + SHA-256 sidecars
python3 scripts/package_deliverables.py
```

