# Continuity & Single-Phase Continuation Prompts — Cairn / BloomQuest v3.5.0

- **Plan Document:** `AI_SESSION_LOGS/2026-12-08_2130_phased-continuation-plan.md`
- **Detailed Audit:** `AI_SESSION_LOGS/2026-12-08_1725_continuity-checkpoint-and-audit.md`
- **Live Status:** `AI_CURRENT_STATE.md`
- **Current Checkpoint:** **Phase 1 COMPLETE** (`350/350` Web tests verified; `22` pure-Kotlin native suites / `190` tests compiled & run in chunks via `kotlinc 2.0.21`: **`173 PASS, 17 FAIL`** — `16` plugin contract failures + `1` TimeBlocking UI-parity string mismatch + `1` `SanctuaryJson.codec` compiler bug in `TimeBlockTimerAndWaveParityTest.kt`). Ready to execute **Phase 2** right now in chunked `kotlinc` mode!

---

## Phase 2 Prompt — Fix Plugin Overlap, `16` Plugin Tests & `TimeBlockTimerAndWaveParityTest` (RUN THIS NEXT)
```text
Execute ONLY Phase 2 from AI_SESSION_LOGS/2026-12-08_2130_phased-continuation-plan.md and AI_SESSION_LOGS/2026-12-09_0025_phase1-chunked-native-tests-and-readiness.md.

1. Use standalone OpenJDK 17 + /opt/kotlin-cli/kotlinc (run from Cwd=/app/applet/native/app) in small chunks so this 4 GiB container stays >2 GiB free RAM (do NOT run full AGP/KSP Gradle on this host).
2. Fix TimeBlockTimerAndWaveParityTest.kt (`SanctuaryJson.codec` -> `SanctuaryJson`) and re-run Chunk B2+timer cleanly.
3. Clean overlapping helper duplication in native/app/src/main/java/com/selfcarehero/nativeapp/plugins/*.kt without altering protected contracts, and fix all 16 failing tests in PluginPlatformContractTest (#31, #32, #37, #42, #43, #45, #47, #49, #51, #60, #63, #66, #71, #72, #73, #76) plus static-verify SanctuaryViewModel plugin host methods for PluginHostRobolectricTest.
4. Verify all pure-Kotlin plugin and domain test chunks pass, keep native/local.properties absent, and update AI_CURRENT_STATE.md + AI_SESSION_LOGS/. Do NOT start UI Areas 1-3 in this phase.
```

---

## Phase 2 Prompt — Fix Plugin Compiler Overlap & 18 Plugin Tests
```text
Execute ONLY Phase 2 from AI_SESSION_LOGS/2026-12-08_2130_phased-continuation-plan.md using the failure diagnostics captured in Phase 1.

1. Ensure OpenJDK 17 & Android SDK (/opt/android-sdk) are present.
2. Clean overlapping helper duplication in native/app/src/main/java/com/selfcarehero/nativeapp/plugins/*.kt without changing protected contracts, and fix all 16 failures in PluginPlatformContractTest plus the 2 failures in PluginHostRobolectricTest.
3. Verify :app:compileDebugKotlin, PluginPlatformContractTest, and PluginHostRobolectricTest pass 100% with safe single-JVM Gradle flags, then update AI_CURRENT_STATE.md and AI_SESSION_LOGS/. Do NOT start UI Areas 1-3 in this phase.
```

---

## Phase 3 Prompt — Area 1: Today Screen, App Chrome & Quick Actions Modal
```text
Execute ONLY Phase 3 (Area 1) from AI_SESSION_LOGS/2026-12-08_2130_phased-continuation-plan.md and AI_SESSION_LOGS/2026-12-08_1725_continuity-checkpoint-and-audit.md.

1. Align AppShellChrome.kt (20.dp x 2.dp Ember top bar indicator), TodayScreen.kt (clean greeting metadata, inline Pause/Complete/Start/Resume/15m Recover/Log friction controls on active/next/recovery cards, Planned/Completed accordions, stacked full-width RECALL DUE and NEXT CUE rows), TodayModals.kt, and GlobalModals.kt with 1:1 Web Preview parity.
2. Keep all Ink & Ember rules (zero Color.White/Color.Black/Color(0x/FontWeight.Black outside ui/theme/, >=48dp targets) and TodayAndNavigationParityTest / WholeAppPolishContractTest invariants intact.
3. Ensure JDK 17/SDK are present, verify :app:compileDebugKotlin plus TodayAndNavigationParityTest, WholeAppPolishContractTest, and NativeIdentityContractTest pass 100%, and update AI_CURRENT_STATE.md + AI_SESSION_LOGS/.
```

---

## Phase 4 Prompt — Area 2: Life Systems, Body Map, Time Blocking & Reminders
```text
Execute ONLY Phase 4 (Area 2) from AI_SESSION_LOGS/2026-12-08_2130_phased-continuation-plan.md and AI_SESSION_LOGS/2026-12-08_1725_continuity-checkpoint-and-audit.md.

1. Verify GrowthScreen.kt & LifeSystemsSection.kt cleanly use the Life Systems header + collapsible Specialist Hubs (11) drawer without legacy Growth Lab chrome.
2. Build an interactive Anterior (Front) / Posterior (Back) Canvas anatomical muscle map with Both/Front/Back toggle, Ember highlighting, clickable regions + accessible chips, and linked detail card in GrowthHubBodyAndMindMap.kt.
3. Align TimeBlockingScreen.kt (+ WaveAndDial/ReviewAndWeek/Modals) Now mode cleanly while keeping Horizon Wave, Radial Dial, accessible schedule list, split/combine/resize/copy-day, work/rest timers, and Review intact.
4. Replace raw OutlinedTextField quiet hours in RemindersScreen.kt with DropdownMenu selectors (22:30 / 07:00) and verify channel rows + offline footer.
5. Verify :app:compileDebugKotlin plus LifeSystemsParityTest, TimeBlockingOverhaulAndCircadianTest, WholeAppPolishContractTest, and NativeIdentityContractTest pass 100%, then update AI_CURRENT_STATE.md + AI_SESSION_LOGS/.
```

---

## Phase 5 Prompt — Area 3 (Insights & Settings) + Full Verification & APK Closeout
```text
Execute ONLY Phase 5 (Area 3 + Full Verification) from AI_SESSION_LOGS/2026-12-08_2130_phased-continuation-plan.md and AI_SESSION_LOGS/2026-12-08_1725_continuity-checkpoint-and-audit.md.

1. Align InsightsScreen.kt & AnalyticsAndReviewEngine.kt (outer vertex labels on 4-axis and 5-axis radars, 70% benchmark ring, Max: top-right on MatrixDomainGridCard, full Deep Analytics charts matching Web Preview).
2. Align SettingsScreen.kt & ThemeAndSafeguardsPanels.kt (MVD selectable rows without noisy checkboxes, customNote on Recent Friction Logs, live {N} found placeholder count, structured UX-01/UX-02/On-Device About rows + Life Systems Guide dialog) preserving all NativeIdentityContractTest tokens.
3. Verify test ! -e native/local.properties and run full Gradle suite (:app:testDebugUnitTest, :app:lintDebug, :app:assembleDebug) with safe flags + apksigner verify; run Web verify:alarm-lock, npm test, compile_applet + lint_applet, restart_dev_server, and playwright-cli browser visual audit; update AI_CURRENT_STATE.md, AI_TEST_EVIDENCE.md, AI_CHANGE_LEDGER.md, and AI_SESSION_LOGS/.
```
