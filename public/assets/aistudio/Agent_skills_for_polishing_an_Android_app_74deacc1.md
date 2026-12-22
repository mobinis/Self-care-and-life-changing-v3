# Agent skills for polishing an Android app

**Downloaded:** 2026-12-17. This bundle contains 12 original `SKILL.md` files from four public GitHub repositories, the applicable repository license files, and a SHA-256 download manifest. Each skill page and raw Markdown URL was checked before download.

“Sure-fire” here means the skill gives concrete steps, commands, test guidance, or review criteria. It does not mean the skill can guarantee a bug-free, attractive, accessible, or secure app.

## Recommended daily-driver app sequence

Start with the seven core skills below. They cover repeatable device inspection, regression tests, the most common system-window polish, accessibility checks, code cleanup, and a bounded security review.

1. **Inspect the app on a device or emulator** with [Android CLI](android/skills/devtools/android-cli/SKILL.md). Pick a few important user journeys and write down what should happen at each step. The skill can inspect screens and UI elements and report journey pass/fail results. It is not a design critic or a general-purpose automatic bug fixer. [1]
2. **Create a small safety net** with [Android testing strategy and setup](android/skills/testing/testing-setup/SKILL.md) and [Compose UI testing patterns](chrisbanes/skills/skills/compose-ui-testing-patterns/SKILL.md). Keep the project’s existing test stack where possible. Test important behavior, visible states, and a few end-to-end journeys rather than trying to test everything at once. [2] [7]
3. **Fix system UI rough edges** with [Edge-to-edge Compose UI](android/skills/system/edge-to-edge/SKILL.md). Check status/navigation bar contrast, content hidden under bars, bottom controls, and keyboard behavior. Avoid applying duplicate inset padding. [4]
4. **Add accessibility regression checks** with [Enable Compose accessibility checks](skydoves/android-testing-skills/compose/debug/enabling-accessibility-checks/SKILL.md). Pair automated checks with meaningful semantics and actual-device review. Automated checks do not establish full accessibility. [10]
5. **Remove needless complexity** with [Simplify changed code](chrisbanes/skills/skills/simplify-changes/SKILL.md). Start in report-only mode; authorize edits deliberately and rerun focused tests after edits. [6]
6. **Review production risks** with [Android security audit](liuyi0808/android-review/skills/security-audit/SKILL.md), especially if the app handles accounts, personal data, payments, location, or network credentials. Treat it as a checklist, not a security certification. [12]

For each journey, also check the empty, loading, success, error, and offline states that actually apply. Test on target Android versions and screen sizes. Try font scaling, dark theme, keyboard use, back navigation, rotation/resizing, and permission denial where relevant. Keep the checklist short enough to rerun after changes.

## All 12 downloads

| Priority | Skill | What it is best for | Constraints to check | Bundled Markdown |
|---|---|---|---|---|
| Core | Android CLI | Inspect installed apps, screenshots, UI hierarchy, and explicit interaction journeys; examine build artifacts and Compose previews. [1] | Requires its Android CLI and SDK setup; running app journeys requires a device/emulator. | [SKILL.md](android/skills/devtools/android-cli/SKILL.md) |
| Core | Android testing strategy and setup | Audit and configure a suitable mix of unit, UI, screenshot, database, and end-to-end tests. [2] | Android project/Gradle access; device tests need an emulator or device; check AGP and dependency compatibility before adopting setup suggestions. | [SKILL.md](android/skills/testing/testing-setup/SKILL.md) |
| Core | Compose UI testing patterns | Choose the smallest useful test type and test Compose behavior, semantics, interaction states, and screenshots. [7] | Compose-specific; screenshot tests need controlled data/time/animation; OS and process boundaries need device-level tests. | [SKILL.md](chrisbanes/skills/skills/compose-ui-testing-patterns/SKILL.md) |
| Core | Edge-to-edge Compose UI | Fix content/inset, system bar, FAB/list, and keyboard issues in Compose. [4] | Requires Compose and target SDK 35 or later; verify on relevant devices and navigation modes. | [SKILL.md](android/skills/system/edge-to-edge/SKILL.md) |
| Core | Enable Compose accessibility checks | Add accessibility-validator checks to Compose tests and understand their limits. [10] | Requires API 34+ for meaningful validator runs; Robolectric results are inconclusive. | [SKILL.md](skydoves/android-testing-skills/compose/debug/enabling-accessibility-checks/SKILL.md) |
| Core | Simplify changed code | Review a focused diff for needless complexity, wasted work, and abstractions; keep behavior stable. [6] | Report-only unless edits are authorized; run focused tests after edits. | [SKILL.md](chrisbanes/skills/skills/simplify-changes/SKILL.md) |
| Core | Android security audit (OWASP MASVS) | Organize a security review of sensitive storage, crypto, auth, networking, platform, code, resilience, and privacy risks. [12] | Checklist guidance, not a full assessment or proof of compliance; validate recommendations against the app and threat model. | [SKILL.md](liuyi0808/android-review/skills/security-audit/SKILL.md) |
| Situational | Adaptive Compose UI | Improve layouts and state handling for tablets, foldables, resizable windows, and desktop-like form factors. [3] | Requires Compose and Jetpack Navigation 3; not for Views/Fragments or older navigation without adaptation. | [SKILL.md](android/skills/jetpack-compose/adaptive/SKILL.md) |
| Situational | Capture Compose preview screenshots in CI | Create a browsable, device-rendered inventory of Compose previews. [11] | Uses HotSwan plus an emulator/device; a screenshot catalog is not pixel-diff visual regression testing. | [SKILL.md](skydoves/android-testing-skills/compose/preview/capturing-preview-screenshots-in-ci/SKILL.md) |
| Situational | Compose focus navigation | Improve and test keyboard, D-pad, remote, TV, or desktop focus movement. [8] | Compose-specific; useful when these input methods matter. | [SKILL.md](chrisbanes/skills/skills/compose-focus-navigation/SKILL.md) |
| Situational | Compose component API design | Make reusable Compose components easier to place and customize without hidden behavior. [9] | Useful when component APIs/design-system code are in scope, not as a complete app visual-style guide. | [SKILL.md](chrisbanes/skills/skills/compose-component-design/SKILL.md) |
| Situational | R8 configuration analyzer | Inspect release shrinking and keep rules and investigate app-size configuration. [5] | Targeted R8 analysis, not a general Gradle debugger or runtime performance profiler; check AGP-specific instructions. | [SKILL.md](android/skills/performance/r8-analyzer/SKILL.md) |

