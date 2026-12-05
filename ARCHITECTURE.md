# BloomQuest — Technical & Systems Architecture

**Document Type:** Core Engineering & Systems Architecture  
**Document Status:** Canonical Baseline  
**Framework:** React 19 SPA, TypeScript 5.7, Vite 6, Tailwind CSS v4  
**Runtime:** Browser Web App (Offline PWA) & Android Hybrid APK (Capacitor 6)  
**Persistence:** Local-first dual-tier storage (IndexedDB Layer 1 + LocalStorage/Capacitor Preferences Layer 2)  
**State Pattern:** Single Root React Context (`AppContext.tsx`) with reactive action dispatchers  

---

## 1. System Overview & Conceptual Model

BloomQuest is engineered as a single interconnected, offline-first personal life operating system. Rather than siloing productivity, calisthenics, journaling, and habit tracking into separate sub-apps, BloomQuest revolves around a shared entity relationship graph:

```text
               ┌────────────────────────────────────────┐
               │    Life Domains (Looks & Life Max)     │
               └───────────────────┬────────────────────┘
                                   │ links to
                                   ▼
               ┌────────────────────────────────────────┐
               │                 Goals                  │
               └───────┬───────────┬────────────┬───────┘
                       │           │            │
         ┌─────────────┘           │            └──────────────┐
         ▼                         ▼                           ▼
┌────────────────┐        ┌─────────────────┐        ┌──────────────────┐
│     Skills     │        │ Habits/Routines │        │  Tasks & Actions │
│ (Radial Trees) │        │ (Anchors & Reps)│        │ (Checklists/Tags)│
└────────┬───────┘        └────────┬────────┘        └─────────┬────────┘
         │                         │                           │
         └─────────────────┐       │       ┌───────────────────┘
                           ▼       ▼       ▼
                       ┌───────────────────────┐
                       │      Time Blocks      │
                       │ (Day, Week, Focus)    │
                       └───────────┬───────────┘
                                   │ emits
                                   ▼
                       ┌───────────────────────┐
                       │    Progress Events    │
                       │ (Heatmaps & Analytics)│
                       └───────────────────────┘
```

---

## 2. Directory Structure & Module Boundaries

The codebase follows a modular, feature-oriented structure with strict separation of pure business logic from UI components:

```text
/
├── public/                     # Static web assets, manifest, PWA icons, downloads
│   ├── assets/                 # Brand assets and design specifications
│   ├── downloads/              # Pre-generated APK downloads and documentation
│   └── favicon.png             # App favicon
├── src/
│   ├── components/             # Reusable UI components & modals
│   │   ├── modals/             # Global overlay modals & feature tools
│   │   │   ├── OfflineAiCopilotModal.tsx     # WebGPU/WASM model switcher & downloader
│   │   │   ├── WorkoutPlayerModal.tsx        # Active calisthenics audio-guided player
│   │   │   ├── AdaptiveReminderCenterModal.tsx # Multi-day alarm manager & audio test
│   │   │   ├── ActiveRecallModal.tsx         # Spaced repetition flashcard engine
│   │   │   └── ... (16 total modals)
│   │   ├── BottomNav.tsx       # 5-tab primary navigation bar
│   │   ├── FloatingActionButton.tsx # Center floating speed dial (+)
│   │   ├── Header.tsx          # App header with streak badge, XP, and quick icons
│   │   └── Toast.tsx           # Global notification toast container
│   ├── context/
│   │   └── AppContext.tsx      # Root state container, reducers, and auto-backup
│   ├── data/
│   │   └── seedData.ts         # Initial AppState factory (schema v19)
│   ├── screens/                # Primary tab navigation screens
│   │   ├── TodayScreen.tsx     # Daily Three pillars, anti-goals, brain dump, habits
│   │   ├── GrowthScreen.tsx    # Sub-tabs: Habits, Calisthenics, Mind Map, Reading, Alarms
│   │   ├── ReflectScreen.tsx   # Sub-tabs: Journal, Gratitude, Evening Reflection, Virtues
│   │   ├── InsightsScreen.tsx  # Analytics, heatmaps, habit-mood uplift, snapshots
│   │   └── UrgeSurfingScreen.tsx # 60fps wave canvas, somatic pacer, DBT tags
│   ├── services/               # Pure business logic engines (zero UI dependencies)
│   │   ├── analyticsEngine.ts        # Correlation calculations & pillar distributions
│   │   ├── copilotEngine.ts          # Offline AI models, tool caller, blueprint generator
│   │   ├── dateUtils.ts              # Normalized ISO date utilities & offset calculations
│   │   ├── sm2Algorithm.ts           # SuperMemo SM-2 spaced repetition engine
│   │   ├── soundHaptics.ts           # Web Audio API synthesizers (chimes, brown noise)
│   │   ├── storagePersistence.ts     # Dual-tier IndexedDB + LocalStorage engine
│   │   └── timeBlockingEngine.ts     # Slot calculators, overlap detectors, time formatting
│   ├── types/
│   │   └── index.ts            # Canonical TypeScript entity interfaces & AppState
│   ├── App.tsx                 # Root layout, modal router, and error boundary
│   ├── index.css               # Tailwind CSS v4 directives & glassmorphism utilities
│   └── main.tsx                # React DOM entry point
├── tests/
│   └── regression-baseline.test.ts # 22 automated pure-logic unit tests
├── capacitor.config.ts         # Capacitor hybrid mobile packaging configuration
├── vite.config.ts              # Vite bundler configuration & PWA manifest setup
└── package.json                # Project dependencies, scripts, and build targets
```

