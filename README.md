# Cairn — Native Android

An offline-first mindful habit, deep focus, time-blocking, reflection, and personal growth app built with **Kotlin** and **Jetpack Compose** (`native/`).

## Repository Layout

- `native/` — Official Native Android Gradle project (`io.github.mobinis.cairn`)
  - `native/app/build.gradle.kts` — Single source of truth for `applicationId`, `versionName`, `versionCode`, dependencies, and signing
  - `native/app/schemas/` — Room database migration schemas (version `5`)
  - `native/app/src/main/` — Kotlin domain engines, Room/DataStore storage, Direct-Boot alarms, widgets, and Compose UI
  - `native/app/src/test/` — Unit, Room migration, alarm policy, and UI contract tests
- `.github/workflows/native.yml` — Manual (`workflow_dispatch`-only) Native Android APK build & GitHub Release workflow
- `.github/workflows/cairn-qa-emulator.yml` — Automated Android JVM, Lint, Static QA, Web Companion & Emulator QA Lab (`push`, `pull_request`, daily schedule, manual)
- `.github/workflows/repo-checks.yml` — Automated agent skills, Kotlin syntax, static QA & Web Companion checks (`push`, `pull_request`)

## Local Build & Verification

Run commands from `native/` with **JDK 17** and Android SDK (Platform 36):

```bash
cd native
chmod +x gradlew

# Unit tests + Android lint + Debug APK
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug

# Signed Release APK (requires keystore env vars or RELEASE_STORE_* Gradle properties)
./gradlew :app:assembleRelease
```

## Pushing App Updates & GitHub Actions APKs

1. Update `versionCode` and `versionName` in `native/app/build.gradle.kts` (no external `package.json` sync required).
2. Pushing or opening a PR to `main`/`master` runs **Repository Checks** and **Cairn Android Emulator QA Lab** automatically.
3. Trigger **Native Android APK** manually via **Actions -> Native Android APK -> Run workflow** (`workflow_dispatch`; `push`/`pull_request`/`schedule` triggers are disabled on `native.yml`) when packaging APKs or publishing a GitHub Release (`publish_release: true`).
4. When triggered, **Native Android APK** runs tests + lint, builds `Cairn-v<version>-debug.apk` (and `Cairn-v<version>-release.apk` when signing secrets are set), verifies APK metadata and Room v5 schema bundling, and optionally publishes `.apk` downloads + `.sha256` checksums to the GitHub Release (`latest-apk`).

### Optional Release Signing Secrets (GitHub Repository Settings)

- `RELEASE_KEYSTORE_BASE64` — Base64-encoded `.keystore`/`.jks` file
- `RELEASE_KEYSTORE_PASSWORD` — Keystore password
- `RELEASE_KEY_ALIAS` — Key alias (defaults to `selfcarehero_release`)
- `RELEASE_KEY_PASSWORD` — Key password (defaults to `RELEASE_KEYSTORE_PASSWORD`)
