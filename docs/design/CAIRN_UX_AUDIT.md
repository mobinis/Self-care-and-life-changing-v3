# Cairn Evidence-Based UX Audit

- **Phase:** Prompt 1 — Whole-repository UX architecture and complete screen inventory
- **Date:** 2026-12-23
- **Evidence Sources:** Live Kotlin source (`native/app/src/main/`), live React/TypeScript source (`src/`), existing Playwright screenshots (`.playwright-cli/impl11-*.png` from Implementation 11), and Prompt 0 static audit (`docs/implementation/CAIRN_IMPLEMENTATION_STATUS.md`).
- **Verification Caveat:** Local Android runtime rendering, TalkBack, and live device screenshots are **`BLOCKED`** (no JDK 17 / Android SDK / `adb` / emulator / KVM in this container). Code-evidenced findings below distinguish **High** (verified directly in source/screenshot) from **Medium** (layout risk inferred from dimensions/structure pending device verification).

---

## Summary Table

| ID | Severity | Area | Summary | Confidence | Target Prompt |
|---|---|---|---|---|---|
| UX-001 | **High** | Native Top Chrome | 5 × 48dp utility buttons starve title/subtitle on `320dp`/`360dp` phones | High (math + code) | Prompt 2 |
| UX-002 | **High** | Cross-Platform IA | `GrowthHub` canonical owners diverge on 4 hubs (`domains`, `studio`, `lab`, missing `life_atlas`) | High (code) | Prompt 2 / 3 |
| UX-003 | **Medium** | Cross-Platform IA | `urge` belongs to `TODAY` on Native vs `you` on Web; utility routes return `null` on Native vs `you` on Web | High (code) | Prompt 2 |
| UX-004 | **Medium** | Money IA Parity | Money is a full-screen overlay on Native (`moneyPillarOpen`) vs first-class route (`money`) on Web | High (code) | Prompt 3 / 4 |
| UX-005 | **High** | Search & Recall | Native `GlobalSearchOverlay` redirects 8 actions into legacy `GROWTH/*`; Web `CommandPalette` splits Recall route | High (code) | Prompt 3 |
| UX-006 | **High** | Vertical Density | Triple stacked header chrome on primary workspaces (Shell header + Search bar + Workspace title row) | High (code) | Prompt 2 |
| UX-007 | **High** | Maintainability / UX | Oversized monolithic screens (`GrowthScreen.kt` 5,429 lines; `TodayScreen.kt` 3,954; 10 files > 2,000 lines) | High (line counts) | Prompt 3–5 |
| UX-008 | **Medium** | Web Visual Polish | `You -> Profile` `"Core Direction Statement"` uses single-line `<input>` that clips long statements | High (screenshot + code) | Prompt 2 / 4 |
| UX-009 | **Medium** | Web Narrow Header | Money route title truncates (`"Money & V..."` / `"Mon..."`) at `320px`/`360px` viewports | High (screenshot) | Prompt 4 |
| UX-010 | **Low** | Data Hygiene | `InsightsScreen.kt:803` calls `computeWeeklyRhythm` with default empty `journalMetadataById` | High (code) | Prompt 4 / 5 |
| UX-011 | **Medium** | Modal Orchestration | 20+ independent boolean/nullable overlay flags in `MainActivity.kt` risk stacking or state loss | High (code) | Prompt 2 / 3 |
| UX-012 | **Medium** | Accessibility / Touch | Web mobile bottom nav uses `min-h-[44px]` vs Android `48dp` target; verify `1.3x`–`1.5x` font scale | High (code) / Device pending | Prompt 2 / 5 |
| UX-013 | **Medium** | Verification Gap | Android runtime empty, loading, error, lock, dark-mode, and font-scale states unverified on real device | High (env check) | CI / Emulator |
| UX-014 | **Low** | Repo Hygiene | Unused root `package-lock.json` (`176,897` bytes) alongside canonical `bun.lock` | High (Prompt 0) | Maintenance |

---

## Detailed Findings

