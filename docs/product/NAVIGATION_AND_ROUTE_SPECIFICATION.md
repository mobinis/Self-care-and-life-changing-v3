# Cairn — Navigation and Route Specification

**Document Status:** **`PROVISIONAL` — DESIGN & SPECIFICATION ONLY** (zero code changed).  
**Depends On:** `OD-02` (Plugins routes), `OD-03` (AI routes & `cairn://auth/callback`), `OD-05` (Web parity), `OD-09` (Time Blocking views).

---

## 1. Existing Navigation Defects (`VERIFIED FACT` — Must Fix Before/With Redesign)

1. **`P-02` — Mislabeled Bottom Tab (Native):** `AppShellChrome.kt:931-938` labels the 4th tab `"Reflect"`, binds `selected = activeNavGroup == BottomNavGroupId.INSIGHTS`, and calls `onSelectRoute(SanctuaryRoute.INSIGHTS)`. `TodayNavigationEngine.kt:9-14` has **no `REFLECT` nav group**.
2. **Missing Mobile Journal Tab (Web):** `src/App.tsx:565-572` renders `Home`, `Schedule`, `+`, `Growth`, `Insights` on viewports `< 768px`, making `Reflect` unreachable from the bottom bar.
3. **`N-BUG-22` — Unreachable `plugin://` Deep Link Extra (Native):** `MainActivity.kt:171,175,400` runs `SAFE_NAV_EXTRA_REGEX = Regex("^[a-z0-9_]{1,48}$")` on `EXTRA_OPEN_ROUTE`, stripping `:` and `/` before line 400 checks `pendingRoute.startsWith("plugin://")`.
4. **OAuth Callback Coupling (Native):** `AndroidManifest.xml:49` exposes `android:scheme="cairn"`, and `MainActivity.kt:126,160` directly parses `OpenRouterOAuthHelper.parseCallbackCode(...)` and routes to `"ai_hub"`.
5. **Test-Encoded Bug:** `CairnEndToEndJourneysInstrumentationTest.kt:54-55` taps `"Reflect"` and asserts `"Insights"` renders — locking **`P-02`** into a passing test!

---

## 2. Complete Navigation Tree (`PROPOSED DESIGN` — `PROVISIONAL`)

```mermaid
flowchart TD
    Root[App Entry] --> Lock{PIN / Biometric Enabled?}
    Lock -->|Yes| PinGate[Lock Screen Gate]
    PinGate -->|Unlocked| OnbCheck{First Launch Complete?}
    Lock -->|No| OnbCheck
    OnbCheck -->|No| Onb["/onboarding (3-step, <60s)"]
    OnbCheck -->|Yes| Shell[Main 4-Tab Shell]
    Onb --> Shell

    Shell --> Today["/today"]
    Shell --> Learn["/learn"]
    Shell --> Journal["/journal"]
    Shell --> Progress["/progress"]
    Shell --> Plus["Sheet: Quick Capture (+)"]

    Shell -.-> Search["Modal: /search"]
    Shell -.-> Bell["/reminders"]
    Shell -.-> More["Sheet: More (⋯)"]

    Learn --> LPaths["/learn/paths"]
    LPaths --> PathDet["/learn/paths/:pathId"]
    PathDet --> Lesson["/learn/lesson/:lessonId"]
    PathDet --> Practice["/practice/:sessionId (Modal Fullscreen)"]
    Learn --> LLib["/learn/library?filter=all|books|videos|scripts|notes|recall"]
    LLib --> Lesson
    Learn --> LTree["/learn/tree?view=outline|map"]

    Journal --> JWrite["/journal/write"]
    Journal --> JArchive["/journal/archive"]
    JArchive --> JEdit["/journal/entry/:entryId"]
    Journal --> Calm["/calm-reset?mode=breath|urge"]

    Progress --> PSkills["/progress/skills"]
    PSkills --> PSkillDet["/progress/skills/:skillId"]
    Progress --> PSchedule["/progress/schedule?view=day|calendar"]
    Progress --> PInsights["/progress/insights"]

    More --> Calm
    More --> Packs["/packs (Optional Packs)"]
    More --> Settings["/settings"]
    Settings --> Backup["/settings/backup"]
    Settings --> AlarmHealth["/reminders/health"]
    More -.->|"PROVISIONAL: OD-03"| Coach["/coach (or isolated AI Lab)"]
    More -.->|"PROVISIONAL: OD-02"| Plugins["/plugins (only if retained)"]
```

---

## 3. Canonical Route Registry

