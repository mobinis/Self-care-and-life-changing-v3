# BLOOMQUEST — COMPLETE MASTER SPECIFICATION & EXECUTION PROMPT

# BLOOMQUEST — V5 GOVERNING ADDENDUM

**Unified master specification version:** v5  
**New work:** invasive/hard reminders that work over other apps where Android allows; bug-fix sweep; security hardening; performance optimization; integrated final QA; installable APK release and verified mirrors.  
**This addendum is authoritative for the current task.** It supplements all earlier approved requirements in this file and the carried-forward Today/Reminder/Visual QA specification appended below. Where wording conflicts, apply the more specific v5 rule and preserve the stricter data-safety rule.

## V5.0 — Current user authorization and delivery goal

For this task, the user has explicitly authorized implementation, final Android APK compilation, verification, and upload of the final APK to Catbox plus at least two additional independent public file-host mirrors. This authorization remains in force across continuation sessions for this same task.

The requested final delivery is:

1. One directly downloadable, verified Android APK.
2. One Catbox download link.
3. At least two additional independent mirror links from reliable file-hosting services.
4. A direct link to the same APK from each host, with identical file size and SHA-256.
5. A short release report containing package ID, version, build type, signing-certificate fingerprint, APK size, SHA-256, test/build results, and any unverified limitations.

Do not fabricate an APK, host URL, upload status, test result, signing identity, or checksum. Only provide links after the actual APK has been uploaded and each link has been checked. If a host is unavailable or blocked, report that specific blocker and continue with any remaining permitted hosts. Do not substitute a web/PWA ZIP for an APK.

Do not upload source archives, private keys, user databases, logs containing personal data, Firebase service-account files, recovery keys, or other secrets. Upload only the final distributable APK and, if useful, its non-sensitive SHA-256 text file.

## V5.1 — Priority 1: Reminder system must genuinely interrupt when configured

The reminder feature must be connected to the active application, not merely implemented in an unused Kotlin class or browser-only timer.

### A. User-facing reminder modes

Implement a clear reminder-intensity control with:

- **Normal reminder:** prominent Android high-importance notification with sound/vibration and heads-up presentation when notification channel, device, and user settings permit.
- **Hard / intrusive alarm:** an explicit, user-selected, alarm-style reminder intended to demand immediate attention. On eligible and permitted Android versions, use an Android full-screen notification intent to display a dedicated alarm activity over the lock screen. When the device is unlocked, Android may display an expanded heads-up notification instead of launching the full-screen activity.
- **Default intensity:** provide a global setting for the default mode for newly created reminders, plus a per-reminder override. The user may choose Hard as the default for manually created scheduled reminders. Preserve a way to make individual reminders Normal.
- Do not turn every passive adaptive suggestion, motivational nudge, or low-priority background insight into a full-screen alarm. Full-screen presentation is reserved for reminders the user explicitly configured as hard/urgent and time-specific.
- Keep a clear visual distinction in the reminder editor and reminder list so the user knows which reminders can interrupt.

### B. Full-screen behavior — supported Android implementation

For a hard reminder, implement the platform-supported full-screen notification flow:

1. A real native Android `AlarmManager`/alarm scheduling path, with unique explicit `PendingIntent`s and stable reminder IDs.
2. A high-importance notification channel dedicated to hard alarms, configured with alarm audio attributes and vibration. Channel behavior must be explained because the user can change channel sound/importance in Android settings.
3. A dedicated native `HardAlarmActivity` (or equivalent) with a full-screen, accessible alarm UI, large reminder title and time, clear Dismiss and Snooze controls, and a path back into the related BloomQuest item.
4. Use `NotificationCompat.Builder.setFullScreenIntent(...)` only for the hard-alarm mode. Set the appropriate alarm category and public/private lock-screen visibility intentionally; do not expose sensitive note content on a locked screen by default.
5. On supported API levels, use `Activity.setShowWhenLocked(true)` and `Activity.setTurnScreenOn(true)` (or equivalent manifest attributes) where appropriate. Do not attempt to unlock the device or bypass the lock screen.
6. Keep the alert sound active until the user dismisses or snoozes it only when the user enabled that behavior. Use alarm audio attributes/stream, an appropriate selected system alarm sound where available, and stop/release audio resources on every exit path.
7. Keep normal notification actions working even when full-screen eligibility is unavailable.
8. Do not use `SYSTEM_ALERT_WINDOW`, `TYPE_APPLICATION_OVERLAY`, hidden accessibility abuse, background activity-start workarounds, or other techniques to force an unrestricted overlay. A full-screen notification intent is the supported Android mechanism for legitimate alarm-like events.

**Honest platform limitation:** the app cannot guarantee that a reminder will appear above every other app or bypass every device setting. Android, the notification channel, DND, battery policies, manufacturer customization, and user-granted permissions can restrict presentation. The app must show the actual permission state and a functioning fallback. Never label full-screen presentation as guaranteed on a device where it has not been verified.

### C. Permission flow and Android-version behavior

Handle these independently; do not confuse them:

- `POST_NOTIFICATIONS` runtime permission on Android 13+.
- `SCHEDULE_EXACT_ALARM` special app access for precise user-scheduled times on Android 12+ where required. Check `AlarmManager.canScheduleExactAlarms()` before calling exact APIs; request the system settings screen only after explaining the reason; re-check in `onResume` and react to the permission-state broadcast. If denied, schedule the best available inexact fallback and visibly label that precision is not guaranteed.
- `USE_FULL_SCREEN_INTENT` permission and `NotificationManager.canUseFullScreenIntent()` on supported Android versions. When unavailable, explain the reason and provide a button to the relevant system settings screen where supported. Do not silently assume that declaring the manifest permission grants access.
- Do not switch to `USE_EXACT_ALARM` merely to avoid a user permission flow. Verify app-store policy eligibility and select the permission appropriate to the app's real primary functionality.
- Never automatically request notification-policy access to bypass Do Not Disturb. Explain DND behavior; respect user configuration.

On Android 14+ the OS and distribution policies restrict full-screen-intent eligibility to calling/alarm use cases. The implementation must use full-screen intents only for genuine user-configured alarm-like reminders, check permission/eligibility at runtime, and report any policy limitation. If the distribution channel will not allow the permission, keep the normal high-priority fallback and explain that sideload/testing and Play-distributed behavior may differ.

### D. Schedule lifecycle and reliability

The native schedule must be reconciled whenever reminders are created, edited, deleted, paused, resumed, snoozed, dismissed, or when their next occurrence is consumed. It must also handle:

- Device reboot (`BOOT_COMPLETED`).
- App update/package replacement.
- System time change and timezone change.
- Exact-alarm permission grant/revocation.
- Notification permission or channel disablement.
- Daylight-saving transitions and local-time recurrence.
- Multiple reminders due at the same time without `PendingIntent` collisions.
- Recurring days and one-off dates.
- Snooze without creating duplicate recurring alarms.
- App process death and app swipe-away; the schedule must not depend solely on JavaScript `setInterval`, `setTimeout`, browser notifications, or a foreground WebView.

Use explicit, immutable `PendingIntent`s unless a verified platform need requires otherwise. Make internal receivers non-exported unless a platform broadcast contract requires export; keep system broadcasts and app-private actions separate where appropriate. Validate all intent extras, IDs, timestamp ranges, and actions. Reschedule only the specific reminder being handled, and prevent stale notifications from firing after an item is deleted or disabled.

### E. Ringtone, vibration, snooze, quiet hours

- Offer sound on/off, vibration on/off, available system alarm ringtone selection, preview, and safe fallback if the chosen URI is no longer available.
- Allow per-reminder snooze with configurable practical intervals and a clear countdown/status.
- Preserve multiple quiet-hour windows if already supported. A hard reminder may override the app's own quiet hours only when the user explicitly chose that behavior for the reminder. Do not bypass Android DND or silent-mode policy without the user/system explicitly allowing it.
- Keep normal reminders independently functional when hard-alarm permissions are denied.
- Show clear permission status and a one-tap route to the exact system setting, with an explanation before leaving BloomQuest.

## V5.2 — Critical source-architecture finding to verify first

A supplied source snapshot in the user's Library is dated 2026-11-04. It is evidence about that snapshot, not proof of the current connected repository. Its SHA-256 is recorded in the companion source audit file. The connected repository remains authoritative.

In that snapshot, the following discrepancy was observed and must be checked against the live branch:

- The active native `MainActivity` loads the React application inside a `WebView` using `WebViewAssetLoader` and `/assets/web/index.html`.
- The React source's reminder helpers use browser `Notification` APIs and in-process evaluation; a browser timer cannot provide reliable reminders after the WebView/process is stopped.
- Kotlin `ReminderScheduler` and `ReminderReceiver` contain an `AlarmManager` path for a legacy native `AlertItem`/`SelfCareRepository` model, but the active WebView path does not instantiate that legacy UI path and no WebView-to-native reminder bridge was found in the snapshot.
- No dedicated full-screen alarm activity or `USE_FULL_SCREEN_INTENT` declaration was found in that snapshot.

If the live project still has this architecture, the task is not complete until the React reminder data model is safely connected to the native scheduler and the native alarm events are reflected back into the React UI. Do not merely improve the unused legacy Kotlin scheduler.

Use a narrowly scoped, origin-restricted bridge. Prefer AndroidX WebKit `WebViewCompat.addWebMessageListener` with an exact allowed-origin rule for `https://appassets.androidplatform.net` (and only additional verified first-party origins if the live app truly needs them), after checking feature support. Avoid exposing a broad `addJavascriptInterface` to arbitrary frames or external sites. Validate JSON schemas, action names, lengths, IDs, time values, and reminder mode on the Kotlin side. Return structured success/error responses and keep scheduling authoritative in native Android code. Block untrusted top-level navigation or open external links in a safe external browser/custom tab. Do not let arbitrary web content invoke native scheduling or dismiss alarms.

If the current repository no longer matches the 2026-11-04 snapshot, follow the current architecture and record the evidence; do not copy old code over newer working code.

## V5.3 — Required bug-fix sweep

Carry out a real reproducible defect audit across the existing product. Prioritize crashes, data loss, reminders, navigation, persistence, broken actions, race conditions, stale state, time/date handling, incorrect calculations, imports/exports, backup restore, accessibility, and mobile rendering.

For each issue:

1. Reproduce it or identify a precise failing path.
2. Record severity, affected feature, conditions, and user impact.
3. Find the root cause, not merely the visible symptom.
4. Make the smallest safe fix.
5. Add or update a regression test where practical.
6. Verify the corrected behavior.
7. Mark the task done only after evidence is recorded in the canonical task ledger.

Do not silently change product semantics, delete features, weaken tests, suppress errors, or add catch-all fallbacks that hide failures. Do not label a cosmetic change as a bug fix.

## V5.4 — Security hardening: audit common AI-generated-code failure patterns

Run an evidence-based security review of both the web/PWA layer and the Android wrapper. Review at minimum:

### Secrets, credentials, and release integrity

- Scan tracked files, build assets, source maps, archives, logs, and repository history where accessible for private keys, service-account credentials, signing material, passwords, access tokens, and private API keys.
- Distinguish public Firebase client configuration from actual secrets. A Firebase web API key is not a service-account secret by itself; restrict it appropriately and enforce authorization in Firebase rules.
- Never commit keystores, Base64-encoded private signing keys, `.env` secrets, or recovery keys. Remove exposed secret material from the current branch and coordinate rotation/revocation where required; do not rewrite remote history destructively without approval.
- Never log secrets, decrypted journal text, tokens, recovery phrases, or sensitive reminder contents.
- Do not place signing credentials or cloud-admin keys in the APK, JavaScript bundle, repository, or public upload.

### Authentication, authorization, cloud rules, and privacy

- Test account isolation and authorization on every Firestore/storage/database collection and subcollection. The authenticated user's UID must scope reads/writes. Default-deny unmatched paths.
- Test unauthenticated access, cross-user reads/writes, mass assignment, insecure direct object references, unvalidated IDs, and privilege escalation.
- Validate data server-side, not only in React components.
- Preserve end-to-end encryption and key-recovery requirements in the v4 specification. Do not invent cryptography or store encryption keys alongside ciphertext.
- Review local databases, IndexedDB, localStorage, SharedPreferences, Android Auto Backup, screenshots/recents, clipboard, crash reports, and notification lock-screen text for private content leakage.
- Add backup/data-extraction rules appropriate to the data model. Do not disable useful recovery blindly; ensure private content is excluded or encrypted before backup.

### WebView and browser security

- Keep file/content access disabled unless a specific validated requirement demonstrates otherwise.
- Keep mixed content disabled. Restrict top-level navigation to trusted local app origins; external URLs must open through a safe external browser/custom tab.
- If a native bridge exists or is added, use exact origin allowlists and frame restrictions; never trust arbitrary JSON or browser-supplied times/IDs without validation.
- Add a fit-for-app Content Security Policy and relevant response/security headers without breaking the approved app features, offline mode, or required third-party assets.
- Review DOM-based/stored XSS, unsafe HTML rendering, URL parsing, `javascript:` URLs, open redirects, unsafe deep links, and untrusted markdown/notes rendered as HTML.
- Review service-worker scope, cache poisoning, stale assets, and update integrity.

### Android components and pending intents

- Audit every manifest component for `exported`, intent filters, permissions, deep links, content providers, receivers, and services. Make internal receivers/activities non-exported.
- Do not accept arbitrary broadcast actions or spoofable reminder IDs from other apps.
- Use immutable PendingIntents for notification actions unless a documented safe exception is necessary. Give every scheduled instance a stable unique identity and cancel stale instances.
- Protect notification content on lock screen; do not put medication, journal, or private notes on a public lock-screen notification by default.
- Check exact-alarm and full-screen-intent permissions at runtime; do not crash or silently pretend permissions are granted.

### Server and local development endpoints

- Inspect `server.js`, Vite, preview, and any local API endpoints for path traversal, static exposure of repository/private files, open CORS, unauthenticated write operations, leaked filesystem paths, unsafe uploads, and incorrect APK-status claims.
- Bind development servers to localhost by default unless a documented preview requirement needs network binding. If external binding is required, serve only allowlisted public assets, restrict CORS to trusted origins, remove filesystem path disclosure, and disable development/admin endpoints in release builds.
- Never ship a local development server or debug endpoint in the APK.

### Dependency and build supply chain

- Generate a reproducible lockfile with the repository's chosen package manager if absent. Review and pin dependencies deliberately.
- Run the available dependency vulnerability audit and Android lint/static checks at planned checkpoints. Review advisories before upgrading; do not run destructive `--force` upgrades or mass major-version updates.
- Check desugaring, minification/R8, exported manifest merge, and release-only behavior. Preserve compatibility with the actual target SDK.
- Treat `isMinifyEnabled = false` and release signing fallback to debug as issues to review, not automatic permission to break the signing/update path. Use the established signing identity; never replace it casually.

Security completion requires all Critical and High findings to be fixed or explicitly documented as blocked with a safe mitigation. Do not claim a security audit is passed merely because a grep command found no obvious key.

## V5.5 — Performance and code-quality optimization

Perform measurement-led optimization without changing the approved product design or removing features.

- Establish baseline measurements before edits: app startup, screen transition responsiveness, long lists, time-grid rendering, heatmap rendering, mind-map pan/zoom, main-thread stalls, JS heap/native memory where available, network use, storage growth, battery-impacting timers, and APK size.
- Profile rather than guess. Identify unnecessary React re-renders, unstable callback/prop identities, repeated expensive transforms, duplicated derived state, expensive list rendering, uncontrolled canvas redraws, memory leaks, listeners/timers not cleaned up, image decoding cost, and large synchronous storage operations.
- Fix lifecycle leaks: observers, event listeners, subscriptions, intervals, media players, WebView references, native receivers, and alarm instances must be released or reconciled.
- Keep background work off the UI thread. Avoid expensive JSON serialization on every render and redundant full-state writes. Batch safe persistence operations and preserve durability.
- Optimize the Orbital Mind Map, calendar/time-grid, heatmaps, Today dashboard, and other measured hotspots. Preserve accessibility, data, relationships, and visual direction.
- Audit application startup, split rarely used web modules only where the current build supports safe code splitting, compress large media, remove only truly unused dependencies/assets, and retain PWA offline behavior.
- Do not add arbitrary memoization or caching that creates stale state. Do not introduce data-loss risks, background CPU loops, or aggressive polling.
- Compare before/after measurements and report the tested devices/emulator and constraints. No fabricated performance percentages.

## V5.6 — Correct build/release path before compiling

The supplied 2026-11-04 snapshot contains two different Android project trees and conflicting release instructions. Verify the actual live project before selecting a build path:

- The root Kotlin Gradle build includes `:app`; that module uses package/application ID `com.aistudio.selfcarehero.kzpvqw`, target SDK 35, and a Kotlin WebView host in the snapshot.
- A separate nested `android/` Capacitor project exists with a different package identity (`com.selfcare.hero.core` in that snapshot).
- `README_RELEASE.md` says CI workflows were removed, while `RELEASE_CHECKLIST.md` refers to a GitHub Actions workflow that was absent from the archive.
- The release variant in the snapshot disables minification and falls back to debug signing when a custom keystore is missing.
- A checksum file refers to `BloomQuest-Restored-Checkpoint.apk`, but no APK binary was present in the inspected source ZIP.

These are snapshot facts to verify, not instructions to blindly reuse. Determine which Android project actually produces the user's installed BloomQuest app. Preserve its exact application ID, data directory, target SDK, and existing signing identity so that the new APK can update the user's current installation. Do not accidentally build the unused Capacitor module or change the package name.

Before release:

