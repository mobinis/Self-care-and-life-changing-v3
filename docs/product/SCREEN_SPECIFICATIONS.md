# Cairn — Screen Specifications (Primary & Secondary)

**Document Status:** **`PROVISIONAL` — DESIGN & SPECIFICATION ONLY** (zero code changed).  
**Note:** No screen exists merely to give legacy code somewhere to live. Every screen maps directly to Phase 1 outcomes (`OUT-01`–`OUT-08`). Shared baseline for all screens: minimum `48dp` interactive targets, WCAG AA contrast (Warm Organic Editorial light/dark), font scaling `0.85×–2.0×`, `imePadding()` on forms, reduced-motion respect, TalkBack semantics, and **no** raw jargon (`MVD`, `MCP`, `PKCE`, `Atlas`).

---

## Screen 1: `Today` (`/today`)
- **Purpose:** Calm daily focus — answer *"What is my one useful step right now?"* in `< 5 seconds`.
- **User intention:** Start today's practice, check essentials, survive a low-energy day, or close out evening with reflection.
- **Info displayed:** Greeting + date + Low-Energy status · Optional Welcome-Back card (if gap ≥ 3d) · **1 Hero Card** (Active Path next lesson OR chosen Practice Template) · Flat `Today's Essentials` list (Min/Std/Stretch habits & 1 real-world micro-challenge) · Compact `Quick Recall` (max 3 due, hidden in Low-Energy) · Compact `Later Today` slot strip (0–3 items) · Quiet `Evening check-in` link. *(No streak/level/coin headline bar by default — `OD-08`!)*
- **Visual hierarchy:** Serif greeting → **1 raised accent-CTA Hero** → flat hairline-divided rows → quiet links.
- **Primary action:** `Start practice` (or `2-min minimum` when Low-Energy is ON).
- **Secondary actions:** `Too tired? Try 2-min version`, check/uncheck essential, reveal recall card, tap `Later Today` → Schedule, tap `Evening check-in` → Journal.
- **Controls:** Low-Energy toggle, habit check/minimum switcher, recall reveal/rate, dismiss Welcome-Back.
- **States:**
  - *Loading:* Subtle skeleton lines (never blank white flash or stale fake data).
  - *Empty (new/blank user):* Warm serif line + `[Pick a 5-min start]` (`→ /learn/paths`) + `[Add a tiny habit]`.
  - *Error:* Non-blocking banner on failed write (*"Couldn't save that change — retry"*), never silent drop.
  - *Offline:* Works **100% identically** offline (no offline warning badge clutter).
- **Accessibility:** Heading semantics per section, `stateDescription` on checkboxes (`Completed` / `Minimum done` / `Pending`), max 1 primary button announcement per section.
- **Data dependencies:** Active `LearningPath`, today's `Habit` / `LifeSystem`, due `RecallCard` (≤ 3), today's `TimeBlock` slice, `UserPreferences`.
- **Edge cases:** Long habit titles at `2.0×` font scale wrap cleanly; rapid double-tap guarded; rotating screen preserves draft check-in.

---

## Screen 2: `Learn` (`/learn` — `Paths` | `Library` | `Skill Tree`)
- **Purpose:** Unified home for structured growth, resources, scripts, notes, recall deck, and custom skill trees.
- **User intention:** Continue/discover a path, browse saved books/videos/scripts/notes, or customize personal skills.
- **Info displayed:** Clean 3-tab underline strip (`Paths` · `Library` · `Skill Tree`).
  - *Paths:* Active path(s) with honest stage counts · *"Not sure where to start?"* · Starter paths & 1-page templates · Optional packs link · Quiet `Someday` ideas.
  - *Library:* Filter chips (`Books`, `Videos`, `Scripts`, `Notes`, `Recall`) — includes the 16 ported Playbook Scripts!
  - *Skill Tree:* Clean collapsible **Outline list default** (optional `Map` toggle).
