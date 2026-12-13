# AI Current State — Cairn / BloomQuest (v3.5.0)
Last Verified: 2026-12-12 UTC (**SECTION 14 CLOUD AI HUB, GOOGLE ACCOUNT SIGN-IN & UNIVERSAL PLATFORMS OVERHAUL COMPLETED & VERIFIED: Web tests `npm test` 51 suites, 416/416 PASS; `verify:alarm-lock` 7/7 PASS; reality audit 23/23 PASS; Kotlin parity & contract audit 5/5 PASS; Playwright Chromium journeys PASS with 0 console errors & 0px overflow across desktop 1440x900 & mobile 390x844; Native Kotlin domain engines & screen parity complete on disk with all Kotlin files lexically balanced; Durable checkpoint verified at `checkpoints/pre-overhaul-2026-12-12/` (1,572 files OK); Native APK compilation cleanly preserved for off-host CI in `.github/workflows/native.yml`**).

---

## 1. Repository, Git & Toolchain State

| Field | Current Fact | Status |
|---|---|---|
| **Workspace Path** | `/app/applet` (Pre-overhaul durable checkpoint: `/app/applet/checkpoints/pre-overhaul-2026-12-12/`, `1,572` files verified `OK`) | `CONFIRMED` |
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` (`main`) | `CONFIRMED` |
| **Local Workspace `.git` & Sync** | `.git` absent (`NO_GIT`); upstream sync `UNCONFIRMED`. | `UNCONFIRMED` |
| **Native Toolchain & APK (`native/`)** | Native Android Kotlin domain engines (`JournalHubEngine.kt`, `LibraryResourceEngine.kt`, `CloudAiHubEngine.kt`) and Compose screens (`ReflectScreen.kt`, `GrowthScreen.kt`, `TodayScreen.kt`, `CloudAiHubDialogContent.kt`) written on disk; `N-BUG-001` resolved; all Kotlin files lexically balanced and verified via `kotlin-parity-and-contract.test.ts`. Container preserves 4GB RAM memory budget without running OOM-prone Gradle daemons. Full APK build cleanly configured for off-host CI in `.github/workflows/native.yml`. | `COMPLETE_ON_DISK` / `DELEGATED_TO_CI` |
| **Web Runtime, Build & Tests** | `npm run verify:alarm-lock` **PASS (`7/7`)**; `npx tsc --noEmit` **PASS (`0` errors)**; `npm test` **PASS (`416/416`)** across `51` suites; `npm run build` **PASS**; Playwright browser journeys **PASS** (`0` console errors, `0px` horizontal overflow at `390x844` and `1440x900`). | `COMPLETE` (Web) |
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
- **Google / Gmail Account Sign-In:** Identity-only authentication via Firebase `GoogleAuthProvider` with zero upfront API key or Google Workspace scope requirements; users can link API keys or Workspace scopes anytime later.
- **Universal AI Platform & Agent Gateway:** Native support for 11 AI platforms (Google Gemini, Alibaba Qwen/DashScope, DeepSeek AI, OpenAI, Anthropic Claude, OpenRouter, xAI Grok, Mistral AI, Groq LPU, Together AI, and Ollama Local), plus custom endpoints and Account / OAuth CLI Bridges (`http://127.0.0.1:8317/v1`).
- **Pre-Flight Redaction Diff & Tool Proposals:** Outgoing prompts pass through a pre-flight redaction engine blocking private journal archives and secrets; tool proposals (goals, roadmaps, reminders, plugins, journal rewrites) require explicit user approval.
- **Journal Hub:** Local-first, private reflection system with mood check-in (5 levels), Lieberman (2007) affect labeling, Beck (1976) CBT pattern checks, entity links, diacritic-insensitive (NFD) search, folder filters, Reader modal, and checksummed JSON backup.
- **Systems Library Books & Videos:** Custom book creator with live chapter toggles, Masterclass video link saver, dynamic lecture counts, linear progress bars with Mark Complete / Reset, and confirmed sample cleanup.
- **Rule-Based Distiller:** Deterministic, local, independent of AI or network connectivity.