| Route Pattern | Type | Nav Group Selected | Android Back Behavior | Deep-Link Safe? | Notes |
|---|---|---|---|---|---|
| `/onboarding` | Fullscreen | None | Exit app (or Skip → `/today`) | No | Shown once until completed/skipped |
| `/lock` | Fullscreen gate | None | Minimize app (never bypass!) | No | Blocks **all** routes incl. deep links until unlocked |
| `/today` | Primary Tab 1 | `TODAY` | Double-back or system exit | Yes | Default landing & fallback route for invalid deep links |
| `/learn` (`paths`/`library`/`tree`) | Primary Tab 2 | `LEARN` | Pops to `/today` (or prev tab) | Yes | Remembers last selected sub-tab in session |
| `/learn/paths/:pathId` | Secondary | `LEARN` | Pops to `/learn/paths` | Yes (validated ID) | Invalid ID → calm notice + back to `/learn/paths` |
| `/learn/lesson/:lessonId` | Secondary | `LEARN` | Pops to caller (`Today` or `Path` or `Library`) | Yes (validated ID) | Supports video external handoff |
| `/practice/:sessionId` | Fullscreen player | None | Confirms exit if active timer > 10s; returns to caller | No | Never silently discards completed drill |
| `/journal` (`write`/`archive`) | Primary Tab 3 | `JOURNAL` | Pops to `/today` | Yes | **Fixes `P-02`!** Requires unlock if PIN enabled |
| `/journal/entry/:entryId` | Secondary | `JOURNAL` | Prompts only if unsaved edits; pops to `/journal/archive` | No (privacy!) | Never expose private entry text in intents |
| `/calm-reset?mode=breath\|urge` | Sheet / modal | Caller | Closes sheet cleanly | Yes | Replaces duplicate `BreathPacer` modals |
| `/progress` (`skills`/`schedule`/`insights`) | Primary Tab 4 | `PROGRESS` | Pops to `/today` | Yes | Simple day schedule default (`OD-09`) |
| `/progress/skills/:skillId` | Secondary | `PROGRESS` | Pops to `/progress/skills` | Yes (validated ID) | Honest evidence timeline |
| `/reminders` | Secondary (Header Bell) | Caller | Pops to caller | Yes | Real alarms on Android; honest notice on Web |
| `/reminders/health` | Secondary | Caller | Pops to `/reminders` | No | Keep `AlarmHealthCheckSection` consumer-accessible! |
| `/search` | Modal overlay | Caller | Closes overlay; preserves query in session | No | Offline lookup; hides Journal matches when locked |
| `/packs` | Secondary | Caller | Pops to caller | No | Opt-in Faith / Martial Arts / Strength / Creative packs |
| `/settings` | Secondary | Caller | Pops to caller | Yes | Clean consumer settings (`SelfTest` debug-only) |
| `/settings/backup` | Secondary | Caller | Pops to `/settings` | No | `.scb` / JSON export, restore, corruption recovery |
| `/coach` *(PROVISIONAL)* | Sheet / Secondary | Caller | Closes cleanly | No | **Pending `OD-03`** — manual prompt copy first |
| `/plugins*` *(PROVISIONAL)* | Isolated | None | Pops to `/today` | **Pending `OD-02`** | Fix `N-BUG-22` **only** if `plugins/` is kept! |

---

## 4. Deep-Link Validation & Legacy Compatibility Policy

1. **Strict Allowlist (`PROPOSED DESIGN`):**
   - Route extra (`EXTRA_OPEN_ROUTE`) validates against an **explicit enum/allowlist** of supported route keys (`today`, `learn`, `journal`, `progress`, `reminders`, `calm_reset`, `settings`).
   - Invalid, oversized, null, or malformed extras **always** fall back safely to `/today` **and** log no sensitive payload — testable explicitly in `androidTest` (fixing `T-06`'s `hasText("")` blind spot!).
2. **Legacy Route Aliases (non-breaking transition):**
   - `timeblocking` → `/progress/schedule`
   - `growth` → `/learn`
   - `insights` → `/progress/insights`
   - `reflect` → `/journal`
   - `urge` → `/calm-reset?mode=urge`
3. **Fixing `N-BUG-22` (`OPEN DECISION OD-02`):**
   - If `OD-02` **keeps** plugins: separate `EXTRA_PLUGIN_URI` from `EXTRA_OPEN_ROUTE`, parse strictly with `Uri.parse()` checking `scheme == "plugin"`, host/id allowlist regex, max length, and no path traversal.
   - If `OD-02` **quarantines** plugins: remove the dead `pendingRoute.startsWith("plugin://")` branch cleanly so unreachable code cannot mislead future audits.
4. **OAuth Callback (`OPEN DECISION OD-03`):**
   - `cairn://auth/callback` stays documented as **`PROVISIONAL` / isolated**. If `OD-03` drops OpenRouter PKCE, remove the manifest intent filter (`AndroidManifest.xml:49`) and `MainActivity.kt:126,160` parser together.
5. **PIN Lock Precedence (Security Invariant):**
   - Every deep link and widget tap passes through `/lock` first when PIN/biometric lock is enabled. Pending destination is held in memory only until unlocked and **cleared on timeout/cancel** — never displaying private journal text or notifications behind the lock screen.

---

## 5. Back-Stack & Tab-Switching Rules

- Tapping an **inactive** bottom tab switches to that tab and preserves its scroll/sub-tab state (lightweight per-tab state).
- Tapping the **active** bottom tab returns to the root of that tab (or scrolls to top if already at root).
- System Back on any nested screen pops within that tab first; pressing Back at a non-`Today` tab root returns to `Today`; pressing Back on `Today` root exits cleanly.
- Opening `Quick Capture (+)` or `Calm Reset` **never** destroys the active tab's form/draft state (e.g., an unsaved Journal entry stays intact!).
- **Process-death restoration rule:** Restore active top-level tab + safe draft IDs via `SavedStateHandle` (Android) without persisting unlocked sensitive Journal body text in unprotected bundles.
