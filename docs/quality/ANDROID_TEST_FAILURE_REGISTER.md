# Cairn — Android Test Failure Register (Quality Recovery)

**Date:** 2026-12-21  
**Target Repository:** `mobinis/Self-care-and-life-changing-v3` (`io.github.mobinis.cairn` / `com.selfcarehero.nativeapp`)  
**Phase 3 (`Stages 1–5`) Authorization:** **`NOT AUTHORIZED`**  
**Cross-References:** [`ANDROID_QUALITY_RECOVERY_REPORT.md`](ANDROID_QUALITY_RECOVERY_REPORT.md) · [`ANDROID_VERIFICATION_EVIDENCE.md`](ANDROID_VERIFICATION_EVIDENCE.md) · [`ANDROID_INDEPENDENT_AUDIT.md`](ANDROID_INDEPENDENT_AUDIT.md) · [`BUG_REGISTER.md`](BUG_REGISTER.md) · [`ENGINEERING_LESSONS.md`](../engineering/ENGINEERING_LESSONS.md)

---

## 1. CI Run `#18` (`50783748711`) JVM Unit-Test Compile Failures — Diagnosed & Repaired

Both JVM unit-test compilation failures reported in GitHub Actions Run `#18` (`50783748711`, target remote commit `3909343249dae050603f5facc48d6e68913d97b1` — local `.git` absent) were located in the workspace, root-caused against live production symbols, and fixed without weakening assertions or disabling tests.

### Failure 1 (`N-BUG-23` / `Error A`)
- **File & Line:** `native/app/src/test/java/com/selfcarehero/nativeapp/ComposeHubsAndFormsRobolectricTest.kt:37`
- **Compiler Error:** `Unresolved reference: selectGrowthHub`
- **11-Point Root-Cause Record:**
  1. **Observed Behavior:** Test file imported `com.selfcarehero.nativeapp.ui.selectGrowthHub`.
  2. **Expected Behavior:** Only genuine top-level declarations or `SanctuaryViewModel` extension functions in `com.selfcarehero.nativeapp.ui` should be imported; member functions on `SanctuaryViewModel` resolve via the receiver instance (`vm.selectGrowthHub(...)`).
  3. **Reproduction:** Inspect `ComposeHubsAndFormsRobolectricTest.kt:37` and compile `:app:compileDebugUnitTestKotlin` under Kotlin/JDK 17.
  4. **Root Cause:** `selectGrowthHub(hub: GrowthHub)` is a member method of `class SanctuaryViewModel` (`SanctuaryViewModel.kt:882`), **not** a top-level or extension function in `com.selfcarehero.nativeapp.ui`.
  5. **Underlying Mechanism:** While `SanctuaryViewModelFieldbook.kt` and `SanctuaryViewModelLifeAtlas.kt` define extension functions on `SanctuaryViewModel` (which *do* require package imports), `selectGrowthHub` lives directly inside `class SanctuaryViewModel`. Authoring the test added a stray import assuming `selectGrowthHub` was an extension.
  6. **Impact:** Aborted `:app:compileDebugUnitTestKotlin`, preventing all `1,034` JVM unit tests (`100` files) from compiling or executing.
  7. **Consequences if Unfixed:** `P3-GATE-02` remains permanently blocked on CI unit test compilation.
  8. **Scope Across Repository:** Full 113-test cross-file top-level/extension import audit (`100` `test` + `13` `androidTest`) found **`0` other unresolved package imports**. Call site `vm.selectGrowthHub(GrowthHub.LIBRARY)` at `ComposeHubsAndFormsRobolectricTest.kt:197` (matching `SanctuaryViewModelCoreAndPersistenceTest.kt:61`) and all UI strings (`"Life Atlas"`, `"Catalog ("`, `"Search across 1,000+ trackers, notes, tags or realms"`, `"Pause All Prompts"`, `"All Prompts Paused (Resume)"`, `"Neuroplasticity"`, `"Fieldbook layout and display options"`, `"Search courses, lessons, books, or videos"`) were verified in `main/` (`ui/screens/*.kt`).
  9. **Correct Fix:** Removed line `37` (`import com.selfcarehero.nativeapp.ui.selectGrowthHub`). Retained all `4` Robolectric `@Test` methods and every assertion untouched. (Alternative rejected: converting `SanctuaryViewModel.selectGrowthHub` into a top-level extension would be an unnecessary production API change.)
  10. **Verification Evidence:** Static top-level symbol cross-check, `check_kotlin_syntax.py` (`exit=0`), `check_static_quality.py` (`exit=0`), `validate-test-inventory.py` (`1,034` `@Test` preserved, `exit=0`). **Actual `kotlinc` compilation remains `BLOCKED` locally (`JAVA_HOME` unset).**
  11. **Regression Prevention:** Recorded as `EL-013`; CI `:app:compileDebugUnitTestKotlin` provides authoritative semantic verification upon owner push.

