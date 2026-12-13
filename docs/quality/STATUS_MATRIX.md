# Status Matrix: Full Cross-Platform Verification

*Authority:* **Native Android is the primary product and sole authority.** Web preview is an auxiliary parity surface only.

| Feature Domain | Feature Name | Native Unit / Contract | Native UI / Integration | Emulator | Physical Galaxy M31s | Web Preview Parity | Notes & Blockers |
|---|---|---|---|---|---|---|---|
| **Alarms** | DirectBoot Payload Encoding | BLOCKED | BLOCKED | BLOCKED | NOT RUN | PASS | Native toolchain absent; web mock verifies schema |
| **Alarms** | State Machine Transitions | BLOCKED | BLOCKED | BLOCKED | NOT RUN | PASS | State machine unit tests written in Kotlin |
| **Alarms** | Ringing Policy & Audio Stream | BLOCKED | BLOCKED | BLOCKED | NOT RUN | PASS | Web uses HTML5 audio; Android requires AudioAttributes |
| **Alarms** | Watchdog Recovery Heartbeat | BLOCKED | BLOCKED | BLOCKED | NOT RUN | PASS | Web recovers via tab visibility change |
| **Alarms** | Adaptive Reminder Center UI | BLOCKED | BLOCKED | BLOCKED | NOT RUN | FAIL | DEF-UI-001 locked sage green tokens; SHA-256 protected |
| **Data** | Room Database Schema v4 | BLOCKED | BLOCKED | BLOCKED | NOT RUN | PASS | Room schema JSON intact; Web mirrors via IndexedDB |
| **Data** | StoragePersistence Layer 1 & 2 | N/A | N/A | N/A | N/A | PASS | Web dual-layer IndexedDB + LocalStorage verified |
| **Data** | Backup SAF Export/Import | BLOCKED | BLOCKED | BLOCKED | NOT RUN | PASS | Web JSON import/export validates SHA-256 checksums |
| **Data** | PIN Security & Backoff Lockout| BLOCKED | BLOCKED | BLOCKED | NOT RUN | PASS | Biometric/PIN logic written in Kotlin & TypeScript |
| **Cloud AI** | 11-Provider Catalog & Fallback | BLOCKED | BLOCKED | BLOCKED | NOT RUN | PASS | DEF-WEB-001 resolved; catalog initialized unconfigured |
| **Cloud AI** | SSRF Protection & Private IP | BLOCKED | BLOCKED | BLOCKED | NOT RUN | PASS | DEF-SEC-001 resolved on server, web, and Kotlin |
| **Cloud AI** | Native Internet Permission | FAIL | FAIL | FAIL | NOT RUN | N/A | DEF-NAT-001: Protected AndroidManifest.xml lacks INTERNET |
| **Cloud AI** | Proposal Execution Idempotency| BLOCKED | BLOCKED | BLOCKED | NOT RUN | PASS | DEF-WEB-002 resolved; prevents double-tap race |
| **Cloud AI** | Proposal Undo Status Reversion | BLOCKED | BLOCKED | BLOCKED | NOT RUN | PASS | DEF-NAT-003 resolved; status marked as "undone" |
| **Journal** | Resource URL Sanitization | BLOCKED | BLOCKED | BLOCKED | NOT RUN | PASS | DEF-SEC-002 resolved; blocks javascript:/data: links |
| **Journal** | 12 Specialist Hubs Navigation | BLOCKED | BLOCKED | BLOCKED | NOT RUN | PASS | All 12 hubs render with science-backed cards |
| **Journal** | Franklin Virtues 13-Week Cycle| BLOCKED | BLOCKED | BLOCKED | NOT RUN | PASS | Grid calculations and weekly rotation verified |
| **Journal** | Note Encryption & Local Storage| BLOCKED | BLOCKED | BLOCKED | NOT RUN | PASS | Zero network transmission; stored locally |
| **Plugins** | Declarative Manifest Validator | BLOCKED | BLOCKED | BLOCKED | NOT RUN | PASS | 7 capability types supported and validated |
| **Plugins** | Deterministic Rule Distiller | BLOCKED | BLOCKED | BLOCKED | NOT RUN | PASS | 100% offline rule distillation; NON_AI_NOTICE banner |
| **Plugins** | Plugin Sandbox State Isolation | BLOCKED | BLOCKED | BLOCKED | NOT RUN | PASS | Namespaced storage partitions verified |
| **Timeblock**| Canonical 6 Block States | BLOCKED | BLOCKED | BLOCKED | NOT RUN | PASS | Planned, in_progress, completed, paused, skipped, recovery |
| **Timeblock**| Timeline Collision Detection | BLOCKED | BLOCKED | BLOCKED | NOT RUN | PASS | Minimal-friction quick create and non-cascading math |
| **Analytics**| Planned vs Actual Bar Chart | BLOCKED | BLOCKED | BLOCKED | NOT RUN | PASS | DEF-WEB-003 resolved; overflow-x-auto min-w-[420px] |
| **UI Design**| Galaxy M31s 360x800 Viewport | BLOCKED | BLOCKED | BLOCKED | NOT RUN | PASS | Verified in Playwright; 0 horizontal overflow |
| **UI Design**| Ink & Ember Monochrome Palette| BLOCKED | BLOCKED | BLOCKED | NOT RUN | PASS | High contrast, calm aesthetic, accessible touch targets |

---

## Toolchain & Environment Key (`2026-12-13 UTC`)
- **BLOCKED:** The AI Studio container lacks Android SDK, JDK, Gradle, and adb (`which java kotlinc gradle adb` empty). Native Kotlin compilation, JUnit execution (`WholeAppOverhaulAndRoutingTest` + 37 suites), and Compose compilation are statically verified (`149/149` files balanced) but **cannot execute in this container**.
- **NOT RUN:** Requires physical USB or wireless connection to an actual Samsung Galaxy M31s device.
- **PASS:** Verified through live tests, unit contract test runners, or browser automated evaluation (`verify:alarm-lock` `7/7`, Web build/lint).
- **FAIL / GATED:** Confirmed defect constrained by protected boundaries (`AndroidManifest.xml` missing `INTERNET` (`DEF-NAT-001`) or `verify:alarm-lock` (`DEF-UI-001`)).
- **Whole-App Native Diagnosis & Overhaul:** Recorded in `/docs/quality/WHOLE_APP_NATIVE_DIAGNOSIS_AND_OVERHAUL_PLAN_2026-12-13.md` with safe fixes (`DEF-NAT-005`..`DEF-NAT-011`) ready for Gradle verification on host/CI.
