# BloomQuest — Changelog

**Document ID**: BQ-CANONICAL-CHANGELOG  
**Repository**: `mobinis/Self-care-and-life-changing-v3`  

All notable changes across sessions are recorded here.

---

## [Unreleased] - 2026-11-05
### Phase 6: Today Hybrid Redesign, Dual Reminder System & Android Packaging (BQ-025 Completed)
- **Today Page Hybrid Direction (`src/screens/TodayScreen.tsx`)**:
  - Implemented approved Hybrid direction balancing focused daily command centre, practical daily workspace, and restrained life-OS overview.
  - Added Greeting & Date lockup with active streak counter and low-energy mode indicator.
  - Added Daily Focus Hero card with 1-tap complete checkbox ($\ge 48 \times 48\text{px}$).
  - Added 5-button Quick Access navigation bar (Tasks, Time Block, Goals, Learn, Reminders).
  - Added Today's Agenda timeline with planned-vs-actual status (`1/4 Done`), duration tags, and direct check action.
  - Added Next Up reminder alert card linking directly to Adaptive Reminder Center.
  - Added progressive disclosure Daily Habits checklist (compact 4 items vs full expandable list with count +/- steppers).
  - Added Growth Snapshot with 3 key pillars (Learn, Build, Body) and progress bars.
  - Added Progression Lab Active Targets widget with 1-tap logging.
  - Added single primary ritual launcher ("Launch Mindful Routine Ritual (+30 XP)").
- **Dual Reminder System (Normal vs Intrusive) (`src/types/index.ts`, `src/components/reminders/*`)**:
  - Added `ReminderDeliveryMode = 'normal' | 'intrusive'` to `AdvancedReminder` schema.
  - Implemented in-place reminder editing (`editingReminderId`, `Edit3` button, dynamic form population, `updateAdvancedReminder`).
  - Added "How should this reminder alert you?" selector with Normal Mode (peaceful chime) and Intrusive Alarm (full-screen takeover with continuous tone & snooze).
  - Implemented `HighPriorityAlarmModal.tsx`: full-screen attention takeover with audio alarm, seconds elapsed stopwatch, snooze presets (5m, 15m, 30m, custom), and single-tap acknowledge & complete (+20 XP).
  - Implemented `'urgent'` audio chime in `src/utils/soundHaptics.ts` using dual triangle oscillators (880Hz / 1174.66Hz) with pulsating envelope and strong haptic pattern (`[60, 60, 60, 60, 100]`).
  - Safe migration in `storagePersistence.ts` defaulting legacy reminders to `'normal'` mode without data loss.
- **Automated Test Suite**:
  - Added `tests/bq-025-final-redesign-reminders.test.ts` covering delivery modes, safe migration, in-place editing, snooze calculations, and Today hybrid state models.
  - Verified 147/147 unit tests passing across 22 test suites (`npm run test`).
- **Build & Packaging**:
  - Verified `npm run build` and `compile_applet` passed cleanly.
  - Synced production web build into `android/app/src/main/assets/public/`.
  - Packaged 32.8 MB complete Android Studio project into `public/downloads/BloomQuest-Restored-Checkpoint-Android.zip`, `public/downloads/BloomQuest-App-Release.zip`, and `public/downloads/bloomquest-release.zip`.

## [Unreleased] - 2026-11-04
### Phase 1: Foundational Design System & Shell Overhaul Completed
- Configured warm sunlit botanical semantic tokens in `src/index.css` for primary Light theme (`--bg-canvas`: `#FAF6EF`, `--surface-card`: `#FFFFFF`, `--accent-sage`: `#4A6B53`, `--accent-amber`: `#D9822B`) and coordinated Dark alternative (`--bg-canvas`: `#161412`, `--surface-card`: `#231F1C`).
- Added `@custom-variant light` and `@custom-variant dark` in `src/index.css` for Tailwind CSS v4 support.
- Configured `isDarkMode: false` as default in `src/data/seedData.ts` to establish the warm light theme as the primary experience.
- Synchronized `light` and `dark` classes on `document.body` in `src/context/AppContext.tsx`.
- Updated `src/App.tsx` root container, toast notification, and `FullAppPinLock` to use semantic theme tokens.
- Overhauled `src/components/HeaderBar.tsx` with warm organic styling, high-contrast readable typography, level chip, coin badge, and >=44px touch targets.
- Overhauled `src/components/BottomNav.tsx` with grounded card styling, active pill highlights, and elevated center amber speed-dial FAB.
- Overhauled `src/components/ActionSheet.tsx` with warm card surfaces, styled action buttons, and clear category labels.
- Verified: 142/142 unit tests pass (`npm test`), 0 TypeScript lint errors (`npx tsc --noEmit`), dev server healthy on port 3000 (`HTTP 200 OK`).

