# BloomQuest / Cairn v3.5.0 — Continuation & Handover Guide

This document records the exact state of work completed, verification proof, download links, and step-by-step instructions for continuing whenever you return.

---

## 1. Executive Summary of What Was Completed & Saved

### A. Ink & Ember Design Cohesion (Chunk 4 & Chunk 5 Sweep)
- **Zero Legacy Tokens**: Scanned all 132 source modules in `src/`. Zero instances of `--bg-surface`, `--bg-raised`, `--bg-sunken`, `--border-subtle`, `--text-primary`, `--text-muted`, `--good`, `--info`, `rounded-3xl`, or `Sparkles`.
- **9 Final Files Migrated**:
  1. `src/components/impact/ImpactHubView.tsx` — Full migration to `--surface`, `--surface-raised`, `--surface-sunken`, `--line`, `--text`, `--text-2`, `--ok`, `--warn`, `--danger`, `rounded-2xl`.
  2. `src/components/reading/ActiveRecallDeck.tsx` — Replaced `rounded-full` badge with `rounded-lg`, migrated all `--text-muted` to `--text-2`.
  3. `src/components/reading/CustomBookModal.tsx` — Migrated subtitle tokens to `--text-2`.
  4. `src/components/impact/ImpactDeedModal.tsx` & `RelationshipContactModal.tsx` — Migrated all `--text-muted` to `--text-2`.
  5. `src/components/roadmap/FutureLearningView.tsx` — Migrated lines 1–1438 (`Compass`, `Target`, `--surface*`, `--line`, `--text`, `--text-2`, `--ember-text`, `rounded-xl` buttons).
  6. `src/components/pillars/GlobalMindMapTree.tsx` — Toolbar, canvas/radial/tree cards, details modal migrated (`Target`, `Compass`, `--surface*`, `--line`, `--text`, `--text-2`, `rounded-2xl`).
  7. `src/screens/BookLibraryScreen.tsx`, `GrowthScreen.tsx`, `TodayScreen.tsx`, `VideoLibraryScreen.tsx` — Replaced `Sparkles` with semantic icons (`Target`, `Flame`, `BookOpen`).
  8. `WeeklySystemReviewCard.tsx`, `AnalyticsCharts.tsx`, `VisualAnalyticsView.tsx`, `UniversalQuickAddModal.tsx`, `DataSafeguardsHub.tsx`, `SystemCard.tsx`, `SystemComposerModal.tsx`, `SystemsOverviewView.tsx`, `TodaysSystemCard.tsx` — Replaced all `Sparkles` with semantic icons.
  9. `PillarBalanceRadarChart.tsx` — Fixed dependencies and types to conform to canonical `AppState`.

### B. Science, Theory & Research-Backed Engines
Grounded in `docs/research/RESEARCH_REGISTER.md` and accompanied by dual-platform TypeScript and Kotlin implementations:
1. **Lally et al. (2010) Habit Automaticity**:
   - Asymptotic exponential saturation curve: $A(d) = 1 - e^{-d/22}$ (~95% near 66 days).
   - "Single-miss resilient" logic: missing 1 day does not reset neural habit formation.
   - Files: `src/utils/habitAutomaticity.ts`, `native/app/src/main/java/com/selfcarehero/nativeapp/domain/HabitAutomaticityAndCbtEngine.kt`.
2. **Gollwitzer & Sheeran (2006) Implementation Intentions**:
   - Explicit `If [Anchor Cue] -> Then [Action]` formatting ($d = 0.65$ effect size).
   - Files: `src/utils/habitAutomaticity.ts`, `HabitAutomaticityAndCbtEngine.kt`.
3. **Beck (1976) & Burns (1980) 8 CBT Distortion Classifiers**:
   - 100% offline local regex classifier: All-or-Nothing, Catastrophizing, Overgeneralization, Shoulds, Mind Reading, Mental Filtering, Emotional Reasoning, Personalization.
   - Files: `src/utils/cbtReframeEngine.ts`, `HabitAutomaticityAndCbtEngine.kt`.
4. **Lieberman et al. (2007) Affect Labeling**:
   - 8 one-tap affect chips activating RVLPFC down-regulation within seconds.
   - Files: `src/utils/cbtReframeEngine.ts`, `HabitAutomaticityAndCbtEngine.kt`.
5. **Kleitman (1963) & Ariga & Lleras (2011) Restorative Breaks**:
   - Scaled ultradian recovery recommendations proportional to sprint duration (2m breath, 5m posture check, 15m physical reset, 20m non-screen recovery).
   - Files: `src/utils/focusSessionEngine.ts`, `HabitAutomaticityAndCbtEngine.kt`.
6. **Deci & Ryan (2000) SDT 4-Pillar Zero-Baseline Radar**:
   - Strict zero-baseline: unlogged pillars score 0 without artificial inflation, highlighting weakest domain for balanced renewal.
   - Files: `src/utils/pillarBalanceEngine.ts`, `src/components/analytics/PillarBalanceRadarChart.tsx`.

- **Code-vs-Preview Alignment & Polish**:
  - `vite.config.ts` & `server.js`: Unified `/api/apk-status`, `HEAD` request handling, and `/downloads/BloomQuest-v3.5.0-*` allowlists so Vite dev and Node production servers serve identical verified deliverables.
  - `ApkExportModal.tsx`: Replaced `'APK'` fallback mirror tag with `'ZIP Archive'` + explicit variant labels (`"Source & Android CI ZIP"`, `"Web & Docs ZIP"`).
  - `pillarBalanceEngine.ts`: Weighted SDT `equilibriumIndex` by active pillar coverage (`activeAxesCount / axes.length`) so 2 empty pillars cannot inflate equilibrium to `79%`.
  - `FocusSessionModal.tsx`: Updated remaining `rounded-full` XP badges to `rounded-lg` per Ink & Ember zero-pill discipline.
  - `README.md` & `CHANGELOG.md`: Updated from v1.9.0 / Modern Glass OS to v3.5.0 Ink & Ember and documented all science engines.
