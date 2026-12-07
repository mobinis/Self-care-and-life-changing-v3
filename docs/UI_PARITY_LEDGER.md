# Cairn Native vs Web Preview UI Parity Ledger (S13)

- **Authority:** `BloomPlugin_Master_Plan_cb097bbe.md` (Part 3, S13)
- **Last updated:** 2026-12-07
- **Native app:** `native/` (`io.github.mobinis.cairn`, `com.selfcarehero.nativeapp`, `v3.5.0` / `versionCode = 36`)
- **Web preview:** `src/` (`STORAGE_VERSION = 25`)
- **Referenced S13 PDF status:** `MISSING` (`NO_PDF_FOUND` anywhere under `/app/applet`; only the Master Plan S13 summary is available on disk).

> **Rule:** Never hide a difference by updating preview visuals while leaving native behavior different, or by copying an unverified preview into native. Every discrepancy stays `NEEDS_DECISION`, `PARTIAL`, `BLOCKED`, or `UNKNOWN` until explicitly resolved and backed by fixtures/evidence.

---

## 1. Observed Surface Discrepancies (S13 Parity Decision Records)

| Area | Native observed behavior | Preview observed behavior | Canonical product decision | Authoritative data source | Native status | Preview status | Shared fixture | Status |
|---|---|---|---|---|---|---|---|---|
| **Global style, typography & shape** | Expressive/script display font (`Theme.kt`, `Type.kt`), capsule/rounded shapes in `AppShellChrome.kt` | Geometric/humanist sans-serif, `12-16px` rounded rectangles | Choose one canonical design system and express both from shared tokens | Host design tokens (`native/.../ui/theme/` & `docs/DESIGN_TOKENS.md`) | `PARTIAL` | `PARTIAL` | `MISSING` | `NEEDS_DECISION` |
| **Fourth bottom-nav tab** | `Growth` (`SanctuaryRoute.GROWTH`, `AppShellChrome.kt`), 12 `GrowthHub` items (`GrowthScreen.kt`) | `Systems` with Specialist Hubs (11) drawer | Owner must explicitly pick `Growth`-first vs `Systems`-first before Phase 5 | `TodayNavigationEngine.kt` & `SanctuaryViewModel.kt` | `NATIVE_ACTIVE` | `CONFLICTING` | `MISSING` | `NEEDS_DECISION` |
| **Home top-bar shield icon** | Top bar renders Cairn mark, title/subtitle, notification/badge, theme toggle, overflow (no separate Home shield icon verified) | Separate shield icon beside bell on Home header | Decide whether lock/shield badge belongs in global top bar or Settings/Security | `AppShellChrome.kt` / `PinSecurity` | `UNVERIFIED_UI` | `REPORTED_IN_S13` | `MISSING` | `NEEDS_DECISION` |
| **Home / Today hierarchy** | Daily Focus Stone, split Recall due & Next cue tiles, "Plugins & Visual Builder" card in `TodayScreen.kt` | Life Systems onboarding, Immediate Context group, "Plugins & Builder (0)" card | Define single canonical section order & empty-state rules per S12/S13 | Host Room v4 + Vault v25 | `PARTIAL` | `CONFLICTING` | `MISSING` | `NEEDS_DECISION` |
| **Time Blocking controls & circadian strip** | `Now / Plan / Review` below date card; Quick Add at bottom (`TimeBlockingScreen.kt`) | Mode bar, `Log past time` & `Tools` on top; 7-day strip; Adenosine Clearance Window indicator; Quick Add above timeline (`15/25/45m`, `Next gap/Now/Unscheduled`) | Confirm circadian/biological indicators & phone card order | Authoritative block model (`TimeBlockingEngine.kt`, `TimeBlockLifecycleEngine.kt`, `CircadianSleepEngine.kt`) | `PARTIAL` | `CONFLICTING` | `tests/fixtures/` check needed | `NEEDS_DECISION` |
| **Quick Actions layout** | Native quick actions (`TodayModals.kt`) | 8 tiles plus 2 full-width rows | Define one canonical action registry + responsive grid policy | Canonical action registry (Phase 5 target) | `PARTIAL` | `CONFLICTING` | `MISSING` | `NEEDS_DECISION` |
| **Insights metrics & radar** | `InsightsScreen.kt` (`RadarBalance` / progression tabs) | Progression card, tool grid, 4-axis radar (`Learn, Build, Body, Mind`) | Canonicalize 4-axis vs 5-axis radar & explicit provenance; no synthetic floors | `AnalyticsAndReviewEngine.kt` | `PARTIAL` | `CONFLICTING` | `MISSING` | `NEEDS_DECISION` |
| **Plugin package schema & slots** | `PluginSchemaAndProfile.kt` & `PluginArchiveAndS2Validator.kt`: accepts BOTH S2 `graph/*.json`+`checksums.sha256` AND Native v1 `document.json`+`SHA256SUMS.json`; slot `approved.plugin.detail`; 4 `plugin.*` caps | `src/plugins/pluginSchema.ts`: `today_quick_action` + `plugin_detail`, `host.*` caps (explicitly denied on native) | Native `HostCompatibilityProfile` is authoritative; S2 & Native v1 normalize to one `PluginPackageBundle`; web-only `host.*` assumptions deferred to Phase 5 broker | `PluginSchemaAndProfile.kt` (`native/`) | `COMPLETE_ON_DISK` (`NOT_RUN_NO_JDK`) | `CONFLICTING` | Normalized (S2 + v1 verified on disk) | `PARTIAL_2B_COMPLETE` |

