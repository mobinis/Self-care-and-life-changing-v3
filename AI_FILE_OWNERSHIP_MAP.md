# AI File Ownership Map — BloomQuest / Cairn

Updated: 2026-12-05 (Batch 8 Plugin Platform, Visual Drag-and-Drop Builder & Time Blocking Parity: Web Preview + Shared Contract Fixtures `COMPLETE` & Live Verified (`348/348` tests, `0` TS errors, Vite build PASS, `7/7` alarm-lock, `23/23` reality audit, Chromium QA PASS); Native Kotlin sources implemented on disk (`PARTIAL`) while Native Compile / Gradle Tests / Lint / APK / Device QA **`BLOCKED`** in container)

---

## 1. Protected Application Roots (`PROTECTED` — Zero Cleanup Modifications)

| Path | Role | Owner / Authority |
|---|---|---|
| `src/` (incl. 7 alarm-locked files, `types/index.ts`, `data/seedData.ts`, `services/storagePersistence.ts`, `config.ts`) + Batch 8 Time Blocking Web Parity (`timeBlockTimerEngine.ts`, `timeBlockLifecycle.ts`, `timeBlockingEngine.ts`, `timeBlockingAnalytics.ts`, `betaViewModels.ts`, `TimeBlockingWaveAndDial.tsx`, `FocusSessionModal.tsx`, `BetaTimeBlockAgenda.tsx`, `TimeBlockingReviewAndWeek.tsx`, `TimeBlockEditSheet.tsx`, `TimeBlockingView.tsx`) + Batch 8 Plugin Platform & Visual Builder (`src/plugins/*`, `src/components/plugins/*`, routing/slot wiring in `AppContext.tsx`, `todayNavigation.ts`, `App.tsx`, `TodayScreen.tsx`, `ActionSheet.tsx`, `SettingsScreen.tsx`) | Reference Web PWA (`React 19`, `TS`, `Vite 6`, `Tailwind v4`, `STORAGE_VERSION = 25`, isolated `cairn_plugins_v1::`; `COMPLETE` & live verified) | Web Maintainer / Alarm Lock |
| `native/` — Protected Core (`alarms/`, `data/`, `SettingsDataStore.kt`, `PinLockScreen.kt`, `ui/screens/{SelfTestSection,AlarmHealthCheckSection,OemBatteryGuideDialog}.kt`, `widget/`, `importexport/`, `schemas/{2,3,4}.json`, `AndroidManifest.xml`, `build.gradle.kts`, `debug-only.keystore`) | Protected Native Android core infrastructure & identity anchors (Room `v4`, alarms, PIN, manifest untouched across Batch 8) | Native Android Maintainer / Alarm Lock |
| `native/` — Time Blocking + Plugin Platform Parity + `state_vault` `v25` (`Models.kt`, `PinSecurityAndBackupEngine.kt`, `PinSecurityBackupMigrationTest.kt`, `FocusSessionEngine.kt`, `TimeBlockLifecycleEngine.kt`, `TimeBlockingEngine.kt`, `TimeBlockingAnalytics.kt`, `TodayNavigationEngine.kt`, `plugins/PluginSchemaAndProfile.kt`, `SanctuaryViewModel.kt`, `MainActivity.kt`, `GlobalModals.kt`, `TimeBlocking{WaveAndDial,Modals,ReviewAndWeek,Screen}.kt`, `PluginsScreens.kt`, `TodayScreen.kt`, `SettingsScreen.kt`, `TimeBlockLifecycleParityTest.kt`, `TimeBlockTimerAndWaveParityTest.kt`, `PluginPlatformContractTest.kt`, `assets/sample_plugins/daily-calm-checkin.bloomplugin`) | Native Android Batches 1–8 implementation on disk (`PARTIAL` — Kotlin compile, Gradle unit tests, Android Lint, APK & device runtime **`BLOCKED`** in container) | Native Android Maintainer |
| `native/` — Batch 4 Mind Map (`domain/MindMapEngine.kt`, `ui/screens/MindMapSection.kt`, `MindMapParityTest.kt`, `GrowthHubBodyAndMindMap.kt`, `GrowthScreen.kt`, `SanctuaryViewModel.kt`) | Native Android Batch 4 Mind Map (`PARTIAL` — compile & device runtime `BLOCKED` in container) | Native Android Maintainer |
| `native/` — Batch 5 Life Systems (`domain/LifeSystemEngine.kt`, `ui/screens/LifeSystemsSection.kt`, `LifeSystemsParityTest.kt`, `TodayScreen.kt`, `SanctuaryViewModel.kt`) | Native Android Batch 5 Life Systems (`PARTIAL` — compile & device runtime `BLOCKED` in container) | Native Android Maintainer |
| `native/` — Batch 6 Whole-App Polish (`MainActivity.kt`, `ui/components/{AppShellChrome,GlobalModals}.kt`, `ui/screens/{TimeBlockingScreen,InsightsScreen,UrgeSurfingScreen,GrowthHubBodyAndMindMap,GrowthScreen,ReflectScreen,RemindersScreen,TodayModals}.kt`, `WholeAppPolishContractTest.kt`) | Native Android Batch 6 Phone/Accessibility/Visual Polish (`PARTIAL` — compile & device runtime `BLOCKED` in container) | Native Android Maintainer |
| `native/app/build/outputs/apk/debug/app-debug.apk` (gitignored, not present in container) | Debug APK target (`BLOCKED` in container — missing JDK 17 / Android SDK 36 / Gradle) | Build Artifact (`BLOCKED`) |
| `tests/` (`*.test.ts` x47 incl. `pluginPlatformParity.test.ts` & `timeBlockTimerAndWaveParity.test.ts` + `fixtures/{plugin-contract-v1.json,timeblocking-contract-v25.json}` + `tests/audit/expensive-device-reality-audit.test.ts`) + `samples/plugins/` | Web/contract unit & parity suites (`348` tests PASS) + static device audit (`23` PASS) + canonical `.bloomplugin` sample artifacts | Verification Suite |
| `.github/workflows/` (`web.yml`, `native.yml`, `build-apk.yml`) | CI definitions (`web.yml` runs `npm ci`, backed by `package-lock.json`; `build-apk.yml` disabled) | CI / Release Owner |
| `scripts/` (`verify-alarm-lock.mjs`, `build_native_signed_apk.sh`, `build_real_apk.sh`, `generate-icons.js`, `package_deliverables.py`) | Build & verification scripts (`package_deliverables.py` includes `samples/` & `versionCode 36`) | Build / Release Owner |
| `package.json`, `package-lock.json`, `tsconfig.json`, `vite.config.ts`, `server.js`, `index.html`, `metadata.json`, `.env.example`, `.gitignore` | Web manifests, canonical npm lockfile (`package-lock.json`), PWA build config (Workbox precaches `.bloomplugin`), download server | Web Build & Server |
| `firebase.json`, `firebase-applet-config.json`, `firebase-blueprint.json`, `firestore.rules` | AI Studio Firebase Web config | Web Cloud Backup |
| `public/` PWA icons, standalone HTMLs, `public/assets/sample_plugins/daily-calm-checkin.bloomplugin`, `public/downloads/` (`mirrors.json`, freshly packaged `v3.5.0` ZIPs + `.sha256` + `README.txt`, Build-36 `.apk.sha256`), `public/assets/aistudio/**` | Active PWA runtime assets, canonical sample `.bloomplugin`, reconciled download metadata (`OPEN-005`), AI Studio prompt attachments | Web Assets / User Attachments |
| `DECISIONS/` (`ADR-001`..`ADR-004`) & `TASKS/` (`BQ-001`..`BQ-024`) | Historical ADRs & milestone specs | Architectural History |
| `docs/sessions/*.md` (19 files) | Append-only chronological session logs (Nov 14 – Nov 27) | Historical Audit Trail |
| `THIRD_PARTY_NOTICES.md` | Legal notices incl. AOSP DeskClock (`Apache-2.0`) & Fossify Clock (`GPL-3.0`) | Release Compliance |

