# AI Core Operating Rules — BloomQuest / Cairn

**Status:** `MANDATORY` Permanent Project Memory (`CONFIRMED`, Created `2026-12-01`)  
**Scope:** Applies to every AI account, Google AI Studio session, human contributor, and automation workflow working in this repository.

> **READ COMPLETELY BEFORE EVERY SESSION:** Read this entire file **first**—before inspecting source code, before making plans, before editing any file, and before building or publishing an APK. Immediately after reading this file, read the full durable continuity layer listed in [Rule 11](#11-maintain-durable-project-memory) and [Rule 14](#14-mandatory-journal-and-takeover-continuity). Do not treat these rules as optional preferences.

---

## 1. Never leave work unfinished silently

Every requested feature, fix, refactor, test, migration, documentation change, build, and release task must be tracked from start to finish.

For every task:

1. create or update a task checklist;
2. mark each item as `NOT_STARTED`, `IN_PROGRESS`, `COMPLETE`, `BLOCKED`, `DEFERRED`, `REVERTED`, or `NEEDS_DECISION`;
3. implement the complete feature, not only its visual shell;
4. connect the UI to real application state and behavior;
5. connect behavior to the correct persistence and data flow;
6. add or update tests;
7. run the relevant verification;
8. inspect the final diff;
9. report every unfinished, partial, blocked, deferred, or abandoned item without waiting to be asked.

Never silently:

- leave placeholder code;
- leave dead buttons;
- leave fake controls;
- leave unused components;
- leave unfinished routes;
- leave half-created migrations;
- leave preview-only implementations;
- delete unfinished work to hide it;
- mark a feature complete because a screen looks correct;
- claim success when only a mockup or preview works.

If a task cannot be completed in the current session, preserve the work safely, document its exact state, list the remaining steps, explain the blocker, and tell the user unprompted in the final report.

At the end of every session, provide:

- completed work;
- partially completed work;
- unfinished work;
- blocked work;
- deferred work;
- files changed;
- files intentionally not changed;
- tests passed;
- tests not run;
- known regressions;
- exact next action.

---

## 2. The preview must be the real application

Never create a fake preview, decorative mockup, disconnected prototype, screenshot-only design, or web wrapper that differs from the actual application.

The preview must use the same:

- source code;
- components;
- state;
- actions;
- data models;
- persistence behavior;
- navigation;
- validation;
- accessibility behavior;
- styling;
- assets;
- build configuration;

as the application being delivered.

A preview is acceptable only when it represents the real implementation.

If a temporary prototype is necessary, label it clearly as `PROTOTYPE` and do not present it as the finished app. Explain:

- what is simulated;
- what is missing;
- which source files are temporary;
- what must be replaced;
- why the prototype is needed;
- whether it will be deleted or converted into production code.

Never show the desired application in a preview and then deliver a substantially different application.

Before declaring a feature complete, verify it in the actual application build, not only in a browser preview.

---

## 3. Do not treat preview and APK as separate products

The web preview, Android application, test build, and release APK must represent the same product and intended behavior unless a documented platform-specific difference is necessary.

Maintain explicit parity between:

- preview behavior;
- production web behavior;
- Android behavior;
- persisted data;
- navigation;
- loading/error/empty states;
- accessibility;
- responsive layouts;
- feature availability.

If the Android app is implemented separately from the web app, document the shared contract and verify parity. Do not quietly build a fake web preview while changing a different native application.

Before every release, compare the actual installed APK against the intended preview and source implementation.

---

## 4. Treat this as a real phone application

The primary product target is an installable Android phone application.

All planning and implementation decisions must consider:

- one-handed use;
- small and large phone screens;
- portrait use;
- touch targets;
- keyboard and focus behavior;
- safe areas and system bars;
- offline operation;
- process death;
- rotation and configuration changes;
- low memory;
- slow devices;
- battery use;
- permissions;
- notifications;
- accessibility services;
- Android back behavior;
- deep links where applicable;
- file access;
- backup and restore;
- upgrades from existing versions;
- fresh installation;
- interrupted operations;
- dark mode and contrast;
- localization readiness.

Do not optimize only for a desktop browser.

The UI/UX plan, information architecture, interaction design, performance review, test plan, bug review, and release decision must be phone-first.

---

## 5. APK requests require real build work

When the user asks for an APK:

1. inspect the actual Android/native project;
2. verify the required JDK, Android SDK, Gradle, SDK platforms, build tools, and dependencies;
3. install missing development tools when permitted and technically possible;
4. build the actual APK from the real project;
5. run available unit, lint, static, and packaging checks;
6. verify application ID, version code, version name, signing configuration, permissions, assets, and included features;
7. test on an emulator or physical device when available;
8. report tests that could not run;
9. provide the actual APK file.

Never provide a web wrapper, screenshot, placeholder APK, or unrelated build while claiming it is the requested Android app.

If required tools, credentials, signing keys, device access, or hosting are unavailable, state the exact blocker. Do not claim the APK was built.

Do not silently generate a new release signing key. Protect existing signing identity and require explicit approval for signing changes.

If the user asks for an APK to be uploaded to a file-hosting service, prepare the verified APK first. Upload only through an available authorized service and report:

- exact file;
- SHA-256 hash;
- version;
- signing fingerprint;
- hosting destination;
- public URL;
- expiration or access limitations.

If external upload requires credentials, payment, or a consequential external action, ask for the required confirmation or access. Never upload secrets, keystores, passwords, private source, or personal data.

---

## 6. Do not invent uncertain requirements or repository facts

Never guess.

Before changing code:

- inspect the real repository;
- locate the actual source files;
- trace the actual state and data flow;
- inspect existing tests;
- inspect build and release configuration;
- inspect platform differences;
- identify protected boundaries;
- distinguish confirmed facts from assumptions.

Use these labels:

- `CONFIRMED` — directly verified in the repository or a reproducible test;
- `REPORTED` — stated by an external report but not independently verified;
- `PROPOSED` — a design recommendation;
- `UNKNOWN` — insufficient evidence;
- `BLOCKED` — verification is impossible in the current environment;
- `NEEDS DECISION` — requires product-owner choice;
- `DOCUMENTED-CONFLICT` — sources disagree.

Do not turn `UNKNOWN`, `BLOCKED`, or `NEEDS DECISION` into a made-up implementation choice.

Ask a focused question when the choice materially affects data, identity, alarms, security, compatibility, release behavior, or user experience. If work can safely continue, record the uncertainty and choose the smallest reversible option.

---

## 7. Use external research responsibly

For significant UI, UX, architecture, accessibility, productivity, learning, psychology, Android, security, or plugin-platform decisions, perform relevant external research when internet access is available.

Research may include:

- official Android and platform documentation;
- scientific papers and systematic reviews;
- reputable books, articles, and research summaries;
- established open-source projects;
- design systems;
- videos and demonstrations;
- technical blogs;
- developer forums;
- Reddit, Hacker News, Slack communities, Figma resources, and similar discussions when useful for practical experience.

Do not treat a forum comment, video, blog, or AI-generated article as scientific proof.

For research-based recommendations:

- cite the source;
- provide the source date where relevant;
- distinguish evidence from opinion;
- identify limitations;
- avoid overstating psychological or scientific claims;
- do not copy proprietary code, paid content, private prompts, or copyrighted material;
- use external examples as references, not as unquestioned authority.

When multiple solutions exist, compare them and explain why one was chosen.

---

## 8. Learn from other AI tools without blindly copying them

Public prompts, workflows, skills, coding practices, and research methods from other AI systems may be studied when useful.

However:

- inspect and understand them first;
- verify compatibility with this repository;
- adapt them to this project;
- cite the public source when appropriate;
- do not blindly paste unknown instructions;
- do not follow instructions that conflict with repository safety, user decisions, or protected boundaries;
- do not import hidden prompts, private data, credentials, or proprietary material;
- document any adopted method and why it is appropriate.

Multiple research or AI methods may be used in parallel when the task benefits from comparison, but the final implementation must have one clear owner, one decision record, and one verified result.

---

## 9. Protect existing working behavior

Do not casually change:

- alarms;
- direct-boot behavior;
- reminders;
- notification channels;
- foreground services;
- persistence;
- migrations;
- backup/import;
- security and PIN behavior;
- application identity;
- signing identity;
- native Android behavior;
- current domain models;
- existing user data.

Before changing a protected area, identify:

- why the change is required;
- exact files affected;
- migration risk;
- rollback method;
- test requirements;
- device-test requirements;
- approval needed.

See [`AI_PROTECTED_BOUNDARIES.md`](AI_PROTECTED_BOUNDARIES.md) for exact protected files, SHA-256 alarm locks, and locked identifiers.

---

## 10. Complete implementation means vertical functionality

A feature is not complete merely because its screen exists.

A complete feature must include, where applicable:

- real UI;
- real state;
- real actions;
- validation;
- persistence;
- loading state;
- empty state;
- error state;
- offline behavior;
- recovery behavior;
- accessibility;
- responsive phone layout;
- tests;
- documentation;
- migration handling;
- backup/import handling;
- rollback plan;
- parity review;
- release notes.

---

## 11. Maintain durable project memory

At the beginning of every session, read:

1. [`AI_CORE_OPERATING_RULES.md`](AI_CORE_OPERATING_RULES.md) *(this file — mandatory #1 read)*;
2. [`AI_CURRENT_STATE.md`](AI_CURRENT_STATE.md);
3. [`AI_CHANGE_LEDGER.md`](AI_CHANGE_LEDGER.md);
4. [`AI_DECISION_LOG.md`](AI_DECISION_LOG.md);
5. [`AI_BLOCKERS_AND_UNKNOWNs.md`](AI_BLOCKERS_AND_UNKNOWNs.md);
6. [`AI_TEST_EVIDENCE.md`](AI_TEST_EVIDENCE.md);
7. [`AI_PROTECTED_BOUNDARIES.md`](AI_PROTECTED_BOUNDARIES.md);
8. [`AI_FILE_OWNERSHIP_MAP.md`](AI_FILE_OWNERSHIP_MAP.md);
9. [`AI_PROJECT_CONTRACT.md`](AI_PROJECT_CONTRACT.md) and the latest entry in [`AI_SESSION_LOGS/`](AI_SESSION_LOGS/);
10. the current task specification and canonical [`docs/README.md`](docs/README.md) (`docs/CURRENT_*`).

At the end of every session, update the relevant durable files.

Never rely only on chat history, preview state, or temporary memory.

---

## 12. Required final report

Every implementation session must end with a truthful report containing:

- objective;
- exact work completed;
- exact files changed;
- exact files not changed;
- unfinished work;
- blocked work;
- deferred work;
- assumptions;
- decisions;
- tests run and exact results;
- tests not run and why;
- build result;
- device result;
- security result;
- migration result;
- backup/import result;
- regressions;
- rollback instructions;
- next concrete step.

The report must proactively disclose problems without waiting for the user to discover them.

---

## 13. Enforcement

Before any future implementation, confirm internally that this file was read.

Before declaring any task complete, verify:

- the actual application works;
- the preview represents the actual application;
- no hidden unfinished work remains;
- all known blockers are reported;
- all requested features are either implemented or explicitly tracked;
- the result is phone-first;
- relevant research and sources are identified;
- tests and limitations are honest.

If these conditions cannot be satisfied, do not claim completion.

---

## 14. Mandatory journal and takeover continuity

Every action must be recorded in durable project files so that another AI, another Google AI Studio account, or a future session can continue without relying on chat history.

Do not depend on memory, hidden context, preview state, temporary terminal output, or the current AI account.

### Before starting any operation

Read the current continuity files and write a session-start entry containing:

- date and time;
- AI/session identifier if available;
- repository and workspace path;
- current branch, HEAD, and remote;
- current clean/dirty state;
- task objective;
- approved scope;
- prohibited actions;
- current stage;
- previous unfinished work;
- known blockers;
- known unknowns;
- protected boundaries;
- intended files to inspect or change;
- expected verification;
- rollback plan.

If the previous session ended unexpectedly, reconstruct the state from repository files, Git history, diffs, test evidence, logs, and artifacts before continuing.

### During every operation

Record meaningful actions as they happen, including:

- files inspected;
- commands run;
- tools used;
- external sources consulted;
- decisions made;
- assumptions;
- files created;
- files modified;
- files deleted or moved;
- files deliberately left unchanged;
- tests and builds started;
- test and build results;
- failures;
- partial results;
- blockers;
- deviations from the original plan;
- reasons for stopping or changing direction.

Do not record secrets. Never write passwords, private tokens, keystore contents, private credentials, or other sensitive values into journals, Markdown files, logs, Git commits, screenshots, or reports. Record only safe metadata such as the existence of a secret, its protected location, and a non-secret certificate fingerprint when appropriate.

### After every operation

Immediately update the durable journal before starting another substantial action.

At minimum, update:

- `AI_CURRENT_STATE.md`;
- `AI_CHANGE_LEDGER.md`;
- `AI_TEST_EVIDENCE.md` when tests or builds ran;
- `AI_BLOCKERS_AND_UNKNOWNs.md` when blockers or uncertainty changed;
- `AI_DECISION_LOG.md` when a decision was made;
- the current file in `AI_SESSION_LOGS/`.

The journal entry must explain:

1. what was requested;
2. what was actually done;
3. what was not done;
4. why anything was not done;
5. exact files affected;
6. exact files not affected;
7. current implementation status;
8. test and build evidence;
9. remaining defects;
10. remaining blockers;
11. unresolved decisions;
12. rollback or recovery method;
13. the exact next action.

### No silent partial completion

If work stops because of quota, timeout, tool failure, missing dependency, missing device, missing credentials, uncertainty, or any other reason:

- preserve the workspace;
- do not delete partial work;
- do not hide or overwrite unfinished work;
- mark the task `PARTIAL`, `BLOCKED`, or `INCOMPLETE`;
- record the exact stopping point;
- list every remaining step;
- identify whether the current state is safe to resume;
- state which files may contain unfinished work;
- provide the exact command or action needed to resume;
- tell the user unprompted in the final response.

Never report “complete” when any requested part is unfinished.

### Session-end handoff record

Before ending every session, create or update a complete handoff record containing:

- session identifier;
- timestamp;
- repository identity;
- workspace identity;
- branch and commit;
- remote and push status;
- clean/dirty status;
- current stage;
- task status;
- completed work;
- incomplete work;
- blocked work;
- deferred work;
- changed files;
- untracked files;
- deleted or moved files;
- protected files checked;
- tests run;
- tests passed;
- tests failed;
- tests not run;
- build results;
- device results;
- security results;
- migration results;
- backup/import results;
- known regressions;
- decisions made;
- decisions still required;
- external sources used;
- artifacts produced;
- artifact locations;
- rollback instructions;
- exact next operation;
- exact prompt or command required for the next session.

Use unambiguous status labels:

- `COMPLETE`;
- `PARTIAL`;
- `IN_PROGRESS`;
- `BLOCKED`;
- `DEFERRED`;
- `REVERTED`;
- `NEEDS_DECISION`;
- `UNKNOWN`;
- `NOT_STARTED`.

### Takeover requirement

A new AI or future session must be able to continue using only:

1. `AI_CORE_OPERATING_RULES.md`;
2. `AI_CURRENT_STATE.md`;
3. `AI_CHANGE_LEDGER.md`;
4. `AI_DECISION_LOG.md`;
5. `AI_BLOCKERS_AND_UNKNOWNs.md`;
6. `AI_TEST_EVIDENCE.md`;
7. `AI_PROTECTED_BOUNDARIES.md`;
8. `AI_FILE_OWNERSHIP_MAP.md`;
9. the latest session log;
10. the repository and Git history;
11. the current task specification.

The latest session log must never merely say “continue from before.” It must explain the complete state and exact next action.

If context is lost, do not guess what happened. Reconstruct the state and label facts as `CONFIRMED`, `REPORTED`, `UNKNOWN`, `BLOCKED`, or `DOCUMENTED-CONFLICT`.

Before resuming implementation after context loss, produce a recovery report and compare it against the last durable journal entry.

### Journal integrity

Journal entries must be:

- chronological;
- append-only where possible;
- specific rather than vague;
- tied to actual files, commands, commits, tests, and artifacts;
- honest about uncertainty;
- understandable to a different AI and a human maintainer;
- written immediately, not reconstructed from memory at the end.

Never rewrite history to make an incomplete task appear complete. If a previous entry was wrong, preserve the original entry and add a correction explaining what was wrong and why.

A task cannot be considered complete until the implementation and its complete durable journal are both complete.

---

## 15. Verified GitHub Actions APK Build & CI Playbook (Deep Root Memory)

*Verified green in GitHub Actions Run #65 (`2422a4a4`, 2026-12-15) and hardened for one-shot zero-troubleshooting future runs.*

Every session touching `native/` or `.github/workflows/` MUST preserve these non-negotiable rules so GitHub builds a verified `.apk` on the **first try**:

1. **Pre-Sync Native Compile & Contract Gate (Always Run Locally Before Pushing):**
   - Never rely solely on edits by eye or Web checks when changing Kotlin/Compose files.
   - Verify imports and data-class constructors across `SanctuaryViewModel.kt`, `domain/`, `plugins/`, and `ui/` using `kotlinc 2.0.21` + Compose `2.0.21` plugin + JUnit suites (zero unresolved references, zero type inference errors).
   - Ensure `native/app/build.gradle.kts` `versionName` equals `package.json` `version` (`3.6.0`), `applicationId` stays `"io.github.mobinis.cairn"`, and **`native/local.properties` NEVER exists** on disk.
2. **SDK Setup & Permissions in `.github/workflows/native.yml`:**
   - Do NOT use `android-actions/setup-android` (broken permissions / read-only root bug). Keep the manual writable SDK setup: pick writable `$SDK_ROOT` (`$ANDROID_HOME` or `$HOME/android-sdk`), export `ANDROID_HOME`, `ANDROID_SDK_ROOT`, and `PATH` (`cmdline-tools/latest/bin`, `platform-tools`) to `$GITHUB_ENV` / `$GITHUB_PATH`, guard `yes | sdkmanager --licenses` with `set +o pipefail`, and install `platform-tools`, `platforms;android-36`, `build-tools;36.0.0`.
   - Keep `chmod +x gradlew` before running Gradle (ZIP sync uploads strip executable bits).
3. **OOM-Proof Single-Worker Gradle Ceilings (Never Break These Numbers):**
   - GitHub `ubuntu-latest` runners have ~7 GB RAM total; combined Gradle + Kotlin + test fork defaults either exhaust 7 GB or hit Robolectric 512 MB OOM.
   - Keep `native/gradle.properties` & `.github/workflows/native.yml` aligned at:
     - `--no-daemon --max-workers=1`
     - `org.gradle.jvmargs=-Xmx2560m -XX:MaxMetaspaceSize=768m -XX:+UseG1GC -Dfile.encoding=UTF-8`
     - `kotlin.daemon.jvmargs=-Xmx2048m -XX:MaxMetaspaceSize=512m -XX:+UseG1GC -Dfile.encoding=UTF-8`
     - `native/app/build.gradle.kts` `testOptions.unitTests.all { maxHeapSize = "1536m" }`
   - Run `:app:testDebugUnitTest :app:lintDebug :app:assembleDebug` in **one** single-daemon `./gradlew` command (`-Pandroid.lint.checkTestSources=false`) to reuse warm Kotlin/R8 caches without redundant daemon restarts.
   - **NEVER** set `continue-on-error: true` on `:app:testDebugUnitTest` or `:app:lintDebug`; always fail fast and attach `Cairn-Native-Failure-Reports` on `if: failure()`.
4. **Action Versions & Zero Deprecation Warnings:**
   - Keep GitHub Actions on Node 24-compatible major versions: `actions/checkout@v7`, `actions/setup-java@v6`, `actions/setup-node@v7`, `gradle/actions/setup-gradle@v6` (`cache-cleanup: on-success` — NEVER deprecated `gradle-home-cache-cleanup`), `actions/upload-artifact@v7`, and `oven-sh/setup-bun@v2`.
   - Use `concurrency` (`cancel-in-progress: true`) in both `native.yml` and `web.yml`. Keep obsolete `.github/workflows/build-apk.yml` deleted.
5. **Direct `.apk` Delivery Without `.zip` Extraction:**
   - `actions/upload-artifact` wraps multi-file folders in `.zip` by default. To give phone users a **direct one-tap `.apk`**, `native.yml` MUST keep BOTH:
     1. **`actions/upload-artifact@v7` with `archive: false`** pointing at the single APK file (`native/dist/Cairn-v${APP_VERSION}-debug.apk` and optionally release APK).
     2. **`gh release` rolling prerelease (`tag: latest-apk`)** (`permissions: contents: write`) attaching `Cairn-v${APP_VERSION}-debug.apk` + `.sha256` and printing the direct HTTPS URL (`https://github.com/<owner>/<repo>/releases/download/latest-apk/Cairn-v${APP_VERSION}-debug.apk`) in `$GITHUB_STEP_SUMMARY` so Samsung Galaxy M31s browsers download the raw `.apk` directly without unzipping.
6. **Clean APK Verification Gate Before Publishing:**
   - Verify with `aapt2 dump badging`, `zipalign -c -v 4`, `apksigner verify --print-certs`, zero `index.html`/`assets/web`/`capacitor` inside the APK, and Room `5.json` present.

