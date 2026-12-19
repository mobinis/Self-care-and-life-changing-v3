# Cairn Native Android & Web CI — Failure Analysis, Root Causes & Correct Solutions

This document provides a transparent, exhaustive post-mortem of every CI failure encountered during the development and CI pipeline setup for Cairn (`v3.6.0`, `versionCode = 37`), documenting mistakes made, why they occurred, and the permanent correct architectural solutions implemented.

---

## 1. Setup Android SDK Action Failure (`android-actions/setup-android@v3`)
- **What Failed:** The GitHub Actions workflow failed at the `Setup Android SDK` step with `Wrong version in preinstalled sdkmanager` and `Warning: Failed to find package 'tools'`.
- **Root Cause / Mistake:** `android-actions/setup-android@v3` attempts to inspect and reuse pre-baked command-line tools on GitHub Actions runner images. However, Google frequently updates or deprecates legacy package aliases (such as the legacy `tools` package vs `cmdline-tools`), causing the action's internal Node script to crash with `exit code 1`.
- **Right Solution:** Completely bypass third-party `setup-android` actions. Instead, perform direct, deterministic manual provisioning in bash:
  1. Download Google's official `commandlinetools-linux-..._latest.zip`.
  2. Unzip and place it at `$ANDROID_HOME/cmdline-tools/latest`.
  3. Run `sdkmanager --licenses` automatically via `yes | sdkmanager --licenses`.
  4. Install `platforms;android-36` and `build-tools;36.0.0` explicitly.

---

## 2. Kotlin Compiler Daemon OOM (`GC overhead limit exceeded`)
- **What Failed:** The `:app:testDebugUnitTest` task failed during `compileDebugKotlin` with a `java.lang.OutOfMemoryError: GC overhead limit exceeded`.
- **Root Cause / Mistake:** `native/gradle.properties` originally specified tight, resource-constrained heap limits (`org.gradle.jvmargs=-Xmx768m` and `kotlin.daemon.jvmargs=-Xmx512m`) intended for tiny sandboxed containers. When running on full CI runners compiling large Kotlin files (`SanctuaryViewModel.kt` with 6,000+ lines and complex generics), the Kotlin 2.0.21 FIR compiler daemon exhausted its 512 MB heap and hit GC overhead limits.
- **Right Solution:** Increase heap and Metaspace limits in `native/gradle.properties` (and workflow JVM flags) to support heavy Kotlin/KSP compilation:
  ```properties
  org.gradle.jvmargs=-Xmx4g -XX:MaxMetaspaceSize=1g -XX:+UseG1GC -Dfile.encoding=UTF-8
  kotlin.daemon.jvmargs=-Xmx3g -XX:MaxMetaspaceSize=1g -XX:+UseG1GC -Dfile.encoding=UTF-8
  ```

---

## 3. Repository Checks Dependency Install Failure (`npm ci`)
- **What Failed:** The repository checks workflow failed during `npm ci` with `ERESOLVE` because the root `package.json` requires `@vitejs/plugin-react` 6.x and Vite 8.x while the legacy npm lock still pinned plugin-react 4.x and Vite 6.x.
- **Root Cause / Mistake:** The project uses the committed `bun.lock` as its authoritative lockfile. A stale npm lock from the older Self-care Hero 3.5.0 dependency graph remained after the package manifest moved to Cairn 3.6.0 and was no longer safe to install from.
- **Right Solution:** Keep Bun as the single source of dependency resolution, remove the stale npm lock, and use Node 22 plus Bun in CI:
  ```yaml
  - name: Set up Bun (matches bun.lock)
    uses: oven-sh/setup-bun@v2
    with:
      bun-version: latest
  - name: Install dependencies cleanly from bun.lock
    run: bun install --frozen-lockfile
  ```

---

## 4. Room v5 Database Migration Test OOM / Missing Migration
- **What Failed:** Room schema migration tests failed when opening `AppDatabase` because migration `MIGRATION_4_5` (adding `companion_stores` and `ecosystem_feed` tables) was omitted from the test builder.
- **Root Cause / Mistake:** Room requires all sequential migration paths from v1/v2/v3/v4 to v5 to be explicitly registered in `Room.databaseBuilder(...).addMigrations(...)`.
  1. Updated `RoomMigrationContractTest.kt` to explicitly register `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`, and `MIGRATION_4_5`, ensuring 100% contract compliance across Room database versions.

