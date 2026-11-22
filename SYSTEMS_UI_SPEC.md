# SYSTEMS_UI_SPEC.md — Life Systems UI & Component Specification

## 1. Design Constitution & Visual Tokens

The Life Systems UI adheres strictly to the existing visual tokens and theme system in `src/styles/designTokens.ts`:
- **Surface:** Glass cards with subtle borders (`bg-[var(--surface-glass)] border-[var(--border-subtle)]`).
- **Accent:** Sage completion (`#3D7D62`), Amber focus (`#E5A93C`), Cobalt information (`#3B82F6`).
- **Touch Targets:** Minimum 44x44px (min-h-11) for all interactive buttons and chip targets.
- **Density:** Respects active layout density (`comfortable` vs `compact`).
- **Dark/Light Mode:** Seamless support via CSS variables (`--surface-primary`, `--text-primary`, `--text-secondary`, etc.).

---

## 2. Information Architecture & Navigation

### Growth Tab Adaptation
- Visible Tab Name: **Systems** (internal route remains `growth` for backward compatibility).
- Category Bar:
  - **Systems** is the primary, first category tab (`id: 'systems'`).
  - All existing 11 hubs are preserved in the category bar:
    1. ⚙️ Systems (New primary)
    2. 🌐 Domains
    3. 💎 Things I Learned
    4. 🧭 Roadmap
    5. 🌿 Mind Map
    6. 💪 Calisthenics
    7. ✨ Transformation
    8. 🎯 Progression Lab
    9. 🧠 Feynman Recall
    10. 📚 Library
    11. 💡 Explorations
    12. 📈 Compounding

### Today Screen Hierarchy
To prevent cognitive overload, Today presents exactly **one** priority active system:
```text
1. Header (Greeting, Streak, Coins, MVD Toggle)
2. Today's System Card (Priority Active System + "Do Minimum" button)
3. Today's Agenda (Time Blocks & Scheduled Items)
4. Today's Practices (Existing Habits)
5. Future Horizons (Advance Milestones)
```

---

## 3. Component Contracts

### 3.1 `SystemCard`
- **Purpose:** Display an active or paused system with current status and primary action.
- **Data Source:** `LifeSystem` + `SystemStatusSummary`.
- **Primary Action:**
  - If `not_started`: "Do minimum"
  - If `recovery_available`: "Do recovery"
  - If `minimum_kept_alive`: "Do standard" (optional)
  - If `standard_completed`: "Completed" badge
  - If `paused`: "Paused" badge
- **Secondary Action:** "Open" (navigates to system detail).
- **Empty State:** "No systems created yet. Create a repeatable system for movement, learning, or reflection."

### 3.2 `SystemComposerModal`
- **Purpose:** Create or edit a Life System.
- **Progressive Disclosure:**
  - **Primary Viewport:** Name, Life Area, Purpose, Minimum Action (Title & Description), Standard Action (Title & Description), Trigger Cue, Recovery Action.
  - **More Options (Accordion/Fold):** Stretch Action, Preferred Time, Active Weekdays, Linked Practices, Linked Goals, Linked Routines, Linked Reminders, Priority, Icon.
- **Validation:** Name, minimum title, and standard title must not be blank.

### 3.3 `TodaysSystemCard`
- **Purpose:** Provide the single, immediate next action for Today.
- **Responsive Height:** Compact 140–180px card above the Agenda.
- **MVD & Low-Energy Behavior:** When MVD mode or Low-Energy mode is active, automatically highlight the Minimum Action with a gentle shield badge.

---

## 4. Anti-Slop Rules
1. Zero fake progress bars or unverified percentage rings.
2. Zero "Optimize your journey" or "Unlock your potential" slogans.
3. Zero buttons with placeholder `toast("Coming soon")`.
4. Concrete copy only: "Do minimum", "2 minutes of movement", "After evening prayer", "Recovery available".
5. Real data only: all statistics derive from `state.ev` and `state.frictionLogs`.
