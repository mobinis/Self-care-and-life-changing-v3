# BLOOMQUEST — V5 IMPLEMENTATION, HARD-REMINDER, SECURITY & APK RELEASE COMMAND

Read the entire `BloomQuest_COMPLETE_Master_Specification_and_Execution_Prompt_v5.md` file. It is the single authoritative product, implementation, QA, continuity, security, and release specification. Do not read only the first page or only the new addendum.

**The previous preview failed to reflect earlier prompts. Treat every existing completion claim as unverified until you inspect the current connected repository, source code, and actual preview. This time, implement the code and verify the result.**

## 1. Recover the real current project

1. Inspect the live connected GitHub repository, branch, latest commit, working tree, package scripts, current app architecture, Android build modules, version, package ID, signing setup, and running preview.
2. Read the v5 master specification, repository checkpoint, canonical task ledger, and latest handoff.
3. Use the archived 2026-11-04 source-audit facts in the master file as leads only. The live repository is authoritative. Do not overwrite newer code with the old ZIP snapshot.
4. Identify the actual Android module that creates the app currently installed by the user. Do not accidentally build the unused duplicate Capacitor module or change the application ID.
5. Record the discrepancy report and a safe baseline. Then proceed into implementation; do not stop after writing the report.

## 2. Highest priority: make reminders actually work

Trace the active React reminder model, WebView entry point, native Android layer, scheduler, and persistence. Do not improve a dead/unused legacy reminder class and call the task complete.

Implement both modes:

- Normal: high-importance Android notification with sound/vibration and heads-up behavior when allowed.
- Hard/intrusive: user-configured time-specific alarm using native AlarmManager and a dedicated full-screen alarm Activity via a full-screen notification intent when Android permission and policy allow it. The alarm Activity must be visible over the lock screen where permitted, turn the screen on where supported, show clear Dismiss and Snooze actions, and use the selected alarm sound safely.

Add a global default reminder intensity for new reminders and per-reminder overrides. A user may choose Hard as the default for manually scheduled reminders. Keep passive adaptive nudges normal unless explicitly designated as hard and time-specific.

### Required Android integration

If the current project still uses a React WebView for the UI, connect the React reminder data to native scheduling through a narrow origin-restricted bridge. Prefer AndroidX WebKit `WebViewCompat.addWebMessageListener` with an exact `https://appassets.androidplatform.net` allowlist and runtime feature check. Do not expose a broad JavaScript interface to arbitrary origins/frames. Validate all incoming JSON, reminder IDs, time fields, actions, and mode values on the native side.

Use native Android scheduling—not JavaScript timers—as the durable background mechanism. Implement exact-alarm permission checks and fallback, notification permission handling, full-screen-intent eligibility checks, reboot/timezone/time-change/app-update reconciliation, unique immutable PendingIntents, cancellation of stale reminders, snooze, and reminder completion. Keep the normal notification path functional when any intrusive permission is denied.

**Do not request `SYSTEM_ALERT_WINDOW` to draw over every app.** Use Android's supported full-screen notification mechanism only for explicitly configured hard alarms. On Android 14+ check `NotificationManager.canUseFullScreenIntent()` and account for calling/alarm eligibility policy. Check exact-alarm access separately with `AlarmManager.canScheduleExactAlarms()`. Never claim that every device will show a full-screen screen-over-app alert; report OS/user/channel/DND/OEM restrictions honestly and provide a clear fallback.

## 3. Bug fixes, security, and performance

After the reminder path is truly connected, perform the complete v5 bug-fix, security, and performance work. Reproduce defects, fix root causes, add regression tests, and verify each task. In particular audit WebView origin/navigation/bridge security, Firebase user isolation, exported components, PendingIntents, app backup privacy, server CORS/static-file exposure, secrets/signing, dependency supply chain, and the release build configuration. Measure real performance hotspots before optimizing. Preserve existing features, data, relationships, themes, and offline behavior.

Do not perform destructive schema or signing changes without a safe rollback/authorization gate. Do not run `npm audit fix --force`, blind dependency upgrades, or mass refactors.

## 4. Work in chunks and maintain continuity

Create/update exactly one canonical `docs/BLOOMQUEST_IMPLEMENTATION_LEDGER.md` (or the repository's existing canonical ledger). Break work into stable task IDs. After EACH individual task is implemented and genuinely verified, immediately mark it `[x] DONE — VERIFIED`, write the changed files and evidence, save the checkpoint, and continue to the next incomplete task.

Use `[~] PARTIAL`, `[!] BLOCKED`, `[ ] NOT STARTED` truthfully. Continue across sessions/accounts as necessary. Every new session must read the ledger, verify the last completed task, and resume at the first incomplete task. Do not stop after the audit or after the first checkpoint if the session still has capacity.

## 5. Final integrated QA

After every implementation task is complete, rerun the integrated final test suite, type checks, lint, production web build, Android lint/build checks, persistence/restart/offline checks, security tests, performance checks, and critical user journeys. Test hard reminders on a real Android device: normal and hard modes; app foreground/background/swiped away; screen on/locked; another app foregrounded; denied/granted POST_NOTIFICATIONS, exact alarm and full-screen-intent access; channel muted; DND; snooze/dismiss; reboot; time/timezone change; recurrence. A browser preview or unit test does not prove native full-screen behavior.

Fix failures and rerun affected checks. Record exact commands, device/API level, permission states, results, and limitations. Do not invent evidence.

## 6. Build and deliver the APK — this task is explicitly authorized

The user has explicitly authorized the final APK build and uploads for this task.

- Build the actual Android module that produces the existing BloomQuest package.
- Preserve application ID and signing identity so an existing install can update. Do not generate/replace signing keys blindly. If the existing key is unavailable, state the exact install/update limitation instead of pretending.
- Build the production web assets and ensure the APK packages the latest assets.
- Increase versionCode correctly.
- Verify APK package/version, signing certificate, manifest permissions, asset freshness, `apksigner` signature, size, SHA-256, and actual install/launch where a device/emulator is available.
- Do not deliver a web ZIP or source ZIP as the APK.

Then upload the exact same verified APK to:
1. Catbox (primary).
2. At least two additional independent, free, reliable public file hosts.

Use official upload interfaces/APIs only. Verify each actual download URL, downloaded content type, file size, and byte-for-byte SHA-256 equality. All three links must point to identical APK bytes. Do not create paid accounts, request user passwords, or upload private material. If a host cannot be used, mark it BLOCKED and try another; never invent a mirror link.

## 7. Final response format

Return:
- Direct APK attachment/download.
- Package ID, version, build type, signing certificate fingerprint.
- APK size and SHA-256.
- Catbox link.
- Mirror 1 link and verification.
- Mirror 2 link and verification (or exact blocker if unavailable).
- Final tests and actual outcomes.
- Reminder permission behavior verified on device, including limitations.
- Security findings fixed and any remaining risks.
- Performance before/after evidence.
- Canonical ledger path and whether every task is genuinely verified.

**Start with the live connected repository and running preview. Make real code changes. The deliverable is a working application and a verified installable APK—not another plan, mockup, or claim of completion.**
