# Cairn Stabilization & Verification Handoff

Repository: `mobinis/Self-care-and-life-changing-v3`
Base branch: `main`
Base commit inspected: `3e0967809fdefc5c792ba77738ad30271c831b82`
Target identity: **Cairn** — preserve current Android application ID `io.github.mobinis.cairn` and namespace unless a separately approved migration is planned.

## Confirmed source fixes

Apply `cairn-compile-fixes.patch` first. It corrects the confirmed compile errors from the 2026-12-19 Android Actions log:

1. `DateTimeUtils.daysAgoDateFrom` does not exist; use `DateTimeUtils.addDays(todayStr, -6)`.
2. `CircadianSleepEngine.computeWindows` does not exist; use `computeCircadianWindows` and pass the user's actual `CircadianConfig` fields.
3. `MultiAxisRadarData` exposes `dimensions`, not `size`.
4. The learning library's sample-removal controls reference three booleans that were never declared. Derive them from the existing seeded-sample predicates; do not invent new sample IDs or delete user-created resources.

Do not alter product identity or erase existing data to make compilation pass.

## GitHub Actions repair

Inspect `.github/workflows/native.yml`.

Current issue: `Build Debug APK` runs before unit tests and lint. If Kotlin main-source compilation fails, unit tests and lint are skipped, hiding additional failures.

Reorder the existing steps so the normal pipeline is:

1. Checkout and SDK/JDK setup.
2. Kotlin syntax / duplicate-source preflight.
3. `./gradlew :app:testDebugUnitTest --no-daemon --max-workers=1 --console=plain --stacktrace`
4. `./gradlew :app:lintDebug -Pandroid.lint.checkTestSources=false --no-daemon --max-workers=1 --console=plain --stacktrace`
5. `./gradlew :app:assembleDebug --no-daemon --max-workers=1 --console=plain --stacktrace`
6. Verify package ID, version, signature, zip alignment, Room schema asset and absence of legacy WebView payload.
7. Upload the APK and SHA-256 as workflow artifacts.
8. Generate the QA report from the actual JUnit XML and lint XML.
9. Upload full build/test/lint logs and reports on every failure.

Keep the existing explicit opt-in for Gofile upload. Do not silently publish an APK to an external file host. Do not allow a "skip tests" build to be described as a verified build.

Preserve least-privilege GitHub token permissions where possible. If release publishing requires `contents: write`, isolate that permission to a release/publish job rather than granting it to every verification step.

The repository's separate `.github/workflows/repo-checks.yml` is a static skill/repository check; it is not a substitute for Android compilation, unit tests, lint, or APK verification.

## Test and feature verification gates

### D-10 — Home

- Verify Now, Agenda, Pulse and Hubs tabs render and switch correctly.
- Verify tab selection survives recomposition and configuration changes.
- Verify Agenda actions still open/edit/complete/split blocks without losing notes, timestamps, reminders or planned-vs-actual data.
- Verify Home quick add, route navigation, status counts and empty states.
- Add source-contract tests for the four tab labels and all four rendering branches.
- Add Compose UI tests if the current test infrastructure supports them; do not claim source-string tests prove visual behavior.

### D-11 — AI harness

- Verify OpenRouter PKCE verifier/challenge, callback validation, code exchange, cancellation and redacted errors.
- Verify OAuth key storage uses the encrypted vault and never logs or displays secrets.
- Verify OpenCode URL validation, redirect blocking, bounded responses, health probe, session ID validation and authentication.
- Verify MCP initialize/tools/list/tools/call, malformed JSON rejection, tool argument validation and approval gates.
- Verify high-risk, destructive, private-data and hard-alarm operations remain blocked pending explicit approval.
- Verify offline deterministic mode works without a network request.
- Verify cancellation really stops active requests and does not leave the UI busy.
- Exercise the actual Ai Hub UI: Agent, Squads, Connect and MCP Tools tabs; browser OAuth return path; error/retry/disconnect states.

Existing tests already cover several of these domain contracts. Extend rather than duplicate them.

### Preservation matrix

Compare the current code against `docs/quality/WHOLE_APP_AUDIT_AND_FIX_HANDOFF_2026-12-16.md`, `docs/redesign/IMPLEMENTATION_STATUS.md`, `docs/redesign/TEST_AND_VERIFICATION_LOG.md`, and the established product requirements.

