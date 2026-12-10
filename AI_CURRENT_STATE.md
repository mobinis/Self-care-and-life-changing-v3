# AI Current State — Cairn / BloomQuest (v3.5.0)

Last Verified: 2026-12-10 05:05 PST (**PHASE 6 & PHASE 7 COMPLETE ON WEB / COMPLETE_ON_DISK ON NATIVE — `364/367` UNIT TESTS ACROSS `50` SUITES, BROWSER E2E PASS (`0` ERRORS), ALARM LOCK `7/7`; NATIVE BUILD `BLOCKED` PENDING USER-APPROVED JDK 17 / ANDROID SDK PROVISIONING**)

---

## 1. Repository, Git & Toolchain State

| Field | Current Fact | Status |
|---|---|---|
| **Workspace Path** | `/app/applet` | `CONFIRMED` |
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` (`main` @ `973c142`) | `CONFIRMED` |
| **Local Workspace `.git` & `local.properties`** | Absent (`NO_GIT`). | `CONFIRMED` |
| **Web Runtime, Build & Tests** | `npm run verify:alarm-lock` **PASS (`7/7`)**; `npx tsc --noEmit` **PASS (`0` errors)**; `npm test` **PASS (`364/367` across `50` suites)**; `compile_applet` & `lint_applet` **PASS**. | `COMPLETE` |
| **Phase 6 & 7 Implementation** | Safe Host Contributions (redacted projections, 8 opt-in slots, federated search, rate-limited confirmed command broker) and Declarative Appearance & Media Extensions (WCAG AA contrast audit & auto-rollback, allowlisted font stacks + `0.9x..2.0x` scale, motion presets with reduced-motion override, non-alarm audio chimes, guarded ringtone API, watch dial catalog) fully implemented on Web (`src/`) and Native (`native/`). | `COMPLETE` (Web) / `COMPLETE_ON_DISK` (Native) |
| **Container Android Toolchain** | `java`, `javac`, `gradle`, `adb`, `apksigner` absent. **Do NOT install JDK/SDK until user instructs.** | `BLOCKED` |

---

## 2. Application & Build Identity

| Surface | Application ID / Package | Namespace | Version | SDK / Stack |
|---|---|---|---|---|
| **Official Native Android (`native/`)** | `io.github.mobinis.cairn` (`PROTECTED`) | `com.selfcarehero.nativeapp` (`PROTECTED`) | `versionCode = 36`, `versionName = "3.5.0"` | `minSdk 26`, `compileSdk 36`, `targetSdk 36`; Kotlin 2.0.21 + Compose BOM `2024.12.01` + Room v4 + Vault `STORAGE_VERSION = 25` + isolated `filesDir/cairn_plugins_v1` |
| **Web PWA & Preview (`src/`)** | `self-care-hero` | N/A | `3.5.0` | React 19, TypeScript 5.7.3, Vite 6, Tailwind CSS v4 |

---

## 3. Master Phased Plan (`docs/PHASE_0_REPORT.md` – `docs/PHASE_7_REPORT.md`)
- **Phase 0–5 (`COMPLETE`):** Audit, shared contract, isolated store & engine, visual builder, drag-and-drop & version history, multi-screen navigation & Tier-2 inline tools.
- **Phase 6 (`COMPLETE` on Web; `COMPLETE_ON_DISK` on Native):** Safe Host Contributions (redacted projections, error-isolated slots, federated search, confirmed 3/60s rate-limited command broker). See `docs/PHASE_6_REPORT.md`.
- **Phase 7 (`COMPLETE` on Web; `COMPLETE_ON_DISK` on Native):** Declarative Appearance & Media Extensions (WCAG AA theme pack auditor + auto-rollback, allowlisted local font packs + `0.9x..2.0x` scaling, <=350ms motion presets + reduced motion, offline non-alarm audio chimes, guarded ringtone API, watch dial catalog). See `docs/PHASE_7_REPORT.md`.
- **Phase 8–9 (`NEXT`):** Full Native integration verification upon user toolchain authorization.

---

## 4. Protected Boundaries & Contract Invariants
- **Never Modify:** `native/.../alarms/*`, `DirectBootAlarmCodec.kt`, `native/.../data/*`, `native/app/schemas/*`, `AndroidManifest.xml`, `native/app/build.gradle.kts`, `src/types/index.ts`, or the 7 Web `verify:alarm-lock` files.
- **UI Contract Rules:** Zero `Color.White`, `Color.Black`, `Color(0x`, or `FontWeight.Black` outside `ui/theme/`. Minimum `48.dp` touch targets (`44px` on Web).
