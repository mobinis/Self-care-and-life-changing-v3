# AI Current State — Cairn / BloomQuest (v3.6.0)
Last Verified: 2026-12-15 UTC (**CI #64 & NATIVE COMPILATION REPAIRED + VERIFIED: `kotlinc 2.0.21` frontend check passes with `0` errors across all main Kotlin sources; `domain/`, `plugins/`, `data/`, `ui/theme/` emit `1,315` `.class` files; `34/39` pure-Kotlin & contract JUnit suites (`279/279` tests) PASS; fixed `SanctuaryViewModel.kt` `EcosystemCascadeAndUndoEngine` import, `QuickCreateBlockInput.linkedEntityType/Id`, `CrossHubSynergyEngine.applyReadingLoggedCascade`, `RoomMigrationContractTest` `MIGRATION_4_5`, and hardened `.github/workflows/native.yml`, `.github/workflows/web.yml`, `native/gradle.properties`, `native/app/build.gradle.kts`. Web `verify:alarm-lock` `7/7 PASS`, `npm test` `462/462 PASS`. Full AGP/KSP/Robolectric/Lint/APK runs in GitHub Actions CI.**).

---

## 1. Repository, Git & Toolchain State

| Field | Current Fact | Status |
|---|---|---|
| **Workspace Path** | `/app/applet` (`.git` absent) | `CONFIRMED` |
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` (`main`) | `UNCONFIRMED` (`.git` absent) |
| **Native Toolchain & APK (`native/`)** | External `/opt/` holds OpenJDK `17.0.21.1` + `kotlinc 2.0.21` + Compose `2.0.21` plugin + `android-35.jar` + 68 Maven/AndroidX JARs. Full main frontend (`0` errors), Core bytecode (`1,315` classes), and `34/39` JUnit suites (`279/279`) PASS. Full AGP/KSP/Robolectric (`5` suites), `:app:lintDebug`, `:app:assembleDebug` execute off-host in `.github/workflows/native.yml`; physical Samsung Galaxy M31s QA is `NOT RUN`. | `PARTIAL_LOCAL / CI-GATED` |
| **Web Runtime, Build & Tests** | `npm run verify:alarm-lock` **PASS (`7/7`)**; `npm test` **PASS (`462/462` across `56` suites)**; `compile_applet` & `lint_applet` **PASS (`0` errors)** across `src/`. | `COMPLETE` (Web) |
| **Quality Catalog** | `1,450` granular checks in `docs/quality/catalog/` across 10 modular files (preserved untouched). | `VALIDATED` (`1,450/1,450`) |
| **Protected Boundaries** | `12/12` `alarms/*.kt` files, `7/7` Web `verify:alarm-lock` files, `metadata.json`, `src/types/index.ts`, `storagePersistence.ts` (`STORAGE_VERSION = 25`), Room v5 schema (`schemas/5.json`), `native/debug-only.keystore` intact; `native/local.properties` absent. | `CONFIRMED` |

---

## 2. Application & Build Identity

| Surface | Application ID / Package | Namespace | Version | Stack |
|---|---|---|---|---|
| **Official Native Android (`native/`)** | `io.github.mobinis.cairn` (`PROTECTED`) | `com.selfcarehero.nativeapp` (`PROTECTED`) | `versionCode = 37`, `versionName = "3.6.0"` | Kotlin 2.0.21, Jetpack Compose, Room v5, Vault `STORAGE_VERSION = 25` |
| **Web PWA & Preview (`src/`)** | `self-care-hero` | N/A | `3.6.0` | React 19, TypeScript 5.7.3, Vite 6, Tailwind CSS v4 |

---

## 3. Systems & Feature Status
- **Google / Gmail Account Sign-In:** Identity-only authentication via Firebase `GoogleAuthProvider` with zero upfront API key or Google Workspace scope requirements; users can link API keys or Workspace scopes anytime later.
- **Universal AI Platform & Agent Gateway:** Native support for 11 AI platforms (Google Gemini, Alibaba Qwen/DashScope, DeepSeek AI, OpenAI, Anthropic Claude, OpenRouter, xAI Grok, Mistral AI, Groq LPU, Together AI, and Ollama Local), plus custom endpoints and Account / OAuth CLI Bridges (`http://127.0.0.1:8317/v1`).
- **Pre-Flight Redaction Diff & Tool Proposals:** Outgoing prompts pass through a pre-flight redaction engine blocking private journal archives and secrets; tool proposals (goals, roadmaps, reminders, plugins, journal rewrites) require explicit user approval.
- **Journal Hub:** Local-first, private reflection system with mood check-in (5 levels), Lieberman (2007) affect labeling, Beck (1976) CBT pattern checks, entity links, diacritic-insensitive (NFD) search, folder filters, Reader modal, and checksummed JSON backup.
- **Systems Library Books & Videos:** Custom book creator with live chapter toggles, Masterclass video link saver, dynamic lecture counts, linear progress bars with Mark Complete / Reset, and confirmed sample cleanup.
- **Rule-Based Distiller:** Deterministic, local, independent of AI or network connectivity.