- **Primary action:** `Continue` (active path) or `Browse starter paths` (if none).
- **Secondary actions:** Add book/video link, add custom skill/subskill, open script, launch recall queue, switch Outline ↔ Map.
- **Controls:** Sub-tab switcher, filter chips, `+ Add` contextual button.
- **States:** *Loading:* row skeletons · *Empty:* calm message + action (zero `BigBuckBunny.mp4`!) · *Error:* failed save banner · *Offline:* text/scripts/notes/recall 100% functional; external videos marked `"Requires internet"`.
- **Accessibility:** `selected` tab semantics; Map mode exposes full accessible Outline fallback for TalkBack.
- **Data dependencies:** `LearningPath`, `Skill`, `Resource`, `Note`, `RecallCard`.
- **Edge cases:** Missing `LIFE_ATLAS`/`Fieldbook` merged cleanly pending `OD-10`; very deep custom skill trees indent safely without clipping on `360dp`.

---

## Screen 3: `Learning Path Details` (`/learn/paths/:pathId`)
- **Purpose:** Preview or manage one structured path honestly before/during commitment.
- **User intention:** See what this path teaches, pick pace, and start the next unfinished lesson.
- **Info displayed:** Title, plain-English outcome, honest breakdown (`Explored · Practised · Applied`), ordered lessons/weeks, pace selector (`Gentle` / `Steady` / `Flexible`), optional reminder link, `Pause / Archive` menu.
- **Primary action:** `Start Path` / `Continue Day N`.
- **Secondary actions:** Preview any lesson, adjust pace, set/remove gentle reminder, pause path.
- **States:** *Invalid ID:* calm fallback message + button back to `/learn/paths` · *Empty custom path:* `[Add first lesson or link]` · *Offline:* full structure readable offline.
- **Accessibility:** Ordered list semantics with honest status text (`Explored`, `Practised`, `Applied`, `Not started`).
- **Data dependencies:** `LearningPath`, `LearningUnit`, `ProgressEvidence`.
- **Edge cases:** Already-active path never duplicates; pausing preserves all prior evidence.

---

## Screen 4: `Lesson / Resource Viewer` (`/learn/lesson/:lessonId`)
- **Purpose:** Deliver one concise offline lesson/script/book card and bridge immediately to practice.
- **User intention:** Understand the idea, optionally open a real video link, save 1 note, and launch the drill.
- **Info displayed:** Lesson goal, short offline text (≤ 200w, max `65ch` width), honest optional video slot (`OD-04` — labeled `"Opens externally"`), example script lines, quick note input + 1-tap `Turn into Recall Card`, micro-challenge preview.
- **Primary action:** `Start Practice` (if drill attached) or `Save & Done`.
- **Secondary actions:** `Open external video`, `Paste my own video link`, `Mark understood` (`EXPLORED`), `Add note`.
- **States:** *Loading:* calm placeholder · *Offline:* hides error spam, shows `"Video opens when online; offline summary ready below"` · *Error:* invalid/non-`https` URL rejected inline; missing browser app copies URL cleanly.
- **Accessibility:** Proper heading hierarchy, readable `15sp/22sp` body line spacing, URL buttons state `"Opens outside Cairn"`.
- **Data dependencies:** `LearningUnit`, `Resource`, `Note`, `RecallCard`, `ProgressEvidence`.
- **Edge cases:** Long pasted URLs ellipsize cleanly; `ActivityNotFoundException` caught safely.

---

## Screen 5: `Guided Practice Player` (`/practice/:sessionId`)
- **Purpose:** distraction-free active practice across speaking, posture, breathing, scripts, and movement.
- **User intention:** Follow a prompt + timer without clutter, then log honest effort.
- **Info displayed:** Step counter (`1 of 2`), calm serif prompt, 1 practical cue, large `JetBrains Mono` (`tabular-nums`) countdown timer, thin progress track, privacy note (`"Private & offline"`). *(No mic UI unless `OD-11` approved!)*
- **Primary action:** `Start` / `Pause` / `Finish`.
- **Secondary actions:** `Use 2-min version`, `Skip step`, `Close` (confirms if > 10s elapsed).
- **Completion sheet:** Quiet self-check (`Rushed / Okay / Steady`), optional 1-line note, 1 real-world micro-challenge (`Try today` / `Save for later`).
- **States:** *Backgrounded/locked:* preserves elapsed monotonic timer safely · *Error:* failed log shows retry without losing session summary · *Offline:* 100% offline.
- **Accessibility:** Timer announces minute/completion transitions politely (never spamming TalkBack every second!); controls `>= 52dp`.
- **Data dependencies:** `Exercise`, `PracticeSession`, `ProgressEvidence`, optional `ApplicationAttempt`.
- **Edge cases:** Wall-clock time jump (timezone/NTP change) cannot distort countdown (monotonic clock invariant!).

