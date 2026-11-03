# ADR-001: Single Unified State Tree vs Multi-Store Isolation

## Status
Accepted

## Context
In previous iterations of the codebase, various sub-modules maintained isolated persistence stores. Notably, the time blocking module wrote directly to `sch_timeblocking_v1` in browser LocalStorage, while the rest of the application (habits, daily three, quests, calisthenics, virtues, reflections) persisted to `selfcare_hero_${variantId}_hardware_state` and IndexedDB under the unified `AppState` schema (currently schema version 19).

This isolation presents severe risks:
1. Tasks created in time blocking are not visible in Today's task list or habit queues, violating the core principle of "One Connected System."
2. Restoring a backup snapshot from the 10-slot manager or importing a JSON backup only restores `AppState`, leaving time blocking tasks stranded or out of sync.
3. Multiple persistence timers running concurrently cause unnecessary battery drain and race conditions during app closure.

## Decision
1. Maintain a single unified `AppState` tree managed by `AppContext.tsx`.
2. Schedule a formal migration in tasks `BQ-005` and `BQ-006` to incorporate time-blocks, task links, and domain references into the canonical `AppState` schema (schema v20).
3. The isolated `sch_timeblocking_v1` LocalStorage key will be read during migration, migrated into the unified state, and deprecated with non-destructive fallback.

## Consequences
- **Positive**: Single source of truth; 1-tap backup/restore restores the entire life operating system atomically; zero contradictory task states across views.
- **Negative**: Requires a carefully tested migration step (BQ-006) to ensure users with existing data in `sch_timeblocking_v1` suffer zero data loss.
