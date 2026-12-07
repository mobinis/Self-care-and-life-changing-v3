# Daily Calm Check-in

- **Plugin ID:** `org.cairn.daily-calm-checkin`
- **Version:** `1.0.0`
- **Package Format Version:** `1`
- **Host Slot:** `approved.plugin.detail`
- **Logical Host Route:** `plugin://org.cairn.daily-calm-checkin/detail`
- **Status:** `DEVELOPMENT / UNSIGNED / HUMAN REVIEW REQUIRED`
- **Host Runtime Status:** `HOST RUNTIME STATUS: NOT VERIFIED`

## Purpose

Daily Calm Check-in provides a compact offline check-in card for recording one of three user-chosen states (`calm`, `mixed`, or `strained`) along with an optional short personal note (up to 280 characters). Records are stored exclusively inside plugin-owned storage scoped to `org.cairn.daily-calm-checkin`.

## Non-Clinical & Non-Diagnostic Boundary

This package displays only the label selected directly by the user. It does not infer or calculate mood scores, psychological diagnoses, medical status, illness, circadian phase, energy levels, productivity ratings, or personal worth.

## Included Behavior

1. Renders an overview card using host semantic theme tokens only.
2. Presents a required choice among `calm`, `mixed`, and `strained` with accessible labels and 48dp minimum touch target intent.
3. Accepts an optional personal note bounded to 280 characters.
4. Validates input bounds and deduplicates retries via `correlationId` before writing to isolated storage.
5. Displays recent plugin-owned entries from the plugin-local `plugin.records.checkins` selector.
6. Declares `command.deleteCheckin` with explicit confirmation and strict namespace ownership checks, marked `NEEDS_DECISION` (`UNSUPPORTED` primitive alert) because normative deletion and confirmation dialog node primitives remain undefined in the authoring specifications.

## Prohibited Capabilities & Boundaries

This plugin declares and uses zero host data reads, zero host writes, zero network calls, zero alarms, zero notifications, zero background tasks, zero executable code, and zero browser or scripting engines.
