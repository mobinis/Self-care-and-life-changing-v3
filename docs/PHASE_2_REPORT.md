# Phase 2 Report — Native Plugin Runtime Hardening & Contract Test Repair

**Date:** 2026-12-10 00:40 PST  
**Phase / Status:** Phase 2 (`COMPLETE_ON_DISK` for Native Kotlin hardening & contract tests; Web/static parity `COMPLETE`; Native Gradle compilation & JVM execution `BLOCKED` / `NOT_RUN` due to absent JDK 17 / Android SDK)  
**App Identity:** Cairn (`io.github.mobinis.cairn`, namespace `com.selfcarehero.nativeapp`, `versionName = "3.5.0"`, `versionCode = 36`, Room `v4`, Vault `STORAGE_VERSION = 25`, Plugin Storage `cairn_plugins_v1`)

---

## 1. Phase 2 Summary & Honest Status Tags

| Deliverable | Status | Notes |
|---|---|---|
| Thread-safe `IsolatedPluginStore` & atomic `.tmp` + `renameTo` writes | `COMPLETE_ON_DISK` / JVM `NOT_RUN` | Added `storeLock` synchronization and crash-safe atomic file replacement in `PluginSchemaAndProfile.kt`. |
| Serialized `pluginIoDispatcher` & process-death `selectedPluginId` persistence | `COMPLETE_ON_DISK` / JVM `NOT_RUN` | Bound all plugin & Visual Builder coroutines (`fun refreshPlugins()` through end of file) to `Dispatchers.IO.limitedParallelism(1)` and synced `savedStateHandle["selectedPluginId"]` in `SanctuaryViewModel.kt`. |
| Non-archived `[[WikiLink]]` target deduplication | `COMPLETE_ON_DISK` / JVM `NOT_RUN` | Scoped `WIKILINK_INDEX` duplicate check to active (`!it.isArchived`) normalized target keys in `PluginSchemaAndProfile.kt`. |
| Contract Test #35 repair & Tests #77–#79 additions | `COMPLETE_ON_DISK` / JVM `NOT_RUN` | Fixed drifted Test #35 (`samples/plugins/daily-calm-checkin` + synthetic legacy `host.*` / underscore ID fixture rejection) and appended hardening Tests #77–#79 in `PluginPlatformContractTest.kt`. |
| Static Kotlin verification (balanced braces, Ink & Ember tokens, icon refs) | `COMPLETE` | Verified by `tests/pluginPhase2Phase3.test.ts` Subtest 5 (`PASS`). |
| Native `:app:testDebugUnitTest` / `:app:compileDebugKotlin` / APK | `BLOCKED` / `NOT_RUN` | Container lacks JDK 17 / Android SDK 36; installation deferred per user directive (`"don't install sdk and jdk now do it when i say"`). |

---

## 2. Exact Files Changed in Phase 2

1. `native/app/src/main/java/com/selfcarehero/nativeapp/plugins/PluginSchemaAndProfile.kt`
   - Added `storeLock` synchronization around `IsolatedPluginStore` disk operations and atomic `.tmp` + `renameTo` writes so mid-write interruption cannot corrupt plugin registries or instance state.
   - Restricted `WIKILINK_INDEX` dangling-note collision checks to `!it.isArchived` using `normalizeTargetKey(...)` so archived notes do not block active note links.
2. `native/app/src/main/java/com/selfcarehero/nativeapp/ui/SanctuaryViewModel.kt`
   - Audited and confirmed every plugin and Visual Builder ViewModel coroutine (`fun refreshPlugins()` through end of `SanctuaryViewModel.kt`) runs on `private val pluginIoDispatcher` (`Dispatchers.IO.limitedParallelism(1)`), avoiding raw `Dispatchers.IO` state races while leaving host vault/Room code untouched.
   - Kept `savedStateHandle["selectedPluginId"]` synchronized for Android process-death restoration.
3. `native/app/src/test/java/com/selfcarehero/nativeapp/PluginPlatformContractTest.kt`
   - Repaired Test #35 so canonical `samples/plugins/daily-calm-checkin` passes validation AND a synthetic pre-Phase-1 legacy manifest (underscore ID, `host.*` capability, legacy slot) is explicitly rejected.
   - Appended Tests `#77`, `#78`, and `#79` covering atomic store writes, archived `[[WikiLink]]` key allowance, and serialized dispatcher / process-death invariants.
4. `tests/pluginPhase2Phase3.test.ts` (Subtest 5)
   - Enforces static invariants on the touched Kotlin sources (`storeLock`, `.tmp`, `renameTo`, `!it.isArchived && normalizeTargetKey`, `pluginIoDispatcher`, `savedStateHandle["selectedPluginId"]`, Test `#35` & `#77–#79`, and comment/string-aware balanced braces `{ == }`).

---

## 3. What Was Already Present vs Missing vs Repaired

### Already Present
- Canonical Native plugin schema, `HostCompatibilityProfile`, `PluginPackageValidator`, `PluginArchiveValidator`, `PluginCryptoAndPath`, `PluginLifecycleManager`, `PluginInterpreter`, and `PluginPlatformContractTest.kt` (`#1–#76`).
- Protected host alarm files (`alarms/*`), Room v4 database (`data/*`), `schemas/{2,3,4}.json`, `AndroidManifest.xml`, and `build.gradle.kts` (`io.github.mobinis.cairn`, `versionCode = 36`, `"3.5.0"`).

### Missing / Broken Before Phase 2
- Concurrent plugin store mutations could risk partial writes without a dedicated `storeLock` and `.tmp` + `renameTo` swap.
- Archived notes with matching normalized titles could collide in `WIKILINK_INDEX` duplicate detection.
- `PluginPlatformContractTest.kt` Test #35 expected an obsolete incompatible `samples/plugins/daily-calm-checkin` fixture after Phase 1 aligned all sample bundles to canonical v1.

### Repaired in Phase 2
- Hardened `IsolatedPluginStore`, `WIKILINK_INDEX`, and `SanctuaryViewModel` plugin dispatch concurrency on disk.
- Aligned Test #35 with the canonical sample contract + synthetic legacy rejection fixture and added Tests #77–#79.
- Automated cross-file static Kotlin integrity assertions inside `tests/pluginPhase2Phase3.test.ts`.

---

## 4. Verification Executed & Exact Results

| Check | Status | Result |
|---|---|---|
| `npm run verify:alarm-lock` | `COMPLETE` | `7 / 7 PASS` |
| `npx tsc --noEmit` | `COMPLETE` | `0` errors |
| `npm test` (`48` suites) | `COMPLETE` | `360 / 360 PASS` (includes `tests/pluginPlatformParity.test.ts` `8/8` and `tests/pluginPhase2Phase3.test.ts` `5/5`) |
| `compile_applet` & `lint_applet` | `COMPLETE` | `PASS` (`0` errors) |
| Native JVM (`./gradlew :app:compileDebugKotlin :app:testDebugUnitTest`) | `BLOCKED` / `NOT_RUN` | Missing JDK 17 & Android SDK 36 (deferred per user directive) |

---

## 5. Native vs Preview Status & Exact Next Chunk

- **Native vs. Preview:** Shared contracts, isolation boundaries, and validation rules match 1:1 on disk; runtime compilation/execution of `PluginPlatformContractTest.kt` `#1–#79` on Android/JVM stays `UNVERIFIED` until JDK/Android SDK provisioning is approved.
- **Next Chunk:** **Phase 4** — Full Visual Drag-and-Drop Canvas + Accessible Outline Mode polish, autosave recovery, and multi-screen/nested Hub graph affordances across Web and Native.
