# AI Project Contract — BloomQuest / Cairn (v3.5.0)

Status: **Canonical Standing Contract** (`CONFIRMED` from `Cross-Session AI Handoff Protocol` & `Whole Repository Cleanup Master Instruction`)

---

## 1. Permanent Architecture & Safety Rules

1. **Preserve the Current App as the Base:** Do not rewrite BloomQuest / Cairn (`src/` Web PWA + `native/` Kotlin/Compose) from scratch.
2. **Evidence Over Claims:** Do not claim any feature, test, build, or APK exists without direct source or command evidence. Never replace `BLOCKED`, `UNKNOWN`, `REPORTED`, or `NEEDS DECISION` with `CONFIRMED` or `PASS`.
3. **Static Variants Are Not Plugins:** `APP_VARIANTS` (`core`, `sprint`, `mind`, `growth` in `src/config.ts`) are compile-time feature-flag profiles, not a runtime plugin loader.
4. **No Arbitrary Code Execution:** Never load or execute arbitrary imported Kotlin, Java, JavaScript, APK, DEX, JAR, native `.so`, or unrestricted WebView code inside the APK or web app. Future `.bloomplugin` packages must remain declarative data packages until a reviewed sandboxed interpreter exists.
5. **Protect Alarms & Direct Boot:** Never casually alter `AlarmManager`, Direct Boot (`DeviceProtectedAlarmStore`, `BootReceiver`), `AlarmReceiver`, `AlarmRingingService`, `HardAlarmActivity`, notification channels, exact-alarm policy, `AlarmWatchdogWorker`, alarm state machines, `nativeReminderBridge.ts`, or the 7 files protected by `scripts/verify-alarm-lock.mjs`.
6. **Protect Persistence, Migrations, Security & `state.ev`:** Never directly expose Room (`AppDatabase`), `SettingsDataStore`, `StateVaultEntity`, `state.ev`, journal data, PIN hashes/lockout, or `.scb` backup codecs. Never rename internal locked identifiers (`com.selfcarehero.nativeapp`, `selfcare_hero_sanctuary.db`, `selfcare_hero_settings`, `selfcare_hero_journal_aes_v1`).
7. **Package Identity & Signing Continuity:** `applicationId = "io.github.mobinis.cairn"`, `namespace = "com.selfcarehero.nativeapp"`, `versionName = "3.5.0"`, `versionCode = 36`. Never change app identity or generate an unapproved release signing key.
8. **Pure Native Android Only (`native/`):** Never package `dist/`, `app/`, `android/`, Capacitor, or `WebView` into a native APK.
9. **Approval & Distribution Gates:** Do not delete/move/archive files without an approved inventory, and do not commit, push, press Sync, publish, or upload APKs without explicit authorization.
10. **Mandatory Continuity:** Every AI session must read [`AI_CORE_OPERATING_RULES.md`](AI_CORE_OPERATING_RULES.md) **first**, followed by all `AI_*` files + the latest entry in `AI_SESSION_LOGS/`, reconcile against live repository state, and write a complete session report and journal update before finishing.

---

## 2. Required Status Vocabulary

- `CONFIRMED` — directly proven by current source or command output.
- `REPORTED` — claimed by an older document or previous AI, not independently verified here.
- `DOCUMENTED-CONFLICT` — documentation disagrees with current source or workspace reality.
- `BLOCKED` — verification could not run due to missing environment, SDK, device, or prerequisite.
- `UNKNOWN` — insufficient evidence.
- `PROPOSED` — recommendation or planned design, not current functionality.
- `NEEDS DECISION` — requires explicit product or release-owner decision.
- `PROTECTED` — must not be modified without explicit source-change approval.

---

## 3. Authorized Roadmap Order (Post-Cleanup Gate)

`CLEANUP COMPLETE (f97a299)` -> **Clean baseline & `AI_CORE_OPERATING_RULES.md` enforced** -> **Batch 1: Time Blocking (`src/` Web PWA `COMPLETE`, `native/` Android parity `NOT_STARTED` / `DEFERRED`)** -> **Batch 2: Today & Navigation (`NOT_STARTED`)** -> Feynman Recall -> Mind Map -> Life Systems -> UI cohesion/accessibility/parity (`src/` + `native/`) -> Regression & device verification -> Plugin Phase 0 -> Plugin runtime phases.