- **Zero Old Builds & Zero Archive Bloat**:
  - Purged 16MB+ stale ZIP files from `app/src/main/assets/web`.
  - Purged all legacy `BloomQuest-Restored-Checkpoint*`, `BloomQuest-v2.5.0*`, `BloomQuest-v5*`, `SelfCareHero-Native-*`, `android_fix_patch.zip`, `bloomquest-release.zip` from `public/downloads/`.
  - Generated fresh, verified v3.5.0 archives (`BloomQuest-v3.5.0-Source-and-AndroidCI.zip` and `BloomQuest-v3.5.0-Web-and-Docs.zip`) with `.sha256` sidecars.

---

## 2. Verified Deliverables & Live Mirrors (`public/downloads/mirrors.json`)

- **Signed Official Native Release APK (`native/`)**: `Cairn-v3.5.0-release.apk` (`io.github.mobinis.cairn`, `versionCode 35`, `versionName 3.5.0`, R8-minified, PKCS12-signed) plus debug APK (`Cairn-v3.5.0-debug.apk`), served locally via `/downloads/Cairn-v3.5.0-release.apk` and hosted on Gofile.
- **Archives**: `BloomQuest-v3.5.0-Source-and-AndroidCI.zip` and `BloomQuest-v3.5.0-Web-and-Docs.zip` generated by `python3 scripts/package_deliverables.py`, served locally via `/downloads/*` and published to Gofile.
- Exact byte sizes, SHA-256 checksums, and active Gofile links are stored dynamically in `public/downloads/mirrors.json` and `public/downloads/*.sha256`. See `docs/NATIVE_PARITY_AND_RELEASE_GUIDE.md` for full architecture & science wiring audit.

---

## 3. Verification & Test Gate Results

| Test Suite / Gate | Result | Command |
|---|---|---|
| **Alarm Lock Guard** | **7/7 Passed** (Protected files untouched) | `npm run verify:alarm-lock` |
| **Full Unit Test Suite** | **Passed** across all JS/TS suites | `npm test` |
| **Device Reality Audit** | **23/23 Passed** (incl. live HTTP 200 APK download) | `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts` |
| **Science Upgrades Suite** | **6/6 Passed** (Lally, Gollwitzer, CBT, SDT, BRAC) | `npx tsx --test tests/science-upgrades-and-cohesion.test.ts` |
| **Ink & Ember Token Suite** | **5/5 Passed** (Screen styling, flat cards, targets) | `npx tsx --test tests/ink-ember-chunk3.test.ts` |
| **Native Kotlin Test & Lint** | **Passed** (`SelfCareHeroNative` pure Compose) | `./native/gradlew -p native testDebugUnitTest lintDebug` |
| **TypeScript Typecheck** | **0 Errors** across all files | `npx tsc --noEmit` |
| **Production Vite Build** | **Success** (PWA & bundle ready) | `npm run build` |

---

## 4. How to Continue Next (Future Plan & Step-by-Step Instructions)

### Option A: Local Dev & Browser Preview Inspection
1. Open `http://localhost:3000` in your browser (`npm run dev` / `node server.js`).
2. Test key screens:
   - **Today Screen**: Daily focus, Lally 66-day automaticity telemetry, Gollwitzer implementation intentions, 1-tap habit check-in.
   - **Time Blocking**: 4 tabs (`Today`, `Timeline`, `Review`, `Week`), Focus Session with Kleitman/Ariga & Lleras restorative break modal.
   - **Growth -> Domains**: Zero-baseline SDT radar balance (`Learn`, `Build`, `Body`, `Mind`).
   - **Reflect -> Journal**: 8 Lieberman affect labeling chips, local Beck/Burns CBT distortion classifier.
   - **Settings -> Downloads & Cloud Hub**: Live signed v3.5.0 release APK status, SHA-256 verification, and Gofile mirrors.

### Option B: Build & Sign Official Android APK (`native/`) Locally or via CI
OpenJDK 17 (`/usr/lib/jvm/java-17-openjdk-amd64`) and Android SDK 36 (`/opt/android-sdk`) are configured directly in the container:
```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
export ANDROID_HOME=/opt/android-sdk
export ANDROID_SDK_ROOT=/opt/android-sdk
export RELEASE_KEYSTORE_PATH=/tmp/cairn-release.keystore
export RELEASE_KEYSTORE_PASSWORD=cairn_release_store_2026
export RELEASE_KEY_ALIAS=cairn_release
export RELEASE_KEY_PASSWORD=cairn_release_store_2026
./native/gradlew -p native testDebugUnitTest lintDebug assembleDebug assembleRelease --no-daemon
```
- Verified CI workflow for automated GitHub Actions builds lives in `.github/workflows/native.yml` (targeting `native/`). Do not build legacy WebView `:app` APKs.

### Option C: Re-Packaging Fresh Deliverables
```bash
# 1. Build fresh production web assets:
npm run build

# 2. Stage compiled native APKs, fresh ZIPs, and .sha256 checksums into public/downloads/:
python3 scripts/package_deliverables.py

# 3. Verify all gates:
npm run verify:alarm-lock
npm test
npx tsx --test tests/audit/expensive-device-reality-audit.test.ts
```

Everything is documented, built, signed, and verified.