### UX-001 — Native Header Utility Cluster Starves Title on Narrow Phones
- **Severity:** High · **Confidence:** High (direct code layout math)
- **Location:** `native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/AppShellChrome.kt:179-301, 909-936`
- **Evidence:** On child routes (and `GROWTH` hubs), the header row contains:
  - Back button (`48dp`) + gap (`8dp`) + `CategoryIconTile` (`SM`) + title/subtitle column (`weight(1f)`)
  - Right utility cluster: **5** `HeaderSquareButton`s × `48dp` minimum width + `2dp` gaps = **~248dp** fixed width, plus outer horizontal padding (`24dp`).
  - On a `320dp` or `360dp` phone, the title column receives roughly **0–40dp** after Back + icon tile + 5 utility buttons, causing severe truncation or unreadable `"…"` titles.
- **User Impact:** Users on compact Android phones or at `>= 1.3x` font scale cannot read which screen they are on, violating *Editorial Calm* and *Focus System* orientation rules.
- **Recommended Correction (Prompt 2):** Keep **at most 2–3** primary header utility icons (`Quick Add`, `Search` or `Bell`, `More`) on narrow widths (`< 412dp`), moving `MVD/Low-Energy` and `Light/Dark` cleanly into the top of `SanctuaryMoreMenuSheet` (where they already exist!).
- **Verification Method:** Compact `320dp` & `360dp` Compose layout tests + API 35 emulator screenshots at `1.0x` and `1.5x` font scale.

---

### UX-002 — Cross-Platform `GrowthHub` Ownership Drift (Native vs Web)
- **Severity:** High · **Confidence:** High (direct enum/map comparison)
- **Locations:**
  - Native: `native/app/src/main/java/com/selfcarehero/nativeapp/domain/TodayNavigationEngine.kt:232-324`
  - Web: `src/engines/navigationParityEngine.ts:93-107`
- **Evidence:**

  | Hub ID | Native Owner | Web Owner | Status |
  |---|---|---|---|
  | `domains` | `YOU` (`:238`) | `learn` (`:98`) | **Drift** |
  | `studio` (Transformation) | `YOU` (`:274`) | `plan` (`:96`) | **Drift** |
  | `lab` (Progression Lab) | `YOU` (`:280`) | `plan` (`:97`) | **Drift** |
  | `life_atlas` | `VAULT` (`:316`) | *Absent (13 hubs vs 14)* | **Missing on Web** |

- **User Impact:** Users moving between Android and Web Companion encounter contradictory mental models (e.g., looking for Transformation Studio in *Plan* vs *You*, or Whole-Life Domains in *Learn* vs *You*).
- **Recommended Correction (Prompt 2/3):** Ratify one canonical owner table across both engines:
  - `domains`: `YOU` (whole-life portfolio/identity view) with deep link from `Learn -> Domains` for study lessons.
  - `studio` & `lab`: `PLAN` (long-arc cycles & measurable targets belong with goals/planning).
  - `life_atlas`: `VAULT` (personal records), with read-only summary or explicit "Android-only record viewer" badge on Web until ported.
- **Verification Method:** Parity unit test asserting Native `TodayNavigationEngine.resolveGrowthHubMeta` and Web `GROWTH_HUB_OWNERS` agree on every shared hub ID.

---

### UX-003 — `urge` & Utility Route Bottom-Nav Highlight Mismatch
- **Severity:** Medium · **Confidence:** High (direct code comparison)
- **Locations:**
  - Native: `TodayNavigationEngine.kt:181-186, 420-441` (`urge` -> `TODAY`; `settings`/`reminders`/`ai_hub`/`plugins*` -> `null`)
  - Web: `src/engines/navigationParityEngine.ts:327-363` (`urge` -> `you`; `settings`/`reminders`/`ai_hub`/`plugins*` -> `you`)
- **User Impact:** Bottom-nav active indicator behaves inconsistently across platforms when opening Urge Surfing, Settings, Alarms, AI Hub, or Plugins.
- **Recommended Correction (Prompt 2):** Keep Native's honest `null` highlight for utility routes (so no primary tab falsely glows on Settings/Plugins), and decide `urge` explicitly as **`TODAY`** (it is an in-the-moment calm intervention triggered from Today/Quick Resets).
- **Verification Method:** Navigation unit tests in both Kotlin and TS.

---

### UX-004 — Money Workspace Route vs Full-Screen Overlay Divergence
- **Severity:** Medium · **Confidence:** High (direct code)
- **Locations:**
  - Native: `MainActivity.kt:961-979` (`moneyPillarOpen` -> `MoneyPillarWorkspaceOverlay`, absent from `SanctuaryRoute` 16 entries)
  - Web: `src/engines/navigationParityEngine.ts:320-326`, `src/App.tsx:835` (`route === 'money'`)
