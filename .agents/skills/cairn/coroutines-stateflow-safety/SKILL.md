---
name: coroutines-stateflow-safety
description: Prevents StateFlow, Mutex, ViewModel companion-store hydration races, side-effects-in-transform bugs, and Keystore fallback leaks in Cairn Android code.
---

# Coroutines & StateFlow Safety in Cairn

## Core Rules

1. **Never perform I/O or UI side effects inside `updateState { ... }` or `updateStateLocked { ... }` lambdas.**
   - Transform lambdas must be pure functions `(AppState) -> AppState?`.
   - Record undo snapshots, emit ripple toasts, delete old media files, or update secondary companion stores **only after** `repository.persistFullState(next)` returns cleanly.
2. **Guard async startup hydration against overwriting live user mutations.**
   - Any background `hydrate*` pass reading encrypted Room `companion_stores` or DataStore preferences must lock its companion mutex and skip restoring any flow whose `AtomicLong` write-sequence counter is already `> 0L`.
3. **Never emit success states optimistically before `suspend` DB writes finish.**
   - For proposals (`approveCloudToolProposal`, `approvePluginV2CairnAction`, `undoEcosystemRipple`, `CairnAgentHarness`), wait for `updateStateLocked` to commit before flipping proposal status to `"approved_applied"` or removing an item from pending/undo queues.
4. **Fail-closed on hardware cryptography errors.**
   - `AndroidKeystoreJournalCipher.encrypt` may fall back to plaintext **only** when `KeyStore.getInstance("AndroidKeyStore")` is unavailable (pure JVM unit tests). When `AndroidKeyStore` exists on Android and encryption fails, throw `SecurityException` rather than silently persisting unencrypted private journal or secret material.
5. **Cancel superseded resources cleanly.**
   - Bounded procedural audio (`AudioTrack`), HTTP connections, and background jobs must carry a monotonic generation token or `AtomicBoolean` cancellation flag and release prior instances before starting a replacement.

## Review Checklist

- [ ] No toast/snack/file-delete/secondary-store write inside `updateState { ... }` transform lambdas.
- [ ] Companion-store startup hydration checks `*WriteSeq.get() == 0L` inside `companionStoreMutex`.
- [ ] `stateLoadError` in `SanctuaryViewModel` is visibly surfaced with Retry and Recovery actions.
- [ ] Long-running I/O routes through bounded `pluginIoDispatcher` or `Dispatchers.IO` with explicit cancellation checks.
