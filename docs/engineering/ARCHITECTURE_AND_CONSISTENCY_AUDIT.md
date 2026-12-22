# Cairn — Architecture & Consistency Audit

## Cross-Layer Identity & Version Parity

| Surface | Package / Name | Version | Status |
|---|---|---|---|
| `native/app/build.gradle.kts` | `io.github.mobinis.cairn` | `3.6.0` (`versionCode = 37`) | Consistent |
| `package.json` | `cairn-native-android` | `3.6.0` | Consistent |
| `MainActivity.kt` (`CHUNK_LABEL`) | Cairn | `v3.6.0` | Consistent |
| `src/views/InsightsReflectSettings.tsx` | `Cairn Native Companion` | `v3.6.0` | Fixed (`BRAND-01`) |
| `docs/site/index.html` & `README.md` | Cairn (`io.github.mobinis.cairn`) | `v3.6.0` | Consistent |
| `metadata.json` | `BloomQuest` | — | `ACCEPTED_RISK` (platform forbids rename) |

## Architectural Integrity Check

- **Protected Invariants Verified Untouched:** Room schema `5.json`, backup encryption formats, Direct Boot alarm storage contract, `AndroidManifest.xml` exported components/permissions, `io.github.mobinis.cairn`, and `verifyReleaseSigning`.
- **Android Active Artwork:** All 4 drawables in `native/app/src/main/res/drawable-nodpi/` (`cairn_connections_hearth`, `cairn_desk_journal`, `cairn_morning_sanctuary`, `cairn_self_love_garden`) are actively referenced via `painterResource` in `ReflectScreen.kt` and `SanctuaryCozyWidgets.kt`.
- **StrictMode Startup Hygiene:** Verified previous Run #28 lazy storage initializers (`DeviceProtectedAlarmStore`, `DeviceSelfTestRunner`, `SanctuaryRepository.vaultLoadStateFlow.flowOn(ioDispatcher)`) compiled and passed JDK 17 CI (`50962003041`).
- **PIN Lock Gate Consistency:** `PinLockScreen.kt` now guarantees `isVerifying = false` via `try/finally`, complements Run #28's `padEnabled` `!isError` guard and `pinInput` clearing on unlock, and keeps `ScreenSecurityEffect(secure = true)` (`FLAG_SECURE`) active while locked.
- **CI Diagnostics & Failure Attribution:**
  - Removed triple truncation (`240` / `400` / `500` → `1500` chars) so Bug Radar and GitHub Issue comments retain full Compose `uiSnapshot` dumps.
  - Separated recovered non-Cairn OS modal noise (`WARN_INFRA_RECOVERED` logged to `chaos-infra-recovered.txt`) from unrecovered infra incidents and Cairn app crashes/ANRs (still hard `CHAOS_RC=1`).
- **Web Companion Isolation:** Root `index.html` / `src/` remains intact and completely separate from the new static public website under `docs/site/`.