### Phase 2: Today Screen Ecosystem Overhaul Completed (Chunks 3 & 4)
- Redesigned `ProgressRing` with warm botanical styling, clear percentage displays, and tactile click feedback.
- Redesigned `src/screens/TodayScreen.tsx` Greeting & Level/XP progress header, Low-Energy Mode toggle, and On-Device Copilot quick launch bar.
- Redesigned Today's Focus Card with critical anchor badge, streak flame, anchor description, and $\ge 48 \times 48\text{px}$ completion button.
- Redesigned Mindful Cue banner with warm amber badge styling and due time labels.
- Redesigned Pillar Equilibrium overview with SVG progress indicators and domain management link.
- Redesigned Progression Lab Active Targets Widget (`src/components/progression/TodayProgressCard.tsx`) with mini SVG progress rings and 1-tap logging.
- Redesigned Daily Habits Checklist with single-tap check boxes ($\ge 44 \times 44\text{px}$), count stepper controls (+/-), and Quick Add task launcher.
- Redesigned Primary Action ritual launcher button (`Launch Mindful Routine Ritual`).

### Phase 3: Time Blocking & Schedule Visual Engine Overhaul (Chunk 5)
- Redesigned `src/components/timeblocking/TimeBlockingView.tsx` header banner with warm botanical tokens and customizable block indicator.
- Redesigned Date Stepper controls with rapid jump to today and $\ge 36\text{px}$ navigation arrows.
- Redesigned View Mode Switcher (`Hourly Blocks`, `Calendar Views`, `Heatmap`) with active pill tabs.
- Redesigned 4-KPI metric strip (Focus Score, Completed Hours, Tasks Done, and Auto-Buffer B1 toggle).
- Redesigned Collapsible Active Hours Range Settings bar with custom start/end hour selectors and 30m/60m interval buttons.
- Redesigned Hourly Schedule rows with dynamic slot borders, active slot indicator, and empty slot drop target hints.
- Redesigned visual duration block bars with proportional timeline tracks (15m, 30m, 45m guides), color-coded fills, stretch chips (15m..90m), and live minute elapsed marker.
- Redesigned Task Pool / Brain Dump drawer with quick drop input and tap-to-schedule mobile slot selector.
- Redesigned Planned vs Actual Execution Inspector Modal (BQ-024) preserving the planned schedule immutability guarantee, side-by-side planned vs actual comparison cards, duration adjustment buttons, execution notes, and 7-outcome selector (`completed`, `overran`, `partly_done`, `replaced`, `blocked`, `postponed`, `abandoned`).
- Verified: Clean compilation with 0 TypeScript errors (`compile_applet`), 142/142 passing tests across 21 suites (`npm test`), dev server running healthy on port 3000 (`HTTP 200 OK`).

### Phase 4: Future Learning, Growth Hub, Reflection, Urge Surfing & Full Visual System (Chunks 6, 7, 8 & Final Polish)
- **Future Learning Roadmap (`src/components/roadmap/FutureLearningView.tsx`)**:
  - Restyled header with search bar, tag filters, and study dates calendar summary card.
  - Overhauled milestone cards, subtopic lists, prerequisite badges, status pills, and notes with warm botanical tokens.
  - Maintained 100% preservation of all learning goal hierarchies, target deadlines, and progress bars.
- **Growth & Learning Hub (`src/screens/GrowthScreen.tsx`)**:
  - Overhauled 9-tab segmented navigation bar (Looks & Life, Skills Tree, Body, Roadmap, Lab, Recall, Library, Exploration, Compounding) with smooth horizontal scrolling and active pills.
  - Modernized the 3-way view switcher bar (Tree, List, Solar Orbit) and quick-switch action cards.
