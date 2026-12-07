# Capabilities & Node Usage

## Declared vs. Used Capabilities

| Capability ID | Declared | Actually Used | Tier | Decision for v1 | Purpose |
|---|---|---|---|---|---|
| `plugin.metadata` | yes | yes | Tier 0 | allow | Identify plugin ID, version, screen, and slot |
| `plugin.storage` | yes | yes | Tier 0 | allow | Read and write check-in records strictly inside `org.cairn.daily-calm-checkin` |
| `plugin.themeTokens` | yes | yes | Tier 0 | allow | Request host semantic visual tokens (`surfacePrimary`, `textPrimary`, `accentFocus`, etc.) |
| `plugin.localComputation` | yes | yes | Tier 0 | allow | Validate required enum choice, 280-char limit, idempotent `correlationId`, and storage quota |
| Host read selectors | no | no | Tier 1 | deny | No host data read (`hostDataRead: []`) |
| Host writes | no | no | Tier 2 | deny | No host data modified (`hostDataWrite: []`) |
| Notifications | no | no | Tier 3 | deny | `notifications.allowed = false` |
| Alarms / scheduling | no | no | Tier 4 | deny | `alarms.allowed = false` |
| Network access | no | no | Forbidden | deny | `network.allowed = false` |
| Background jobs | no | no | Forbidden | deny | `backgroundWork.allowed = false` |
| Arbitrary files / media / location | no | no | Forbidden | deny | Package stays confined to declared schema |

## Node Types Used

All active executable nodes come strictly from the supplied authoring and companion specifications:

- `ui.card` (overview notice card and bounded status/error cards)
- `form.enum` (`stateField`: `calm`, `mixed`, `strained`, required)
- `form.text` (`noteField`: optional short text, `maxLength: 280`)
- `ui.button` (`submitButton` and guarded `deleteEntryButton`)
- `ui.list` (`recentList` reading plugin-local `plugin.records.checkins`)
- `logic.condition` (input validation, `correlationId` duplicate check, quota guard, namespace ownership check)
- `write.record` (plugin-owned write under `org.cairn.daily-calm-checkin`)

## Missing / Pending Primitives (`NEEDS_DECISION`)

- `delete.record` and `ui.confirmDialog`: The specifications require confirmation-gated deletion of plugin-owned records, but no normative record-deletion or modal-confirmation node primitive is finalized yet. `command.deleteCheckin` and `workflow.deleteCheckin` therefore fail closed cleanly instead of inventing unapproved node IDs.
- `export.pluginData` and `import.pluginData`: Mentioned conceptually in Master Specification Section 4, while host backup and export policy remains marked `BLOCKED` in Companion Specification Section F.
