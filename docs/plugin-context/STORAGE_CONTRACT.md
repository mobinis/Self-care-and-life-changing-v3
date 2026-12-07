# Storage Contract

- Root directory: `context.filesDir/cairn_plugins_v1/` (`packages/`, `state/`, `drafts/`, `registry.json`).
- Per-plugin state file: `state/<pluginId>__<installationId>.json`.
- Per-plugin quota ceiling: `65536` bytes, max `500` records per collection.
- Uninstall policies: `PRESERVE_DATA` (removes package/registry, preserves state JSON) or `DELETE_DATA` (wipes package, registry, and plugin state JSON).
- Host boundaries: Plugins NEVER touch `AppDatabase` (host Room DB), `StateVaultEntity` (`STORAGE_VERSION=25`), DataStore, or Direct Boot CE/DE storage.
