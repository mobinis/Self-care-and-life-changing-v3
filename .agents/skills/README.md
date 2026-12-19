# Android Agent Skills Registry

This directory stores the 12 Android engineering skills and 4 upstream repository license files extracted verbatim from `ANDROID_AGENT_SKILLS_PACK.md` (downloaded 2026-12-17). All files are tracked in git and wired into the repository workflow through root [`AGENTS.md`](../../AGENTS.md) and [`.github/pull_request_template.md`](../../.github/pull_request_template.md).

## Core Skills (Common Gate & UI Baseline)

| Skill | File | Scope & Cairn Stack Notes |
|---|---|---|
| Simplify changed code | [`chrisbanes/skills/skills/simplify-changes/SKILL.md`](chrisbanes/skills/skills/simplify-changes/SKILL.md) | **Every change.** Reviews changed diff for helper reuse, simpler logic, wasted work, and abstractions. Report-only unless edits are authorized; rerun focused tests after edits. |
| Android CLI | [`android/skills/devtools/android-cli/SKILL.md`](android/skills/devtools/android-cli/SKILL.md) | **Every change with device/emulator access.** Inspect installed `io.github.mobinis.cairn` UI hierarchy, screenshots, build artifacts, Compose previews, and explicit user journeys. |
| Android security audit (OWASP MASVS) | [`liuyi0808/android-review/skills/security-audit/SKILL.md`](liuyi0808/android-review/skills/security-audit/SKILL.md) | **Triggered by risk.** Full checklist for accounts, personal data, Room/DataStore/backup storage, crypto/Keystore/PIN/biometrics, networking, permissions, WebViews, exported components, or release security. |
| Android testing strategy and setup | [`android/skills/testing/testing-setup/SKILL.md`](android/skills/testing/testing-setup/SKILL.md) | **Test additions & audits.** Respect Cairn's existing stack (JUnit 4, `kotlinx-coroutines-test`, Room testing, Robolectric 4.14.1, AndroidX Test); check AGP 8.7.3 / Kotlin 2.0.21 compatibility before changing build files. |
| Compose UI testing patterns | [`chrisbanes/skills/skills/compose-ui-testing-patterns/SKILL.md`](chrisbanes/skills/skills/compose-ui-testing-patterns/SKILL.md) | **Compose UI changes only.** Smallest useful test type, semantics assertions, interaction states, and controlled screenshot/state testing. |
| Edge-to-edge Compose UI | [`android/skills/system/edge-to-edge/SKILL.md`](android/skills/system/edge-to-edge/SKILL.md) | **Compose UI changes only.** Cairn targets `targetSdk = 36` (`>= 35`), so inset handling, system bar contrast, bottom bars/FABs, and IME behavior apply directly. |
| Enable Compose accessibility checks | [`skydoves/android-testing-skills/compose/debug/enabling-accessibility-checks/SKILL.md`](skydoves/android-testing-skills/compose/debug/enabling-accessibility-checks/SKILL.md) | **Compose UI / a11y changes only.** Meaningful ATF validator runs require API 34+ on a real device/emulator; Robolectric results are inconclusive. |

## Situational Skills (Apply Only When Relevant)

| Skill | File | When to Apply & Caveats |
|---|---|---|
| Adaptive Compose UI | [`android/skills/jetpack-compose/adaptive/SKILL.md`](android/skills/jetpack-compose/adaptive/SKILL.md) | Multi-window, tablet, foldable, or resizable-screen work. **Caveat:** Skill assumes Jetpack Navigation 3; Cairn currently uses `androidx.navigation:navigation-compose` (`2.8.4`), so adapt navigation patterns rather than swapping navigation libraries casually. |
| Compose focus navigation | [`chrisbanes/skills/skills/compose-focus-navigation/SKILL.md`](chrisbanes/skills/skills/compose-focus-navigation/SKILL.md) | Hardware keyboard, Tab/arrow, D-pad, or desktop focus traversal work in Compose. |
| Compose component API design | [`chrisbanes/skills/skills/compose-component-design/SKILL.md`](chrisbanes/skills/skills/compose-component-design/SKILL.md) | Creating or refactoring reusable Compose design-system components (`Modifier` ordering, slot APIs, state hoisting). |
| Capture Compose preview screenshots in CI | [`skydoves/android-testing-skills/compose/preview/capturing-preview-screenshots-in-ci/SKILL.md`](skydoves/android-testing-skills/compose/preview/capturing-preview-screenshots-in-ci/SKILL.md) | Building a CI preview catalog using HotSwan + emulator/device. Note: a browsable catalog is not pixel-diff visual regression testing. |
| R8 configuration analyzer | [`android/skills/performance/r8-analyzer/SKILL.md`](android/skills/performance/r8-analyzer/SKILL.md) | Inspecting release shrinking, ProGuard/R8 keep rules, or release APK size (`isMinifyEnabled = true`, `isShrinkResources = true` in `native/app/build.gradle.kts`). |

## Cairn Project Skills (Native App Domain & Architecture)

| Skill | File | Scope & Cairn Stack Notes |
|---|---|---|
| Coroutines & StateFlow safety | [`cairn/coroutines-stateflow-safety/SKILL.md`](cairn/coroutines-stateflow-safety/SKILL.md) | **State, Room & Crypto changes.** Prevents companion-store hydration races, side-effects inside `updateState`, optimistic proposal updates, Keystore fallback leaks, and audio thread leaks. |
| Compose performance & stability | [`cairn/compose-performance-stability/SKILL.md`](cairn/compose-performance-stability/SKILL.md) | **Compose screen/layout changes.** Enforces Ink & Ember token discipline, edge-to-edge/IME inset order, flat scroll hierarchies, 48dp hitboxes, and reduced-motion `snap()`. |
| Mobile AI agent harness | [`cairn/mobile-ai-agent-harness/SKILL.md`](cairn/mobile-ai-agent-harness/SKILL.md) | **AI hub & whole-app control changes.** Direct Gemini/OpenAI/Anthropic/local transport, `Freefall`/`OpenSky`/`Spacedive` autonomy modes, encrypted BYOK key vault, transactional undo, and hard-alarm boundaries. |
| Defensive security & bug hunt | [`cairn/defensive-security-bug-hunt/SKILL.md`](cairn/defensive-security-bug-hunt/SKILL.md) | **Audits, bug hunts & hardening passes.** Strictly defensive OWASP MASVS v2.0 + Android URI/archive/URL/alarm-race + React state/storage/XSS checklist tailored to Cairn. |

## Upstream Licenses & Companion Files

- [`android/skills/LICENSE.txt`](android/skills/LICENSE.txt) — Apache License 2.0 (`android/skills`)
- [`chrisbanes/skills/LICENSE`](chrisbanes/skills/LICENSE) — Apache License 2.0 (`chrisbanes/skills`)
- [`liuyi0808/android-review/LICENSE`](liuyi0808/android-review/LICENSE) — MIT License (`liuyi0808/android-review`)
- [`skydoves/android-testing-skills/LICENSE`](skydoves/android-testing-skills/LICENSE) — Apache License 2.0 (`skydoves/android-testing-skills`)

> **Note on upstream companion files:** Only the `SKILL.md` files and license texts were included in `ANDROID_AGENT_SKILLS_PACK.md`. A few skills reference supplementary `references/` or `scripts/` files in their upstream GitHub repositories; fetch those from the upstream repository only when a task specifically requires them.
