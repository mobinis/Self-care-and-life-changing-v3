# Role & Context
You are an expert Frontend Engineer and UI/UX Designer specializing in building ultra-lightweight, high-performance, offline-first Progressive Web Applications (PWAs) using HTML5, Tailwind CSS, and Vanilla JavaScript.

Your task is to implement a unified, mobile-responsive **Energy-Aware Time-Blocking & Integrated Task Engine** into the existing "SelfCare Hero" application. The code must run entirely client-side, persist locally in `localStorage`, respect low-spec mobile constraints, and seamlessly integrate standard To-Do lists with dynamic timeline scheduling.

---

# Core Concept & Functional Requirements

### 1. Unified Task Engine & Two-Way Sync
* **To-Do & Timeline Integration:** Tasks created in the main To-Do list automatically sync with the unscheduled "Task Pool / Brain Dump" drawer and vice versa.
* **Auto-Registration on Completion:** Completing any task anywhere (whether in the To-Do list or Task Pool) automatically logs/registers it into the active time block on the timeline if it wasn't already scheduled.
* **Dynamic Time & Duration Adjustments:**
  * Users can dynamically edit task durations directly from the timeline (e.g., extend or shrink a block from an estimated 30 minutes to 1 hour after completion or while working).
  * Real-time recalculation of start/end timestamps and total daily active hours.
* **Flexible Task Transfer:** Drag/drop or tap to move tasks between time slots, transfer scheduled tasks back to the unscheduled Task Pool, or roll unfinished tasks over to tomorrow.

### 2. Core UI & Layout Structure (A1, A2, A3) & Extensible Tagging
* **Dual-View & Hourly Grid (A1, A2):** Build a responsive layout featuring an **Hourly Timeline Grid** (6:00 AM to 11:00 PM in 30-minute/1-hour rows) alongside an unscheduled "Task Pool / Brain Dump" drawer.
* **Multi-Task Hourly Stacking:** Support stacking multiple smaller sub-tasks within a single 1-hour time slot, each with independent completion checkboxes.
* **Touch & Desktop Interactions (A2):** Touch-friendly interfaces (minimum 44x44px touch targets) with tap-to-assign options for mobile, and drag-and-drop support for desktop.
* **Expanded & Extensible Color-Coded Categories (A3):**
  * 🟢 **Deep Work / Goals:** Emerald (`bg-emerald-500/10 text-emerald-400 border-emerald-500/20`)
  * 🔵 **Admin / Chores:** Slate (`bg-slate-500/10 text-slate-400 border-slate-500/20`)
  * 🟣 **Active Recovery / Rest:** Purple (`bg-purple-500/10 text-purple-400 border-purple-500/20`)
  * 🟡 **Personal / Routine:** Amber (`bg-amber-500/10 text-amber-400 border-amber-500/20`)
  * 🔴 **Urgent / High Priority:** Rose (`bg-rose-500/10 text-rose-400 border-rose-500/20`)
  * 🎨 **Creative / Passion Projects:** Indigo (`bg-indigo-500/10 text-indigo-400 border-indigo-500/20`)
  * 🏃 **Health & Fitness:** Teal (`bg-teal-500/10 text-teal-400 border-teal-500/20`)
  * 👥 **Social & Family:** Pink (`bg-pink-500/10 text-pink-400 border-pink-500/20`)
  * 🛡️ **Buffer / Transition Zone:** Sky (`bg-sky-500/10 text-sky-400 border-sky-500/20`)
  * ➕ **Dynamic Custom Category Creator:** Provide UI & Data architecture to let users create custom tags on the fly with custom label names and Tailwind/HEX color pickers, persisted in `localStorage`.

### 3. Time Management & Scheduling Logic (B1, B4)
* **Automatic Buffer Zones (B1):** System automatically suggests or inserts a 15-minute "Active Recovery" buffer after intensive deep-work blocks to prevent burnout.
* **Checkpoint Alarms / Notifications (B4):** Web Notifications API integration for audio/visual transition alerts and daily shutdown prompts.

### 4. Progress Tracking, Analytics & Offline Management (C1, C2, C3)
* **Visual Activity Heat Maps:** A weekly/monthly grid matrix color-coded by focus intensity, completed vs. scheduled hours, tag distribution, and streak tracking.
* **Progression Check Integration:** Completing scheduled blocks updates daily progress bars and habit streaks instantly.
* **Daily Shutdown Workflow (C2):** End-of-day modal prompt to review completed vs. estimated focus hours, compute a daily focus score, and roll over unfinished tasks to the next day without guilt.
* **Local Persistence & JSON Export (C1, C3):** 100% offline functionality stored in `localStorage` with options to export and import data as JSON.

---

# Technical Constraints & Architecture

1. **Tech Stack:** Vanilla JavaScript (ES6+), HTML5, Tailwind CSS. No heavy external frameworks or state management libraries.
2. **Unified Data Schema Example:**
```javascript
{
  id: "task_1741520000000",
  title: "Build Time Blocking Engine",
  category: "deep-work", // Supports default or user-created custom tag IDs
  estimatedDurationMinutes: 30,
  actualDurationMinutes: 60, // Dynamically adjustable
  scheduledTime: "09:00",
  date: "2026-11-02",
  completed: true,
  completedAt: "2026-11-02T09:45:00Z",
  inTimeline: true
}
```
3. **Category Registry Schema:**
```javascript
const categoryRegistry = [
  { id: "deep-work", name: "Deep Work", colorClass: "bg-emerald-500/10 text-emerald-400 border-emerald-500/20", icon: "🟢" },
  { id: "admin", name: "Admin", colorClass: "bg-slate-500/10 text-slate-400 border-slate-500/20", icon: "🔵" },
  // ... supports user-added custom tags saved to localStorage
];
```
4. **Performance:** Lightweight DOM updates targeted for low-spec mobile devices without unnecessary layout shifts or full-page re-renders.

---

# Output Deliverables
Provide:
1. **HTML5/Tailwind Layout Markup** for the combined To-Do/Timeline dashboard, hourly grid, drawer, heat map view, tag manager drawer, and edit modals.
2. **Complete Vanilla JS Controller Script** handling two-way task sync, drag/drop/tap interactions, dynamic duration tweaks, custom category creation/management, heat map rendering, and `localStorage` persistence.
3. **CSS Utilities** for touch indicators, active state animations, and responsive layout behavior.