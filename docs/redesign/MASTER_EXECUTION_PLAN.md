# Cairn — Master Execution Plan (Native Android Redesign)

- **Repository:** `https://github.com/mobinis/Self-care-and-life-changing-v3`
- **Primary branch:** `main`
- **Target:** Native Android application (`native/`, Kotlin + Jetpack Compose)
- **Application ID:** `io.github.mobinis.cairn` (`namespace = "com.selfcarehero.nativeapp"`, `versionCode = 37`, `versionName = "3.6.0"`)
- **Non-target:** Root React/Vite preview (`src/`) is NOT the production target.
- **Execution status:** **Phases 0–9 complete + deep bug-hunt & skipped-items redo complete within container scope — `260` Kotlin files (`920` `@Test`), `0` syntax traps, `0` UI unused imports, `0` real `!!`, `0` `CairnSectionKicker` UI call sites, coroutine/timer bugs fixed; live Gradle/JUnit/Lint/APK/device checks remain `BLOCKED` locally and must run in GitHub Actions CI or an Android SDK 36 host.**

---

## 1. Mission & Approved Design Direction

**Warm Organic Editorial × Minimal Personal Operating System**

The app must feel warm, organic, calm, sophisticated, personal, intuitive, visually distinctive, and fast on ordinary Android hardware — like a thoughtfully designed personal journal paired with a clear modern planning workspace.

### Target Palette Tokens (Starting Reference Values — Contrast-Validate in Phase 1)
- **Light Theme (Warm Paper):**
  - Background: `#F7F4EC`
  - Secondary surface: `#EEE9DD`
  - Primary text: `#302F29`
  - Secondary text: `#777469`
  - Sage accent: `#84947A`
  - Terracotta accent: `#C77D62`
  - Butter yellow: `#E9CF83`
  - Soft green: `#DCE6D6`
- **Dark Theme (Warm Evening):** Warm charcoal, muted earthy surfaces, cream typography, restrained sage and terracotta accents (never dominant pure black).

### Visual Restrictions
- Avoid excessive rounded cards, cards inside cards, constant glassmorphism, neon accents, excessive gradients, heavy shadows, decorative animated backgrounds, oversized headings, cramped headers, repetitive identical layouts, excessive icon clutter, and random decorative blobs/leaves.
- Each environment (timeline, journal, learning roadmap, analytics, goal workspace) must have structure suited to its job while sharing one coherent design language.

---

## 2. Non-Negotiable Technical Protections

1. Preserve Room database schema v5 (`native/app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/5.json`) and migrations `MIGRATION_1_2`..`MIGRATION_4_5`.
2. Preserve Android Keystore cipher (`AndroidKeystoreJournalCipher`), PBKDF2 PIN/biometric lock, encrypted `.scb` backup/restore, and `allowBackup="false"`.
3. Preserve alarm services (`AlarmRingingService`, `HardAlarmActivity`, `AlarmReceiver`, `BootReceiver`), Direct Boot storage (`DeviceProtectedAlarmStore`), and `AlarmWatchdogWorker`.
4. Preserve `applicationId = "io.github.mobinis.cairn"`, release signing config, `AndroidManifest.xml` exported components/permissions, deep link `cairn://auth/callback`, and 4 app shortcuts (`add_block`, `life_systems`, `today_check`, `alarm_health`).
5. Preserve all 12 `SanctuaryRoute` entries, all 14 `GrowthHub` domains, MCP resources (`cairn://*`), plugins/Studio v3, AI Hub/agent harness, OAuth PKCE, and user settings.
6. Never replace real persisted data with mockups, create a duplicate storage/creation layer, push/commit without authorization, or distribute APKs without authorization.
7. Known baseline compile bug to fix once authorized: `CairnWorkflowAndIntegrationQaSuiteTest.kt:583` (`out.assistantMessage.isNotBlank()` → `out.assistantMessage.text.isNotBlank()`).

---

## 3. Implementation Phases & Acceptance Criteria

