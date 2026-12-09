# Phased Continuation Plan — Cairn / BloomQuest v3.5.0

**Saved:** 2026-12-08 21:30 PST  
**Baseline:** `io.github.mobinis.cairn` (`v3.5.0`, `versionCode 36`, `com.selfcarehero.nativeapp`, `STORAGE_VERSION = 25`, isolated `cairn_plugins_v1`)  
**Reference Audit:** `AI_SESSION_LOGS/2026-12-08_1725_continuity-checkpoint-and-audit.md`

---

## Ground Truth Check (Right Now)
- **Web Runtime & Tests:** `node_modules` installed cleanly (`install_applet_dependencies`), Vite dev server running on port `3000` (`HTTP/1.1 200 OK`), `npm run verify:alarm-lock` (`PASS`), `npx tsc --noEmit` (`0` errors), `npm test` (`349/349 PASS`, `46` suites), `compile_applet` (`PASS`).
- **Workspace Cleanliness:** Zero uncommitted/partial code edits; `native/local.properties` is absent (`test ! -e native/local.properties` = OK).
- **Container Native Toolchain Note:** This sandbox container has `4 GiB` RAM / `0` swap and resets `/opt/android-sdk` & `/usr/lib/jvm/java-17-openjdk-amd64` on cold restarts (`SDK_ABSENT`, `JDK17_ABSENT`). Every native Gradle phase **must** start with the idempotent provisioner below and use single-JVM memory-safe Gradle flags so builds never freeze or OOM.

### Safe Native Provision & Gradle Template (Reuse In Phases 1–5)
```bash
# 1. Idempotent JDK 17 + Android SDK 36 setup (skips if already installed)
if [ ! -x /usr/lib/jvm/java-17-openjdk-amd64/bin/javac ] || [ ! -d /opt/android-sdk/platforms/android-36 ]; then
  apt-get update && apt-get install -y openjdk-17-jdk-headless wget unzip
  mkdir -p /opt/android-sdk/cmdline-tools
  wget -q https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip -O /tmp/cmdline.zip
  unzip -q -o /tmp/cmdline.zip -d /tmp/cmdline-extract
  rm -rf /opt/android-sdk/cmdline-tools/latest
  mv /tmp/cmdline-extract/cmdline-tools /opt/android-sdk/cmdline-tools/latest
  rm -rf /tmp/cmdline.zip /tmp/cmdline-extract
  yes | /opt/android-sdk/cmdline-tools/latest/bin/sdkmanager --sdk_root=/opt/android-sdk --licenses >/dev/null
  /opt/android-sdk/cmdline-tools/latest/bin/sdkmanager --sdk_root=/opt/android-sdk \
    "platform-tools" "platforms;android-36" "build-tools;36.0.0" "build-tools;34.0.0"
fi

# 2. Memory-safe background Gradle runner (never use >1500m or multi-workers on 4GB host)
export ANDROID_HOME=/opt/android-sdk
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
nohup /app/applet/native/gradlew -p /app/applet/native <TASKS> \
  -Dorg.gradle.jvmargs="-Xmx1500m -XX:MaxMetaspaceSize=384m -Dfile.encoding=UTF-8" \
  -Dkotlin.compiler.execution.strategy=in-process \
  --max-workers=1 --no-daemon --console=plain > /tmp/gradle-run.log 2>&1 < /dev/null &
```

---

## Phased Breakdown (Run One Phase Per Session)

### Phase 0 — Environment & Continuity Checkpoint (`DONE`)
- Restored Web `node_modules`, verified `compile_applet`, `lint_applet`, `verify:alarm-lock`, `npm test` (`349/349`), and confirmed Vite dev server `localhost:3000` returns `200 OK`.
- Saved full phased roadmap so no large multi-area batch overloads a single session.

### Phase 1 — Web Analytics Zero-Floor Fix + Native Toolchain Provision & Plugin Test Diagnosis (`NEXT`)
- **Scope:**
  1. Fix Web analytics contradictions (`src/utils/analytics.ts`, `src/components/analytics/VisualAnalyticsView.tsx`):
     - In `computeMultiAxisPillarRadar` (`src/utils/analytics.ts`), remove synthetic `Math.max(15, ...)` floors on `learnScore`, `buildScore`, `bodyScore`, `mindScore`, `careScore`; when `activeCount === 0`, return `overallSymmetryScore: 0` and `dominantAxis: 'Unstarted'` (matching native `AnalyticsAndReviewEngine.kt`).
     - In `VisualAnalyticsView.tsx`: wire top `Pillar Harmony` tile & `handleCopySummary` to `pillarRadarData`, remove/reconcile the contradictory 4-pillar `Mind/Body/Craft/Soul` duplicate radar in Section 4, and replace hardcoded fake mood fallbacks (`4.2 vs 3.5`, `3.2 vs 4.1`, `4.5 vs 3.7`) when sample counts are `0` with `"Insufficient data"` / `"—"`.
     - Verify Web: `npx tsc --noEmit`, `npm test`, `compile_applet`, `lint_applet`, `restart_dev_server`.
  2. Provision JDK 17 + Android SDK (`/opt/android-sdk`) and run **only** `:app:testDebugUnitTest --tests com.selfcarehero.nativeapp.PluginPlatformContractTest --tests com.selfcarehero.nativeapp.PluginHostRobolectricTest`.
  3. Capture exact failure details from `native/app/build/test-results/testDebugUnitTest/*.xml` into a quick note / `AI_SESSION_LOGS/` so Phase 2 starts directly on fixes.
- **Done Gate:** Web tests & typecheck `100%` green; exact 18 native plugin failure messages captured.

