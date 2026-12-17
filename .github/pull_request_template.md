## Summary

<!-- Briefly describe what changed and why. -->

## Affected User Journeys & Verification

<!-- List every user journey affected by this change (including applicable empty, loading, error, offline, low-energy, dark-theme, font-scale, or back-navigation states) and how each was verified. -->

- **Journeys affected:**
  - [ ] _(list journey 1)_
- **Verification method:**
  - [ ] Verified on Android device/emulator via `android` CLI (`.agents/skills/android/skills/devtools/android-cli/SKILL.md`)
  - [ ] Verified via automated unit/Robolectric/Compose tests only (state why device verification could not run below)
  - [ ] Non-UI / docs / CI-only change (no runtime user journey affected)

## Skills Applied

### Common Gate (Required on Every Code Change)
- [ ] **Simplify changed code** (`.agents/skills/chrisbanes/skills/skills/simplify-changes/SKILL.md`) — reviewed changed diff (report-only or authorized cleanup edits + focused test rerun)
- [ ] **Formatter/linter, build, and focused tests** executed for changed code
- [ ] **Security-risk review** completed (brief review on every change; check full audit below if sensitive areas were touched)

### Specialized Skills (Check All Applied; Leave Unchecked If Not Relevant)
- [ ] **Android security audit (OWASP MASVS v2.0)** (`.agents/skills/liuyi0808/android-review/skills/security-audit/SKILL.md`) — _required for accounts, personal data, Room/DataStore/backup storage, crypto/Keystore/PIN/biometrics, networking, permissions, WebViews, exported components, or release security_
- [ ] **Android CLI** (`.agents/skills/android/skills/devtools/android-cli/SKILL.md`) — _device/emulator journey, layout, screenshot, or APK inspection_
- [ ] **Compose UI testing patterns** (`.agents/skills/chrisbanes/skills/skills/compose-ui-testing-patterns/SKILL.md`) — _Compose UI changes only_
- [ ] **Edge-to-edge Compose UI** (`.agents/skills/android/skills/system/edge-to-edge/SKILL.md`) — _Compose insets/bars/IME changes (`targetSdk = 36`)_
- [ ] **Enable Compose accessibility checks** (`.agents/skills/skydoves/android-testing-skills/compose/debug/enabling-accessibility-checks/SKILL.md`) — _Compose UI/a11y changes (requires API 34+ real device/emulator; Robolectric inconclusive)_
- [ ] **Android testing strategy and setup** (`.agents/skills/android/skills/testing/testing-setup/SKILL.md`) — _test harness/coverage setup changes_
- [ ] **Adaptive Compose UI** (`.agents/skills/android/skills/jetpack-compose/adaptive/SKILL.md`) — _tablet/foldable/resizable UI (note: Cairn uses Navigation Compose 2.8.4, not Navigation 3)_
- [ ] **Compose focus navigation** (`.agents/skills/chrisbanes/skills/skills/compose-focus-navigation/SKILL.md`) — _keyboard/D-pad/focus traversal changes_
- [ ] **Compose component API design** (`.agents/skills/chrisbanes/skills/skills/compose-component-design/SKILL.md`) — _reusable Compose component/design-system APIs_
- [ ] **Capture Compose preview screenshots in CI** (`.agents/skills/skydoves/android-testing-skills/compose/preview/capturing-preview-screenshots-in-ci/SKILL.md`) — _HotSwan preview catalog changes_
- [ ] **R8 configuration analyzer** (`.agents/skills/android/skills/performance/r8-analyzer/SKILL.md`) — _release shrinking, keep rules, or APK size changes_

## Commands & Tests Run

<!-- Record exact commands executed and their pass/fail status. -->

```text
# Example:
# cd native && ./gradlew :app:testDebugUnitTest --tests "com.selfcarehero.nativeapp.UnifiedAgendaAndHorizonEngineTest" --no-daemon -> PASS
# cd native && ./gradlew :app:lintDebug -Pandroid.lint.checkTestSources=false --no-daemon -> PASS
# cd native && ./gradlew :app:assembleDebug --no-daemon -> PASS
```

## Security-Risk Review Notes

- **Scope:** Brief review / Full OWASP MASVS audit
- **Sensitive surfaces touched:** None / _(storage, crypto, biometrics/PIN, backups, network, permissions, manifest/exported components, release config)_
- **Findings & mitigations:** _(none, or summary of findings resolved)_

## Blocked or Unrun Checks

<!-- Never silently skip a relevant check. List any check that could not run (e.g., no emulator/device for Android CLI or API 34+ accessibility checks, container RAM limit for Gradle, release signing secrets absent) and the exact reason. -->

- _None (or explain exact blocker)_
