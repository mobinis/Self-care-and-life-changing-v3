# Status Matrix: Full Cross-Platform Verification

*Authority:* **Native Android is the primary product and sole authority.** Web preview is an auxiliary parity surface only.

| Feature Domain | Feature Name | Native Unit / Contract | Native UI / Integration | Emulator | Physical Galaxy M31s | Web Preview Parity | Notes & Blockers |
|---|---|---|---|---|---|---|---|
| **Alarms** | DirectBoot Payload Encoding | PASS | CI-GATED | BLOCKED | NOT RUN | PASS | `DeviceProtectedAlarmStoreTest` `3/3` PASS; Robolectric in CI |
| **Alarms** | State Machine Transitions | PASS | CI-GATED | BLOCKED | NOT RUN | PASS | `AlarmDomainAndStateMachineTest` PASS in `JUnitCore` |
| **Alarms** | Ringing Policy & Audio Stream | PASS | CI-GATED | BLOCKED | NOT RUN | PASS | Pure Kotlin ring policy PASS; Android audio on device/CI |
| **Alarms** | Watchdog Recovery Heartbeat | PASS | CI-GATED | BLOCKED | NOT RUN | PASS | Pure Kotlin recovery PASS; WorkManager in CI |
| **Alarms** | Adaptive Reminder Center UI | CI-GATED | CI-GATED | BLOCKED | NOT RUN | FAIL | DEF-UI-001 locked sage green tokens; SHA-256 protected |
| **Data** | Room Database Schema v5 | CI-GATED | CI-GATED | BLOCKED | NOT RUN | PASS | `MIGRATION_4_5` added to `RoomMigrationContractTest`; Robolectric in CI |
| **Data** | StoragePersistence Layer 1 & 2 | N/A | N/A | N/A | N/A | PASS | Web dual-layer IndexedDB + LocalStorage verified |
| **Data** | Backup SAF Export/Import | PASS | CI-GATED | BLOCKED | NOT RUN | PASS | `BackupRestoreEngine` & `BackupAndPinSecurityTest` PASS |
| **Data** | PIN Security & Backoff Lockout| PASS | CI-GATED | BLOCKED | NOT RUN | PASS | `PinLockEngine` & unit tests PASS (`279/279` pool) |
| **Cloud AI** | 11-Provider Catalog & Fallback | PASS | CI-GATED | BLOCKED | NOT RUN | PASS | `CloudAiHubTest` & gateway fallback PASS |
| **Cloud AI** | SSRF Protection & Private IP | PASS | CI-GATED | BLOCKED | NOT RUN | PASS | `CloudAiHubSecurityTest` PASS on server, web, and Kotlin |
| **Cloud AI** | Native Internet Permission | PASS | CI-GATED | BLOCKED | NOT RUN | N/A | `INTERNET` + `usesCleartextTraffic=false` present in Manifest |
| **Cloud AI** | Proposal Execution Idempotency| PASS | CI-GATED | BLOCKED | NOT RUN | PASS | Prevent double-tap race verified in Kotlin & Web |
| **Cloud AI** | Proposal Undo Status Reversion | PASS | CI-GATED | BLOCKED | NOT RUN | PASS | Status reverted to "undone" verified |
| **Journal** | Resource URL Sanitization | PASS | CI-GATED | BLOCKED | NOT RUN | PASS | `JournalHubSecurityTest` PASS; blocks `javascript:`/`data:` |
| **Journal** | 12 Specialist Hubs Navigation | PASS | CI-GATED | BLOCKED | NOT RUN | PASS | `GrowthHub` & `SanctuaryRoute` contracts PASS (`279/279`) |
| **Journal** | Franklin Virtues 13-Week Cycle| PASS | CI-GATED | BLOCKED | NOT RUN | PASS | `FranklinVirtueEngine` unit tests PASS |
| **Journal** | Note Encryption & Local Storage| PASS | CI-GATED | BLOCKED | NOT RUN | PASS | Zero network transmission; stored locally |
| **Plugins** | Declarative Manifest Validator | PASS | CI-GATED | BLOCKED | NOT RUN | PASS | `DeclarativePluginSecurityTest` PASS |
| **Plugins** | Deterministic Rule Distiller | PASS | CI-GATED | BLOCKED | NOT RUN | PASS | 100% offline rule distillation; NON_AI_NOTICE banner |
| **Plugins** | Plugin Sandbox State Isolation | PASS | CI-GATED | BLOCKED | NOT RUN | PASS | `PluginHostRobolectricTest` queued in CI; core PASS |
| **Timeblock**| Canonical 6 Block States | PASS | CI-GATED | BLOCKED | NOT RUN | PASS | `TimeBlockLifecycleEngine` + `RelationshipEngine` PASS |
| **Timeblock**| Timeline Collision Detection | PASS | CI-GATED | BLOCKED | NOT RUN | PASS | `QuickCreateBlockInput` + linked entity fix PASS |
| **Analytics**| Planned vs Actual Bar Chart | PASS | CI-GATED | BLOCKED | NOT RUN | PASS | `CrossHubSynergyEngine` & chart overflow PASS |
| **UI Design**| Galaxy M31s 360x800 Viewport | CI-GATED | CI-GATED | BLOCKED | NOT RUN | PASS | Verified in Playwright; `0` horizontal overflow |
| **UI Design**| Ink & Ember Monochrome Palette| CI-GATED | CI-GATED | BLOCKED | NOT RUN | PASS | High contrast, calm aesthetic, accessible touch targets |

---

## Toolchain & Environment Key (`2026-12-15 UTC`)
- **PASS:** Verified directly: `kotlinc 2.0.21` main frontend (`0` errors), Core bytecode (`1,315` `.class` files), `34/39` Native JUnit suites (`279/279` tests PASS), Web `verify:alarm-lock` (`7/7`), Web `npm test` (`462/462`).
- **CI-GATED:** `5` Robolectric/BuildConfig/Compose UI suites, `:app:lintDebug`, and `:app:assembleDebug` execute off-host in GitHub Actions (`.github/workflows/native.yml`).
- **BLOCKED:** Local full Android emulator / physical APK install / Release Keystore signing unavailable inside container.
- **NOT RUN:** Requires physical USB or wireless connection to an actual Samsung Galaxy M31s device.
- **FAIL:** `DEF-UI-001` sage-green alarm tokens locked by `verify:alarm-lock` (`7/7`).
