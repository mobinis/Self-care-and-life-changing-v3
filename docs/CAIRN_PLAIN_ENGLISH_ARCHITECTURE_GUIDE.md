# Cairn (BloomQuest) — Plain-English Architecture & Builder's Guide

**Who this guide is for:** Anyone inspecting, guiding, or safely requesting improvements to Cairn without needing to be a full-time software engineer.

---

## 1. How Cairn Is Put Together (Two Coordinated Apps in One Folder)

Cairn actually lives in **two companion implementations** inside this workspace (`/app/applet`):

1. **The Native Android App (`native/`) — Your Real Phone Deliverable**
   - **Languages used:** **Kotlin** (modern Android programming language) + **Jetpack Compose** (how Android screens, buttons, and cards are drawn without old-style XML layouts) + **Gradle** (`build.gradle.kts`, the tool that compiles Kotlin code into an `.apk` installer file).
   - **What it controls on your Samsung Galaxy M31s:**
     - Real system alarms (`AlarmManager`), Direct Boot lockscreen wake-up (`BootReceiver`, `HardAlarmActivity`), audio playback (`AlarmKlaxonPlayer`), and battery-safe reminders.
     - On-device **Room SQLite database (`AppDatabase`)** + **SettingsDataStore** + **Android Keystore hardware encryption** (`AndroidKeystoreJournalCipher.kt`) so your PIN and private reflections stay encrypted on your phone.
     - Your real app ID: `io.github.mobinis.cairn` (`v3.5.0`).

2. **The Web Companion App (`src/`) — Fast Interactive Preview & Shared Logic Lab**
   - **Languages used:** **TypeScript** (JavaScript with strict safety checks so mistakes get caught before running), **React** (interactive screens built out of reusable components), and **Tailwind CSS** (`src/index.css` styling variables for the monochrome Ink & Ember look).
   - **What it stores:** A local browser database (**IndexedDB** + `localStorage`) inside your device/browser—zero cloud servers are used right now.
   - **Why both exist:** Pure business rules (like reading percentages, journal search, overlap math, or rule-based note extraction) are built and tested rapidly in TypeScript first and mirrored in Kotlin (`native/.../domain/*.kt`) so Web and Android behave identically.

---

## 2. Plain-English Glossary of Technical Terms Used in This Project

| Term | Plain-English Meaning |
|---|---|
| **Pure Logic / Engine** (`src/utils/*.ts` or `native/.../domain/*.kt`) | Rules and math kept separate from buttons/colors (for example: "what percent of a 280-page book is 140 pages?"). Because it doesn't depend on screens, it runs in milliseconds in automated unit tests. |
| **Screen Component** (`src/screens/*.tsx` or `native/.../ui/screens/*.kt`) | What you actually tap and see on screen (Home, Time Block, Systems, Journal Hub, Insights, Settings). |
| **Local Store / Vault / Room DB** | Places your phone or browser saves your data offline. **Protected** means we never casually change database table versions without a carefully tested migration plan, so user data is never corrupted or lost. |
| **JSON & Backup File** | A plain-text data snapshot of your goals, blocks, books, and journal entries that you can export to keep a copy or restore later. |
| **BloomPlugin (`.bloomplugin`)** | Safe mini add-ons built inside Cairn without writing code. They store their own data in an isolated box (`cairn_plugins_v1`) and are **strictly forbidden** from touching your alarms, PIN, or private journal. |
| **Vite vs Gradle** | **Vite** builds the fast Web preview (`npm run build`). **Gradle** builds the real Android APK (`./gradlew :app:assembleDebug`). They are completely separate build tools! |
| **Playwright (`playwright-cli`)** | An automated browser robot that taps buttons, types text, reloads the page, resizes to phone width (`360x800` for Galaxy M31s), and checks for console errors or clipped text. |
| **Deterministic Rule-Based Distiller** | A rule-based note organizer inside Plugins (`Second Brain`) that extracts bullets/tasks using local text patterns—**100% offline, zero AI, zero network**. |
| **Cloud AI Hub (Planned Milestone)** | A planned future system that will let you connect/switch AI providers with strict redaction previews before anything leaves your phone. Not built yet; keeping it clearly marked "Planned" prevents fake claims. |

---

## 3. File Map: What Belongs Where (And What Must Not Be Mixed)

| Folder / File | What Belongs Here | What Does NOT Belong Here |
|---|---|---|
| `src/utils/journalHubEngine.ts` | Private journal search, drafts, archive/trash, date helpers, link validation | UI HTML/buttons, network calls, copying journal text onto Home |
| `src/utils/libraryResourceEngine.ts` | Book page % math, reading validation, sample detection/cleanup, URL validation | Direct DOM manipulation or UI modals |
| `src/components/journal/` & `src/screens/ReflectScreen.tsx` | Journal Hub UI (editor, mood check-in, search, filters, archive/trash, CBT tools) | Direct database schema hacks or leaking journal text into analytics |
| `src/screens/BookLibraryScreen.tsx` & `VideoLibraryScreen.tsx` | Books & Masterclasses UI, Study view, sample banner, external link disclosures | Pretending external YouTube links are offline files |
| `src/screens/TodayScreen.tsx` | Calm Home command view, quick actions, counts (`X today` journal count) | Full journal prose, private writing previews, raw alarm scheduling edits |
| `native/.../domain/` | Kotlin mirrors of pure logic (`JournalHubEngine.kt`, `LibraryResourceEngine.kt`, etc.) | Android Context, UI views, or network calls |
| `native/.../alarms/*`, `native/.../data/*`, `src/types/index.ts`, `storagePersistence.ts` | **PROTECTED BOUNDARIES** (AlarmManager, Direct Boot, Room v4, Vault v25) | Experimental tweaks without explicit approval and migration tests |

---

## 4. How to Run Checks & Verify Safely

- **Verify protected alarm files weren't touched:** `npm run verify:alarm-lock`
- **Validate the 1,450-item quality check catalog:** `node scripts/validate-quality-catalog.mjs`
- **Run all fast Web logic & regression unit tests:** `npm test`
- **Run only Journal Hub & Library unit tests:** `npx tsx --test tests/journal-hub.test.ts tests/library-books-videos.test.ts`
- **Check TypeScript safety & compile Web build:** `npx tsc --noEmit && npm run build`
- **Build & test the real Android app (requires JDK 17 + Android SDK 36 workstation or GitHub Actions):**
  `cd native && ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`

---

## 5. Safe Ways to Request & Review Changes (And Common Mistakes to Avoid)

### Safe Request Habit
1. Ask for **one focused area at a time** (e.g., *"Fix reading page math and add a Book Study test"* rather than *"Rewrite all 40 screens at once"*).
2. Expect a **checkpoint backup first** before edits begin.
3. Ask to see **exact proof**: unit test pass counts, real screenshots (`360x800` phone width), and clear disclosure of anything blocked (such as APK compilation when Android SDK isn't installed here).

### Common Pitfalls This Guide Protects Against
- **Mistake 1: Confusing a nice Web preview screenshot with a working Android APK.** Always check whether Gradle + device testing ran.
- **Mistake 2: Mixing private journal text into Home cards or AI prompts.** Keep private reflection behind `Reflect / Journal Hub` and require explicit preview + redaction before any future cloud call.
- **Mistake 3: Letting example books/videos masquerade as user records.** Always label sample items and offer an easy way to clear them.
- **Mistake 4: Editing protected alarm/database files casually.** Always keep Room `v4`, Vault `v25`, and Direct Boot alarm files locked unless doing a dedicated, approved migration.
