# Cleanup and Replacement Inventory

## 1. Executive Summary
This document provides a comprehensive accounting of dead, redundant, obsolete, and buggy code, temporary artifacts, and files evaluated across the Cairn / BloomQuest codebase during the December 13, 2026 audit and cleanup.

All deletions followed strict multi-point verification:
1. Durable checkpointing prior to removal (`checkpoints/pre-audit-2026-12-13/`).
2. Exact file dependency graph inspection (zero live imports, routes, or dynamic invocations).
3. Preservation of all protected boundaries (alarm lock SHA-256 baseline, Room schema v4, AndroidManifest.xml).
4. Automated test suite verification (`npm run verify:alarm-lock`, `tsc --noEmit`, and `npm test` 461/461 passing).

---

## 2. Removed Artifacts and Dead Code

| Path | Category | Reason for Deletion | Safety & Verification Evidence |
|---|---|---|---|
| `src/components/habits/FrictionGateModal.tsx` | Dead React Component | Replaced by `FrictionJournalGateModal.tsx` and unified habit action sheets in prior session; 0 active imports across codebase. | `grep -rnIE "FrictionGateModal" src/` returned 0 hits outside the deleted file itself. Full test suite passing. |
| `src/components/pwa/PWAInstallButton.tsx` | Obsolete Web PWA UI | Native Android is the source of truth; PWA browser install button was deprecated in favor of native APK package. | Zero references in `App.tsx` or navigation screens. |
| `src/components/pwa/usePWAInstall.ts` | Dead Hook | Companion hook to `PWAInstallButton.tsx`. `beforeinstallprompt` event listener dead code. | 0 references in active application tree. |
| `build_apk_tmp/` | Build Artifact Directory | Stale temporary directory from previous native APK build script execution. | Ephemeral scratch directory; not checked into git. |
| `extracted_prompt/` | Temporary Text Artifact | Scraping artifact from previous session prompt parsing. | Unused text artifact; 0 code references. |

---

## 3. Preserved Fixtures and Intentional Test Surfaces

During the audit, the following files were inspected and **explicitly retained**:
- `tests/fixtures/sample-plugins/*` and `public/assets/sample_plugins/*`: Required for declarative plugin verification tests (`tests/pluginPhase2Phase3.test.ts`, `tests/pluginPhase4.test.ts`).
- `src/screens/JournalScreen.tsx` & `src/screens/SkillsScreen.tsx`: Required test contract surfaces referenced in parity tests (`tests/pluginPlatformParity.test.ts`).
- `checkpoints/*`: Durable safety snapshots preserved in immutable state.
- `docs/quality/logs/*`: Audit logs preserved for traceability.

---

## 4. Post-Cleanup Verification Checklist
- [x] Protected Alarm SHA-256 Checksum Verification: 7/7 files OK (`scripts/verify-alarm-lock.mjs`).
- [x] TypeScript Compilation (`tsc --noEmit`): 0 errors.
- [x] Vitest/Node Test Suite: 461 tests passed across 57 suites.
- [x] Mobile Viewport Verification: No regressions on 360x800 viewport.
