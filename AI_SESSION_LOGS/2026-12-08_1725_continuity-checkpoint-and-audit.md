# Continuity Checkpoint & Audit — 2026-12-08 17:25 UTC

## 1. Ground Truth Workspace & Toolchain State
- **Workspace Root:** `/app/applet` (`.git` absent; `native/local.properties` absent).
- **Container Toolchain Check:** Fresh container reset means OpenJDK 17 (`/usr/lib/jvm/java-17-openjdk-amd64`), Android SDK (`/opt/android-sdk`: `platforms;android-36`, `build-tools;36.0.0`, `platform-tools`), `zipalign`, and `apksigner` are NOT yet installed on this runtime container and must be provisioned before Gradle verification & APK assembly.
- **Native Code Already On Disk (Verified Present):**
  - Ink & Ember Typography (`Inter` static OTFs + `JetBrains Mono` static TTFs in `native/app/src/main/res/font/`, `Type.kt`, `Color.kt`, `ThemePresets.kt`, `Theme.kt`, `CairnDesignKit.kt`, `CairnIcons.kt`).
  - Core Navigation & Domain Engines (`TodayNavigationEngine.kt`, `TimeBlockLifecycleEngine.kt`, `TimeBlockTimerEngine.kt`, `AnalyticsAndReviewEngine.kt`, `LifeSystemsEngine.kt`, `PinSecurityAndBackupEngine.kt`).
  - Native Plugins & Visual Builder v1 (`PluginSchemaAndProfile.kt`, `PluginVisualBuilderContracts.kt`, `PluginExportContext.kt`, `PluginsScreens.kt`, `assets/sample_plugins/daily-calm-checkin.bloomplugin`).
  - Protected Boundaries Intact (`native/.../alarms/*`, `DirectBootAlarmCodec.kt`, `native/.../data/*`, `native/app/schemas/*`, `AndroidManifest.xml`, `native/app/build.gradle.kts`, `native/gradle/libs.versions.toml`, `src/types/index.ts`, and all 7 `verify:alarm-lock` Web files).

