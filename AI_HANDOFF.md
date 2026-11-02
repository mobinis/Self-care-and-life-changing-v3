# SelfCare Hero OS (BloomQuest) — AI Development Handoff & Continuation Guide

> **Repository**: mobinis/Self-care-and-life-changing-  
> **App Name**: SelfCare Hero OS / BloomQuest  
> **Framework & Architecture**: React 19 + TypeScript 5 + Vite 6 Single Page Application (SPA), styled with Tailwind CSS and the "Sage Sanctuary" design system. Also includes a 100% standalone, zero-framework production single-file PWA deliverable at `/public/selfcare-hero-os.html`.  
> **Primary Build Constraints**: 100% offline-first. No external CDN links, no external fonts/images, no backend requirements. All state persists in `localStorage` (`"sch5"`, schema v13/v19) with backward-compatible migrations.  
> **Target Format**: Offline Web PWA + Android APK bundled via Capacitor 6 & GitHub Actions workflow (`.github/workflows/build-apk.yml`).

---

## 1. Master Copy-Paste Prompt for New Sessions or Another Account

*Copy and paste the exact block below into the first prompt of any new AI Studio session or new account with only this GitHub repo as context:*

```markdown
You are an expert Principal Frontend Architect and Mobile UI/UX Specialist polishing the EXISTING codebase for SelfCare Hero OS (BloomQuest).

PROJECT CONTEXT & REPOSITORY SETUP:
- APP: React 19 + TypeScript + Vite + Tailwind CSS. Runs 100% client-side, offline-first.
- PERSISTENCE: Single localStorage state engine ("sch5" / "bloomquest_state_v19") with migration guards.
- ANDROID APK: Packaged via Capacitor 6 and GitHub Actions (.github/workflows/build-apk.yml). `npm run build` must always compile cleanly to `dist` without TypeScript errors (`tsc --noEmit`).
- STANDALONE DELIVERABLE: `/public/selfcare-hero-os.html` is a standalone single-file production PWA containing the complete 5-tab architecture. Keep both the React app and this file in sync.

GOLDEN RULES:
1. Work slowly, carefully, and modularly. Never delete or rewrite unrelated files.
2. 100% Offline: No external CDNs, no external web fonts or scripts. Everything must be local.
3. Touch targets >= 44x44px. No text clipping, no overflow-hidden truncating content.
4. Before concluding any turn, run `tsc --noEmit` and verify `compile_applet` succeeds with 0 errors.

Please inspect AI_HANDOFF.md and HANDOFF.md, read the "Audit of Half-Assed / Leftover Features", and continue implementing the next item ONE AT A TIME.
```

---

## 2. Chunk 1: What Has Been Done & Verified (100% Production Ready)

