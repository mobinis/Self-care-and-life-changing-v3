# AI Current State — Cairn / BloomQuest (v3.5.0)
Last Verified: 2026-12-13 UTC (**WHOLE-APP NATIVE ANDROID DIAGNOSIS & OVERHAUL STATICALLY VERIFIED: Plan written in `docs/quality/WHOLE_APP_NATIVE_DIAGNOSIS_AND_OVERHAUL_PLAN_2026-12-13.md`; extracted `CopilotRoutingAndBreathEngine.kt`, added `WholeAppOverhaulAndRoutingTest.kt`, deleted dead `ui/components/PluginDeclarativeRenderer.kt`, repaired Copilot routing, persisted Breath XP, `lockReviews` PIN gate on Insights, Quick Alert pause/delivery clarity, Cloud AI reset/offline clarity, Growth Hub grouping, plain-language copy, and dialog `verticalScroll`+`imePadding`. Static Kotlin balance `149/149`, `verify:alarm-lock` `7/7`, `15/15` protected hashes intact; Native Gradle/JVM/APK `BLOCKED` in this container (no JDK/SDK/Gradle/adb)**).

---

## 1. Repository, Git & Toolchain State

| Field | Current Fact | Status |
|---|---|---|
| **Workspace Path** | `/app/applet` (External baseline: `/tmp/cairn-checkpoints/cairn-wholeapp-baseline-2026-12-13.tar.gz`) | `CONFIRMED` |
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` (`main`) | `UNCONFIRMED` (`.git` absent) |
| **Native Toolchain & APK (`native/`)** | No JDK, `kotlinc`, Android SDK, Gradle, or `adb` installed in this container (installation withheld unless authorized). Static Kotlin balance (`149/149` files) & contract checks pass; Native Kotlin compilation, JUnit execution (`WholeAppOverhaulAndRoutingTest` + `37` suites), Lint, APK build, and Samsung Galaxy M31s hardware testing remain **`BLOCKED` / `NOT RUN`**. | `BLOCKED` / `NOT RUN` |
| **Web Runtime, Build & Tests** | `npm run verify:alarm-lock` **PASS (`7/7`)**; `compile_applet` & `lint_applet` **PASS (`0` errors)** across `src/`. | `COMPLETE` (Web) |
| **Quality Catalog** | `1,450` granular checks in `docs/quality/catalog/` across 10 modular files (preserved untouched). | `VALIDATED` (`1,450/1,450`) |
| **Protected Boundaries** | All `15/15` protected SHA-256 boundaries (`AndroidManifest.xml`, `build.gradle.kts`, `data/AppDatabase.kt`, `data/Entities.kt`, `data/SanctuaryDao.kt`, `data/SanctuaryRepository.kt`, `data/SettingsDataStore.kt`, `data/AndroidKeystoreJournalCipher.kt`, `data/AlarmInstanceMapper.kt`, `domain/DirectBootAlarmCodec.kt`, `domain/PinSecurityAndBackupEngine.kt`, `domain/EncryptedBackupAndCopilotEngine.kt`, `metadata.json`, `src/types/index.ts`, `src/services/storagePersistence.ts`) remain byte-identical. | `CONFIRMED` |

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
