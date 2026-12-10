# AI Test Evidence — BloomQuest / Cairn

Last Audited: 2026-12-10 04:12 PST (Phase 5 Closeout — Multi-Screen Route Manager & Tier-2 Visual Authoring Controls across Web + Native)

---

## 1. Environment Reality (Observed `2026-12-10 04:12 PST`)

- **Workspace:** `/app/applet` (`.git` absent; `native/local.properties` absent).
- **Java / Android Toolchain:** **ABSENT** on current container (`command -v java javac gradle adb apksigner` -> `NONE_FOUND`; `NO_LOCAL_APK`). Intentionally **NOT installed** per user instruction (`"don't install sdk and jdk now do it when i say"`). All native Gradle/JVM/APK checks (`PluginPlatformContractTest` `#1–#85`, `PluginHostRobolectricTest`) remain `BLOCKED` / `NOT_RUN`.
- **Static Kotlin Integrity Verification:** Balanced braces (`{ == }`), Ink & Ember token compliance (`0` raw `Color.White`/`Color.Black`/`Color(0x`/`FontWeight.Black`), verified `CairnIcons.*` references, `storeLock`/`.tmp`/`renameTo`, `pluginIoDispatcher`, `savedStateHandle["selectedPluginId"]`, and Phase 5 multi-screen/Tier-2 parity markers all verified by automated Node assertions (`tests/pluginPhase2Phase3.test.ts` + `tests/pluginPhase4.test.ts` + `tests/pluginPhase5.test.ts`).

---

## 2. Verified Checks (`2026-12-10 04:03–04:12 PST`)

| Command / Check | Scope | Result | Notes |
|---|---|---|---|
| `npx tsx --test tests/pluginPhase5.test.ts` | Multi-screen route manager (`add`/`update`/`delete` fallback/`setNodeRoute`/16-route cap), cross-route `activeRouteId` override on `insertNodeFromPaletteRelative`, Tier-2 package compile + `validatePluginEntries` + route navigation + deterministic non-AI distiller, Web/Native UI & contract `#83–#85` parity, Ink & Ember rules, Kotlin balanced braces | `COMPLETE` (`3 / 3 PASS`) | Verified after all Web & Native Phase 5 edits |
| `npx tsx --test tests/pluginPhase4.test.ts` | Relative drop validation, cycle rejection, child-promoting delete, 15-entry FIFO history, diff summaries, Undo-preserving restore, Kotlin static hygiene | `COMPLETE` (`4 / 4 PASS`) | Zero regression |
| `npx tsx --test tests/pluginPhase2Phase3.test.ts` | Starter `form`/`state_write` auto-sync, plain-English helpers, guided Compile -> ZIP -> Stage -> Activate -> Execute roundtrip, Web Ink & Ember markers, Native Kotlin static checks | `COMPLETE` (`5 / 5 PASS`) | Zero regression |
| `npx tsx --test tests/pluginPlatformParity.test.ts` | Shared contract, 4 `.bloomplugin` ZIPs, S2 normalization, security corpus, Tier-2 interpreter, S5 lifecycle, Visual Builder, Ink & Ember rules | `COMPLETE` (`8 / 8 PASS`) | Zero regression against canonical `HOST_COMPATIBILITY_PROFILE.json` (`contractVersion: 2`) |
| `npm run verify:alarm-lock` | 7 protected Web alarm/bridge/media files | `COMPLETE` (`7 / 7 PASS`, exit `0`) | Verified post-final-edit |
| `npx tsc --noEmit` | Web TypeScript typecheck | `COMPLETE` (`0` errors) | 0 compilation errors |
| `npm test` | Full Web Node test suite (`50` suites) | `COMPLETE` (`367 / 367 PASS`) | `0` failed, `0` skipped |
| `compile_applet` & `lint_applet` | Vite production bundle & lint | `COMPLETE` (`PASS`) | Clean build & lint |
| `playwright-cli` (`1440x900` & `390x844`) | Step 2 `Manage Screens` route add (`Focus Hub`) -> inserting `Bounded UI Countdown` (`Focus Hub 1`) & `Navigate Route` (`Focus Hub 2`) -> Live Preview timer Start/Pause + `Open Screen` navigation (`Atomic Notes`) -> `Rule Distill` deterministic non-AI extraction banner -> deleting custom screen reassigning 2 blocks safely to `Scratchpad` (`3 -> 5`) -> Mobile `390x844` responsiveness (`scrollWidth === 390`) | `COMPLETE` (`0` console errors, `0` warnings) | Round 1 caught cross-route `selectedNodeId` leak; fixed in Web & Native; Round 2 verified clean with `0` overflow |
| Native `:app:compileDebugKotlin` / `:app:testDebugUnitTest` / `:app:lintDebug` / `:app:assembleDebug` | Native Kotlin, unit/Robolectric suites (`#1–#85`), Debug APK | `BLOCKED` / `NOT_RUN` | Missing JDK 17 + Android SDK 36 (installation deferred per user directive) |
| Physical Device / Emulator / TalkBack / `GD1–GD20` | Real Android hardware & accessibility | `NOT_RUN` | Requires emulator or physical phone |

---

## 3. Protected Boundaries Verified Intact (`2026-12-10 04:12 PST`)

- Confirmed `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/*` (`12` files), `data/*`, `schemas/{2,3,4}.json`, `AndroidManifest.xml`, `native/app/build.gradle.kts` (`io.github.mobinis.cairn`, `versionCode = 36`, `3.5.0`), `src/types/index.ts`, and all `7` `verify:alarm-lock` Web files remain untouched (`7/7` checksum match verified).
