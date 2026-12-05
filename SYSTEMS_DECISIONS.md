# SYSTEMS_DECISIONS.md — Life Systems Architectural Decisions

## Decision 1: Add an Organizing Layer, Do Not Replace Working Entities
- **Context:** The application already has habits/skills (`NodeItem`), tasks, routines, goals, targets, and time blocks. Adding a separate set of entities with their own completions would cause competition, confusion, and state bloat.
- **Decision:** A `LifeSystem` is an organizing layer. It stores metadata, purpose, action levels (minimum, standard, stretch), trigger, recovery, and references (`practiceIds`, `linkedGoalIds`, `linkedRoutineIds`, `linkedReminderIds`).
- **Consequence:** Existing habits remain habits; existing goals remain goals. The system ties them together into a repeatable method.

---

## Decision 2: `state.ev` is the Sole Canonical Completion History
- **Context:** If systems created a `systemEvents` or `completedDates` array, habit toggles and system completions would fall out of sync.
- **Decision:** All actions completed through a system route directly through existing practice mutations (`toggleHabit`, `incrementCountHabit`, etc.) and write an `EventRecord` to `state.ev`. System status is derived dynamically via pure selectors reading `state.ev`.
- **Consequence:** 100% data consistency, zero synchronization bugs, no double-counting XP or streaks.

---

## Decision 3: Non-Destructive Schema Evolution
- **Context:** Legacy states in user storage or backup files (versions 1 through 23) must continue to load without data loss.
- **Decision:** Add `systems?: LifeSystem[]` as an optional property on `AppState`. In `ensureCompleteSchema` and `normalizeSystemsState`, missing `systems` defaults to `[]`, and existing items are normalized via `normalizeLifeSystem`.
- **Consequence:** Full backward and forward compatibility; zero breaking changes to existing state or exports.

---

## Decision 4: Protected Alarm & Native Boundary
- **Context:** Native alarms and reminders are hardened (targetSdk 36, Direct Boot, WakeLock, AudioFocus, Room v4). Any touch to alarm code risks introducing bugs into critical wakeups.
- **Decision:** Absolute safety lock: Zero changes to alarm scheduling, trigger math, receivers, services, or bridges. Systems may only reference existing reminder IDs for display.
- **Consequence:** Alarms remain 100% reliable and unaffected by Life Systems.

---

## Decision 5: Non-Shaming Language & Controllable Contingencies
- **Context:** Traditional habit trackers shame users with "streak broken", "failed", or "behind", causing abandonment on bad days.
- **Decision:** Use constructive states:
  - `not_started`
  - `minimum_kept_alive`
  - `standard_completed`
  - `stretch_available`
  - `recovery_available`
  - `needs_adjustment`
  - `paused`
  Every system defines a `minimum` (smallest useful action doable on low energy), a `recovery` action, and contingency rules for low energy, bad mood, time pressure, and travel.
- **Consequence:** High user resilience and adherence through real-life setbacks.

---

## Decision 6: Lightweight `media://` Custom Icon References in Life Systems
- **Context:** Users can customize Life System icons with emoji presets or uploaded images, while Layer 2 mirrors (`Preferences` / `localStorage`) have strict ~5MB quota limits and strip `data:` URIs >2048 chars.
- **Decision:** Reuse `CustomIconField`, `EntityIcon`, and `mediaStore.ts` (`IndexedDB`) to validate/store images and save only lightweight `media://` references in `LifeSystem.icon`.
- **Consequence:** Zero oversized base64 duplication in `AppState`, `Preferences`, or `localStorage`, with automatic safe fallback to `⚙️` if media is absent.

---

## Decision 7: Strictly Isolated Companion Educational Guide
- **Context:** Users requested a companion educational guide teaching the 12 core Life Systems concepts and 3 interactive exercises without touching live app state or alarms.
- **Decision:** Deliver `/public/life-systems-guide.html` as a self-contained static HTML/CSS/JS asset persisting exclusively to `localStorage['bloomquest_educational_guide_v1']` with zero imports or bridges into `src/`, IndexedDB, or native alarms.
- **Consequence:** Educational study never alters live habits, reminders, or backups.