---

## 2. Three-Way Plugin Artifact Conflict (Verified on Disk)

1. **`native/` Engine & `docs/plugin-context/DAILY_CALM_CHECKIN_PACKAGE/`:** Uses `manifest.json`, `document.json`, `SHA256SUMS.json`, `targetSlots: ["approved.plugin.detail"]`, 4 capabilities (`plugin.metadata`, `plugin.storage`, `plugin.themeTokens`, `plugin.localComputation`). **Accepted & normalized by `PluginPackageValidator`.**
2. **Root `daily-calm-checkin-1.0.0/` + `daily-calm-checkin-1.0.0.bloomplugin` + `SUBMISSION_REPORT.md`:** Uses Master Plan S2 structure (`formatVersion: 1`, `graph/{screens,workflows,selectors,commands}.json`, `tests/*.json`, `checksums.sha256`, `SIGNATURE_STATUS.txt`, `slots`, `capabilities`). **Reconciled in Phase 2b via `S2PluginPackageNormalizer`:** both `.bloomplugin` ZIP and folder validate and normalize into the identical `PluginPackageBundle` (tests `#32`–`#34`, JVM execution pending JDK/SDK).
3. **`samples/plugins/daily-calm-checkin/` + `src/plugins/*`:** Uses `org.cairn.sample.daily_calm_checkin` (underscore ID) and `host.read.today_summary`, `host.write.practice_checkin`, `host.navigate.approved_slot`. **Rejected strictly by native validator (test `#35`):** `INVALID_PLUGIN_ID`, `CAPABILITY_DENIED`, `UNKNOWN_SLOT`.

---

## 3. Omitted-Surface Parity Backlog (From S13 — Unverified Live Device Parity)

Every surface below lacks live device screenshots/evidence in this workspace and remains `UNKNOWN` / `UNVERIFIED` until Phase 2f–6 verification runs on Android hardware/emulator:

- [ ] Plugin Manager (`PluginsManagerScreen`)
- [ ] Security / Capability Disclosure Sheet
- [ ] Orphaned-Data Cards & Re-link UI (implemented on disk in Phase 2c; live device screenshot verification pending `[D-001]`)
- [ ] Visual Drag & Drop Editor (`PluginVisualEditorScreen`)
- [ ] Accessible Outline Editor
- [ ] Deterministic Simulator
- [ ] Specialist Growth Hubs (12 hubs in `GrowthHub`)
- [ ] Feynman Recall (`FeynmanRecallSection`)
- [ ] Mind Map (`MindMapSection`)
- [ ] Things I Learned
- [ ] Calisthenics (`WorkoutScienceEngine`)
- [ ] Transformation
- [ ] Progression Lab
- [ ] Learning Recall (`Sm2SpacedRepetitionEngine`)
- [ ] Library
- [ ] Explorations
- [ ] Compounding
- [ ] Time Blocking Plan / Review subviews (`TimeBlockingReviewAndWeek`)
- [ ] Review Ledger
- [ ] Log Past Time
- [ ] Full Options editor
- [ ] Tools menu
- [ ] Alarms (`RemindersScreen`, `HardAlarmActivity`, `AlarmRingingService`)
- [ ] Diagnostics (`AlarmHealthCheckSection`, `DeviceSelfTestRunner`)
- [ ] Dark theme & High-contrast validation
- [ ] PIN / Lock Screen (`PinLockScreen`)
- [ ] Backups & APK/JSON export hubs (`SettingsScreen`, `BackupSafManager`)
- [ ] Theme / UI Settings
- [ ] Multi-day Alarms

---

## 4. Next Action for Parity

- **Owner decisions needed before Phases 5–6:** Confirm canonical 4th tab (`Growth` vs `Systems`), Home layout order, Insights radar axis count (4 vs 5), and attach the missing S13 PDF if exact screenshot pixel/copy deltas are required beyond the Master Plan summary.
- **Technical status after Phase 2c–2f:** S4 orphan/re-link/staged-import, S12 shared screen state machine (`approved.plugin.detail`), S5 lifecycle/rollback/quarantine, and S10 `PluginTestRunner` conformance implemented on disk (`tests #01–#46` written; JVM/APK execution `NOT_RUN` pending `[D-001]`). Next milestone after `[D-001]` runtime check: **Phase 3a** (`Export Context` S9 generator).
