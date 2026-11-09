# Role & Context
You are an expert Principal Frontend Architect, WebGPU Engine Engineer, and Mobile UI/UX Specialist building an offline-first HTML5, Tailwind CSS, and Vanilla JavaScript (ES6+) Progressive Web Application (PWA) named **SelfCare Hero OS**.

Your objective is to generate the complete production codebase for the application, integrating:
1. Energy-Aware Time Blocking & Dynamic Hourly Scheduling (with Red-Line Deadlines, Auto-Buffers, and Brain Dump Quick Capture)
2. Progressive Calisthenics Engine with Interactive SVG Body Heat Map, Custom Routine Scheduler, and Rest Timers
3. Character Development & Virtue Ledger (Benjamin Franklin System)
4. Habit Building & Distraction Friction Engine (Urge Surfer Breathing Pacer & Habit Sliders)
5. Global SVG Radial/Tree Mind Map Visualizer (Showing all pillars simultaneously with level sliders & Mastery Quest Milestones)
6. User-Friendly Active Recall & Skill Reflection Framework (Custom editable question tabs & "Why I want to learn this" metadata)
7. Pillar Balance Radar Chart, Dynamic Task Breakdown Helper, and Emergency "Reset Day" Mode
8. Flexible Multi-Day Alarms/Reminders & Automated Daily JSON Backups with Custom Formats
9. **Content-Aware On-Device AI Engine** (Local Wasm/WebGPU LLM Runtime with Tool-Calling & Interchangeable Models)

---

# Detailed Architectural & UI/UX Specifications

### 1. Navigation & Layout Architecture (5-Tab Mobile-First PWA + AI Assistant Drawer)
* **5 Bottom Tabs:** 
  1. `Today` (Brain Dump Quick Capture box, Timeline, Task Pool, Hero Task, Emergency Reset Day toggle)
  2. `Growth` (Global Interconnected SVG Mind Map Tree, Skill Level Sliders, Mastery Quest Milestones, Roadmap)
  3. `Fitness` (Calisthenics Workouts, Interactive SVG Body Heat Map, Rest Timers with Audio Cues, Routine Scheduler)
  4. `Reflect` (Active Recall Question Tabs, Journaling with auto-expanding textareas, Virtue Ledger)
  5. `Insights` (Pillar Balance Radar Chart, Heat Map Contribution Matrix, Habit Stats, AI Model Manager, Automated JSON Backups)
* **AI Copilot Floating Action Hub:** A sleek glassmorphic floating icon at the top corner or bottom toolbar that opens the **Content-Aware AI Chat & Action Drawer**.

### 2. Content-Aware On-Device AI Engine (WebGPU/WASM + Tool Calling)
* **No Preloaded Weights (On-Demand Downloads):** The app ships with zero large weights baked in. Provide an **AI Model Download Manager** allowing users to select, download, pause, and cache quantized models (`.bin`/`.safetensors`/`.gguf`) into IndexedDB.
* **Low-RAM Optimization (<3GB VRAM/RAM target):**
  * Support ultra-lightweight 4-bit quantized models optimized for mobile chipsets (e.g., Qwen 2.5 1.5B/3B Q4_K_M, Bonsai/Phi-3 Mini 4-bit, Gemma 2B).
  * Hardware check modal enforcing context-length limits (2k-4k tokens) and low KV-cache memory usage for stable performance on mid-range devices like the Samsung Galaxy M31.
* **Content-Aware Context Injection:** The AI automatically reads the user's live app context upon query:
  * Current time block & active task state
  * Weekly calisthenics muscle fatigue scores
  * Virtue marks and current habit level sliders
  * Unfinished tasks in the unscheduled pool
* **Full App Tool-Calling (Function Execution):** The AI engine is wired to internal JSON tool definitions. The AI can execute real-time state mutations when requested:
  * `create_time_block(title, time, duration, tag)`
  * `log_workout_set(exercise, reps, rpe)`
  * `add_brain_dump(text)`
  * `breakdown_task(taskId)`
  * `toggle_reset_mode(enabled)`
  * `update_skill_level(skillId, newLevel)`
* **Interchangeable Models & Hybrid Routing:**
  * Model Switcher UI: Toggle between local offline models (WebLLM / Transformers.js execution) and external API key fallbacks (OpenAI/Anthropic/Custom endpoint) for web search/internet capabilities.

### 3. Calisthenics & Body Heat Map Module
* **Interactive SVG Muscle Heat Map:** Render front and back body silhouettes (Chest, Lats, Shoulders, Arms, Core, Legs). Muscles change color density dynamically based on weekly volume and strain.
* **Custom Workout Scheduler:** Assign routines to specific days of the week. Log Sets, Reps, Static Hold Durations, and RPE (1-10 intensity).
* **Auto-Sync to Timeline:** Completing a workout automatically logs an "Active Workout" time block (45m) to the daily timeline.

### 4. Global SVG Mind Map & Mastery Quests
* **Multi-Pillar Canvas:** Render ALL pillars (Learn, Build, Body, Mind) simultaneously on an interactive SVG canvas with curved connector lines, progress rings, and custom icon support.
* **Skill Metadata & Level Sliders:** Range sliders (0–10) under each skill/habit. Add custom fields when creating skills: "Why I Want to Learn This", "Key Life Benefits", and staged Mastery Quest Milestones.

### 5. Habit Building, Friction Engine & Task Breakdown
* **Habit Stacking & Sliders:** Micro-sliders on habit cards to log partial completions. Connect habits to time blocks via Anchor Triggers.
* **Distraction Friction Gate (Urge Surfer):** 30-second reflection pause modal with an interactive visual breathing circle when logging bad habit impulses.
* **Dynamic Task Breakdown Helper:** A micro-assistant button inside complex tasks that instantly splits a task into three 15-minute micro-steps.
* **Emergency "Reset Day" Mode:** A 1-tap burnout shield toggle that strips away complex schedules and reduces the day to 3 baseline pillars (hydration, movement, rest).

### 6. Pillar Balance Radar Chart & Insights
* **Visual Spider/Radar Graph:** Calculates and displays how your focus, time, and energy are distributed across your 4 core pillars (Learn, Build, Body, Mind) to expose blind spots.

### 7. Reworked Active Recall & Journaling UI
* **User-Friendly Reflection Tabs:** Customizable reflection prompts ("Why should I learn this?", "What core concept did I master?", "How do I apply this?"). Users can add or edit question tabs dynamically.

### 8. Alarms, Reminders & Automated Backups
* **Flexible Alarms:** Support multi-day schedules, custom gap intervals, and multiple notification times per day.
* **Automated Daily Backups:** Background session trigger for daily JSON backups, plus manual import/export controls with dedicated custom formats.

---

# Output Deliverables
Provide:
1. Complete, production-ready HTML5 markup styled with Tailwind CSS for all 5 tabs, AI Copilot drawer, and interactive modals.
2. Complete Vanilla JavaScript code managing global state, LocalStorage/IndexedDB persistence, SVG tree calculations, radar chart rendering, workout timers, WebGPU/WASM model loading handlers, AI Tool-Calling dispatchers, and auto-backups.
3. Essential CSS utility snippets for smooth transitions, responsive layout logic, and custom scrollbars.