## Choosing for non-Compose apps

The Compose-specific skills are marked above. For a Views/Fragments app, begin with Android CLI, Android testing strategy, Simplify changed code, and the security audit. Use the Compose skills only if the relevant screen or module actually uses Compose. Confirm the project's Android Gradle Plugin, Kotlin, Compose, SDK, and test-library versions before an agent changes dependencies or build files.

## Using these files with a coding agent

Copy only the relevant skill folders into the skill directory supported by your coding-agent product. Skill discovery and folder conventions vary by agent. Ask the agent to read the skill before it edits, name the exact screens or user journeys in scope, and require it to show the proposed plan and test results. Keep edits in small batches and rerun the journeys after each batch.

This bundle contains the requested Markdown skill files and repository license texts. Some skills link to additional references, scripts, or repository files that are not included here; fetch the full source repository when a skill’s instructions depend on those extras. The downloaded originals are kept unmodified. `download-manifest.json` records the source URL, HTTP status, byte count, and SHA-256 for every downloaded skill and license file.

## Sources

[1]: https://github.com/android/skills/blob/main/devtools/android-cli/SKILL.md "Android CLI skill"
[2]: https://github.com/android/skills/blob/main/testing/testing-setup/SKILL.md "Android testing strategy and setup"
[3]: https://github.com/android/skills/blob/main/jetpack-compose/adaptive/SKILL.md "Adaptive Compose UI skill"
[4]: https://github.com/android/skills/blob/main/system/edge-to-edge/SKILL.md "Edge-to-edge Compose UI skill"
[5]: https://github.com/android/skills/blob/main/performance/r8-analyzer/SKILL.md "R8 configuration analyzer skill"
[6]: https://github.com/chrisbanes/skills/blob/main/skills/simplify-changes/SKILL.md "Simplify changed code skill"
[7]: https://github.com/chrisbanes/skills/blob/main/skills/compose-ui-testing-patterns/SKILL.md "Compose UI testing patterns skill"
[8]: https://github.com/chrisbanes/skills/blob/main/skills/compose-focus-navigation/SKILL.md "Compose focus navigation skill"
[9]: https://github.com/chrisbanes/skills/blob/main/skills/compose-component-design/SKILL.md "Compose component API design skill"
[10]: https://github.com/skydoves/android-testing-skills/blob/main/compose/debug/enabling-accessibility-checks/SKILL.md "Enable Compose accessibility checks skill"
[11]: https://github.com/skydoves/android-testing-skills/blob/main/compose/preview/capturing-preview-screenshots-in-ci/SKILL.md "Capture Compose preview screenshots in CI skill"
[12]: https://github.com/liuyi0808/android-review/blob/main/skills/security-audit/SKILL.md "Android security audit skill"