---

## Screen 6: `Skill Tree` (`/learn/tree?view=outline|map`)
- **Purpose:** Let self-directed learners organize their own Pillars, Skills, Subskills, Techniques, and Habits — **without burdening Day-1 beginners**.
- **User intention:** View or customize personal growth hierarchy.
- **Info displayed:** `Outline` expandable list (default) or optional `Map` node canvas; honest stage dot + 1 word per node.
- **Primary action:** `+ Add Skill` (or subskill).
- **Secondary actions:** Switch Outline/Map, edit node, archive node, open linked lessons/evidence.
- **States:** *Empty:* `[Add your first skill]` or `[Start from a template]` · *Error:* circular parent-child assignment rejected cleanly · *Offline:* 100% offline.
- **Accessibility:** Outline is fully keyboard & TalkBack navigable; Map provides `"Switch to Outline for easier navigation"` hint.
- **Data dependencies:** `Skill` (`parentId` tree).
- **Edge cases:** Archiving a parent offers explicit safe choice (archive children vs promote to root — zero orphans!).

---

## Screen 7: `Journal` (`/journal` — `Write` | `Archive`) — **Fixes `P-02`!**
- **Purpose:** First-class private space for feelings, honest reflections, uplifting wins, and CBT reframes.
- **User intention:** Write safely, look back on past notes, or run a Calm Reset.
- **Info displayed:** 2-tab strip (`Write` · `Archive`), header `Calm Reset` icon.
  - *Write:* Mood selector (`Heavy`/`Low`/`Steady`/`Warm`/`Light`) · optional granular feeling chips · 1 gentle prompt (shuffleable) · private multiline input · collapsible `Reframe a thought` · tags (`Win` / `Friction` / `Lesson`) · optional linked skill.
  - *Archive:* Date-grouped entries, folder/tag/skill filter, local search.
- **Primary action:** `Save entry`.
- **Secondary actions:** Shuffle prompt, open `Calm Reset`, attach skill, mark `Win` or `Friction`.
- **States:** *Locked:* immediately covered by `/lock` gate · *Empty Archive:* reassuring privacy note + prompt · *Error (Keystore/decrypt):* **fail closed**, preserve raw bytes, show recovery options · *Offline:* 100% offline.
- **Accessibility:** Mood chips use clear text labels + selection state (never color-only!); `imePadding()` keeps `Save entry` reachable above keyboard.
- **Data dependencies:** `JournalEntry` (encrypted on Android!), `Skill`, `ApplicationAttempt` (opt-in link only).
- **Edge cases:** Unsaved text protected on Back; Web honestly displays `"Plaintext browser storage — use Android for encrypted journaling"` (`OD-05`).

---

## Screen 8: `Journal Entry Editor / Detail` (`/journal/entry/:entryId`)
- **Purpose:** Read, edit, export, or safely delete a single past journal entry.
- **Info displayed:** Timestamp, mood & feeling chips, encrypted body text, linked skill, optional reflection suggestion (*dismissible!*).
- **Primary action:** `Save changes` (when edited).
- **Secondary actions:** Edit tags/skill, delete (with explicit confirmation), back to Archive.
- **States:** *Decrypt error:* read-only error explaining ciphertext is preserved safely · *Not found:* calm notice back to Archive.
- **Data dependencies:** Single `JournalEntry`.
- **Edge cases:** Screen privacy (`FLAG_SECURE`) respected if enabled in Settings.

---