---

## 3. State Management & Data Flow Architecture

### Single State Tree Pattern (`AppContext.tsx`)
- All primary app entities are stored in a single unified `AppState` object (version 19).
- The state is exposed via React Context (`useApp()` hook).
- Actions are dispatched via strongly-typed handler methods (e.g. `completeHabit`, `addJournalEntry`, `saveTimeBlock`, `triggerBackup`).
- Each state mutation automatically triggers asynchronous persistence debounced to minimize write operations.

### Data Flow Diagram
```text
User Interaction (Tap/Drag/Input)
             │
             ▼
Component Handler Event
             │
             ▼
AppContext State Mutation (Immutable Spread)
             │
   ┌─────────┴─────────┐
   ▼                   ▼
React Re-render   Debounced Persistence Dispatcher
   │                   │
   ▼                   ├───────────────────────────────────┐
UI Updates Visually   ▼                                   ▼
              IndexedDB Layer 1                  Capacitor Preferences Layer 2
              (HardwareDB ObjectStore)          (JSON string fallback in LocalStorage)
```

---

## 4. Dual-Tier Hardware Persistence Engine (`storagePersistence.ts`)

To ensure absolute resilience against browser tab closures, memory eviction, and webview resets in Android, BloomQuest uses a dual-layer hardware persistence engine:

1. **Layer 1: IndexedDB (`SelfCareHeroHardwareDB`)**:
   - Primary high-capacity storage engine.
   - Database name: `SelfCareHeroHardwareDB` (Version 1).
   - Object Store: `hardware_persistence`, keyed by variant ID (default: `"core"`).
   - Capable of storing large snapshots, binary audio caches, and comprehensive history without the 5MB browser LocalStorage quota limit.

2. **Layer 2: LocalStorage / Capacitor Preferences**:
   - Secondary redundancy layer.
   - Storage Key: `selfcare_hero_${variantId}_hardware_state`.
   - Synchronous read/write fallback used during cold start before IndexedDB opens.

3. **Automated 24-Hour Snapshot Engine**:
   - On application startup, `AppContext` checks if `Date.now() - lastAutoBackupCheck > 24 * 60 * 60 * 1000`.
   - If true, it automatically creates a snapshot in `autoBackupLogs` without interrupting the user.

---

## 5. Web Audio Synthesis Architecture (`soundHaptics.ts`)

BloomQuest is 100% self-contained and does not load external MP3, WAV, or OGG audio files over the network:
- **Procedural Brown Noise**: Generated via a custom Web Audio `AudioBuffer` populated with white noise passed through a second-order IIR low-pass filter to produce authentic 1/f² Brownian sound.
- **Tibetan Singing Bowl / Meditation Chime**: Procedural additive synthesis combining fundamental sine waves (e.g., 587Hz, 880Hz, 1174Hz) with exponentially decaying gain nodes.
- **Workout Timer Whistle & Pings**: High-frequency dual-sine oscillation simulating physical athletic whistles.

---

## 6. On-Device AI Architecture (`copilotEngine.ts`)

BloomQuest enforces a zero-remote-API privacy architecture:
- **Local Heuristics Engine**: Instant vector and pattern evaluation for CBT distortions, habit friction detection, and Socratic reflection prompts.
- **Quantized WebGPU/WASM Catalog**: Supports downloading and running open weights (SmolLM-135M, Llama-3.2-1B, Gemma-2-2B, Phi-3.5-Mini) locally in browser memory using WebGPU or WASM SIMD.
- **Offline Tool Calling**: Dispatches local actions (e.g., creating a habit, adding a time block, resetting low energy mode) directly to `AppContext` without transmitting data over the internet.
- **State-Injected Downloads**: Generates dynamic Markdown blueprints (`.md`) based on the user's live database state (calisthenics workouts, Franklin virtues, habit anchors).

---

## 7. Android APK Hybrid Packaging Pipeline

- **Vite Build**: `npm run build` compiles TypeScript, styles, and assets into `/dist`.
- **Capacitor 6**: Bridges `/dist` into the native Android WebView (`android/app/src/main/assets/public`).
- **Permissions**: Minimal required permissions (`POST_NOTIFICATIONS` for local alarms, `WAKE_LOCK` for wave meditation timer). Zero internet permissions required for core features.
- **CI/CD**: GitHub Actions workflow (`.github/workflows/build-apk.yml`) automatically builds release and debug APK artifacts on GitHub repository push.
