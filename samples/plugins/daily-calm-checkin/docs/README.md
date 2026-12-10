# Daily Calm Check-in (v1.0.0)

- **Plugin ID**: `org.cairn.daily-calm-checkin`
- **UI Slot**: `approved.plugin.detail`
- **Capabilities**: `plugin.metadata`, `plugin.storage`, `plugin.themeTokens`, `plugin.localComputation`
- **Offline & Private**: Stores `calm`, `mixed`, or `strained` state plus optional <=280 Unicode character note strictly inside `cairn_plugins_v1/state/`.
- **Protected Boundaries**: Never creates alarms, notifications, network requests, or host Room/Vault writes.
