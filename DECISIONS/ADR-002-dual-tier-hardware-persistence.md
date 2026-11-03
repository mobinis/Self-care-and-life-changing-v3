# ADR-002: Dual-Tier Hardware Persistence Architecture

## Status
Accepted

## Context
Standard browser `localStorage` is subject to a 5MB storage limit and can be evicted on mobile browsers (especially WebKit and WebView on low-memory Android devices). Conversely, IndexedDB provides virtually unlimited asynchronous storage but is asynchronous, meaning it is not immediately ready on synchronous cold-boot before React mounts.

## Decision
Implement a dual-tier persistence strategy in `storagePersistence.ts`:
1. **Tier 1 (IndexedDB - `SelfCareHeroHardwareDB`)**:
   - The primary high-capacity store for complete application state, snapshots, and audio/model cache flags.
   - Saves asynchronously in background with a 1000ms debounce.
2. **Tier 2 (LocalStorage / Capacitor Preferences)**:
   - Synchronous fallback store keyed to `selfcare_hero_${variantId}_hardware_state`.
   - Populated on cold boot immediately, ensuring immediate zero-latency UI rendering before IndexedDB connection resolves.

## Consequences
- **Positive**: App loads instantly without flash-of-empty-content; large historical snapshots and logs never exceed quota; robust against OS memory eviction.
- **Negative**: Requires synchronization logic to reconcile timestamps if both tiers diverge (resolved by favoring the higher schema version and latest timestamp).