- **Reflection & Mindfulness Sanctuary (`src/screens/ReflectScreen.tsx`)**:
  - Overhauled 7-tab sub-navigation bar (Journal & Mood, Reviews, Virtues, Recall, Kindness, Styles & Tags, Safeguards).
  - Modernized 5-level Daily Mood check-in cards with expressive emoji reactions and active highlight borders.
  - Restyled Kindness & Empathy tracker with counter steppers and gratitude logs.
  - Polished Journal editor with rich text prompt shortcuts and somatic reflection cards.
- **Clinical Urge Surfing Protocol (`src/screens/UrgeSurfingScreen.tsx`)**:
  - Elevated sine wave timer card with warm ivory parchment canvas, amber clock readout, and box breathing guide.
  - Restyled pre/post-intensity sliders, interoceptive somatic sensation chips, DBT context tags, and wave reflection inputs.
  ### Phase 5: Final Polish, Header Redesign, Orbital Mind Map Repairs & APK Delivery (Completed)
- **Context-Aware HeaderBar Overhaul (`src/components/HeaderBar.tsx`)**:
  - Eliminated cramped header layout across 360px–412px viewports.
  - Split header behavior into Today Home Mode (full brand lockup, level badge, streak, coins, notifications, theme toggle, options) and Non-Today Mode (back button to Home, screen icon, title, subtitle, and contextual screen utilities).
  - Removed redundant `+` action button from header since center speed-dial FAB already serves universal quick creation.
  - Removed duplicate stacked title banners in Time Blocking and Growth Hub screens.
- **Orbital Mind Map Repairs (`src/components/pillars/GlobalMindMapTree.tsx`)**:
  - Renamed center node from legacy "SelfCare Hero OS" to "BloomQuest" with `🪷` lotus glyph.
  - Solved inter-pillar node collisions by implementing alternating dual-ring radial bands (275px inner / 360px outer) and bounded angular sector allocation ($\pm 18^\circ$).
  - Implemented focused single-pillar galaxy mode: selecting any individual pillar centers the pillar and distributes child skill nodes in an even $360^\circ$ circle.
  - Added theme-adaptive SVG label pills with rounded glass backgrounds (`<rect rx={8} ...>`), fixing illegible light-theme node text.
  - Fixed mobile responsive controls so zoom and view buttons wrap properly without clipping.
- **Verified Deliverables & Packaging**:
  - Removed third-party Catbox links from `src/components/modals/ApkExportModal.tsx`.
  - Linked direct device download buttons to verified local endpoints:
    - `/downloads/BloomQuest-Restored-Checkpoint-Android.zip` (6.0 MB, complete Capacitor Android project + synced assets)
    - `/downloads/BloomQuest-App-Release.zip` (18.9 MB, production web app distribution)
  - Synced production web build into `android/app/src/main/assets/public/` for Capacitor Android release.
- **Verification**:
  - `bun x tsc --noEmit`: 0 errors
  - `npm test`: 142/142 unit tests passing across 21 test suites
  - `npm run build`: Succeeded with PWA service worker precache
  - Playwright visual inspection: Verified on Today, Time Blocking, Growth Lab, and Orbital Mind Map across light and dark themes.
- **Global Mind Map Visualizer (`src/components/pillars/GlobalMindMapTree.tsx`)**:
  - Styled radial solar canvas wrapper with warm light ivory parchment support (`light:bg-[#FAF6EF]`) and coordinated dark mode.
  - Enhanced concentric mastery ring legend and zoom/pan controls.
- **Application Shell & Metadata Polish**:
  - Synchronized `index.html` body background to warm ivory `#FAF6EF` and theme color to botanical sage `#4A6B53` for zero-flicker loading.
  - Updated `metadata.json` to reflect offline mindful companion identity.
- **System Verification**:
  - Clean build verification with `compile_applet` passed.
  - `npm test`: 142/142 tests passing across 21 test suites.
  - TypeScript check (`npx tsc --noEmit`): 0 errors.
  - Dev server running healthy on port 3000 (`HTTP 200 OK`).