## Screen 9: `Progress Overview` (`/progress` — `Skills` | `Schedule` | `Insights`)
- **Purpose:** Honest view of actual growth, calm daily scheduling, and gentle weekly review.
- **User intention:** Understand real progress, adjust habits causing friction, or organize today's time slot.
- **Info displayed:**
  - *Skills:* List of skills grouped by honest stage (`Applied` / `Consistent` / `Practised` / `Explored`) + active goals/milestones.
  - *Schedule:* Simple single-day timeline default + optional `"Calendar View"` toggle (`OD-09`) + `Alarms` shortcut.
  - *Insights:* Rolling 7/30-day rhythm (non-punitive!), counts of *Explored vs Practised vs Applied*, friction flags (*"Skipped 3× — shrink to 2m?"*), optional weekly Virtues card.
- **Primary action:** Tap skill → `Skill Progress Details` (or `Add time slot` on Schedule).
- **Secondary actions:** Toggle optional Calendar View, launch `Adjust minimum` sheet, open weekly review.
- **States:** *Empty:* encouraging message + `[Start a 5-min practice]` · *Offline:* 100% offline.
- **Accessibility:** Charts/bars always accompanied by plain-text summaries (never visual-only!).
- **Data dependencies:** `ProgressEvidence`, `DevelopmentGoal`, `PracticeSession`, `ApplicationAttempt`, `Habit`, `TimeBlock` (if retained).

---

## Screen 10: `Skill Progress Details` (`/progress/skills/:skillId`)
- **Purpose:** Transparent proof ledger for one specific skill.
- **User intention:** Answer *"How have I actually practiced and applied this?"*
- **Info displayed:** Current honest stage + exact rule explanation (*"Applied: 2 real-life logs"*), chronological evidence timeline (`Explored`, `Practised`, `Applied`, `Recall`), linked notes/lessons/habit minimum, quick `Practice now` button.
- **Primary action:** `Practice now` (or `Log real-life attempt`).
- **Secondary actions:** Edit habit minimum, view linked journal entries (requires unlock if locked), archive skill.
- **Edge cases:** Never shows broken-streak shame; deleting linked resource preserves past evidence records cleanly.

---

## Screen 11: `Schedule & Reminders` (`/reminders` + `/reminders/health`)
- **Purpose:** Manage reliable reminders and Android lockscreen alarms + OEM battery health.
- **User intention:** Set wake-up, medicine, or gentle practice reminders and trust they will fire.
- **Info displayed:** Active alarms grouped cleanly (`Essential Alarms` [wake/meds — isolated!] vs `Gentle Practice Nudges`), quiet hours, **Alarm Health Check** (`AlarmHealthCheckSection` — **kept consumer-visible!**), OEM battery guide. *(Web: displays prominent honest banner — "Background/lockscreen alarms require the Android app.")*
- **Primary action:** `+ Add Reminder`.
- **Secondary actions:** Test alarm notification, open Alarm Health Check, toggle quiet hours.
- **States:** *Permission denied:* clear non-scary card guiding to exact-alarm/notification settings (`OD-07` governs `USE_EXACT_ALARM` vs `SCHEDULE_EXACT_ALARM`) · *Offline:* Android alarms work 100% offline & across Direct Boot reboot.
- **Data dependencies:** `Reminder` / `AlarmReminderEntity`, `AlarmInstanceEntity`, `AlarmEventEntity`, `DeviceProtectedAlarmStore`.
- **Edge cases:** Empty `catch` blocks in `AlarmKlaxonPlayer`/`AlarmRingingService`/`BootReceiver` flagged in Phase 0 must be hardened before calling this screen production-reliable!

---

## Screen 12: `Global Search` (`/search` modal)
- **Purpose:** Instant offline lookup and resumption of unfinished work.
- **User intention:** Jump straight to a lesson, script, note, skill, journal entry, or draft.
- **Info displayed:** Focused input, `Recent / Unfinished` strip, live grouped results across categories.
- **Primary action:** Tap result → open directly.
- **Secondary actions:** Filter chips, clear query.
- **States:** *Empty query:* shows recent/unfinished · *No matches:* calm fallback · *PIN locked:* **omits Journal text/snippets completely** with quiet `"Unlock Journal to search entries"`.
- **Accessibility:** Instant focus announcement, result count announced, `Escape` closes on Web.

