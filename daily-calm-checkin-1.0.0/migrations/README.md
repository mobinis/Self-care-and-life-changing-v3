# Migrations

## Current Schema Version

- **Plugin ID:** `org.cairn.daily-calm-checkin`
- **Storage Namespace:** `org.cairn.daily-calm-checkin`
- **Schema Version:** `1`
- **Migration Version:** `1`

## Initial Baseline (v1.0.0)

Version `1.0.0` introduces schema version `1` cleanly with zero prior state to convert.

Each plugin-owned record contains:
- `id`: unique record identifier
- `pluginId`: `"org.cairn.daily-calm-checkin"`
- `schemaVersion`: `1`
- `state`: `"calm"` | `"mixed"` | `"strained"`
- `note`: optional string (`0..280` characters)
- `createdAtUtc`: ISO-8601 UTC timestamp string
- `updatedAtUtc`: ISO-8601 UTC timestamp string
- `correlationId`: idempotency key string
- `migrationVersion`: `1`

## Forward & Downgrade Policy

1. **No Host Tables Touched:** Migrations in this directory apply only to isolated storage scoped under `org.cairn.daily-calm-checkin`. Host persistence tables are never altered.
2. **Future Upgrades:** Any future bump to `storage.schemaVersion` must supply an explicit forward transformation fixture and deterministic rollback snapshot test.
3. **Downgrades:** If a future package version lacks an explicitly declared reversible downgrade step, the host must refuse downgrade cleanly rather than guessing or dropping user data.
4. **Backup Exclusion Note:** Host backup inclusion for plugin storage remains `NEEDS_DECISION` per companion specification section F.