1. Build the production web assets from the actual current source and place them into the exact assets directory consumed by the selected Android app module. Verify the packaged `index.html` references the new hashed JS/CSS assets.
2. Build the correct APK variant from the actual Android project; record exact Gradle task and environment.
3. Increase versionCode and update versionName consistently without changing the application ID.
4. Verify APK package name, version code/name, min/target SDK, signing certificate, permissions, manifest, and embedded assets.
5. Verify installation on a clean device/profile and update-over-existing-install where the correct old signing key is available. Do not silently change signing keys.
6. Run `apksigner verify --verbose --print-certs`, package metadata inspection (`aapt dump badging` or equivalent), SHA-256 calculation, and an actual install/launch test where a device/emulator is available.
7. Test hard reminders on a real Android device; browser preview alone cannot certify full-screen intents, lock-screen behavior, sound, reboot recovery, or OEM battery policy.

If the signing key required to update an existing installation is unavailable, do not pretend the APK can update it. Build a clearly labelled separately installable test APK only if technically possible, and state the update limitation in the report.

## V5.7 — Catbox and independent public mirrors

After the APK passes all release checks, upload the exact same binary to:

- Catbox as the primary link.
- At least two independent, currently working public file hosts as mirrors (for example, Pixeldrain and GoFile where their current terms and availability allow it; alternatives may be used if those are unavailable).

Requirements:

- No payment, mandatory subscription, or hidden charge.
- Use only official upload endpoints or the provider's official interface. Do not upload via suspicious third-party scripts or untrusted mirrors.
- Do not ask the user to disclose account passwords or signing secrets. Use an already authorized upload capability/account where needed.
- Preserve the exact APK filename or a clearly equivalent filename at every host.
- After each upload, open the actual download URL, confirm it serves the APK (not an HTML landing page posing as an APK), verify file size, and verify SHA-256 equality by downloading the file or using reliable provider-side verification.
- All mirror SHA-256 values must match the locally verified APK byte-for-byte.
- Record upload date, provider, exact URL, and verification result. If a provider requires login/captcha/paid account or cannot be verified, do not invent completion; mark that mirror BLOCKED and attempt another free host.
- Keep one local copy of the final APK and checksum in the release output folder. Do not commit private signing material or user data to Git.

## V5.8 — Required task ledger additions

Add stable tasks to the one canonical implementation ledger. Suggested IDs:

| ID | Task |
|---|---|
| REM-01 | Trace active reminder data model and real execution path |
| REM-02 | Connect active React/WebView reminder data to native Android scheduler securely |
| REM-03 | Normal notification delivery, channel, runtime permission, actions |
| REM-04 | Hard alarm notification and dedicated full-screen alarm activity |
| REM-05 | Exact-alarm/full-screen permission UX and truthful fallback |
| REM-06 | Recurrence, reboot, time/timezone change, update, snooze, cancellation reconciliation |
| REM-07 | Sound/ringtone/vibration/quiet-hours preferences |
| BUG-01 | Reproduce and fix critical/high user-facing defects |
| SEC-01 | Secret scan, signing-key hygiene, Firebase/rules/account isolation audit |
| SEC-02 | WebView/origin/CSP/bridge security audit |
| SEC-03 | Android components, exported receivers, PendingIntents, backup/privacy audit |
| SEC-04 | Local server/CORS/static file exposure audit |
| SEC-05 | Dependency and release-build supply-chain audit |
| PERF-01 | Performance baseline and hotspot profile |
| PERF-02 | Fix measured CPU/RAM/render/storage/lifecycle bottlenecks |
| QA-01 | Hard-reminder Android device matrix |
| QA-02 | Bug/security/performance regression tests |
| REL-01 | Verify correct web + Android release pipeline and package identity |
| REL-02 | Build, sign, inspect, checksum, and install-test APK |
| REL-03 | Catbox upload plus two verified independent mirrors |
| QA-FINAL | Fresh final integrated verification after all implementation is complete |

After EACH task is actually implemented and verified, immediately mark `[x] DONE — VERIFIED` and write concise evidence in the ledger. Use `[~] PARTIAL`, `[!] BLOCKED`, or `[ ] NOT STARTED` honestly. Continue across sessions from the first incomplete task. Do not mark Android-device-only behavior complete from web preview or static source inspection.

## V5.9 — Final completion standard

The task is not complete until:

- The hard reminder is connected to real user-created reminder data and works through native Android scheduling after the app UI/process is stopped, subject to disclosed Android permissions and platform limits.
- Normal reminders continue to work if hard-alarm permissions are refused.
- Full-screen alarm behavior is tested on an actual supported Android device with the screen locked and with another app foregrounded, and the permission states are recorded.
- All critical/high bug and security issues are fixed or have explicit safe blockers.
- Performance improvements have before/after evidence for the measured hotspots.
- All previous v4 requirements remain preserved and verified.
- The integrated final tests are rerun after the last code change.
- The actual final APK is built, correctly signed, metadata-checked, and install/launch-tested.
- Catbox and at least two additional mirror links are live and verified to point to identical APK bytes.
- The task ledger contains evidence and no required item is still PARTIAL, BLOCKED, or NOT STARTED.

If any one of these conditions cannot be met, report `NOT COMPLETE` and name the exact blocker. Never substitute a plan, a source ZIP, or a web build for a completed APK.

## Official Android references

- Exact alarms and Android 14 permission behavior: https://developer.android.com/about/versions/14/changes/schedule-exact-alarms
- Alarm scheduling guide: https://developer.android.com/develop/background-work/services/alarms
- Android 14 full-screen intent restrictions and permission settings: https://developer.android.com/about/versions/14/behavior-changes-14
- Full-screen notification API guidance: https://developer.android.com/reference/androidx/core/app/NotificationCompat.Builder#setFullScreenIntent(android.app.PendingIntent,boolean)
- Lock-screen and screen-on Activity behavior: https://developer.android.com/reference/android/app/Activity#setShowWhenLocked(boolean)
- Origin-restricted WebView message listener: https://developer.android.com/reference/androidx/webkit/WebViewCompat#addWebMessageListener(android.webkit.WebView,java.lang.String,java.util.Set,androidx.webkit.WebViewCompat.WebMessageListener)

---

# BLOOMQUEST — COMPLETE MASTER SPECIFICATION & EXECUTION PROMPT
## Unified v4 document | Single source of truth

This file consolidates the complete v4 BloomQuest engineering specification, QA requirements, execution rules, recovery prompt, continuity prompt, and usage guide.

**Use this document as the complete instruction set.** It is intended to be uploaded as one Markdown file to the existing Google AI Studio Build Mode project and reused across sessions/accounts.

### Mandatory operating principles
- Continue the existing BloomQuest project; do not replace or restart it.
- Read and follow this entire file before implementation.
- Inspect actual source code and the running preview; documentation or prior AI claims are not proof.
- Implement real functionality in small, testable chunks.
- Mark each task done immediately after it is genuinely verified.
- Maintain one canonical repository task ledger for cross-session continuity.
- After all implementation tasks are complete, rerun the integrated final checks.
- Never claim work, testing, preview inspection, device verification, or security verification that did not actually happen.
- APK creation, signing, and external uploads require explicit user authorization.

---



---

# CONSOLIDATED SECTION: START HERE / PACKAGE GUIDE


# BLOOMQUEST — RECOVERY & IMPLEMENTATION PACKAGE v4

This package updates the previous v3 package with mandatory multi-session continuation, immediate per-task completion marking, a canonical progress ledger, and a final integrated re-verification pass.

## Included files

1. `BloomQuest_Updated_Engineering_QA_and_Cloud_Security_Spec_v4.md` — complete v3 engineering specification plus mandatory v4 task-ledger, cross-session, and final-verification rules.
2. `BloomQuest_Updated_QA_Execution_and_Continuity_Prompt_v4.md` — complete v3 execution prompt plus mandatory v4 execution discipline.
3. `BloomQuest_Implementation_Recovery_and_Preview_Correction_Prompt_v4.md` — prompt to recover the failed preview implementation and make real changes.
4. `BloomQuest_Cross_Session_Continuation_Prompt_v4.md` — prompt for resuming safely in another session or account.
5. `BloomQuest_RECOVERY_PACKAGE_START_HERE_v4.md` — this guide.

## How to use

1. Upload all five Markdown files to the existing Google AI Studio project.
2. Confirm the correct existing GitHub repository and branch are connected.
3. Paste the complete `BloomQuest_Implementation_Recovery_and_Preview_Correction_Prompt_v4.md` into Build Mode.
4. Require the agent to inspect the actual source and preview, identify gaps, and begin implementation—not merely generate a plan.
5. After each individually implemented and verified task, the agent must immediately mark it `[x] DONE — VERIFIED` in the single canonical repository ledger, record brief evidence, save a checkpoint, and move on.
6. If the work spans sessions/accounts, upload the same package and paste `BloomQuest_Cross_Session_Continuation_Prompt_v4.md`. The next session must read the ledger, verify the last completed task, and resume at the first incomplete task.
7. Once every task is complete, the agent must perform a fresh final integrated verification pass and record actual results. Earlier task-level checks do not replace the final rerun.

## Status discipline

- `[x] DONE — VERIFIED`: implementation and required verification actually passed.
- `[~] PARTIAL`: some implementation exists but verification or behavior is incomplete.
- `[!] BLOCKED`: cannot proceed safely or a dependency/approval is missing.
- `[ ] NOT STARTED`: no implementation yet.

Never mark a task done merely because code was generated or a plan was written. Do not claim project completion while any required task is partial, blocked, or unverified.

APK generation, signing, and external uploads remain disabled unless explicitly authorized.



---

# CONSOLIDATED SECTION: ENGINEERING, QA & CLOUD SECURITY SPECIFICATION


# BloomQuest — Final Time-Blocking, Planned-vs-Actual Tracking, Mind Map, Heatmap, UI Quality & Performance Specification

**Document type:** Binding implementation and acceptance specification  
**Priority:** Critical — Time Blocking and reminder reliability take precedence over secondary polish  
**Scope:** Fix and optimize the existing application while preserving its established appearance, user data, and every existing feature. Required work includes the Time Blocking calendar replacement, easier planned-vs-actual logging with custom categories, Growth Lab all-tabs overview, an optimized or replaced Orbital Mind Map, improved heatmaps, and a secure BloomQuest account system with multi-device synchronisation, end-to-end encrypted cloud backups, and independent encrypted export/restore. These changes must preserve the underlying capabilities and records.

---

## 0. Mission and non-negotiable rules

BloomQuest is used as a daily life-management system. Time Blocking is not a decorative calendar or a basic list of tasks: it is a core execution system that helps the user plan the day, be interrupted at the right time, record what actually happened, and understand where their time went.

The implementation is successful only when the underlying behavior works—not merely when a screen looks finished.

### Non-negotiable rules

1. **Time Blocking is the top priority.** Fix its data model, exact-time entry, ordering, calendar visualization, reminders, alarms, completion flow, and time logging before secondary cleanup.
2. **Preserve all existing features and user data.** Do not remove, simplify away, rename into oblivion, or silently disable existing functionality.
3. **Preserve the established visual identity.** Do not perform another global redesign. Only make the specifically requested Time Blocking calendar replacement, Growth Lab layout change, and necessary visual bug fixes.
4. **Do not make superficial fixes.** Correct root causes in data, scheduling, state management, rendering, and native Android integration.
5. **Do not claim Android can bypass system controls.** Full-screen alarms, exact scheduling, notification delivery, sound, and background behavior depend on OS version, permissions, notification-channel settings, device state, and manufacturer restrictions. Implement the strongest legal/supported behavior and an explicit fallback.
6. **No fake verification.** A successful web build is not proof that Android alarms, background delivery, or the actual device UI work.
7. **No wasteful rewrites or upgrades.** Audit the current framework/dependencies first. Replace or update obsolete/broken components only when a demonstrated security, compatibility, reliability, or maintenance issue justifies it.
8. Work in small, testable chunks and update the canonical checkpoint after each chunk.
9. Make planned-versus-actual logging exceptionally quick to complete: minimize typing, prefill known information, and support reusable user-defined categories.
10. The Orbital Mind Map and heatmaps must be useful on a typical Android phone without causing avoidable RAM, CPU, battery, or rendering load. Replace a costly visualization implementation if optimization cannot make it reliably smooth, but preserve the user's data and the feature's useful capabilities.
11. BloomQuest must support an account that can be used on multiple devices, with safe offline-first synchronisation and conflict handling. Authentication, synchronisation, encryption, and backups are separate responsibilities and must be designed and verified separately.
12. Private user content must be encrypted on the client before cloud upload. Do not claim end-to-end encryption unless the server cannot read the protected content and the key-management design has been verified.
13. Provide two rotating, independently restorable encrypted cloud backup versions plus an encrypted portable export. Never promote an incomplete or unverified backup over the last known-good backup.
14. Use only a genuinely usable free-tier configuration for the required service. No mandatory paid plan, billing activation, credit card, paid storage feature, or hidden charge. Verify current quotas and terms before selecting a provider; disclose that free-tier availability and quotas can change.

## 1. Repository reconnaissance and safety gate

Before editing code:

- Inspect the entire repository structure, package scripts, lockfiles, app entry points, routing, state management, persistence layer, native Android/Capacitor configuration, and build pipeline.
- Read the canonical project specification, latest checkpoint/handoff, prior implementation plans, and relevant decision records.
- Determine the actual app architecture and installed dependency versions; do not assume an earlier session's architecture or package ID is still correct.
- Identify the source of truth for tasks, dates, time zones, time blocks, alarms, reminders, journal records, theme settings, and Growth Lab categories.
- Trace the existing Time Blocking flow from user input → persisted record → calendar/list rendering → native scheduling → notification/alarm receiver → completion/check-in → analytics/journal.
- Identify whether alarms are implemented in JavaScript timers, service workers, Capacitor plugins, native Android AlarmManager, WorkManager, or a mixture. Do not trust a timer running only while the app is open as a background alarm solution.
- Establish baseline build/test results and capture screenshots of current screens before modifications.
- Create a backup branch or safe commit before schema migrations or dependency changes, where the repository workflow allows it.

**No destructive migration.** Preserve all current block/task/journal data. If the data model must change, write a migration that maps old records to the new model, is idempotent, and can be tested on a copy of realistic existing data.

## 2. Time Blocking — required product behavior

### 2.1 Use an explicit date-time data model

Every independently timed block/segment must have, at minimum:

- stable unique ID;
- parent session/group ID when it belongs to a split sequence;
- title/activity;
- local calendar date;
- exact start timestamp and exact end timestamp;
- IANA time-zone identifier used when the block was created (for example `Asia/Dhaka`), plus the intended local wall-clock values;
- duration in minutes, derived from start/end rather than independently trusted;
- status: planned, in-progress, completed, skipped, missed, or cancelled;
- reminder enabled/status and delivery configuration;
- optional hard-alarm enabled/status and sound/vibration configuration;
- actual start/end and actual duration where available;
- completion outcome and per-block reflection/note;
- created/updated timestamps and schema version.

Use unambiguous timestamps internally (epoch milliseconds/seconds plus timezone metadata) and retain local date/time inputs for faithful display and editing. Never sort or compare human-readable strings such as `12:45 PM`.

### 2.2 Exact time input — minute precision, not vague ranges

The block creation/edit form must make exact start and end values easy to enter.

Required behavior:

- Use separate, clearly labelled **Start time** and **End time** fields.
- Provide a direct time picker and a practical manual time-entry option with minute precision (HH:MM or localized AM/PM, with an obvious AM/PM selector where applicable).
- Do not force users to choose a broad time range and then re-edit the saved block to correct its actual time.
- Do not silently round or change a typed minute value.
- Show the selected date and timezone context when useful.
- Calculate duration immediately and display it before saving.
- Validate end-after-start. For blocks crossing midnight, require an explicit next-day end or clear overnight option; do not silently reinterpret the date.
- If an existing block is edited, keep its exact times unless the user changes them.
- On validation failure, explain the exact field and reason without clearing entered values.
- Save the record and schedule reminders from the exact saved start/end instants.

**Acceptance:** Entering 12:30 and 12:45 must persist as 12:30 and 12:45 exactly. No save/reopen/re-edit workaround should be needed.

### 2.3 Split one planned period into independent consecutive blocks

A planned period may contain separately timed segments with their own activity, reminder, alarm setting, completion, and actual-time record. Support manual splitting by duration or by explicit boundary times.

Required example:

- Overall planned period: 10:10 PM–10:40 PM (30 minutes).
- Segment 1: 10:10 PM–10:20 PM (10 minutes).
- Segment 2: 10:20 PM–10:40 PM (20 minutes).

The UI must display two independent consecutive blocks—not one combined 30-minute card pretending to be a one-hour block, and never a misleading rounded-hour block.

Rules:

- Each segment has a stable ID and independently editable metadata.
- Segments are contiguous by default when generated from a split (no accidental gaps or overlaps).
- The total segment duration must equal the parent planned period duration unless the user intentionally leaves a gap or changes the parent range.
- Editing a segment must update/reconcile its parent and adjacent segments according to explicit user-visible rules; never silently shift other segments.
- Each segment has its own reminder and completion prompt.
- The parent session may also have a whole-session note (see §2.8).
- Allow a normal unsplit block too; splitting is an option, not a requirement for every record.

### 2.4 Chronological ordering — fix at the data/query layer

This is a critical defect and must be fixed everywhere Time Blocking data is shown.

Sort all blocks for a selected day by their actual start instant in ascending order. Use deterministic tie-breakers such as end instant, then creation timestamp, then stable ID. Sorting must not depend on insertion order, object-key order, string formatting, or the order in which the user created the records.

