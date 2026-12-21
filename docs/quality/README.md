# Cairn QA System — Documentation Index

Entry point for quality engineering across **Cairn Native Android (`io.github.mobinis.cairn`, `v3.6.0`, `versionCode = 37`)** and **Cairn Web Companion (`src/`)**.

## Quick Run
```bash
bash scripts/quality/run-qa.sh           # Tier 3 full check (reports PASS / FAIL / SKIP_ENVIRONMENT)
bash scripts/quality/run-qa.sh --tier 1  # Fast static + TS typecheck + web unit tests (~5s)
```

## Canonical Quality Documents
1. [`FEATURE_TEST_MATRIX.md`](FEATURE_TEST_MATRIX.md) — Exhaustive feature & interactive-control inventory across Native Android and Web (`COVERED` / `PARTIALLY_COVERED` / `NOT_COVERED` / `BROKEN` / `UNVERIFIABLE` / `NOT_APPLICABLE`).
2. [`TEST_ARCHITECTURE.md`](TEST_ARCHITECTURE.md) — 3-tier execution model, CI workflows, emulator/device matrix, protected invariants, failure triage, and pre-release checklist.
3. [`BUG_REGISTER.md`](BUG_REGISTER.md) — Authoritative bug register tracking open defects, fixed defects (`VERIFIED` vs `PARTIALLY VERIFIED`), root causes, and regression links.
4. [`TEST_GAPS.md`](TEST_GAPS.md) — Honest blocked checks in this container and uncovered edge surfaces.
5. [`QUALITY_DASHBOARD.md`](QUALITY_DASHBOARD.md) — Post-run factual verification summary, counts, and remaining risks.
6. [`../engineering/ENGINEERING_LESSONS.md`](../engineering/ENGINEERING_LESSONS.md) — Permanent recursive root-cause engineering knowledge base (`EL-001`+).

## Machine-Enforced QA Contracts (Preserved)
- [`CAIRN_QA_TEST_CATALOGUE.md`](CAIRN_QA_TEST_CATALOGUE.md) — 425-ID native QA catalogue specification (asserted by `CairnPerformanceReleaseAndCiQaSuiteTest.kt`).
- [`cairn_qa_test_catalogue.json`](cairn_qa_test_catalogue.json) — JSON catalogue consumed by `native/app/build.gradle.kts` (`:app:cairnQaReport`) and CI workflows.
