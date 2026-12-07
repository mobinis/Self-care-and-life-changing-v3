# Storage Contract

- Root directory: `context.filesDir/cairn_plugins_v1/` (`packages/`, `state/`, `snapshots/`, `retained/`, `drafts/`, `registry.json`).
- Per-plugin state file: `state/<pluginId>__<installationId>.json`.
- Per-plugin quota ceiling: `65536` bytes, max `500` records per collection.
- Uninstall & orphan policy: `PRESERVE_DATA` keeps state JSON in orphaned state with `Export JSON`, validated `Re-link Plugin` (exact ID, compatible schemaVersion, forward migration, zero broadened capabilities, explicit confirmation), and confirmed `Delete Plugin Data`. `DELETE_DATA` wipes state and rollback snapshots cleanly.
- Export/import security: Strict JSON schema parsing (`ignoreUnknownKeys = false`), duplicate-key rejection, sanitized control/formula handling, quota validation, and staged user-confirmed transactional restore.
- Host boundaries: Plugins NEVER touch `AppDatabase` (host Room DB), `StateVaultEntity` (`STORAGE_VERSION=25`), DataStore, or Direct Boot CE/DE storage.