Example: If the user creates 12:45 first and 12:30 second, the UI must still show 12:30 first and 12:45 second.

Apply the same ordering to:

- calendar/time grid;
- day agenda/list;
- Today page time-block summary;
- upcoming-block view;
- alarms/reminders schedule overview;
- analytics and journal-linked time summaries;
- exported or backed-up records where order is presented.

Additional rules:

- Use a consistent timezone policy when determining the selected day.
- Handle blocks crossing midnight correctly.
- Keep true overlaps visible and detectable. Do not hide them by arbitrarily reordering or shifting their times.
- When two blocks start at the same instant, use stable deterministic tie-breaking and show the overlap clearly.
- Re-sort after create, edit, split, duplicate, import, date/timezone change, and restore.

### 2.5 Replace the existing Time Blocking visualizer with a real calendar/time grid

Replace the current Time Blocking visualizer with a purpose-built calendar-style time-blocking interface inspired by the usability of Google Calendar's time grid. Do not copy Google's branding, icons, proprietary assets, or exact visual design. Keep BloomQuest's existing warm, organic design language and component tokens.

Required calendar behavior:

- Day view as the primary execution view; add week view if the existing architecture can support it cleanly.
- A readable vertical time axis with consistent interval labels.
- Blocks positioned proportionally to their exact start/end times and duration.
- Visually distinct blocks with title, time, duration, and status when space permits.
- Short blocks must not collapse to zero height; use a compact accessible representation and open details on tap.
- Current-time indicator for the selected current day.
- Clear date navigation (previous day, next day, jump to today, date picker).
- Smooth vertical scrolling with a useful default scroll position around the current/first scheduled block.
- Tap an empty time slot to create a block prefilled with that exact time.
- Tap a block to inspect, edit, complete, split, reschedule, or cancel it.
- Drag-to-reschedule may be added only if precise, accessible alternatives (keyboard/manual edit) remain available and drag does not cause accidental time changes.
- Clear rendering of overlaps, adjacent segments, unscheduled gaps, and blocks crossing midnight.
- Mobile touch targets, contrast, and labels remain usable without horizontal scrolling for basic operation.
- Do not place the entire calendar inside a tiny horizontally scrolling card.
- Preserve fast access to agenda/list view where useful, but the main visualization must genuinely read and behave like time blocking.

### 2.6 Mandatory reminder for every planned segment; optional hard alarm

**Every active planned time segment must have a normal reminder enabled by default.** It is not optional for the product to offer a reminder. A user may intentionally disable reminders for an individual segment only through a clear, explicit control; otherwise a reminder is scheduled.

For each segment provide:

1. **Normal reminder** — enabled by default. A time-appropriate notification that identifies the segment and offers relevant actions.
2. **Hard alarm mode** — an independent optional per-segment toggle. When enabled, use the strongest supported Android alarm behavior appropriate to the app's legitimate user-set time-block alert use case.

Hard alarm expectations when permissions and platform policy allow:

- exact scheduling for the specified block boundary;
- alarm-category/high-importance notification channel with sound and vibration;
- user-selected loud ringtone/sound where the platform supports it;
- clear full-screen alarm-style screen when the OS authorizes a full-screen intent and device state permits it;
- prominent Stop/Dismiss and Snooze actions;
- a persistent active-alarm experience until acknowledged, subject to Android notification/channel rules;
- no duplicate firing from multiple receivers or rescheduling paths.

The hard-alarm setting must not silently degrade into an ordinary quiet notification. If required permission is missing or denied, show a clear status on the block and a guided way to enable the permission. Do not display a false “alarm active” state when the alarm cannot actually be scheduled.

### 2.7 Native Android alarm reliability and permission handling

Implement and verify the correct native Android pathway for the project's actual target SDK and app type. Do not rely solely on JavaScript `setTimeout`, browser timers, or an in-memory process.

Audit and handle as appropriate:

- `POST_NOTIFICATIONS` runtime permission on Android 13+;
- notification channel creation, importance, sound, vibration, and the fact that users can change channel settings;
- exact-alarm access on Android 12+ where required, checking `canScheduleExactAlarms()` and reacting when access is granted/revoked;
- the correct alarm scheduling primitive for the requirement: `setExact()` or `setExactAndAllowWhileIdle()` for exact user-timed alerts where appropriate; evaluate `setAlarmClock()` only when the feature legitimately represents an alarm-clock-style alert and its resource/policy implications are justified;
- `USE_FULL_SCREEN_INTENT` and `NotificationManager.canUseFullScreenIntent()` where the app is legitimately eligible and the OS exposes the capability;
- Android 14+ restrictions: full-screen intents are limited to apps whose core functionality qualifies as calling or alarms; do not assume a general productivity app will automatically receive the permission through Google Play;
- foreground/background activity start restrictions;
- device reboot, app update, app force-stop, permission changes, time changes, timezone changes, daylight-saving transitions where relevant, and app data restore;
- unique, deterministic PendingIntent request codes/identifiers per segment and correct cancellation/rescheduling when a block changes;
- exact alarm receivers must remain short and promptly hand off longer processing to an appropriate supported mechanism;
- manufacturer battery optimization/autostart restrictions should be explained with device-specific guidance where possible, not bypassed.

**Platform honesty:** Android does not permit an app to force a screen over every other app in all circumstances. Full-screen presentation depends on OS eligibility, permission, user settings, lock state, and app distribution policy. If full-screen intent is unavailable, the fallback must still make the alarm conspicuous using the highest permitted notification presentation, sound, vibration, and an in-app alarm screen when opened. Clearly tell the user which capability is unavailable and why.

Do not request broad overlay permission (`SYSTEM_ALERT_WINDOW`) as a shortcut for alarm delivery. Only use overlay permission if the existing product has a legitimate separately explained overlay feature and the user explicitly enables it. Do not claim that overlay permission is equivalent to an Android full-screen intent.

### 2.8 Alarm lifecycle and per-block completion check-in

At each segment's scheduled end, trigger its own check-in. This is required even when the segment is short.

Prompt the user to record:

- outcome: completed, partially completed, not completed, interrupted, or skipped;
- actual minutes spent (default suggestion may be planned duration, but user can change it);
- optional activity/result note;
- optionally what distracted or interrupted them, without judgement.

Example record:

`outcome=completed, actual minutes=45, notes=`

For each segment:

- The alert opens the check-in for that exact segment.
- Snooze postpones the alert according to the user's chosen/default snooze interval but does not modify the planned block end time unless the user explicitly edits it.
- Dismiss/Stop silences the active alarm; it must not silently mark the block completed.
- Marking complete records the outcome, actual duration, and note.
- If the user ignores the alert, keep a recoverable missed/pending check-in and show it in the app; do not lose the block's result.
- Do not open multiple duplicate check-ins after duplicate broadcasts or process restarts.
- Let the user complete a check-in later.

### 2.9 Planned-versus-actual logging — make the comparison quick and obvious

The user must be able to record **what was planned versus what actually happened** without navigating through a long form or repeatedly typing information already known to the app. This is a core Time Blocking workflow, not an analytics-only feature.

For each completed, partially completed, interrupted, skipped, or missed segment, provide a compact check-in with two clearly separated areas:

**Planned** (read-only summary by default, editable through the block editor):
- planned activity/title;
- planned category;
- planned start and end;
- planned duration;
- optional planned note or intention.

**What I actually did** (fast-entry area):
- actual activity/result, with a one-tap **Same as planned** option that copies the planned title/category;
- actual category, selectable from built-in or custom categories;
- actual start/end or actual minutes, with a convenient duration control and sensible prefill that the user can change;
- outcome: completed, partially completed, not completed, interrupted, or skipped;
- optional actual-work note and optional interruption/distraction note.

UX requirements:
- Put the actual-work field directly in the end-of-block check-in; do not hide it under a generic “More” menu.
- Prefill the planned activity and category as suggestions, but do not silently assume the actual work matched the plan. The user must be able to choose **Same as planned** or enter a different activity.
- Keep actual duration separate from planned duration. Never overwrite the planned duration with actual minutes.
- Allow saving with only an outcome and actual minutes; notes and custom category are optional.
- Provide a quick-save path with minimal taps, plus an expandable details area for users who want more information.
- Clearly show the difference between planned and actual time after saving (for example, planned 30 min / actual 20 min / 10 min difference) without judgemental language.
- Allow later editing from the block, agenda, and linked Journal record.
- Apply the same simple pattern to unplanned-time records so the user can state what they actually did.

The data model must retain planned and actual values independently, with stable references and timestamps. Historical records must remain interpretable after category names are edited or archived.

### 2.10 Custom categories for plans and actual activities

Provide a built-in category set plus user-created custom categories. The user must be able to add a category from the category picker without abandoning the current block/check-in form.

Required behavior:
- Add, rename, recolor (using accessible theme-safe colors), and archive custom categories.
- Prevent accidental loss of historical records when a category is renamed or archived. Existing records must retain a stable category ID and a safe display snapshot/name as needed.
- Do not allow deletion of a category that is still referenced unless the user explicitly reassigns affected records or confirms a safe archive/reassignment flow.
- Offer the same category system for planned activity, actual activity, and unplanned-time logs. A planned category and actual category may differ.
- Make categories available to filtering and analytics, but do not force the user to choose one to save a record.
- Provide a clear “Add category” action inline in the picker, a sensible default category option, and a category-management screen or compact manager.
- Persist categories locally and include them in backup/export/import and migrations.
- Do not create duplicate categories from case/whitespace variations without warning; normalize names for duplicate detection while preserving the user's chosen display label.
- Support custom category names that are long, non-English, or contain emoji without breaking layout.

**Acceptance:** From a block's end check-in, a user can select an existing category or create a new one inline, record a different actual activity/category from the planned one, and save without reopening or re-editing the record.

### 2.11 Unplanned time logging and session notes


Support unplanned time as a first-class record. Example: the user has 3 hours unplanned, followed by 2 hours planned, and spends the 3 unplanned hours on an activity they want to track.

Required fields:

- start/end or exact duration;
- activity/title (“what I did”);
- optional note for that unplanned period;
- date and time context;
- optional category/tag;
- actual duration.

Do not force the user to create a planned block after the fact just to record unplanned time. Make it possible to log it directly from the Time Blocking screen and place it chronologically in the calendar/agenda using the actual time.

Provide a separate **whole Time Blocking session note/reflection** for the day/session. It must not be conflated with an individual block note or unplanned-time note.

### 2.12 Journal integration

Connect Time Blocking records to the existing Journal module.

- Inspect whether a Journal exists before creating anything.
- If one exists, integrate without creating a duplicate journal system.
- If no usable Journal exists, create a simple, persistent Journal module consistent with BloomQuest's design and architecture.
- Save session-level reflection as a Journal entry linked to the date/session.
- Make per-block and unplanned-time notes accessible from the related Journal entry without duplicating data into conflicting copies.
- Journal entries should link back to their original time blocks.
- Editing a source note must remain consistent wherever it is displayed.
- Preserve old journal data and existing note timestamps.

## 3. Time source and timezone behavior

The user's request is to prefer an internet time reference when connectivity exists and use device time as fallback. Implement this carefully:

- The OS wall clock is required by Android's AlarmManager for epoch-based scheduling. Do not attempt to schedule against a private server clock that differs from Android's system clock.
- When online, the app may obtain a trusted time reference from a reputable HTTPS time endpoint or server Date header, with timeout, validation, and cached offset. Never trust arbitrary response text or a random website.
- Use the network reference to detect significant device-clock skew and to validate/display accurate current time where justified.
- Use the device/OS wall clock immediately when offline, when network time lookup fails, or when the result is stale/invalid. Block creation must never hang waiting for network time.
- Keep a bounded network-time offset for display/diagnostics only; convert the desired local date/time to the OS epoch using a clearly documented timezone strategy.
- Never change the user's device clock.
- Store the IANA timezone ID and local date/time intent for each record. Handle timezone changes explicitly: offer to keep the block at the same absolute instant or preserve its local wall-clock time according to product rules; never silently shift existing blocks.
- Recalculate/reschedule upcoming alarms when system time or timezone changes, and after reboot/app update where supported.
- Display a small status when a major clock discrepancy is detected, such as “Device time differs from network time; scheduled alerts use Android system time.”

## 4. Growth Lab — show every category at once

Change only the navigation/layout behavior needed to make all Growth Lab tabs/categories visible at once.

- Replace horizontally sliding/swipe-only tab discovery with an at-a-glance responsive grid, wrapped category selector, or compact overview that exposes every category without swiping sideways.
- All categories must be discoverable at once on the target mobile viewport.
- Selecting a category must still open its full existing content.
- Preserve each category, its data, actions, progress tracking, and interconnections.
- Avoid shrinking labels to unreadable sizes. Allow vertical scrolling rather than hiding categories off-screen horizontally.
- Do not redesign the rest of Growth Lab unnecessarily.

## 5. Orbital Mind Map — eliminate lag, excessive RAM use, and instability

The current Orbital Mind Map has been reported as poorly optimized, laggy, resource-heavy, and buggy. Treat this as a real performance defect. Do not keep the current implementation merely because it already exists.

### 5.1 Audit and choose the right implementation

- Trace the existing mind map component, graph/tree data model, layout algorithm, rendering library, animation loop, event handlers, state updates, and lifecycle/disposal behavior.
- Measure or profile initial render, interaction responsiveness, memory allocation/retention, CPU use, and behavior as node/edge count grows.
- Find root causes such as continuous force simulation, repeated full graph layout, too many DOM/SVG nodes, unnecessary React re-renders, unbounded graph traversal, duplicate derived state, expensive effects, uncancelled animation frames, and event/listener leaks.
- First determine whether the current implementation can be made lightweight without compromising the user's data or useful interactions.
- If it remains structurally expensive or unstable, replace it with a simpler, resource-efficient mind-map/tree/graph implementation. The replacement may use a lightweight Canvas, SVG, or DOM approach chosen after profiling; do not assume one rendering technology is always best.
- Preserve the meaning of existing nodes, parent/child relationships, cross-links, notes, categories, progress, and navigation. Write a data migration if the representation changes. Never flatten or discard relationships just to make rendering easier.

### 5.2 Required interaction and performance behavior

- Render the visible viewport and nearby nodes first; avoid laying out or updating off-screen content unnecessarily.
- Support practical zoom and pan with clear reset/fit-to-content controls and mobile touch gestures that do not conflict with page scrolling.
- Keep node labels readable; prevent overlapping labels and off-screen controls where practical.
- Support selecting/opening a node, viewing/editing its details, and navigating relationships using the capabilities the current mind map already provides.
- Collapse/expand branches or progressively reveal detail where the data is large.
- Cache stable layout calculations and only recalculate affected portions after a small edit where feasible.
- Avoid continuous animation when the user is not interacting. Use requestAnimationFrame only while an animation or gesture is active, then stop it and release resources.
- Respect reduced-motion settings. Provide a static/non-animated mode.
- Dispose observers, canvases, animation frames, workers, and listeners when the screen unmounts or becomes inactive.
- Avoid loading a large graph library solely for cosmetic effects. Any retained/new dependency must be justified by bundle size, maintenance, compatibility, accessibility, and measured performance.
- If using Canvas, provide accessible selection/detail controls and do not make essential actions canvas-only. If using SVG/DOM, avoid rendering huge numbers of expensive nodes at once.
- Adapt rendering quality to device capability and graph size without hiding or deleting content. Degradation may reduce decorative effects, not the underlying information.
- Include a clear loading/empty/error state and safe handling for malformed or orphaned nodes.

### 5.3 Mind map acceptance tests

- Open the Mind Map repeatedly and navigate away/back; memory must not grow continuously from leaked loops/listeners.
- Test small, medium, and large realistic graphs, including dense relationships and long labels.
- Test pan, zoom, selection, expand/collapse, edit, and return navigation on a touch device/emulator.
- Background the app and return; no duplicate animation loops or stale interaction state may appear.
- Verify that a large graph remains usable and that the main UI does not freeze during initial layout or updates.
- Compare measurements to a recorded baseline. Report device, graph size, render/interaction timings, and observed memory behavior. If exact RAM measurement is unavailable, label it NOT VERIFIED rather than inventing a number.
- Confirm every node, edge, note, and relationship survives app restart and migration.

## 6. Heatmaps and progress visualizations — improve clarity and efficiency

Improve BloomQuest's heatmaps and related progress visualizations while preserving their meaning, existing data, and established visual identity. Do not remove metrics or replace meaningful data with decorative charts.

Required improvements:
- Make heatmaps immediately understandable with a visible legend, clear intensity scale, readable date/day labels, and an explanation of what each cell represents.
- Use consistent theme-aware intensity colors that work in light and dark themes and remain distinguishable for common color-vision deficiencies. Do not rely on color alone; provide accessible labels/tooltips or text descriptions.
- Improve spacing, cell sizing, grid alignment, date navigation, and responsive behavior on narrow phone screens.
- Tapping a cell should show the underlying date/value/details where the data model supports it.
- Provide clear loading, empty-data, no-activity, and error states; do not render empty heatmaps as if values were zero without explanation.
- Keep metric definitions consistent. A color/intensity value must map to a documented value range; do not change the meaning of historical values.
- Add useful date-range controls and context only where supported by the existing data; avoid walls of statistics.
- Keep heatmaps and charts synchronized with saved Time Blocking, actual-time, habit, skill, and other existing records as appropriate.
- Ensure custom categories are filterable/groupable only where a meaningful category breakdown exists; do not invent analytics for missing data.
- Avoid rebuilding the entire heatmap on every small state update. Memoize stable transformations, aggregate by date efficiently, and render only the needed range.
- For large histories, use an efficient grid/canvas/virtualized approach selected after measurement. Do not add expensive chart packages without evidence they are needed.
- Pause or simplify off-screen visualizations and avoid decorative animations that consume battery or CPU.
- Preserve tap targets and accessibility in any Canvas-based rendering through a parallel semantic interaction layer.

