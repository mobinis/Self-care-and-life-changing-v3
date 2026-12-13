# Requirements Traceability Map

| Requirement / Prompt Mandate | Implementing File(s) | Quality Check ID(s) | Verification Evidence | Status |
|---|---|---|---|---|
| **Native Android Authority** | `native/app/src/main/java/...` | `QC-ALM-0001` to `QC-ALM-0150` | Android Kotlin codebase verified; runtime blocked in container | **BLOCKED (Documented)** |
| **Local-First Data Residency** | `src/services/storagePersistence.ts`, `native/.../data/AppDatabase.kt` | `QC-DAT-0001` to `QC-DAT-0130` | 2-layer local persistence verified; 0 external sync calls | **PASS** |
| **Backup & Restore with SHA-256** | `native/.../domain/BackupSafManager.kt`, `src/services/storagePersistence.ts` | `QC-DAT-0081` to `QC-DAT-0110` | Checksum verification unit tests pass in `tests/timeblocking-remodel-batch1.test.ts` | **PASS** |
| **Monochrome Calm Ink & Ember UI** | `src/index.css`, `native/.../ui/theme/Color.kt` | `QC-UI-0001` to `QC-UI-0130` | Tailwind CSS variables, WCAG AAA contrast, zero horizontal overflow | **PASS** |
| **Samsung Galaxy M31s Optimization** | `src/components/HeaderBar.tsx`, `AnalyticsCharts.tsx` | `QC-UI-0001` to `QC-UI-0040` | Tested on 360x800 viewport; touch targets >= 48dp | **PASS** |
| **Journal Hub & Specialist Hubs** | `src/screens/GrowthScreen.tsx`, `native/.../JournalHubEngine.kt` | `QC-JNL-0001` to `QC-JNL-0170` | 12 Specialist Hubs implemented with science-backed cards and navigation | **PASS** |
| **Franklin Virtues Compounding Hub** | `src/screens/FranklinVirtuesScreen.tsx`, `JournalAndLibraryEngineTest.kt` | `QC-JNL-0126` to `QC-JNL-0170` | 13 Virtues matrix, 7-day compounding, weekly rotation verified | **PASS** |
| **Systems Library & Video Guides** | `src/screens/VideoLibraryScreen.tsx`, `BookLibraryScreen.tsx` | `QC-JNL-0001` to `QC-JNL-0080` | Reading progress, video progress, DEF-SEC-002 URL validation | **PASS** |
| **Cloud AI Hub: 11 Providers** | `server/aiGatewayHandler.js`, `CloudAiHubPanel.tsx`, `CloudAiHubEngine.kt` | `QC-AI-0001` to `QC-AI-0060` | Fallback catalog exports all 11 providers with unconfigured default status | **PASS** |
| **SSRF Prevention & Security** | `server/aiGatewayHandler.js`, `CloudAiHubEngine.kt` | `QC-AI-0061` to `QC-AI-0100`, `QC-SEC-0001` | Private IP and cloud metadata hosts rejected across all layers | **PASS** |
| **Proposal Review & Undo Actions** | `CloudAiHubPanel.tsx`, `CloudAiHubEngine.kt`, `SanctuaryViewModel.kt` | `QC-AI-0126` to `QC-AI-0200` | Double-click idempotency guard and undo status "undone" verified | **PASS** |
| **Offline Deterministic Distiller** | `src/plugins/pluginTier2Engine.ts` | `QC-PLG-0051` to `QC-PLG-0090` | Operates 100% offline; attaches NON_AI_NOTICE banner without network | **PASS** |
| **Declarative Plugin Engine** | `src/plugins/pluginTier2Engine.ts`, `CloudAiHubEngine.kt` | `QC-PLG-0001` to `QC-PLG-0050` | 7 capability types supported, schema validation, isolated storage | **PASS** |
| **Time Blocking & Canonical States** | `src/screens/TimeBlockScreen.tsx`, `TodayScreen.tsx` | `QC-TBG-0001` to `QC-TBG-0130` | 6 Canonical states (planned, in_progress, completed, paused, skipped, recovery) | **PASS** |
| **Deep Analytics & Bar Charts** | `src/components/analytics/AnalyticsCharts.tsx` | `QC-ANA-0001` to `QC-ANA-0130` | DEF-WEB-003 fixed; responsive horizontal scroll container on 360x800 | **PASS** |
| **Protected Alarm Lock Retention** | 7 files locked by SHA-256 | `QC-ALM-0106` to `QC-ALM-0140` | `npm run verify:alarm-lock` passes 7/7 files | **PASS** |
