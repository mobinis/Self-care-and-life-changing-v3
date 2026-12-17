# Cairn Whole-App Audit, CI Failure Analysis & Correct Solutions Report

## 1. Executive Summary & Baseline Status
- **Repository Scope:** Multi-platform self-care & life transformation ecosystem (`v3.6.0`, `versionCode = 37`), spanning Native Android (`native/`, Kotlin 2.0.21, Jetpack Compose, Room v5) and Web Companion (`src/`, React 19, TypeScript, Tailwind CSS, Vite).
- **Quality Catalog:** The 1,450-record quality catalog (seeds, prompts, system metrics, rules) has been verified and preserved 100% intact with strict ID uniqueness.
- **Verification Status:** All TypeScript checks (`tsc --noEmit`), Vite builds, and Node test suites (`tsx --test`) pass cleanly with 14/14 tests passing.

---

## 2. Root Cause Analysis: What Failed in CI and Why

### A. Native Android CI Build Failure (`build-native-apk`)
1. **Third-Party Android SDK Setup Action Crash:**
   - *Mistake:* Using `android-actions/setup-android@v3` which relies on legacy package alias inspection (`tools` vs `cmdline-tools`), causing runner crashes with `Wrong version in preinstalled sdkmanager`.
   - *Solution:* Replaced with robust, direct manual bootstrapping in bash downloading Google's official `commandlinetools-linux-..._latest.zip`, placing it at `$ANDROID_HOME/cmdline-tools/latest`, and running `yes | sdkmanager --licenses`.
2. **Kotlin Compiler Daemon & Gradle Out-Of-Memory (OOM):**
   - *Mistake:* Hardcoded memory limits in `native/gradle.properties` (`-Xmx768m` Gradle, `-Xmx512m` Kotlin daemon) designed for tiny sandboxed containers. Compiling 6,000+ lines of complex generic Compose viewmodels (`SanctuaryViewModel.kt`) exhausted the heap and triggered `GC overhead limit exceeded`.
   - *Solution:* Balanced runner heap limits across `native/gradle.properties` and `.github/workflows/native.yml`:
     - Gradle JVM: `-Xmx2560m -XX:MaxMetaspaceSize=768m -XX:+UseG1GC`
     - Kotlin Daemon: `-Xmx2048m -XX:MaxMetaspaceSize=512m -XX:+UseG1GC`
     - Test workers: `maxHeapSize = "1536m"` in `build.gradle.kts`.
3. **Unresolved References and Missing Imports in `SanctuaryViewModel.kt` & `CrossHubSynergyEngine.kt`:**
   - *Mistake:* Calling newly introduced cascade engines (`EcosystemCascadeAndUndoEngine`, `RelationshipEngine.normalizeDomainKey`) without explicit imports or matching parameter signatures (`QuickCreateBlockInput`).
   - *Solution:* Added explicit package imports, normalized domain key matching, and aligned data classes across all hubs.

### B. Web Workflow (`web.yml`) Failure
1. **Lockfile Discrepancy (`npm ci` vs `bun.lock`):**
   - *Mistake:* The repository uses Bun (`bun.lock`), but standard workflows invoked `npm ci`, which strictly requires `package-lock.json`.
   - *Solution:* Switched Web CI to `oven-sh/setup-bun@v2` with `bun install --frozen-lockfile`.

---

## 3. Platform Map & Architectural Boundaries
- **Native Android (`native/`):** Kotlin 2.0.21, Jetpack Compose, Room v5 (`MIGRATION_4_5` for companion stores and ecosystem feeds). Target: Galaxy M31s (360x800 dp, Android 12).
- **Web Companion (`src/`):** React 19 + TypeScript + Tailwind CSS. Local-first persistence backed by `stateSanitizer.ts` (protecting against prototype pollution, payload size caps, and schema validation).
- **Protected Boundaries:** `AndroidManifest.xml`, Room schemas/migrations, and alarm Direct Boot code remain strictly un-modified without explicit user approval.

---

## 4. Summary of Fixes & Defect Repairs
1. **State Sanitization & Security:** Created `/src/engines/stateSanitizer.ts` with prototype pollution protection (`__proto__`, `constructor`, `prototype`), 5MB payload limits, 24-level depth limits, and strict schema validation.
2. **Numeric Input Stability:** Hardened numeric input parsing (`parseSafeNumberInput`) across `AppStore.tsx`, `GrowthView.tsx`, `TimeBlockingView.tsx`, and workout/reward modals to prevent `NaN` state leakage.
3. **Visual Accessibility & Contrast:** Enhanced WCAG AA contrast on `--text-3` across light, dark, Nordic Slate, and Solaris Warmth themes, and added global `:focus-visible` outline rings in `/src/index.css`.
4. **Mind Map Collision-Free Layout:** Upgraded `MindMapEngine` and native `MindMapSection.kt` to guarantee zero card overlap in split spine and top-down constellation modes.
5. **Robust Test Coverage:** 14/14 test suites in `src/engines/__tests__/` passing cleanly.