Acceptance tests:
- Compare displayed heatmap values against source records for representative dates and date ranges.
- Check light and dark themes, low/high activity ranges, no data, missing data, and long date ranges.
- Verify tooltips/cell details, date navigation, and responsive behavior on phone-sized screens.
- Confirm visual improvements do not alter stored values or analytics calculations.
- Measure render performance with realistic history sizes and check that repeated visits do not leak resources.

## 7. Global UI bug and alignment audit

Audit all screens for defects while preserving the current design language and existing visual choices.

Check and fix:

- misaligned, misplaced, overlapping, clipped, or non-functional buttons;
- inconsistent icon placement, button sizing, spacing, padding, and baselines;
- long headings and header text that truncate with `...` or clip; headers must wrap or adapt height and must not cover controls;
- broken text wrapping, inaccessible contrast, clipped labels, and overflow;
- touch targets that are too small (use platform-appropriate accessible dimensions; aim for at least 48dp where applicable);
- keyboard covering fields/actions, incorrect focus, and missing scroll-to-focused-input behavior;
- system status/navigation bar insets, safe areas, dialogs, bottom sheets, and gesture navigation;
- incorrect back navigation and unexpected nested scrolling;
- light/dark theme consistency; verify that selecting each theme or UI preset changes the actual rendered application (not merely the selected setting), applies across screens, and persists after navigation, reload, and app restart; fix any mismatch;
- empty, loading, error, and offline states;
- layout on narrow and larger Android screens.

Keep buttons near the actions they control and use clear labels. Do not reposition buttons merely for symmetry if it harms the workflow. Do not add decorative cards, unnecessary gradients, animations, shadows, or new styling systems as a substitute for fixing layout.

## 8. Deep optimization — without changing looks or features

Profile and inspect before optimizing. Preserve the user-facing design and feature set.

### Frontend/runtime

- Identify unnecessary React renders, unstable props, duplicated derived state, redundant effects, and expensive calculations.
- Fix memory leaks: unsubscribe listeners, clear timers, cancel requests, and dispose observers/audio/canvas resources.
- Ensure alarm scheduling is native/persistent rather than relying on continuously running app timers.
- Debounce high-frequency search/input where appropriate without delaying exact time saves.
- Virtualize genuinely large lists where beneficial; avoid adding a virtualization dependency to small lists.
- Optimize charts/canvas/visualizers and pause or reduce hidden/offscreen work.
- Lazy-load non-critical routes/modules only where it improves startup without breaking offline use.
- Remove unused dependencies/assets only after confirming no runtime or build-time references.

### Persistence and network

- Batch related writes safely and avoid excessive full-database rewrites.
- Add indexes/queries for date and start timestamp where the storage engine supports them.
- Make migrations transactional or recoverable.
- Avoid network polling for time. Fetch a time reference sparingly, cache it with a freshness bound, and fall back offline.
- Do not send private journal or personal activity data to a server merely to obtain current time.

### Android/resource use

- Prefer scheduled OS alarms over permanent polling services.
- Avoid keeping CPU/wake locks or audio resources active longer than required.
- Use exact alarms only for user-visible exact-time block boundaries and hard alarms; do not create excess recurring exact alarms.
- Cancel replaced/expired alarms and prevent orphan alarms after block deletion.
- Check app startup time, memory pressure, battery behavior, and WebView rendering on a representative Android device/emulator.

### Dependency/framework audit

- Identify unsupported, vulnerable, abandoned, duplicated, incompatible, or clearly obsolete libraries/framework versions.
- Check release notes, compatibility, maintenance status, security advisories, and migration effort before changing anything.
- Upgrade in controlled steps with lockfile changes and targeted tests.
- Do not jump major framework versions or replace the stack purely for novelty.
- Record each dependency change, reason, risk, and verification evidence.

## 9. Required test plan and acceptance criteria

Create automated tests where practical and execute manual Android tests for OS-level behavior. Use fake/test schedules for alarms; do not wait real hours during test runs.

### 9.1 Time input and ordering

- Create 12:45 first, then 12:30; all views show 12:30 before 12:45.
- Create 10:10–10:40 PM; split into 10:10–10:20 and 10:20–10:40; confirm both are separate records/cards and accurately placed.
- Create blocks at 09:05, 09:15, and 09:10 in reverse order; confirm chronological display.
- Edit start/end and verify immediate correct re-sorting and alarm rescheduling.
- Test same start times, overlaps, adjacent blocks, midnight crossing, AM/PM selection, 00:00, 12:00 noon/midnight, timezone changes, and daylight-saving cases where applicable.
- Verify exact minute preservation after save, reload, app restart, and data migration.

### 9.2 Reminder/alarm behavior

For each type, test:

- app open/foreground;
- app backgrounded;
- screen off/device locked;
- device idle/Doze where test tooling permits;
- app process killed (not force-stopped unless explicitly testing platform behavior);
- device reboot;
- notification permission granted/denied;
- exact-alarm permission granted/denied/revoked;
- full-screen intent allowed/denied where supported;
- user-muted notification channel or silent device;
- sound/vibration selected and changed;
- block edited/deleted/completed before firing;
- duplicate/rescheduled receiver events;
- snooze, dismiss, completion, and later check-in.

Verify the notification/alarm actually fires at the expected time on device/emulator. Capture logs and evidence. Record the limitations encountered on each Android version/device.

### 9.3 Completion and time logs

- Confirm each segment triggers its own end prompt.
- Confirm dismissing does not mark a block complete.
- Confirm snooze does not silently change planned time.
- Confirm ignored prompts remain recoverable.
- Confirm planned and actual activity/category/duration remain separate and independently editable.
- Confirm the quick check-in supports Same as planned, different actual activity, and quick save.
- Create a custom category inline, use it for an actual activity, restart the app, and confirm the category and historical records persist.
- Rename/archive a custom category and confirm historical records remain readable.
- Confirm actual duration and notes persist.
- Log 3 hours of unplanned time with activity/note and verify chronology.
- Save a whole-session reflection and verify it appears in Journal and links back to the correct date/session.

### 9.4 Calendar, Growth Lab, and UI

- Verify proportional placement for 5-, 10-, 20-, 30-, 45-, and 60-minute blocks.
- Verify day navigation, today jump, current-time indicator, scrolling, create-by-tapping-slot, edit, split, and overlap visualization.
- Verify every Growth Lab category is visible without horizontal swiping at the target viewport.
- Check header wrapping, controls, touch targets, keyboard, bottom sheets, navigation insets, light/dark themes, and narrow/wide viewports.
- Test Orbital Mind Map with small/medium/large graphs, repeated mount/unmount, pan/zoom, and background/foreground transitions; inspect for memory/animation leaks.
- Compare heatmap cell values with source data and test legends, tooltips, date ranges, empty states, themes, and phone layouts.
- Verify planned-vs-actual entry and custom category creation are fast and do not require leaving the check-in flow.
- Use screenshots for before/after comparison and document all visual defects fixed.

### 9.5 Performance and regression

- Run targeted tests while implementing individual chunks.
- Run type checks, lint/build checks, relevant unit/integration tests, and the appropriate final regression suite at release candidate stage.
- Compare baseline versus final startup/render performance and bundle/dependency size where metrics are available.
- Confirm no critical pre-existing feature regressed.
- Reopen the app and confirm blocks, reminders, notes, themes, and Journal links persist.

### Acceptance gate

Do not declare the Time Blocking subsystem complete unless exact entry, chronological sorting, splitting, calendar placement, native reminders, optional hard alarm behavior, end check-in, unplanned logging, and Journal linking have all been tested or individually marked **NOT VERIFIED/BLOCKED** with evidence and a reason.

## 10. Account system, multi-device synchronisation, and encrypted backups

This is a required core capability, not an optional future enhancement. BloomQuest must remain local-first: account/cloud features must extend the existing app without making everyday use dependent on an internet connection.

### 12.1 Repository and provider assessment before implementation

- Inspect the existing authentication, database, persistence, Firebase/other backend configuration, environment variables, security rules, and data model before selecting or adding a provider.
- Reuse an existing service only when it can meet the security, reliability, export, and free-tier requirements. Do not introduce a second backend merely for convenience.
- Verify the provider's current free-tier quota, storage limits, read/write limits, authentication restrictions, regional availability, retention rules, backup/export capabilities, and billing requirements at implementation time.
- Do not assume a feature is free because its base product has a free tier. Check whether the particular storage, backup, function, authentication, or network feature requires a paid plan.
- Do not activate billing, add a payment method, enable a paid plan, or create a chargeable resource. If the chosen design cannot meet the requirements within a genuinely free configuration, stop and report the limitation with alternatives.
- Provide an architecture proposal and a short threat model before changing the backend or migrating user data. Wait for explicit approval of the architecture before the first account/cloud implementation.

### 12.2 Account and device management

Provide:

- account registration, sign-in, sign-out, and safe session renewal;
- a secure, documented account-recovery path;
- a device list showing linked devices and last successful sync;
- the ability to revoke a lost or unwanted device;
- clear indication of the currently active account and sync status;
- data export and account deletion controls, with a clear explanation of what deletion removes from active cloud data and retained backup versions;
- strict per-account data isolation enforced by backend security rules or equivalent server-side authorization—not merely by hiding other users' data in the UI.

Authentication credentials identify the account; they must not be treated as the encryption key. Do not store plaintext passwords, raw master encryption keys, recovery secrets, service-account credentials, or privileged backend secrets in the repository, client bundle, logs, analytics, or cloud database.

### 12.3 End-to-end encryption and key recovery

- Encrypt private content on the device before upload. This includes Journal entries, notes, goals, tasks, Time Blocking records, actual-time records, personal reflections, and other user-generated private content.
- Use a reviewed, maintained cryptographic library and authenticated encryption (for example, an appropriate AES-GCM or ChaCha20-Poly1305 implementation supported by the actual platform). Do not invent or hand-roll cryptography.
- Generate a high-entropy random data-encryption key. Protect/wrap it using a documented key hierarchy and a strong password-based key derivation function or a separate high-entropy recovery secret, as appropriate to the chosen platform.
- Keep account authentication and data decryption separate. A routine account-password reset must not silently replace or destroy the only key capable of decrypting the user's data.
- Provide a user-visible recovery key or equivalent recovery mechanism. Explain that if all valid devices and the recovery material are lost, end-to-end encrypted data may be permanently unrecoverable.
- Store device-held secrets using the strongest suitable platform-protected storage available (for Android, evaluate Android Keystore and the actual Capacitor/native architecture). Do not assume browser/local storage is a secure key vault.
- Never upload plaintext keys or recovery secrets. Store only correctly wrapped key material when required, and verify that the backend cannot decrypt the protected user content.
- Minimize plaintext metadata. Document which account and operational metadata the provider can still see, such as account identifier, ciphertext size, timestamps, and sync activity.
- Use TLS for transport in addition to client-side encryption. Transport encryption alone is not end-to-end encryption.
- Validate authentication tags and versioned encryption metadata during download/restore. A wrong key, corrupted ciphertext, or tampered payload must fail safely without overwriting local data.
- Include key rotation/versioning and a safe migration plan. Never rotate or replace keys in a way that makes existing backups unreadable.
- Do not log private plaintext, keys, tokens, recovery phrases, or sensitive sync payloads.

### 12.4 Multi-device synchronisation — local-first and conflict-safe

- The app must continue to work offline with the existing local persistence layer. Signing in or syncing must not block access to locally available records.
- Queue local changes durably while offline and retry with bounded backoff when connectivity returns. Sync operations must be idempotent so retries do not create duplicate records.
- Give records stable IDs and track schema/version metadata, record revisions, updated timestamps, and deletion tombstones as appropriate.
- Use a change-log, revision, or equivalent incremental sync strategy where justified. Avoid repeatedly uploading or downloading the entire database for every small edit.
- Do not use blind global last-write-wins as the only conflict policy. Merge independent field changes when safe; for conflicting edits to the same important field, preserve both versions or present a clear resolution choice.
- Ensure deletes propagate safely across devices without causing an old offline device to resurrect deleted records. Retain tombstones for a documented period compatible with the two-backup recovery policy.
- Preserve relationships and references among tasks, goals, skills, Growth Lab records, Journal entries, Time Blocking sessions/segments, planned-versus-actual logs, custom categories, and analytics source records.
- Sync user data and appropriate preferences, but treat device-specific permissions, notification channel state, exact-alarm access, ringtone availability, and device identifiers as local device state. Re-check alarm permissions and schedule local Android alarms on each device; do not assume another device's permissions apply.
- Surface last successful sync, pending changes, errors, storage/quota warnings, and conflict-resolution needs in understandable language. Never show “synced” until the server has acknowledged the change.
- Account switching must not mix records between accounts. Define and test what happens to unsynced local changes before sign-out or account replacement.
- Do not transmit private Journal/activity content to analytics or unrelated services.

### 12.5 Two rotating encrypted cloud backups

Maintain exactly two retained, independently restorable cloud snapshot versions per account, subject to provider limits:

1. **Latest verified backup** — the newest complete snapshot whose upload and integrity verification succeeded.
2. **Previous verified backup** — the preceding complete verified snapshot, retained until a newer snapshot has fully passed verification.

Required behavior:

- Create backups on a configurable, sensible schedule and after meaningful milestones where appropriate; avoid excessive uploads that consume free quotas or battery.
- Build a consistent snapshot from a known local/cloud sync revision. Do not capture a half-applied migration or a changing database without a consistency mechanism.
- Encrypt the snapshot on-device before upload. Chunk large snapshots if necessary and include a manifest with snapshot ID, account scope, creation time, schema version, encryption/key version, chunk list, sizes, and integrity metadata.
- Upload to a staging location or otherwise keep the candidate separate from the two known-good versions. Verify that every chunk arrived and the complete snapshot can be authenticated before promoting it.
- Promote atomically where the backend supports it. The previous latest becomes previous only after the new candidate is verified. A failed, truncated, corrupt, or unauthenticated upload must never displace either good backup.
- Make the backup status visible: last successful backup time, current backup state, and any actionable failure/quota warning.
- Support listing the two retained versions and restoring either one. Before restore, explain whether the operation replaces local data or merges it; create a safety snapshot of current local data where feasible.
- Test restoration in a clean app/device profile, not only by reading the uploaded file on the same running session.
- Include all required user records, relationships, custom categories, notes, and schema metadata. Exclude session tokens, plaintext credentials, raw encryption keys, device-only permission state, and other secrets.
- Handle schema migrations during restore with versioned, tested migrations. Reject unsupported or corrupt backups safely and preserve current local data.
- Never claim that two snapshots in one provider protect against loss of the entire account/provider. The independent encrypted export below is required as a separate recovery path.

### 12.6 Independent encrypted export and import

- Allow the user to create a portable encrypted backup file that can be saved outside BloomQuest and outside the primary cloud provider.
- Require an encryption passphrase or recovery mechanism separate from the account login. Make the strength and recovery consequences clear.
- Include a manifest, schema version, integrity/authentication information, and all data/relationships needed for a complete restore.
- Provide an import/restore flow that previews the backup identity, date, version, and scope before applying it.
- Validate the archive and authentication before modifying existing data. Support safe restore to a new device and document whether merging is available.
- Never silently overwrite current records. Offer a safety backup and a clear replace/merge decision.
- Avoid formats that expose private content in plaintext when the user selected encrypted export.

### 12.7 Free-tier, quota, and cost safeguards

- The complete required design must operate without mandatory payment, billing activation, paid plan, or credit-card entry.
- Confirm current free-tier terms for every service used, including limits that apply to authentication, database reads/writes, storage, functions, bandwidth/egress, and scheduled operations.
- Prefer the simplest architecture that fits the existing stack and expected data volume. Do not add a large new service or dependency without a demonstrated need.
- Use incremental sync, compression where safe, deduplication, bounded retry, and sensible backup scheduling to reduce quota usage without weakening backup integrity.
- Add quota-aware behavior: pause non-critical sync/backup work with a clear warning when a limit is reached; never discard local changes because a cloud quota was reached.
- Do not silently migrate to a paid provider, activate automatic billing, or imply that a free tier is unlimited or guaranteed permanent. Explain that provider quotas and free-tier terms can change.
- If no reliable free cloud option can meet the requirements, keep the local app functional and provide encrypted export/import while reporting the cloud limitation honestly.

### 12.8 Security, recovery, and acceptance tests

At minimum, verify:

- account A cannot read or modify account B's cloud records, including by direct API attempts;
- no protected private content or raw key appears in cloud inspection, logs, browser storage, APK assets, or network payloads as plaintext;
- a new device can sign in and recover/decrypt data only through the intended approved key-recovery/device-linking flow;
- a normal account-password reset does not silently destroy encrypted data access;
- two devices can create and edit records offline, reconnect, sync, and preserve unrelated edits;
- conflicting edits to the same record are handled according to the documented conflict policy, without silent data loss;
- deleted records do not reappear from stale offline devices;
- interrupted upload, network loss, quota exhaustion, corrupted chunks, tampered ciphertext, wrong key, and app restart do not destroy the last known-good backup;
- the latest and previous snapshots can each be restored on a clean profile;
- encrypted export can be exported, moved independently, and restored on a separate clean profile;
- account sign-out, account switching, device revocation, and account deletion behave as documented;
- existing offline functionality remains usable when the user is signed out or has no network;
- all synced modules retain their relationships and historical records after restart, restore, and schema migration;
- provider free-tier usage and limits are documented, and no paid billing feature is required or activated.