### Failure 2 (`N-BUG-24` / `Error B`)
- **File & Line:** `native/app/src/test/java/com/selfcarehero/nativeapp/DirectAiAndViewModelHardeningTest.kt:173`
- **Compiler Error:** `Unresolved reference: FINANCE_ADMIN`
- **11-Point Root-Cause Record:**
  1. **Observed Behavior:** Test `nBug08MonotonicIdsPreventRapidSameMillisecondCollisionsAcrossViewModels` passed `realm = LifeRealm.FINANCE_ADMIN` to `vm.saveLifeAtlasItem(...)`.
  2. **Expected Behavior:** Test passes a valid constant of `enum class LifeRealm`.
  3. **Reproduction:** Inspect `DirectAiAndViewModelHardeningTest.kt:173` vs `LifeAtlasModels.kt:10-28` and compile `:app:compileDebugUnitTestKotlin`.
  4. **Root Cause:** `LifeRealm` (`native/app/src/main/java/com/selfcarehero/nativeapp/domain/LifeAtlasModels.kt:10-28`) contains 12 entries (`BODY_VITALS`, `MONEY_ASSETS`, `HOME_MAINTENANCE`, `DOCS_ADMIN`, `PEOPLE_FAMILY`, `WORK_CRAFT`, `SKILLS_MASTERY`, `KNOWLEDGE_IDEAS`, `GEAR_INVENTORY`, `FOOD_NUTRITION`, `MEDIA_CULTURE`, `MIND_STILLNESS`). `FINANCE_ADMIN` does not exist; finance/tax/asset blueprints in `LifeAtlasCatalog.kt:31-32` use `LifeRealm.MONEY_ASSETS`.
  5. **Underlying Mechanism:** Test was authored against an imagined/hallucinated enum name (`FINANCE_ADMIN`) in a JDK-less environment without Kotlin semantic typechecking.
  6. **Impact:** Aborted `:app:compileDebugUnitTestKotlin` alongside Error A, blocking all `1,034` JVM unit tests.
  7. **Consequences if Unfixed:** `P3-GATE-02` cannot achieve a green JVM unit-test run.
  8. **Scope Across Repository:** Automated cross-check of all `103` `main/` enum classes against all `100` `test` + `13` `androidTest` `.kt` files found **`0` other invalid enum constants**. Sibling `SanctuaryViewModel.saveLifeAtlasItem` signature (`SanctuaryViewModelLifeAtlas.kt:29-47`), `duplicateFieldbookGuide`, `ensureFieldbookInitializedIfNeeded`, `DirectAiTransportClient.dispatchTurn`, and `CloudAiHubEngine` / `CrossHubSynergyEngine` methods in `DirectAiAndViewModelHardeningTest.kt` and `CairnDeepInvariantAndCorruptionHunterTest.kt` were cross-checked cleanly.
  9. **Correct Fix:** Replaced `LifeRealm.FINANCE_ADMIN` with `LifeRealm.MONEY_ASSETS` at `DirectAiAndViewModelHardeningTest.kt:173`, preserving all monotonic-ID creation loops and `assertEquals(4, atlasIds.size)` / `assertEquals(3, dupIds.toSet().size)` assertions. (Alternative rejected: adding `FINANCE_ADMIN` to `LifeRealm` would alter a production 12-realm domain enum for a broken test.)
  10. **Verification Evidence:** Full 103-enum cross-check (`0` remaining bad constants), `check_kotlin_syntax.py` (`exit=0`), `check_static_quality.py` (`exit=0`), `validate-test-inventory.py` (`exit=0`). **Actual `kotlinc` execution remains `BLOCKED` locally (`JAVA_HOME` unset).**
  11. **Regression Prevention:** Recorded as `EL-013`; CI `:app:compileDebugUnitTestKotlin` remains the authoritative check.

