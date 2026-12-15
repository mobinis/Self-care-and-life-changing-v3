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

## 3. Web Workflow Dependency Install Failure (`npm ci`)
- **What Failed:** The Web CI workflow (`.github/workflows/web.yml`) failed when attempting `npm ci`.
- **Root Cause / Mistake:** The project uses `bun.lock` (Bun package manager lockfile) rather than `package-lock.json`. `npm ci` strictly requires `package-lock.json` and fails immediately if it is missing.
- **Right Solution:** Update the workflow to use Bun:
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
- **Right Solution:** Updated `RoomMigrationContractTest.kt` to explicitly register `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`, and `MIGRATION_4_5`, ensuring 100% contract compliance across Room database versions.