## 2. Exact Audited Parity & Functionality Gaps To Fix Properly
### Area 1 — Today Screen & Top/Bottom Chrome (`TodayScreen.kt`, `AppShellChrome.kt`, `TodayModals.kt`, `GlobalModals.kt`)
1. **Bottom Navigation (`AppShellChrome.kt`):** Ensure crisp `20.dp x 2.dp` active ember top bar indicator above the selected tab icon matching Preview.
2. **Greeting Card (`TodayScreen.kt`):** Remove unrequested preset label clutter from the monospace metadata row so it cleanly renders `📅 Wed, Dec 9 · Good morning · Lv.1 Novice Sentinel`, concise headline (`Calm start for today` / state cue), and flame streak badge.
3. **Today's Primary Life System Card (`TodayScreen.kt`):** Verify full parity with Preview: `TODAY'S SYSTEM` + `All Systems >`, 4 `Condition check` chips (solid primary active fill), sunken `Smallest Useful Action` box (`Not started` status pill, bordered `Anchor:` and `Reference:` rows), `0/7 active this week`, and `[Review friction] [Do minimum]` footer.
4. **Immediate Context (`TodayScreen.kt`):** Provide inline block controls (`Pause`, `Complete`, `Start`, `Resume`, `15m Recover`, `Log friction`) directly on active/next blocks, `Planned today` + collapsible `Completed today · N done`, and **stacked full-width** `RECALL DUE · N ITEMS` (`[Review ->]`) and `NEXT CUE · HH:mm` (`>`) rows.
5. **Quick Access & Lower Today Flow:** Compact 3x2/grid Quick Access tiles (`Systems`, `Time Block`, `Recall`, `Mind Map`, `Reflect`, `Alerts`), `PLUGINS & BUILDER (N)` card, and `More for today` collapsed accordion (`Practices 0/16 · Horizons 0 · Growth & Ritual` + `Open >`).
6. **Quick Actions Modal (`GlobalModals.kt`):** Verify 1:1 parity with `Universal Quick Add` hero + 2x4 grid + 2 bottom rows (`Plugins & Studio`, `Downloads & Backups Hub`).

### Area 2 — Life Systems, Time Blocking & Adaptive Reminders
1. **Life Systems & Specialist Hubs (`GrowthScreen.kt`, `LifeSystemsSection.kt`, `GrowthHubBodyAndMindMap.kt`):**
   - Confirm complete removal of old `"Growth Lab • Equilibrium"` header / permanent 12-chip wall.
   - Ensure crisp `Specialist Hubs (11)` collapsible drawer + `Back to Systems` button + clean `CairnIcons` + system cards with `Smallest Useful Action` + `Do minimum` / `Open`.
   - **Calisthenics Anatomy Body Map (`GrowthHubBodyAndMindMap.kt`):** Add interactive **Anterior (Front) / Posterior (Back)** SVG/Canvas anatomical muscle selector matching Preview (`Screenshot_20261209-061603_Chrome_5e6f41f5.png`) with clickable muscle groups highlighted in Ember and a linked detail card (`Sets This Week`, `Filter Routine >`, `Calisthenics Drivers`, `Logged:` exercises).
2. **Time Blocking (`TimeBlockingScreen.kt`, `TimeBlockingWaveAndDial.kt`, `TimeBlockingReviewAndWeek.kt`, `TimeBlockingModals.kt`):**
   - Align `Now` mode chrome to match Preview: `[Now | Plan | Review]`, `[Log past time | Tools]`, subtitle `Now-first Practice Rail · One focal action at a time`, consolidated Date card (`< Wed 9 Dec · Today >`, summary metrics, `[Low-Energy] [+ Add Block]`, 7-day strip `M..S`, circadian phase line `Peak ... · Wind-down ...`), `Happening Now / Up Next` focal card + `After this:` strip, inline `Quick Add` bar above `TIMELINE`, and chronological timeline while preserving Horizon Wave, Radial Dial, accessible list fallback, split/combine/resize/copy-day, work/rest timer, past-time log, and Review.
3. **Adaptive Reminders (`RemindersScreen.kt`):**
   - Replace raw text quiet-hour fields with interactive dropdown selectors (`Quiet Start 22:30 ⌄`, `Quiet End 07:00 ⌄`), render the 6 `ENABLED REMINDER CHANNELS` checkbox rows and `⚡ 100% Offline & Private on-device evaluation` footer matching Preview (`Screenshot_20261209-061645_Chrome_560a3752.png`), while preserving multi-day alarms, Alarm Health Check, and OEM Battery Guide.

### Area 3 — Insights, Settings & Contradicting Analytics Fix
1. **Web Contradiction Fix (`src/utils/analytics.ts`, `src/components/analytics/VisualAnalyticsView.tsx`):**
   - Remove synthetic `Math.max(15, ...)` baseline floors in `computeMultiAxisPillarRadar` (`src/utils/analytics.ts`) so empty pillars read `0` and `overallSymmetryScore: 0` (`dominantAxis: 'Unstarted'`), aligning with `PillarBalanceRadarChart` and Native `AnalyticsAndReviewEngine.kt`.
   - Unify `VisualAnalyticsView.tsx` top `Pillar Harmony` tile to use `pillarRadarData.overallSymmetryScore` & `pillarRadarData.dominantAxis`, reconcile/remove the contradictory 4-pillar `Mind/Body/Craft/Soul` duplicate radar in Section 4 so `Radar Balance` (4-pillar `Learn/Build/Body/Mind`) and `Deep Analytics` (5-pillar `Learn & Wisdom / Build & Deep Flow / Body & Vitality / Mind & Defusion / Care & Virtues`) never contradict each other, and stop displaying hardcoded fake mood averages (`4.2 vs 3.5`, `4.1 vs 3.2`, `4.5 vs 3.7`) when sample counts are `0`.
2. **Native Insights (`InsightsScreen.kt`):**
   - Add drawn outer vertex labels (`LEARN (0%)`, `BUILD (0%)`, `BODY (0%)`, `MIND (0%)`) and 70% dashed benchmark ring on `Pillar Balance Radar` + outer axis labels on `Five-Pillar Equilibrium Radar`.
   - Restyle `MatrixDomainGridCard` (`28-Day Matrix`) so `Max: 10+` sits top-right beside the titled icon, `M T W T F S S` header sits cleanly over the 7-column grid, and `Less` / 5 swatches / `10+` sit across the bottom (`Screenshot_20261209-061244_Chrome_...`).
   - Add missing Deep Analytics panels matching Preview (`CategoryDonutChart`, `EnergyDistributionBar`, `HabitMoodTrendChart`, `14-Week Unified Contribution Heatmap`, `Comparative7d30dGrid`, `Target Velocity & Projections`), keeping `AnalyticsAndReviewEngine.kt` zero-floor consistent.
3. **Native Settings (`SettingsScreen.kt`, `ThemeAndSafeguardsPanels.kt`):**
   - Preserve all 6 tabs + alarms/themes/backups/PIN locks/licenses/selftest contract tokens.
   - Restyle `Resilience` MVD selector to full-width selectable practice buttons without noisy checkboxes (`Screenshot_20261209-061339`), add custom notes on `Recent Friction Logs`, add live `{N} found` placeholder badge in `Data & Privacy`, refine `Appearance` preset cards (`Marker #hex` divider footer), 3-column Layout Density cards, keep bundled fonts + add expanded font customization controls, and add structured `About` rows (`UX-01 ExactAlarm`, `UX-02 Schema v25`, `100% On-Device`) + `Life Systems Guide` dialog.