- **User Impact:** On Native, Money lacks a dedicated deep-linkable `SanctuaryRoute`, cannot rely on standard `NavHost` back-stack restoration or route history, and must carry custom `BackHandler` logic (`MainActivity.kt:513`).
- **Recommended Correction (Prompt 3/4):** Keep `moneyPillarOpen` working safely during transitional phases (no risky manifest/deep-link breakage), or evaluate promoting Money to a child route under `YOU` with shared `MoneyWorkspaceNavigation` (`Overview · Ledger · Ventures · Learn & Tools`) and direct shortcut handling. Preserve the narrow `< 380dp` 2×2 grid already built in `MoneyPillarScreen.kt:214`.
- **Verification Method:** Route/back-stack round-trip test + Money section switching test.

---

### UX-005 — Global Search & Command Palette Route to Legacy Wrappers / Split Recall
- **Severity:** High · **Confidence:** High (direct code)
- **Locations:**
  - Native: `MainActivity.kt:1018-1069` (`GlobalSearchActionKind` handling)
  - Web: `src/engines/commandPaletteEngine.ts:202` vs `src/engines/navigationParityEngine.ts:187-190, 247-248`
- **Evidence:**
  - On Native, **8 search actions** bounce users into legacy `SanctuaryRoute.GROWTH` hubs instead of canonical workspaces: `OPEN_PLAN_INITIATIVES` (`ROADMAP`), `OPEN_SYSTEMS` (`SYSTEMS`), `OPEN_MINDMAP` (`MINDMAP`), `OPEN_THINGS_LEARNED` (`THINGS_LEARNED`), `OPEN_LIFE_ATLAS` (`LIFE_ATLAS`), `OPEN_LIBRARY`/`OPEN_CLX_PACKAGE` (`LIBRARY`), `OPEN_EXPLORATION` (`EXPLORATION`), `OPEN_WHOLE_LIFE_DOMAIN` (`DOMAINS`).
  - On Web, `hub-recall` in `commandPaletteEngine.ts:202` navigates to `vault?section=records&hub=recall`, whereas `growth?hub=recall` routes to `learn` with `learnResourceMode = 'recall'`.
- **User Impact:** Users clicking search results land inside dense legacy `GrowthScreen` views instead of the calm reconstructed 5-destination workspaces, or end up in two different destinations for "Feynman Recall".
- **Recommended Correction (Prompt 3):** Map search actions to the exact canonical workspace + section first (keeping a subtle `"Open full hub"` secondary button inside the destination if advanced legacy actions remain). Point Web `hub-recall` strictly to `learn` recall mode.
- **Verification Method:** Unit tests covering all `GlobalSearchActionKind` variants and `commandPaletteEngine` actions.

---

### UX-006 — Triple Stacked Header Chrome on Primary Workspaces
- **Severity:** High · **Confidence:** High (direct code)
- **Locations:**
  - Shell header + persistent Search Bar: `AppShellChrome.kt:140-361`
  - Workspace duplicate header + `FlowRow` chips: `PlanHubScreen.kt:129-161`, `LearnHubScreen.kt:154-180`, `VaultHubScreen.kt:147-180`, `YouHubScreen.kt:140-172`
- **Evidence:** On `Plan`, `Learn`, `Vault`, and `You`, above-the-fold vertical height is consumed by:
  1. `SanctuaryHeaderBar` (~60–68dp) showing `"Plan"` + subtitle + 5 icon buttons.
  2. Persistent Search Bar (~56dp) `"Search tasks, goals, lessons, Vault…"` with trailing `"Search"` tag badge.
  3. Workspace `LazyColumn` header item (~84–110dp) repeating `"Plan Workspace"` / `"Learn Workspace"` / `"Vault"` / `"You"` + date/status + wrapped `FlowRow` of 4–6 section chips.
  - Combined fixed + repeated header overhead reaches **~200–240dp** (30–35% of a compact phone screen) before the first actionable card appears.