Do not claim end-to-end encryption, reliable multi-device sync, successful backup, or successful restore based only on a build or the presence of code. Capture the test evidence and label unavailable device/provider tests **NOT VERIFIED** or **BLOCKED**.

## 11. Implementation sequence and checkpoint discipline

Work in controlled chunks; do not attempt a massive unreviewed rewrite. Because work is continuing across AI sessions, begin with a read-only recovery/reconciliation audit. After that audit, obtain approval for the cloud architecture before making account/backend changes. Once the user approves the audit and architecture, continue implementation chunk by chunk.

**Chunk 1 — Cross-session recovery and repository reconciliation (AUDIT ONLY):** inspect the actual repository, branch, latest commit, working tree, checkpoints/handoffs, both supplied Markdown documents, previous QA evidence, and current implementation. Compare the documents against each other and the code. Classify requirements as VERIFIED COMPLETE, PARTIALLY COMPLETE, NOT STARTED, REGRESSED/BROKEN, CONFLICTING, or CANNOT VERIFY. Identify possible lost or unsaved changes. Do not edit application code, reset, revert, force-push, overwrite, build an APK, or run an expensive full suite. Produce an evidence-based reconciliation report and wait for approval.

**Chunk 2 — Cloud architecture and threat-model proposal (DESIGN/APPROVAL GATE):** inspect the existing auth, storage, persistence, Firebase/backend configuration, and current free-tier terms. Propose the least-complex viable free-tier account, end-to-end encryption, multi-device sync, two-backup, and portable-export architecture. Include key recovery, account isolation, conflict handling, quotas, cost risks, and provider-visible metadata. Do not activate billing or implement backend migrations. Present the architecture and threat model and wait for explicit approval.

**Chunk 3 — Diagnose Time Blocking and model:** reproduce time-entry and ordering faults, map the current reminder pipeline, define the corrected date-time/segment model, and prepare safe, tested migrations.

**Chunk 4 — Exact entry and chronology:** implement exact minute-level input, validation, stable chronological sorting, timezone-safe date handling, and migration tests.

**Chunk 5 — Segment model and logs:** implement split segments, per-segment completion prompts, actual-time tracking, custom categories, unplanned-time logging, session notes, and Journal linkage.

**Chunk 6 — Native notification/alarm reliability:** implement mandatory reminders, optional hard alarms, permission-state checks, scheduling, cancellation/rescheduling, reboot/time-change handling, and honest fallbacks.

**Chunk 7 — Calendar visualizer:** replace the existing visualizer with the calendar/time grid and test proportional placement, navigation, scrolling, overlaps, and mobile use.

**Chunk 8 — Growth Lab and targeted visual corrections:** expose all Growth Lab categories at once and fix directly related layout/accessibility defects without changing the established visual design.

**Chunk 9 — Orbital Mind Map optimization/replacement:** profile the current implementation, fix or replace it with a lightweight stable visualization, and prove data/relationship preservation.

**Chunk 10 — Heatmap and progress visualization improvements:** improve readability, interaction, responsive layout, accessibility, and rendering efficiency without changing underlying metrics.

**Chunk 11 — Account and device foundation:** after architecture approval, implement account registration/sign-in/recovery, device management/revocation, secure account isolation, encryption/key hierarchy, and local secure key storage. Keep existing local data accessible and define safe account-switch behavior.

**Chunk 12 — Multi-device sync and encrypted recovery:** implement offline change queues, incremental/idempotent sync, conflict handling, deletion tombstones, two rotating verified cloud backups, backup listing/restoration, encrypted portable export/import, quota safeguards, and recovery tests. Migrate existing local records without data loss.

**Chunk 13 — Comprehensive bug-fix, security, optimization, and dependency pass:** after the required functionality is integrated, perform the broad UI bug sweep, security review, CPU/RAM/battery/render/storage/network profiling, memory-leak audit, framework/dependency review, and justified fixes. Preserve the established look and all features. Targeted bug fixes and tests may still be done earlier when needed to complete a dependency.

**Chunk 14 — Final Android QA and release:** run the full appropriate final test plan, verify account/sync/backup/recovery plus Android alarms on real device/emulator where available, and update the checkpoint. Build and deliver an APK only when the user explicitly authorizes APK release.

After each implementation chunk:

- summarize changes and files touched;
- record tests actually run and results;
- list unresolved issues and risks;
- update the canonical checkpoint with exact status and the next step;
- commit/checkpoint changes when the existing workflow permits.

Do not start the next chunk if a critical defect in the current chunk remains unresolved unless the reason is documented and the dependency is understood. For each chunk, use the statuses **VERIFIED**, **FIXED**, **NOT VERIFIED**, and **BLOCKED** accurately. The recovery audit must use the more detailed classification defined in Chunk 1.

## 12. Required final report

Deliver a truthful report with:

1. Repository/architecture findings.
2. Root causes discovered for incorrect time input, ordering, alarm/reminder failures, and UI defects.
3. Implemented fixes, grouped by chunk.
4. Dependency/framework changes and why they were necessary—or confirmation that no upgrade was justified.
5. Exact tests run, with pass/fail counts and evidence.
6. Android device/emulator/OS versions used.
7. Alarm capabilities verified, permissions granted/denied, and limitations.
8. Screenshots of the calendar, block editor, alarm/check-in flow, Growth Lab, and corrected UI.
9. Performance measurements or observations with baseline comparison where possible.
10. Remaining issues labelled **NOT VERIFIED** or **BLOCKED**; never disguise them as completed.
11. Account architecture, provider/free-tier limits, security model, and threat-model findings.
12. Account isolation, encryption/key-recovery, multi-device sync/conflict, two-backup restoration, and portable export/import test evidence—or precise NOT VERIFIED/BLOCKED reasons.
13. Updated canonical checkpoint.

Build or deliver an APK only after the user explicitly authorizes APK release. If authorized, include the real APK filename, application ID, version, file size, SHA-256 checksum, and one verified direct download plus one separate verified mirror of the exact same file. Do not invent or reuse unverified URLs. If a mirror cannot be created in the current environment, say so and provide the verified direct artifact instead.

---

## 13. Official Android technical references

Use current documentation and verify behavior against the app's actual target SDK before implementation:

- Android Developers — Schedule alarms: https://developer.android.com/develop/background-work/services/alarms
- Android Developers — Android 14 behavior changes / secure full-screen intents: https://developer.android.com/about/versions/14/behavior-changes-14
- Android Developers — Notification permission (Android 13+): https://developer.android.com/develop/ui/compose/notifications/notification-permission
- Android Developers — Display time-sensitive notifications: https://developer.android.com/develop/ui/views/notifications/time-sensitive
- Android API reference — AlarmManager: https://developer.android.com/reference/android/app/AlarmManager

**Important engineering note:** Exact alarms and full-screen intents are not interchangeable. Exact-alarm access controls precise scheduling. Full-screen-intent eligibility controls whether an alarm notification may launch a full-screen activity in supported circumstances. Both must be checked separately. Android's restrictions and Play eligibility must be respected.

---

# v4 ADDENDUM — PERSISTENT TASK LEDGER, MULTI-SESSION EXECUTION, AND FINAL RE-VERIFICATION

This addendum is mandatory and supplements the existing specification. It does not remove or weaken any v3 requirement.

## A. One canonical task ledger

Create and maintain exactly one canonical progress ledger in the repository, preferably:

`docs/BLOOMQUEST_IMPLEMENTATION_LEDGER.md`

If the repository already has an established canonical checkpoint location, update that file instead of creating competing progress files. The ledger must survive commits and be readable by a fresh AI session or account.

The ledger must contain:

- Current repository, branch, and baseline commit.
- Current implementation phase and next task ID.
- Every requirement and sub-requirement from this specification, represented as an individually trackable item.
- Status, evidence, affected files, tests, preview verification, and completion date for each item.
- Known defects, blocked items, risks, and decisions requiring user approval.
- A concise session handoff stating exactly where the next session must resume.

Do not maintain conflicting copies of task status in multiple documents. Other handoff files may link to the canonical ledger.

## B. Mark each item immediately after it is completed

Work through the requirements as small, independently verifiable tasks. After finishing each individual task:

1. Verify the actual behavior in the code and, where it is a user-facing feature, in the running preview.
2. Run the focused test or check appropriate to that task.
3. Immediately update that task's ledger entry to `[x] DONE — VERIFIED`.
4. Record concise evidence: changed files, test/check performed, and preview result.
5. Save the checkpoint in the repository before moving to the next task.

The user wants completed work marked promptly, not a long narrative after every tiny task. Keep progress updates concise: task ID, short description, `[x] DONE — VERIFIED`, and any essential evidence. Then proceed.

**Never mark an item DONE merely because code was written, a component exists, a plan was produced, or a test was intended.** If implementation exists but is not fully verified, use `[~] PARTIAL`; if blocked, use `[!] BLOCKED`; if not started, use `[ ] NOT STARTED`. Do not conceal failures by marking them complete.

## C. Multi-session / multi-account continuation is mandatory

The work may exceed one session, token budget, account, or agent run. Treat session changes as normal. Never try to rush or cram all work into one session at the expense of correctness.

At the start of EVERY new session:

1. Read this specification and the execution prompt.
2. Read the canonical implementation ledger and latest handoff.
3. Inspect the actual repository branch, latest commit, and working tree.
4. Verify the last task marked DONE against source code and evidence.
5. Resume at the first incomplete task in the ledger. Do not repeat verified tasks unless a regression is found.

Before a session ends, context becomes limited, or work is handed to another agent:

1. Finish the current safe operation, or leave it explicitly marked PARTIAL/BLOCKED.
2. Update the ledger immediately.
3. Record exact next task ID and its acceptance criteria.
4. Record uncommitted changes and whether they are safe to keep; never discard them automatically.
5. Commit a checkpoint when appropriate and safe. Do not force-push or overwrite remote history.
6. Leave a short handoff message that another session can follow without asking the user to repeat known information.

A new session must not assume the previous session's chat history is available. The repository ledger is the source of truth.

## D. Required ledger format

Use a compact table or checklist with stable task IDs. Example:

| Task ID | Requirement | Status | Evidence / verification |
|---|---|---|---|
| UX-00 | Repository and screen audit | [x] DONE — VERIFIED | Inventory file; routes inspected |
| TB-01 | Exact minute-level time entry | [~] PARTIAL | UI updated; persistence test pending |
| TB-02 | Consecutive sub-blocks | [ ] NOT STARTED | — |
| REM-01 | Normal reminder scheduling | [!] BLOCKED | Android permission behavior needs investigation |

Use stable IDs for every task/subtask. Do not renumber completed tasks casually. The ledger must make it obvious what is done, what remains, and where to resume.

## E. Final verification gate — rerun checks after ALL implementation work

Do not treat the project as finished when the last feature is coded. After every required task has been implemented, run a separate final verification phase across the integrated application.

The final verification must be performed against the final integrated code, not merely by collecting earlier per-task test results.

At minimum:

1. Re-read the full requirement ledger and map every specification item to its final implementation.
2. Re-run the appropriate complete automated test suite once at the final integration checkpoint, including unit, integration, relationship, persistence, and regression tests that exist in the repository.
3. Re-run type checking, linting, and production build checks supported by the project.
4. Re-run focused tests for any area that failed, changed after its earlier test, or has cross-module dependencies.
5. Verify persistence and data integrity, including restart/reload and offline/online transitions where applicable.
6. Verify the complete critical user journeys in the actual preview on a mobile viewport, including navigation, forms, actions, empty/error states, and saved data.
7. Verify light and dark themes and responsive behavior where applicable.
8. Re-check Android notification/alarm behavior and permissions on the available supported test environment. Clearly distinguish actual device verification from preview-only or simulated checks.
9. Re-check account isolation, encryption boundaries, key recovery, synchronization conflicts, deletion/tombstones, backup rotation, restore integrity, and encrypted export/import. Do not claim end-to-end security verification if only a design review or mock test was performed.
10. Re-check performance and stability for the mind map, heatmaps, calendar, and other heavy screens.
11. Review console/build errors, warnings, failed tests, and known defects. Fix regressions introduced during integration and repeat the relevant failed checks.
12. Inspect the final running preview again after the last fixes.

For every final check, record the exact command or procedure, result, and whether it ran successfully. Never invent test results.

## F. Definition of DONE for the whole project

The project may be declared `COMPLETE — VERIFIED` only when:

- Every required ledger item is `[x] DONE — VERIFIED`, or any explicitly excluded item has the user's documented approval.
- The final verification gate above has been completed against the integrated code.
- No known critical or high-severity defects remain unresolved.
- The preview visibly reflects the final implementation.
- The final ledger and handoff are updated.
- Any remaining limitations are stated plainly.

If any requirement remains partial, blocked, untested, or cannot be verified, the project is NOT fully complete. State the exact remaining items.

APK compilation, signing, and external upload remain separate and require explicit user authorization. Final source-code verification does not authorize APK generation.

## G. Progress communication style

Keep updates short and factual. After each verified item, mark it DONE in the ledger and give a concise update. Do not repeatedly paste the full plan or produce long reports after every task. Provide a more complete summary at meaningful checkpoints and at final verification.



---

# CONSOLIDATED SECTION: QA EXECUTION & CONTINUITY PROMPT


# BloomQuest — Final QA and Implementation Execution Prompt

**Read and follow:** `BloomQuest_Updated_Engineering_QA_and_Cloud_Security_Spec_v3.md`.

The attached specification is the binding requirements and acceptance document for this task. Read it completely before editing anything. Do not rely on this shorter prompt instead of the full specification.

You are working on the existing BloomQuest application. Your task is to inspect, diagnose, implement, verify, and document the requested work. **Do not stop after producing a plan.**

## 0. Cross-session recovery and consistency audit — do this first

This work is resuming after an earlier AI session ended. The user has supplied two binding project documents and has backed up changes to GitHub. Do not assume the prior session's summary is complete or that every workspace change was committed.

Before editing application code:

1. Confirm the exact repository, branch, latest commit, working-tree state, and files changed since the latest commit.
2. Read the full binding specification and this execution prompt, plus the repository's canonical project checkpoint, handoff, decision records, and relevant QA reports.
3. Compare the two supplied Markdown documents against each other and against the actual repository. Identify missing, weakened, contradictory, outdated, or duplicated requirements.
4. Inspect actual code and persisted data paths; file presence or a previous AI claim is not proof of working behavior.
5. Classify each major requirement as **VERIFIED COMPLETE**, **PARTIALLY COMPLETE**, **NOT STARTED**, **REGRESSED / BROKEN**, **CONFLICTING**, or **CANNOT VERIFY**. Give concrete code/test evidence and clearly separate implemented code from verified runtime behavior.
6. Identify unsaved/lost work only where evidence supports that conclusion. Do not guess.
7. Protect the repository. Do not reset, revert, force-push, overwrite, delete backups, or change branches destructively.

**This first phase is audit-only. Do not modify application code, migrate data, activate cloud billing, run an expensive full regression suite, compile an APK, or upload artifacts.** Produce a reconciliation report containing the exact repository/branch/commit, whether the documents agree, verified/partial/missing work, possible regressions, blockers, and the recommended next chunk. Then wait for the user's approval.

After the user approves the audit, continue with the cloud architecture/threat-model approval gate in the specification. After that architecture is explicitly approved, implement the remaining chunks. The instruction “do not stop after producing a plan” applies to approved implementation work; it does not override these two safety/approval gates.

## 1. Inspect and protect the actual project first

1. Inspect the current repository, branch, working tree, project structure, package scripts, lockfiles, framework versions, Android/Capacitor configuration, persistence layer, routing, and build pipeline.
2. Read the canonical BloomQuest specification, latest handoff/checkpoint, previous completed work, unresolved issues, and any existing QA reports.
3. Trace the real data and execution paths for Time Blocking, alarms/reminders, actual-time records, Journal, Growth Lab, Orbital Mind Map, and heatmaps.
4. Confirm the real app ID, target SDK, Android permissions, build variant, and current framework/dependency versions. Do not assume details from an old session are still correct.
5. Preserve all existing user data and features. Create a safe branch/commit or backup before risky schema, framework, or persistence changes where the repository workflow permits it.
6. Record the baseline and reproduce the reported defects before changing code. Capture screenshots/logs where possible.

Do not delete project files, replace the stack, perform broad dependency upgrades, or rewrite working modules without a demonstrated technical reason.

## 2. Implement in this priority order

### Priority 1 — Time Blocking must work correctly

Treat Time Blocking as BloomQuest's most important daily-use subsystem. Follow every relevant section and acceptance test in the specification.

- Make exact start/end time entry easy and minute-precise. Preserve the entered time on first save; users must not have to reopen and re-edit a block.
- Fix chronological sorting at the data/query layer using actual date-time values, not display strings or creation order. Reproduce the critical case: create 12:45 first and 12:30 second; every Time Blocking view must show 12:30 before 12:45.
- Handle dates, AM/PM, midnight, timezone changes, overlaps, and split segments correctly.
- Split periods into genuinely independent consecutive sub-blocks with their own reminders, optional hard alarm, status, actual time, and end check-in.
- Replace the current Time Blocking visualizer with the calendar/time-grid specified in the document. Use exact proportional positioning, clear time axis, day navigation, current-time indicator, tap-to-create/edit, visible overlaps, and a usable mobile layout. Be inspired by calendar time-grid interaction, not copied Google branding/assets.
- Every active block must have a normal reminder enabled by default. Provide an independent optional hard-alarm toggle for each block. Implement native Android scheduling and actual permission/state checks. Do not rely on JavaScript timers as the sole background alarm mechanism.
- Make alerts loud and conspicuous using the strongest behavior Android permits, including sound/vibration and full-screen alarm presentation only when the app is eligible and the user/OS has allowed it. Check exact-alarm access and full-screen-intent eligibility separately. Never claim an overlay/full-screen behavior is guaranteed when Android blocks it. Provide a clear, useful fallback and visible permission status.
- At each block's end, ask for the outcome, actual minutes, and what the user actually did. Snooze must not alter the planned block. Dismiss must not mark it completed. Ignored check-ins must remain recoverable.