### Area 4 — Plugin Cleanup & Fixing 18 Pre-Existing Native Plugin Test Failures
- Clean overlapping helper duplication in `native/.../plugins/*.kt` cleanly (preserving every contract/security rule).
- Diagnose and fix all `18` failures in `PluginPlatformContractTest` (`16`) and `PluginHostRobolectricTest` (`2`) so the entire native unit suite reaches 100% pass alongside native Plugins & Visual Builder v1.

## 3. Exact Continuation Order
1. **Step 1 (Complete in this checkpoint):** Update `AI_CURRENT_STATE.md`, `AI_CHANGE_LEDGER.md`, and write this checkpoint log before any code change.
2. **Step 2:** Provision OpenJDK 17 + Android SDK (`android-36`, `build-tools;36.0.0`, `platform-tools`), run baseline `:app:compileDebugKotlin` & fail diagnostics on `PluginPlatformContractTest` + `PluginHostRobolectricTest`.
3. **Step 3:** Properly rebuild Area 1 (`TodayScreen.kt`, `AppShellChrome.kt`, `TodayModals.kt`, `GlobalModals.kt`).
4. **Step 4:** Properly align Area 2 (`GrowthScreen.kt`, `LifeSystemsSection.kt`, `GrowthHubBodyAndMindMap.kt`, `TimeBlocking*.kt`, `RemindersScreen.kt`).
5. **Step 5:** Properly rebuild Area 3 (`InsightsScreen.kt`, `SettingsScreen.kt`, `ThemeAndSafeguardsPanels.kt`, Web `analytics.ts` + `VisualAnalyticsView.tsx`) & fix all 18 native plugin contract/host tests + clean overlapping `plugins/*.kt`.
6. **Step 6:** Full Gradle unit tests + `:app:lintDebug` + `:app:assembleDebug` (+ `:app:assembleRelease` R8 check), `apksigner verify`, Web `verify:alarm-lock` + `tsc` + `npm test`, `compile_applet` + `lint_applet`, `restart_dev_server`, Playwright visual verification, and final continuity log update.
