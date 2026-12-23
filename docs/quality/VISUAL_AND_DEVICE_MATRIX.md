# Cairn Visual Regression, Accessibility & Device/OS Matrix

> Derived from live repository configuration:
> - `native/app/build.gradle.kts`: `applicationId = "io.github.mobinis.cairn"`, `minSdk = 26`, `targetSdk = 36`, `compileSdk = 36`, `versionName = "3.6.0"`, `versionCode = 37`.
> - `.github/workflows/cairn-qa-emulator.yml`: API `35` (primary exploration + instrumentation), API `34` (matrix), API `26` (`minSdk` matrix).

## 1. Required Viewport & Device Profiles

| Profile ID | Width × Height (dp) | Density | Category | Android Execution | Web Companion Audit |
|---|---:|---:|---|---|---|
| `phone_narrow_360` | `360 × 800` | `320–420 dpi` | Narrow Android phone | `wm size` sweep inside `emulator-app-exploration` (`wm size reset` on exit) | Live Playwright `360×800` |
| `phone_common_390` | `390 × 844` | `420 dpi` | Common phone | CI AVD `pixel_6` baseline (`412dp`) + `wm size 1080x2340` | Live Playwright `390×844` |
| `phone_large_412` | `412 × 915` | `420 dpi` | Large phone | CI AVD `pixel_6` native | Live Playwright `430×932` |
| `tablet_expanded_840` | `840 × 1280` / `1280 × 800` | `240–320 dpi` | Tablet / expanded | `wm size` sweep inside `emulator-app-exploration` (`wm size reset` on exit) | Live Playwright `1280×800` |

## 2. State & Appearance Conditions

Every route is evaluated under the following conditions where supported by the runtime:
- **Theme:** Light & Dark (`cmd uimode night no/yes` on Android; theme toggle on Web).
- **Font scale:** Default (`1.0`) and Large (`2.0`) (`settings put system font_scale 2.0` on Android; verified in Robolectric `AccessibilityAndScaleComplianceTest`).
- **Orientation:** Portrait (`0`) and Landscape (`1`, `3`).
- **Keyboard visible on forms:** Focused text inputs checked for IME obstruction in state-aware exploration and instrumentation tests.
- **Data shapes:** Empty, populated, and long user-provided/localized strings.
- **Lifecycle:** Lock/recreate, low-memory trim, `am kill` process death, share intents, file picker safety, runtime & alarm permissions.

## 3. Android OS / API Matrix

| API Level | Role | Source | Local Sandbox Status |
|---|---|---|---|
| **API 26** (Android 8.0) | `minSdk` floor | `build.gradle.kts` (`minSdk = 26`) + `instrumentation-matrix` | **BLOCKED** (no JDK 17 / SDK / `adb` / KVM) |
| **API 34** (Android 14) | Representative modern + ATF | `instrumentation-matrix` | **BLOCKED** (no JDK 17 / SDK / `adb` / KVM) |
| **API 35** (Android 15) | Primary CI emulator & exploration | `instrumentation-smoke` + `emulator-app-exploration` | **BLOCKED** (no JDK 17 / SDK / `adb` / KVM) |
| **API 36** (Android 16) | `compileSdk` / `targetSdk` | `build.gradle.kts` | **BLOCKED** — CI emulator system image not yet pinned in `cairn-qa-emulator.yml` (reported honestly as unsupported gap) |

## 4. Visual Baseline Governance

- Baselines live under `scripts/quality/visual_baselines/` indexed by `manifest.json` (`app_version`, `device_profile`, `route`, `theme`, `font_scale`, `sha256`, `approved_by`, `approved_at`).
- **`auto_approve` is strictly `false`.** A changed screenshot is NEVER automatically approved when a test runs.
- Pixel diffs alone never fail a run when rendering noise (AA, font hinting, status-bar clock) is expected and layout/bounds/semantic checks pass; diffs mark `needs_review` with screenshot, bounds, and diff ratio.
- Explicit human review is required to run `--update-baseline --approve-reviewer "<name>"`.

## 5. Honest Separation of Findings & Non-Completeness Disclosure

- App defects (`app_defect`) are strictly separated from test-harness bugs (`test_harness_defect`), emulator/OS infrastructure noise (`infra_failure`, e.g., recovered Pixel Launcher ANR or OS permission modal), and inconclusive signals (`inconclusive`).
- Recovered external OS dialogs are logged to `chaos-infra-recovered.txt` as infrastructure warnings — never silently ignored.
- **This matrix exposes coverage gaps and NEVER claims "all bugs found."** Physical OEM Doze/battery killers, hardware biometrics, microphone capture, and real third-party app share-sheet targets remain manual physical-device checks.
