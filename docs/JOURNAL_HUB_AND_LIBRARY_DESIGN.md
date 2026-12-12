# Cairn (BloomQuest) — Journal Hub & Systems Library Functional Design and Data Contracts

**Date:** 2026-12-12  
**Target Release:** v3.5.0 (`versionCode = 36`, Galaxy M31s / Web Companion)  
**Protected Boundary Compliance:** Preserves `src/types/index.ts`, `storagePersistence.ts` (`STORAGE_VERSION = 25`), Room `AppDatabase` v4, and all 7 Web alarm-locked files untouched.

---

## 1. Visual & Brand Alignment (Monochrome + Ink & Ember Resolution)

### Conflict Documented
- The visual baseline uses **Ink & Ember** tokens (`--bg: #F6F5F2`, `--surface: #FFFFFF`, `--text: #111111`, `--primary: #151515` in light mode; `#0C0C0C` / `#161616` / `#F1F0EC` in dark mode) with `--ember` (`#E4572E` / `--ember-text: #B33F1C`) as the single restrained high-intent accent, alongside flat `rounded-xl` cards (`zero-pill` for chips/metrics).
- **Resolution:** Rather than deleting established Ink & Ember tokens blindly, the Journal Hub and Systems Library keep **90%+ calm monochrome Ink & Paper surfaces** (`bg`, `surface`, `surface-sunken`, `line`, `text`, `text-2`), limit `--ember-text` / `--ember` strictly to intentional primary cues (active filters, reading/video completion bars, privacy accent indicators) meeting WCAG AA `>= 4.5:1` text contrast and `>= 44px` (`48dp` Native) touch targets.

---

## 2. Architecture & Data Contracts (No Protected Schema Bump)

### A. Journal Hub Companion Store (`cairn_journal_hub_v1`)
Stored locally in `localStorage` / Companion store alongside existing `AppState.jr` (`JournalEntry[]` in IndexedDB + vault) so protected `AppState` (`STORAGE_VERSION = 25`) and Room `AppDatabase` v4 remain unmodified:

```ts
export type JournalEntryType = 'freewrite' | 'daily_checkin' | 'study_note' | 'cbt_reframe' | 'defusion' | 'review';
export type JournalLinkTargetType = 'goal' | 'roadmap' | 'timeblock' | 'book' | 'video' | 'checkin';

export interface JournalEntityLink {
  targetType: JournalLinkTargetType;
  targetId: string;
  labelSnapshot: string; // Shown if linked entity is later deleted ("Linked item removed" badge)
}

export interface JournalEntryMetadata {
  entryId: string;
  title: string;
  entryType: JournalEntryType;
  createdAtUtc: string; // ISO-8601 UTC
  updatedAtUtc: string; // ISO-8601 UTC
  archivedAtUtc: string | null;
  deletedAtUtc: string | null; // Soft-delete timestamp (Trash recovery before permanent delete)
  links: JournalEntityLink[];
  rewriteOriginalText?: string; // Reserved for future Cloud AI Hub side-by-side diff (S14)
}

export interface JournalDraftState {
  draftId: string;
  editingEntryId: string | null;
  title: string;
  body: string;
  mood: number;
  tagsRaw: string;
  entryType: JournalEntryType;
  links: JournalEntityLink[];
  updatedAtUtc: string;
}
```

### B. Privacy & Boundary Rules (Non-Negotiable)
1. **Home Screen (`TodayScreen`):** Displays ONLY structured count (`X today`) and quick-entry CTA (`Journal Hub`). Zero private journal titles, tags, or prose appear on Home cards, banners, or notifications.
2. **Insights (`StatsScreen`):** Aggregates structured counts / mood levels without scanning or uploading private journal text.
3. **Reference Linking (By ID Only):** Linking a reflection to a Goal, Roadmap Step, Time Block, Book, or Video stores `{ targetType, targetId, labelSnapshot }` inside the private Journal store—never copying private journal sentences back into Goals, Tasks, Reminders, or Library cards.
4. **Deleted Linked Target Handling:** When resolving links, if the referenced target ID no longer exists in host `AppState`, UI renders a calm `"Linked item removed"` notice cleanly alongside `labelSnapshot` without crashing or erasing user writing.
5. **Deterministic Local Tools:** Lieberman Affect Labeling, 8-pattern Beck/Burns CBT checker, and ACT Thought Defusion run 100% deterministically on-device (`cbtReframeEngine.ts`). Planned Cloud AI Gateway (Section 14) remains clearly gated and unimplemented until built with pre-send redaction diffs and side-by-side non-destructive rewrites.

