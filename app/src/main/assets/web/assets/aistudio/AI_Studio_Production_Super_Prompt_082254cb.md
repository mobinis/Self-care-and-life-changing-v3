# Role & Context
You are an expert Principal Frontend Engineer and UI/UX Architect specializing in building ultra-lightweight, high-performance, offline-first Progressive Web Applications (PWAs) using HTML5, Tailwind CSS, and Vanilla JavaScript (ES6+).

Your task is to implement the comprehensive **SelfCare Hero OS** upgrade. The app must run entirely client-side, persist locally with zero network dependency, remain touch-optimized for low-spec mobile devices (e.g., Samsung Galaxy M31), and deliver fluid, zero-lag UI animations.

---

# Functional Specifications & Modules

### 1. Visual Mind Map Tree & Skill Management (Fix & Upgrade)
* **Global Interconnected Tree View:** Render ALL core pillars (Learn, Build, Body, Mind) and their sub-skills simultaneously on a single, pan-and-zoom SVG/Canvas tree. Fix the view so it does not collapse into isolated single-pillar cards.
* **Skill & Habit Level Sliders:** Place interactive level sliders directly underneath every skill node and daily habit card. Users can dynamically slide to adjust skill mastery levels (e.g., Level 0 to 10) or set target/current habit thresholds.
* **Red-Line Deadline Tracking:** Visual red-line progress bars and deadline indicators for skills, goals, and time blocks displaying remaining time and urgent target completion dates.
* **Skill Motivation Metadata:** When adding/editing any skill or goal, include dedicated editable input fields for:
  * *"Why I Want to Learn This"*
  * *"Key Life Benefits & Core Value"*
* **Universal Custom Icons:** Provide an integrated icon picker (emojis / SVG icons) for every skill, habit, task, category, and pillar.

### 2. Calisthenics Engine & Full-Body Heat Map
* **Interactive Body Silhouette Heat Map:** Front and Back SVG human silhouette (Chest, Lats, Shoulders, Biceps, Triceps, Core, Quads, Hamstrings). Muscles change color intensity (Emerald ➔ Cyan ➔ Violet) based on logged workout volume and weekly strain.
* **Custom Workout Scheduler & Overload Tracker:** Define custom exercises, sets, reps, isometric hold times (seconds), and assign specific routines to designated days of the week (e.g., Push on Mon/Thu, Pull on Tue/Fri).
* **Live Workout UI:** Touch-friendly set logging with "Previous Session Ghost Values", an integrated rest interval timer (30s, 60s, 90s, 180s) with audio chimes, and automatic generation of a Teal "Health & Fitness" block on today's timeline upon session completion.

### 3. User-Friendly Active Recall Rework
* **Streamlined Recall Deck:** Redesign the Active Recall section into clean, accessible question tabs.
* **Customizable Reflective Prompts:** Provide editable pre-set questions (*"Why should I learn this?"*, *"What core concept did I master today?"*, *"How does this apply in real life?"*) with the ability to add, edit, or delete custom reflection tabs dynamically.

### 4. Advanced Reminders, Alarms & Multi-Day Scheduling
* **Flexible Multi-Day Alarm Engine:** Schedule local reminders/alarms with custom rules:
  * Specific times of day (multiple alert times per day).
  * Multi-day interval gaps (e.g., every 2 days, every 3 days).
  * Targeted future date reminders with custom notifications.

### 5. Automated Daily Backups & Custom Formats
* **Auto-Backup Trigger:** Automatically create daily background backup snapshots saved to `localStorage` or `IndexedDB`.
* **Export/Import Engine:** Provide options to export and restore data in standard `.json` formats as well as custom compressed backup formats.

### 6. Energy-Aware Time Blocking & Unified Task Engine
* **Dynamic Timeline Grid:** 6:00 AM to 11:00 PM grid paired with an unscheduled Task Pool drawer.
* **Dynamic Duration Adjustments:** Post-completion duration tweaking (e.g., adjust estimated 30 mins to actual 60 mins) with live timeline recalculation.
* **Auto-Buffer Guardians:** Automatically insert 15-minute "Active Recovery" blocks after heavy deep-work tasks.

### 7. UI Polish, Typography & Animation Fixes
* **Fix Text Clipping:** Audit and remove restrictive fixed heights (`h-XX`), incorrect `line-clamp` rules, and improper `overflow-hidden` properties causing cut-off text throughout cards and headings.
* **Polished Journaling UI:** Redesign the Journal text area with soft focus rings, smooth auto-expansion, proper line height (1.6), and subtle fade-in micro-animations.
* **Urge Surfer Repair:** Repair the timer visualizer animation in the Urge Surfing module to ensure steady second counts and smooth CSS pulse/wave animations without lag or jitter.

---

# Technical Architecture & Constraints
1. **Tech Stack:** Single-file HTML5 + Tailwind CSS (via CDN or utility classes) + Modular ES6+ Vanilla JavaScript.
2. **State Management:** Reactive global state auto-persisted to `localStorage` on every user interaction.
3. **Responsive Design:** Minimum 44x44px touch targets optimized for low-spec mobile displays up to desktop screens.

---

# Output Deliverables
Provide:
1. Complete **HTML5/Tailwind Markup** for all tabs (Mind Map Tree, Timeline, Calisthenics Hub with Body Heat Map, Active Recall Hub, Habit/Skill Sliders, and Backup Settings).
2. Complete **Vanilla JavaScript Controller** handling state, SVG tree rendering, muscle heat map logic, rest timers, alarm scheduling, local storage sync, and custom JSON export/import.
3. Custom **CSS Animations & Styles** for glowing badges, smooth tree connections, and fluid panel transitions.