---

## 2. Historical Android CI Compile Failures Already Patched on Local Disk (Still Uncompiled Locally)

| Defect ID | Historical CI Run | File & Error | Local Disk State (`2026-12-21`) | Verification Standing |
|---|---|---|---|---|
| **`N-BUG-11`** | Run `#10` (`c087a38`) | `ProviderModelCatalog.kt:128` — non-exhaustive `when (String?)` | Fixed on disk (`else -> fromCatalog("openai")`) | **`PARTIALLY VERIFIED`** *(uncompiled locally; awaiting CI)* |
| **`N-BUG-12`** | Run `#10` (`c087a38`) | `RemindersScreen.kt:1271` — unresolved `viewModel` inside `MultiDayAlarmDialog` | Fixed on disk (`onToast: (String) -> Unit` callback wired) | **`PARTIALLY VERIFIED`** *(uncompiled locally; awaiting CI)* |
| **`N-BUG-19`** | Run `#13` (`cca1ef6`) | `CairnAiProvidersAndAdversarialInstrumentationTest.kt:205-209` — `customRedactions` parameter placement | Fixed on disk (moved into `CloudContextSharePolicy(...)`) | **`PARTIALLY VERIFIED`** *(uncompiled locally; awaiting CI)* |
| **`N-BUG-20`** | Run `#13` (`cca1ef6`) | `CairnPersistenceMigrationAndRecoveryInstrumentationTest.kt:208` — `nowMs` passed to 0-arg `loadSnapshotResult()` | Fixed on disk (argument removed) | **`PARTIALLY VERIFIED`** *(uncompiled locally; awaiting CI)* |
| **`N-BUG-21`** | Run `#13` (`cca1ef6`) | `CairnWholeAppDataAndPersistenceVariationsInstrumentationTest.kt:69-72` — nonexistent `getStateVaultSync()` | Fixed on disk (`getPrimaryVaultSync()`) | **`PARTIALLY VERIFIED`** *(uncompiled locally; awaiting CI)* |
| **`N-BUG-22`** | Open (`2026-12-21`) | `MainActivity.kt:171, 400` — `SAFE_NAV_EXTRA_REGEX` drops `:`/`/`, making `plugin://` branch unreachable via `EXTRA_OPEN_ROUTE` | **OPEN** *(production navigation/security scope deferred cleanly)* | **`OPEN`** |

---

## 3. Whole-Suite Static Cross-Check Summary (`100` Unit + `13` `androidTest` Files)

Running targeted Python static cross-file checks across all `182` main, `100` unit test, and `13` `androidTest` Kotlin files surfaced **no additional compile/import/enum/named-argument defects** in the test suites:
- Package/top-level/extension import check (`100` unit + `13` `androidTest`): **`0` unresolved imports** after fixing `ComposeHubsAndFormsRobolectricTest.kt:37`.
- All `103` `main/` enum types checked across `100` unit + `13` `androidTest`: **`0` invalid enum constants** after fixing `DirectAiAndViewModelHardeningTest.kt:173`.
- Cross-check of `SanctuaryViewModel` member & extension calls + named-argument audit (`3,485` indexed `main/` signatures): **`0` broken test signatures** (only source-text string tokens in `Phase2NavigationAndHomeTest.kt` / `WholeAppOverhaulAndRoutingTest.kt`, local test helper `record(...)` in `AlarmWatchdogPolicyTest.kt`, and multi-line `HostCompatibilityProfile(quotas = ...)` which matched `PluginSchemaAndProfile.kt`).
- Limitation explicitly acknowledged: Python AST/regex checks are **not** a substitute for Kotlin FIR semantic compilation (`kotlinc` / `:app:compileDebugUnitTestKotlin` / `:app:compileDebugAndroidTestKotlin`).
