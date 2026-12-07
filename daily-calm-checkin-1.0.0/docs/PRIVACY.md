# Privacy Statement

1. **100% Offline Operation:** Daily Calm Check-in sends zero network requests (`network.allowed = false`). All inputs remain on the user device inside plugin-owned storage.
2. **Zero Host Data Access:** `hostDataRead` is empty and `hostDataWrite` is empty. Private host journals, habits, tasks, PIN state, exact alarms, media paths, contacts, microphone, camera, and location are inaccessible.
3. **Plugin-Owned Data Separation:** Every saved record carries `pluginId: "org.cairn.daily-calm-checkin"` and resides strictly within the `org.cairn.daily-calm-checkin` namespace capped at `65536` bytes.
4. **No Profiling or Clinical Claims:** The plugin stores only the user-selected string (`calm`, `mixed`, or `strained`) and optional short note. It never infers health, illness, mood trends, circadian metrics, productivity, or personal worth.
5. **Safe Error Handling:** Diagnostics and error states expose only plugin ID, version, schema validation code, and `correlationId`, never personal check-in note contents.
6. **Backup Status (`NEEDS_DECISION`):** Whether plugin-owned entries are excluded from host backups by default or opt-in remains `BLOCKED` at the host specification level; this package assumes strict isolation until host policy is finalized.
