# Test Fixture Format (v1 Contract)

- Status: `PluginTestRunner` implemented for offline deterministic S2 & Tier-2 fixture execution (`tests/valid-submit.json`, `tests/invalid-submit.json`, `tests/offline-reopen.json`, `tests/expected-results.json`); JVM/Gradle execution remains `NOT_RUN` in container without JDK 17 + SDK 36.
- Required fixture files for target package conformance: `tests/valid-submit.json`, `tests/invalid-submit.json`, `tests/offline-reopen.json`, `tests/expected-results.json`.
- Simulation presets currently runnable in `PluginVisualEditorEngine.simulate(...)`: `EMPTY_OFFLINE`, `SAVED_RECORD`, `MISSING_PERMISSIONS`, `BOUNDARY_QUOTA`.
- Determinism rule: tests supply explicit epoch timestamps and correlation IDs; ambient wall-clock randomness is forbidden.