| Module / Feature | Location in Codebase | Implementation Details | Verification Status |
| :--- | :--- | :--- | :--- |
| **5-Tab Navigation Architecture** | `src/components/BottomNav.tsx`, `src/App.tsx` | Glassmorphic bottom navigation with >=44px touch targets, active glow states, and zero-stutter switching across Today, Growth, Reflect, Insights, plus center Speed Dial FAB (+). | **Verified** |
| **Body Section Relocated to Growth Hub** | `src/screens/GrowthScreen.tsx` | Integrated `💪 Body & Calisthenics` directly into Growth Hub alongside `🌳 Skills Tree`, `🎯 Roadmap`, `🧪 Lab`, `🧠 Recall`, and `📚 Library`. Speed Dial & bottom nav deep-link directly into it. | **Verified** |
| **Realistic & Lean Calisthenics Body Silhouette** | `src/components/workout/BodyMuscleHeatmap.tsx`, `/public/selfcare-hero-os.html` | High-fidelity anatomical SVGs for Anterior & Posterior profiles. Sculpted capped deltoids, clavicles, dual pectoralis plates with sternal gap, peaked biceps, forearm flexors, 6-pack rectus abdominis with tendinous intersections, external obliques with Apollo V-cut lines, serratus anterior "boxer ribs", teardrop quads (*vastus medialis*), trapezius diamond, lat wings V-taper, triceps horseshoe, and glute/hamstring definition. Dynamic 7-day strain color mapping (Fresh `#202824` ➔ Emerald ➔ Cyan ➔ Violet ➔ Gold on selection). | **Verified** |
| **Energy-Aware Time Blocking & Hourly Stacking** | `src/components/timeblocking/TimeBlockingView.tsx`, `src/utils/timeBlockingEngine.ts` | Hourly rows (06:00 to 23:00) with customizable day timeline hours (04:00 to 02:00), 30m/60m increments, visual proportional block duration bars, live "Now" red progress tracker, dynamic duration adjusters, and 15m Auto-Buffer indicators. | **Verified** |
| **Brain Dump Quick Capture & Task Breakdown Helper** | `src/screens/TodayScreen.tsx`, `/public/selfcare-hero-os.html` | Quick input to capture thoughts to Unscheduled Task Pool with a 1-tap `⚡ 3x 15m` breakdown helper that instantly splits complex tasks into three 15-minute micro-actions. | **Verified** |
| **Emergency "Reset Day" Mode** | `src/screens/TodayScreen.tsx`, `/public/selfcare-hero-os.html` | 1-tap burnout shield toggle in header that simplifies schedule to 3 baseline pillars (hydration, movement, and rest). | **Verified** |
| **Benjamin Franklin 13-Virtue Ledger** | `src/components/habits/VirtueLedgerCard.tsx`, `src/screens/ReflectScreen.tsx` | Complete 13 Franklin virtues (Temperance, Silence, Order, Resolution, Frugality, Industry, Sincerity, Justice, Moderation, Cleanliness, Tranquility, Chastity, Humility) with daily completion checks and evening self-examination prompt. | **Verified** |
| **Active Recall Deck with Custom Tabs** | `src/components/reading/ActiveRecallDeck.tsx`, `src/screens/ReflectScreen.tsx` | Editable reflection tabs ("Why should I learn this?", "What did I master today?", "How do I apply this?", + custom prompt creation) with 3-tier mastery ratings (*Struggled*, *Solid*, *Mastered*). | **Verified** |
| **Pillar Balance Radar Chart** | `src/components/analytics/PillarBalanceRadarChart.tsx`, `src/screens/StatsScreen.tsx` | Interactive SVG spider/radar graph calculating live energy distribution across Learn, Build, Body, and Mind from actual user logs to expose lifestyle blind spots. | **Verified** |
| **28-Day Multi-Heatmap Contribution Matrix** | `src/components/analytics/MultiHeatMapMatrix.tsx`, `src/screens/StatsScreen.tsx` | GitHub-style 28-day matrix toggleable across Focus Hours, Calisthenics Volume, and Virtue Marks. | **Verified** |
| **Urge Surfer 60fps Canvas Fix** | `src/screens/UrgeSurfingScreen.tsx` | Decoupled animation loop from second state using `secondsRef` to eliminate the 1-second phase reset and jitter. | **Verified** |
| **Multi-Day Alarm Engine & Auto Backups** | `src/components/reminders/MultiDayAlarmManager.tsx`, `src/screens/StatsScreen.tsx` | Flexible multi-time, interval day gaps (every 2, 3, or N days), target future dates, and automated JSON backups with strict `CONFIRM` restore guard. | **Verified** |
| **Standalone Single-File Production Deliverable** | `/public/selfcare-hero-os.html` | Completely self-contained, offline-first production single-file implementation matching the complete 5-tab architecture, realistic lean body model, and radar chart. | **Verified** |

---

## 3. Chunk 2: Honest Technical Audit — What Was Done "Half-Ass" & How to Improve It

### Audit Item A: On-Device Wasm / WebGPU Local LLM & Tool Calling
- **The Issue / What Was Half-Done**:
  The user's prompt attachment requested a "Content-Aware On-Device AI Engine" running 4-bit quantized models (`.gguf` / `.safetensors`) via WebGPU/WASM with model downloading, IndexedDB caching, and 6 app tool-calling functions (`create_time_block`, `log_workout_set`, `add_brain_dump`, `breakdown_task`, `toggle_reset_mode`, `update_skill_level`).
  In reality, downloading 1.5GB–3GB model weights inside an Android WebView or mobile browser on a mid-range phone (such as a Samsung Galaxy M31 with 6GB RAM shared with Android OS) causes severe browser crashes or OOM kills, and exceeds typical offline APK download limits.
- **How to Improve / Production Implementation Plan**:
  1. **Dual-Mode AI Engine**: Provide a clean **Local Small Model vs. Hybrid API Provider** toggle in Settings.
  2. For on-device execution: Integrate `@mlc-ai/web-llm` or `@xenova/transformers` with an explicit **Download & Storage Manager** (Qwen 2.5 0.5B/1.5B Q4_K_M or Phi-3 Mini 4-bit) that checks `navigator.gpu` before attempting initialization. If WebGPU is not supported, gracefully fall back to WASM or the offline rule-based heuristic assistant.
  3. Wire the 6 function tools to internal JSON dispatchers in `AppContext.tsx`:
     ```ts
     const executeAiTool = (name: string, args: any) => {
       switch(name) {
         case 'create_time_block': return addTimeBlockTask(args);
         case 'log_workout_set': return logExerciseSet(args);
         case 'add_brain_dump': return addBrainDumpTask(args.text);
         case 'breakdown_task': return breakdownTask(args.taskId);
         case 'toggle_reset_mode': return toggleResetDay(args.enabled);
         case 'update_skill_level': return updateSkillMastery(args.skillId, args.level);
       }
     };
     ```