---

## 2. Canonical Documentation & Continuity Layer (Active Source of Truth)

| Path | Purpose |
|---|---|
| `AI_CORE_OPERATING_RULES.md` | **Mandatory #1 Permanent Operating Rules** |
| `docs/README.md` | Canonical documentation index (`2026-12-05`) |
| `docs/CURRENT_ARCHITECTURE.md`, `CURRENT_TESTING.md`, `CURRENT_ANDROID_RELEASE.md`, `CURRENT_ALARM_SAFETY.md`, `CURRENT_DATA_AND_MIGRATIONS.md`, `CURRENT_REPOSITORY_STRUCTURE.md`, `CURRENT_KNOWN_LIMITATIONS.md`, `CURRENT_NATIVE_PARITY_MAP.md`, `COHESION_PROGRESS.md`, `SESSION_HANDOFF.md` | Current technical, parity, and reconciled working ledgers (`2026-12-05`) |
| `docs/BRAND_CAIRN.md`, `docs/brand/cairn-mark.svg`, `docs/DESIGN_TOKENS.md`, `docs/research/RESEARCH_REGISTER.md` | Active brand, Ink & Ember token spec, and clinical science register |
| `docs/SELFTEST_SPEC.md`, `docs/PHONE_TEST_CHECKLIST.md`, `docs/PHONE_TEST_LIST.md`, `docs/ANDROID_COMPLETENESS_CHECKLIST.md`, `docs/SESSION_HANDOFF_TEMPLATE.md` | Active self-test & physical-device QA checklists |
| `docs/TIME_BLOCKING_INSPECTION.md` | Time Blocking Redesign inspection (`Q1–Q10`) & `NO_MIGRATION_REQUIRED` scope verification for Slice 1 |
| `docs/TIME_BLOCKING_SLICE2_MIGRATION_PROPOSAL.md` | **Slice 2 Past-Time Logging Data & Migration Specification (`DEC-020` / Option A `APPROVED & Implemented`)** |
| `docs/BATCH8_MIGRATION_AND_DESIGN_PROPOSAL.md` | Batch 8 Decision Gates `Q1–Q10` & `OPEN-008` (`NEEDS_DECISION`) Compatibility & Migration Proposal (`DEFERRED`) |
| `docs/BATCH8_IMPLEMENTATION_RECORD.md` | Batch 8 file inventory, checksums, and verification record |
| `AI_CORE_OPERATING_RULES.md`, `AI_PROJECT_CONTRACT.md`, `AI_CURRENT_STATE.md`, `AI_PROTECTED_BOUNDARIES.md`, `AI_FILE_OWNERSHIP_MAP.md`, `AI_TEST_EVIDENCE.md`, `AI_CHANGE_LEDGER.md`, `AI_DECISION_LOG.md`, `AI_BLOCKERS_AND_UNKNOWNs.md`, `AI_CLEANUP_START_STATE.md`, `AI_CLEANUP_INVENTORY.md`, `AI_CLEANUP_FINAL_REPORT.md`, `AI_SESSION_LOGS/` | Cross-session AI continuity & mandatory Rule 14 journal system |

