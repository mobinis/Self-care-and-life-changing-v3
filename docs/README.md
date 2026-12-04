# Cairn / BloomQuest Documentation Index

Status: **Canonical Documentation Entry Point** (Reconciled 2026-11-29)

Start with the **Canonical Current Source-of-Truth (`docs/CURRENT_*`)** documents and the root `AI_*` continuity files before reading older handoffs or logs.

---

## 1. Canonical Current Documents (Source of Truth)

| Document | Covers |
|---|---|
| [`docs/CURRENT_ARCHITECTURE.md`](CURRENT_ARCHITECTURE.md) | Dual-app (`src/` Web PWA + `native/` Kotlin/Compose), static `APP_VARIANTS` vs non-existent plugin platform |
| [`docs/CURRENT_TESTING.md`](CURRENT_TESTING.md) | Exact executed web test counts (`315/315`, `7/7` alarm lock, `23/23` reality audit, `npm ci`), and `BLOCKED` native/device checks |
| [`docs/CURRENT_ANDROID_RELEASE.md`](CURRENT_ANDROID_RELEASE.md) | `io.github.mobinis.cairn` v3.5.0 (`versionCode = 36`), signing/keystore decision (`OPEN-001`), missing local APKs, reconciled `mirrors.json` |
| [`docs/CURRENT_ALARM_SAFETY.md`](CURRENT_ALARM_SAFETY.md) | `PROTECTED` 7 web alarm-lock files + native AlarmManager/Direct Boot/FGS/HardAlarmActivity/Watchdog boundaries |
| [`docs/CURRENT_DATA_AND_MIGRATIONS.md`](CURRENT_DATA_AND_MIGRATIONS.md) | Web `STORAGE_VERSION = 23` IDB+Prefs, Native Room v4 (`1.json` absent), DataStore, `.scb` 600k PBKDF2, `state.ev` |
| [`docs/CURRENT_REPOSITORY_STRUCTURE.md`](CURRENT_REPOSITORY_STRUCTURE.md) | Maintained vs frozen/legacy roots (`app/`, `android/`), `package-lock.json` (`npm` canonical), archives, removed clutter |
| [`docs/CURRENT_KNOWN_LIMITATIONS.md`](CURRENT_KNOWN_LIMITATIONS.md) | Verified blockers (JDK/SDK/device, `.git`, Room `1.json`, `OPEN-001` keystore) and remaining `NEEDS DECISION` items |

---

## 2. Root Cross-Session Continuity Layer

- [`../AI_CORE_OPERATING_RULES.md`](../AI_CORE_OPERATING_RULES.md) — **mandatory permanent operating rules (read FIRST before every session)**
- [`../AI_PROJECT_CONTRACT.md`](../AI_PROJECT_CONTRACT.md) — permanent rules & prohibitions
- [`../AI_CURRENT_STATE.md`](../AI_CURRENT_STATE.md) — verified repository snapshot
- [`../AI_PROTECTED_BOUNDARIES.md`](../AI_PROTECTED_BOUNDARIES.md) — alarm, data, migration, identity & signing boundaries
- [`../AI_FILE_OWNERSHIP_MAP.md`](../AI_FILE_OWNERSHIP_MAP.md) — canonical, protected, legacy, archive, and removed classification
- [`../AI_TEST_EVIDENCE.md`](../AI_TEST_EVIDENCE.md) — commands, outputs, failing check, and blocked suites
- [`../AI_CHANGE_LEDGER.md`](../AI_CHANGE_LEDGER.md) — append-only action, hash, and rollback log
- [`../AI_DECISION_LOG.md`](../AI_DECISION_LOG.md) — confirmed vs `NEEDS DECISION` items
- [`../AI_BLOCKERS_AND_UNKNOWNs.md`](../AI_BLOCKERS_AND_UNKNOWNs.md) — unresolved blockers and unknowns
- [`../AI_CLEANUP_START_STATE.md`](../AI_CLEANUP_START_STATE.md), [`../AI_CLEANUP_INVENTORY.md`](../AI_CLEANUP_INVENTORY.md), [`../AI_CLEANUP_FINAL_REPORT.md`](../AI_CLEANUP_FINAL_REPORT.md)
- [`../AI_SESSION_LOGS/`](../AI_SESSION_LOGS/) — per-session append-only reports

---

## 3. Active Product, Design, Research & Device QA Specifications