| Phase | Scope | Key Acceptance Criteria | Status |
|---|---|---|---|
| **Phase 0** | Discovery & baseline | Repo/docs reconciled, feature preservation matrix built, known test defect confirmed, checkpoint docs created, **stop before modifying app source**. | `VERIFIED` (container scope; Git/Gradle unavailable — see verification log) |
| **Phase 1** | Design foundation | Evolve `Color.kt`, `ThemePresets.kt`, `Theme.kt`, `Type.kt`, `CairnDesignKit.kt`, `CairnIcons.kt`, `SanctuaryCozyWidgets.kt`, `SanctuaryDepthWidgets.kt` into warm organic editorial light + warm evening dark themes; contrast-validated; 3 densities (`comfortable`, `compact`, `spacious`); semantic component suite (not one universal card); remove remaining `CairnSectionKicker` usage incrementally. | `IMPLEMENTED — NOT VERIFIED` (33/33 WCAG AA static contrast + syntax PASS; Gradle/device blocked in container) |
| **Phase 2** | Navigation & Home | Clarify 4-destination shell (**Home**, **Plan**, **Grow**, **Reflect**) + contextual Global Quick Add (9 creation types reusing `submitQuickAdd`); map & preserve all 12 `SanctuaryRoute`s, 4 shortcuts, deep links, widget; redesign `TodayScreen.kt` (`Now` / `Agenda` / `Pulse` / `Hubs`) with Phase 1 editorial primitives. | `IMPLEMENTED — NOT VERIFIED` (syntax, skill, contract & contrast checks PASS; Gradle/device blocked in container) |
| **Phase 3** | Time Blocking (Highest Priority) | Chronological timeline as default primary view (not wave/dial/orbital); separate planned vs actual records; outcome states; independent consecutive sub-blocks with separate check-ins; recoverable mandatory end-of-block check-in; per-block hard alarm distinction; unplanned time logging; day/block/sub-block notes linked to journal; compute only active-view projections instead of 7+ simultaneous projections; fix `Square24HourDayGrid.kt` `!!` assertions. | `IMPLEMENTED — NOT VERIFIED` (syntax, skill, contract & zero-`!!` checks PASS; Gradle/device blocked in container) |
| **Phase 4** | Tasks & Goals | Unify/clarify Tasks (active, archive, tags, categories, due dates, limits, notes, goal/block links, history) and Goals (yearly, multi-year, milestones, phases, monthly/weekly/daily cascade, skill links) plus independent Things I Want To Do (places, experiences, ideas, projects, optional conversion). | `IMPLEMENTED — NOT VERIFIED` (syntax, skill, contract & kicker-removal checks PASS; Gradle/device blocked in container) |
| **Phase 5** | Grow | Cohesive overview + Habits (non-punitive), Skills, Learning Roadmap (expandable hierarchy default), Mind Map (structured expandable outline default + optimized cached graph view toggle), and all 14 `GrowthHub` domains preserved. | `IMPLEMENTED — NOT VERIFIED` (syntax, skill, contract & 77-kicker removal checks PASS; Gradle/device blocked in container) |
| **Phase 6** | Reflect | Distraction-free Journal (encryption, drafts, folders, tags, search, entity links preserved), Daily/Weekly/Monthly/Goal Reviews, and progressive Analytics (planned vs actual, distribution, habits, reading, workouts, screen time, heatmaps). | `IMPLEMENTED — NOT VERIFIED` (syntax, skill, contract & kicker-removal checks PASS; Gradle/device blocked in container) |
| **Phase 7** | Remaining Modules | Reminders & Alarm Health Check, Workout Timer (navigation-resilient state), AI Hub (clearly marked network access, integrated calm assistant), Plugins/Studio v3, Settings (10 clean sections preserving all security/recovery controls), Backup & Recovery entry points. | `IMPLEMENTED — NOT VERIFIED` (syntax, skill, contract, zero-`!!` & zero-kicker-call-sites checks PASS; Gradle/device blocked in container) |
| **Phase 8** | Integration & Polish | Cross-module navigation, empty/loading/error states, accessibility (contrast, 48dp targets, semantics, font scale, reduced motion, focus), responsive layouts (360dp phones + tablets), motion tuning, performance profiling. | `IMPLEMENTED — NOT VERIFIED` (syntax, skill, 48dp target, `reducedMotion`, theme hygiene & unused-import checks PASS; Gradle/device blocked in container) |
| **Phase 9** | Final Verification | Fix baseline QA compile bug (`CairnWorkflowAndIntegrationQaSuiteTest.kt:583`), full build (`:app:assembleDebug`), `:app:testDebugUnitTest`, `:app:lintDebug`, Room migration verification, backup/restore, alarm checks, security audit, performance & UI review (CI + device where available). | `IMPLEMENTED — NOT VERIFIED` (static final sweep, security baseline, 916 `@Test` inventory & 8 `Phase*Test.kt` suites PASS; live Gradle/Lint/APK/migration/device checks `BLOCKED` in container) |

---

## 4. Phase 0 Exit Rule
**STOP after Phase 0.** Do not begin Phase 1 or edit any application source code until the user explicitly approves implementation.
