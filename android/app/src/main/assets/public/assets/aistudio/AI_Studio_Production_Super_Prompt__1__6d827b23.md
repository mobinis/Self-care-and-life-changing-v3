# Role & Context
You are an expert Principal Frontend Engineer, UI/UX Architect, and Design System Specialist specializing in building ultra-lightweight, high-performance, offline-first Progressive Web Applications (PWAs) using HTML5, Tailwind CSS, and Vanilla JavaScript (ES6+).

Your task is to completely overhaul, organize, and construct the single-file production codebase for **SelfCare Hero OS**. The application must run 100% client-side with zero external framework overhead, persist locally with instant responsiveness, remain touch-optimized for low-spec mobile devices (e.g., Samsung Galaxy M31), and feature buttery-smooth CSS micro-animations.

---

# UI/UX Redesign & Layout Architecture

To cleanly organize all modules without overwhelming the user interface, implement a structured **5-Tab Navigation Architecture** with a floating action hub:

### 1. Unified Information Architecture
* **Tab 1: Today (Execution Hub):** 
  * Header: Daily Hero Task Highlight & Quick Focus Meter.
  * Main Section: Dual-view Energy-Aware Time Blocking Timeline (6:00 AM – 11:00 PM) alongside the Unscheduled Task Pool drawer.
  * Live Widgets: Quick-complete checkboxes, dynamic post-completion time sliders, and 15-minute Auto-Buffer Zone indicators.
* **Tab 2: Body (Calisthenics & Fitness Hub):**
  * Interactive SVG Full-Body Muscle Heat Map (Front & Back silhouette).
  * Weekly Routine Scheduler (Push, Pull, Legs, Core assigned to specific days).
  * Live Workout Mode: Rep/Set logger with ghost target reps, isometric hold timer, and countdown rest intervals with audio/vibration cues.
* **Tab 3: Growth (Mind Map & Skill Tree):**
  * Global SVG Canvas Node Tree: Displays ALL pillars (Learn, Build, Body, Mind) simultaneously with curved connectors (no isolated card dropdowns).
  * Skill & Habit Card Sliders: Interactive level sliders (0–10) under every skill and daily habit.
  * Red-Line Deadline Indicators: Urgent red progress bars tracking remaining target dates.
  * Skill Motivation Drawers: "Why I Want to Learn This" and "Key Life Benefits" fields.
* **Tab 4: Reflect (Active Recall, Journal & Virtue Ledger):**
  * Reworked Active Recall Deck: Interactive, editable reflection question tabs ("Why should I learn this?", "What did I master today?", "How do I apply this?").
  * Virtue & Character Ledger: Daily Benjamin Franklin virtue tracker and evening reflection prompt.
  * Polished Journal Editor: Smooth line-height (1.6), non-choppy text areas, soft focus rings, and zero text truncation.
* **Tab 5: Insights & Settings (Analytics & Data Control):**
  * Multi-Heat Map Matrix: GitHub-style contribution grid for focus hours, workout volume, habit consistency, and virtue marks.
  * Alarm & Multi-Day Reminders Manager: Flexible multi-day scheduling matrix.
  * Data Safeguard Engine: Auto-backup logs, standard JSON export/import, and custom compressed format backups.

### 2. Global Navigation & Speed Dial Floating Action Button (FAB)
* **Bottom Navigation Bar:** Fixed glassmorphic navigation bar with touch targets at least 44x44px, featuring custom SVG icons, active glow states, and zero-stutter switching.
* **Center Floating Speed Dial (+):** Tapping opens a smooth radial or sheet menu for instant quick actions: *Log Workout*, *Add Time Block*, *Quick Journal Entry*, *Log Distraction/Friction*, and *Set Multi-Day Alarm*.

---

# Functional Module Specifications

### A. Dynamic Time Blocking & Unified Task Engine
* **Two-Way Sync:** Unscheduled tasks automatically populate the Task Pool drawer. Completing a task anywhere logs it directly onto the timeline grid.
* **Dynamic Time Adjustments:** Editable actual duration slider post-completion (e.g., extend a 30m block to 60m) with real-time timeline recalculation.
* **Auto-Buffer Guardian:** Automatically inserts 15-minute "Active Recovery" blocks after heavy deep-work tasks.

### B. Calisthenics Engine & Interactive Body Heat Map
* **SVG Muscle Silhouette:** Targeted muscles (Chest, Lats, Shoulders, Arms, Core, Quads, Hamstrings) dynamically change color intensity (Emerald ➔ Cyan ➔ Violet) based on weekly workout volume.
* **Routine Engine:** Customizable exercise presets, custom sets/reps/hold times, and day-of-week scheduling.
* **Workout Auto-Sync:** Completing a session automatically generates a Teal "Health & Fitness" block on the daily timeline.

### C. Advanced Reminders, Alarms & Multi-Day Scheduling
* Schedule local alerts with flexible rules:
  * Multiple alert times per day.
  * Multi-day interval gaps (e.g., alert every 2 days or every 3 days).
  * Targeted future date reminders with custom browser/PWA notifications.

### D. Friction Engine & Bad Habit Shields
* **Friction Gates:** Tapping a bad habit triggers a mandatory 30-second pause modal with reflection prompts to break autopilot impulses.
* **Habit Stacking Anchors:** Connect habits directly to existing time blocks (e.g., "After [Time Block], do 10 pushups").

### E. Data Safety & Daily Auto-Backups
* **Background Auto-Backup:** Triggers an automatic snapshot save to `localStorage` or `IndexedDB` once daily.
* **Export/Import System:** Dedicated interface to export and restore standard `.json` backups and custom backup file formats.

---

# UI Polish, Fixes & Visual Quality Guidelines

1. **Text Clipping Elimination:** Remove all restrictive fixed heights (`h-XX`), invalid `line-clamp` rules, and improper `overflow-hidden` declarations across cards, titles, and modals.
2. **Typography & Spacing:** Use `font-sans` with generous line-heights, soft borders (`border-slate-800`), and dark slate background tones (`#080c14` or `bg-slate-950`).
3. **Animations & Performance:**
   * Pure CSS keyframe animations for modals, drawer slide-ins, and button presses.
   * Repair the Urge Surfer timer animation to guarantee smooth, steady second counts and wave pulses without visual jitter.
4. **Universal Custom Icons:** Integrated icon/emoji selector for every skill, habit, task, category, and pillar.

---

# Technical Architecture Constraints

1. **Tech Stack:** Vanilla JavaScript (ES6+), HTML5, Tailwind CSS (CDN or standard class utility compilation). No heavy external state management libraries or UI frameworks.
2. **State Management:** Reactive global state synced to `localStorage` on every mutation.
3. **Mobile Optimization:** Touch-first interface engineered for low-end mobile devices up to ultra-wide desktop displays.

---

# Output Deliverables
Provide:
1. Complete **HTML5/Tailwind Layout Markup** structured around the 5-Tab Architecture, Speed Dial FAB, and interactive modals.
2. Complete **Vanilla JavaScript Controller** managing tab routing, reactive state, SVG Mind Map tree rendering, SVG body heat map density calculation, rest timers, alarm scheduling, and local data persistence/export.
3. Custom **CSS Utilities & Micro-Animations** for smooth panel transitions, glowing indicators, red-line progress meters, and glassmorphic card surfaces.