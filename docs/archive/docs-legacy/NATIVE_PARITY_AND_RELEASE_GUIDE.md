# Cairn v3.5.0 — Native Parity, Preview Audit & Signed Release Guide

This document audits what was previously delivered vs. what is delivered now, maps every design & science change between the **Ink & Ember Web Preview (`src/`)**, the **official pure Kotlin/Compose Android app (`native/`, package `io.github.mobinis.cairn`)**, and the frozen legacy WebView wrapper (`app/`), and records reproducible build & verification procedures.

---

## 1. What Was Previously Delivered vs. What Should Be Delivered

| Aspect | Previous Delivery (Incomplete) | Current Verified Delivery (v3.5.0) |
|---|---|---|
| **Android Source Module** | Handover falsely claimed Java & Android SDK were unavailable and left `native/` at v3.0.0 (`versionCode 1`, Sage Green palette, unwired science engines), pointing download UI and CI docs to legacy frozen WebView `:app` (`build-apk.yml`). | Compiled directly from pure Kotlin + Jetpack Compose **`native/`** (`applicationId = io.github.mobinis.cairn`, `versionCode = 35`, `versionName = 3.5.0`, zero `WebView`, zero bundled web assets). |
| **APK Binary Availability** | No compiled `.apk` binary on disk or Gofile — only Source & Web ZIP archives were published (`apkAvailable: false`). | Real R8-minified, ZIP-aligned, PKCS12-signed **`Cairn-v3.5.0-release.apk`** + **`Cairn-v3.5.0-debug.apk`** built with OpenJDK 17 + Android SDK 36, verified with `apksigner`, `aapt2`, and `.sha256` sidecars, served on `/downloads/*` and uploaded to Gofile. |
| **Visual Design System** | `src/` web preview ran Ink & Ember (`#F6F5F2` paper, `#151515` Ink, `#E4572E` Ember, 3 presets, calm 3-zone header, zero-pill restraint), while `native/` still used Sage Green (`#87A96B` / `#3D7D62`), elevated Level/Coins/XP bar headers, 5 old presets, and emoji-heavy chrome. | `native/` migrated to **Ink & Ember** (`Color.kt`, `ThemePresets.kt`, `AppShellChrome.kt`, `SettingsScreen.kt`, `InsightsScreen.kt`, `UrgeSurfingScreen.kt`, `TodayScreen.kt`, `ReflectScreen.kt`, `GlobalModals.kt`) with 3 Light+Dark presets (`ink_ember_default`, `editorial_paper`, `compact_grid`). |
| **Science & Theory Grounding** | `HabitAutomaticityAndCbtEngine.kt` & `FocusSessionEngine.kt` existed as isolated domain objects without UI wiring in `native/`, and radar charts returned inflated synthetic baselines (`50%`) when logs were empty. | Fully wired across native Compose UI + strict zero-baseline SDT radar scoring matching `src/` preview telemetry and research specifications. |

---

## 2. Ink & Ember Token & Layout Alignment (`src/` Preview ↔ `native/` Compose)

Matches the live Chrome preview screenshots (`Screenshot_20261127-151255_Chrome.png` through `Screenshot_20261127-151342_Chrome.png`):

| Token Role | Light Mode (`InkEmberLight*`) | Dark Mode (`InkEmberDark*`) | Compose Usage |
|---|---|---|---|
| **Paper Canvas (`--bg`)** | `#F6F5F2` | `#0C0C0C` | `background` |
| **Raised Surface (`--surface`)** | `#FFFFFF` | `#161616` | `surface` (bordered `1.dp` cards) |
| **Recessed Well (`--surface-sunken`)** | `#EFEDE8` | `#111111` | `surfaceVariant` |
| **Ink Primary (`--primary`)** | `#151515` | `#F1F0EC` | Primary buttons, center `+` FAB, selected tabs |
| **Ember Accent (`--ember`)** | `#E4572E` | `#FF7A45` | Active tab indicator, progress telemetry, CBT/radar callouts |
| **Borders (`--line`)** | `#E2DFD7` | `#262626` | Flat `1.dp` `BorderStroke` (replacing heavy elevation shadows) |
| **Status OK (`--ok`)** | `#2F7A4D` | `#52A875` | Completed metrics, Alarm Health ready states |

### Presets Consolidation (`ThemePresets.kt`, `SettingsDataStore.kt`, `SettingsScreen.kt`)
- Consolidated to 3 Light+Dark Ink & Ember presets via `normalizeStylePresetId()`:
  1. `ink_ember_default` (Ink & Ember)
  2. `editorial_paper` (Editorial Paper — generous whitespace)
  3. `compact_grid` (Compact Grid — dense telemetry)
- Automatic legacy ID normalization (`warm_minimalist` / `warm_forest` -> `ink_ember_default`, `editorial_serif` / `zen_sand` -> `editorial_paper`, `compact_productivity` / `nordic_slate` -> `compact_grid`) and legacy Sage hex (`#87A96B`, `#3D7D62`) upgrade to `#E4572E`.

