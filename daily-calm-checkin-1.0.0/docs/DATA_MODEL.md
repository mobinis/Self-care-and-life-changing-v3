# Data Model

## Storage Isolation Contract

- **Storage Namespace:** `org.cairn.daily-calm-checkin`
- **Schema Version:** `1`
- **Quota:** `65536` bytes (`64 KiB`)
- **Retention Policy:** User-controlled within isolated plugin storage
- **Host Data Read:** `none`
- **Host Data Written:** `none`

No host database tables, key-value stores, canonical event streams, journals, alarms, or security vaults are read or modified.

## Collection: `plugin.records.checkins`

| Field | Type | Required | Constraints | Description |
|---|---|---|---|---|
| `id` | string | yes | Unique within namespace | Deterministic fixture ID or host-generated UUID |
| `pluginId` | string | yes | Must equal `org.cairn.daily-calm-checkin` | Explicit ownership tag |
| `schemaVersion` | integer | yes | `1` | Record structure version |
| `state` | string enum | yes | `"calm"` \| `"mixed"` \| `"strained"` | User-selected check-in label |
| `note` | string | no | Trimmed length `0..280` chars | Optional user note |
| `createdAtUtc` | string | yes | ISO-8601 UTC timestamp | Creation timestamp from clock fixture or host clock |
| `updatedAtUtc` | string | yes | ISO-8601 UTC timestamp | Last modification timestamp |
| `correlationId` | string | yes | Non-empty string | Idempotency key preventing duplicate retries |
| `migrationVersion` | integer | yes | `1` | Schema migration baseline tracker |

## Bounds & Failure States

- Missing or disallowed `state`: rejected with `validationError` and zero writes.
- Note longer than 280 characters: rejected with `validationError` and zero writes.
- Duplicate `correlationId`: treated as idempotent retry (`duplicateIgnored`), creating zero duplicate records.
- Quota exceeded (`> 65536` bytes): rejected cleanly before persistence without partial writes.