### C. Systems Library Contracts (`libraryResourceEngine.ts`)
- **Exact Reading Percentage Math:** `calcReadingPercent(pagesRead, totalPages)` clamps `pagesRead` into `0..totalPages`, returns `0` when `totalPages <= 0` or `pagesRead <= 0`, returns `100` when `pagesRead >= totalPages`, and uses nearest-integer `Math.round`.
- **Reading Session Guardrails:**
  - Rejects `startPage < 0`, `endPage < startPage`, `endPage > totalPages` (when linked to a shelf book with `totalPages > 0`), `NaN` values, and `pagesRead === 0 && durationMinutes <= 0`.
  - Prevents accidental double-submit duplicate logs within a debounce window (`1200ms` / active submit lock).
- **Sample Content Transparency & Cleanup:**
  - Seeded sample books (`book_carnegie`, `book_boundaries`, `book_crucial_convos`, `book_permission_feel`) and seeded sample videos (`vid_breathing`, `vid_listening`, `vid_boundaries`, `vid_conflict`, `vid_confidence`, `vid_friends`, `vid_eq_emotions`) are clearly badged **`Sample Guide`** / **`Sample Lecture`**.
  - One-click confirmed `"Remove Sample Items"` action filters out uncustomized seeded samples while keeping user-added custom books/videos and reading/video history safe.
- **External Media URL Safety & Honesty:**
  - Validates URLs with `new URL(...)` allowing only `http:` and `https:` protocols (rejects `javascript:`, `data:`, blank, or malformed strings).
  - Clearly discloses `"Opens external link when online; timer, notes & progress stay saved on your device"`—never pretending external YouTube/Vimeo/Web links are offline owned files.

---

## 3. Navigation & Entry Points (Keeping 5 Bottom Tabs)

1. **Bottom Navigation (`BottomNav` — 5 tabs unchanged):** `Home`, `Time Block`, `+`, `Systems`, `Insights`.
2. **Journal Hub Entry Points:**
   - **Home (`TodayScreen`):** Quick Access `Journal` tile + prominent `Write Journal Entry` shortcut (shows no private prose).
   - **Action Sheet (`+`):** Clear `Journal Entry` card opening `Reflect` -> `Journal Hub`.
   - **Systems (`GrowthScreen` / `BookLibraryScreen` / `VideoLibraryScreen`):** `"Write Private Journal Note"` inside Book Study and Video Player creates a draft pre-linked by `bookId` / `videoId` and navigates straight to Journal Hub.
   - **Time Block (`TimeBlockingView`):** Preserves existing session reflection links (`timeBlockingSessionDate`).

---

## 4. Text Wireframes (Mobile 360dp / Web 390px)

### Journal Hub (`Reflect` -> `Journal`)
```
+---------------------------------------------------+
| [Journal Hub]  Local & Private (On-device only)   |
|                              [ + Write Entry ]    |
+---------------------------------------------------+
| [ Search entries, tags, or links...        (X) ]  |
| [Recent] [Calendar] [Linked] [Mood/Type] [Trash]  |
+---------------------------------------------------+
| (Draft Saved locally 14:02)  [Resume] [Discard]   |
+---------------------------------------------------+
| +-- Entry Card (Monochrome Surface + Ink) ------+ |
| | Title or Date Heading · Mood · 14 Dec 2026    | |
| | Entry preview (2-3 lines, clean wrap)         | |
| | [Link: Book / Goal badge]  [#tag] [#focus]    | |
| | [Open]  [Edit]  [Archive]  [Delete]           | |
| +-----------------------------------------------+ |
+---------------------------------------------------+
```

### Systems Library -> Books & Masterclasses
```
+---------------------------------------------------+
| Books & Field Guides    [+ Add Book] [Log Reading]|
| (i) Showing 4 sample guides [Remove Sample Items] |
+---------------------------------------------------+
| +-- Book Card ----------------------------------+ |
| | [Sample Guide] How to Win Friends...          | |
| | Dale Carnegie · Making Friends                | |
| | [=====-------] 120 / 280 pp (43%)             | |
| | [Log Read]  [Schedule]  [Study]               | |
| +-----------------------------------------------+ |
+---------------------------------------------------+
```
