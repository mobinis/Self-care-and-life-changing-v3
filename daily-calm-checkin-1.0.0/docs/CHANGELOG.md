# Changelog

## 1.0.0 (2026-12-06)

- Initial offline declarative reference package for `org.cairn.daily-calm-checkin`.
- Added `manifest.json` pinned to `formatVersion: 1`, `pluginApi: >=1.0.0 <2.0.0`, `minimumHostVersion: 3.5.0`, Tier 0 capabilities only, and `quotaBytes: 65536`.
- Added `graph/screens.json`, `graph/workflows.json`, `graph/selectors.json`, and `graph/commands.json` using specification-defined node types (`ui.card`, `form.enum`, `form.text`, `ui.button`, `ui.list`, `logic.condition`, `write.record`).
- Documented `command.deleteCheckin` and export/import primitives explicitly as `NEEDS_DECISION` because normative `delete.record` and confirmation dialog nodes are not finalized in the specifications.
- Added deterministic offline test fixtures (`tests/valid-submit.json`, `tests/invalid-submit.json`, `tests/offline-reopen.json`, `tests/expected-results.json`), monochrome theme-token `assets/icon.svg`, `migrations/README.md`, `docs/*.md`, `SIGNATURE_STATUS.txt`, and `checksums.sha256`.
