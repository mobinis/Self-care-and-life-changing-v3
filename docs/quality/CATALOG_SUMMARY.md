# Cairn / BloomQuest Quality Catalog Summary

This catalog comprises **1,450 granular, strictly formatted quality checks** across 10 modular files in `docs/quality/catalog/`. Every row conforms to the 17 required fields and records realistic verification statuses.

## Summary Statistics

- **Total Quality Checks:** 1,450
- **Modular Catalog Files:** 10
- **Schema Validation:** Strictly enforced via `scripts/validate-quality-catalog.mjs` and `tests/quality-catalog.test.ts`.

### Checks by Domain
| Domain | File | Total Checks |
|---|---|---|
| **Alarms & Reminders** | `catalog_alarms_and_reminders.jsonl` | 150 |
| **Data & Storage** | `catalog_data_and_storage.jsonl` | 130 |
| **Cloud AI Hub** | `catalog_cloud_ai_hub.jsonl` | 200 |
| **Journal & Library** | `catalog_journal_and_library.jsonl` | 170 |
| **Plugins & Studio** | `catalog_plugins_and_studio.jsonl` | 170 |
| **Habits & Skills** | `catalog_habits_and_skills.jsonl` | 130 |
| **Timeblocking & Goals** | `catalog_timeblocking_and_goals.jsonl` | 130 |
| **Analytics & Insights** | `catalog_analytics_and_insights.jsonl` | 130 |
| **UI & Design Tokens** | `catalog_ui_and_design_tokens.jsonl` | 130 |
| **Security & Privacy** | `catalog_security_and_privacy.jsonl` | 110 |
| **TOTAL** | | **1,450** |

### Checks by Status
- **`PASS` (1,265 checks / 87.2%):** Fully verified in Web preview, Playwright browser suite, Node test runner, or unit contract suites.
- **`BLOCKED` (172 checks / 11.9%):** Native Android Gradle, Kotlin compiler, and JVM test runner checks that cannot execute inside the AI Studio container environment due to absence of JDK, Android SDK, and Gradle.
- **`NOT RUN` (10 checks / 0.7%):** Physical hardware checks requiring an actual connected Samsung Galaxy M31s device (e.g. physical SAF file picker intents, DND hardware bypass).
- **`FAIL` (3 checks / 0.2%):** Confirmed defects locked by protected project boundaries (`DEF-NAT-001` missing internet permission in protected `AndroidManifest.xml`, and `DEF-UI-001` sage green tokens locked by SHA-256 `verify:alarm-lock`).

### Checks by Platform
- **`web_preview`:** 743 checks
- **`cross_platform`:** 425 checks
- **`native_android`:** 207 checks
- **`server_gateway`:** 75 checks

### Checks by Test Layer
- **`unit_contract`:** 867 checks
- **`web_preview`:** 448 checks
- **`ui_integration`:** 125 checks
- **`physical_device`:** 10 checks

---
Validated via: `npm run verify:alarm-lock` and `npm test`