| Document | Scope & Notes |
|---|---|
| [`BRAND_CAIRN.md`](BRAND_CAIRN.md) & [`brand/cairn-mark.svg`](brand/cairn-mark.svg) | Official Cairn naming, mark geometry, locked internal identifiers |
| [`DESIGN_TOKENS.md`](DESIGN_TOKENS.md) | Ink & Ember semantic tokens (see top reconciliation note regarding `native/` parity) |
| [`research/RESEARCH_REGISTER.md`](research/RESEARCH_REGISTER.md) | Peer-reviewed scientific & clinical foundations |
| [`SELFTEST_SPEC.md`](SELFTEST_SPEC.md) | In-app self-test `A1–A13`, `AD1–AD20`, `FEAT_*`, 8-route Screen Tour |
| [`PHONE_TEST_CHECKLIST.md`](PHONE_TEST_CHECKLIST.md) | Master phone QA (`C1–C18`, `GD1–GD20`) |
| [`PHONE_TEST_LIST.md`](PHONE_TEST_LIST.md) | Quick 14-scenario alarm phone checklist (`#1–#14`; overlaps `PHONE_TEST_CHECKLIST.md`) |
| [`ANDROID_COMPLETENESS_CHECKLIST.md`](ANDROID_COMPLETENESS_CHECKLIST.md) | 160-item native Android readiness rubric |
| [`TIME_BLOCKING_INSPECTION.md`](TIME_BLOCKING_INSPECTION.md) | Time Blocking Redesign inspection (`Q1–Q10`) & `NO_MIGRATION_REQUIRED` scope verification for Slice 1 |
| [`TIME_BLOCKING_SLICE2_MIGRATION_PROPOSAL.md`](TIME_BLOCKING_SLICE2_MIGRATION_PROPOSAL.md) | **Slice 2 Data & Migration Gate (`OPEN-009` `NEEDS_DECISION`):** Past-time logging schema & backup compatibility proposal |
| [`BATCH8_MIGRATION_AND_DESIGN_PROPOSAL.md`](BATCH8_MIGRATION_AND_DESIGN_PROPOSAL.md) | Batch 8 Decision Gates `Q1–Q10` & `OPEN-008` (`NEEDS_DECISION`) Compatibility & Migration Proposal |
| [`SESSION_HANDOFF_TEMPLATE.md`](SESSION_HANDOFF_TEMPLATE.md) | Canonical handoff template |

---

## 4. Reconciled Build #36 Working Ledgers (Contain Documented Conflicts)

These documents preserve useful Build #36 context but carry top reconciliation banners where they conflict with local workspace reality (missing local APKs, missing JDK/SDK, `22/23` reality audit failure, ephemeral `/tmp` keystore, unverified Gofile mirror):

- [`FUTURE_AI_PLAYBOOK.md`](FUTURE_AI_PLAYBOOK.md)
- [`SESSION_HANDOFF.md`](SESSION_HANDOFF.md)
- [`COHESION_PROGRESS.md`](COHESION_PROGRESS.md)
- [`FEATURE_AND_IDEA_LEDGER.md`](FEATURE_AND_IDEA_LEDGER.md)
- [`ANDROID_COMPLETENESS.md`](ANDROID_COMPLETENESS.md)
- [`CHUNK_4_REFERENCE.md`](CHUNK_4_REFERENCE.md)
- [`HARDENING.md`](HARDENING.md) (`HISTORICAL` pre-v3.5.0 scoreboard — superseded by `CURRENT_ALARM_SAFETY.md` & `CURRENT_ANDROID_RELEASE.md`)

---

## 5. Historical Archives, Session Logs & Release Evidence

- **Historical Archive:** [`archive/INDEX.md`](archive/INDEX.md) (root historical docs, legacy `docs/`, `v5_specs/`, `extracted_prompt/`, QA `.png`s, and orphan historical `.apk.sha256` sidecars with SHA-256 verification).
- **Per-Session Chronological Logs:** [`sessions/`](sessions/) (19 historical logs from Nov 14 – Nov 27).
- **Generated Release Staging (`public/downloads/`):** Contains reconciled `mirrors.json` (zero missing APK or unverified Gofile claims), historical `README.txt` (`REPORTED` Build #36 log), active v3.5.0 ZIP archives, and Build #36 `.apk.sha256` sidecars (note: **0 `.apk` binaries exist on disk** — see [`CURRENT_ANDROID_RELEASE.md`](CURRENT_ANDROID_RELEASE.md)).

---

## 6. Protected Areas & Top Blockers Summary

- **Protected (Zero edits without explicit approval):** `native/app/src/main/java/com/selfcarehero/nativeapp/{alarms,data,domain}/`, `native/app/src/main/AndroidManifest.xml`, `src/types/index.ts`, `src/services/storagePersistence.ts`, `scripts/verify-alarm-lock.mjs`, and the 7 alarm-locked files under `src/`.
- **Top Blockers:** No JDK/Android SDK locally; no `.git` in `/app/applet`; zero local `.apk` files; `OPEN-001` release keystore decision pending (ephemeral `/tmp/cairn-release.keystore` absent); no physical device/`androidTest`; Room `schemas/1.json` absent.