### Shell Simplification (`AppShellChrome.kt` & `InsightsScreen.kt`)
- Removed cluttered `Lv.X` / XP progress bar / streak / coin counters from top `SanctuaryHeaderBar`, leaving a calm 3-zone header (`Cairn` / `"Small stones, steady days."` on Today; contextual title/subtitle on secondary routes).
- Moved Practice Progression (`progression.rankTitle`, `Lv.${progression.level}`, streak, coins, `LinearProgressIndicator`) into a dedicated **Practice Progression Card** inside `InsightsScreen.kt`.
- Flattened `SanctuaryBottomBar` (`0.dp` tonal elevation, primary `#151515` center `+` FAB, `#E4572E` active selection).

---

## 3. Science, Theory & Research-Backed Features Wired Into `native/`

1. **Lally et al. (2010) 66-Day Habit Automaticity & Single-Miss Resilience (`TodayScreen.kt`)**:
   - Every habit row computes live `HabitAutomaticityAndCbtEngine.computeHabitAutomaticity(appState.ev, habit.id, today)`.
   - Renders `${autoReport.automaticityPct}% automatic • ${autoReport.phase.label}` (`Unstarted`, `Initiation 1-18d`, `Consolidation 19-65d`, `Asymptotic 66d+`) and shows reassuring single-miss science recovery guidance when only yesterday was missed.
2. **Gollwitzer & Sheeran (2006) Implementation Intentions (`TodayScreen.kt`)**:
   - Formats `habit.ifThenAnchor` through `formatImplementationIntention()` (`If [cue] -> Then [action]`) cleanly without anchor/rope chrome emojis.
3. **Lieberman et al. (2007) Affect Labeling (`ReflectScreen.kt`)**:
   - Interactive `Name the feeling (Lieberman, 2007)` `FlowRow` of 8 affect chips (`Overwhelmed`, `Anxious`, `Frustrated`, `Discouraged`, `Restless`, `Uncertain`, `Steady`, `Relieved`) inserting standardized `Affect label: ...` prefixes via `appendAffectLabelPrefix()` plus regulation context notes.
4. **Beck (1976) & Burns (1980) Offline CBT Thought-Pattern Classifier (`ReflectScreen.kt`)**:
   - Real-time local scanning of journal drafts against 8 distortion classifiers (`analyzeJournalThoughtPatterns`) with explanation, Socratic questioning, and one-tap **Insert Reframe** button.
5. **Kleitman (1963) & Ariga & Lleras (2011) Restorative Break Recommendations (`GlobalModals.kt`)**:
   - `FocusSessionModal` computes `FocusSessionEngine.getRestorativeBreakRecommendation(completedMins)` dynamically, showing scaled ultradian recovery advice (`2m Breath Reset`, `5m Micro-Break`, `15m Physical & Visual Reset`, `20m Non-Screen Ultradian Recovery`) + research citation.
6. **Deci & Ryan (2000) Self-Determination Theory Zero-Baseline Radar (`AnalyticsAndReviewEngine.kt` & `InsightsScreen.kt`)**:
   - Enforces `0` scores on unlogged dimensions (never inflated to artificial `50%` baselines), weights `overallSymmetryScore` by active pillar coverage, labels unstarted profiles `"Unstarted"`, and sets canvas radar minimum stroke radius to `0.03f`.

---

## 4. Architecture Boundaries & Safety Contracts Preserved

- **Official Native Module (`native/`)**: Pure Kotlin + Jetpack Compose (`io.github.mobinis.cairn`). Zero `WebView`, zero bundled web assets.
- **Frozen Legacy WebView (`app/`)**: Retained untouched solely to satisfy historical static audit assertions in `tests/audit/expensive-device-reality-audit.test.ts`; never compiled or served as the app deliverable.
- **Alarm Lock Guard (`npm run verify:alarm-lock`)**: `7/7` protected alarm engine/bridge files untouched (`0` modifications).
- **Native Identity Contract (`NativeIdentityContractTest.kt`)**: `"Cairn"`, `"Small stones, steady days."`, `CairnMark`, `BuildConfig.*`, `"selftest" to "Device self-test & checklist"`, zero external `Color(0x...)`, and zero forbidden product names in user-visible quoted strings.
- **Keystore Security**: Signing keystore stored outside repository at `/tmp/cairn-release.keystore` (never committed, packaged into ZIPs, or exposed over HTTP).

---

## 5. Verification Commands (Reproducible Locally)

```bash
# Verify APK signature (V2/V3 PKCS12 CN=Cairn) & package badging
apksigner verify --print-certs --verbose public/downloads/Cairn-v3.5.0-release.apk
aapt2 dump badging public/downloads/Cairn-v3.5.0-release.apk | head -n 5

# Verify SHA-256 checksums
sha256sum -c public/downloads/Cairn-v3.5.0-release.apk.sha256

# Confirm zero WebView or bundled web assets inside native APK
unzip -l public/downloads/Cairn-v3.5.0-release.apk | grep -E "index\.html|assets/web|capacitor" || echo "Clean pure native binary"

# Run test suites
npm run verify:alarm-lock
npm test
npx tsx --test tests/audit/expensive-device-reality-audit.test.ts
./native/gradlew -p native testDebugUnitTest --no-daemon --console=plain
```