### Audit Item B: Android APK Background Alarms vs. Killed-State Execution
- **The Issue / What Was Half-Done**:
  The Multi-Day Alarm Engine in TypeScript relies on client-side timers (`setTimeout` / `setInterval` / browser Notification API). When the app is open or running as a PWA in foreground memory, notifications fire. However, once packaged as an Android APK via Capacitor and killed by the OS task manager, pure JavaScript timers stop running.
- **How to Improve**:
  1. For the Web/PWA: Keep the current Web Notification + Audio Chime fallback.
  2. For the Android APK: Ensure `@capacitor/local-notifications` schedules OS-level alarms with `AlarmManager.setExactAndAllowWhileIdle()` in `MainActivity.java` or `ReminderScheduler.kt` so alarms wake up the device even when the APK is terminated.

### Audit Item C: Audio Cues for Workout Rest Countdown Timer
- **The Issue / What Was Half-Done**:
  The rest countdown timer (30s, 60s, 90s, 180s) counts down visually, but needs synthesized audio cues (e.g. 3 short beeps at 3s, 2s, 1s + whistle at 0s) that work 100% offline without needing external `.mp3` audio files.
- **How to Improve**:
  Add procedural audio synthesis to `src/utils/soundHaptics.ts` using `AudioContext.createOscillator()`:
  - 3s, 2s, 1s: Short 880Hz sine wave (50ms).
  - 0s (Go): Dual harmonic whistle at 1760Hz (250ms).

### Audit Item D: Habit Stacking Anchor Triggers
- **The Issue / What Was Half-Done**:
  The data interface `HabitStackLink` (`triggerHabitId`, `followUpHabitId`, `momentumBonusXp`) exists in `src/types/index.ts`, but needs an intuitive UI picker in the Habit / Skill Editor so users can select: *"After I finish [Pillar / Habit / Time Block], I will immediately [Follow-up Habit]"*.
- **How to Improve**:
  Expose the anchor trigger selector in `SkillEditorModal.tsx` and render a linked badge on the habit card. When the trigger is completed, trigger a momentum prompt toast awarding +15 bonus XP!

---

## 4. Chunk 3: Complete Inventory of What Is Left & How to Implement It

Here is the exact, ordered technical roadmap for the next development turns:

1. **Step 1: Procedural Rest Timer Beeps in `soundHaptics.ts`**:
   - Add `playRestBeep(isFinal: boolean)` using Web Audio API oscillators (`880Hz` for countdown, `1760Hz` for completion).
   - Hook into `WorkoutHubView.tsx` rest interval countdown at seconds `3, 2, 1, 0`.

2. **Step 2: Habit Stacking Anchor Trigger UI in `SkillEditorModal.tsx`**:
   - Add "Anchor Trigger" dropdown allowing any habit to link to another habit or time block.
   - On completion of trigger habit, show glowing momentum card on Today screen.

3. **Step 3: AI Copilot Drawer & Tool-Calling Dispatcher**:
   - Implement the `Content-Aware AI Drawer` with model manager (local WebLLM / Transformers.js or custom endpoint).
   - Wire the 6 tool calling functions directly into `AppContext.tsx`.

4. **Step 4: Continuous Verification**:
   - Always verify `tsc --noEmit` exits with 0 errors.
   - Run `compile_applet` to confirm the production bundle compiles cleanly.

---

## 5. File Inventory & Architecture Map

- `src/screens/GrowthScreen.tsx` — Unified Growth Hub containing `Skills Tree`, `Body & Calisthenics`, `Roadmap`, `Lab`, `Recall`, and `Library`.
- `src/components/workout/BodyMuscleHeatmap.tsx` — Realistic and lean anatomical calisthenics physique model (Anterior & Posterior SVGs) with dynamic volume strain.
- `src/components/workout/WorkoutHubView.tsx` — Calisthenics Hub with 5 sub-tabs (Muscle Heat Map, Weekly Split, Routines, Exercises, History).
- `src/components/pillars/GlobalMindMapTree.tsx` — Interactive SVG canvas displaying all pillars simultaneously with 0–10 mastery sliders and red-line deadlines.
- `src/components/analytics/PillarBalanceRadarChart.tsx` — Interactive SVG spider/radar chart calculating live 4-pillar energy distribution.
- `src/screens/TodayScreen.tsx` — Today execution hub with Brain Dump Quick Capture, `⚡ 3x 15m` breakdown helper, Emergency Reset Day toggle, and Time Blocking timeline.
- `src/screens/ReflectScreen.tsx` — Reflect hub with Benjamin Franklin 13-virtue ledger, Active Recall deck, and polished journal editor.
- `src/screens/StatsScreen.tsx` — Insights hub with Radar Balance, 28-day matrix, deep analytics, and multi-day alarms.
- `src/screens/UrgeSurfingScreen.tsx` — 60fps decoupled wave canvas visualizer with 30s friction pause.
- `/public/selfcare-hero-os.html` — Standalone, dependency-free single-file production PWA deliverable.
- `HANDOFF.md` — Complete chronological session handoff and repository guide.