### Priority 2 — Make planned-versus-actual entry fast and customisable

This is a primary workflow, not a later analytics feature.

- Show **What I planned** and **What I actually did** as separate, clearly labelled sections in the block check-in.
- Make actual activity, actual category, and actual minutes easy to enter. Provide a one-tap **Same as planned** choice, prefill helpful values without silently assuming the plan was followed, and support quick save with minimal typing.
- Keep planned and actual durations, titles, categories, and notes separate. Never overwrite the plan with actual values.
- Let the user add a custom category directly from the category picker without leaving the check-in. Support safe rename/archive, persistence, backup/migration, and historical-record preservation.
- Apply the category system to planned activities, actual activities, and unplanned-time logs. Allow planned and actual categories to differ.
- Preserve unplanned-time logging with duration, activity, and its own note. Preserve the separate whole-session Time Blocking reflection and integrate it with the existing Journal; create or improve Journal only if necessary.

### Priority 3 — Growth Lab, Orbital Mind Map, and heatmaps

- **Growth Lab:** show all categories/tabs at once in a responsive grid or wrapped overview instead of requiring horizontal swiping. Preserve every category, its content, data, and actions.
- **Orbital Mind Map:** profile the existing implementation rather than guessing. Remove root causes of lag, high RAM/CPU use, repeated layout calculations, unnecessary re-renders, continuous idle animation, and leaked event/animation resources. If the current renderer remains structurally heavy or buggy after justified optimization, replace it with a simpler lightweight tree/mind-map/graph approach. Preserve all nodes, links, notes, progress, and relationships; migrate data safely. Test realistic small, medium, and large graphs on mobile.
- **Heatmaps:** improve legends, intensity scales, labels, spacing, tap details/tooltips, date navigation, empty states, contrast, color accessibility, and phone layouts. Make the visuals clearer without changing the meaning of historical metrics or deleting data. Optimize aggregation/rendering and avoid unnecessary off-screen work.

### Priority 4 — Account, multi-device sync, and encrypted recovery

This is required core functionality. Follow Section 10 of the binding specification. Do not assume an existing Firebase configuration is sufficient; inspect the actual app and verify the current provider's free-tier restrictions.

- Assess the existing auth/database/storage architecture before selecting a provider. Reuse existing infrastructure only if it meets the requirements without requiring a paid plan, billing activation, or credit-card entry.
- Present a concise architecture and threat-model proposal and wait for explicit approval before implementing backend changes or migrating data.
- Provide BloomQuest account registration, sign-in, sign-out, recovery, linked-device management, and device revocation.
- Keep authentication separate from encryption. Encrypt private user content on-device with reviewed authenticated cryptography; keep raw keys and recovery secrets off the server and out of the repository/client bundle/logs.
- Provide a safe recovery key or equivalent recovery method, documented key versioning/rotation, and an honest warning about irreversible data loss if all valid decryption material is lost.
- Keep local-first/offline use working. Queue durable, idempotent changes and synchronise when connectivity returns.
- Handle simultaneous edits and deletes without blind global last-write-wins data loss. Preserve relationships across all BloomQuest modules.
- Maintain two rotating, independently restorable encrypted cloud snapshots: latest verified and previous verified. Never replace either known-good snapshot with an incomplete, corrupted, or unauthenticated upload.
- Provide encrypted portable export/import independent of the cloud provider.
- Verify account isolation, key recovery, two-device sync, conflict behavior, offline mode, backup integrity, and restore on a clean profile.
- Document free-tier quotas, storage/egress/function limits, and possible service changes. Never silently activate billing or imply unlimited permanent free service.

### Priority 5 — Global visual, bug-fix, and framework quality (comprehensive pass after core integration)


- Fix misaligned/broken buttons, clipping, long headers, text overflow, bad spacing, overlapping controls, small touch targets, keyboard/safe-area problems, theme inconsistencies, and broken navigation.
- Preserve BloomQuest's established visual identity. Do not do another global redesign, change the overall look, or remove features in the name of optimization.
- Deeply profile and optimize CPU, RAM, battery, rendering, storage, network activity, and startup where measurable.
- Audit obsolete, vulnerable, unsupported, or incompatible frameworks/dependencies. Upgrade or replace only when evidence justifies it. Make dependency changes incrementally and test compatibility. Do not upgrade merely for novelty.
- Use a trusted network time reference when online only to validate/detect clock skew; fall back immediately to device/OS time when offline or lookup fails. Android alarms must still be scheduled against Android's system clock/epoch. Never change the device clock or send private Journal data to obtain time.

## 3. Work in controlled chunks with continuity

Follow the revised 14-chunk implementation sequence in the specification. Complete the read-only cross-session audit first, then obtain approval for the cloud architecture/threat model before backend implementation. Do not skip ahead or begin unrelated work while a critical dependency remains unresolved. The comprehensive broad optimization and bug-fix pass comes after Time Blocking, visual features, account/sync, and encrypted recovery have been integrated; targeted fixes and tests remain appropriate during earlier chunks.

For each chunk:

1. State the specific scope and files/modules expected to change.
2. Implement the changes, not just recommendations.
3. Run targeted tests appropriate to that chunk.
4. Inspect the real mobile UI and Android behavior when relevant.
5. Record what changed, evidence, test commands/results, unresolved risks, and anything NOT VERIFIED/BLOCKED.
6. Update the canonical checkpoint/handoff with the exact current state and next action so a different AI session/account can continue without repeating work.

Avoid expensive full regression runs and APK builds after every tiny edit. Do run meaningful targeted checks during implementation and the complete appropriate final regression/Android QA before release.

Do not ask the user to repeat information already present in the repository, handoff, specification, or conversation. If something is genuinely blocked, continue with all safe independent work and document the precise blocker.

## 4. Evidence and acceptance are mandatory

Use the statuses **VERIFIED**, **FIXED**, **NOT VERIFIED**, and **BLOCKED** accurately. A source-code change is not proof that the behavior works.

At minimum, prove the following:

- exact time input is preserved after save, reload, and restart;
- reverse-creation test (12:45 then 12:30) sorts chronologically in every view;
- split segments have separate records and end check-ins;
- normal reminder defaults on and a hard-alarm toggle is independent per block;
- actual alarm/notification delivery is tested on an Android device/emulator with permission states and background/locked-screen behavior recorded;
- planned-versus-actual quick entry works, custom categories can be created inline, and both persist;
- unplanned time, session notes, and Journal links persist;
- calendar blocks are positioned correctly and respond to edits;
- all Growth Lab categories are visible without horizontal swiping;
- mind map interactions are stable, resource behavior is measured or honestly marked NOT VERIFIED, and all graph relationships survive;
- heatmaps match source records and work in light/dark themes and narrow screens;
- no critical alignment/clipping/button regressions remain;
- optimization has not changed the established visual design or removed existing features;
- account registration, sign-in, recovery, device linking/revocation, and per-account data isolation behave correctly;
- private cloud content is client-encrypted and no plaintext keys, recovery secrets, or private records leak to the backend/logs;
- offline changes synchronise across two devices without duplicate records or silent conflict loss;
- both rotating backup versions are verified and independently restorable;
- encrypted portable export/import works independently of the cloud provider;
- the selected service operates within verified free-tier limits without mandatory billing or paid features.

A web/Vite build alone does not verify native alarm delivery, full-screen intent, reboot behavior, or Android background behavior. Capture screenshots, logs, device/OS details, and measurements where available. Do not invent performance numbers or test results.

## 5. Final Android build and delivery

After the requirements are implemented and the final verification pass is complete, and only after the user explicitly authorizes APK release:

1. Build the final installable Android APK using the correct project configuration.
2. Verify that the APK exists, is non-empty, and is a valid Android package.
3. Confirm package/application ID, version, file size, and SHA-256 checksum.
4. Install and launch it on a device/emulator where available and test critical workflows.
5. Provide one **direct APK download link** and one separate **mirror link** to the exact same APK. Verify both links where possible and compare SHA-256 checksums to prove both files match.
6. Update the canonical checkpoint with final findings, tests, build identity, checksum, download locations, and remaining limitations.

Never fabricate a link or claim an upload, install, permission, test, or build succeeded when it did not. If the environment cannot create or verify a mirror, state that limitation clearly and still provide the verified direct artifact if available. Do not substitute a GitHub repository link or source ZIP for the APK.

## Additional release and cost safeguards

- Do not compile, sign, upload, or publish an APK merely because the implementation chunks are complete. Wait for explicit authorization to create/release the APK.
- Do not add billing, paid subscriptions, credit-card requirements, or chargeable cloud services. Verify the actual free-tier terms at implementation time and report the limits.
- Do not claim that cloud backups, account recovery, multi-device sync, or end-to-end encryption work unless the corresponding security and restoration tests have actually passed.
- Preserve an encrypted export path even if the selected provider later changes its free-tier terms. Never make a provider's continued free availability sound guaranteed.

## Final instruction

The specification is not a suggestion list. Implement and verify it. Time Blocking reliability comes first; planned-versus-actual tracking and custom categories must be easy to use; the Orbital Mind Map must stop wasting phone resources; heatmaps must become clearer and faster. Preserve BloomQuest's existing look and every existing feature. Deliver the actual working application and a truthful evidence-based report, not another plan.

---

# v4 MANDATORY EXECUTION ADDENDUM — CHECK OFF EACH ITEM, CONTINUE ACROSS SESSIONS, RE-RUN FINAL CHECKS

This addendum is mandatory. It supplements the existing execution prompt.

## 1. Maintain one persistent checklist

Create or update the canonical repository file:

`docs/BLOOMQUEST_IMPLEMENTATION_LEDGER.md`

Use the repository's existing canonical checkpoint location instead if one already exists. Do not create multiple competing progress ledgers.

Break the full specification into stable, individually trackable task IDs and subtasks. Every item must have one of these statuses:

- `[ ] NOT STARTED`
- `[~] PARTIAL`
- `[!] BLOCKED`
- `[x] DONE — VERIFIED`

## 2. After each individual task

As soon as one task is implemented and verified:

- Mark that exact item `[x] DONE — VERIFIED` in the ledger.
- Add brief evidence: files changed, focused test/check, and preview result.
- Save/checkpoint the ledger.
- Move to the next incomplete item.

Keep user-facing progress updates brief. The user does not want a long explanation after every small task. A concise line such as `TB-01 — Exact time entry: [x] DONE — VERIFIED` is sufficient, followed by the next task.

Do not mark an item done based on code generation alone. If verification is pending, it must remain PARTIAL.

## 3. Continue across as many sessions as needed

Do not try to force the entire project into one session. If the session is ending, token budget is low, or a handoff is necessary:

- Update the canonical ledger before stopping.
- Record the exact next task ID.
- Record current branch/commit and any uncommitted changes.
- Record blockers and the next task's acceptance criteria.
- Preserve all work; never reset or discard changes to make the handoff cleaner.

At the start of a new session/account, read the specifications and ledger, verify the last completed task, then continue from the first incomplete item. Do not repeat verified work unless a regression is discovered.

## 4. Do not stop at a checkpoint

A checkpoint is a continuity mechanism, not project completion. Once one chunk is done, continue to the next safe incomplete task while the session permits. If a new session is required, leave a precise handoff and resume there.

## 5. Mandatory final re-run after all tasks

After the last implementation item is complete, perform a separate integrated final verification pass. Re-run the complete appropriate automated test suite, type checks, lint checks, production build, persistence/data integrity checks, critical user journeys in the running mobile preview, theme/responsive checks, Android behavior checks where an actual device/environment is available, security/sync/backup/restore checks, and performance/stability checks.

Earlier per-task checks do not replace this final rerun. Fix failures and rerun affected checks. Inspect the final preview after the last fixes.

Record exact commands/procedures and actual results in the ledger. Do not invent or imply device/security verification that was not performed.

## 6. Completion rule

Only declare `COMPLETE — VERIFIED` when every required task is verified and the final integrated verification pass succeeds. Otherwise report the remaining PARTIAL, BLOCKED, or unverified items.

APK generation, signing, and external uploads still require explicit user authorization.



---

# CONSOLIDATED SECTION: IMPLEMENTATION RECOVERY & PREVIEW CORRECTION PROMPT


# BLOOMQUEST — IMPLEMENTATION RECOVERY & PREVIEW CORRECTION PROMPT

## Purpose

The latest application preview does not reflect the requirements in the two updated BloomQuest specifications. Previous work must therefore be treated as unverified until the actual source code and running preview demonstrate otherwise.

**This is an implementation task, not another documentation or planning task.** Inspect the existing application, identify missing or broken requirements, make real changes in the existing repository, and verify the results in the preview.

## 1. Read the complete source documents

Read both files in full:

1. `BloomQuest_Updated_Engineering_QA_and_Cloud_Security_Spec_v4.md`
2. `BloomQuest_Updated_QA_Execution_and_Continuity_Prompt_v4.md`

Also inspect the repository's existing project instructions, handoff files, checkpoint documents, and relevant implementation history.

Do not rely on a previous AI response claiming that a feature was completed. Verify it in the actual source code and running application.

If either required document is unavailable, state exactly which file is missing. Do not pretend to have read it or silently substitute a different document.

## 2. Inspect the real repository and preview

Inspect:

- The actual repository, branch, latest commit, and working-tree state.
- The application architecture, routes, screens, components, data models, services, and persistence.
- The current running preview, including navigation and visible interactions.
- Existing implementations of every relevant requirement in both specifications.
- Any differences between the preview, source code, and project documentation.

Create a requirement-by-requirement discrepancy report using these statuses:

- `IMPLEMENTED AND VERIFIED`
- `PARTIALLY IMPLEMENTED`
- `NOT IMPLEMENTED`
- `IMPLEMENTED BUT BROKEN`
- `CANNOT VERIFY`

A placeholder, static mockup, non-functional button, screen that does not persist data, or feature mentioned only in documentation is not a completed implementation.

## 3. Preserve the existing project

This is an existing application. Continue from its real state.

- Do not create a separate replacement application.
- Do not reset, overwrite, force-push, or delete existing work.
- Preserve existing working features, user data, and relationships.
- Do not replace working architecture without a demonstrated technical reason.
- Do not add superficial UI elements as substitutes for functionality.
- Do not remove features to make implementation easier.
- Preserve the established visual direction and existing product identity.
- Make reversible, scoped changes wherever possible.

Before any risky migration, destructive operation, security-sensitive architecture change, or action that could compromise existing data, stop and explain the risk and proposed safe alternative.

## 4. Do actual implementation after the discrepancy report

Do not stop after summarizing the documents or producing another implementation plan.

Once the initial inspection is complete, begin implementing missing or broken requirements in the existing codebase. Follow the priorities, implementation sequence, and acceptance criteria in the engineering specification.

Do not ask for approval for every ordinary, reversible code change. Continue with safe implementation work. Ask before destructive migrations, paid services/billing, irreversible changes, or security decisions that materially affect existing user data.

## 5. Work in small, verifiable chunks

For each chunk:

1. Identify the exact requirements being addressed.
2. Inspect the existing implementation and dependencies.
3. Make the actual source-code changes.
4. Connect the UI to real functionality and persistence where required.
5. Run focused tests for the affected behavior.
6. Inspect the resulting running preview.
7. Fix issues introduced by the change.
8. Update the repository checkpoint and continuity handoff.

Do not implement several unrelated modules simultaneously. Do not mark a chunk complete merely because code was generated. A chunk is complete only when its behavior has been tested and its visible result has been inspected.

## 6. Required areas to verify and implement

Use the two specification files as the authoritative detailed requirements. In particular, verify and implement:

### Time Blocking
- Exact minute-level time input and preservation of user-entered times.
- Chronological ordering by actual date and time.
- Consecutive sub-blocks within a scheduled period.
- Mandatory end-of-block check-ins.
- Normal reminders and optional hard alarms.
- Actual-time logging and planned-versus-actual comparison.
- Separate unplanned-time logging.
- Categories, notes, and relevant Journal relationships.
- Calendar/time-grid visualization and mobile usability.

### Android reminders and alarms
- Actual notification/alarm scheduling, not just reminder UI.
- Persistence across app restarts and device reboot where supported.
- Sound, vibration, snooze, dismissal, and permission handling.
- Honest handling of Android exact-alarm, notification, overlay, and full-screen limitations.
- A useful fallback when a permission or platform capability is unavailable.

### Growth Lab
- All required categories visible and accessible without forcing horizontal swiping.
- Existing data and functionality preserved.

### Orbital Mind Map
- Stable interactions and preserved nodes, relationships, notes, and editing.
- Reduced lag, unnecessary redraws, memory use, and instability.

### Heatmaps and analytics
- Correct underlying data and date navigation.
- Clear legends, tooltips, and visualizations.
- Mobile responsiveness and efficient rendering.

### Global UI
- Fix clipping, overflow, broken navigation, inaccessible controls, and layout inconsistencies.
- Verify light and dark themes where applicable.
- Ensure visible controls perform their advertised actions.

### Accounts, sync, and encrypted backups
- Follow the detailed cloud-security specification.
- Preserve local-first/offline behavior.
- Do not expose plaintext private content or encryption secrets to the server.
- Do not invent cryptography or weaken recovery.
- Do not activate billing or introduce mandatory paid services.
- If a genuinely viable free architecture is unavailable, report the limitation and preserve safe local export/import rather than pretending the cloud feature is complete.

