# BQ-001: Existing Project Audit and Verified Baseline Report

**Project**: BloomQuest (SelfCare Hero / Hero OS)  
**Task ID**: BQ-001  
**Status**: COMPLETE (Audit Only — Zero Code/Data Modifications)  
**Date**: November 3, 2026  
**Auditor**: Lead Systems & Verification Engineer  
**Canonical Specification Reference**: `BloomQuest_Canonical_Project_Specification_6215b133.md`  
**AI Instructions Reference**: `BloomQuest_AI_Instructions_Prompt_54710b31.md`  

---

## 1. Executive Summary & Audit Scope

This audit evaluates the codebase provided for **BloomQuest** (imported from repository `mobinis/Self-care-and-life-changing-v3` with historical assets under `com.selfcare.hero.core` / `SelfCareHeroHardwareDB`). 

Per **BQ-001**, the sole objective of this phase is to:
1. Thoroughly inspect and verify the physical repository structure, build configuration, native and web components, and runtime environments.
2. Characterize the architecture, persistence layers, and hardware abstraction model.
3. Identify all existing functional modules, anomalies, discrepancies, risks, and hard blockers.
4. Establish a deterministic test/build verification baseline.
5. Guarantee that **no application source code, configuration, or user data files are altered** during this audit.

---

## 2. Source Structure & File Inventory Verification

The workspace contains **3 distinct runtime/packaging representations** spanning web and native Android stacks:

```
/ (Workspace Root)
├── src/                               # Primary Web SPA (Vite + React 19 + TypeScript + Tailwind)
│   ├── components/                    # Modular UI components (Dashboard, Analytics, Skills, Modals, etc.)
│   ├── context/AppContext.tsx         # Central application state manager & reducer
│   ├── services/                      # Hardware persistence, audio synthesis, PWA, sync engines
│   ├── types/                         # TypeScript interfaces (Urge, Task, Skill, Character, etc.)
│   ├── utils/                         # Time blocking engine, analytics, XP calculator, math
│   ├── App.tsx                        # Root layout, navigation router, bottom nav, drawer
│   └── main.tsx                       # Web SPA entry point
├── app/                               # Native Android Jetpack Compose + Room Subproject
│   ├── build.gradle.kts               # Android application gradle build script (package com.example.selfcarehero)
│   └── src/main/java/...              # Native Kotlin implementations (Room DB, DAOs, ViewModels, Widgets)
│       ├── MainActivity.kt            # Jetpack Compose activity hosting BloomQuestWebViewScreen via WebViewAssetLoader
│       ├── data/                      # Room entities (UrgeEntity, BookNoteEntity) and DAOs
│       ├── viewmodel/                 # Native Android ViewModels
│       └── widget/                    # Native Android AppWidgetProvider
├── android/                           # Capacitor Android Hybrid Wrapper
│   ├── app/build.gradle               # Capacitor Android Gradle build (applicationId "com.selfcare.hero.core")
│   └── src/main/java/.../MainActivity.java # Capacitor BridgeActivity wrapper pointing to built web dist
├── public/                            # Static web assets, icons, audio, and documents
│   ├── selfcare-hero-os.html          # Standalone single-file zero-dependency PWA version (78 KB)
│   ├── downloads/                     # Download target directory (contains .sha256 checksums, README)
│   └── assets/aistudio/               # Uploaded spec documents, screenshots, and configs
├── capacitor.config.ts                # Capacitor configuration (appId: com.selfcare.hero.core, webDir: dist)
├── vite.config.ts                     # Vite build configuration (Tailwind, PWA plugin, port 3000)
├── package.json                       # Node dependencies and build scripts
└── metadata.json                      # AI Studio environment metadata and capabilities
```

### Key Inventory Findings
1. **Source Tree Completeness**: The web source tree in `/src` is complete, cleanly structured, and has zero missing dependencies.
2. **Missing `.git` Repository**: The workspace root does **not** contain a `.git` directory (`fatal: not a git repository`). All Git history and branch metadata were stripped prior to workspace ingestion.
3. **Missing `.github` Workflows**: Automated CI/CD workflows (such as `.github/workflows/build-apk.yml`, cited in `README.md` and `AI_HANDOFF.md`) are absent from the filesystem.
4. **Pre-built Archives**: Root includes `bloomquest-release.zip` (5.8 MB) and `bloomquest-dist-web.zip` (5.8 MB), both containing compiled web static assets (`dist/`), but no pre-compiled Android `.apk` binary exists on disk (only `BloomQuest-Restored-Checkpoint.apk.sha256` is present).

