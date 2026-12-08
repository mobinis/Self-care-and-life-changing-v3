# AI Test Evidence — BloomQuest / Cairn

Last Audited: 2026-12-08 (Honest Truth Baseline Before Step 4 Resumption)

---

## 1. Environment Reality (Observed `2026-12-08`)

- **Host OS & Node:** Linux container, Node / `npm`, `node_modules/` installed, Vite dev server verified serving `HTTP/1.1 200 OK` on `http://127.0.0.1:3000`. `.git` is absent inside `/app/applet`.
- **Java / Android Toolchain (`NEEDS_REINSTALL` after container restart):**
  - `/opt/android-sdk` and `/usr/lib/jvm`: currently **absent** in this fresh container and scheduled to be reinstalled in Step 7 (or before final Kotlin verification).
  - `native/app/build/outputs/apk/debug/app-debug.apk`: **must be rebuilt** after Steps 4–6 UI rewrites complete.

---

## 2. Verified Checks Prior to Step 4

| Command / Check | Scope | Result | Currency |
|---|---|---|---|
| `curl -fsSI http://127.0.0.1:3000` | Web Preview Vite dev server | `HTTP/1.1 200 OK` | Current (`2026-12-08`) |
| `compileDebugKotlin` (Gradle + JDK 17 + SDK 36) | Steps 1–3 (`ui/theme/*`, `CairnDesignKit.kt`, `CairnIcons.kt`, `AppShellChrome.kt`, `GlobalModals.kt`, `PinLockScreen.kt`, `MainActivity.kt`) | `BUILD SUCCESSFUL` | Prior container (re-verified in Step 7) |
| `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug` | Full native suite & APK after Steps 4–6 | `PENDING` (runs after Step 6 edits + SDK reinstall) | Scheduled Step 7 |
| `npm run verify:alarm-lock` | 7 protected alarm/bridge/media files | Must be re-verified at Step 7 closeout | Scheduled Step 7 |

---

## 3. Continuous Evidence Logging Policy

Every completed step (`Step 4`, `Step 5`, `Step 6`, `Step 7`) appends exact verified build, contract check, test, lint, and APK verification results here and in `AI_CURRENT_STATE.md` / `AI_SESSION_LOGS/`.
