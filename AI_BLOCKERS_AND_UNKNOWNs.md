# AI Blockers and Unknowns — BloomQuest / Cairn

Status: **Verified Blockers & Unknowns Ledger** (Updated 2026-12-11 — Authorized chunked OpenJDK `17.0.21.1` + `kotlinc 2.0.21` compiled `domain/*.kt` (`33/34`) + `plugins/*.kt` (`9/9`) + `ui/theme/{Color,Type,ThemePresets}.kt` and passed **`208/208` pure-Kotlin JUnit tests across `23` native suites** (`87/87` `PluginPlatformContractTest` `#01–#90` + `121/121` domain/parity tests); Web passes **`375/375`**, reality audit **`23/23`**, alarm-lock **`7/7`**, `tsc` `0` errors, Vite/lint PASS. **Full AGP + KSP + Android SDK 36 Gradle (`10` Android/Room/Robolectric/`BuildConfig` suites, Compose UI screens, `:app:lintDebug`, `:app:assembleDebug` / `Release`), Release signing (`DEC-006`), Physical Phone QA, and external S9.8 Fresh-AI testing remain `BLOCKED` / `CI GATED`**)  
Rule: Never convert `BLOCKED`, `UNKNOWN`, `REPORTED`, or `NEEDS DECISION` into `CONFIRMED` or `PASS`.

---

## 1. Environment & Signing Blockers

1. **Container Memory Limit (`4,096 MiB / 0 Swap`) & Zero External Cloud/Git CLI (`BLOCKED` Full AGP/KSP/SDK & Auto-Provisioning):**
   - Verified on `2026-12-11`: Container has `4,096 MiB` total RAM (`0` swap) on an in-RAM `overlay` `/` filesystem (`~2,623 MiB` free after chunked setup), and zero external compute/repo CLIs (`gh`, `gcloud`, `aws`, `az`, `ssh`, `scp`, `docker`, `podman` ALL absent; zero remote credentials in environment).
   - **What Was Automated Locally:** Installed lightweight **OpenJDK 17 + `kotlinc 2.0.21` + JUnit/kotlinx Maven JARs (`~93 MiB`)** and executed **all `23` pure-Kotlin Native JUnit suites (`208/208 PASS`)**.
   - **What Remains Blocked Locally:** Unpacking Android SDK 36 (`424+ MiB`) + Gradle caches (`1.1 GiB+`) + `:app:kspDebugKotlin` daemon exceeds `4,096 MiB` (`0` swap) and OOM-crashes the container; provisioning/dispatching an outside `>= 8 GiB` VM is impossible from inside this sandbox. Full `:app:testDebugUnitTest` (`10` Android/Room/Robolectric/`BuildConfig` suites), Compose UI compile, `:app:lintDebug`, and `:app:assembleDebug` require `.github/workflows/native.yml` or an external `>= 8 GiB` host.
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

7. **Plugin Platform & Visual Builder Phases 1–8 (`COMPLETE` on Web / `JVM_VERIFIED` `87/87` + `COMPLETE_ON_DISK` Compose):**
   - Web runtime & modular studio UI (`src/plugins/*`, `src/components/plugins/*`) and Native Kotlin Phases 1–8 (`domain/*`, `plugins/*`, `ui/theme/*`, `PluginPlatformContractTest.kt` `#01–#90`, synced `docs/plugin-context/*`) compile cleanly and pass `87/87` tests in `PluginPlatformContractTest` plus `121/121` domain/parity tests via chunked OpenJDK 17 + `kotlinc 2.0.21`. Full Compose/Robolectric/AGP verification remains `BLOCKED` on `[D-001]`.
8. **Missing `native/app/schemas/.../1.json` (`BLOCKED` Partial Schema Test):** Room `2.json`, `3.json`, `4.json` exist (`2->3->4` pass in `RoomMigrationContractTest`); `1.json` is absent (`v1 -> v2` migration test verification blocked).

---

## 3. Open `NEEDS_DECISION` & Protected Boundaries

- **`[D-001]` (`NEEDS_DECISION`):** Run `.github/workflows/native.yml` (GitHub Actions `ubuntu-latest` / JDK 17 / Android SDK 36) or an external `>= 8 GiB` host to execute full `:app:testDebugUnitTest :app:lintDebug :app:assembleDebug` and verify APK output.
- **`[D-004]` (`NEEDS_DECISION`):** Tier-2 per-plugin storage ceiling above `65,536` bytes and whether `plugin.localAiAssist` will ever be permitted (`UNAVAILABLE_NEEDS_DECISION`).
- **`[D-005]` (`NEEDS_DECISION`):** Canonical 4th tab (`Growth` vs `Systems`), Home section hierarchy, Time Blocking mode/Quick Add layout, and Insights 4 vs 5 radar axes across `UI_PARITY_LEDGER.md`.
- **`[D-006]` (`NEEDS_DECISION`):** OS ringtone assignment module and specific wearable/watch target for Phase 6d–6e.
- **`OPEN-008` (`NEEDS_DECISION` / `DEFERRED`):** Dedicated relational schema (`v25 -> v26` or Room `v4 -> v5`) remains **unapproved and untouched**.
- **Protected Subsystems Unchanged:** Room `v4`, JSON `STORAGE_VERSION = 25`, all 7 alarm-lock files (`7/7` OK), and all `21/21` protected native files remain byte-identical to baseline.
