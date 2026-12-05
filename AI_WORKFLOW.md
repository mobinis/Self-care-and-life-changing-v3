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

- Run the Gradle build (`assembleDebug`) and unit tests (`testDebugUnitTest`) after each meaningful group of files. Fix failures before moving on. Never leave `native/` broken.
- **No premature APK uploads/links:** Do NOT upload APKs or give download links after steps or chunks. Wait until all chunks are done, say `"ready for the APK, say the word"`, and only build/verify/upload the signed release APK (two tested links + size + SHA-256) when the user replies `"give me the APK"`.
- **Compiling here in AI Studio is the main path** (`ANDROID_HOME=/opt/android-sdk`, `./native/gradlew testDebugUnitTest assembleDebug`). If a fresh container lacks `/opt/android-sdk` or JDK 17, install `openjdk-17-jdk-headless` and Android SDK 35 (`platforms;android-35`, `build-tools;35.0.0`, `platform-tools`). GitHub Actions (`.github/workflows/native.yml`) is kept as a backup only.
- Test/debug builds use `native/debug-only.keystore`; the **release** key stays outside the repo / is not shared in chat when finalized.
- Remove install-confirmation waiting gates: finish Chunk 2, then Chunk 3, then Chunk 4 in small verified steps.

## 6. Git safety (always)

- Never push to `main` (the one exception is AI Studio's own sync, under the AI Studio mode rules below). Never force push. Never rewrite history. No mass deletes or renames.
- Do not touch the backup `backup-before-native-rewrite` (branch or tag).
- The old React + WebView app stays working until the user confirms the native app is good (see `HANDOFF.md`).
- Never commit release keystores, passwords, tokens, `local.properties`, build output, or APKs. Check `.gitignore` first. Share APKs as GitHub Release assets or build artifacts.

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

## 10. AI Studio mode (no git; local APK compile is primary)

Repo: https://github.com/mobinis/Self-care-and-life-changing-v3. AI Studio's GitHub sync pushes the workspace to `main`. In AI Studio you cannot run git or make branches. Safety comes from **a backup branch plus a separate folder**.

- **Backup first (first session only).** Ask the user to create it on GitHub and wait for their OK: open the repo in the phone browser, tap the branch button (it says `main`), type `backup-before-native-rewrite`, then tap "Create branch from main".
- **Separate folder.** Put all native code in `native/`, docs in `docs/`, workflows in `.github/workflows/`. Do not edit `app/`, `android/`, `src/`, `package.json` or the existing `build-apk.yml`. The only allowed change to old code is the small data export button in `HANDOFF.md` Chunk 2 (not needed because `src/` already has JSON export).
- **Compile here (main path) — hold APK uploads until requested.** Compile `native/` directly in AI Studio using JDK 17, Android SDK 35 (`/opt/android-sdk`), and `./gradlew testDebugUnitTest assembleDebug` after each group of files so the build stays green. Do NOT upload or share any APK or download link after steps or chunks. When Chunks 2–4 are all done and every `docs/PARITY.md` item is implemented or has a written skip reason, tell the user `"ready for the APK, say the word"`. Only when the user says `"give me the APK"`, build the signed release APK, verify with `apksigner verify`, `aapt2 dump badging`, and `zipalign -c`, and provide two tested direct download links with exact byte size and SHA-256.
- **Honest status words.** Use `"written, not compiled"` before building, `"built"` only after running the build + checks here and showing the result, and `"tested on a phone"` only after user confirmation.
- **End of session.** Write the session log in `docs/sessions/`, update the chunk table in `HANDOFF.md`, then remind the user to press **Sync** in the GitHub tab and check that it says "in sync". Unsynced work is lost work. Keep updates to 5 lines or fewer.
- **Old claims are unverified.** Earlier AI Studio sessions claimed everything was built and verified without working results. Always report exact compile/test counts honestly.
