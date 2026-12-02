# AI Blockers and Unknowns — BloomQuest / Cairn

Status: **Verified Blockers & Unknowns Ledger** (Updated 2026-12-02 — Native Android Feynman Recall Parity Recovered, Repaired & Code Complete / Uncompiled)  
Rule: Never convert `BLOCKED`, `UNKNOWN`, `REPORTED`, or `NEEDS DECISION` into `CONFIRMED` or `PASS`.

---

## 1. Environment & Toolchain Blockers (`BLOCKED`)

1. **JDK 17 & Android SDK 36 Absent Locally (`BLOCKED`):**
   - `JAVA_HOME`, `ANDROID_HOME`, and `ANDROID_SDK_ROOT` are unset; `java`, `javac`, `gradle`, `adb`, `apksigner`, and `keytool` are missing.
   - `native/gradlew` has mode `-rw-r--r--`.
   - Blocked checks: `./native/gradlew -p native testDebugUnitTest` (including `TimeBlockLifecycleParityTest.kt`, `TodayAndNavigationParityTest.kt`, and `FeynmanRecallParityTest.kt`), `lintDebug`, `assembleDebug`, `assembleRelease`, and live APK release signing.
2. **Zero Physical Devices, Emulators, or Android Instrumentation Tests (`BLOCKED`):**
   - `native/app/src/androidTest/` does not exist (`BLOCKED`).
   - All physical-phone checks (`C1–C18`, `GD1–GD20`, `AD1–AD20`, `PHONE_TEST_LIST.md` #1–#14), rotation/process-death device runs, Compose TalkBack runtime verification, Direct Boot pre-unlock alarms, Doze/DND behavior, OEM battery killing, and R8 release-APK runtime execution are `BLOCKED` (`needs phone test`).
3. **No `.git` Repository & Absent Prior `/tmp/` Archives in `/app/applet` (`CONFIRMED` Workspace Constraint):**
   - `git status` inside `/app/applet` fails (`fatal: not a git repository`).
   - Prior container `/tmp/` snapshots (`/tmp/repo-verify`, `/tmp/cairn-batch2-today-nav-2026-12-01.tar.gz`, `/tmp/cairn-batch1-timeblocking-2026-12-01.tar.gz`, `/tmp/cairn-clean-baseline-2026-12-01.tar.gz`) are **not present** in `/tmp/` in this container. Direct `git commit` inside `/app/applet` is unavailable; changes must be saved via AI Studio Sync or a separate clean clone.
4. **Permanent `.local-signing/` Keystore Currently Absent in `/app/applet` (`CONFIRMED` Blocker for Release APK Signing):**
   - `.local-signing/cairn-release.keystore` (`OPEN-001` Option B, cert SHA-256 `D9:15:9D:33:C6:C0:A6:3B:00:22:5B:5B:1C:78:40:CE:C4:41:C6:08:FA:DA:EA:B1:37:23:2F:9C:98:4C:E9:72`) is **not present** in `/app/applet` (`CONFIRMED` via `ls`) because `.local-signing/` is gitignored and did not travel through remote sync / container reset.
   - Under `AI_CORE_OPERATING_RULES.md` Rule 5 & Rule 9, **never silently generate a replacement keystore**; release APK signing requires restoring the permanent keystore from the owner's offline backup (plus JDK 17 + Android SDK 36).

---

## 2. Architectural & Parity Nuances (`CONFIRMED` / `DOCUMENTED-CONFLICT`)

5. **Dual-App Architecture (`src/` Web PWA vs `native/` Kotlin/Compose) Parity Status (`CONFIRMED`):**
   - Web (`src/`) completed Batch 1 (Time Blocking), Batch 2 (Today & Navigation), and Batch 3 (Feynman Recall).
   - Official Native Android (`native/`):
     - **Time Blocking (`domain/TimeBlockLifecycleEngine.kt`, `test/.../TimeBlockLifecycleParityTest.kt`, `SanctuaryViewModel.kt`, `TimeBlocking{Modals,ReviewAndWeek,Screen}.kt`):** **`CODE COMPLETE` (Uncompiled in Container — Gradle/JDK/SDK/device verification `BLOCKED`)**. Note: Works with existing `TimeBlockTask` Room v4 model and `tags` (`energy:light|medium|heavy`) without altering Room schema v4, `.scb` codecs, or `alarms/`.
     - **Today & Primary Navigation (`domain/TodayNavigationEngine.kt`, `test/.../TodayAndNavigationParityTest.kt`, `AppShellChrome.kt`, `GlobalModals.kt`, `MainActivity.kt`, `TodayScreen.kt`):** **`CODE COMPLETE` (Uncompiled in Container — Gradle/JDK/SDK/device verification `BLOCKED`)**. Note: Preserves Room v4, DataStore, alarms/Direct Boot, `.scb`, PIN, and all protected Time Blocking files.
     - **Feynman Recall (`domain/FeynmanEngine.kt`, `test/.../FeynmanRecallParityTest.kt`, `SanctuaryViewModel.kt`, `ui/screens/FeynmanRecallSection.kt`, `ui/screens/GrowthScreen.kt`):** **`CODE COMPLETE` (Uncompiled in Container — Gradle/JDK/SDK/device verification `BLOCKED`)**. Note: Uses existing `LearnedItem`, `LearnItem`, and `RecallAttempt` models cleanly without adding `isArchived` (`DEC-013`).
     - **Exact Next Step:** **`combined native Mind Map, Life Systems, and whole-app phone polish`**.
   - Additionally, persistent Web soft-archive `isArchived` remains **`DEFERRED`** (`DEC-013`).
6. **`bun.lock` Present Again on Disk (`CONFIRMED` Environment Delta vs `DEC-009`):**
   - Although `OPEN-004` / `DEC-009` established `npm` + `package-lock.json` as canonical, `bun.lock` (`103,268` B) currently exists on disk again (`f97a299` retained `bun.lock` upstream and container tooling updated it). Canonical installs & verification use `npm ci` / `npm test` (`package-lock.json`).
7. **RESOLVED — `tests/audit/expensive-device-reality-audit.test.ts` Passes `23/23` (`CONFIRMED`).**
8. **RESOLVED — `mirrors.json` vs Local APKs / Gofile (`CONFIRMED`):** `0` `.apk` binaries exist locally; `public/downloads/mirrors.json` matches disk reality.
9. **Missing `native/app/schemas/.../1.json` (`CONFIRMED` Schema Gap):** Room `2.json`, `3.json`, `4.json` exist; `1.json` is absent. Automated upgrade verification from Room `v1 -> v2 -> v4` is `BLOCKED` (`UNKNOWN` whether `v1` devices exist in the wild).
10. **Preserved Local `app/google-services.json` Nuance (`CONFIRMED` / Frozen with `app/`):** Local-only vs `f97a299`, applied by `app/build.gradle.kts:6`. Preserved while `:app` skeleton stays frozen (`OPEN-002`).

---

## 3. Reported-Only & Unknown Items (`REPORTED` / `UNKNOWN`)

- **`122/122` Native Unit Tests & `0` Lint Errors / `81` Warnings:** `REPORTED` in Build #36 docs; **`BLOCKED`** in this container without JDK 17 & Android SDK 36.
- **OpenSSL-Generated PKCS12 Keystore Gradle Verification:** Prior `OPEN-001` Option B keystore parsed cleanly under `openssl pkcs12`, **but** live `./native/gradlew -p native assembleRelease` and `apksigner verify` remain **`BLOCKED`** without JDK 17 + Android SDK 36 + keystore restoration.