Explicitly preserve:

- Today, tasks, archive, notes, timestamps, tags, due dates and quick add.
- Time Blocking as a first-class chronological timeline; planned vs actual; split sub-blocks; mandatory block-end reminders; hard-alarm options; unplanned-time logging; Journal linkage.
- Goals, milestones, multi-year plans, relationships and compounding metrics.
- Learning roadmap, prerequisites, nested skills, progress stages and reusable tags.
- Growth Lab and all existing fourteen growth domains.
- Things I Want To Do as a separate experience/wishlist, with conversion to tasks/goals.
- Workout timers and tracking.
- Reading, screen-time categories, good-deed tracking, heatmaps and analytics.
- Reminders, quiet hours, snooze, reboot restoration, notification permissions and Android background limitations.
- Journal privacy, PIN/biometric gates, encrypted backups and restore.
- Plugins, visual editor, offline AI, optional online AI and privacy indicators.
- Light/dark themes, accessibility, reduced motion and lower-resource alternatives to expensive visualizations.

No feature is considered preserved merely because its source file still exists. Verify the user flow and persisted data contract.

### Security and data integrity

- Keep vault decryption failures fail-closed; never replace unreadable user data with seed data.
- Keep Android Keystore encryption fail-closed on real Android devices.
- Verify legacy plaintext migration is one-time, atomic, recoverable and purges plaintext only after encrypted persistence succeeds.
- Verify backup restore, schema migrations, interrupted writes and factory reset.
- Recheck SSRF allowlists, IPv4/IPv6 alternate forms, redirect blocking, TLS validation, response-size bounds and secret redaction.
- Recheck plugin capability isolation and agent HITL approval.
- Do not edit any approval-gated/protected file without reviewing its current protection policy and preserving recovery paths.

Note: the inspected current source already appears to have corrected the earlier silent-vault-reset and Android Keystore plaintext-fallback behaviors. Reconcile the older audit document with current source and tests instead of blindly reapplying old fixes.

### Performance

- Profile recomposition and allocations on Home, Growth, Time Blocking and AI Hub.
- Confirm expensive projections are scoped to active tabs.
- Confirm infinite animations stop when idle and honor reduced motion.
- Check list keys, lazy list behavior, large histories, image loading and Room/Flow collection.
- Measure cold start, screen transitions, memory and battery on a representative lower/mid-range Android device.
- Avoid replacing one heavy visualization with another heavy visualization.

## Required CI evidence before calling complete

- `:app:compileDebugKotlin` passes.
- `:app:compileDebugUnitTestKotlin` passes.
- `:app:testDebugUnitTest` passes with zero failed tests.
- `:app:lintDebug` passes.
- `:app:assembleDebug` passes.
- APK metadata/signature/zipalign/Room schema checks pass.
- QA report reconciles discovered tests with the catalogue and does not merely pass because a minimum test count was lowered.
- D-10 and D-11 tests pass.
- Existing feature-preservation regression suite passes.
- No unresolved high/critical security or data-integrity findings.

## Physical-device verification

A GitHub-hosted build runner cannot verify the user's actual phone. Emulator tests are useful but must be reported separately from physical-device verification.

Use the user's physical Android device for:
- Fresh install and update/install-over-existing decision.
- Launch, navigation, process death and relaunch.
- Existing-data migration and backup/restore.
- Alarm/reminder delivery with screen on, screen off, app backgrounded and after reboot.
- Exact-alarm and notification permission denial/regrant.
- Hard alarm visibility, sound, snooze and stop behavior.
- Time-block timer recovery and sub-block reminders.
- Home/Growth/AI Hub layout, touch targets, keyboard/IME and scrolling.
- OAuth browser round-trip and external OpenCode bridge connectivity.
- Reduced-motion and low-memory behavior.

Record device model, Android version, build SHA, APK SHA-256, permission state, test steps, observed result and any crash/logcat output. Do not mark physical-device tests passed without this evidence.

## Completion rule

Do not mark the redesign complete until every required CI gate passes, D-10 and D-11 are exercised, preservation checks pass, critical security/data-integrity issues are closed, and physical-device verification is documented. Anything blocked by missing hardware or credentials must remain explicitly `BLOCKED` or `NOT VERIFIED`.
