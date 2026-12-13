# AI Current State — Cairn / BloomQuest (v3.5.0)
Last Verified: 2026-12-13 UTC (**FULL AUDIT, 1,450 QUALITY CHECK CATALOG & DEFECT REPAIRS VERIFIED: Executed full-codebase dead code cleanup, resolved DEF-WEB-003 [bar chart overflow], DEF-SEC-002 [video link sanitization], DEF-SEC-001 [SSRF protection], DEF-WEB-001 [fallback catalog], DEF-WEB-002 [proposal idempotency], DEF-NAT-003 [undo status], DEF-NAT-004 [plugin draft fields], generated 1,450 granular quality checks across 10 modular files in docs/quality/catalog/, verified verify:alarm-lock [7/7], npx tsc --noEmit [0 errors], and npm test [461/461 PASS across 57 suites]**).

---

## 1. Repository, Git & Toolchain State

| Field | Current Fact | Status |
|---|---|---|
| **Workspace Path** | `/app/applet` (Pre-audit durable checkpoint: `/app/applet/checkpoints/pre-audit-2026-12-13/`, verified `OK`) | `CONFIRMED` |
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` (`main`) | `CONFIRMED` |
| **Local Workspace `.git` & Sync** | `.git` absent (`NO_GIT`); upstream sync `UNCONFIRMED`. | `UNCONFIRMED` |
| **Native Toolchain & APK (`native/`)** | Native Android Kotlin domain engines (`EntityRelationEngine.kt`, `VirtueEngine.kt`, `GrowthScienceEngine.kt`, `JournalHubEngine.kt`, `LibraryResourceEngine.kt`, `CloudAiHubEngine.kt`), `SanctuaryViewModel.kt`, modularized Compose screens, `CairnIcons` vectors, and unit contract tests updated on disk. Native Gradle compilation/JUnit execution runs off-host in CI (JDK/Android SDK/Gradle not installed in container; checks honestly reported as `BLOCKED`). | `COMPLETE_ON_DISK` / `DELEGATED_TO_CI` |
| **Web Runtime, Build & Tests** | `npm run verify:alarm-lock` **PASS (`7/7`)**; `npx tsc --noEmit` **PASS (`0` errors)**; `npm test` **PASS (`461/461`)** across all `57` suites; `scripts/validate-quality-catalog.mjs` **PASS (`1,450` checks)**; Playwright browser verification clean. | `COMPLETE` (Web) |
| **Quality Catalog** | `1,450` granular checks in `docs/quality/catalog/` across 10 modular files (all 17 required fields strictly populated). | `VALIDATED` (`1,450/1,450`) |
| **Protected Boundaries** | All protected boundaries in `AI_PROTECTED_BOUNDARIES.md` (`types/index.ts`, `storagePersistence.ts` `STORAGE_VERSION = 25`, 7 alarm-locked files, Room v4, `alarms/*`, `data/*`, `schemas/*`, `build.gradle.kts`, `AndroidManifest.xml`, `metadata.json`) remain untouched. | `CONFIRMED` |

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