---

## Screen 13: `Settings` (`/settings`)
- **Purpose:** Plain-language controls for comfort, privacy, alarms, appearance, packs, and data.
- **Sections:** Daily Experience · Appearance & Accessibility · Alarms & Notifications · Privacy & Security · Data & Backup · Optional Packs & Advanced (`OD-02`/`OD-03`/`OD-08`/`OD-09`) · About. *(`SelfTestSection` hidden behind `BuildConfig.DEBUG` / developer tap!)*
- **Primary action:** Per-toggle instant persistence (confirmed visually without jarring popups).
- **Edge cases:** Enabling PIN lock asks confirmation + recovery warning (*"No cloud reset exists — remember your PIN or keep an exported backup."*).

---

## Screen 14: `Backup & Recovery` (`/settings/backup`)
- **Purpose:** Safe export, pre-import snapshot, encrypted `.scb` restore, and corruption quarantine recovery.
- **User intention:** Move data to a new phone or recover safely without losing history.
- **Info displayed:** Last backup date (honest `"Never backed up"` prompt if none!), format choices (`.scb` encrypted passphrase on Android; JSON), restore points list, quarantined corrupt-file notice (if any).
- **Primary action:** `Export Encrypted Backup`.
- **Secondary actions:** `Restore from Backup`, `Inspect Restore Points`.
- **States:** *Missing SAF picker:* caught gracefully with helpful message (never silent no-op — fixing `T-05`!) · *Corrupt/wrong passphrase:* clear error, **zero** overwrite of live database, creates pre-import snapshot before any destructive restore!

---

## Screen 15: `Practice Coach / AI Features` (`/coach` — **`PROVISIONAL`, Pending `OD-03`**)
- **If `OD-03` = Option A (Recommended):** Lightweight single sheet offering **offline-safe manual prompt export** (*"Copy a speaking prompt for your own tool"*) + optional direct-key coach strictly scoped to speaking drills/reflection. Zero swarm, zero MCP, zero OAuth callback.
- **If `OD-03` = Option B:** Existing `AiHubV3Screen` isolated clearly behind `⋯ → Experimental AI Lab` (warning users that live calls require network & API key).
- **States:** *Offline:* manual copy templates still work; network calls fail cleanly with retry.

---

## Screen 16: `Optional Packs & Advanced Tools` (`/packs` — Pending `OD-01`, `OD-02`, `OD-09`)
- **Purpose:** One clean place for opt-in lifestyle packs (*Faith & Spiritual Practice*, *Martial Arts & Movement*, *Strength & Mobility*, *Creative Sketching*) so universal onboarding stays uncluttered while personal routines remain 1 tap away.
- **Behavior:** Toggling a pack ON adds its suggested items cleanly (reversible — turning OFF asks `"Archive pack items (keep history)?"`).
- **Advanced Tools subsection (PROVISIONAL):** Exists **only** if `OD-02` retains `plugins/` or `OD-09` retains full Calendar Grid/Dial.

---

## 17. Screens Explicitly **NOT** in Proposed Default Experience
Dropped from default consumer navigation (pending owner confirmation where flagged):
- Separate `DOMAINS`, `SYSTEMS`, `THINGS_LEARNED`, `ROADMAP`, `MINDMAP`, `BODY`, `STUDIO`, `LAB`, `RECALL`, `LIBRARY`, `EXPLORATION`, `COMPOUNDING`, `VIRTUES`, `LIFE_ATLAS` top-level hub tiles (merged cleanly into `Learn` + `Progress` + `Optional Packs`).
- Consumer-facing `SelfTestSection` (`5,394` LOC debug QA runner).
- Duplicate `BreathPacerDialog` vs `BreathPacerModal`, duplicate `TodayQuickAddDialog` vs `UniversalQuickAddDialog`, and 4 separate AI UIs.
- Default top-level `Plugin Visual Builder` & `Multi-Agent Swarm` (`OD-02`, `OD-03`).