---

## 3. Frozen Legacy & Local-Only Sensitive Paths

| Path | Description | Policy / Status |
|---|---|---|
| `.local-signing/` (`cairn-release.keystore`, `.env.release-signing`) | Permanent PKCS12 release keystore & local env credentials (`OPEN-001` Option B) | **LOCAL-ONLY (`NEVER` in Git, gitignored). Currently `ABSENT` in `/app/applet` — must NOT be regenerated silently.** |
| `app/` (skeleton + web runtime assets + local-only `app/google-services.json`) | Legacy Kotlin/Compose `WebViewAssetLoader` shell (`com.aistudio.selfcarehero.kzpvqw`, `v2.5.0`) | Skeleton preserved (`OPEN-002`) |
| `android/` (`51 MB`) | Legacy Capacitor 8.6 Java wrapper (`com.bloomquest.app`, `v3.4.0`, disabled in `build-apk.yml`) | Frozen legacy (`OPEN-003`) |
| Root `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `gradlew*`, `gradle/`, `capacitor.config.ts` | Legacy root Gradle & Capacitor configuration | Frozen legacy (`OPEN-003`) |
| `tmp/build_real_apk.sh` | Tiny (`343 B`) disabled guard stub | Prevents old packaging command from running |

---

## 4. Historical Archive (`docs/archive/` — 56 Files Preserved Byte-Identical)

- `docs/archive/INDEX.md`, `root-docs/` (29), `docs-legacy/` (9), `v5_specs/` (3), `prompts/` (2), `screenshots/` (6), `release-checksums/` (7).
