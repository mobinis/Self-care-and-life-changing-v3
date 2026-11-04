# BloomQuest — Master Plan (Visual Redesign & Continuity)

**Document ID**: BQ-CANONICAL-MASTER-PLAN  
**Status**: APPROVED TO PLAN — WAITING FOR DESIGN DIRECTION APPROVAL  
**Repository**: `mobinis/Self-care-and-life-changing-v3`  
**Date**: 2026-11-04  

---

## 1. Goal & Constraints

Deliver a complete visual and atmospheric redesign of BloomQuest into a warm, sunlit, organic, interconnected personal-growth ecosystem:
- **Primary Visual Experience**: Light theme (Warm ivory, cream, parchment, peach, muted clay, warm amber, restrained botanical green).
- **Secondary Coordinated Experience**: Dark theme (Warm espresso, deep sage charcoal, soft gold accents) designed as an intentional, readable alternative.
- **Atmosphere**: Warm daylight, organic depth, editorial clarity, calm density, purposeful asymmetry. No excessive glassmorphism, no repetitive decorative leaves/flowers, no generic card stacks.
- **Functional Integrity**: 100% preservation of all existing working features, data models (Future Learning roadmap goals, Time Blocking planned vs actual tracking, 14 Transformation Domains, progression targets, SM-2 Feynman recall, urge surfing, dual-tier hardware persistence, and local AI copilot).

---

## 2. Phased Chunked Implementation Roadmap (Post-Approval)

Each phase is restricted to 2–3 small coherent chunks with targeted checks and visual inspection:

### Phase 1: Foundational Design System & Shell (Chunks 1–2)
- **Chunk 1**: Centralized Design Token System (`src/styles/designTokens.ts`, CSS custom properties in `src/index.css`) defining the approved color palette, typography scales, spacing, border radii, shadows, and accessible contrast for both Light and Dark themes.
- **Chunk 2**: Application Shell & Navigation Dock (`src/components/HeaderBar.tsx`, `src/components/BottomNav.tsx`, `src/components/ActionSheet.tsx`) restyled into the approved warm organic visual identity with touch targets >= 44px.

### Phase 2: Today Screen & Daily Execution (Chunks 3–4)
- **Chunk 3**: Today Screen Core (`src/screens/TodayScreen.tsx`): Greeting, Level/XP progress bar, dynamic SVG pillar rings, and Today's Focus hero card.
- **Chunk 4**: Daily Habit Checklists & Transformation Focus: Counter habits, low-energy mode, routine flow player trigger, and embedded progress widgets.

### Phase 3: Complex Execution Screens (Chunks 5–6)
- **Chunk 5**: Time Blocking 24h Visual Scheduler (`src/components/timeblocking/TimeBlockingView.tsx`): Planned vs actual visual timeline, slot cards, workload indicators, and Focus Session launcher (`FocusSessionModal.tsx`).
- **Chunk 6**: Future Learning Roadmap (`src/components/roadmap/FutureLearningView.tsx`): Milestone tree, subtopic hierarchies, priority tags, and study note integration.

### Phase 4: Growth Lab & Deep Modules (Chunks 7–8)
- **Chunk 7**: Skills Mind Map & Transformation Studio (`src/components/pillars/*`, `src/components/transformation/*`).
- **Chunk 8**: Workout Hub & progression lab (`src/components/workout/*`, `src/components/progression/*`).

### Phase 5: Reflect, Analytics & Sanctuaries (Chunks 9–10)
- **Chunk 9**: Reflect Screen & Review Wizard (`src/screens/ReflectScreen.tsx`, `src/components/reviews/*`, `src/components/habits/VirtueLedgerCard.tsx`).
- **Chunk 10**: Urge Surfing Wave Canvas & Visual Analytics (`src/screens/UrgeSurfingScreen.tsx`, `src/screens/StatsScreen.tsx`, `src/components/analytics/*`).

### Phase 6: Final Polish & Verification
- Cross-screen visual consistency audit, accessibility contrast verification, light/dark switching smoothness, full regression suite.

---

## 3. Approval Gate

No code changes to existing screens or components will occur until the user approves one of the three visual design explorations presented in the discovery audit.
