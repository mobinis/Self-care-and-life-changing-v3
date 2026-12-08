# AI Blockers and Unknowns — BloomQuest / Cairn

Status: **Verified Blockers & Unknowns Ledger** (Updated 2026-12-07 — Phases 2a–3c implemented & statically verified on disk; `npm run verify:alarm-lock` **`7/7` OK**, `21/21` protected native files byte-identical, `tsc --noEmit` `0` errors, Vite build PASS; **JDK 17 / Android SDK 36 / Gradle / ADB / apksigner / `.git` / `.local-signing/` are ABSENT in current container -> Native unit tests (`#01–#64`), `:app:lintDebug`, `:app:assembleDebug`, Release signing (`DEC-006`), Device/TalkBack QA, and S9.8 Fresh-AI testing remain `NOT_RUN` / `BLOCKED`**)  
Rule: Never convert `BLOCKED`, `UNKNOWN`, `REPORTED`, or `NEEDS DECISION` into `CONFIRMED` or `PASS`.

---

## 1. Environment & Signing Blockers

1. **Missing Native Toolchain in Current Container (`BLOCKED` Compile/Test/Lint/APK):**
   - Verified on `2026-12-07`: `java`, `javac`, `keytool`, `gradle`, `adb`, `apksigner`, `/opt/jdk*`, `/opt/android-sdk*`, and `native/app/build/outputs/apk/debug/app-debug.apk` are ALL **missing** (`BLOCKED`).
   - **Impact:** `:app:testDebugUnitTest` (contract tests `#01–#63` & `PluginHostRobolectricTest` `#18/#25/#64`), `:app:lintDebug`, `:app:assembleDebug`, and APK verification are strictly **`NOT_RUN`** here.
2. **Permanent `.local-signing/` Keystore Absent in `/app/applet` (`BLOCKED` Release Signing):**
   - `.local-signing/cairn-release.keystore` (`OPEN-001` Option B / `DEC-006`) and `native/.local-signing/` are **not present** in `/app/applet`. Never regenerate a replacement keystore automatically (`AI_CORE_OPERATING_RULES.md` Rules 5 & 9).
3. **Zero Physical Devices, Emulators, KVM, or Android Instrumentation Tests (`BLOCKED` `needs phone test`):**
   - No `adb` attached device, no `/dev/kvm`, and `native/app/src/androidTest/` does not exist (`BLOCKED`).
   - TalkBack navigation order across Visual Canvas & Outline, `200%` large text, high-contrast, dark theme, reduced-motion, Direct Boot pre-unlock alarms, Doze/DND, and OEM battery checks remain **`UNVERIFIED`**.
4. **No `.git` Repository (`CONFIRMED` Workspace Constraint):**
   - `.git` does not exist inside `/app/applet` (`GIT=NO`); change tracking relies on `/AI_CHANGE_LEDGER.md` and `/docs/BLOOMPLUGIN_PROGRESS.md`.
5. **External Fresh-AI S9.8 Test (`UNVERIFIED` / `BLOCKED` Offline):**
   - Handing exported `cairn-ai-context_v3.5.0_*.md` & `.bloomdraft.json` round-trip to external AI instances cannot run inside the offline container.
6. **Missing Referenced Docs (`MISSING`):**
   - `BLOOMPLUGIN_WHOLE_APP_PLATFORM_HANDOFF_FINAL.md`, `FULL_VISUAL_BUILDER_ARCHITECTURAL_BLUEPRINT.md`, and the 9-screen S13 parity PDF are absent anywhere under `/app/applet` (`[D-003]`).

---

## 2. Architectural & Test Coverage Notes (`COMPLETE` / `NEEDS_DECISION`)

7. **Plugin Platform & Visual Builder v1 (`COMPLETE_ON_DISK` / `NOT_RUN_NO_JDK`):**
   - Native Kotlin Phases 2a–3c (`PluginSchemaAndProfile.kt`, `PluginVisualBuilderContracts.kt`, `PluginDraftImporter.kt`, `PluginExportContext.kt`, `PluginArchiveAndS2Validator.kt`, `PluginLifecycleAndRuntime.kt`, `SanctuaryViewModel.kt`, `PluginsScreens.kt`, synced 15-file `docs/plugin-context/*`, `daily-calm-checkin.bloomplugin`, 34-row `docs/UI_PARITY_LEDGER.md`, and tests `#01–#64`) are written cleanly on disk. Web preview intentionally marks Phase 3c builder contracts `UNAVAILABLE IN PREVIEW`.
8. **Missing `native/app/schemas/.../1.json` (`BLOCKED` Partial Schema Test):** Room `2.json`, `3.json`, `4.json` exist (`2->3->4` pass in `RoomMigrationContractTest`); `1.json` is absent (`v1 -> v2` migration test verification blocked).

---

## 3. Open `NEEDS_DECISION` & Protected Boundaries

- **`[D-001]` (`NEEDS_DECISION`):** Choose CI (`.github/workflows/native.yml`) vs local JDK 17 + Android SDK 36 provisioning to run `:app:testDebugUnitTest :app:lintDebug :app:assembleDebug`.
- **`[D-004]` (`NEEDS_DECISION`):** Tier-2 per-plugin storage ceiling above `65,536` bytes and whether `plugin.localAiAssist` will ever be permitted (`UNAVAILABLE_NEEDS_DECISION`).
- **`[D-005]` (`NEEDS_DECISION`):** Canonical 4th tab (`Growth` vs `Systems`), Home section hierarchy, Time Blocking mode/Quick Add layout, and Insights 4 vs 5 radar axes across `UI_PARITY_LEDGER.md`.
- **`[D-006]` (`NEEDS_DECISION`):** OS ringtone assignment module and specific wearable/watch target for Phase 6d–6e.
- **`OPEN-008` (`NEEDS_DECISION` / `DEFERRED`):** Dedicated relational schema (`v25 -> v26` or Room `v4 -> v5`) remains **unapproved and untouched**.
- **Protected Subsystems Unchanged:** Room `v4`, JSON `STORAGE_VERSION = 25`, all 7 alarm-lock files (`7/7` OK), and all `21/21` protected native files remain byte-identical to baseline.
