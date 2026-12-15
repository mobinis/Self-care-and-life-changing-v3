# AI Current State — Cairn / BloomQuest (v3.6.0)
Last Verified: 2026-12-15 UTC (**CI RUN #65 GREEN + DIRECT `.apk` WORKFLOW & REPO OPTIMIZED: GitHub Actions Run #65 passed `:app:testDebugUnitTest`, `:app:lintDebug`, and `:app:assembleDebug` (`Cairn-v3.6.0-debug.apk`, `28,342,638` B, SHA-256 `a4bac7f9...`). Upgraded `.github/workflows/native.yml` & `web.yml` to Node 24 actions (`@v7`/`@v6`, `cache-cleanup: on-success`), merged test+lint+debug APK into a single Gradle daemon invocation, added `latest-apk` GitHub Release direct `.apk` download + uncompressed `upload-artifact@v7` (`archive: false`), removed ~96 MB of repo/workflow bloat (`build-apk.yml`, `android/`, `capacitor.config.ts`, `dev-dist/`, root screenshots, stale `app/src/main/assets/web/assets/` & legacy `public/downloads/` zips), and codified permanent Section 15 GitHub APK Playbook in `AI_CORE_OPERATING_RULES.md`.**)

---

## 1. Repository, Git & Toolchain State

| Field | Current Fact | Status |
|---|---|---|
| **Workspace Path** | `/app/applet` (`.git` absent) | `CONFIRMED` |
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` (`main`) | `CONFIRMED` |
| **Native Toolchain & APK (`native/`)** | Run #65 built & verified `Cairn-v3.6.0-debug.apk` in GitHub Actions; subsequent workflow optimization in `.github/workflows/native.yml` adds direct `.apk` release publishing (`latest-apk`) + `upload-artifact@v7` (`archive: false`). Local container verifies `kotlinc 2.0.21` (`0` errors, `1,315` core classes) & `34/39` JUnit suites (`279/279`). Physical Samsung Galaxy M31s hardware QA is `NOT RUN`. | `CI-VERIFIED / WORKFLOW-UPGRADED` |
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