---

## 5. GitHub CI #64 (`:app:compileDebugKotlin` Unresolved Reference in `SanctuaryViewModel.kt`)
- **What Failed:** `:app:compileDebugKotlin` failed in 55s–1m 10s with `Unresolved reference 'EcosystemCascadeAndUndoEngine'` and cascading parameter inference errors across lines 444–4162 of `SanctuaryViewModel.kt`.
- **Root Cause:** `SanctuaryViewModel.kt` called `EcosystemCascadeAndUndoEngine` across 24+ handlers without importing `com.selfcarehero.nativeapp.domain.EcosystemCascadeAndUndoEngine`.
- **Right Solution:** Added `import com.selfcarehero.nativeapp.domain.EcosystemCascadeAndUndoEngine` to `SanctuaryViewModel.kt` and verified with standalone `kotlinc 2.0.21` + `kotlin-compose-compiler-plugin-2.0.21.jar`.

---

## 6. Hidden Secondary Native Compile & Unit Test Failures Caught by `kotlinc 2.0.21` + `JUnitCore`
1. **`SanctuaryViewModel.kt:3118-3119` (`QuickCreateBlockInput`):** `scheduleEntityTimeBlockAndReminder` passed `linkedEntityType` and `linkedEntityId` to `QuickCreateBlockInput`, which omitted those optional parameters. Added `linkedEntityType: String? = null` and `linkedEntityId: String? = null` to `QuickCreateBlockInput`, propagated them in `TimeBlockLifecycleEngine.createTimeBlockTask`, and preserved them in `RelationshipEngine` conversions.
2. **`CrossHubSynergyEngine.kt:349-384` (`WholeAppSynergyAndOverhaulTest`):**
   - `applyReadingLoggedCascade` filtered `node.p != "0"`, skipping leaf reading habits with default `p = "0"` (fixed to `(node.p != "0" || node.id == targetBook.linkedSkillId || state.nodes.none { it.p == node.id })`).
   - `applyReadingLoggedCascade` matched any `learning` target, doubly advancing roadmap-linked targets (`t_rm`, `unit = "steps"`). Restricted `learning` matches in reading cascades to unlinked reading/page/book targets.
3. **`RoomMigrationContractTest.kt:67,168` (`MIGRATION_4_5`):** Room `AppDatabase` is at `version = 5`, yet `RoomMigrationContractTest` omitted `AppDatabase.MIGRATION_4_5`. Registered `MIGRATION_4_5` and verified `companion_stores` and `ecosystem_feed` tables.

---

## 7. Native CI Workflow Hardening (`.github/workflows/native.yml` & `native/app/build.gradle.kts`)
- **Removed `continue-on-error: true`** from `:app:testDebugUnitTest` and `:app:lintDebug` so test and lint failures fail CI honestly instead of being masked.
- **Fixed Android SDK environment propagation:** Setup step now resolves a writable `$SDK_ROOT` (`$ANDROID_HOME` or `$HOME/android-sdk`), exports `ANDROID_HOME` / `ANDROID_SDK_ROOT` via `$GITHUB_ENV` and `cmdline-tools/latest/bin` + `platform-tools` via `$GITHUB_PATH`, uses `curl -fsSL --retry 3`, and protects `yes | sdkmanager --licenses` against `SIGPIPE`.
- **Balanced 7 GB runner memory:** Harmonized `native/gradle.properties` and `.github/workflows/native.yml` (`-Xmx2560m` Gradle + `-Xmx2048m` Kotlin daemon + `--max-workers=1`, `-Xmx3g` + `-Xmx2g` for `:app:assembleRelease`) and configured `testOptions.unitTests.all { it.maxHeapSize = "1536m" }` in `native/app/build.gradle.kts` so Robolectric does not OOM on the default 512 MB test worker.
- **Explicit Lint configuration & failure artifacts:** Added `lint {}` block in `native/app/build.gradle.kts` (`abortOnError = true`, disabling only non-bug version advisories) and an `if: failure()` upload step for `tests/` and `lint-results-debug.*`.

---

## 8. Web CI Workflow Hygiene (`.github/workflows/web.yml`)
- Changed `npm install --no-save --no-package-lock tsx` to `npm install -g tsx` so Bun's frozen `node_modules` tree from `bun install --frozen-lockfile` is not mutated mid-pipeline.

