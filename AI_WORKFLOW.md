# AI_WORKFLOW.md: how every AI session works on this repo

Applies to every session, on any account, in any tool. `HANDOFF.md` says **what** to build. This file says **how** to work.

## Core ideas

- **The repo is the memory.** You remember nothing from earlier sessions. Everything the next session needs must be committed and pushed.
- **One session at a time.** The user runs sessions on different accounts, one after another. If the user tells you another session is running, stop and ask.
- **Your quota can end at any moment.** Unpushed work is lost work.
- **Be honest.** Say exactly what was built, what was tested, and what was not.

## 1. Start of every session (in this order)

In **AI Studio** (no git)? Use the "AI Studio mode" section at the end of this file instead of steps 1 and 2.

1. Make sure you can push to the repo. Use the GitHub connection your tool offers. Never ask the user to paste a password or token into chat, and never write one into a file. If you have no push access, stop and tell the user in one message.
2. Pull the latest. Check out branch `native-rewrite`. If it does not exist yet, tag the current default branch as `backup-before-native-rewrite`, push the tag, then create the branch from it.
3. Read, in order: this file, `HANDOFF.md`, the newest file in `docs/sessions/`, then `docs/PARITY.md` and `docs/ARCHITECTURE.md` if they exist.
4. Run the build and the tests once to see the real state. Do not trust old notes over what the code does.
5. If the last session left a `wip:` commit or a broken build, fix that first.
6. Tell the user in 5 short lines: where the last session stopped, what you will do now, and anything blocking you. Then start. Do not wait for a reply unless you are blocked.

## 2. While working

Loop: pick the next unfinished item in the current chunk, implement it, build and test it, tick it in `docs/PARITY.md`, commit, push. Repeat.

- Commit messages start with the chunk: `chunk2: port streak logic and tests`.
- Push after every commit. Before pushing, run `git pull --rebase`. If there is a conflict, resolve it carefully. If you are unsure, stop and ask. **Never force push.**
- Keep every commit buildable. If you must save unfinished work, commit it as `wip: ...`, and write in the session log that the build is broken and how to fix it.
- Do not silently drop a feature, change the design, or change the plan. If something in `HANDOFF.md` is wrong or impossible, tell the user and write the reason in the session log.
- Add decisions to `docs/ARCHITECTURE.md` with the date. Do not rewrite other people's decisions without saying why.
- Work only inside the current chunk. Do not start the backlog.

## 3. Quota protocol

Assume the session can end suddenly.

- Commit and push at least after every finished sub-task.
- When you think you have used most of your quota, or you see a warning, **stop starting new work**. Write the session log, update the chunk table in `HANDOFF.md`, and push. Do this early, not last.
- Never begin a large risky change (big refactor, dependency upgrade) near the end of a session.

## 4. End of every session (always)

1. Everything committed and pushed to `native-rewrite`. (AI Studio mode: synced to GitHub and showing "in sync", see the last section.)
2. New file `docs/sessions/YYYY-MM-DD_HHMM_<short-tag>.md`. One new file per session. **Never edit another session's log.** This stops conflicts between accounts. Use this template:

```
# Session YYYY-MM-DD HH:MM <tag>
Tool/account tag: (for example "ai-studio acct B")
Chunk: (1/2/3/4)  Last commit: <hash>
## Done
- ...
## Tested
- Unit tests: pass/fail, how many
- On a real phone: yes/no (what exactly)
## Not done / next steps (in order)
1. ...
## Broken or risky
- ...
## Decisions made
- ...
## Questions for the user
- ...
## APK (if any)
- Name, version, source commit, SHA-256, download link, tested on phone: yes/no
```

3. Update only the **chunk table** at the bottom of `HANDOFF.md` (status and one line of notes). Do not rewrite the rest of `HANDOFF.md` unless the user asks.
4. Send the user a summary: 5 lines or fewer.

## 5. Building and testing

- Before pushing or syncing to GitHub, verify Kotlin changes with `kotlinc 2.0.21` + JUnit suites locally and run Web verification (`npm run verify:alarm-lock && npm test && npm run lint && npm run build`). Never leave `native/` broken.
- **Official APK pipeline:** `.github/workflows/native.yml` runs OOM-safe single-worker `:app:testDebugUnitTest :app:lintDebug :app:assembleDebug` on JDK 17 + Android SDK 36, verifies `aapt2`/`zipalign`/`apksigner` + Room v5 schema, and publishes the raw `.apk` directly via `actions/upload-artifact@v7` (`archive: false`) and the `latest-apk` GitHub Release (no `.zip` extraction required on Samsung Galaxy M31s). See **Section 15 of `AI_CORE_OPERATING_RULES.md`** before modifying any CI/Gradle file.
- Test/debug builds use `native/debug-only.keystore`; the **release** key stays outside the repo / is not shared in chat when finalized.

## 6. Git safety (always)

- Never push to `main` (the one exception is AI Studio's own sync, under the AI Studio mode rules below). Never force push. Never rewrite history. No mass deletes or renames.
- Do not touch the backup `backup-before-native-rewrite` (branch or tag).
- Never commit release keystores, passwords, tokens, `local.properties`, build output, or APKs. Check `.gitignore` first. Share APKs via GitHub Release `latest-apk` or single-file uncompressed build artifacts.

## 7. Talking to the user

- The user reads on a phone. Use plain, simple English. Updates are 5 lines or fewer. No big code dumps in chat.
- Ask only when truly blocked, and ask one question at a time.
- Never say "done" or "fixed" without saying how you checked. If you could not test on a real phone, say so.
- If the user is frustrated, stay calm, say what you will do next, and do it.

## 8. Stop and tell the user when

- The repo is missing the last session's work (see `HANDOFF.md` Chunk 1a).
- You have no push access.
- Tests or build fail and you cannot fix them in a reasonable effort.
- The plan conflicts with what the code really is.
- You need something only the user has (phone model, Android version, an export file, a keystore decision).

## 9. A good session leaves behind

Pushed code that builds, a session log, an updated chunk table, ticked items in `docs/PARITY.md`, an APK or a download path the user can test, and a clear first step for the next session.

## 10. AI Studio mode (no git; clean native + CI verification)

Repo: https://github.com/mobinis/Self-care-and-life-changing-v3. AI Studio's GitHub sync pushes the workspace to `main`.

- **Directory boundaries:** All native Kotlin/Compose code lives in `native/`, workflows in `.github/workflows/{native.yml,web.yml}` (`build-apk.yml` & `android/` permanently removed), and Web parity in `src/`.
- **Verification before GitHub sync:** Run `kotlinc` + JUnit checks for any modified Kotlin files, plus `npm run verify:alarm-lock && npm test && npm run lint && npm run build`. Full Gradle/Robolectric/Lint/APK assembly executes automatically in `.github/workflows/native.yml` (follow Section 15 of `AI_CORE_OPERATING_RULES.md`).
- **Honest status words:** Report `"verified via kotlinc/JUnit"` locally, `"built & verified in CI"` when GitHub Actions passes, and `"tested on phone"` only after real Samsung Galaxy M31s confirmation.
- **End of session:** Update continuity ledgers (`AI_CURRENT_STATE.md`, `AI_CHANGE_LEDGER.md`, `AI_TEST_EVIDENCE.md`), remind the user to press **Sync** in GitHub tab, and wait for the green `Native Android CI` run Summary for the direct `.apk` link.