## 7. Verify the actual preview after changes

After each meaningful chunk, inspect the running application and confirm:

- The relevant screen can be opened.
- The feature actually works.
- Controls perform their advertised actions.
- Data saves and restores correctly.
- Navigation away and back does not lose state.
- The layout works on a mobile viewport.
- Light/dark behavior is correct where applicable.
- Existing data and features remain intact.

If the preview does not show the changes, investigate the cause: wrong repository/branch, wrong app entry point, stale preview, failed hot reload, build error, route not connected, or changes made in an unused component. Do not tell the user to trust code while the visible preview remains unchanged.

## 8. Protect the repository and control resource use

- Never reset, overwrite, force-push, or delete existing work.
- Avoid unnecessary duplicate files and replacement projects.
- Use targeted tests during small changes.
- Run the appropriate comprehensive test suite at a suitable integration/final checkpoint, not after every tiny edit.
- Do not automatically compile APKs or upload artifacts externally.
- APK creation and delivery require explicit user authorization.
- Do not activate paid cloud billing.
- Never expose passwords, private keys, recovery secrets, or sensitive user data.

## 9. Maintain an honest continuity record

After every chunk, record:

- Requirements addressed.
- Exact files changed.
- Functionality now working.
- Tests actually run and their results.
- Whether the running preview was inspected and what was observed.
- Failures, incomplete work, and risks.
- Exact next task.

Update the repository's checkpoint/handoff so another AI session or account can continue without repeating completed work or losing context. Record verified facts only.

## 10. First action and required behavior

First inspect both specifications, the repository, source code, and current preview. Produce a concise discrepancy report with evidence and status for each relevant requirement.

Then begin implementing the highest-priority missing functionality in a small, testable chunk. Do not stop at a generic plan.

**The deliverable is a working BloomQuest application that visibly and functionally reflects the specifications—not another report claiming that the specifications were followed.**

## MANDATORY v4 PROGRESS AND HANDOFF RULES

