# AI Current State — Cairn / BloomQuest (v3.5.0)
Last Verified: 2026-12-12 UTC (**JOURNAL HUB & SYSTEMS LIBRARY OVERHAUL COMPLETED & VERIFIED: Web tests `npm test` 51 suites, 400/400 PASS; `verify:alarm-lock` 7/7 PASS; reality audit 23/23 PASS; Playwright Chromium 11 journeys PASS with 0 console errors & 0px overflow on Galaxy M31s 360x800 viewport; Native Kotlin domain engines & screen parity complete on disk with 7/7 files lexically balanced; N-BUG-001 resolved; Durable checkpoint verified at `checkpoints/pre-overhaul-2026-12-12/` (1,572 files OK); Android Gradle compile/APK & physical Galaxy M31s device run BLOCKED in container per user safety boundaries; Cloud AI Hub / Cairn Agent Gateway PLANNED scope; Upstream sync UNCONFIRMED**).

---

## 1. Repository, Git & Toolchain State

| Field | Current Fact | Status |
|---|---|---|
| **Workspace Path** | `/app/applet` (Pre-overhaul durable checkpoint: `/app/applet/checkpoints/pre-overhaul-2026-12-12/`, `1,572` files verified `OK`) | `CONFIRMED` |
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` (`main`) | `CONFIRMED` |
| **Local Workspace `.git` & Sync** | `.git` absent (`NO_GIT`); upstream sync `UNCONFIRMED`. | `UNCONFIRMED` |
| **Native Toolchain & APK (`native/`)** | Native Android Kotlin domain engines (`JournalHubEngine.kt`, `LibraryResourceEngine.kt`) and Compose screens (`ReflectScreen.kt`, `GrowthScreen.kt`, `TodayScreen.kt`) written on disk; `N-BUG-001` resolved; 7/7 files balanced. Gradle APK compilation & physical Galaxy M31s QA remain `BLOCKED` (no JDK 17, Android SDK 36, Gradle, adb in container). | `COMPLETE_ON_DISK` / `BLOCKED` (Gradle Build & Phone QA) |
| **Web Runtime, Build & Tests** | `npm run verify:alarm-lock` **PASS (`7/7`)**; `npx tsc --noEmit` **PASS (`0` errors)**; `npm test` **PASS (`400/400`)** across `51` suites; `npm run build` **PASS**; Playwright browser journeys **PASS** (`0` console errors, `0px` horizontal overflow at `360x800`). | `COMPLETE` (Web) |
| **Expensive-Device Reality Audit** | `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts` **`23/23 PASS`** across `4` suites. | `PASS` (`23/23`) |
| **Protected Boundaries** | All protected boundaries in `AI_PROTECTED_BOUNDARIES.md` (`types/index.ts`, `storagePersistence.ts` `STORAGE_VERSION = 25`, 7 alarm-locked files, Room v4, `alarms/*`, `build.gradle.kts`, `AndroidManifest.xml`) remain untouched. | `CONFIRMED` |

---

## 2. Application & Build Identity

| Surface | Application ID / Package | Namespace | Version | Stack |
|---|---|---|---|---|
| **Official Native Android (`native/`)** | `io.github.mobinis.cairn` (`PROTECTED`) | `com.selfcarehero.nativeapp` (`PROTECTED`) | `versionCode = 36`, `versionName = "3.5.0"` | Kotlin 2.0.21, Jetpack Compose, Room v4, Vault `STORAGE_VERSION = 25` |
| **Web PWA & Preview (`src/`)** | `self-care-hero` | N/A | `3.5.0` | React 19, TypeScript 5.7.3, Vite 6, Tailwind CSS v4 |

---

## 3. Systems & Feature Status
- **Journal Hub:** Local-first, private reflection system with mood check-in (5 levels), Lieberman (2007) affect labeling, Beck (1976) CBT pattern checks, entity links (Goals, Roadmaps, Time Blocks, Books, Videos), diacritic-insensitive (NFD) search, folder filters (Recent, Calendar, Linked, Archived, Trash), Reader modal, and checksummed JSON backup. Privacy-redacted count only (`0 today`) on Home.
- **Systems Library Books:** Custom book creator with emoji covers, reading progress %, live chapter checkbox toggles, and direct "Write Private Note" link to Journal Hub.
- **Systems Library Videos:** Masterclass link saver with strict `http:`/`https:` validation, dynamic lecture counts, linear progress bars with Mark Complete / Reset, offline message, and confirmed sample lecture cleanup.
- **Rule-Based Distiller:** Deterministic, local, independent of AI or network connectivity.
- **Cloud AI Hub & Cairn Agent Gateway:** Planned product scope; reserved in product roadmap.