- **User Impact:** Direct violation of *Monastic Minimal*, *Editorial Calm*, and *Focus System* — crowds the viewport and delays the user's primary next action.
- **Recommended Correction (Prompt 2):**
  - Merge the Search bar into a compact icon trigger inside the top header (or keep it on `Today` only, accessible via magnifying glass everywhere else).
  - Remove redundant `"Plan Workspace"` / `"Learn Workspace"` titles when the top bar already displays `"Plan"` / `"Learn"`; replace with a single calm compact section tab strip + right-aligned date/lock context label.
- **Verification Method:** Viewport above-the-fold measurement (target `<= 128dp` combined chrome before primary content) at `360×780dp` and `412×915dp`.

---

### UX-007 — Oversized Monolithic Screen Files (Density & Stability Risk)
- **Severity:** High · **Confidence:** High (`wc -l` measurements)
- **Evidence (top files in `native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/`):**
  - `GrowthScreen.kt`: **5,429 lines** (contains 10 major hub sections in one file)
  - `TodayScreen.kt`: **3,954 lines**
  - `BecomingStudioSection.kt`: **3,413 lines**
  - `MindMapSection.kt`: **3,289 lines**
  - `PluginVisualEditorScreen.kt`: **3,246 lines**
  - `FieldbookSection.kt`: **2,972 lines**
  - `GrowthHubBodyAndMindMap.kt`: **2,920 lines**
  - `InsightsScreen.kt`: **2,743 lines**
  - `FieldbookModals.kt`: **2,596 lines**
  - `LifeSystemsSection.kt`: **2,570 lines**
  - Total UI screen code across `ui/screens/*.kt`: **81,671 lines**.
- **User Impact:** Monolithic screens accumulate inconsistent card padding, nested chip rows, duplicated empty states, and slower Compose recomposition / debugging cycles.
- **Recommended Correction (Prompts 3–5):** Do **not** rewrite blindly. Extract shared Editorial Calm layout primitives (`SectionFrame`, `PrimaryActionRow`, `MetricQuietRow`, `EmptyStateCard`) in Prompt 2 and apply progressive disclosure / section trimming inside `Today`, `Plan`, `Learn`, `Vault`, `You`, and `Money` without breaking existing engine contracts.
- **Verification Method:** Re-check line counts and visual density after each target prompt; confirm zero raw `Color(0x...)` or `FontWeight.Black` regressions (currently **0 files** in `ui/screens/` & `ui/components/`!).

---

### UX-008 — Web `Core Direction Statement` Single-Line Input Clipping
- **Severity:** Medium · **Confidence:** High (code + Implementation 11 screenshot)
- **Location:** `src/views/YouView.tsx:163-169`
- **Evidence:** `"Core Direction Statement"` renders as `<input type="text" ... />`, horizontally clipping multi-word statements at `1440×900` and mobile widths.
- **User Impact:** Users cannot read or calmly edit their own core life statement.
- **Recommended Correction (Prompt 2/4):** Change to a 2–3 row `<textarea>` matching the calm editorial card styling.
- **Verification Method:** Playwright screenshot at `360px` and `1440px` with a 120-character statement.

---

### UX-009 — Web Narrow Header Money Title Truncation
- **Severity:** Medium · **Confidence:** High (Implementation 11 Playwright screenshots)
- **Location:** `src/App.tsx:485-487`
- **Evidence:** On `320px` and `360px` viewports, `"Money & Ventures"` truncates to `"Mon..."` / `"Money & V..."` beside Back + Search + Quick Add + More controls.
- **Recommended Correction (Prompt 4):** Use concise header label `"Money"` on `< sm` widths while preserving `"Money & Ventures"` on `>= sm` and full subtitle inside the view.
- **Verification Method:** Playwright check at `320×568` and `360×780`.

---

### UX-010 — `InsightsScreen.kt` Omits Optional `journalMetadataById`
- **Severity:** Low · **Confidence:** High (Prompt 0 verification)
- **Location:** `native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/InsightsScreen.kt:803`
- **Evidence:** Calls `CompetenceRhythmEngine.computeWeeklyRhythm(appState, today)` using default `emptyMap()` for `journalMetadataById`, so soft-deleted journal entries in the companion store could still be counted in weekly rhythm unless filtered.
- **Recommended Correction (Prompt 4/5):** Pass the companion store's privacy-safe `metadataById` (respecting lock state) into `computeWeeklyRhythm`.
- **Verification Method:** Unit test verifying trashed journal IDs are excluded when `journalMetadataById` is supplied.