Create one canonical task ledger in the repository (`docs/BLOOMQUEST_IMPLEMENTATION_LEDGER.md`, or update the repository's existing canonical checkpoint). Break every requirement into stable task IDs.

After EACH individual task is actually implemented and verified:
- Mark it `[x] DONE — VERIFIED` in the ledger immediately.
- Record concise evidence: files changed, focused test/check, and preview result.
- Save the checkpoint and continue to the next incomplete item.

Use `[~] PARTIAL`, `[!] BLOCKED`, or `[ ] NOT STARTED` when appropriate. Never mark code as done before behavior is verified.

The work may span multiple sessions or accounts. At every session start, read the specifications and ledger, verify the last completed task, and resume from the first incomplete task. Before a session ends, update the ledger with the exact next task, current branch/commit, uncommitted changes, blockers, and acceptance criteria. Do not repeat verified work unless a regression is found.

After ALL implementation items are complete, perform a separate final integrated verification pass. Re-run the full appropriate test suite, type/lint/build checks, persistence and data-integrity checks, critical user journeys in the actual mobile preview, theme/responsive checks, available Android device checks, security/sync/backup/restore checks, and performance/stability checks. Record actual commands and results. Fix failures and rerun affected checks.

Only declare `COMPLETE — VERIFIED` when every required item is verified and the final integrated checks pass. A checkpoint is not completion. APK generation and external uploads still require explicit authorization.



---

# CONSOLIDATED SECTION: CROSS-SESSION CONTINUATION PROMPT


# BLOOMQUEST — CROSS-SESSION CONTINUATION PROMPT (v4)

You are continuing work on an existing BloomQuest repository. The work is expected to span multiple sessions or accounts. The repository's canonical implementation ledger is the source of truth; do not depend on chat history.

## Mandatory reading

1. `BloomQuest_Updated_Engineering_QA_and_Cloud_Security_Spec_v4.md`
2. `BloomQuest_Updated_QA_Execution_and_Continuity_Prompt_v4.md`
3. The repository's canonical `docs/BLOOMQUEST_IMPLEMENTATION_LEDGER.md` (or the existing canonical checkpoint if the repository uses another path).
4. The latest handoff and relevant project instructions.

If any file is missing, say exactly which one. Do not invent its contents.

## Start-of-session procedure

1. Inspect repository, branch, latest commit, and working tree.
2. Read the ledger and locate the first task not marked `[x] DONE — VERIFIED`.
3. Independently verify the last task marked done against source code and available tests/preview.
4. If it still passes, resume at the first incomplete task. Do not repeat verified work unless a regression is found.
5. If a regression is found, reopen the item as PARTIAL, fix it, and verify it again.

## After EVERY individual task

Once one task is implemented and genuinely verified:

- Immediately mark that task `[x] DONE — VERIFIED` in the canonical ledger.
- Record concise evidence: changed files, focused test/check, and preview result.
- Save/checkpoint the ledger.
- Move directly to the next incomplete task.

Use `[~] PARTIAL`, `[!] BLOCKED`, and `[ ] NOT STARTED` honestly. Code being written is not enough to mark DONE. A task requiring device verification cannot be marked fully verified based only on a browser preview; state the limitation.

Keep progress messages concise. Example:

`TB-01 — Exact minute-level time entry: [x] DONE — VERIFIED. Focused persistence test passed; mobile preview checked.`

Do not generate a long progress essay after every small task.

## Continue across sessions

Do not rush or cram all tasks into one session. Before stopping, update the ledger with:
- Current phase and exact next task ID.
- Current branch and commit.
- Uncommitted changes and whether they are safe to retain.
- What was completed and its evidence.
- Blockers, risks, and the next task's acceptance criteria.

Preserve work. Never reset, force-push, discard changes, or overwrite remote history to simplify a handoff.

A new session must read the ledger and continue. A checkpoint is not project completion.

## Final integrated verification — mandatory

After ALL implementation tasks are finished, perform a fresh final verification pass against the integrated final code. Earlier task-level checks do not replace this pass.

Re-run:
- The full appropriate automated test suite (unit, integration, regression, relationship, persistence, and relevant end-to-end tests available in the repository).
- Type checking, linting, and production build checks supported by the project.
- Data persistence, integrity, restart/reload, and offline/online transition checks.
- Critical user journeys in the actual mobile preview.
- Light/dark theme and responsive layout checks.
- Android notification/alarm checks on a real supported device/environment where available; clearly label preview-only/simulated checks.
- Account isolation, encryption, recovery, sync conflict, deletion/tombstone, backup rotation, restore, and encrypted export/import checks.
- Performance and stability checks for the mind map, calendar, heatmaps, and other heavy screens.
- Final preview inspection after any fixes.

Record exact commands/procedures and actual outcomes in the ledger. Fix failures and rerun affected checks. Never fabricate test results or claim device/security verification that did not happen.

## Completion rule

Declare `COMPLETE — VERIFIED` only if every required task is `[x] DONE — VERIFIED`, final integrated checks pass, the final preview reflects the implementation, and no known critical/high-severity defects remain. Otherwise report the exact outstanding items and their honest statuses.

APK compilation, signing, and external uploads require explicit user authorization.

## Begin now

Read the required files, inspect the repository and ledger, verify the last completed task, and continue from the first incomplete item. Do not merely write a new plan.




---

# FINAL UNIFIED EXECUTION ORDER

The sections above are all part of one instruction set. Apply them together. Where the same subject appears more than once, follow the more specific requirement and the stricter safety/verification rule. Do not omit requirements merely because they are repeated.

## Required workflow

1. Read this entire file.
2. Inspect repository identity, branch, latest commit, working tree, app architecture, actual preview, and all existing project handoffs.
3. Build or update the single canonical ledger at `docs/BLOOMQUEST_IMPLEMENTATION_LEDGER.md`, unless the repository already has an established canonical checkpoint location.
4. Break every requirement into stable individual task IDs.
5. Verify existing work before assigning status.
6. Implement the first incomplete safe task.
7. Immediately after each individual task is implemented and verified, mark it `[x] DONE — VERIFIED`, record concise evidence, save the checkpoint, and move to the next incomplete task.
8. Continue across multiple sessions/accounts as needed. The ledger, not chat history, is the source of truth.
9. After every required item is complete, perform the fresh integrated final verification pass described in this document.
10. Declare `COMPLETE — VERIFIED` only if all required tasks are verified, final checks pass, the final preview reflects the work, and no known critical/high-severity defects remain. Otherwise report the exact incomplete items and honest statuses.

## First action for a fresh AI session

Inspect the current repository and running preview, compare them against this entire unified specification, and produce a concise evidence-based discrepancy report. Then begin the first safe implementation task. Do not stop after producing a report or a plan.

## Cross-session handoff requirement

At the end of a session, leave the canonical ledger updated with the exact next task ID, current branch/commit, uncommitted changes, completed-task evidence, blockers, and next-task acceptance criteria. A new session must read this file, verify the last completed task, and resume from the first incomplete task without asking the user to repeat known information.

## User-facing progress format

Use concise updates such as:

`TB-01 — Exact minute-level time entry: [x] DONE — VERIFIED. Focused persistence check passed; mobile preview inspected.`

Do not mark a task done before evidence exists. Do not write long progress essays after every small task.


---

# CARRIED-FORWARD APPROVED SPECIFICATION — TODAY HYBRID REDESIGN, REMINDER UX, VISUAL QA

The full previously approved Nov-05 specification is preserved below so this unified master file contains the previous work as well as v5. Apply the newer v5 permission/security/delivery addendum wherever it is more specific. Do not drop these previously approved requirements merely because this new task focuses on reminders and hardening.

# BLOOMQUEST — FINAL TODAY REDESIGN, REMINDER SYSTEM, VISUAL QA & ANDROID APK DELIVERY

**Canonical implementation prompt and cross-session handoff**  
**Project:** `mobinis/Self-care-and-life-changing-v3`  
**Selected Today direction:** HYBRID — focused daily command centre + practical daily workspace + restrained life-OS overview  
**Selected reminder behaviour:** BOTH Normal and Intrusive modes, selectable per reminder  
**Final deliverable:** Corrected application + verified, directly downloadable Android APK

---

# 0. EXECUTION MANDATE

You are continuing an existing application. Do not start a new project, create only a mockup, or stop after writing a plan.

Inspect the real repository, understand its current state, complete the approved remaining work, implement the Today redesign, implement both reminder delivery modes, fix visual and interaction defects, optimize the app, verify the actual result, and deliver the final Android APK.

The user has selected:
- A **HYBRID Today page** combining the strongest parts of a focused daily command centre, a practical daily workspace, and a restrained life-OS overview.
- **BOTH reminder modes**: Normal Android notification and Intrusive alarm-style reminder, selectable for each individual reminder.

Do not ask the user to choose these again.

## Non-negotiable rules

- Preserve the existing repository, architecture, features, user data, relationships, persistence and offline behaviour.
- Do not replace real functionality with mock data, decorative mockups, placeholders or non-working buttons.
- Do not merely recolour existing screens or add more cards.
- Do not make broad architectural rewrites without a verified technical reason.
- Do not silently skip incomplete approved tasks.
- Never claim a feature, permission, visual fix, test or build is complete without verification.
- Browser preview does not prove Android-native behaviour.
- Inspect Git status before editing; do not overwrite uncommitted user work.
- Work in coherent chunks of two or three related tasks. Verify each chunk before proceeding.
- Maintain durable repository checkpoints so another AI session, account or agent can continue without conversation history.
- The user explicitly authorizes the final APK build and wants the APK itself, not merely a GitHub link.
- Do not upload to Catbox or another external host without separate authorization.
- Never invent an artifact path or download link.

**Start implementation after the audit. Do not stop after producing a report.**

---

# 1. REPOSITORY DISCOVERY AND SESSION RECOVERY

Before editing:

1. Read the latest available versions of `BLOOMQUEST_CHECKPOINT.md`, `BLOOMQUEST_MASTER_GUIDE.md`, `BLOOMQUEST_MASTER_PLAN.md`, `BLOOMQUEST_SCREEN_INVENTORY.md`, `BLOOMQUEST_CHANGELOG.md`, `DESIGN_SYSTEM.md`, UX phase documents, reminder notes and Android build instructions. Search for actual filenames; do not assume all exist.
2. Inspect Git branch, latest commits, working tree and uncommitted changes.
3. Inspect package manager, scripts, runtime versions, React/TypeScript/Vite/Capacitor versions, Android/Gradle setup, package ID, version code/name and signing configuration.
4. Inspect the current Today page, reminder model/scheduler, notification integrations, permission handling, themes and shared components.
5. Identify unfinished, partially implemented, unintegrated and unverified approved tasks.
6. Record a baseline with cheap, relevant checks. Do not run expensive full suites repeatedly during small edits.
7. Reproduce important bugs where possible.

Maintain a task ledger with statuses:
- `NOT_STARTED`
- `IN_PROGRESS`
- `IMPLEMENTED_NOT_VERIFIED`
- `VERIFIED`
- `BLOCKED`

Each task needs an ID, description, affected files/modules, dependencies, status and verification evidence. Do not mark something verified from code inspection alone when runtime behaviour is required.

---

# 2. VISUAL NORTH STAR

Use the supplied BloomQuest visual reference image and the user's screenshots of the current Today page. The reference is a **design-language guide**, not a screen template to copy literally.

## Desired atmosphere

Warm, organic, premium, calm, encouraging, modern, human and cohesive. BloomQuest should feel like one connected life OS rather than a collection of unrelated feature cards.

Use a warm cream/off-white foundation, natural greens, restrained terracotta/orange accents, soft yellow highlights and meaningful semantic colours. Keep light and dark themes equally considered. Dark mode should use comfortable charcoal surfaces, not pure black everywhere.

Avoid:
- Neon gradients and excessive glassmorphism.
- Heavy shadows or blur on every component.
- Repeated nested cards and generic habit-tracker styling.
- Giant decorative headers that push actions below the fold.
- Excessive emoji as a substitute for a consistent icon system.
- Decorative charts that do not communicate useful information.
- Walls of statistics, repeated progress rings and arbitrary badges.
- One-off hardcoded styling when shared design tokens should be used.

Use shared semantic tokens for colours, typography, spacing, radii, elevation, icon sizes, touch targets, motion and safe-area spacing. Keep hierarchy clear: primary purpose, primary action, supporting context, secondary tools, advanced actions.

---

# 3. TODAY PAGE — COMPLETE HYBRID REDESIGN

The Today page is BloomQuest's daily command centre. Current screenshots show a warm visual direction but an overly tall, card-heavy and repetitive page. The header is crowded, the floating add action can collide with controls, and important daily sections are buried.

Redesign the actual information architecture and composition, not just CSS.

## 3.1 What Today must answer

- What matters most today?
- What should I do next?
- What time commitments are coming?
- Which reminders need attention?
- How am I progressing?
- How do I quickly add or open something?

Do not display every feature, metric, habit and life domain at full size simultaneously.

## 3.2 Proposed Today structure

Adapt this to actual app data and components while preserving all functionality.

### A. Compact identity/header

Possible content:
- BloomQuest identity/avatar.
- Level and compact XP indicator.
- Streak only if useful and not duplicated.
- Notification entry with unread indicator.
- Theme action if this is the established location.
- Overflow/settings.

Rules:
- Do not put every shortcut in the header.
- Do not show a large profile card that consumes excessive vertical space.
- Never let the floating + button overlap header controls.
- Give the title enough room.
- Move secondary actions into overflow or contextual locations.
- Use a predictable compact height.
- Respect Android status-bar and safe-area insets.
- On narrow screens, reflow deliberately rather than squeezing controls together.

### B. Daily greeting/context

Use a short time-aware greeting and restrained atmospheric accent. It may show a streak if meaningful. Do not let a large decorative hero dominate the first screenful.

### C. Today's focus

Show the selected focus/top priority, real progress, and one obvious action to open, continue or complete it. If none exists, show a useful empty state and a direct create/select action. Never invent progress.

### D. Next actions / Today queue

Combine the most useful next task, upcoming time block and reminder requiring attention. Prioritize by time and urgency. Do not repeat the same item in multiple sections without a clear contextual reason. Distinguish overdue items calmly.

### E. Quick actions

Provide concise access to high-frequency actions such as add task, time block, goal/milestone, learning item and reminder. Use consistent icons, labels, spacing and touch targets. Avoid an oversized grid of unrelated shortcuts.

### F. Schedule summary

Show the next relevant time block or a concise schedule preview, with a clear link to full Time Blocking. Do not embed a second full scheduler in Today.

Preserve planned-versus-actual tracking, including the existing example:
`outcome=completed, actual minutes=45, notes=`

Do not remove time-block relationships, completion state or notes.

### G. Pillar / life-balance overview

The current horizontally clipped cards consume too much space. Replace them with a compact readable summary, a small number of meaningful indicators and a clear route to Manage/full overview. Avoid a wall of progress rings. Handle new/untracked domains without implying that 0% means failure.

### H. Progression Lab targets

Show a limited number of relevant active targets with name, current value/target, unit and compact progress. Provide one obvious logging/increment action where relevant. Avoid making every row a large card. Make controls accessible and label them. Link to the full Progression Lab.

### I. Habits checklist

The current 16-item checklist is too tall for Today. Use progressive disclosure:
- A concise completion summary.
- A small selected/contextual subset of habits.
- A clear View all / Expand action.
- Quick completion controls.
- Readable decrement/current/target/increment controls for quantity-based habits.
- Clear indication that more habits exist.

Preserve every habit, its customization, daily completion and streak logic. Do not silently mark anything complete. The full list must remain accessible.

### J. Reflection and supporting modules

Keep journal, reflection, insights and other features accessible through concise previews or navigation. Do not force every module onto Today.

## 3.3 Composition rules

- Prioritize the first screenful.
- Avoid a long chain of identical white cards.
- Use whitespace intentionally.
- Group related content naturally.
- Align section titles and actions.
- Maintain consistent horizontal gutters.
- Avoid nested rounded rectangles unless hierarchy requires them.
- Do not use fragile fixed offsets for positioning.
- Keep the final scrollable content reachable above bottom navigation.
- The central add action must not cover content, tabs or header controls.
- Test realistic long titles, empty states and populated states.
- Keep forms usable when the Android keyboard is open.

## 3.4 Responsive acceptance

Test at 320, 360, 375, 390 and 412 CSS pixels, plus a larger Android viewport. Test both themes and larger system font/display scaling where available. No horizontal overflow, clipped controls, overlapping labels, hidden buttons or awkward wrapping.

---

# 4. REMINDER SYSTEM — NORMAL AND INTRUSIVE

Implement both modes as real, persistent, per-reminder settings.

## 4.1 Normal notification

A standard Android notification using appropriate notification channels and reminder content.

Expected:
- Appears in the notification shade according to Android settings.
- Uses configured sound/vibration where supported.
- Opens the correct reminder/app destination when tapped.
- Respects schedule, recurrence and existing offsets.
- Does not unexpectedly take over the screen.

## 4.2 Intrusive alarm-style reminder

An optional attention-grabbing alarm-style experience, explicitly selected by the user.

Where Android version, permission state, app eligibility and OS policy allow:
- Use the appropriate full-screen alarm notification/intent mechanism.
- In the foreground, show a dedicated in-app full-screen reminder experience.
- Use configured sound and vibration.
- Show reminder title and relevant details.
- Provide obvious Snooze and Dismiss actions.
- Respect configured snooze duration.
- Stop sound/vibration correctly on dismiss or snooze.
- Avoid duplicate alarms/notifications.
- Never trap the user in an uncloseable screen.

**Do not claim unrestricted overlay over every other app.** Android version, manufacturer behaviour, notification permission, full-screen intent eligibility and special access may restrict this behaviour.

## 4.3 Per-reminder selection

In reminder creation and editing, add a clear section:

**How should this reminder alert you?**
- Normal notification
- Intrusive alarm-style alert

Use a simple, aligned segmented selector, radio group or two clear option rows. Explain the difference briefly.

Requirements:
- Store the choice on each reminder.
- Persist it after restart.
- Editing other reminder fields must not reset it.
- Migrate existing reminders safely to `normal`.
- Do not make intrusive mode the default for old reminders.
- A global default may be a convenience, but individual reminder selection must override it.
- Do not bury the option or create an unnecessary wizard.

## 4.4 Sound, vibration and snooze

Preserve and improve existing sound functionality:
- App-provided sounds.
- User-selected ringtone/sound where Android APIs permit.
- Sound on/off.
- Vibration on/off.
- Configurable snooze duration.
- Existing reminder offsets and recurrence.
- Quiet hours if already supported.
- Graceful handling when a selected sound is unavailable.

Prevent double playback if notification and foreground handling both activate.

## 4.5 Android permissions and OS restrictions

Inspect the actual target SDK and Android implementation. Handle as applicable:
- `POST_NOTIFICATIONS` runtime permission on Android 13+.
- Exact alarm access using the correct API and eligibility rules.
- Full-screen intent permission/eligibility on Android 14+ and later.
- `SYSTEM_ALERT_WINDOW` only if a genuine overlay is necessary and policy-compliant.
- Notification channels and channel importance.
- Vibration API/permission behaviour.
- Boot rescheduling if already required by the product.
- Background/battery restrictions and manufacturer-specific behaviour.

Important:
- Prefer Android's appropriate full-screen alarm notification mechanism over an unrestricted overlay where possible.
- Do not request special access without a real user-visible need.
- Never bypass Android restrictions.
- Query actual permission state; do not infer that permission is granted because a request was launched.
- Explain why access is needed, what it enables and how to change it later.
- Provide a status refresh after returning from system settings.
- If declined, normal reminders must continue working.
- If intrusive mode is unavailable, explain the limitation and offer the best supported fallback.
- Do not repeatedly prompt.
- Handle permission revocation after the feature was enabled.

## 4.6 Reminder UX

Keep settings warm, clear and compact:
- Clear labels and concise explanations.
- Distinct but restrained icons.
- Consistent field spacing.
- Properly aligned switches and controls.
- Predictable button placement.
- Visible permission state.
- Preview/test action where appropriate.

Avoid huge settings cards, nested sheets, tiny controls, text wrapping beneath switches, duplicate settings without clear ownership, or a warning that looks like an enabled state.

## 4.7 Data and scheduling correctness

Inspect the existing model/migrations before changes. Extend the existing persistence layer; do not create a competing reminder database.

Represent, compatibly:
- Delivery mode (`normal` / `intrusive`).
- Sound and vibration preferences.
- Snooze configuration.
- Schedule and recurrence/offsets.
- Stable reminder identity.
- Completion/dismissal state.
- Existing quiet-hour settings where applicable.

Verify:
- No duplicate scheduling.
- Editing cancels/replaces old scheduled alerts.
- Deleting cancels pending notifications/alarms.
- Snoozing schedules exactly one next alert.
- Dismissal stops sound/vibration.
- Reboot behaviour follows existing requirements.
- Time-zone behaviour remains consistent.
- Existing reminders and user data remain intact.

## 4.8 Reminder test matrix

Test normal creation/delivery; intrusive creation/delivery where eligible; mode persistence; migration default; edit time; edit mode; delete; snooze; dismiss; sound off; vibration off; denied/granted/revoked permissions; foreground/background; reboot if supported; multiple reminders close together; duplicate prevention; and fallback when full-screen intent is unavailable.

Clearly distinguish automated tests from manual Android-device verification.

---

# 5. SHARED UI, HEADER, NAVIGATION AND QUICK ADD

Audit shared components so fixes are consistent across the app.

## Header
- Compact responsive composition.
- Separate identity from screen-specific controls.
- Align title and actions.
- Move secondary actions to overflow.
- No arbitrary absolute positioning.
- No wrapping/collisions on narrow screens.
- Accessible labels.
- Correct safe-area handling.
- Do not force identical header content on every screen.

## Bottom navigation
- Preserve approved main destinations.
- Align labels/icons.
- Keep central add action distinct but not intrusive.
- Prevent add button from covering tabs/content.
- Respect gesture navigation and safe areas.
- Add sufficient bottom content inset.
- Verify narrow widths and font scaling.

## Quick Add / Action Sheet
- Group related actions.
- Use short, clear labels.
- Avoid unnecessary full-width stacked buttons.
- Fit viewport and keyboard.
- Comfortable touch targets.
- No nested-sheet confusion.
- Every visible action must work.

Audit dialogs, sheets, buttons, tabs, chips, selectors, inputs, date/time pickers, progress indicators, empty/loading/error states.

---

# 6. VISUAL QA — ACTUAL RENDERED APPLICATION

Do not mark visual QA complete from source inspection alone. Inspect actual rendered screens at mobile sizes, preferably in Android WebView as well as browser preview.

Inspect:
- Today.
- Tasks.
- Time Blocking.
- Goals.
- Growth.
- Skills/habits.
- Future Learning / Learning Roadmap.
- Orbital Mind Map.
- Growth Lab / Looks & Life Maxing.
- Things I Want To Do.
- Progression Lab.
- Insights / Analytics.
- Journal / Reflection.
- Reminders.
- Reminder creation/editing.
- Intrusive reminder experience.
- Settings.
- Quick Add / Action Sheet.
- Global header and bottom navigation.

Look for:
- Cramped headers and overlapping controls.
- Misaligned icons and inconsistent button sizes.
- Bad text wrapping, clipping and horizontal overflow.
- Inconsistent gutters and excessive card nesting.
- Repeated information and awkward empty space.
- Fixed elements covering content.
- Modal/sheet overflow and keyboard obstruction.
- Theme/contrast problems.
- Tiny touch targets.
- Safe-area defects.
- Broken loading, empty and error states.
- Layout shifts.
- Unreadable visualizations.

Test 320, 360, 375, 390 and 412px; portrait; both themes; long titles; empty and populated data; keyboard open; larger text where available.

For each critical screen record viewport, theme, state, defect, fix and verification method. Save before/after screenshots if the environment supports it. Never claim device inspection if only browser preview was available.

---

# 7. ORBITAL MIND MAP AND PERFORMANCE

The Orbital Mind Map has previously been reported as buggy and poorly optimized. Include it even if a prior task list says the redesign is complete.

Inspect node positions, relationships, connections, collision/overlap, canvas/SVG/DOM sizing, centering, pan/zoom, touch gestures, selection, detail navigation, label readability, responsive scaling, re-renders, event listener lifecycle, memory and animation cost.

Do not show all nodes simultaneously if that makes the map unreadable. Use grouping, progressive disclosure, sensible zoom or focus-on-selection while preserving underlying relationships.

Inspect other expensive visualizations, charts, heatmaps and lists too.

Optimize actual bottlenecks:
- React render frequency.
- Expensive calculations.
- List rendering.
- Asset loading.
- Animation and blur/shadow cost.
- Event listener cleanup.
- Timers/background tasks.
- Memory leaks.
- Storage operations.
- Offline startup.
- Android WebView behaviour.

Preserve local-first operation, PWA/offline behaviour, IndexedDB/Capacitor persistence, existing Firebase integration, local AI, optional online resources with clear privacy indication, backups and user-created data. Do not add dependencies without justification.

---

# 8. FINISH REMAINING APPROVED TASKS

Inspect the master plan and checkpoint. Complete approved tasks that are not started, partially implemented, unintegrated or unverified. Do not invent new scope or silently skip work.

Preserve all approved product requirements, including tasks, reminders, goals, time blocking, learning roadmap, skills, growth domains, Things I Want To Do, analytics, reflection, workout timers and local-first AI.

If genuinely blocked:
1. Complete independent work.
2. Record the exact blocker and evidence.
3. Record attempts and remaining work.
4. Do not label it complete.

---

# 9. IMPLEMENTATION ORDER — COHERENT CHUNKS

Work in two or three related tasks per chunk. If a chunk is too large, split it further.

1. **Repository recovery/baseline:** docs, Git, current state, audit, remaining task ledger.
2. **Today architecture:** redesign hierarchy, reduce repetition and card nesting, preserve feature access.
3. **Today responsive polish:** header, quick actions, schedule, pillars, targets, habit summary; verify sizes/themes.
4. **Reminder model and normal mode:** migration, per-reminder selection, standard notifications.
5. **Intrusive mode and Android access:** full-screen/alarm experience where supported, permission explanation, snooze/dismiss/sound/vibration and fallback.
6. **Reminder lifecycle:** edit/delete/reschedule, duplicate prevention, permission changes, reboot if supported, foreground/background tests.
7. **Shared UI:** header, bottom navigation, Quick Add, sheets/dialogs and other high-impact defects.
8. **Orbital Mind Map/performance:** rendering, layout, gestures, navigation, optimization.
9. **Remaining approved tasks:** integration and verification.
10. **Final QA/release:** checks, visual inspection, Android APK, checkpoint and delivery.

At each chunk end, update the checkpoint and task ledger. Do not begin unrelated later chunks before the current chunk is implemented and checked.

---

# 10. TESTING AND VERIFICATION

Use targeted checks during implementation. Avoid expensive full suites after tiny CSS/copy changes. At final release run appropriate broader checks.

Required as applicable:
- TypeScript.
- Lint.
- Production Vite build.
- Relevant unit tests.
- Reminder migration/scheduling tests.
- UI/component tests.
- Integration/regression tests.
- Android Gradle build.
- APK metadata validation.
- Mobile smoke test where available.

Do not weaken tests to make them pass. For failures, distinguish pre-existing from introduced, diagnose regressions and record environment blockers.

Report exact commands and actual results. Label each check `PASSED`, `FAILED`, `NOT RUN` or `BLOCKED`.

---

# 11. FINAL ANDROID APK — EXPLICITLY AUTHORIZED

The user explicitly authorizes the final APK build after implementation and verification.

Requirements:
1. Build from the latest corrected source.
2. Ensure latest web assets are copied/synced into Android.
3. Preserve existing package/application ID.
4. Preserve signing configuration.
5. Avoid unnecessary version identity changes.
6. Produce an installable `.apk`, not only an `.aab`.
7. Use a build variant the user can install, based on available signing configuration.
8. Confirm exact output path and non-zero file size.
9. Inspect package ID, version name, version code and build variant.
10. Verify installability where possible; install/smoke-test if a device/emulator is available.
11. Record any limitation honestly.

The user wants the actual APK download. Do not merely push it to GitHub. Do not upload to Catbox or another external host without separate authorization. Do not fabricate a sandbox link. If direct attachment is impossible, explain why and give the verified output path and a practical retrieval method. Never claim an APK exists if only a web build or Android bundle exists.

---

# 12. CROSS-SESSION / CROSS-ACCOUNT CONTINUITY

Update existing canonical files rather than creating confusing duplicates. Maintain:

## `BLOOMQUEST_CHECKPOINT.md`
Include project/repository, branch/commit, current phase, last completed chunk, in-progress chunk, exact next action, completed/remaining tasks, known defects, changed files, tests/results, build/APK status, uncommitted changes and risks.

## `BLOOMQUEST_CHANGELOG.md`
Record date, chunk/task ID, summary, files/modules, behaviour changes, tests/evidence and limitations.

## `BLOOMQUEST_REMAINING_TASKS.md`
Maintain task statuses: `NOT_STARTED`, `IN_PROGRESS`, `IMPLEMENTED_NOT_VERIFIED`, `VERIFIED`, `BLOCKED`. Do not delete incomplete tasks to make the project appear finished.

## `BLOOMQUEST_RELEASE_NOTES.md`
Record Today redesign, reminder modes/permissions, bug fixes, performance improvements, compatibility notes, known limitations and APK metadata/path.

At the end of every chunk:
1. Update checkpoint.
2. Update task ledger.
3. Record files changed.
4. Record checks and results.
5. State exact next action.
6. Save changes in the repository.
7. Do not rely on chat-only notes.

At the beginning of a new session:
1. Read checkpoint.
2. Read master guide and relevant design/task docs.
3. Inspect Git status and latest commit.
4. Verify the stated current state.
5. Continue from exact next task.
6. Do not repeat completed work unless verification reveals a defect.

A new AI must be able to continue from the repository alone.

---

# 13. FINAL ACCEPTANCE CHECKLIST

## Today
- [ ] Hybrid Today direction implemented.
- [ ] Clear daily command-centre hierarchy.
- [ ] Compact responsive header.
- [ ] No floating add-button collisions.
- [ ] Focus, next actions and quick actions work.
- [ ] Schedule preview links to Time Blocking.
- [ ] Pillar summary is compact and readable.
- [ ] Progression targets are useful and correctly aligned.
- [ ] Habits use progressive disclosure.
- [ ] All habits remain accessible.
- [ ] No fake progress or placeholder data.
- [ ] Bottom navigation does not obscure content.

## Reminders
- [ ] Normal mode works.
- [ ] Intrusive mode works where supported.
- [ ] Per-reminder mode selection persists.
- [ ] Existing reminders migrate safely to normal.
- [ ] Sound and vibration controls work.
- [ ] Snooze and dismiss work.
- [ ] Edit/delete/reschedule work.
- [ ] Duplicate alerts prevented.
- [ ] Permission states are accurate.
- [ ] Permission explanation and status refresh work.
- [ ] Denied/revoked permission fallback works.
- [ ] Android restrictions respected.
- [ ] No misleading promise of unrestricted overlay behaviour.

## QA and release
- [ ] Critical screens visually inspected.
- [ ] 320–412px layouts checked.
- [ ] Both themes checked.
- [ ] Overflow, clipping and alignment defects resolved.
- [ ] Dialogs/sheets fit and keyboard does not hide critical actions.
- [ ] Touch targets are practical.
- [ ] Orbital Mind Map stable and usable.
- [ ] Performance hotspots addressed.
- [ ] Offline/persistence and user data preserved.
- [ ] Remaining approved tasks completed or explicitly blocked.
- [ ] Test results recorded.
- [ ] APK built from latest corrected code.
- [ ] APK metadata/file verified.
- [ ] APK delivered or retrieval limitation explained.
- [ ] Checkpoint, changelog, task ledger and release notes updated.
- [ ] Cross-session handoff is self-contained.

---

# 14. REQUIRED FINAL RESPONSE

Provide an evidence-based release report:
1. Today redesign changes and affected components.
2. Normal/intrusive reminder behaviour and per-reminder selection.
3. Android permissions required and actual status/limitations.
4. Screens and viewport sizes actually inspected.
5. Important bugs fixed.
6. Performance improvements.
7. Remaining tasks: completed, blocked and not run.
8. Exact test commands and results.
9. Android build variant, package ID, version name and version code.
10. APK filename, verified size and direct downloadable artifact.
11. Checkpoint/changelog paths and exact next action if anything remains.

Do not write “everything is complete” without evidence. Clearly state unresolved blockers.

---

# START NOW

Read the repository and checkpoint. Establish the baseline. Implement in controlled chunks.

**Selected Today direction: HYBRID. Selected reminder behaviour: BOTH NORMAL AND INTRUSIVE, selectable per reminder. Required final deliverable: corrected application and a verified, directly downloadable Android APK.**

Do the actual work. Do not stop at planning, mockups, reports or partial code changes.