---

## 3. Architecture & "Triple Identity" Analysis

The project exhibits three co-existing architectural implementations of BloomQuest:

1. **Primary Operational Application (Web SPA / PWA)**:
   - **Framework**: React 19.0.0, Vite 6.2.0, TypeScript 5.8.2, Tailwind CSS (via `@tailwindcss/vite` / `@tailwindcss/postcss`).
   - **Entrypoint**: `index.html` -> `/src/main.tsx` -> `/src/App.tsx`.
   - **Status**: **Fully functional, compiles cleanly, lint clean.** This is the live application running on `localhost:3000`.

2. **Native Android Container (Jetpack Compose + Room)**:
   - Located in `/app`. Contains Kotlin Room database schemas (`UrgeDatabase.kt`, `UrgeDao.kt`, `BookNoteDao.kt`) and native widgets.
   - However, `MainActivity.kt` uses AndroidX Webkit `WebViewAssetLoader` to render `https://appassets.androidplatform.net/assets/web/index.html` inside a Compose `AndroidView`, delegating the UI back to the built web app.

3. **Capacitor Hybrid Container**:
   - Located in `/android`. Standard Capacitor 7 Android shell configuring `com.selfcare.hero.core` to wrap `webDir: "dist"`.

4. **Standalone Single-File PWA**:
   - `/public/selfcare-hero-os.html` is an independent, 78 KB self-contained HTML/JS version of the OS.

---

## 4. Data Persistence & Hardware Storage Architecture

Data persistence in the primary web application is managed via a resilient two-tier hardware persistence service (`/src/services/storagePersistence.ts`):

- **Tier 1 — IndexedDB (`SelfCareHeroHardwareDB`)**:
  - Database: `SelfCareHeroHardwareDB` (Version 1).
  - Object Store: `hardware_persistence`.
  - Key: `variantId` (defaulting to `"default"`).
  - Handles large asynchronous state snapshots, logs, and offline persistence.
- **Tier 2 — Capacitor Preferences / LocalStorage Mirror**:
  - Uses `@capacitor/preferences` on native platforms; falls back to synchronous `localStorage`.
  - Primary Key: `selfcare_hero_${variantId}_hardware_state`.
  - Legacy/Mirror Key: `bloomquest_state_v19`.
  - Schema Version: **v19** (`STORAGE_VERSION = 19`). Includes dynamic schema migration hooks (`migrateState`).

### Critical Persistence Isolation Finding:
- **Time-Blocking Subsystem Storage Split**:
  - The time-blocking task state (`TimeBlockTask[]`) is managed independently inside `/src/utils/timeBlockingEngine.ts` and stored under `localStorage.getItem("sch_timeblocking_v1")`.
  - It is **not** currently integrated into the unified `AppState` snapshot or exported during unified JSON backups (`exportStateToJson()`). 
  - *Risk*: A full JSON backup/restore or hardware snapshot wipe will lose time-blocking task history unless reconciled.

---

## 5. Build Verification, Commands, & Environment Assessment

### Runtime Environment
- **OS**: Linux x64 (container environment).
- **Node.js**: `v22.23.3`.
- **npm**: `10.9.9`.
- **Java / JDK**: **NOT INSTALLED** (`java: not found`).
- **Android SDK / Gradle**: Android SDK is not mounted; `./gradlew` permissions are `-rw-r--r--` (lacks execute bit), and execution fails due to absent JDK.

### Build Verification Results
| Target / Tool | Command / Action | Output / Result | Status |
| :--- | :--- | :--- | :--- |
| **TypeScript Typecheck** | `tsc --noEmit` (`lint_applet`) | Exit 0 — zero errors | **PASSED** |
| **Web Production Build** | `npm run build` (`compile_applet`) | `vite build` completed in 1.49s; bundle generated in `/dist` | **PASSED** |
| **Dev Server** | `Vite v6.2.0` on port 3000 | Responsive, serving UI, HMR disabled per environment | **PASSED** |
| **Native Gradle Build** | `./gradlew assembleDebug` | Exit 126 (`java: not found`, permissions `-rw-r--r--`) | **ENVIRONMENT LIMITATION** |
| **Git Tracking** | `git status` | Exit 128 (`not a git repository`) | **EXPECTED IN ARCHIVE** |

---

## 6. Existing Features & Functional Register Overview

