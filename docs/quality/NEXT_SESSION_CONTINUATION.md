# Next Session Continuation Guide

## 1. Baseline State as of December 13, 2026
- **Test Baseline:** 461 passing tests across 57 suites (`npm test`).
- **Alarm Lock Status:** 7/7 protected files match SHA-256 baselines (`scripts/verify-alarm-lock.mjs`).
- **Quality Catalog:** 1,450 granular checks strictly validated across 10 modular `.jsonl` files in `docs/quality/catalog/`.
- **TypeScript:** 0 type errors (`tsc --noEmit`).
- **Cleaned Dead Code:** Deleted verified dead files (`FrictionGateModal.tsx`, `PWAInstallButton.tsx`, `usePWAInstall.ts`, `build_apk_tmp/`, `extracted_prompt/`).
- **Defects Resolved:**
  - `DEF-WEB-003` (14-day bar chart overflow on 360x800).
  - `DEF-SEC-002` (Video & Book URL sanitization against javascript:/data: links).
  - `DEF-SEC-001` (SSRF private IP and metadata filter on AI Gateway and clients).
  - `DEF-WEB-001` (Fallback provider catalog for 11 platforms on offline/503).
  - `DEF-WEB-002` (Double-click idempotency guard on proposal execution).
  - `DEF-NAT-003` (Proposal undo status marked as "undone").
  - `DEF-NAT-004` (Plugin draft capability derivation for record_list & timer_countdown).
  - `DEF-NAT-002` (Privacy opt-in defaults set to false).

---

## 2. Items Awaiting User Authorization
1. **`DEF-NAT-001` (Android Internet Permission):**
   - File: `native/app/src/main/AndroidManifest.xml`
   - Issue: Manifest currently lacks `<uses-permission android:name="android.permission.INTERNET" />`.
   - Action Required: Request user approval to add the internet permission to `AndroidManifest.xml` so native Android can communicate with external AI providers when opted in.
2. **`DEF-UI-001` (Sage Green Tokens in Alarm Modal):**
   - Files: `src/components/reminders/AdaptiveReminderCenterModal.tsx`, `HighPriorityAlarmModal.tsx`
   - Issue: Sage green hex codes diverge from pure Ink & Ember monochrome tokens.
   - Action Required: Request user approval to update the SHA-256 alarm lock baseline to permit replacing sage green with Ink & Ember tokens.

---

## 3. Immediate Next Steps for Next Session
1. If user grants authorization for `DEF-NAT-001`, add the internet permission to `AndroidManifest.xml`.
2. Connect a physical Samsung Galaxy M31s device or configure a hardware-accelerated Android emulator to run native instrumentation tests.
3. Review and expand the 12 Specialist Hubs with additional user-provided curricula or video resources as desired.