### Phase 2 — Native Compiler Cleanup, `plugins/*.kt` Deduplication & 18 Plugin Test Fixes (`PENDING`)
- **Scope:**
  1. Inspect overlapping helpers in `native/app/src/main/java/com/selfcarehero/nativeapp/plugins/*.kt` (`7` files) and deduplicate without altering public contracts or security checks.
  2. Fix the `16` failures in `PluginPlatformContractTest` and `2` failures in `PluginHostRobolectricTest` diagnosed in Phase 1.
- **Done Gate:** `:app:compileDebugKotlin` succeeds (`0` errors) and both `PluginPlatformContractTest` & `PluginHostRobolectricTest` pass **100%**.

### Phase 3 — Area 1 Rebuild: Today Screen, App Chrome & Quick Actions Modal (`PENDING`)
- **Scope:**
  1. `AppShellChrome.kt`: add `20.dp x 2.dp` rounded Ember active top indicator bar above selected bottom nav tab.
  2. `TodayScreen.kt`: clean greeting metadata row (no preset clutter), inline `Pause` / `Complete` / `Start` / `Resume` / `15m Recover` / `Next open slot` / `Log friction` controls on active/next/recovery cards, `Planned today` + collapsible `Completed today · N done`, and **stacked full-width** `RECALL DUE · N ITEMS` (`[Review ->]`) + `NEXT CUE · HH:mm` (`>`) rows.
  3. `TodayModals.kt` & `GlobalModals.kt`: verify 1:1 parity with Preview `Universal Quick Add` hero + 2x4 grid + 2 bottom rows (`Plugins & Studio`, `Downloads & Backups Hub`).
- **Done Gate:** `TodayAndNavigationParityTest`, `WholeAppPolishContractTest`, `NativeIdentityContractTest`, and `:app:compileDebugKotlin` pass **100%**.

### Phase 4 — Area 2 Rebuild: Life Systems, Body Map, Time Blocking & Reminders (`PENDING`)
- **Scope:**
  1. `GrowthScreen.kt` & `LifeSystemsSection.kt`: confirm crisp `Life Systems` header, collapsible `Specialist Hubs (11)` drawer + `Back to Systems`, and zero legacy Growth Lab wall.
  2. `GrowthHubBodyAndMindMap.kt`: replace plain progress bars on `"heatmap"` tab with an interactive **Anterior (Front) / Posterior (Back)** Canvas anatomical muscle map (`Both / Front / Back` toggle, Ember muscle highlighting, tappable regions + accessible muscle chips, linked detail card with `Sets This Week`, `Filter Routine >`, `Calisthenics Drivers`, `Logged:` exercises).
  3. `TimeBlockingScreen.kt` (+ `WaveAndDial`, `ReviewAndWeek`, `Modals`): align `Now` mode layout & Quick Add bar 1:1 with Preview while keeping Horizon Wave, Radial Dial, accessible schedule list, split/combine/resize/copy-day, work/rest timer, past-time log, and Review.
  4. `RemindersScreen.kt`: convert raw `OutlinedTextField` quiet hour inputs (`"Quiet Start"` / `"Quiet End"`) to interactive `DropdownMenu` selectors (`22:30` / `07:00`), verify 6 `ENABLED REMINDER CHANNELS` rows and offline evaluation footer.
- **Done Gate:** `LifeSystemsParityTest`, `TimeBlockingOverhaulAndCircadianTest`, `WholeAppPolishContractTest`, and `:app:compileDebugKotlin` pass **100%**.

### Phase 5 — Area 3 Rebuild (Native Insights & Settings) + Full QA & APK Closeout (`PENDING`)
- **Scope:**
  1. `InsightsScreen.kt` & `AnalyticsAndReviewEngine.kt`: add drawn outer vertex labels (`LEARN (%)`, `BUILD (%)`, `BODY (%)`, `MIND (%)`) + 70% dashed benchmark ring on `Pillar Balance Radar`, 5-axis labels (`Learn`, `Build`, `Body`, `Mind`, `Care`) on `Five-Pillar Equilibrium Radar`, `Max:` top-right in `MatrixDomainGridCard`, Deep Analytics panels (`CategoryDonutChart`, `EnergyDistributionBar`, `HabitMoodTrendChart`, 14-week heatmap, `Comparative7d30dGrid`, `Target Velocity`), and align `energyBalancePercent` empty default cleanly.
  2. `SettingsScreen.kt` & `ThemeAndSafeguardsPanels.kt`: MVD full-width selectable practice buttons without noisy checkboxes, `customNote` on Recent Friction Logs, live `{N} found` placeholder counter in `Data & Privacy`, structured `About` rows (`UX-01 ExactAlarm`, `UX-02 Schema v25`, `100% On-Device`) + `Life Systems Guide` dialog (preserving all `NativeIdentityContractTest` & `WholeAppPolishContractTest` tokens).
  3. **Full Verification Suite:**
     - Native: `test ! -e native/local.properties`, `:app:testDebugUnitTest` (100% pass across all 32+ suites), `:app:lintDebug` (`0` errors), `:app:assembleDebug` + `apksigner verify --print-certs`.
     - Web: `npm run verify:alarm-lock` (`7/7 OK`), `npm test` (100% pass), `compile_applet` + `lint_applet`, `restart_dev_server`, headless Playwright (`playwright-cli`) Desktop (`1440x900`) & Mobile (`390x844`) inspection across Insights/Analytics, Time Blocking, Today, Systems, Settings.
     - Final continuity update in `AI_CURRENT_STATE.md`, `AI_TEST_EVIDENCE.md`, `AI_CHANGE_LEDGER.md`, and session log.
