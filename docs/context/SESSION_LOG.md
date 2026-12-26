# Cairn — Session Log (Append-Only)

> Chronological record of sessions. Never rewrite or delete entries; add new entries at the end. Each entry records what was done, the evidence, and the honest verification status.

---

## 2026-12-26 — Phase 0 audit, context-recovery design & initial rebuild fixes

- **Scope:** read-only Phase 0 audit of the prototype repo; context-recovery system design; early native rebuild fixes.
- **Key commits:** `9fb173f` (Phase 0 audit report), `8ffce93` (Quick Add FAB visibility route-correct + pin Robolectric SDK), `36bc1a9` (nav_bar_clipping analyzer semantics), `510c159` (remove unneeded Robolectric SDK 35 prefetch artifact — later superseded by `DEC-007`).
- **Evidence:** `docs/audit/PHASE_0_AUDIT_REPORT.md` (432 lines); local static QA (run-qa.sh, visual_qa_lab self-tests, state_aware_explorer self-tests, check_kotlin_syntax.py 392 files, check_static_quality.py) passed; native Gradle/emulator verification BLOCKED locally (no JDK 17 / Android SDK 36 / adb / KVM).
- **Root-cause lessons:** Espresso version pinning + one test class per instrumentation OS process (`EL-054`); primitive-array `.isNullOrEmpty()` misuse (`EL-056`); Material3 invalid Checkbox args; landscape inset clipping; Quick Add FAB visibility coupling to the wrong signal; duplicate-label analyzer false positives; raw timestamp entity IDs.

## 2026-12-26 — CI Run #87 triage (Robolectric SDK 35 outage + API 34 font 1.6 matrix)

- **Observed:** JVM unit tests: `1044 passed, 217 failed` (all failures: `LocalDependencyResolver.java:50` missing `android-all-instrumented-15-robolectric-12650502-i7.jar`); API 34 · font 1.6 matrix: `82 passed, 11 failed`; lintDebug 0 errors; HTML QA Lab gate fail-by-design (upstream lanes failed).
- **Root cause (proven):** Robolectric 4.14.1 `SandboxManager.getAndroidSandbox()` resolves `sdkCollection.getMaxSupportedSdk()` (API 35) as `compileSdk` even though all tests pin runtime SDK 34 (`SandboxManager.java:65`, `DefaultSdkProvider.java:78`). Fixed by restoring the sdk35 `android-all-instrumented` jar on the `robolectricSdk` configuration (supersedes the `510c159` removal). Fix currently in the working tree (uncommitted).
- **Unresolved (under investigation):** API 34 font 1.6 matrix failures — `insightsAllSixTabsAndDeepAnalyticsSubTabsCycleCleanly` (240 s timeout) with 9 cascading `IllegalStateException: Already interrogating!`, and `inAppCaptureFromQuickActionsAndIdempotentReImport` (timeout waiting for `Review Staged Import`).
- **Lesson:** never assume `@Config(sdk = [34])` makes Robolectric skip the max-supported SDK jar resolution.

## 2026-12-26 — Context-recovery system bootstrap (in progress)

- **Scope:** create the full `docs/context/` recovery package: `START_HERE.md`, `CURRENT_STATE.md`, `MASTER_REQUIREMENTS.md`, `DECISIONS.md`, `ARCHITECTURE.md`, `DATA_AND_MIGRATIONS.md`, `BUGS_AND_QA.md`, `ARTIFACT_INDEX.md`, `RECOVERY_GUIDE.md`, `RECOVERY_ACCEPTANCE.md`, `project-state.json`, `SESSION_LOG.md`, extra top-level `CAIRN_BLUEPRINT/` (Blueprint Bundle originals) and `CAIRN_SOURCE_PROMPT/` (foundational prompt archive).
- **Provenance note:** the foundational prompt was recovered from session history (reconstructed, not byte-identical); the union in `MASTER_REQUIREMENTS.md` is authoritative. Blueprint Bundle originals were extracted verbatim.