---

### UX-011 — 20+ Independent Overlay / Dialog Flags in `MainActivity.kt`
- **Severity:** Medium · **Confidence:** High (code)
- **Locations:** `MainActivity.kt:252-264, 895-1684`
- **Evidence:** Overlays (`fieldbookOpen`, `englishStudioOpen`, `learningEcosystemOpen`, `moneyPillarOpen`, `showGlobalSearch`, `showActionSheet`, `showRewardStore`, `showLifeToolkit`, `showPocketWinsJar`, `showLifeConstellation`, `showThoughtReframe`, `showEveningShutdown`, `activeWarmContactId`, `showQuickAdd`, `showBreathPacer`, `showFocusSession`, `showCopilot`, `showEcosystemFeed`, `showBackupHub`, `activeCrash`, `activeLoadError`) are managed as separate booleans/nullables rendered sequentially as siblings.
- **User Impact:** Opening one overlay from another (e.g., Global Search -> Money -> Backup) risks subtle z-order layering or unintuitive double-back dismissal.
- **Recommended Correction (Prompt 2/3):** Document strict dismissal precedence and ensure launching a full-screen overlay closes transient sheets (`showActionSheet`, `showGlobalSearch`). Preserve existing state flags to avoid unnecessary ViewModel churn.
- **Verification Method:** `BackHandler` precedence unit test covering stacked overlay states.

---

### UX-012 — Touch Target Parity & Font-Scale Validation
- **Severity:** Medium · **Confidence:** High (code) / Device pending
- **Locations:** `src/App.tsx:870` (`min-h-[44px]` on Web mobile bottom nav) vs `AppShellChrome.kt:911` (`48dp` minimum on Native).
- **Recommended Correction (Prompt 2):** Bump Web mobile bottom-nav buttons to `min-h-[48px]` for consistent thumb ergonomics. Ensure all Native chips/cards gracefully wrap at `1.3x`–`1.5x` system font scale without overlapping icons or clipped text.
- **Verification Method:** Playwright touch-box check on Web; Android `AccessibilityAndScaleComplianceTest` + API 35 emulator font-scale screenshots.

---

### UX-013 — Android Runtime States Unverified in Local Container
- **Severity:** Medium · **Confidence:** High (environment probe)
- **Evidence:** Container lacks JDK 17, Android SDK, `kotlinc`, `gradle`, `adb`, emulator, and `/dev/kvm`. Empty, loading, error, locked, dark-theme, and narrow/tablet layouts on Android have **not** been rendered locally since Prompt 0.
- **Recommended Correction:** Run GitHub Actions `Native Android APK` + `Cairn Android Emulator QA Lab` (API 35 + API 34/26 matrix) after Prompt 0/2 changes; never mark Android UI fixes `VERIFIED` until CI screenshots pass.

---

### UX-014 — Unused Root `package-lock.json`
- **Severity:** Low · **Confidence:** High (Prompt 0 check)
- **Evidence:** `package-lock.json` (`176,897` bytes) sits at repo root alongside canonical `bun.lock` (`bun v1.4.5`). Unreferenced by `.github/`, `scripts/`, or `package.json`.
- **Recommended Correction:** Confirm in maintenance turn whether npm lockfile is intentionally kept; otherwise remove to prevent lockfile confusion.

---

## Strengths Observed (Preserve in Hybrid Redesign)
- **Zero raw colors / extreme font weights in UI files:** Automated check confirmed **`0` files** in `ui/screens/` and `ui/components/` contain raw `Color(0x...)` or `FontWeight.Black`.
- **Privacy-first Vault boundary:** `VaultWorkspaceEngine.kt` enforces strict redaction (zero journal body text/tags/moods leak into Vault summaries; `FLAG_SECURE` applied on Journal privacy view when App Lock is enabled).
- **Honest learning & money copy:** `LearnWorkspaceEngine` refuses to fabricate active lessons; `MoneyPillarEngine` & `MoneyWorkspaceNavigation` cleanly separate Personal vs Business cash and Education vs Ledger.
- **Clean narrow Money nav:** `MoneyPillarScreen.kt:214` already switches cleanly to a 2×2 grid below `380dp` to prevent label clipping.
- **Utility route honesty:** `TodayNavigationEngine.resolveBottomNavGroup` prevents false active-tab highlights on utility screens.