The active web application implements an extensive suite of gamified self-care tools:
1. **Urge Logging & Delay Engine**: Relapse timer, urge counter, distress scale (1-10), triggering context selector, dopamine detox challenge, emergency hotline modal.
2. **Daily Routine & Task Execution**: Gamified routine checklist with auto-XP rewards, completion streaks, and confetti/sound triggers.
3. **Time-Blocking Matrix**: Visual 24-hour schedule grid, task allocation, active interval tracking, split-storage persistence.
4. **Skills Mind Map & Progression**: Categorized skill nodes (Mental, Physical, Social, Craft) with XP thresholds and level-up calculators.
5. **Interactive 3D Avatar (Three.js)**: Procedural canvas rendering customizable character models, equipment, and level tier visualizations.
6. **Looks & Life Maxing Hub**: Multi-dimensional lifestyle leveling (grooming, posture, skincare, fitness, sleep tracking).
7. **Multi-Heatmap Analytics**: Matrix heatmaps displaying habit consistency, urge intensity, and completion velocity over monthly/annual cycles.
8. **Offline AI Copilot**: Rule-based, offline-first contextual coach offering personalized guidance without external network requests.
9. **Hardware Data Portability**: JSON export/import with schema migration v19, IndexedDB backup verification, and simulated cloud sync.

---

## 7. Verified Anomalies, Gaps, Risks, and Blockers

### Blocker 1: In-Container Native Android Builds
- **Finding**: The execution container does not provide a Java Development Kit (`java: not found`) or Android SDK build tools.
- **Impact**: Native APK compilation (`./gradlew assembleDebug`) cannot be performed directly inside the AI Studio web container.
- **Resolution**: Native packaging must continue via GitHub Actions CI or local workstation build workflows. The web build (`dist/`) compiles cleanly and serves as the authoritative source bundle for Capacitor/Android WebView embedding.

### Anomaly 1: Missing Downloadable APK Binary
- **Finding**: While `BloomQuest-Restored-Checkpoint.apk.sha256` and export modals exist, the `.apk` file itself is not present on disk in `public/downloads/`.
- **Impact**: The UI's APK export modal currently links to an ephemeral third-party upload link (`https://litter.catbox.moe/padekz.apk`).
- **Mitigation**: Once CI builds run or static distribution is refreshed, a persistent release artifact should be hosted properly or exported as a zip bundle.

### Anomaly 2: Package Name & Firebase Configuration Divergence
- **Finding**: 
  - `capacitor.config.ts`: `appId: "com.selfcare.hero.core"`
  - `app/build.gradle.kts`: `namespace = "com.example.selfcarehero"`
  - `android/app/build.gradle`: `applicationId "com.selfcare.hero.core"`
  - `google-services_d259b57a.json`: `package_name: "Istabart.self.hero"`, project `gen-lang-client-0884523962`
  - `firebase-applet-config.json`: project `gen-lang-client-0676427616`
- **Impact**: While not breaking web execution, this divergence will cause authentication or FCM registration failures if native Android Firebase services are activated without alignment.

### Risk 1: Separate Storage for Time Blocking
- **Finding**: Time blocking data lives in `sch_timeblocking_v1` in `localStorage` outside of `storagePersistence.ts`.
- **Impact**: Full backup and restore operations do not encompass time blocking tasks.

---

## 8. Baseline Verification Table

| Check Item | Verified State | Notes |
| :--- | :--- | :--- |
| **Web Compilation** | **PASS** | `npm run build` succeeds without warnings or errors. |
| **Type Integrity** | **PASS** | `tsc --noEmit` returns zero diagnostic errors. |
| **Dev Server** | **PASS** | Actively running on `http://localhost:3000`. |
| **IndexedDB Hardware Persistence** | **PASS** | Schema v19 operational; fallback to localStorage functional. |
| **Core UI Routes** | **PASS** | All primary tabs (Dashboard, Analytics, Skills, Looksmaxing, Time Blocking) load without crashes. |
| **User Data Integrity** | **PRESERVED** | No state was deleted, migrated, or corrupted during audit. |
| **Code Modifications** | **ZERO** | Strictly read-only audit conducted. |

---

## 9. Explicit Confirmation of Zero Modifications

I explicitly confirm that **zero application source files, styles, assets, configuration parameters, or existing user records were altered or deleted** during this task. The project remains in its pristine pre-audit state.

---

## 10. Session Handoff & Next Milestone

- **Completed Task**: `BQ-001 — Existing Project Audit and Verified Baseline`
- **Authorized Next Task**: `BQ-002 — Feature Register and Regression-Test Baseline`
- **Action**: In accordance with the AI Instructions Prompt, work is now paused. Awaiting explicit user approval before proceeding to BQ-002.
